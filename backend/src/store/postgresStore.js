import crypto from "node:crypto";
import { generateId } from "../crypto/security.js";
import {
  createAdminFinanceStore,
  formatTimeLabel,
  formatTimestampLabel,
  mapMarketRow,
  recentChartDateLabel
} from "./adminFinanceStore.js";
import { createPaymentGatewayStore } from "./paymentGatewayStore.js";

function formatDateLabel(date = new Date()) {
  const d = date instanceof Date ? date : new Date(date);
  const day = String(d.getDate()).padStart(2, "0");
  const month = String(d.getMonth() + 1).padStart(2, "0");
  const year = d.getFullYear();
  return `${day}/${month}/${year}`;
}

const READ_CACHE_TTL_MS = 0;

/* ------------------------------------------------------------ support chat */

function mapSupportChatMessage(row) {
  return {
    id: row.id,
    sender: row.sender,
    senderName: row.sender_name ?? "",
    body: row.body ?? "",
    attachment: row.attachment_id
      ? {
          id: row.attachment_id,
          kind: row.attachment_kind ?? "",
          url: `/support/attachments/${row.attachment_id}`,
          fileName: row.attachment_name ?? ""
        }
      : null,
    createdAt: formatTimestampLabel(row.created_at)
  };
}

function mapSupportChatThread(row, messages) {
  return {
    id: row.id,
    category: row.category,
    reason: row.reason ?? "",
    status: row.status,
    unread: Number(row.user_unread ?? 0),
    adminUnread: Number(row.admin_unread ?? 0),
    lastMessage: row.last_body ?? "",
    lastMessageAt: formatTimestampLabel(row.last_message_at),
    createdAt: formatTimestampLabel(row.created_at),
    userName: row.full_name ?? "",
    userPhone: row.phone ?? "",
    memberId: row.member_id ?? "",
    messages: (messages ?? []).map(mapSupportChatMessage)
  };
}

async function loadSupportChatMessages(pool, threadId) {
  const { rows } = await pool.query(
    `SELECT * FROM support_chat_messages WHERE thread_id = $1 ORDER BY created_at ASC LIMIT 500`,
    [threadId]
  );
  return rows.map(mapSupportChatMessage);
}

async function insertSupportChatMessage(pool, { threadId, sender, senderName, body, attachment }) {
  const messageId = generateId("MSG");
  let attachmentId = null;
  if (attachment) {
    attachmentId = generateId("ATT");
    await pool.query(
      `INSERT INTO support_chat_attachments (id, thread_id, kind, mime, file_name, size_bytes, data)
       VALUES ($1, $2, $3, $4, $5, $6, $7)`,
      [
        attachmentId,
        threadId,
        attachment.kind,
        attachment.mime,
        attachment.fileName ?? "",
        Number(attachment.size ?? 0),
        attachment.data
      ]
    );
  }
  await pool.query(
    `INSERT INTO support_chat_messages
       (id, thread_id, sender, sender_name, body, attachment_id, attachment_kind, attachment_name)
     VALUES ($1, $2, $3, $4, $5, $6, $7, $8)`,
    [
      messageId,
      threadId,
      sender,
      senderName ?? "",
      body ?? "",
      attachmentId,
      attachment ? attachment.kind : null,
      attachment ? (attachment.fileName ?? "") : null
    ]
  );
  // The sender has the chat open, so the other side is the one with unread items.
  if (sender === "ADMIN") {
    await pool.query(
      `UPDATE support_chat_threads
          SET last_message_at = NOW(), updated_at = NOW(), user_unread = user_unread + 1, admin_unread = 0
        WHERE id = $1`,
      [threadId]
    );
  } else {
    await pool.query(
      `UPDATE support_chat_threads
          SET last_message_at = NOW(), updated_at = NOW(), admin_unread = admin_unread + 1, user_unread = 0,
              status = CASE WHEN status = 'RESOLVED' THEN 'OPEN' ELSE status END
        WHERE id = $1`,
      [threadId]
    );
  }
  return messageId;
}

