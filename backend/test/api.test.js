import assert from "node:assert/strict";
import crypto from "node:crypto";
import { after, before, test } from "node:test";
import { loadConfig } from "../src/config.js";
import { generateId, hashSecret, normalizeContactKey, verifySecret } from "../src/crypto/security.js";
import { createApp } from "../src/http/createApp.js";
import { createOtpDispatcher } from "../src/services/otpProvider.js";

function createInMemoryStore() {
  const users = new Map();
  const sessions = new Map();
  const settings = new Map();
  const otps = [];
  const admins = new Map();
  const adminSessions = new Map();
  const auditLogs = [];
  const markets = new Map([
    [
      "mkt-1",
      {
        id: "mkt-1",
        market_name: "ANMOL MORNING",
        open_time: "10:20 AM",
        close_time: "12:00 PM",
        result_display: "--- - -- - ---",
        is_open: true,
        chart_rows: [["Dec 05", "--- - -- - ---"]]
      }
    ]
  ]);
  const announcements = [
    {
      id: "ANN-1",
      title: "Official Schedule",
      summary: "Daily schedules active",
      fullContent: "Daily schedules active",
      badge: "OFFICIAL",
      timestamp: "05/12/2026 • 10:00 AM",
      isPinned: true
    }
  ];
  const notifications = [];
  const notifReads = new Set();
  const fcmTokens = [];
  const tickets = [];

  const adminId = crypto.randomUUID();
  admins.set(adminId, {
    id: adminId,
    admin_id: "ADM-ROOT",
    full_name: "Chief Admin",
    email: "admin@royalclub.test",
    password_hash: hashSecret("AdminPass123!"),
    role_label: "Super Admin",
    is_active: true,
    last_login_at: null
  });

  return {
    async findUserByIdentifier(raw) {
      const clean = String(raw ?? "").trim();
      const digits = clean.replace(/\D/g, "");
      const last10 = digits.length > 10 ? digits.slice(-10) : digits;
      for (const u of users.values()) {
        if (
          (u.email && u.email.toLowerCase() === clean.toLowerCase()) ||
          (u.username && u.username.toLowerCase() === clean.toLowerCase()) ||
          u.phone === clean ||
          (digits && (u.phone_digits === digits || u.phone_digits.slice(-10) === last10))
        ) {
          return { ...u };
        }
      }
      return null;
    },

    async findUserById(id) {
      const u = users.get(id);
      return u ? { ...u } : null;
    },

    async checkUserDuplicates({ phoneDigits, username, email, excludeUserId = null }) {
      const last10 = phoneDigits.length > 10 ? phoneDigits.slice(-10) : phoneDigits;
      for (const u of users.values()) {
        if (excludeUserId && u.id === excludeUserId) continue;
        if (
          (phoneDigits && (u.phone_digits === phoneDigits || u.phone_digits.slice(-10) === last10)) ||
          (username && u.username && u.username.toLowerCase() === username.toLowerCase()) ||
          (email && u.email && u.email.toLowerCase() === email.toLowerCase())
        ) {
          return u;
        }
      }
      return null;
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
      const id = crypto.randomUUID();
      const user = {
        id,
        member_id: memberId,
        full_name: fullName,
        username: username || null,
        email: email || null,
        phone,
        phone_digits: phoneDigits,
        referral_code: referralCode || null,
        password_hash: passwordHash,
        tier: "ROYAL_GOLD",
        member_since: "2026",
        status: "Active",
        status_label: "Active Membership",
        security_score: 85,
        is_email_verified: false,
        is_phone_verified: isPhoneVerified,
        wallet_balance: 0,
        mpin_hash: null,
        mpin_failed_attempts: 0,
        mpin_locked_out: false,
        failed_login_attempts: 0,
        login_locked_until: null,
        last_active_at: new Date()
      };
      users.set(id, user);
      settings.set(id, { biometricEnabled: false });
      return { ...user };
    },

    async recordLoginFailure(userId, maxAttempts, lockMinutes) {
      const u = users.get(userId);
      u.failed_login_attempts += 1;
      if (u.failed_login_attempts >= maxAttempts) {
        u.login_locked_until = new Date(Date.now() + lockMinutes * 60_000);
      }
      return {
        failed_login_attempts: u.failed_login_attempts,
        login_locked_until: u.login_locked_until
      };
    },

    async clearLoginFailuresOnSuccess(userId) {
      const u = users.get(userId);
      u.failed_login_attempts = 0;
      u.login_locked_until = null;
      u.mpin_failed_attempts = 0;
      u.mpin_locked_out = false;
      u.last_active_at = new Date();
      return { ...u };
    },

    async createUserSession({
      userId,
      accessTokenHash,
      refreshTokenHash,
      accessExpiresAt,
      refreshExpiresAt
    }) {
      const id = crypto.randomUUID();
      const s = {
        id,
        user_id: userId,
        access_token_hash: accessTokenHash,
        refresh_token_hash: refreshTokenHash,
        access_expires_at: accessExpiresAt,
        refresh_expires_at: refreshExpiresAt,
        revoked_at: null
      };
      sessions.set(id, s);
      return s;
    },

    async findActiveSessionByAccessTokenHash(hash) {
      const now = Date.now();
      for (const s of sessions.values()) {
        if (s.access_token_hash === hash && !s.revoked_at && s.access_expires_at.getTime() > now) {
          const u = users.get(s.user_id);
          return { ...s, ...u, id: s.id, user_id: u.id };
        }
      }
      return null;
    },

    async findActiveSessionByRefreshTokenHash(hash) {
      const now = Date.now();
      for (const s of sessions.values()) {
        if (s.refresh_token_hash === hash && !s.revoked_at && s.refresh_expires_at.getTime() > now) {
          const u = users.get(s.user_id);
          return { ...s, ...u, id: s.id, user_id: u.id };
        }
      }
      return null;
    },

    async rotateUserSessionTokens({
      sessionId,
      accessTokenHash,
      refreshTokenHash,
      accessExpiresAt,
      refreshExpiresAt
    }) {
      const s = sessions.get(sessionId);
      if (!s || s.revoked_at) return null;
      s.access_token_hash = accessTokenHash;
      s.refresh_token_hash = refreshTokenHash;
      s.access_expires_at = accessExpiresAt;
      s.refresh_expires_at = refreshExpiresAt;
      return s;
    },

    async revokeSessionByTokens({ accessTokenHash, refreshTokenHash }) {
      for (const s of sessions.values()) {
        if (
          !s.revoked_at &&
          ((accessTokenHash && s.access_token_hash === accessTokenHash) ||
            (refreshTokenHash && s.refresh_token_hash === refreshTokenHash))
        ) {
          s.revoked_at = new Date();
        }
      }
    },

    async revokeAllUserSessions(userId) {
      for (const s of sessions.values()) {
        if (s.user_id === userId && !s.revoked_at) s.revoked_at = new Date();
      }
    },

    async setUserMpin(userId, mpinHash) {
      const u = users.get(userId);
      u.mpin_hash = mpinHash;
      u.mpin_failed_attempts = 0;
      u.mpin_locked_out = false;
      u.security_score = Math.max(u.security_score, 95);
      return { ...u };
    },

    async recordMpinFailure(userId, maxAttempts) {
      const u = users.get(userId);
      u.mpin_failed_attempts += 1;
      if (u.mpin_failed_attempts >= maxAttempts) {
        u.mpin_locked_out = true;
        u.mpin_hash = null;
        await this.revokeAllUserSessions(userId);
      }
      return {
        mpin_failed_attempts: u.mpin_failed_attempts,
        mpin_locked_out: u.mpin_locked_out
      };
    },

    async resetMpinFailures(userId) {
      const u = users.get(userId);
      u.mpin_failed_attempts = 0;
      u.mpin_locked_out = false;
    },

    async updateUserProfile(userId, { fullName, email, phone, phoneDigits }) {
      const u = users.get(userId);
      u.full_name = fullName;
      u.email = email || null;
      if (phone) u.phone = phone;
      if (phoneDigits) u.phone_digits = phoneDigits;
      return { ...u };
    },

    async upsertUserSettings(userId, next) {
      settings.set(userId, { ...(settings.get(userId) ?? {}), ...next });
    },

    async getLatestOtpForContact(contactKey, flowType) {
      const matches = otps.filter(
        (o) => o.contact_key === normalizeContactKey(contactKey) && o.flow_type === flowType
      );
      return matches.at(-1) ?? null;
    },

    async createOtpChallenge({ contactKey, flowType, otpHash, otpSalt, expiresAt, maxAttempts }) {
      const row = {
        id: crypto.randomUUID(),
        contact_key: contactKey,
        flow_type: flowType,
        otp_hash: otpHash,
        otp_salt: otpSalt,
        attempts: 0,
        max_attempts: maxAttempts,
        last_sent_at: new Date(),
        expires_at: expiresAt,
        used_at: null
      };
      otps.push(row);
      return row;
    },

    async deleteOtpChallenge(id) {
      const idx = otps.findIndex((o) => o.id === id);
      if (idx >= 0) otps.splice(idx, 1);
    },

    async incrementOtpAttempts(id) {
      const o = otps.find((item) => item.id === id);
      o.attempts += 1;
      return { attempts: o.attempts, max_attempts: o.max_attempts };
    },

    async markOtpUsed(id) {
      const o = otps.find((item) => item.id === id);
      if (o) o.used_at = new Date();
    },

    async markUserPhoneOrEmailVerified(userId, contact) {
      const u = users.get(userId);
      if (String(contact).includes("@")) u.is_email_verified = true;
      else u.is_phone_verified = true;
      return { ...u };
    },

    async resetUserPassword(userId, passwordHash) {
      const u = users.get(userId);
      u.password_hash = passwordHash;
      u.failed_login_attempts = 0;
      u.login_locked_until = null;
      await this.revokeAllUserSessions(userId);
    },

    async getMarkets() {
      return [...markets.values()].map((m) => ({
        id: m.id,
        marketName: m.market_name,
        openTime: m.open_time,
        closeTime: m.close_time,
        resultDisplay: m.result_display,
        isOpen: m.is_open,
        chartRows: m.chart_rows
      }));
    },

    async getAnnouncements() {
      return [...announcements];
    },

    async getNotificationsForUser(userId) {
      return notifications
        .filter((n) => n.user_id === null || n.user_id === userId)
        .map((n) => ({
          id: n.id,
          title: n.title,
          description: n.description,
          category: n.category,
          dateLabel: n.dateLabel,
          timeLabel: n.timeLabel,
          isRead: notifReads.has(`${n.id}:${userId}`)
        }));
    },

    async markNotificationRead(userId, notificationId) {
      const exists = notifications.some(
        (n) => n.id === notificationId && (n.user_id === null || n.user_id === userId)
      );
      if (!exists) return false;
      notifReads.add(`${notificationId}:${userId}`);
      return true;
    },

    async upsertFcmToken(data) {
      fcmTokens.push(data);
    },

    async getSupportTicketsForUser(userId) {
      return tickets.filter((t) => t.userId === userId).map(({ userId: _u, ...rest }) => rest);
    },

    async createSupportTicket({ userId, subject, category, priority, message }) {
      const t = {
        id: generateId("TKT"),
        userId,
        subject,
        category,
        priority,
        message,
        status: "OPEN",
        createdAt: "05/12/2026 • 10:05 AM"
      };
      tickets.unshift(t);
      const { userId: _u, ...dto } = t;
      return dto;
    },

    async findAdminByEmail(email) {
      for (const a of admins.values()) {
        if (a.email.toLowerCase() === email.toLowerCase()) return { ...a };
      }
      return null;
    },

    async createAdminSession({ adminPk, accessTokenHash, expiresAt }) {
      const a = admins.get(adminPk);
      a.last_login_at = new Date();
      adminSessions.set(accessTokenHash, { adminPk, accessTokenHash, expiresAt, revoked: false });
      return { ...a };
    },

    async findActiveAdminSession(accessTokenHash) {
      const s = adminSessions.get(accessTokenHash);
      if (!s || s.revoked || s.expiresAt.getTime() <= Date.now()) return null;
      return { ...admins.get(s.adminPk) };
    },

    async revokeAdminSession(accessTokenHash) {
      const s = adminSessions.get(accessTokenHash);
      if (s) s.revoked = true;
    },

    async adminListUsers() {
      return [...users.values()].map((u) => ({
        id: u.id,
        fullName: u.full_name,
        phone: u.phone,
        tier: u.tier,
        status: u.status,
        lastActive: "Just now"
      }));
    },

    async adminUpdateUserStatus(idOrMemberId, nextStatus, actorName) {
      let target = null;
      for (const u of users.values()) {
        if (u.id === idOrMemberId || u.member_id === idOrMemberId) {
          target = u;
          break;
        }
      }
      if (!target) return null;
      target.status = nextStatus;
      target.status_label = nextStatus === "Suspended" ? "Suspended" : "Active Membership";
      if (nextStatus === "Suspended") {
        await this.revokeAllUserSessions(target.id);
      }
      auditLogs.unshift({
        id: generateId("AUD"),
        actor: actorName,
        action: `Updated Member Status -> ${nextStatus}`,
        target: target.member_id,
        timestamp: "Just now"
      });
      return {
        id: target.id,
        fullName: target.full_name,
        phone: target.phone,
        tier: target.tier,
        status: target.status,
        lastActive: "Just now"
      };
    },

    async adminUpdateMarket(marketId, { resultDisplay, isOpen }, actorName) {
      const m = markets.get(marketId);
      if (!m) return null;
      m.result_display = resultDisplay;
      m.is_open = isOpen;
      m.chart_rows[0] = ["Dec 05", resultDisplay];
      auditLogs.unshift({
        id: generateId("AUD"),
        actor: actorName,
        action: `Updated Market Result (${resultDisplay})`,
        target: m.market_name,
        timestamp: "Just now"
      });
      return {
        id: m.id,
        marketName: m.market_name,
        openTime: m.open_time,
        closeTime: m.close_time,
        resultDisplay: m.result_display,
        isOpen: m.is_open,
        chartRows: m.chart_rows
      };
    },

    async adminCreateAnnouncement({ title, summary, badge }, actorName) {
      const a = {
        id: generateId("ANN"),
        title,
        summary,
        fullContent: summary,
        badge: badge || "ADMIN",
        timestamp: "Just now",
        isPinned: false
      };
      announcements.unshift(a);
      auditLogs.unshift({
        id: generateId("AUD"),
        actor: actorName,
        action: "Published Announcement",
        target: title,
        timestamp: "Just now"
      });
      return a;
    },

    async adminBroadcastNotification({ title, body, category }, actorName) {
      const id = generateId("NTF");
      notifications.unshift({
        id,
        user_id: null,
        title,
        description: body,
        category,
        dateLabel: "05/12/2026",
        timeLabel: "10:10 AM"
      });
      auditLogs.unshift({
        id: generateId("AUD"),
        actor: actorName,
        action: `Broadcast Notification (${category})`,
        target: title,
        timestamp: "Just now"
      });
      return id;
    },

    async recordAdminAudit({ actor, action, target }) {
      auditLogs.unshift({ id: generateId("AUD"), actor, action, target, timestamp: "Just now" });
    },

    async adminListAuditLogs() {
      return [...auditLogs];
    }
  };
}

