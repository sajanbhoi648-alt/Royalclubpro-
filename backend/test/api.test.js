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
  const bids = [];
  const deposits = [];
  const withdrawals = [];
  const passbookEntries = [];
  let appConfig = {
    marqueeText: "Minimum Bid ₹10 • Maximum Bid ₹10000 • Welcome to ROYAL CLUB PRO",
    marqueeActive: true,
    homeBannerTitle: "ROYAL CLUB Pro",
    homeBannerSubtitle: "Welcome to Success",
    appVersion: "v1.0.0",
    supportPhone: "+91 9172264511",
    supportWhatsapp: "+91 9172264511",
    supportTelegram: "https://t.me/RoyalClubMatka",
    supportEmail: "support@royalclubpro.store",
    supportHours: "Mon – Sun • 08:00 AM – 11:30 PM IST (24/7 Priority Desk)",
    minBid: 10,
    maxBid: 10000,
    maintenanceMode: false,
    maintenanceMessage: "Scheduled maintenance in progress.",
    referralEnabled: true,
    referralBonusAmount: 50,
    referralBannerText: "Invite friends with your member code.",
    updatedAt: "08/12/2026 • 10:00 AM"
  };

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
  const viewerId = crypto.randomUUID();
  admins.set(viewerId, {
    id: viewerId,
    admin_id: "ADM-VIEW",
    full_name: "Audit Viewer",
    email: "viewer@royalclub.test",
    password_hash: hashSecret("ViewerPass123!"),
    role_label: "Viewer",
    is_active: true,
    last_login_at: null
  });

  markets.get("mkt-1").status_mode = "RUNNING_NOW";
  markets.get("mkt-1").play_enabled = true;
  markets.get("mkt-1").sort_order = 1;
  markets.get("mkt-1").declared_at = "";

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
        upi_id_or_phone: "",
        account_holder_name: "",
        bank_account_number: "",
        ifsc_code: "",
        bank_name: "",
        blocked_reason: "",
        mpin_hash: null,
        mpin_failed_attempts: 0,
        mpin_locked_out: false,
        failed_login_attempts: 0,
        login_locked_until: null,
        last_active_at: new Date(),
        created_at: new Date()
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
      return [...markets.values()]
        .sort((a, b) => (a.sort_order ?? 0) - (b.sort_order ?? 0))
        .map((m) => ({
          id: m.id,
          marketName: m.market_name,
          openTime: m.open_time,
          closeTime: m.close_time,
          resultDisplay: m.result_display,
          isOpen: m.is_open,
          statusMode: m.status_mode ?? "RUNNING_NOW",
          playEnabled: m.play_enabled ?? m.is_open,
          sortOrder: m.sort_order ?? 0,
          declaredAt: m.declared_at ?? "",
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
        adminReply: "",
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

    async adminListUsersDetailed(search = "", status = "") {
      const q = search.toLowerCase();
      return [...users.values()]
        .filter((u) => {
          const matchQ =
            !q ||
            u.full_name.toLowerCase().includes(q) ||
            u.phone.toLowerCase().includes(q) ||
            u.member_id.toLowerCase().includes(q) ||
            (u.email ?? "").toLowerCase().includes(q);
          const matchS = !status || u.status.toLowerCase() === status.toLowerCase();
          return matchQ && matchS;
        })
        .map((u) => {
          const uBids = bids.filter((b) => b.userId === u.id);
          return {
            id: u.id,
            memberId: u.member_id,
            fullName: u.full_name,
            email: u.email ?? "",
            phone: u.phone,
            tier: u.tier,
            status: u.status,
            walletBalance: u.wallet_balance,
            totalBidsCount: uBids.length,
            totalBidAmount: uBids.reduce((s, b) => s + b.amount, 0),
            referralCode: u.referral_code ?? "",
            blockedReason: u.blocked_reason ?? "",
            lastActive: "Just now"
          };
        });
    },

    async adminUpdateUserStatus(idOrMemberId, nextStatus, actorName, reason = "") {
      let target = null;
      for (const u of users.values()) {
        if (u.id === idOrMemberId || u.member_id === idOrMemberId) {
          target = u;
          break;
        }
      }
      if (!target) return null;
      target.status = nextStatus;
      target.status_label =
        nextStatus === "Blocked"
          ? "Blocked"
          : nextStatus === "Suspended"
            ? "Suspended"
            : "Active Membership";
      target.blocked_reason = nextStatus === "Active" ? "" : reason;
      if (nextStatus === "Suspended" || nextStatus === "Blocked") {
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
        memberId: target.member_id,
        fullName: target.full_name,
        email: target.email ?? "",
        phone: target.phone,
        tier: target.tier,
        status: target.status,
        walletBalance: target.wallet_balance,
        totalBidsCount: bids.filter((b) => b.userId === target.id).length,
        totalBidAmount: bids.filter((b) => b.userId === target.id).reduce((s, b) => s + b.amount, 0),
        referralCode: target.referral_code ?? "",
        blockedReason: target.blocked_reason ?? "",
        lastActive: "Just now"
      };
    },

    async adminUpdateMarket(marketId, patch, actorName) {
      const m = markets.get(marketId);
      if (!m) return null;
      if (patch.marketName !== undefined) m.market_name = patch.marketName.toUpperCase();
      if (patch.openTime !== undefined) m.open_time = patch.openTime;
      if (patch.closeTime !== undefined) m.close_time = patch.closeTime;
      if (patch.resultDisplay !== undefined) m.result_display = patch.resultDisplay;
      if (patch.isOpen !== undefined) m.is_open = patch.isOpen;
      if (patch.statusMode !== undefined) m.status_mode = patch.statusMode;
      if (patch.playEnabled !== undefined) m.play_enabled = patch.playEnabled;
      if (patch.sortOrder !== undefined) m.sort_order = patch.sortOrder;
      if (patch.resultDisplay !== undefined) {
        m.declared_at = "Dec 08 • 11:00 AM";
        m.chart_rows[0] = ["Dec 05", patch.resultDisplay];
      }
      auditLogs.unshift({
        id: generateId("AUD"),
        actor: actorName,
        action: `Updated Market (${m.result_display})`,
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
        statusMode: m.status_mode,
        playEnabled: m.play_enabled,
        sortOrder: m.sort_order,
        declaredAt: m.declared_at,
        chartRows: m.chart_rows
      };
    },

    async adminCreateMarket({ marketName, openTime, closeTime, statusMode, playEnabled, isOpen, sortOrder }, actorName) {
      for (const existing of markets.values()) {
        if (existing.market_name.toUpperCase() === marketName.toUpperCase()) {
          const err = new Error("Duplicate market");
          err.statusCode = 409;
          throw err;
        }
      }
      const id = `mkt-${generateId("M").toLowerCase()}`;
      const m = {
        id,
        market_name: marketName.toUpperCase(),
        open_time: openTime,
        close_time: closeTime,
        result_display: "--- - -- - ---",
        is_open: Boolean(isOpen),
        status_mode: statusMode ?? "RUNNING_NOW",
        play_enabled: Boolean(playEnabled ?? true),
        sort_order: Number(sortOrder ?? 99),
        declared_at: "",
        chart_rows: [["Dec 08", "--- - -- - ---"]]
      };
      markets.set(id, m);
      auditLogs.unshift({ id: generateId("AUD"), actor: actorName, action: "Created Market", target: m.market_name, timestamp: "Just now" });
      return (await this.getMarkets()).find((x) => x.id === id);
    },

    async adminReorderMarkets(orderedIds, actorName) {
      orderedIds.forEach((id, idx) => {
        const m = markets.get(id);
        if (m) m.sort_order = idx + 1;
      });
      auditLogs.unshift({ id: generateId("AUD"), actor: actorName, action: "Reordered Markets", target: `${orderedIds.length} markets`, timestamp: "Just now" });
      return this.getMarkets();
    },

    async adminUpdateMarketCharts(marketId, rowsInput, actorName) {
      const m = markets.get(marketId);
      if (!m) return null;
      m.chart_rows = rowsInput.map((r) => [String(r.dateLabel).trim(), String(r.resultDisplay).trim()]);
      auditLogs.unshift({ id: generateId("AUD"), actor: actorName, action: `Updated Chart Rows (${m.chart_rows.length})`, target: m.market_name, timestamp: "Just now" });
      return (await this.getMarkets()).find((x) => x.id === marketId);
    },

    async getAppConfig() {
      return { ...appConfig };
    },

    async adminUpdateAppConfig(patch, actorName) {
      appConfig = { ...appConfig, ...patch, updatedAt: "Just now" };
      auditLogs.unshift({ id: generateId("AUD"), actor: actorName, action: "Updated Platform Config", target: `minBid=${appConfig.minBid}`, timestamp: "Just now" });
      return { ...appConfig };
    },

    async updateUserPayoutDetails(userId, details) {
      const u = users.get(userId);
      u.upi_id_or_phone = details.upiIdOrPhone ?? "";
      u.account_holder_name = details.accountHolderName ?? "";
      u.bank_account_number = details.bankAccountNumber ?? "";
      u.ifsc_code = details.ifscCode ?? "";
      u.bank_name = details.bankName ?? "";
      return { ...details };
    },

    async listUserBids(userId) {
      return bids.filter((b) => b.userId === userId);
    },

    async placeMemberBids(userId, { marketId, marketName, sessionLabel, bids: inputBids }) {
      if (appConfig.maintenanceMode) {
        const err = new Error(appConfig.maintenanceMessage);
        err.statusCode = 503;
        throw err;
      }
      const m = [...markets.values()].find((x) => x.id === marketId || x.market_name.toUpperCase() === marketName.toUpperCase());
      if (!m) {
        const err = new Error("Market not found.");
        err.statusCode = 404;
        throw err;
      }
      if (!m.is_open || !m.play_enabled || m.status_mode === "PAUSED" || m.status_mode === "CLOSED_FOR_TODAY") {
        const err = new Error("Market closed for bidding.");
        err.statusCode = 409;
        throw err;
      }
      for (const b of inputBids) {
        if (Number(b.amount) < appConfig.minBid || Number(b.amount) > appConfig.maxBid) {
          const err = new Error(`Bid must be between ₹${appConfig.minBid} and ₹${appConfig.maxBid}`);
          err.statusCode = 400;
          throw err;
        }
      }
      const totalCost = inputBids.reduce((s, b) => s + Number(b.amount), 0);
      const u = users.get(userId);
      if (totalCost > u.wallet_balance) {
        const err = new Error("Insufficient balance.");
        err.statusCode = 400;
        throw err;
      }
      const outBids = [];
      const outPass = [];
      for (const item of inputBids) {
        const amt = Number(item.amount);
        const before = u.wallet_balance;
        const after = before - amt;
        u.wallet_balance = after;
        const bid = {
          id: generateId("BID"),
          userId,
          marketId: m.id,
          marketName: m.market_name,
          sessionLabel,
          referenceValue: String(item.number),
          dateLabel: "08/12/2026 • 10:00 AM",
          statusLabel: "PLACED",
          gameType: item.gameType || "Single Digit",
          numberValue: String(item.number),
          amount: amt,
          multiplier: Number(item.multiplier ?? 95),
          payoutAmount: 0,
          createdAt: "Just now"
        };
        bids.unshift(bid);
        outBids.push(bid);
        const p = {
          id: generateId("TXN"),
          userId,
          title: `Bid (${m.market_name})`,
          referenceCode: bid.id,
          dateTimeLabel: "Just now",
          categoryLabel: "DEBIT",
          transactionType: "BID",
          gameType: bid.gameType,
          session: sessionLabel,
          numberValue: bid.numberValue,
          isDebit: true,
          amount: amt,
          balanceBefore: before,
          balanceAfter: after
        };
        passbookEntries.unshift(p);
        outPass.push(p);
      }
      return { walletBalance: u.wallet_balance, bids: outBids, passbookEntries: outPass };
    },

    async listUserDeposits(userId) {
      return deposits.filter((d) => d.userId === userId);
    },

    async createMemberDeposit(userId, { amount, method, referenceCode = "", proofNote = "" }) {
      const dep = {
        id: generateId("DEP"),
        userId,
        method,
        amount: Number(amount),
        status: "PENDING",
        referenceCode,
        proofNote,
        adminNote: "",
        timestamp: "Just now"
      };
      deposits.unshift(dep);
      return dep;
    },

    async listUserWithdrawals(userId) {
      return withdrawals.filter((w) => w.userId === userId);
    },

    async createMemberWithdrawal(userId, { amount, method, destination }) {
      const u = users.get(userId);
      const amt = Number(amount);
      if (amt > u.wallet_balance) {
        const err = new Error("Insufficient balance.");
        err.statusCode = 400;
        throw err;
      }
      const before = u.wallet_balance;
      const after = before - amt;
      u.wallet_balance = after;
      const w = {
        id: generateId("WDR"),
        userId,
        destination,
        method,
        payoutDetails: `${method}: ${destination}`,
        amount: amt,
        status: "PENDING",
        adminNote: "",
        timestamp: "Just now"
      };
      withdrawals.unshift(w);
      const p = {
        id: generateId("TXN"),
        userId,
        title: "Withdrawal Request",
        referenceCode: w.id,
        dateTimeLabel: "Just now",
        categoryLabel: "DEBIT",
        transactionType: "WITHDRAWAL",
        gameType: method,
        session: "WALLET",
        numberValue: w.id,
        isDebit: true,
        amount: amt,
        balanceBefore: before,
        balanceAfter: after
      };
      passbookEntries.unshift(p);
      return { walletBalance: after, withdrawal: w, passbookEntry: p };
    },

    async listUserPassbook(userId) {
      return passbookEntries.filter((p) => p.userId === userId);
    },

    async getUserReferralStats(userId) {
      const u = users.get(userId);
      const totalReferred = [...users.values()].filter(
        (other) => other.referral_code && other.referral_code.toUpperCase() === u.member_id.toUpperCase()
      ).length;
      return {
        referralCode: u.member_id,
        totalReferred,
        referralEnabled: appConfig.referralEnabled,
        bonusAmount: appConfig.referralBonusAmount,
        bannerText: appConfig.referralBannerText
      };
    },

    async adminGetSummary() {
      const allUsers = [...users.values()];
      const pendDep = deposits.filter((d) => d.status === "PENDING");
      const pendWdr = withdrawals.filter((w) => w.status === "PENDING");
      const liveMkts = [...markets.values()].filter((m) => m.is_open && m.status_mode !== "PAUSED");
      return {
        totalUsers: allUsers.length,
        activeUsers: allUsers.filter((u) => u.status === "Active").length,
        totalWalletBalance: allUsers.reduce((s, u) => s + u.wallet_balance, 0),
        pendingDepositsCount: pendDep.length,
        pendingDepositsAmount: pendDep.reduce((s, d) => s + d.amount, 0),
        pendingWithdrawalsCount: pendWdr.length,
        pendingWithdrawalsAmount: pendWdr.reduce((s, w) => s + w.amount, 0),
        todayBidsCount: bids.length,
        todayBidsAmount: bids.reduce((s, b) => s + b.amount, 0),
        liveMarketsCount: liveMkts.length,
        totalMarketsCount: markets.size,
        openSupportTicketsCount: tickets.filter((t) => t.status !== "RESOLVED").length
      };
    },

    async adminListBids({ market = "", date = "", user = "", status = "" }) {
      return bids
        .map((b) => {
          const u = users.get(b.userId);
          return { ...b, memberId: u?.member_id ?? "", userName: u?.full_name ?? "", userPhone: u?.phone ?? "", settledBy: b.settledBy ?? "" };
        })
        .filter((b) =>
          (!market || b.marketName.toUpperCase().includes(market.toUpperCase())) &&
          (!date || b.dateLabel.includes(date)) &&
          (!user || b.userName.toLowerCase().includes(user.toLowerCase()) || b.memberId.toLowerCase().includes(user.toLowerCase())) &&
          (!status || b.statusLabel.toUpperCase() === status.toUpperCase())
        );
    },

    async adminSettleBid(bidId, { outcome, payoutAmount }, actorName) {
      const b = bids.find((x) => x.id === bidId);
      if (!b) return { notFound: true };
      if (b.statusLabel !== "PLACED" && b.statusLabel !== "PENDING") return { conflict: "Already settled" };
      const u = users.get(b.userId);
      const payout =
        outcome === "WON"
          ? (payoutAmount ?? b.amount * b.multiplier)
          : outcome === "REFUNDED"
            ? b.amount
            : 0;
      if (payout > 0 && u) {
        const before = u.wallet_balance;
        u.wallet_balance += payout;
        passbookEntries.unshift({
          id: generateId("TXN"),
          userId: u.id,
          title: outcome === "WON" ? `Win Payout (${b.marketName})` : "Bid Refund",
          referenceCode: b.id,
          dateTimeLabel: "Just now",
          categoryLabel: "CREDIT",
          transactionType: outcome === "WON" ? "WIN" : "REFUND",
          gameType: b.gameType,
          session: b.sessionLabel,
          numberValue: b.numberValue,
          isDebit: false,
          amount: payout,
          balanceBefore: before,
          balanceAfter: u.wallet_balance
        });
      }
      b.statusLabel = outcome;
      b.payoutAmount = payout;
      b.settledBy = actorName;
      auditLogs.unshift({ id: generateId("AUD"), actor: actorName, action: `Settled Bid -> ${outcome}`, target: b.id, timestamp: "Just now" });
      return { bid: { ...b, memberId: u?.member_id ?? "", userName: u?.full_name ?? "", userPhone: u?.phone ?? "" } };
    },

    async adminBulkSettleMarketBids(marketIdOrName, { jodi }, actorName) {
      const m = markets.get(marketIdOrName) ?? [...markets.values()].find((x) => x.market_name === marketIdOrName);
      if (!m) return null;
      let wonCount = 0;
      let lostCount = 0;
      let totalPayout = 0;
      const targets = bids.filter((b) => b.marketName === m.market_name && (b.statusLabel === "PLACED" || b.statusLabel === "PENDING"));
      for (const b of targets) {
        const openD = jodi?.[0] ?? "";
        const isWin = b.numberValue === openD || b.numberValue === jodi;
        if (isWin) {
          wonCount += 1;
          const p = b.amount * b.multiplier;
          totalPayout += p;
          const u = users.get(b.userId);
          const before = u.wallet_balance;
          u.wallet_balance += p;
          passbookEntries.unshift({
            id: generateId("TXN"),
            userId: u.id,
            title: `Win Payout (${m.market_name})`,
            referenceCode: b.id,
            dateTimeLabel: "Just now",
            categoryLabel: "CREDIT",
            transactionType: "WIN",
            gameType: b.gameType,
            session: b.sessionLabel,
            numberValue: b.numberValue,
            isDebit: false,
            amount: p,
            balanceBefore: before,
            balanceAfter: u.wallet_balance
          });
          b.statusLabel = "WON";
          b.payoutAmount = p;
        } else {
          lostCount += 1;
          b.statusLabel = "LOST";
          b.payoutAmount = 0;
        }
      }
      auditLogs.unshift({ id: generateId("AUD"), actor: actorName, action: `Bulk Settled Bids (${wonCount}W/${lostCount}L)`, target: m.market_name, timestamp: "Just now" });
      return { settledCount: targets.length, wonCount, lostCount, totalPayout };
    },

    async adminListDeposits({ status = "", search = "" }) {
      return deposits
        .map((d) => {
          const u = users.get(d.userId);
          return { ...d, memberId: u?.member_id ?? "", userName: u?.full_name ?? "", userPhone: u?.phone ?? "", reviewedBy: d.reviewedBy ?? "" };
        })
        .filter((d) => (!status || d.status === status) && (!search || d.userName.toLowerCase().includes(search.toLowerCase()) || d.id.toLowerCase().includes(search.toLowerCase())));
    },

    async adminReviewDeposit(depositId, { action, adminNote = "" }, actorName) {
      const d = deposits.find((x) => x.id === depositId);
      if (!d) return { notFound: true };
      if (d.status !== "PENDING") return { conflict: "Already reviewed" };
      d.status = action === "APPROVE" ? "APPROVED" : "REJECTED";
      d.adminNote = adminNote;
      d.reviewedBy = actorName;
      const u = users.get(d.userId);
      if (d.status === "APPROVED" && u) {
        const before = u.wallet_balance;
        u.wallet_balance += d.amount;
        passbookEntries.unshift({
          id: generateId("TXN"),
          userId: u.id,
          title: `Deposit Approved (${d.method})`,
          referenceCode: d.referenceCode || d.id,
          dateTimeLabel: "Just now",
          categoryLabel: "CREDIT",
          transactionType: "DEPOSIT",
          gameType: d.method,
          session: "WALLET",
          numberValue: d.id,
          isDebit: false,
          amount: d.amount,
          balanceBefore: before,
          balanceAfter: u.wallet_balance
        });
      }
      auditLogs.unshift({ id: generateId("AUD"), actor: actorName, action: `Deposit ${d.status} (₹${d.amount})`, target: d.id, timestamp: "Just now" });
      return { deposit: { ...d, memberId: u?.member_id ?? "", userName: u?.full_name ?? "", userPhone: u?.phone ?? "" } };
    },

    async adminListWithdrawals({ status = "", search = "" }) {
      return withdrawals
        .map((w) => {
          const u = users.get(w.userId);
          return { ...w, memberId: u?.member_id ?? "", userName: u?.full_name ?? "", userPhone: u?.phone ?? "", reviewedBy: w.reviewedBy ?? "" };
        })
        .filter((w) => (!status || w.status === status) && (!search || w.userName.toLowerCase().includes(search.toLowerCase()) || w.id.toLowerCase().includes(search.toLowerCase())));
    },

    async adminReviewWithdrawal(withdrawalId, { action, adminNote = "" }, actorName) {
      const w = withdrawals.find((x) => x.id === withdrawalId);
      if (!w) return { notFound: true };
      if (w.status !== "PENDING") return { conflict: "Already reviewed" };
      w.status = action === "APPROVE" ? "APPROVED" : "REJECTED";
      w.adminNote = adminNote;
      w.reviewedBy = actorName;
      const u = users.get(w.userId);
      if (w.status === "REJECTED" && u) {
        const before = u.wallet_balance;
        u.wallet_balance += w.amount;
        passbookEntries.unshift({
          id: generateId("TXN"),
          userId: u.id,
          title: "Withdrawal Rejected Refund",
          referenceCode: w.id,
          dateTimeLabel: "Just now",
          categoryLabel: "CREDIT",
          transactionType: "REFUND",
          gameType: w.method,
          session: "WALLET",
          numberValue: w.id,
          isDebit: false,
          amount: w.amount,
          balanceBefore: before,
          balanceAfter: u.wallet_balance
        });
      }
      auditLogs.unshift({ id: generateId("AUD"), actor: actorName, action: `Withdrawal ${w.status} (₹${w.amount})`, target: w.id, timestamp: "Just now" });
      return { withdrawal: { ...w, memberId: u?.member_id ?? "", userName: u?.full_name ?? "", userPhone: u?.phone ?? "" } };
    },

    async adminAdjustUserWallet(idOrMemberId, { direction, amount, reason }, actorName) {
      const u = [...users.values()].find((x) => x.id === idOrMemberId || x.member_id === idOrMemberId);
      if (!u) return { notFound: true };
      const isDebit = direction === "DEBIT";
      if (isDebit && amount > u.wallet_balance) return { invalid: `Cannot debit ₹${amount}` };
      const before = u.wallet_balance;
      const after = isDebit ? before - amount : before + amount;
      u.wallet_balance = after;
      const p = {
        id: generateId("TXN"),
        userId: u.id,
        title: `Admin Adjustment: ${reason}`,
        referenceCode: generateId("TXN"),
        dateTimeLabel: "Just now",
        categoryLabel: isDebit ? "DEBIT" : "CREDIT",
        transactionType: "ADJUSTMENT",
        gameType: "ADMIN",
        session: "WALLET",
        numberValue: actorName,
        isDebit,
        amount,
        balanceBefore: before,
        balanceAfter: after
      };
      passbookEntries.unshift(p);
      auditLogs.unshift({ id: generateId("AUD"), actor: actorName, action: `Wallet ${direction} ₹${amount}`, target: u.member_id, timestamp: "Just now" });
      return { walletBalance: after, passbookEntry: p, userId: u.id, memberId: u.member_id };
    },

    async adminListPassbook({ type = "", search = "" }) {
      return passbookEntries
        .map((p) => {
          const u = users.get(p.userId);
          return { ...p, memberId: u?.member_id ?? "", userName: u?.full_name ?? "", userPhone: u?.phone ?? "" };
        })
        .filter((p) => (!type || p.transactionType === type.toUpperCase()) && (!search || p.userName.toLowerCase().includes(search.toLowerCase()) || p.title.toLowerCase().includes(search.toLowerCase())));
    },

    async adminListSupportTickets() {
      return tickets.map((t) => {
        const u = users.get(t.userId);
        return { ...t, memberId: u?.member_id ?? "", userName: u?.full_name ?? "", userPhone: u?.phone ?? "" };
      });
    },

    async adminUpdateSupportTicket(ticketId, { status, adminReply }, actorName) {
      const t = tickets.find((x) => x.id === ticketId);
      if (!t) return null;
      if (status) t.status = status;
      if (adminReply !== undefined) t.adminReply = adminReply;
      auditLogs.unshift({ id: generateId("AUD"), actor: actorName, action: `Updated Support Ticket -> ${t.status}`, target: ticketId, timestamp: "Just now" });
      const u = users.get(t.userId);
      return { ...t, memberId: u?.member_id ?? "", userName: u?.full_name ?? "", userPhone: u?.phone ?? "" };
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

    async adminUpdateAnnouncement(announcementId, patch, actorName) {
      const a = announcements.find((x) => x.id === announcementId);
      if (!a) return null;
      if (typeof patch.isPinned === "boolean") a.isPinned = patch.isPinned;
      if (patch.title) a.title = patch.title;
      if (patch.summary) {
        a.summary = patch.summary;
        a.fullContent = patch.summary;
      }
      if (patch.badge) a.badge = patch.badge;
      auditLogs.unshift({ id: generateId("AUD"), actor: actorName, action: "Updated Announcement", target: a.title, timestamp: "Just now" });
      return { ...a };
    },

    async adminDeleteAnnouncement(announcementId, actorName) {
      const idx = announcements.findIndex((x) => x.id === announcementId);
      if (idx < 0) return false;
      const [removed] = announcements.splice(idx, 1);
      auditLogs.unshift({ id: generateId("AUD"), actor: actorName, action: "Deleted Announcement", target: removed.title, timestamp: "Just now" });
      return true;
    },

    async adminGetReferralsOverview() {
      const map = new Map();
      for (const u of users.values()) {
        if (!u.referral_code) continue;
        const code = u.referral_code.toUpperCase();
        map.set(code, (map.get(code) ?? 0) + 1);
      }
      const entries = [...map.entries()].map(([code, cnt]) => {
        const ref = [...users.values()].find((x) => x.member_id.toUpperCase() === code);
        return {
          referrerCode: code,
          referrerName: ref?.full_name ?? "Promo Code",
          referrerMemberId: ref?.member_id ?? code,
          referredCount: cnt,
          latestJoinedAt: "Just now"
        };
      });
      return {
        referralEnabled: appConfig.referralEnabled,
        referralBonusAmount: appConfig.referralBonusAmount,
        referralBannerText: appConfig.referralBannerText,
        totalReferredUsers: entries.reduce((s, e) => s + e.referredCount, 0),
        activeReferrersCount: entries.length,
        entries
      };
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

test("complete admin panel workflows: role check, config, markets/charts, deposits, withdrawals, manual adjust, bids settlement, support reply, block user & audit logs", async () => {
  const memberLogin = await api("/login.php", {
    method: "POST",
    body: { login_id: "9876543210", password: "NewPassword99!" }
  });
  assert.equal(memberLogin.status, 200);
  const memberToken = memberLogin.json.token;

  const adminLogin = await api("/admin/auth/login", {
    method: "POST",
    body: { adminEmail: "admin@royalclub.test", password: "AdminPass123!" }
  });
  assert.equal(adminLogin.status, 200);
  const adminToken = adminLogin.json.accessToken;

  const viewerLogin = await api("/admin/auth/login", {
    method: "POST",
    body: { adminEmail: "viewer@royalclub.test", password: "ViewerPass123!" }
  });
  assert.equal(viewerLogin.status, 200);
  const viewerToken = viewerLogin.json.accessToken;

  const viewerDenied = await api("/admin/config", {
    method: "PUT",
    token: viewerToken,
    body: { minBid: 50 }
  });
  assert.equal(viewerDenied.status, 403);

  const cfgRes = await api("/admin/config", {
    method: "PUT",
    token: adminToken,
    body: {
      marqueeText: "Live Bonus Active",
      marqueeActive: true,
      homeBannerTitle: "ROYAL CLUB PRO VIP",
      appVersion: "v2.1.0",
      supportWhatsapp: "+91 9999900000",
      supportTelegram: "https://t.me/RoyalSupport",
      minBid: 20,
      maxBid: 5000
    }
  });
  assert.equal(cfgRes.status, 200);
  assert.equal(cfgRes.json.minBid, 20);
  assert.equal(cfgRes.json.appVersion, "v2.1.0");

  const publicCfg = await api("/app-config");
  assert.equal(publicCfg.status, 200);
  assert.equal(publicCfg.json.homeBannerTitle, "ROYAL CLUB PRO VIP");

  const depReq = await api("/deposits", {
    method: "POST",
    token: memberToken,
    body: { amount: 1500, method: "UPI", referenceCode: "UTR987654321", proofNote: "GPay ref" }
  });
  assert.equal(depReq.status, 201);
  assert.equal(depReq.json.status, "PENDING");

  const approveDep = await api(`/admin/deposits/${depReq.json.id}/review`, {
    method: "PATCH",
    token: adminToken,
    body: { action: "APPROVE", adminNote: "Verified bank UTR" }
  });
  assert.equal(approveDep.status, 200);
  assert.equal(approveDep.json.status, "APPROVED");

  const payoutSave = await api("/session/payout-details", {
    method: "PUT",
    token: memberToken,
    body: { upiIdOrPhone: "karan@upi", accountHolderName: "Karan Singh" }
  });
  assert.equal(payoutSave.status, 200);

  const wdrReq = await api("/withdrawals", {
    method: "POST",
    token: memberToken,
    body: { amount: 500, method: "UPI", destination: "karan@upi" }
  });
  assert.equal(wdrReq.status, 201);
  assert.equal(wdrReq.json.walletBalance, 1000);

  const rejectWdr = await api(`/admin/withdrawals/${wdrReq.json.withdrawal.id}/review`, {
    method: "PATCH",
    token: adminToken,
    body: { action: "REJECT", adminNote: "UPI handle mismatch" }
  });
  assert.equal(rejectWdr.status, 200);
  assert.equal(rejectWdr.json.status, "REJECTED");

  const sessAfterRefund = await api("/session.php", { token: memberToken });
  assert.equal(sessAfterRefund.json.user.wallet_balance, 1500);

  const usersList = await api("/admin/users", { token: adminToken });
  const karanUser = usersList.json.find((u) => u.phone === "9876543210");
  assert.ok(karanUser);

  const overdraft = await api(`/admin/users/${karanUser.id}/wallet-adjust`, {
    method: "POST",
    token: adminToken,
    body: { direction: "DEBIT", amount: 9999, reason: "Test overdraft" }
  });
  assert.equal(overdraft.status, 400);

  const creditAdj = await api(`/admin/users/${karanUser.id}/wallet-adjust`, {
    method: "POST",
    token: adminToken,
    body: { direction: "CREDIT", amount: 250, reason: "Loyalty bonus" }
  });
  assert.equal(creditAdj.status, 200);
  assert.equal(creditAdj.json.walletBalance, 1750);

  const newMkt = await api("/admin/markets", {
    method: "POST",
    token: adminToken,
    body: { marketName: "ROYAL NIGHT", openTime: "08:00 PM", closeTime: "10:00 PM", statusMode: "RUNNING_NOW", playEnabled: true, isOpen: true }
  });
  assert.equal(newMkt.status, 201);

  const reorder = await api("/admin/markets/reorder", {
    method: "PATCH",
    token: adminToken,
    body: { orderedIds: [newMkt.json.id, "mkt-1"] }
  });
  assert.equal(reorder.status, 200);
  assert.equal(reorder.json[0].id, newMkt.json.id);

  const chartEdit = await api(`/admin/markets/${newMkt.json.id}/charts`, {
    method: "PUT",
    token: adminToken,
    body: { rows: [{ dateLabel: "Dec 08", resultDisplay: "145 - 05 - 230" }] }
  });
  assert.equal(chartEdit.status, 200);
  assert.equal(chartEdit.json.chartRows[0][1], "145 - 05 - 230");

  const lowBid = await api("/bids", {
    method: "POST",
    token: memberToken,
    body: { marketId: newMkt.json.id, marketName: "ROYAL NIGHT", sessionLabel: "OPEN", bids: [{ gameType: "Single Digit", number: "0", amount: 10, multiplier: 95 }] }
  });
  assert.equal(lowBid.status, 400);

  const validBid = await api("/bids", {
    method: "POST",
    token: memberToken,
    body: { marketId: newMkt.json.id, marketName: "ROYAL NIGHT", sessionLabel: "OPEN", bids: [{ gameType: "Single Digit", number: "0", amount: 50, multiplier: 95 }] }
  });
  assert.equal(validBid.status, 201);
  assert.equal(validBid.json.walletBalance, 1700);

  const settleSummary = await api(`/admin/markets/${newMkt.json.id}/settle-bids`, {
    method: "POST",
    token: adminToken,
    body: { openPanna: "145", jodi: "05", closePanna: "230", session: "OPEN" }
  });
  assert.equal(settleSummary.status, 200);
  assert.equal(settleSummary.json.wonCount, 1);
  assert.equal(settleSummary.json.totalPayout, 4750);

  const summaryRes = await api("/admin/summary", { token: adminToken });
  assert.equal(summaryRes.status, 200);
  assert.ok(summaryRes.json.totalWalletBalance >= 6450);

  const passbookRes = await api("/admin/passbook?type=WIN", { token: adminToken });
  assert.equal(passbookRes.status, 200);
  assert.ok(passbookRes.json.length >= 1);

  const adminTickets = await api("/admin/support/tickets", { token: adminToken });
  assert.equal(adminTickets.status, 200);
  const tktId = adminTickets.json[0].id;
  const replyRes = await api(`/admin/support/tickets/${tktId}`, {
    method: "PATCH",
    token: adminToken,
    body: { status: "RESOLVED", adminReply: "Your account tier is verified." }
  });
  assert.equal(replyRes.status, 200);
  assert.equal(replyRes.json.adminReply, "Your account tier is verified.");

  const piiBroadcast = await api("/admin/notifications/broadcast", {
    method: "POST",
    token: adminToken,
    body: { title: "Alert", body: "User PIN: 1234", category: "SECURITY" }
  });
  assert.equal(piiBroadcast.status, 400);

  const blockRes = await api(`/admin/users/${karanUser.id}/status`, {
    method: "PATCH",
    token: adminToken,
    body: { status: "Blocked", reason: "Policy violation" }
  });
  assert.equal(blockRes.status, 200);
  assert.equal(blockRes.json.status, "Blocked");

  const blockedSession = await api("/session.php", { token: memberToken });
  assert.equal(blockedSession.status, 401);

  const auditRes = await api("/admin/audit-logs", { token: adminToken });
  assert.equal(auditRes.status, 200);
  assert.ok(auditRes.json.length >= 8);
});