export function createPostgresStore(pool) {
  let marketsCache = { data: null, expiresAt: 0 };
  let announcementsCache = { data: null, expiresAt: 0 };
  const isMysql = pool.dialect === "mysql";
  // MySQL's REGEXP_REPLACE takes no flags; PostgreSQL needs 'g' to replace
  // every non-digit character.
  const digitsOnly = (column) =>
    isMysql
      ? `REGEXP_REPLACE(${column}, '[^0-9]', '')`
      : `REGEXP_REPLACE(${column}, '\\D', '', 'g')`;
  // Adding minutes to NOW() is written differently in each database.
  const minutesFromNow = isMysql
    ? "DATE_ADD(NOW(), INTERVAL $3 MINUTE)"
    : "NOW() + ($3 || ' minutes')::interval";
  const paymentGatewayMethods = createPaymentGatewayStore({ pool });
  const adminFinanceMethods = createAdminFinanceStore({
    pool,
    invalidateMarketsCache: () => {
      marketsCache = { data: null, expiresAt: 0 };
    },
    invalidateAnnouncementsCache: () => {
      announcementsCache = { data: null, expiresAt: 0 };
    }
  });

  return {
    pool,
    async findUserByIdentifier(rawIdentifier) {
      const clean = String(rawIdentifier ?? "").trim();
      const digits = clean.replace(/\D/g, "");
      const last10 = digits.length > 10 ? digits.slice(-10) : digits;
      const hasPhoneDigits = digits.length >= 7;

      const { rows } = await pool.query(
        `SELECT *
         FROM users
         WHERE LOWER(COALESCE(email, '')) = LOWER($1)
            OR LOWER(COALESCE(username, '')) = LOWER($1)
            OR COALESCE(phone, '') = $1
            OR (
              $4::boolean AND (
                COALESCE(phone_digits, '') = $2
                OR COALESCE(phone_digits, '') = $3
                OR RIGHT(COALESCE(NULLIF(phone_digits, ''), ${digitsOnly("COALESCE(phone, '')")}), 10) = $3
              )
            )
         LIMIT 1`,
        [clean, digits, last10, hasPhoneDigits]
      );
      return rows[0] ?? null;
    },

    async findUserById(userId) {
      const { rows } = await pool.query(`SELECT * FROM users WHERE id = $1 LIMIT 1`, [userId]);
      return rows[0] ?? null;
    },

    async checkUserDuplicates({ phoneDigits, username, email, excludeUserId = null }) {
      const last10 = phoneDigits.length > 10 ? phoneDigits.slice(-10) : phoneDigits;
      const { rows } = await pool.query(
        `SELECT id, phone_digits, username, email
         FROM users
         WHERE ($4::uuid IS NULL OR id <> $4)
           AND (
             (
               $1 <> '' AND (
                 COALESCE(phone_digits, '') = $1
                 OR RIGHT(COALESCE(NULLIF(phone_digits, ''), ${digitsOnly("COALESCE(phone, '')")}), 10) = $5
               )
             )
             OR ($2 <> '' AND LOWER(COALESCE(username, '')) = LOWER($2))
             OR ($3 <> '' AND LOWER(COALESCE(email, '')) = LOWER($3))
           )
         LIMIT 1`,
        [phoneDigits, username || "", email || "", excludeUserId, last10]
      );
      return rows[0] ?? null;
    },

    async createUser({
      memberId,
      fullName,
      username,
      email,
      phone,
      phoneDigits,
      referralCode,
      passwordHash,
      isPhoneVerified = false
    }) {
      const client = await pool.connect();
      try {
        await client.query("BEGIN");
        const id = crypto.randomUUID();
        const memberSince = String(new Date().getFullYear());
        const { rows } = await client.query(
          `INSERT INTO users (
             id, member_id, full_name, username, email, phone, phone_digits,
             referral_code, password_hash, member_since, is_email_verified, is_phone_verified
           ) VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10, FALSE, $11)
           RETURNING *`,
          [
            id,
            memberId,
            fullName,
            username || null,
            email || null,
            phone,
            phoneDigits,
            referralCode || null,
            passwordHash,
            memberSince,
            isPhoneVerified
          ]
        );
        const user = rows[0];
        await client.query(
          `INSERT INTO user_settings (user_id) VALUES ($1) ON CONFLICT (user_id) DO NOTHING`,
          [user.id]
        );
        await client.query("COMMIT");
        return user;
      } catch (err) {
        await client.query("ROLLBACK");
        throw err;
      } finally {
        client.release();
      }
    },

    async deleteUserById(userId) {
      await pool.query(`DELETE FROM users WHERE id = $1`, [userId]);
    },

    async recordLoginFailure(userId, maxAttempts, lockMinutes) {
      const { rows } = await pool.query(
        `UPDATE users
         SET failed_login_attempts = COALESCE(failed_login_attempts, 0) + 1,
             login_locked_until = CASE
               WHEN COALESCE(failed_login_attempts, 0) + 1 >= $2 THEN ${minutesFromNow}
               ELSE login_locked_until
             END,
             updated_at = NOW()
         WHERE id = $1
         RETURNING failed_login_attempts, login_locked_until`,
        [userId, maxAttempts, String(lockMinutes)]
      );
      return rows[0] ?? { failed_login_attempts: 0, login_locked_until: null };
    },

    async clearLoginFailuresOnSuccess(userId) {
      const { rows } = await pool.query(
        `UPDATE users
         SET failed_login_attempts = 0,
             login_locked_until = NULL,
             mpin_failed_attempts = 0,
             mpin_locked_out = FALSE,
             last_active_at = NOW(),
             updated_at = NOW()
         WHERE id = $1
         RETURNING *`,
        [userId]
      );
      return rows[0] ?? null;
    },

    async createUserSession({ userId, accessTokenHash, refreshTokenHash, accessExpiresAt, refreshExpiresAt }) {
      const id = crypto.randomUUID();
      const { rows } = await pool.query(
        `INSERT INTO user_sessions (
           id, user_id, access_token_hash, refresh_token_hash, access_expires_at, refresh_expires_at
         ) VALUES ($1, $2, $3, $4, $5, $6)
         RETURNING *`,
        [id, userId, accessTokenHash, refreshTokenHash, accessExpiresAt, refreshExpiresAt]
      );
      return rows[0];
    },

    async findActiveSessionByAccessTokenHash(accessTokenHash) {
      const { rows } = await pool.query(
        `SELECT s.*, u.member_id, u.full_name, u.username, u.email, u.phone, u.tier,
                u.member_since, u.status, u.status_label, u.security_score,
                u.is_email_verified, u.is_phone_verified, u.wallet_balance,
                u.upi_id_or_phone, u.account_holder_name, u.bank_account_number, u.ifsc_code, u.bank_name,
                u.blocked_reason,
                u.mpin_hash, u.mpin_failed_attempts, u.mpin_locked_out
         FROM user_sessions s
         JOIN users u ON u.id = s.user_id
         WHERE s.access_token_hash = $1
           AND s.revoked_at IS NULL
           AND s.access_expires_at > NOW()
         LIMIT 1`,
        [accessTokenHash]
      );
      return rows[0] ?? null;
    },

    async findActiveSessionByRefreshTokenHash(refreshTokenHash) {
      const { rows } = await pool.query(
        `SELECT s.*, u.member_id, u.full_name, u.username, u.email, u.phone, u.tier,
                u.member_since, u.status, u.status_label, u.security_score,
                u.is_email_verified, u.is_phone_verified, u.wallet_balance,
                u.upi_id_or_phone, u.account_holder_name, u.bank_account_number, u.ifsc_code, u.bank_name,
                u.blocked_reason
         FROM user_sessions s
         JOIN users u ON u.id = s.user_id
         WHERE s.refresh_token_hash = $1
           AND s.revoked_at IS NULL
           AND s.refresh_expires_at > NOW()
         LIMIT 1`,
        [refreshTokenHash]
      );
      return rows[0] ?? null;
    },

    async rotateUserSessionTokens({ sessionId, accessTokenHash, refreshTokenHash, accessExpiresAt, refreshExpiresAt }) {
      const { rows } = await pool.query(
        `UPDATE user_sessions
         SET access_token_hash = $2,
             refresh_token_hash = $3,
             access_expires_at = $4,
             refresh_expires_at = $5,
             updated_at = NOW()
         WHERE id = $1 AND revoked_at IS NULL
         RETURNING *`,
        [sessionId, accessTokenHash, refreshTokenHash, accessExpiresAt, refreshExpiresAt]
      );
      return rows[0] ?? null;
    },

    async revokeSessionByTokens({ accessTokenHash = null, refreshTokenHash = null }) {
      await pool.query(
        `UPDATE user_sessions
         SET revoked_at = NOW(), updated_at = NOW()
         WHERE revoked_at IS NULL
           AND (
             ($1::text IS NOT NULL AND access_token_hash = $1)
             OR ($2::text IS NOT NULL AND refresh_token_hash = $2)
           )`,
        [accessTokenHash, refreshTokenHash]
      );
    },

    async revokeAllUserSessions(userId) {
      await pool.query(
        `UPDATE user_sessions
         SET revoked_at = NOW(), updated_at = NOW()
         WHERE user_id = $1 AND revoked_at IS NULL`,
        [userId]
      );
    },

    async setUserMpin(userId, mpinHash) {
      const { rows } = await pool.query(
        `UPDATE users
         SET mpin_hash = $2,
             mpin_failed_attempts = 0,
             mpin_locked_out = FALSE,
             security_score = GREATEST(security_score, 95),
             updated_at = NOW()
         WHERE id = $1
         RETURNING *`,
        [userId, mpinHash]
      );
      return rows[0];
    },

    async recordMpinFailure(userId, maxAttempts) {
      const client = await pool.connect();
      try {
        await client.query("BEGIN");
        const { rows } = await client.query(
          `UPDATE users
           SET mpin_failed_attempts = COALESCE(mpin_failed_attempts, 0) + 1,
               mpin_locked_out = (COALESCE(mpin_failed_attempts, 0) + 1 >= $2),
               mpin_hash = CASE WHEN COALESCE(mpin_failed_attempts, 0) + 1 >= $2 THEN NULL ELSE mpin_hash END,
               updated_at = NOW()
           WHERE id = $1
           RETURNING mpin_failed_attempts, mpin_locked_out`,
          [userId, maxAttempts]
        );
        const state = rows[0] ?? { mpin_failed_attempts: 0, mpin_locked_out: false };
        if (state.mpin_locked_out) {
          await client.query(
            `UPDATE user_sessions SET revoked_at = NOW(), updated_at = NOW()
             WHERE user_id = $1 AND revoked_at IS NULL`,
            [userId]
          );
        }
        await client.query("COMMIT");
        return state;
      } catch (err) {
        await client.query("ROLLBACK");
        throw err;
      } finally {
        client.release();
      }
    },

    async resetMpinFailures(userId) {
      await pool.query(
        `UPDATE users
         SET mpin_failed_attempts = 0,
             mpin_locked_out = FALSE,
             last_active_at = NOW(),
             updated_at = NOW()
         WHERE id = $1`,
        [userId]
      );
    },

    async updateUserProfile(userId, { fullName, email, phone, phoneDigits }) {
      const { rows } = await pool.query(
        `UPDATE users
         SET full_name = $2,
             email = NULLIF($3, ''),
             phone = CASE WHEN $4 <> '' THEN $4 ELSE phone END,
             phone_digits = CASE WHEN $5 <> '' THEN $5 ELSE phone_digits END,
             updated_at = NOW()
         WHERE id = $1
         RETURNING *`,
        [userId, fullName, email ?? "", phone ?? "", phoneDigits ?? ""]
      );
      return rows[0];
    },

    async upsertUserSettings(userId, settings) {
      await pool.query(
        `INSERT INTO user_settings (
           user_id, biometric_enabled, announcements_push_enabled,
           security_alerts_push_enabled, compact_dashboard_mode, updated_at
         ) VALUES ($1, $2, $3, $4, $5, NOW())
         ON CONFLICT (user_id) DO UPDATE SET
           biometric_enabled = COALESCE($2, user_settings.biometric_enabled),
           announcements_push_enabled = COALESCE($3, user_settings.announcements_push_enabled),
           security_alerts_push_enabled = COALESCE($4, user_settings.security_alerts_push_enabled),
           compact_dashboard_mode = COALESCE($5, user_settings.compact_dashboard_mode),
           updated_at = NOW()`,
        [
          userId,
          settings.biometricEnabled ?? false,
          settings.announcementsPushEnabled ?? true,
          settings.securityAlertsPushEnabled ?? true,
          settings.compactDashboardMode ?? false
        ]
      );
    },

    async getLatestOtpForContact(contactKey, flowType) {
      const { rows } = await pool.query(
        `SELECT *
         FROM otp_verifications
         WHERE contact_key = $1 AND flow_type = $2
         ORDER BY created_at DESC
         LIMIT 1`,
        [contactKey, flowType]
      );
      return rows[0] ?? null;
    },

    async createOtpChallenge({ contactKey, flowType, otpHash, otpSalt, expiresAt, maxAttempts }) {
      const { rows } = await pool.query(
        `INSERT INTO otp_verifications (
           contact_key, flow_type, otp_hash, otp_salt, max_attempts, last_sent_at, expires_at
         ) VALUES ($1, $2, $3, $4, $5, NOW(), $6)
         RETURNING *`,
        [contactKey, flowType, otpHash, otpSalt, maxAttempts, expiresAt]
      );
      return rows[0];
    },

    async deleteOtpChallenge(otpId) {
      await pool.query(`DELETE FROM otp_verifications WHERE id = $1`, [otpId]);
    },

    async incrementOtpAttempts(otpId) {
      const { rows } = await pool.query(
        `UPDATE otp_verifications SET attempts = attempts + 1 WHERE id = $1 RETURNING attempts, max_attempts`,
        [otpId]
      );
      return rows[0];
    },

    async markOtpUsed(otpId) {
      await pool.query(`UPDATE otp_verifications SET used_at = NOW() WHERE id = $1`, [otpId]);
    },

    async markUserPhoneOrEmailVerified(userId, contact) {
      const isEmail = String(contact).includes("@");
      const { rows } = await pool.query(
        `UPDATE users
         SET is_email_verified = CASE WHEN $2 THEN TRUE ELSE is_email_verified END,
             is_phone_verified = CASE WHEN NOT $2 THEN TRUE ELSE is_phone_verified END,
             last_active_at = NOW(),
             updated_at = NOW()
         WHERE id = $1
         RETURNING *`,
        [userId, isEmail]
      );
      return rows[0];
    },

    async resetUserPassword(userId, passwordHash) {
      const client = await pool.connect();
      try {
        await client.query("BEGIN");
        await client.query(
          `UPDATE users
           SET password_hash = $2,
               failed_login_attempts = 0,
               login_locked_until = NULL,
               mpin_failed_attempts = 0,
               mpin_locked_out = FALSE,
               updated_at = NOW()
           WHERE id = $1`,
          [userId, passwordHash]
        );
        await client.query(
          `UPDATE user_sessions SET revoked_at = NOW(), updated_at = NOW()
           WHERE user_id = $1 AND revoked_at IS NULL`,
          [userId]
        );
        await client.query("COMMIT");
      } catch (err) {
        await client.query("ROLLBACK");
        throw err;
      } finally {
        client.release();
      }
    },

    async getMarkets() {
      const now = Date.now();
      if (marketsCache.data && now < marketsCache.expiresAt) {
        return marketsCache.data;
      }
      const [{ rows: markets }, { rows: charts }] = await Promise.all([
        pool.query(`SELECT * FROM markets ORDER BY sort_order ASC, id ASC`),
        pool.query(`SELECT * FROM market_chart_rows ORDER BY sort_order ASC, id ASC`)
      ]);
      const byMarket = new Map();
      for (const c of charts) {
        if (!byMarket.has(c.market_id)) byMarket.set(c.market_id, []);
        byMarket.get(c.market_id).push(c);
      }
      const mapped = markets.map((m) => mapMarketRow(m, byMarket.get(m.id) ?? []));
      marketsCache = { data: mapped, expiresAt: Date.now() + READ_CACHE_TTL_MS };
      return mapped;
    },

    async getAnnouncements() {
      const now = Date.now();
      if (announcementsCache.data && now < announcementsCache.expiresAt) {
        return announcementsCache.data;
      }
      const { rows } = await pool.query(
        `SELECT * FROM announcements ORDER BY is_pinned DESC, created_at DESC LIMIT 100`
      );
      const mapped = rows.map((r) => ({
        id: r.id,
        title: r.title,
        summary: r.summary,
        fullContent: r.full_content,
        badge: r.badge,
        timestamp: formatTimestampLabel(r.created_at),
        isPinned: Boolean(r.is_pinned)
      }));
      announcementsCache = { data: mapped, expiresAt: Date.now() + READ_CACHE_TTL_MS };
      return mapped;
    },

    async getNotificationsForUser(userId, { page = 1, limit = 20 } = {}) {
      const take = Math.min(Math.max(Number(limit) || 20, 1), 100);
      const skip = (Math.max(Number(page) || 1, 1) - 1) * take;
      const { rows } = await pool.query(
        `SELECT n.*, (nr.user_id IS NOT NULL) AS is_read
         FROM notifications n
         LEFT JOIN notification_reads nr
           ON nr.notification_id = n.id AND nr.user_id = $1
         WHERE (n.user_id IS NULL OR n.user_id = $1)
           AND COALESCE(nr.hidden, FALSE) = FALSE
         ORDER BY n.created_at DESC
         LIMIT $2 OFFSET $3`,
        [userId, take, skip]
      );
      return rows.map((r) => ({
        id: r.id,
        type: r.type ?? "notice",
        title: r.title,
        description: r.description,
        body: r.body ?? r.description,
        category: r.category,
        priority: r.priority ?? "normal",
        imageUrl: r.image_url ?? null,
        deepLink: r.data_json?.deep_link ?? "",
        dateLabel: r.date_label,
        timeLabel: r.time_label,
        createdAt: r.created_at,
        isRead: Boolean(r.is_read)
      }));
    },

    async getUnreadNotificationCount(userId) {
      const { rows } = await pool.query(
        `SELECT COUNT(*)::int AS count
         FROM notifications n
         LEFT JOIN notification_reads nr
           ON nr.notification_id = n.id AND nr.user_id = $1
         WHERE (n.user_id IS NULL OR n.user_id = $1)
           AND COALESCE(nr.hidden, FALSE) = FALSE
           AND nr.user_id IS NULL`,
        [userId]
      );
      return Number(rows?.[0]?.count ?? 0);
    },

    async markNotificationRead(userId, notificationId) {
      const { rows } = await pool.query(
        `SELECT id FROM notifications WHERE id = $1 AND (user_id IS NULL OR user_id = $2) LIMIT 1`,
        [notificationId, userId]
      );
      if (rows.length === 0) return false;
      await pool.query(
        `INSERT INTO notification_reads (notification_id, user_id)
         VALUES ($1, $2)
         ON CONFLICT (notification_id, user_id) DO NOTHING`,
        [notificationId, userId]
      );
      return true;
    },

    async markNotificationsRead(userId, ids = []) {
      const list = (Array.isArray(ids) ? ids : []).map((v) => String(v)).filter(Boolean);
      if (list.length === 0) return 0;
      const placeholders = list.map((_, i) => `$${i + 2}`).join(",");
      const { rowCount } = await pool.query(
        `INSERT INTO notification_reads (notification_id, user_id)
         SELECT n.id, $1 FROM notifications n
         WHERE n.id IN (${placeholders}) AND (n.user_id IS NULL OR n.user_id = $1)
         ON CONFLICT (notification_id, user_id) DO NOTHING`,
        [userId, ...list]
      );
      return rowCount ?? 0;
    },

    async markAllNotificationsRead(userId) {
      const { rowCount } = await pool.query(
        `INSERT INTO notification_reads (notification_id, user_id)
         SELECT n.id, $1 FROM notifications n
         WHERE (n.user_id IS NULL OR n.user_id = $1)
         ON CONFLICT (notification_id, user_id) DO NOTHING`,
        [userId]
      );
      return rowCount ?? 0;
    },

    async deleteNotificationForUser(userId, notificationId) {
      const { rows } = await pool.query(
        `SELECT id, user_id FROM notifications WHERE id = $1 AND (user_id IS NULL OR user_id = $2) LIMIT 1`,
        [notificationId, userId]
      );
      if (rows.length === 0) return false;
      if (rows[0].user_id) {
        await pool.query(`DELETE FROM notifications WHERE id = $1`, [notificationId]);
        return true;
      }
      await pool.query(
        `INSERT INTO notification_reads (notification_id, user_id, hidden)
         VALUES ($1, $2, TRUE)
         ON CONFLICT (notification_id, user_id) DO UPDATE SET hidden = TRUE`,
        [notificationId, userId]
      );
      return true;
    },

    async deleteAllNotificationsForUser(userId) {
      const { rowCount } = await pool.query(
        `INSERT INTO notification_reads (notification_id, user_id, hidden)
         SELECT n.id, $1, TRUE FROM notifications n
         WHERE (n.user_id IS NULL OR n.user_id = $1)
         ON CONFLICT (notification_id, user_id) DO UPDATE SET hidden = TRUE`,
        [userId]
      );
      return rowCount ?? 0;
    },

    async getNotificationPrefs(userId) {
      await pool.query(
        `INSERT INTO notification_prefs (user_id) VALUES ($1) ON CONFLICT (user_id) DO NOTHING`,
        [userId]
      );
      const { rows } = await pool.query(
        `SELECT * FROM notification_prefs WHERE user_id = $1 LIMIT 1`,
        [userId]
      );
      const row = rows[0] ?? {};
      return {
        money_updates: true,
        game_results: row.game_results !== false,
        offers: row.offers !== false,
        sound: row.sound !== false,
        quiet_hours: row.quiet_hours === true
      };
    },

    async saveNotificationPrefs(userId, patch = {}) {
      await pool.query(
        `INSERT INTO notification_prefs (user_id) VALUES ($1) ON CONFLICT (user_id) DO NOTHING`,
        [userId]
      );
      const { rows: prefRows } = await pool.query(
        `SELECT * FROM notification_prefs WHERE user_id = $1 LIMIT 1`,
        [userId]
      );
      const current = {
        game_results: prefRows[0]?.game_results !== false,
        offers: prefRows[0]?.offers !== false,
        sound: prefRows[0]?.sound !== false,
        quiet_hours: prefRows[0]?.quiet_hours === true
      };
      const pick = (value, fallback) => (typeof value === "boolean" ? value : fallback);
      const next = {
        game_results: pick(patch.game_results, current.game_results),
        offers: pick(patch.offers, current.offers),
        sound: pick(patch.sound, current.sound),
        quiet_hours: pick(patch.quiet_hours, current.quiet_hours)
      };
      await pool.query(
        `UPDATE notification_prefs
         SET money_updates = TRUE, game_results = $2, offers = $3, sound = $4,
             quiet_hours = $5, updated_at = NOW()
         WHERE user_id = $1`,
        [userId, next.game_results, next.offers, next.sound, next.quiet_hours]
      );
      return { money_updates: true, ...next };
    },

    async upsertFcmToken({ userId, token, platform, topics, appVersion }) {
      await pool.query(
        `INSERT INTO fcm_tokens (user_id, token, platform, topics, app_version, last_seen_at, is_active, updated_at)
         VALUES ($1, $2, $3, $4, $5, NOW(), TRUE, NOW())
         ON CONFLICT (user_id, token) DO UPDATE
           SET platform = EXCLUDED.platform,
               topics = EXCLUDED.topics,
               app_version = COALESCE(EXCLUDED.app_version, fcm_tokens.app_version),
               last_seen_at = NOW(),
               is_active = TRUE,
               updated_at = NOW()`,
        [
          userId,
          token,
          platform || "android",
          isMysql ? JSON.stringify(topics ?? []) : topics ?? [],
          appVersion ? String(appVersion).slice(0, 32) : null
        ]
      );
    },

    async getAllFcmTokens() {
      const { rows } = await pool.query(
        `SELECT DISTINCT token FROM fcm_tokens WHERE token IS NOT NULL AND token <> ''`
      );
      return rows.map((r) => r.token).filter(Boolean);
    },

    async getSupportTicketsForUser(userId) {
      const { rows } = await pool.query(
        `SELECT * FROM support_tickets WHERE user_id = $1 ORDER BY created_at DESC LIMIT 100`,
        [userId]
      );
      return rows.map((r) => ({
        id: r.id,
        subject: r.subject,
        category: r.category,
        priority: r.priority,
        message: r.message,
        status: r.status,
        adminReply: r.admin_reply ?? "",
        createdAt: formatTimestampLabel(r.created_at)
      }));
    },

    async createSupportTicket({ userId, subject, category, priority, message }) {
      const id = generateId("TKT");
      const { rows } = await pool.query(
        `INSERT INTO support_tickets (id, user_id, subject, category, priority, message, status)
         VALUES ($1, $2, $3, $4, $5, $6, 'OPEN')
         RETURNING *`,
        [id, userId, subject, category, priority, message]
      );
      const r = rows[0];
      return {
        id: r.id,
        subject: r.subject,
        category: r.category,
        priority: r.priority,
        message: r.message,
        status: r.status,
        adminReply: r.admin_reply ?? "",
        createdAt: formatTimestampLabel(r.created_at)
      };
    },

    /* ------------------------------------------------------ support chat */

    async getUserSupportChatThreads(userId) {
      const { rows } = await pool.query(
        `SELECT t.*,
                (SELECT m.body FROM support_chat_messages m
                  WHERE m.thread_id = t.id ORDER BY m.created_at DESC LIMIT 1) AS last_body
           FROM support_chat_threads t
          WHERE t.user_id = $1
          ORDER BY t.last_message_at DESC
          LIMIT 50`,
        [userId]
      );
      return rows.map((row) => mapSupportChatThread(row));
    },

    async getSupportChatThreadForUser(threadId, userId) {
      const { rows } = await pool.query(
        `SELECT * FROM support_chat_threads WHERE id = $1 AND user_id = $2 LIMIT 1`,
        [threadId, userId]
      );
      if (!rows[0]) return null;
      const messages = await loadSupportChatMessages(pool, threadId);
      await pool.query(`UPDATE support_chat_threads SET user_unread = 0 WHERE id = $1`, [threadId]);
      return mapSupportChatThread(rows[0], messages);
    },

    async createSupportChatThread({ userId, category, reason, message, senderName }) {
      const threadId = generateId("CHT");
      await pool.query(
        `INSERT INTO support_chat_threads (id, user_id, category, reason, status)
         VALUES ($1, $2, $3, $4, 'OPEN')`,
        [threadId, userId, category, reason]
      );
      await insertSupportChatMessage(pool, {
        threadId,
        sender: "USER",
        senderName,
        body: message
      });
      const { rows } = await pool.query(`SELECT * FROM support_chat_threads WHERE id = $1 LIMIT 1`, [threadId]);
      const messages = await loadSupportChatMessages(pool, threadId);
      return mapSupportChatThread(rows[0], messages);
    },

    async addSupportChatMessage({ threadId, sender, senderName, body, attachment }) {
      await insertSupportChatMessage(pool, { threadId, sender, senderName, body, attachment });
      const { rows } = await pool.query(`SELECT * FROM support_chat_threads WHERE id = $1 LIMIT 1`, [threadId]);
      if (!rows[0]) return null;
      const messages = await loadSupportChatMessages(pool, threadId);
      return mapSupportChatThread(rows[0], messages);
    },

    async closeSupportChatThread(threadId) {
      const { rows } = await pool.query(
        `UPDATE support_chat_threads
            SET status = 'RESOLVED', updated_at = NOW()
          WHERE id = $1
          RETURNING *`,
        [threadId]
      );
      if (!rows[0]) return null;
      const messages = await loadSupportChatMessages(pool, threadId);
      return mapSupportChatThread(rows[0], messages);
    },

    async getSupportChatAttachment(attachmentId) {
      const { rows } = await pool.query(
        `SELECT id, kind, mime, file_name, size_bytes, data FROM support_chat_attachments WHERE id = $1 LIMIT 1`,
        [attachmentId]
      );
      if (!rows[0]) return null;
      return {
        id: rows[0].id,
        kind: rows[0].kind,
        mime: rows[0].mime,
        fileName: rows[0].file_name ?? "",
        size: Number(rows[0].size_bytes ?? 0),
        data: rows[0].data
      };
    },

    async adminListSupportChatThreads() {
      const { rows } = await pool.query(
        `SELECT t.*, u.full_name, u.phone, u.member_id,
                (SELECT m.body FROM support_chat_messages m
                  WHERE m.thread_id = t.id ORDER BY m.created_at DESC LIMIT 1) AS last_body
           FROM support_chat_threads t
           JOIN users u ON u.id = t.user_id
          ORDER BY t.last_message_at DESC
          LIMIT 200`
      );
      return rows.map((row) => mapSupportChatThread(row));
    },

    async adminGetSupportChatThread(threadId) {
      const { rows } = await pool.query(
        `SELECT t.*, u.full_name, u.phone, u.member_id
           FROM support_chat_threads t
           JOIN users u ON u.id = t.user_id
          WHERE t.id = $1
          LIMIT 1`,
        [threadId]
      );
      if (!rows[0]) return null;
      const messages = await loadSupportChatMessages(pool, threadId);
      await pool.query(`UPDATE support_chat_threads SET admin_unread = 0 WHERE id = $1`, [threadId]);
      return mapSupportChatThread(rows[0], messages);
    },

    // Admin methods
    async findAdminByEmail(identifier) {
      const login = String(identifier ?? "").trim();
      const { rows } = await pool.query(
        `SELECT * FROM admins
         WHERE LOWER(email) = LOWER($1)
            OR LOWER(COALESCE(username, '')) = LOWER($1)
            OR COALESCE(phone, '') = $1
         LIMIT 1`,
        [login]
      );
      return rows[0] ?? null;
    },

    async createAdminSession({ adminPk, accessTokenHash, expiresAt }) {
      const [, , { rows }] = await Promise.all([
        pool.query(`UPDATE admins SET last_login_at = NOW() WHERE id = $1`, [adminPk]),
        pool.query(
          `INSERT INTO admin_sessions (admin_pk, access_token_hash, expires_at)
           VALUES ($1, $2, $3)`,
          [adminPk, accessTokenHash, expiresAt]
        ),
        pool.query(`SELECT * FROM admins WHERE id = $1`, [adminPk])
      ]);
      return rows[0];
    },

    async findActiveAdminSession(accessTokenHash) {
      const { rows } = await pool.query(
        `SELECT s.id AS session_id, a.*
         FROM admin_sessions s
         JOIN admins a ON a.id = s.admin_pk
         WHERE s.access_token_hash = $1
           AND s.revoked_at IS NULL
           AND s.expires_at > NOW()
           AND a.is_active = TRUE
         LIMIT 1`,
        [accessTokenHash]
      );
      return rows[0] ?? null;
    },

    async revokeAdminSession(accessTokenHash) {
      await pool.query(
        `UPDATE admin_sessions SET revoked_at = NOW()
         WHERE access_token_hash = $1 AND revoked_at IS NULL`,
        [accessTokenHash]
      );
    },

    async adminListUsers() {
      const { rows } = await pool.query(
        `SELECT id, member_id, full_name, phone, tier, status, last_active_at
         FROM users
         ORDER BY created_at DESC
         LIMIT 200`
      );
      return rows.map((u) => ({
        id: u.id,
        fullName: u.full_name,
        phone: u.phone,
        tier: u.tier,
        status: u.status,
        lastActive: formatTimestampLabel(u.last_active_at)
      }));
    },

    async adminUpdateUserStatus(userIdOrMemberId, nextStatus, actorName, reason = "") {
      const client = await pool.connect();
      try {
        await client.query("BEGIN");
        const statusLabel =
          nextStatus === "Blocked"
            ? "Blocked"
            : nextStatus === "Suspended"
              ? "Suspended"
              : "Active Membership";
        const cleanReason = nextStatus === "Active" ? "" : String(reason ?? "").trim();
        const { rows } = await client.query(
          `UPDATE users
           SET status = $2,
               status_label = $3,
               blocked_reason = $4,
               updated_at = NOW()
           WHERE id::text = $1 OR member_id = $1
           RETURNING id, member_id, full_name, email, phone, tier, status, wallet_balance, referral_code, blocked_reason, last_active_at`,
          [userIdOrMemberId, nextStatus, statusLabel, cleanReason]
        );
        if (rows.length === 0) {
          await client.query("ROLLBACK");
          return null;
        }
        const user = rows[0];
        if (nextStatus === "Suspended" || nextStatus === "Blocked") {
          await client.query(
            `UPDATE user_sessions SET revoked_at = NOW(), updated_at = NOW()
             WHERE user_id = $1 AND revoked_at IS NULL`,
            [user.id]
          );
        }
        const { rows: bidRows } = await client.query(
          `SELECT COUNT(*)::int AS bid_cnt, COALESCE(SUM(amount), 0)::numeric(14,2) AS bid_amt
           FROM bids WHERE user_id = $1`,
          [user.id]
        );
        await client.query(
          `INSERT INTO admin_audit_logs (id, actor, action, target) VALUES ($1, $2, $3, $4)`,
          [
            generateId("AUD"),
            actorName,
            `Updated Member Status -> ${nextStatus}${cleanReason ? ` (${cleanReason})` : ""}`,
            user.member_id
          ]
        );
        await client.query("COMMIT");
        return {
          id: user.id,
          memberId: user.member_id,
          fullName: user.full_name,
          email: user.email ?? "",
          phone: user.phone,
          tier: user.tier,
          status: user.status,
          walletBalance: Number(user.wallet_balance ?? 0),
          totalBidsCount: Number(bidRows[0]?.bid_cnt ?? 0),
          totalBidAmount: Number(bidRows[0]?.bid_amt ?? 0),
          referralCode: user.referral_code ?? "",
          blockedReason: user.blocked_reason ?? "",
          lastActive: formatTimestampLabel(user.last_active_at)
        };
      } catch (err) {
        await client.query("ROLLBACK");
        throw err;
      } finally {
        client.release();
      }
    },

    async adminUpdateMarket(marketId, patch, actorName) {
      const client = await pool.connect();
      try {
        await client.query("BEGIN");
        const { rows: curRows } = await client.query(`SELECT * FROM markets WHERE id = $1 LIMIT 1`, [marketId]);
        if (curRows.length === 0) {
          await client.query("ROLLBACK");
          return null;
        }
        const cur = curRows[0];
        const nextMarketName =
          patch.marketName !== undefined ? String(patch.marketName).trim().toUpperCase() : cur.market_name;
        const nextOpenTime = patch.openTime !== undefined ? String(patch.openTime).trim() : cur.open_time;
        const nextCloseTime = patch.closeTime !== undefined ? String(patch.closeTime).trim() : cur.close_time;
        const rawResultDisplay =
          patch.resultDisplay !== undefined ? String(patch.resultDisplay).trim() : cur.result_display;
        const nextResultDisplay = rawResultDisplay === "" ? "*** - ** - ***" : rawResultDisplay;
        const nextIsOpen = patch.isOpen !== undefined ? Boolean(patch.isOpen) : Boolean(cur.is_open);
        const nextStatusMode =
          patch.statusMode !== undefined
            ? String(patch.statusMode).trim().toUpperCase()
            : cur.status_mode || (nextIsOpen ? "RUNNING_NOW" : "CLOSED_FOR_TODAY");
        const nextPlayEnabled =
          patch.playEnabled !== undefined
            ? Boolean(patch.playEnabled)
            : nextStatusMode !== "PAUSED" && nextStatusMode !== "CLOSED_FOR_TODAY" && nextIsOpen;
        const nextSortOrder =
          patch.sortOrder !== undefined ? Number(patch.sortOrder) : Number(cur.sort_order ?? 0);
        const nextMarketType =
          patch.marketType !== undefined ? String(patch.marketType).trim().toLowerCase() : cur.market_type || "regular";
        const nextGameStatus =
          patch.gameStatus !== undefined ? String(patch.gameStatus).trim().toUpperCase() : cur.game_status || "OPEN";
        const nextSaturdayOpen =
          patch.saturdayOpen !== undefined ? Boolean(patch.saturdayOpen) : cur.saturday_open !== false;
        const nextSundayOpen =
          patch.sundayOpen !== undefined ? Boolean(patch.sundayOpen) : cur.sunday_open !== false;
        const nextOpenResult =
          patch.openResult !== undefined ? String(patch.openResult).trim() : cur.open_result ?? "---";
        const nextCloseResult =
          patch.closeResult !== undefined ? String(patch.closeResult).trim() : cur.close_result ?? "---";
        const resultChanged =
          patch.resultDisplay !== undefined && nextResultDisplay !== cur.result_display;
        const shouldSyncChart = patch.syncToChart !== undefined ? Boolean(patch.syncToChart) : resultChanged;
        const nextDeclaredAt = resultChanged
          ? `${recentChartDateLabel(0)} • ${formatTimeLabel()}`
          : cur.declared_at ?? "";

        const { rows } = await client.query(
          `UPDATE markets
           SET market_name = $2,
               open_time = $3,
               close_time = $4,
               result_display = $5,
               is_open = $6,
               status_mode = $7,
               play_enabled = $8,
               sort_order = $9,
               declared_at = $10,
               market_type = $11,
               game_status = $12,
               saturday_open = $13,
               sunday_open = $14,
               open_result = $15,
               close_result = $16,
               updated_at = NOW()
           WHERE id = $1
           RETURNING *`,
          [
            marketId,
            nextMarketName,
            nextOpenTime,
            nextCloseTime,
            nextResultDisplay,
            nextIsOpen,
            nextStatusMode,
            nextPlayEnabled,
            nextSortOrder,
            nextDeclaredAt,
            nextMarketType,
            nextGameStatus,
            nextSaturdayOpen,
            nextSundayOpen,
            nextOpenResult,
            nextCloseResult
          ]
        );
        const market = rows[0];
        if (shouldSyncChart) {
          const today = recentChartDateLabel(0);
          await client.query(
            `INSERT INTO market_chart_rows (market_id, date_label, result_display, sort_order)
             VALUES ($1, $2, $3, 0)
             ON CONFLICT (market_id, date_label) DO UPDATE
              SET result_display = EXCLUDED.result_display`,
            [marketId, today, nextResultDisplay]
          );
        }
        const { rows: chartRows } = await client.query(
          `SELECT * FROM market_chart_rows WHERE market_id = $1 ORDER BY sort_order ASC, id ASC`,
          [marketId]
        );
        const actionDesc = resultChanged
          ? `Updated Market Result (${nextResultDisplay})`
          : `Updated Market Config (${nextStatusMode})`;
        await client.query(
          `INSERT INTO admin_audit_logs (id, actor, action, target) VALUES ($1, $2, $3, $4)`,
          [generateId("AUD"), actorName, actionDesc, market.market_name]
        );
        await client.query("COMMIT");
        marketsCache = { data: null, expiresAt: 0 };
        const mapped = mapMarketRow(market, chartRows);
        return { ...mapped, resultChanged };
      } catch (err) {
        await client.query("ROLLBACK");
        throw err;
      } finally {
        client.release();
      }
    },

    async adminCreateAnnouncement({ title, summary, badge }, actorName) {
      const id = generateId("ANN");
      const [{ rows }] = await Promise.all([
        pool.query(
          `INSERT INTO announcements (id, title, summary, full_content, badge, is_pinned)
           VALUES ($1, $2, $3, $4, $5, FALSE)
           RETURNING *`,
          [id, title, summary, summary, badge || "ADMIN"]
        ),
        pool.query(
          `INSERT INTO admin_audit_logs (id, actor, action, target) VALUES ($1, $2, $3, $4)`,
          [generateId("AUD"), actorName, "Published Announcement", title]
        )
      ]);
      announcementsCache = { data: null, expiresAt: 0 };
      const r = rows[0];
      return {
        id: r.id,
        title: r.title,
        summary: r.summary,
        fullContent: r.full_content,
        badge: r.badge,
        timestamp: formatTimestampLabel(r.created_at),
        isPinned: Boolean(r.is_pinned)
      };
    },

    async adminBroadcastNotification({ title, body, category }, actorName) {
      const id = generateId("NTF");
      const now = new Date();
      await Promise.all([
        pool.query(
          `INSERT INTO notifications (id, user_id, title, description, category, date_label, time_label)
           VALUES ($1, NULL, $2, $3, $4, $5, $6)`,
          [id, title, body, category, formatDateLabel(now), formatTimeLabel(now)]
        ),
        pool.query(
          `INSERT INTO admin_audit_logs (id, actor, action, target) VALUES ($1, $2, $3, $4)`,
          [generateId("AUD"), actorName, `Broadcast Notification (${category})`, title]
        )
      ]);
      return id;
    },

    async recordAdminAudit({ actor, action, target }) {
      await pool.query(
        `INSERT INTO admin_audit_logs (id, actor, action, target) VALUES ($1, $2, $3, $4)`,
        [generateId("AUD"), actor, action, target]
      );
    },

    async adminListAuditLogs() {
      const { rows } = await pool.query(
        `SELECT * FROM admin_audit_logs ORDER BY created_at DESC LIMIT 200`
      );
      return rows.map((r) => ({
        id: r.id,
        actor: r.actor,
        action: r.action,
        target: r.target,
        timestamp: formatTimestampLabel(r.created_at)
      }));
    },

    ...adminFinanceMethods,
    ...paymentGatewayMethods
  };
}