let server;
let baseUrl;
const deliveredOtps = [];

before(async () => {
  const config = loadConfig({ port: 0, otpProvider: "none" });
  const store = createInMemoryStore();
  const otpDispatcher = {
    isConfigured: () => true,
    async sendOtp(payload) {
      deliveredOtps.push(payload);
    }
  };
  const app = createApp({ store, config, otpDispatcher });
  await new Promise((resolve) => {
    server = app.listen(0, "127.0.0.1", () => {
      const { port } = server.address();
      baseUrl = `http://127.0.0.1:${port}`;
      resolve();
    });
  });
});

after(async () => {
  if (server) await new Promise((resolve) => server.close(resolve));
});

async function api(path, { method = "GET", body, token } = {}) {
  const headers = { Accept: "application/json" };
  if (body !== undefined) headers["Content-Type"] = "application/json";
  if (token) headers.Authorization = `Bearer ${token}`;
  const res = await fetch(`${baseUrl}${path}`, {
    method,
    headers,
    body: body !== undefined ? JSON.stringify(body) : undefined
  });
  const json = await res.json();
  return { status: res.status, json };
}

test("unconfigured OTP dispatcher cleanly returns 503 with zero fake fallback", async () => {
  const dispatcher = createOtpDispatcher(loadConfig({ otpProvider: "none" }));
  assert.equal(dispatcher.isConfigured(), false);
  await assert.rejects(() => dispatcher.sendOtp({ recipient: "9876543210", otp: "123456", flowType: "PHONE_LOGIN" }), {
    statusCode: 503
  });
});

test("full member signup, direct login.php, session.php, MPIN 5-strike lock, OTP reset, and admin flow", async () => {
  // 1. Signup
  const signup = await api("/signup.php", {
    method: "POST",
    body: {
      full_name: "Karan Singh",
      phone: "9876543210",
      username: "karanking",
      email: "karan@example.com",
      password: "Password123!"
    }
  });
  assert.equal(signup.status, 201);
  assert.equal(signup.json.success, true);
  assert.ok(signup.json.token.startsWith("rcp_acc_"));
  assert.ok(signup.json.refresh_token.startsWith("rcp_ref_"));
  assert.equal(signup.json.user.full_name, "Karan Singh");

  // Duplicate signup -> 409
  const dup = await api("/signup.php", {
    method: "POST",
    body: {
      full_name: "Karan Duplicate",
      phone: "+91 9876543210",
      password: "Password123!"
    }
  });
  assert.equal(dup.status, 409);

  // 2. Direct login without OTP via username and phone
  const login = await api("/login.php", {
    method: "POST",
    body: { login_id: "karanking", password: "Password123!" }
  });
  assert.equal(login.status, 200);
  const accessToken = login.json.token;
  const refreshToken = login.json.refresh_token;

  // Protected GET /session.php
  const sessionUnauth = await api("/session.php");
  assert.equal(sessionUnauth.status, 401);

  const sessionOk = await api("/session.php", { token: accessToken });
  assert.equal(sessionOk.status, 200);
  assert.equal(sessionOk.json.authenticated, true);
  assert.equal(sessionOk.json.user.phone, "9876543210");

  // 3. Token refresh rotation
  const refreshed = await api("/session.php", {
    method: "POST",
    body: { action: "refresh", refresh_token: refreshToken }
  });
  assert.equal(refreshed.status, 200);
  assert.notEqual(refreshed.json.token, accessToken);
  const rotatedAccess = refreshed.json.token;

  // 4. MPIN setup & verification + 5-strike lock
  const setMpin = await api("/session.php", {
    method: "POST",
    token: rotatedAccess,
    body: { action: "set_mpin", mpin: "2580" }
  });
  assert.equal(setMpin.status, 200);

  const verifyMpinOk = await api("/session.php", {
    method: "POST",
    token: rotatedAccess,
    body: { action: "verify_mpin", mpin: "2580" }
  });
  assert.equal(verifyMpinOk.status, 200);
  const postMpinToken = verifyMpinOk.json.token;

  for (let i = 1; i <= 4; i++) {
    const fail = await api("/session.php", {
      method: "POST",
      token: postMpinToken,
      body: { action: "verify_mpin", mpin: "9999" }
    });
    assert.equal(fail.status, 401);
  }
  const fifthFail = await api("/session.php", {
    method: "POST",
    token: postMpinToken,
    body: { action: "verify_mpin", mpin: "9999" }
  });
  assert.equal(fifthFail.status, 423);

  // Active session must be revoked after 5th MPIN failure
  const revokedAfterLock = await api("/session.php", { token: postMpinToken });
  assert.equal(revokedAfterLock.status, 401);

  // 5. Re-login -> support ticket & FCM token (verifying Moshi camelCase keys)
  const relogin = await api("/login.php", {
    method: "POST",
    body: { login_id: "9876543210", password: "Password123!" }
  });
  assert.equal(relogin.status, 200);
  const memberToken = relogin.json.token;

  const createdTicket = await api("/support/tickets", {
    method: "POST",
    token: memberToken,
    body: {
      subject: "Need tier confirmation",
      category: "MEMBERSHIP",
      priority: "HIGH",
      message: "Checking my verified membership tier upgrade."
    }
  });
  assert.equal(createdTicket.status, 201);
  assert.equal(createdTicket.json.status, "OPEN");
  assert.ok("createdAt" in createdTicket.json);

  const fcmRes = await api("/notifications/fcm-token", {
    method: "POST",
    token: memberToken,
    body: { token: "fcm_device_abc", platform: "android", topics: ["rcp_general_announcements"] }
  });
  assert.equal(fcmRes.status, 200);

  // 6. Admin login -> market update, broadcast notification, member read, suspend member
  const adminLogin = await api("/admin/auth/login", {
    method: "POST",
    body: { adminEmail: "admin@royalclub.test", password: "AdminPass123!" }
  });
  assert.equal(adminLogin.status, 200);
  const adminToken = adminLogin.json.accessToken;
  assert.equal(adminLogin.json.admin.adminId, "ADM-ROOT");

  // Member token cannot call admin route -> 401
  const memberOnAdmin = await api("/admin/users", { token: memberToken });
  assert.equal(memberOnAdmin.status, 401);

  const marketPatch = await api("/admin/markets/mkt-1", {
    method: "PATCH",
    token: adminToken,
    body: { resultDisplay: "128 - 49 - 359", isOpen: false }
  });
  assert.equal(marketPatch.status, 200);
  assert.equal(marketPatch.json.marketName, "ANMOL MORNING");
  assert.equal(marketPatch.json.isOpen, false);

  const broadcast = await api("/admin/notifications/broadcast", {
    method: "POST",
    token: adminToken,
    body: { title: "Result Out", body: "Anmol Morning declared", category: "ANNOUNCEMENT" }
  });
  assert.equal(broadcast.status, 201);

  const notifs = await api("/notifications", { token: memberToken });
  assert.equal(notifs.status, 200);
  assert.equal(notifs.json.length, 1);
  assert.equal(notifs.json[0].isRead, false);

  const markRead = await api(`/notifications/${notifs.json[0].id}/read`, {
    method: "POST",
    token: memberToken
  });
  assert.equal(markRead.status, 200);

  // 7. Password reset via real OTP dispatch
  const reqReset = await api("/otp_auth.php", {
    method: "POST",
    body: { action: "forgot_password", contact: "9876543210" }
  });
  assert.equal(reqReset.status, 200);
  assert.equal(deliveredOtps.length, 1);
  const resetOtp = deliveredOtps[0].otp;

  const doReset = await api("/otp_auth.php", {
    method: "POST",
    body: {
      action: "reset_password",
      contact: "9876543210",
      otp: resetOtp,
      new_password: "NewPassword99!"
    }
  });
  assert.equal(doReset.status, 200);

  // Old token revoked after password reset
  const oldSession = await api("/session.php", { token: memberToken });
  assert.equal(oldSession.status, 401);

  // New password works
  const newLogin = await api("/login.php", {
    method: "POST",
    body: { login_id: "karan@example.com", password: "NewPassword99!" }
  });
  assert.equal(newLogin.status, 200);
});

test("verifySecret safely rejects null, legacy, empty, or malformed stored hashes without throwing", async () => {
  const validHash = hashSecret("Secret123!");
  assert.equal(verifySecret("Secret123!", validHash), true);
  assert.equal(verifySecret("Wrong123!", validHash), false);
  assert.equal(verifySecret("Secret123!", null), false);
  assert.equal(verifySecret("Secret123!", undefined), false);
  assert.equal(verifySecret("Secret123!", ""), false);
  assert.equal(verifySecret("Secret123!", "$2b$10$legacybcrypt"), false);
  assert.equal(verifySecret("Secret123!", "scrypt$saltonly$"), false);
  assert.equal(verifySecret("Secret123!", "scrypt$salt$not-hex!"), false);
  assert.equal(verifySecret("Secret123!", "scrypt$salt$abc"), false);
});

test("renflair OTP provider config & incorrect OTP returns Incorrect OTP Entered", async () => {
  const renflairDispatcher = createOtpDispatcher(
    loadConfig({ otpProvider: "renflair", renflairApiKey: "rf_test_key" })
  );
  assert.equal(renflairDispatcher.isConfigured(), true);

  const reqLoginOtp = await api("/otp_auth.php", {
    method: "POST",
    body: { action: "request_otp", phone: "9876543210", flow_type: "PHONE_LOGIN" }
  });
  assert.equal(reqLoginOtp.status, 200);

  const wrongVerify = await api("/otp_auth.php", {
    method: "POST",
    body: { action: "verify_otp", phone: "9876543210", otp: "000000", flow_type: "PHONE_LOGIN" }
  });
  assert.equal(wrongVerify.status, 401);
  assert.equal(wrongVerify.json.message, "Incorrect OTP Entered");
});

