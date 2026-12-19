import { Router } from "express";
import crypto from "node:crypto";
import bcrypt from "bcryptjs";
import { db, defaultRateCard, getSettings, newId, now } from "../db.js";
import {
  clearUserSessions,
  createUserSession,
  currentUser,
  requireAdmin,
  requirePermission,
  requireUser,
  userPublic,
} from "../auth.js";
import { HttpError, bad, today } from "../http.js";
import { idempotent } from "../idempotency.js";
import { saveDeviceToken, sendPush } from "../fcm.js";
import { emailEnabled, sendLoginAlertEmail } from "../email.js";
import { clearEmailOtp, decodeEmail, issueEmailOtp, verifyEmailOtp } from "../emailOtp.js";
import {
  emailOtpConfigured,
  hasPendingOtp,
  issueWithdrawOtp,
  verifyWithdrawOtp,
} from "../withdrawOtp.js";
import { closeBidsOpen, istClock, marketState, minutesOf } from "../marketTime.js";
import { bidJson, marketJson, passbookJson, transactionJson } from "../serialize.js";
import { verifyBankHolder, verifyUpiHolder } from "../verify.js";
import { canonicalPanna, splitSangam } from "../panna.js";
import { parseTranslations, translateAll } from "../translate.js";
import { clientIp, consume, enforceLimit, resetLimit } from "../rateLimit.js";
import {
  MAX_REFERRAL_BONUS_PER_DAY,
  maskPhone,
  normalizeReferralCode,
  uniqueReferralCode,
} from "../referrals.js";
import {
  MAX_BIDS_PER_SLIP,
  MAX_BID_PAISE,
  MAX_DEPOSIT_PAISE,
  MAX_WITHDRAWAL_PAISE,
  inr,
  readAmountPaise,
  validAmount,
} from "../amounts.js";
import {
  checkPay0Order,
  createPay0Order,
  pay0Enabled,
  pay0KeyLength,
  pay0Secret,
  probePay0Key,
} from "../pay0.js";

export const appRouter = Router();

const findByPhone = (phone) => db.prepare("SELECT * FROM users WHERE phone = ?").get(phone);

const MAX_PASSWORD_ATTEMPTS = 5;
const PASSWORD_LOCK_MS = 15 * 60 * 1000;
const MAX_MPIN_ATTEMPTS = 5;
const MPIN_LOCK_MS = 15 * 60 * 1000;

/** 1234, 1111 and other easy 4-digit PINs are not allowed. */
function isEasyMpin(mpin) {
  if (!/^\d{4}$/.test(mpin)) return false;
  if (new Set(mpin).size === 1) return true;
  const digits = [...mpin].map(Number);
  const ascending = digits.every((d, i) => i === 0 || d === digits[i - 1] + 1);
  const descending = digits.every((d, i) => i === 0 || d === digits[i - 1] - 1);
  return ascending || descending;
}

const minutesLeft = (iso) => Math.max(1, Math.ceil((new Date(iso).getTime() - Date.now()) / 60000));
const mpinLockActive = (row) =>
  Boolean(row?.mpin_locked_until) && new Date(row.mpin_locked_until).getTime() > Date.now();

/** Device details sent by the app, used for one-device login and login alerts. */
function deviceMeta(req) {
  const body = req.body && typeof req.body === "object" ? req.body : {};
  const forwarded = String(req.headers["x-forwarded-for"] || "").split(",")[0].trim();
  return {
    deviceId: String(body.deviceId ?? body.device_id ?? req.headers["x-device-id"] ?? "").trim(),
    deviceName: String(body.deviceName ?? body.device_name ?? "").trim(),
    ip: forwarded || String(req.ip || "").replace(/^::ffff:/, ""),
  };
}

/** In-app alert plus push: a new phone signed in to this account. */
function warnAboutNewLogin(user, meta) {
  const when = new Date().toLocaleString("en-IN", { timeZone: "Asia/Kolkata" });
  const device = meta.deviceName || "New device";
  const body = `${device} se login hua. Time: ${when}. Aap nahi the to password badlo.`;
  const id = newId();
  const alertTitle = "New login on your account";
  db.prepare(
    "INSERT INTO notifications (id, user_id, title, body, read, created_at) VALUES (?, ?, ?, ?, 0, ?)",
  ).run(id, user.id, alertTitle, body, now());
  void Promise.all([translateAll(alertTitle), translateAll(body)])
    .then(([titleTranslations, bodyTranslations]) => {
      if (Object.keys(titleTranslations).length > 0) {
        db.prepare("UPDATE notifications SET title_translations = ? WHERE id = ?").run(JSON.stringify(titleTranslations), id);
      }
      if (Object.keys(bodyTranslations).length > 0) {
        db.prepare("UPDATE notifications SET body_translations = ? WHERE id = ?").run(JSON.stringify(bodyTranslations), id);
      }
    })
    .catch((error) => console.error(`login alert translation failed: ${error.message}`));
  sendPush({
    userId: user.id,
    title: "New login on your account",
    body,
    data: { type: "LOGIN_ALERT", navigate_to: "notifications" },
  }).catch((error) => console.error(`login alert push failed: ${error.message}`));
  if (emailEnabled() && user.email) {
    sendLoginAlertEmail({
      to: user.email,
      name: user.name,
      device,
      ip: meta.ip,
      at: when,
    }).catch((error) => console.error(`login alert email failed: ${error.message}`));
  }
}

appRouter.post("/auth/login", (req, res) => {
  const phone = String(req.body?.phone ?? "").trim();
  const password = String(req.body?.password ?? "");
  if (!phone || !password) throw bad("Enter your phone number and password.");
  const ip = clientIp(req);
  const failKey = `login-fail:${phone}:${ip}`;
  let user = findByPhone(phone);
  // The correct password always works, so nobody can lock another member's
  // account by typing wrong passwords from another phone or network.
  const passwordOk = Boolean(user) && bcrypt.compareSync(password, user.password_hash);
  if (!passwordOk) {
    // Wrong tries are counted for this phone + IP only, never on the account.
    const ipAttempt = consume(`login-ip:${ip}`, 30, 15 * 60 * 1000);
    if (!ipAttempt.allowed) {
      const minutes = Math.max(1, Math.ceil(ipAttempt.retryAfterSec / 60));
      throw new HttpError(429, `Too many login attempts. Try again in ${minutes} minute(s).`);
    }
    const attempt = consume(failKey, MAX_PASSWORD_ATTEMPTS, PASSWORD_LOCK_MS);
    if (!attempt.allowed) {
      const minutes = Math.max(1, Math.ceil(attempt.retryAfterSec / 60));
      throw new HttpError(
        423,
        `Too many wrong password attempts from this network. Try again in ${minutes} minute(s), or use another network.`,
      );
    }
    if (attempt.remaining === 0) {
      throw new HttpError(
        423,
        "Too many wrong password attempts from this network. Try again in 15 minutes, or use another network.",
      );
    }
    throw new HttpError(
      401,
      `Invalid phone number or password. ${attempt.remaining} attempt(s) left.`,
    );
  }
  if (user.disabled) throw new HttpError(403, user.block_reason || "Your account is blocked.");
  // A correct password clears only the password failure count. The MPIN lock
  // stays on the server, so a reinstall or password login cannot bypass it.
  db.prepare(
    "UPDATE users SET failed_login_attempts = 0, login_locked_until = NULL, signup_complete = 1 WHERE id = ?",
  ).run(user.id);
  user = findByPhone(phone);
  resetLimit(failKey);
  const meta = deviceMeta(req);
  const tokens = createUserSession(res, user.id, meta);
  warnAboutNewLogin(user, meta);
  const payload = userPublic(user);
  res.json({ ...payload, user: payload, ...tokens, requiresOtp: false });
});

// Saves a new 4-digit MPIN hash on the server. It cannot replace a locked MPIN.
appRouter.post("/auth/mpin/set", requireUser, (req, res) => {
  const row = db.prepare("SELECT mpin_locked_until FROM users WHERE id = ?").get(req.user._id);
  if (!row) throw new HttpError(401, "Authentication required.");
  if (mpinLockActive(row)) {
    throw new HttpError(
      423,
      `MPIN is locked after 5 failed attempts. Try again in ${minutesLeft(row.mpin_locked_until)} minute(s).`,
    );
  }
  const mpin = String(req.body?.mpin ?? "").trim();
  if (!/^\d{4}$/.test(mpin)) throw bad("Enter a 4-digit numeric MPIN.");
  if (isEasyMpin(mpin)) {
    throw bad("This MPIN is too easy to guess. Avoid 1234, 1111 and similar.");
  }
  db.prepare(
    `UPDATE users SET mpin_hash = ?, mpin_failed_attempts = 0, mpin_locked_until = NULL,
      signup_complete = 1 WHERE id = ?`,
  ).run(bcrypt.hashSync(mpin, 10), req.user._id);
  res.json({ success: true, message: "4-digit MPIN saved." });
});

// Checks the MPIN on the server. Five wrong tries lock MPIN on the server.
appRouter.post("/auth/mpin/verify", requireUser, (req, res) => {
  const row = db.prepare("SELECT * FROM users WHERE id = ?").get(req.user._id);
  if (!row) throw new HttpError(401, "Authentication required.");
  if (mpinLockActive(row)) {
    throw new HttpError(
      423,
      `MPIN is locked after 5 failed attempts. Try again in ${minutesLeft(row.mpin_locked_until)} minute(s).`,
    );
  }
  if (row.mpin_locked_until) {
    // The lock time is over: start with a clean counter.
    db.prepare(
      "UPDATE users SET mpin_failed_attempts = 0, mpin_locked_until = NULL WHERE id = ?",
    ).run(row.id);
    row.mpin_failed_attempts = 0;
    row.mpin_locked_until = null;
  }
  const mpin = String(req.body?.mpin ?? "").trim();
  if (!/^\d{4}$/.test(mpin)) throw bad("Enter a 4-digit numeric MPIN.");
  if (!row.mpin_hash) {
    throw new HttpError(400, "MPIN is not set for this account. Set MPIN in the app first.");
  }
  if (!bcrypt.compareSync(mpin, row.mpin_hash)) {
    const fails = Number(row.mpin_failed_attempts ?? 0) + 1;
    if (fails >= MAX_MPIN_ATTEMPTS) {
      const until = new Date(Date.now() + MPIN_LOCK_MS).toISOString();
      db.prepare(
        "UPDATE users SET mpin_failed_attempts = ?, mpin_locked_until = ? WHERE id = ?",
      ).run(fails, until, row.id);
      throw new HttpError(
        423,
        "MPIN is locked after 5 failed attempts. Try again in 15 minutes.",
      );
    }
    db.prepare("UPDATE users SET mpin_failed_attempts = ? WHERE id = ?").run(fails, row.id);
    throw new HttpError(
      401,
      `Incorrect MPIN. ${MAX_MPIN_ATTEMPTS - fails} attempt(s) remaining before lock.`,
    );
  }
  db.prepare("UPDATE users SET mpin_failed_attempts = 0 WHERE id = ?").run(row.id);
  const meta = deviceMeta(req);
  const tokens = createUserSession(res, row.id, meta);
  const payload = userPublic(row);
  res.json({ ...payload, user: payload, ...tokens, requiresOtp: false });
});

appRouter.post("/auth/refresh", (req, res) => {
  const refreshToken = String(req.body?.refreshToken ?? "").trim();
  const session = refreshToken
    ? db
        .prepare("SELECT * FROM user_sessions WHERE refresh_token = ? AND expires_at > ?")
        .get(refreshToken, now())
    : null;
  if (!session) throw new HttpError(401, "Session expired. Sign in again.");
  const user = db.prepare("SELECT * FROM users WHERE id = ?").get(session.user_id);
  if (!user || user.disabled) throw new HttpError(401, "Session expired. Sign in again.");
  db.prepare("DELETE FROM user_sessions WHERE id = ?").run(session.id);
  const tokens = createUserSession(res, user.id, {
    deviceId: session.device_id,
    deviceName: session.device_name,
    ip: session.ip,
  });
  const payload = userPublic(user);
  res.json({ ...payload, user: payload, ...tokens, requiresOtp: false });
});

appRouter.post("/auth/logout", (req, res) => {
  const user = currentUser(req);
  if (user) clearUserSessions(res, user._id);
  res.status(204).end();
});

appRouter.post("/auth/signup", (req, res) => {
  const phone = String(req.body?.phone ?? "").trim();
  const password = String(req.body?.password ?? "");
  const name = String(req.body?.name ?? "").trim();
  if (phone.length < 6) throw bad("Enter a valid phone number.");
  if (password.length < 6) throw bad("Password must be at least 6 characters.");
  enforceLimit(`signup-ip:${clientIp(req)}`, 10, 15 * 60 * 1000, "Too many signup attempts.");
  if (findByPhone(phone)) throw bad("This phone number is already registered.");
  const settings = getSettings();
  const id = newId();
  const referralCode = uniqueReferralCode(db);
  // An unknown, disabled or same-number referrer is ignored. The signup still works.
  const wantedCode = normalizeReferralCode(req.body?.referralCode);
  let referrer = wantedCode
    ? db.prepare("SELECT * FROM users WHERE referral_code = ? AND disabled = 0").get(wantedCode)
    : null;
  if (referrer) {
    const last10 = (value) => String(value ?? "").replace(/\D/g, "").slice(-10);
    if (last10(referrer.phone) === last10(phone)) referrer = null;
  }
  db.prepare(
    `INSERT INTO users (id, phone, email, name, password_hash, referral_code, referred_by,
      balance_paise, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, 0, ?)`,
  ).run(
    id,
    phone,
    String(req.body?.email ?? "").trim() || null,
    name || null,
    bcrypt.hashSync(password, 10),
    referralCode,
    referrer ? referrer.id : null,
    now(),
  );
  if (referrer && settings.referralBonusPaise > 0) {
    const since = new Date(Date.now() - 24 * 60 * 60 * 1000).toISOString();
    const paidToday = db
      .prepare(
        `SELECT COUNT(*) AS n FROM transactions
         WHERE user_id = ? AND kind = 'bonus' AND particulars = 'Referral bonus' AND created_at >= ?`,
      )
      .get(referrer.id, since).n;
    if (paidToday < MAX_REFERRAL_BONUS_PER_DAY) {
      // The new member id is the reference, so one member can pay bonus only once.
      credit(referrer.id, settings.referralBonusPaise, "bonus", "Referral bonus", id);
    }
  }
  const user = db.prepare("SELECT * FROM users WHERE id = ?").get(id);
  const tokens = createUserSession(res, id, deviceMeta(req));
  const payload = userPublic(user);
  res.status(201).json({ ...payload, user: payload, ...tokens, requiresOtp: false });
});

appRouter.get("/me", requireUser, (req, res) => {
  // Read the row again so the wallet is always the saved amount, never a copy.
  const row = db.prepare("SELECT * FROM users WHERE id = ?").get(req.user._id);
  const balancePaise = Number(row?.balance_paise ?? 0);
  res.json({
    ...userPublic(row ?? req.user),
    balancePaise,
    // The Android app reads "balance"; walletBalance is the same amount.
    balance: balancePaise / 100,
    walletBalance: balancePaise / 100,
    stats: userStats(req.user._id),
  });
});

// Profile edit from the app. The old PHP path (session.php) is gone.
const updateMe = (req, res) => {
  const name = String(req.body?.name ?? req.body?.fullName ?? "").trim();
  const email = String(req.body?.email ?? "").trim();
  const phone = String(req.body?.phone ?? "")
    .replace(/\D/g, "")
    .slice(-10);
  const address = String(req.body?.address ?? "").trim();
  const pincode = String(req.body?.pincode ?? req.body?.pinCode ?? "").trim();
  const city = String(req.body?.city ?? "").trim();
  const state = String(req.body?.state ?? "").trim();
  const pan = String(req.body?.pan ?? req.body?.panNumber ?? "").trim().toUpperCase();
  const password = String(req.body?.password ?? "");
  if (password) {
    if (password.length < 6) throw bad("Password must be at least 6 characters.");
    if (password.length > 72) throw bad("Password is too long.");
    db.prepare("UPDATE users SET password_hash = ? WHERE id = ?").run(
      bcrypt.hashSync(password, 10),
      req.user._id,
    );
  }
  if (name) db.prepare("UPDATE users SET name = ? WHERE id = ?").run(name, req.user._id);
  const stored = db.prepare("SELECT * FROM users WHERE id = ?").get(req.user._id);
  if (!stored) throw new HttpError(401, "Authentication required.");
  if (email && email.toLowerCase() !== String(stored.email || "").toLowerCase()) {
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) throw bad("Enter a valid email address.");
    if (stored.email_verified) throw new HttpError(403, "Email is locked. Only admin can change it.");
    throw bad("Verify your email with OTP first.");
  }
  if (address) {
    if (address.length > 240) throw bad("Address is too long.");
    db.prepare("UPDATE users SET address = ? WHERE id = ?").run(address, req.user._id);
  }
  if (pincode) {
    if (!/^[1-9][0-9]{5}$/.test(pincode)) throw bad("Enter a valid 6-digit PIN code.");
    db.prepare("UPDATE users SET pincode = ? WHERE id = ?").run(pincode, req.user._id);
  }
  if (city) {
    if (city.length > 80) throw bad("City name is too long.");
    db.prepare("UPDATE users SET city = ? WHERE id = ?").run(city, req.user._id);
  }
  if (state) {
    if (state.length > 80) throw bad("State name is too long.");
    db.prepare("UPDATE users SET state = ? WHERE id = ?").run(state, req.user._id);
  }
  if (pan) {
    if (!/^[A-Z]{5}[0-9]{4}[A-Z]$/.test(pan)) throw bad("Enter a valid PAN (for example ABCDE1234F).");
    db.prepare("UPDATE users SET pan = ? WHERE id = ?").run(pan, req.user._id);
  }
  if (phone.length === 10) {
    const clash = db
      .prepare("SELECT id FROM users WHERE phone = ? AND id != ?")
      .get(phone, req.user._id);
    if (clash) throw bad("This phone number is already used by another account.");
    db.prepare("UPDATE users SET phone = ? WHERE id = ?").run(phone, req.user._id);
  }
  // Invite code from signup. A member can use one code only.
  const inviteRaw = req.body?.referralCode ?? req.body?.inviteCode;
  if (inviteRaw !== undefined && inviteRaw !== null && String(inviteRaw).trim() && !stored.referred_by) {
    const wantedCode = normalizeReferralCode(inviteRaw);
    let referrer = wantedCode
      ? db.prepare("SELECT * FROM users WHERE referral_code = ? AND disabled = 0").get(wantedCode)
      : null;
    if (!referrer) throw bad("Enter a valid invite code.");
    if (referrer.id === stored.id) throw bad("You cannot use your own invite code.");
    const last10 = (value) => String(value ?? "").replace(/\D/g, "").slice(-10);
    if (last10(referrer.phone) === last10(stored.phone)) throw bad("You cannot use your own invite code.");
    db.prepare("UPDATE users SET referred_by = ? WHERE id = ?").run(referrer.id, stored.id);
    const settings = getSettings();
    if (settings.referralBonusPaise > 0) {
      const since = new Date(Date.now() - 24 * 60 * 60 * 1000).toISOString();
      const paidToday = db
        .prepare(
          `SELECT COUNT(*) AS n FROM transactions
           WHERE user_id = ? AND kind = 'bonus' AND particulars = 'Referral bonus' AND created_at >= ?`,
        )
        .get(referrer.id, since).n;
      if (paidToday < MAX_REFERRAL_BONUS_PER_DAY) {
        credit(referrer.id, settings.referralBonusPaise, "bonus", "Referral bonus", stored.id);
      }
    }
  }
  // The fast signup is complete once the member has a password.
  if (password) {
    db.prepare("UPDATE users SET signup_complete = 1 WHERE id = ?").run(req.user._id);
  }
  const updated = db.prepare("SELECT * FROM users WHERE id = ?").get(req.user._id);
  res.json({ ...userPublic(updated), stats: userStats(updated.id) });
};

appRouter.patch("/me", requireUser, updateMe);
appRouter.put("/me", requireUser, updateMe);

// Confirms the member's email with an OTP before it is locked for withdrawals.
appRouter.post("/me/email/otp", requireUser, async (req, res, next) => {
  try {
    const user = db.prepare("SELECT * FROM users WHERE id = ?").get(req.user._id);
    if (!user) throw new HttpError(401, "Authentication required.");
    const email = decodeEmail(req.body?.email);
    if (user.email_verified && email.toLowerCase() !== String(user.email || "").toLowerCase()) {
      throw new HttpError(403, "Email is locked. Only admin can change it.");
    }
    const clash = db
      .prepare("SELECT id FROM users WHERE lower(email) = lower(?) AND id != ?")
      .get(email, user.id);
    if (clash) throw new HttpError(409, "This email is already used by another account.");
    const info = await issueEmailOtp({ userId: user.id, email, name: user.name });
    res.json({ sent: true, email: info.email, message: `OTP sent to ${info.email}` });
  } catch (error) {
    next(error);
  }
});

appRouter.post("/me/email/verify", requireUser, (req, res) => {
  const user = db.prepare("SELECT * FROM users WHERE id = ?").get(req.user._id);
  if (!user) throw new HttpError(401, "Authentication required.");
  const email = decodeEmail(req.body?.email);
  if (user.email_verified && email.toLowerCase() !== String(user.email || "").toLowerCase()) {
    throw new HttpError(403, "Email is locked. Only admin can change it.");
  }
  const clash = db
    .prepare("SELECT id FROM users WHERE lower(email) = lower(?) AND id != ?")
    .get(email, user.id);
  if (clash) throw new HttpError(409, "This email is already used by another account.");
  verifyEmailOtp(user.id, email, req.body?.otp);
  db.prepare("UPDATE users SET email = ?, email_verified = 1 WHERE id = ?").run(email, user.id);
  clearEmailOtp(user.id);
  const updated = db.prepare("SELECT * FROM users WHERE id = ?").get(user.id);
  res.json(userPublic(updated));
});

function userStats(userId) {
  const bids = db
    .prepare(
      "SELECT COALESCE(SUM(amount_paise),0) AS staked, COALESCE(SUM(winning_paise),0) AS won, COUNT(*) AS slips FROM bids WHERE user_id = ?",
    )
    .get(userId);
  const pending = db
    .prepare("SELECT COALESCE(SUM(amount_paise),0) AS n FROM withdrawals WHERE user_id = ? AND status = 'pending'")
    .get(userId).n;
  return {
    totalBids: bids.slips,
    totalStakedPaise: bids.staked,
    totalWonPaise: bids.won,
    pendingWithdrawalPaise: pending,
  };
}

// The app prints the market times as they arrive, so it gets "3:45 PM".
// The admin panel keeps the 24 hour "15:45" that its time input needs.
const to12Hour = (value) => {
  const text = String(value ?? "").trim();
  if (!text) return text;
  let hour24;
  let minute;
  const ampm = /^(\d{1,2}):(\d{2})\s*(AM|PM)$/i.exec(text);
  if (ampm) {
    hour24 = Number(ampm[1]) % 12;
    if (/pm/i.test(ampm[3])) hour24 += 12;
    minute = ampm[2];
  } else {
    const match = /^(\d{1,2}):(\d{2})$/.exec(text);
    if (!match) return text;
    hour24 = Number(match[1]);
    minute = match[2];
  }
  const suffix = hour24 < 12 ? "AM" : "PM";
  const hour12 = hour24 % 12 === 0 ? 12 : hour24 % 12;
  return `${String(hour12).padStart(2, "0")}:${minute} ${suffix}`;
};

appRouter.get("/markets", (req, res) => {
  const clock = istClock();
  const date = String(req.query.date ?? clock.date);
  const rows = db.prepare("SELECT * FROM markets WHERE active = 1 ORDER BY sort_order, name").all();
  res.json(
    rows.map((row) => {
      const market = marketJson(row, date);
      const state = marketState(row, clock);
      // A declared result also closes that session, whatever the clock says.
      if (market.openPanna) {
        // Open result is out: open bids stop and close bids start.
        state.open = false;
        state.close = closeBidsOpen(row, clock);
        state.playEnabled = state.close;
        state.note = state.close ? "" : "Bidding is closed for today.";
      }
      if (market.closePanna || market.resultCancelled) {
        state.close = false;
        state.playEnabled = false;
        state.statusMode = "CLOSED_FOR_TODAY";
        state.note = "Result declared. The market is closed for today.";
      }
      // The clock decides the state, not only the admin switch.
      market.statusMode = state.statusMode;
      market.playEnabled = state.playEnabled;
      market.openBidsOpen = state.open;
      market.closeBidsOpen = state.close;
      market.statusNote = state.note || "";
      market.openTime = to12Hour(market.openTime);
      market.closeTime = to12Hour(market.closeTime);
      market.openBidLastTime = to12Hour(market.openBidLastTime);
      market.closeBidLastTime = to12Hour(market.closeBidLastTime);
      return market;
    }),
  );
});

/** UTC window for one local calendar day (YYYY-MM-DD). IST offset 330 gives 18:30Z to 18:30Z. */
function localDayWindow(dateRaw, offsetRaw) {
  const date = String(dateRaw || "").trim();
  if (!/^\d{4}-\d{2}-\d{2}$/.test(date)) return null;
  const startMs = Date.parse(`${date}T00:00:00.000Z`);
  if (Number.isNaN(startMs)) return null;
  const offset = Math.max(-840, Math.min(840, Number.parseInt(offsetRaw, 10) || 0));
  const start = new Date(startMs - offset * 60000);
  const end = new Date(start.getTime() + 86400000);
  return { startIso: start.toISOString(), endIso: end.toISOString(), date };
}

appRouter.get("/bids", requireUser, (req, res) => {
  const win = localDayWindow(req.query.date, req.query.offsetMinutes);
  const wantAll = ["1", "true"].includes(String(req.query.all ?? "").trim().toLowerCase());
  const rows = win
    ? db
        .prepare(
          "SELECT * FROM bids WHERE user_id = ? AND ((created_at >= ? AND created_at < ?) OR date = ?) ORDER BY created_at DESC LIMIT 1000"
        )
        .all(req.user._id, win.startIso, win.endIso, win.date)
    : wantAll
      ? db
          .prepare("SELECT * FROM bids WHERE user_id = ? ORDER BY created_at DESC")
          .all(req.user._id)
      : db
          .prepare("SELECT * FROM bids WHERE user_id = ? ORDER BY created_at DESC LIMIT 200")
          .all(req.user._id);
  res.json(rows.map(bidJson));
});

appRouter.post("/bids", requireUser, idempotent("bids", (req, res) => {
  const body = req.body ?? {};
  const marketId = String(body.marketId ?? "").trim();
  const market = db.prepare("SELECT * FROM markets WHERE id = ? AND active = 1").get(marketId);
  if (!market) throw bad("Select an open market.");
  // The app sends sessionLabel ("OPEN" / "CLOSE"); the panel and tests send session.
  const rawSession = String(body.session ?? body.sessionLabel ?? "").toLowerCase();
  const session = rawSession.includes("close") ? "close" : "open";
  const clock = istClock();
  const date = String(body.date ?? "").trim() || clock.date;
  const state = marketState(market, clock);
  const todayResult = db
    .prepare("SELECT * FROM results WHERE market_id = ? AND date = ?")
    .get(market.id, clock.date);
  if (todayResult) {
    if (todayResult.open_panna) {
      state.open = false;
      state.close = closeBidsOpen(market, clock);
      state.playEnabled = state.close;
      if (!state.close) state.note = "Bidding is closed for today.";
    }
    if (todayResult.close_panna || todayResult.cancelled) {
      state.close = false;
      state.playEnabled = false;
      state.note = "Result declared. The market is closed for today.";
    }
  }
  if (!state.playEnabled) {
    throw bad(state.note || "Bidding is closed for this market right now.");
  }
  if (date !== clock.date) throw bad("Bids can be placed only for today.");
  const list = Array.isArray(body.bids) ? body.bids : [body];
  if (list.length === 0) throw bad("Add at least one bid.");
  if (list.length > MAX_BIDS_PER_SLIP) {
    throw bad(`A slip can hold at most ${MAX_BIDS_PER_SLIP} bids.`);
  }
  const rateCard = JSON.parse(market.rate_card);
  const clean = [];
  const slipId = newId();
  for (const item of list) {
    const game = normaliseGame(item?.game ?? item?.gameType ?? item?.type);
    if (!game) throw bad("Choose a valid game type.");
    // One slip can hold open and close bids, so a bid can carry its own session.
    const ownSession = item?.session ?? item?.sessionLabel ?? item?.bidSession;
    const itemSession =
      ownSession !== undefined && ownSession !== null && String(ownSession).trim() !== ""
        ? String(ownSession).toLowerCase().includes("close")
          ? "close"
          : "open"
        : session;
    if (itemSession === "open" && !state.open) {
      throw bad("Open bids are closed. Close bids are running now.");
    }
    if (itemSession === "close" && !state.close) {
      throw bad("Close bids are not open yet.");
    }
    // Jodi and Full Sangam need the open side bid, so they stop with open bidding.
    if ((game === "jodi" || game === "fullSangam") && itemSession === "close") {
      throw bad("This game is available only during open bidding.");
    }
    const rawNumber = String(item?.number ?? item?.numberValue ?? item?.value ?? "").trim();
    if (!rawNumber) throw bad("Enter the number for each bid.");
    const number = cleanBidNumber(game, rawNumber, itemSession);
    if (!number) throw bad("Check the number format for this game.");
    // amountPaise is in paise; amount (app) is in rupees.
    const amountPaise = readAmountPaise(item);
    if (!validAmount(amountPaise)) throw bad("Enter a valid bid amount.");
    if (amountPaise < market.min_paise) {
      throw bad(`Minimum bid is ₹${(market.min_paise / 100).toFixed(0)}.`);
    }
    if (amountPaise > market.max_paise) {
      throw bad(`Maximum bid is ₹${(market.max_paise / 100).toFixed(0)}.`);
    }
    if (amountPaise > MAX_BID_PAISE) {
      throw bad(`Maximum bid is ${inr(MAX_BID_PAISE)}.`);
    }
    const rate = rateCard[game] ?? defaultRateCard[game] ?? { numerator: 1, denominator: 1 };
    clean.push({ game, number, amountPaise, rate, session: itemSession });
  }
  const total = clean.reduce((sum, item) => sum + item.amountPaise, 0);
  const user = db.prepare("SELECT * FROM users WHERE id = ?").get(req.user._id);
  if (user.balance_paise < total) throw bad("Wallet balance is too low for this bid.");
  const insert = db.prepare(
    `INSERT INTO bids (id, slip_id, user_id, market_id, market_name, date, session, game, number,
      amount_paise, rate_numerator, rate_denominator, status, created_at)
     VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'pending', ?)`,
  );
  const run = db.transaction(() => {
    for (const item of clean) {
      insert.run(
        newId(),
        slipId,
        user.id,
        market.id,
        market.name,
        date,
        item.session,
        item.game,
        item.number,
        item.amountPaise,
        item.rate.numerator,
        item.rate.denominator,
        now(),
      );
    }
    debit(user.id, total, "bet", `${market.name} ${session} bid`, slipId);
  });
  run();
  const created = db
    .prepare("SELECT * FROM bids WHERE slip_id = ? ORDER BY created_at")
    .all(slipId)
    .map(bidJson);
  const after = db.prepare("SELECT * FROM users WHERE id = ?").get(user.id);
  res.status(201).json({
    slipId,
    amountPaise: total,
    bidsCount: clean.length,
    // Shapes used by the Android app.
    walletBalance: after.balance_paise / 100,
    bids: created,
    passbookEntries: db
      .prepare("SELECT * FROM transactions WHERE reference_id = ? ORDER BY created_at DESC")
      .all(slipId)
      .map(passbookJson),
  });
}));

/**
 * Checks and cleans one bid number for its game. Returns null when the number
 * is not valid for that game. Pannas are stored in matka order (0 last).
 */
function cleanBidNumber(game, rawNumber, session) {
  const text = String(rawNumber ?? "").trim();
  if (game === "single") return /^\d$/.test(text) ? text : null;
  if (game === "jodi") {
    if (!/^\d{1,2}$/.test(text)) return null;
    return text.padStart(2, "0");
  }
  if (game === "sp" || game === "dp" || game === "tp") {
    if (!/^\d{3}$/.test(text)) return null;
    const distinct = new Set(text).size;
    if (game === "sp" && distinct !== 3) return null;
    if (game === "dp" && distinct !== 2) return null;
    if (game === "tp" && distinct !== 1) return null;
    return canonicalPanna(text);
  }
  if (game === "halfSangam" || game === "fullSangam") {
    const parts = splitSangam(text);
    if (!parts) return null;
    if (game === "fullSangam") {
      if (!/^\d{3}$/.test(parts[0]) || !/^\d{3}$/.test(parts[1])) return null;
      return `${canonicalPanna(parts[0])}-${canonicalPanna(parts[1])}`;
    }
    // Half Sangam open side = open panna + close ank; close side = open ank + close panna.
    if (session === "open") {
      if (!/^\d{3}$/.test(parts[0]) || !/^\d$/.test(parts[1])) return null;
      return `${canonicalPanna(parts[0])}-${parts[1]}`;
    }
    if (!/^\d$/.test(parts[0]) || !/^\d{3}$/.test(parts[1])) return null;
    return `${parts[0]}-${canonicalPanna(parts[1])}`;
  }
  return null;
}

function normaliseGame(value) {
  const key = String(value ?? "").toLowerCase().replace(/[\s_-]/g, "");
  const map = {
    single: "single",
    singleank: "single",
    ank: "single",
    jodi: "jodi",
    sp: "sp",
    singlepanna: "sp",
    dp: "dp",
    doublepanna: "dp",
    tp: "tp",
    triplepanna: "tp",
    halfsangam: "halfSangam",
    fullsangam: "fullSangam",
  };
  return map[key] ?? null;
}

appRouter.get("/passbook", requireUser, (req, res) => {
  const win = localDayWindow(req.query.date, req.query.offsetMinutes);
  const wantAll = ["1", "true"].includes(String(req.query.all ?? "").trim().toLowerCase());
  const rows = win
    ? db
        .prepare(
          "SELECT * FROM transactions WHERE user_id = ? AND created_at >= ? AND created_at < ? ORDER BY created_at DESC LIMIT 1000"
        )
        .all(req.user._id, win.startIso, win.endIso)
    : wantAll
      ? db
          .prepare("SELECT * FROM transactions WHERE user_id = ? ORDER BY created_at DESC")
          .all(req.user._id)
      : db
          .prepare("SELECT * FROM transactions WHERE user_id = ? ORDER BY created_at DESC LIMIT 200")
          .all(req.user._id);
  res.json(rows.map(passbookJson));
});

appRouter.get("/transactions", requireUser, (req, res) => {
  const rows = db
    .prepare("SELECT * FROM transactions WHERE user_id = ? ORDER BY created_at DESC LIMIT 200")
    .all(req.user._id);
  res.json({ rows: rows.map(passbookJson), total: rows.length });
});

appRouter.get("/deposits", requireUser, async (req, res, next) => {
  try {
    // Bring this member's online payments in line with the gateway first, so
    // the history shows the true state (paid, failed or really pending).
    await refreshUserPay0Deposits(req.user._id);
    const rows = db
      .prepare("SELECT * FROM deposits WHERE user_id = ? ORDER BY created_at DESC LIMIT 100")
      .all(req.user._id);
    res.json(
    rows.map((row) => ({
      _id: row.id,
      id: row.id,
      amountPaise: row.amount_paise,
      status: row.status,
      provider: row.provider,
      createdAt: row.created_at,
      // Shapes used by the Android app (MemberDepositDto).
      method: row.provider,
      amount: row.amount_paise / 100,
      referenceCode: row.provider_order_id || "",
      proofNote: "",
      adminNote: "",
      timestamp: row.created_at,
    })),
    );
  } catch (error) {
    next(error);
  }
});

appRouter.post("/deposits", requireUser, idempotent("deposits", (req, res) => {
  const settings = getSettings();
  // The app sends amount in rupees; amountPaise stays in paise.
  const amountPaise = readAmountPaise(req.body);
  if (!validAmount(amountPaise)) throw bad("Enter a valid amount.");
  if (amountPaise < settings.minDepositPaise) {
    throw bad(`Minimum deposit is ₹${(settings.minDepositPaise / 100).toFixed(0)}.`);
  }
  if (amountPaise > MAX_DEPOSIT_PAISE) throw bad(`Maximum deposit is ${inr(MAX_DEPOSIT_PAISE)}.`);
  const id = newId();
  db.prepare(
    "INSERT INTO deposits (id, user_id, amount_paise, provider, status, created_at) VALUES (?, ?, ?, ?, 'processing', ?)",
  ).run(id, req.user._id, amountPaise, String(req.body?.provider ?? "manual"), now());
  res.status(201).json({
    _id: id,
    id,
    amountPaise,
    amount: amountPaise / 100,
    status: "processing",
    method: String(req.body?.provider ?? req.body?.method ?? "manual"),
    referenceCode: "",
    proofNote: String(req.body?.proofNote ?? ""),
    adminNote: "",
    timestamp: now(),
    message: "Deposit request created. It will be credited after payment confirmation.",
  });
}));

/* ----------------------------------------------- IFSC / bank branch lookup */

const ifscCache = new Map();

async function fetchIfscBranch(code) {
  // Razorpay's free public IFSC directory (RBI / NPCI data). No key needed.
  try {
    const res = await fetch(`https://ifsc.razorpay.com/${encodeURIComponent(code)}`, {
      signal: AbortSignal.timeout(6000),
    });
    if (res.status === 404) return null;
    if (res.ok) {
      const row = await res.json();
      if (row && row.BANK) {
        return {
          ifsc: code,
          bankName: String(row.BANK || ""),
          branch: String(row.BRANCH || ""),
          address: String(row.ADDRESS || ""),
          city: String(row.CITY || ""),
          state: String(row.STATE || ""),
          micr: String(row.MICR || ""),
          upi: row.UPI === true,
        };
      }
      return null;
    }
  } catch {
    // Network problem: try the backup directory below.
  }
  try {
    const res = await fetch(`https://api.dharun.dev/v1/ifsc/${encodeURIComponent(code)}`, {
      signal: AbortSignal.timeout(6000),
    });
    if (!res.ok) return null;
    const data = (await res.json())?.data;
    if (!data) return null;
    return {
      ifsc: code,
      bankName: String(data.bank?.name || ""),
      branch: String(data.branch || ""),
      address: String(data.address || ""),
      city: String(data.city || ""),
      state: String(data.state || ""),
      micr: String(data.micr || ""),
      upi: data.upi === true,
    };
  } catch {
    return null;
  }
}

// Bank name, branch and address for an IFSC code, used by the withdrawal form.
appRouter.get("/bank/ifsc/:ifsc", requireUser, async (req, res, next) => {
  try {
    enforceLimit(`ifsc-user:${req.user._id}`, 30, 60 * 1000, "Too many IFSC checks. Try again in a minute.");
    const code = String(req.params.ifsc || "").trim().toUpperCase();
    if (!/^[A-Z]{4}0[A-Z0-9]{6}$/.test(code)) throw bad("Enter a valid 11 character IFSC code.");
    const cached = ifscCache.get(code);
    if (cached) return res.json(cached);
    const info = await fetchIfscBranch(code);
    if (!info) throw new HttpError(404, "IFSC code not found. Check the code and try again.");
    if (ifscCache.size >= 1000) ifscCache.clear();
    ifscCache.set(code, info);
    res.json(info);
  } catch (error) {
    next(error);
  }
});

// Confirms the account holder name for the payout details saved by the member.
// The app calls these on its own; a result of null or an error just means no name is shown.
appRouter.post("/bank/verify-upi", requireUser, async (req, res, next) => {
  try {
    enforceLimit(`account-verify-user:${req.user._id}`, 20, 10 * 60 * 1000, "Too many verification attempts. Try again later.");
    const upiId = String(req.body?.upiId ?? "").trim();
    if (!/^[a-zA-Z0-9._-]{2,}@[a-zA-Z][a-zA-Z0-9]{1,}$/.test(upiId)) throw bad("Enter a valid UPI ID.");
    res.json(await verifyUpiHolder(req.user._id, upiId));
  } catch (error) {
    next(error);
  }
});

appRouter.post("/bank/verify-account", requireUser, async (req, res, next) => {
  try {
    enforceLimit(`account-verify-user:${req.user._id}`, 20, 10 * 60 * 1000, "Too many verification attempts. Try again later.");
    const accountNumber = String(req.body?.accountNumber ?? "").trim();
    const ifsc = String(req.body?.ifsc ?? "").trim().toUpperCase();
    if (!/^\d{9,18}$/.test(accountNumber)) throw bad("Enter a valid account number.");
    if (!/^[A-Z]{4}0[A-Z0-9]{6}$/.test(ifsc)) throw bad("Enter a valid 11 character IFSC code.");
    res.json(await verifyBankHolder(req.user._id, accountNumber, ifsc));
  } catch (error) {
    next(error);
  }
});

/* ----------------------------------------------- pay0 online wallet top-up */

const pay0OrderJson = (row) => ({
  id: row.id,
  amount: row.amount_paise / 100,
  status: row.status === "paid" ? "PAID" : row.status === "failed" ? "FAILED" : "PENDING",
  provider: "pay0",
  providerOrderId: row.provider_order_id || row.id,
  upiIntent: row.payment_url || "",
  checkoutUrl: row.payment_url || "",
  gatewayLabel: "Pay0 UPI",
  merchantName: "Royal Club Pro",
  upiId: "",
  depositId: row.id,
  note: "Wallet top-up",
  createdAt: row.created_at,
  paidAt: row.paid_at || "",
});

/**
 * Marks a Pay0 deposit paid once and credits the wallet. A closed (failed)
 * order also credits when the gateway later confirms the payment, so no paid
 * order can be lost.
 */
function creditPay0Deposit(depositId, utr) {
  const row = db.prepare("SELECT * FROM deposits WHERE id = ?").get(String(depositId || ""));
  if (!row || row.status === "paid") return null;
  let balance = null;
  db.transaction(() => {
    db.prepare("UPDATE deposits SET status = 'paid', paid_at = ?, utr = ? WHERE id = ?").run(
      now(),
      utr || null,
      row.id,
    );
    balance = credit(
      row.user_id,
      row.amount_paise,
      "deposit",
      utr ? `Pay0 deposit • UTR ${utr}` : "Pay0 deposit",
      row.id,
    );
    // Settings page: first deposit bonus percent applies to the first paid deposit only.
    const settings = getSettings();
    const percent = Number(settings.firstDepositBonusPercent) || 0;
    const bonus = Math.round((row.amount_paise * percent) / 100);
    if (percent > 0 && bonus > 0) {
      const previousPaid = db
        .prepare("SELECT COUNT(*) AS n FROM deposits WHERE user_id = ? AND status = 'paid' AND id != ?")
        .get(row.user_id, row.id).n;
      if (previousPaid === 0) {
        balance = credit(
          row.user_id,
          bonus,
          "bonus",
          `First deposit bonus (${percent}%)`,
          row.id,
        );
      }
    }
  })();
  return balance;
}

// Pay0 payment pages are short lived. An order that is still unpaid after this
// time is closed as failed, so an abandoned payment never stays Pending.
const PAY0_UNPAID_EXPIRY_MS = 5 * 60 * 1000;
// A closed order can still be paid from a page left open, so failed orders are
// checked again for this long; a late SUCCESS is always credited.
const PAY0_LATE_PAYMENT_MS = 2 * 60 * 60 * 1000;
const PAY0_FAILED_STATES = new Set(["FAILED", "FAILURE", "CANCELLED", "CANCELED", "EXPIRED", "DECLINED"]);
let pay0ReconciledAt = 0;
const pay0RefreshedAt = new Map();

/**
 * Applies the live gateway state to one Pay0 deposit:
 * - SUCCESS credits the wallet once (also from a closed order)
 * - a failed gateway state closes an unpaid order
 * - PENDING stays processing while the payment page is fresh (payment in
 *   progress); an unpaid order older than PAY0_UNPAID_EXPIRY_MS is closed
 * - with closed=true (member left the payment page) any non-SUCCESS state closes it
 * Returns the fresh row.
 */
function applyPay0State(row, state, { closed = false } = {}) {
  if (state.state === "SUCCESS") {
    creditPay0Deposit(row.id, state.utr);
  } else if (
    closed ||
    PAY0_FAILED_STATES.has(state.state) ||
    Date.now() - Date.parse(row.created_at) > PAY0_UNPAID_EXPIRY_MS
  ) {
    db.prepare("UPDATE deposits SET status = 'failed' WHERE id = ? AND status = 'processing'").run(row.id);
  }
  return db.prepare("SELECT * FROM deposits WHERE id = ?").get(row.id);
}

/** Closes an old processing order as failed when the gateway cannot be read. */
function closeOldUnpaid(row) {
  if (row.status !== "processing") return;
  if (Date.now() - Date.parse(row.created_at) > PAY0_UNPAID_EXPIRY_MS) {
    db.prepare("UPDATE deposits SET status = 'failed' WHERE id = ? AND status = 'processing'").run(row.id);
  }
}

/**
 * Brings one member's online deposits in line with the gateway when the
 * history is opened. At most once every 8 seconds per member. This keeps the
 * deposit history true:
 * - money paid but not yet credited -> credited now (shows Success)
 * - payment not done (failed, closed or unpaid after the payment window) -> Failed
 * - payment just started / confirmation pending -> Pending
 */
async function refreshUserPay0Deposits(userId) {
  if (!pay0Enabled()) return;
  const last = pay0RefreshedAt.get(userId) || 0;
  if (Date.now() - last < 8_000) return;
  pay0RefreshedAt.set(userId, Date.now());
  if (pay0RefreshedAt.size > 5000) pay0RefreshedAt.clear();
  const processing = db
    .prepare("SELECT * FROM deposits WHERE user_id = ? AND provider = 'pay0' AND status = 'processing' ORDER BY created_at DESC LIMIT 4")
    .all(userId);
  const since = new Date(Date.now() - PAY0_LATE_PAYMENT_MS).toISOString();
  const closed = db
    .prepare("SELECT * FROM deposits WHERE user_id = ? AND provider = 'pay0' AND status = 'failed' AND created_at >= ? ORDER BY created_at DESC LIMIT 2")
    .all(userId, since);
  for (const row of [...processing, ...closed]) {
    try {
      const state = await checkPay0Order(row.provider_order_id || row.id);
      if (row.status === "failed") {
        if (state.state === "SUCCESS") creditPay0Deposit(row.id, state.utr);
      } else {
        applyPay0State(row, state);
      }
    } catch {
      // Gateway not reachable: an old unpaid order is still closed below.
      closeOldUnpaid(row);
    }
  }
}

/**
 * Brings online deposits in line with the gateway. Runs in the background from
 * the admin pages, at most once every 20 seconds:
 * - a paid order is credited even when the webhook and the app sync both missed it
 * - a failed or expired unpaid order is closed, so it stops showing as pending
 * - a closed order paid later is credited too
 */
export async function reconcilePay0Deposits(limit = 5) {
  if (!pay0Enabled()) return;
  const startedAt = Date.now();
  if (startedAt - pay0ReconciledAt < 20_000) return;
  pay0ReconciledAt = startedAt;
  const rows = db
    .prepare("SELECT * FROM deposits WHERE provider = 'pay0' AND status = 'processing' ORDER BY created_at DESC LIMIT ?")
    .all(limit);
  for (const row of rows) {
    try {
      applyPay0State(row, await checkPay0Order(row.provider_order_id || row.id));
    } catch {
      // Gateway not reachable right now: an old unpaid order is closed; the rest is checked again later.
      closeOldUnpaid(row);
    }
  }
  const since = new Date(Date.now() - PAY0_LATE_PAYMENT_MS).toISOString();
  const closed = db
    .prepare("SELECT * FROM deposits WHERE provider = 'pay0' AND status = 'failed' AND created_at >= ? ORDER BY created_at DESC LIMIT 2")
    .all(since);
  for (const row of closed) {
    try {
      const state = await checkPay0Order(row.provider_order_id || row.id);
      if (state.state === "SUCCESS") creditPay0Deposit(row.id, state.utr);
    } catch {
      // checked again later
    }
  }
}

appRouter.get("/payments/gateways", (_req, res) => {
  if (!pay0Enabled()) return res.json([]);
  res.json([
    {
      id: "pay0",
      label: "Pay0 UPI",
      provider: "pay0",
      merchantName: "Royal Club Pro",
      upiId: "",
    },
  ]);
});

// Shows whether the gateway accepts the saved key. No key is ever returned.
// Admin only: each call sends a real test order, so it must never be public.
appRouter.get("/payments/gateway-health", requireAdmin, requirePermission("settings"), async (_req, res) => {
  const report = {
    configured: pay0Enabled(),
    keyLength: pay0KeyLength(),
    outboundIp: "",
    accepted: null,
    message: "",
  };
  try {
    const ipRes = await fetch("https://api.ipify.org");
    report.outboundIp = (await ipRes.text()).trim();
  } catch {
    report.outboundIp = "unknown";
  }
  if (report.configured) {
    try {
      const probe = await probePay0Key();
      report.accepted = probe.status;
      report.message = probe.message;
      report.paymentHost = probe.paymentHost;
      // Also try the secret as the token: a swapped key pair is a common mistake.
      if (!probe.status) {
        const secretProbe = await probePay0Key(pay0Secret());
        report.secretAsToken = secretProbe.status;
        report.secretMessage = secretProbe.message;
      }
    } catch (error) {
      report.accepted = false;
      report.message = String(error?.message || "unknown");
    }
  }
  res.json(report);
});

appRouter.post("/payments/orders", requireUser, idempotent("payment-orders", async (req, res, next) => {
  try {
    const settings = getSettings();
    const amountPaise = readAmountPaise(req.body);
    if (!validAmount(amountPaise)) throw bad("Enter a valid amount.");
    if (amountPaise < settings.minDepositPaise) {
      throw bad(`Minimum deposit is ₹${(settings.minDepositPaise / 100).toFixed(0)}.`);
    }
    if (amountPaise > MAX_DEPOSIT_PAISE) throw bad(`Maximum deposit is ${inr(MAX_DEPOSIT_PAISE)}.`);
    enforceLimit(`payment-order-user:${req.user._id}`, 10, 10 * 60 * 1000, "Too many payment attempts.");
    if (!pay0Enabled()) {
      throw bad("Online payment is not available right now. Please try again later.");
    }
    const id = newId();
    db.prepare(
      "INSERT INTO deposits (id, user_id, amount_paise, provider, provider_order_id, status, created_at) VALUES (?, ?, ?, 'pay0', ?, 'processing', ?)",
    ).run(id, req.user._id, amountPaise, id, now());
    let order;
    try {
      order = await createPay0Order({
        orderId: id,
        amountRupees: amountPaise / 100,
        mobile: req.user.phone,
        name: req.user.name || "Royal Club Player",
      });
    } catch (error) {
      db.prepare("UPDATE deposits SET status = 'failed' WHERE id = ?").run(id);
      throw bad(error?.message || "The payment gateway is not responding. Try again.");
    }
    db.prepare("UPDATE deposits SET payment_url = ?, provider_order_id = ? WHERE id = ?").run(
      order.paymentUrl,
      order.providerOrderId,
      id,
    );
    res.status(201).json({ order: pay0OrderJson(db.prepare("SELECT * FROM deposits WHERE id = ?").get(id)) });
  } catch (error) {
    next(error);
  }
}));

appRouter.post("/payments/orders/:id/sync", requireUser, async (req, res, next) => {
  try {
    const row = db
      .prepare("SELECT * FROM deposits WHERE id = ? AND user_id = ?")
      .get(String(req.params.id), req.user._id);
    if (!row) throw new HttpError(404, "Payment order not found.");
    enforceLimit(`pay-sync-user:${req.user._id}`, 30, 60 * 1000, "Too many status checks.");
    let fresh = row;
    if (row.status !== "paid") {
      const state = await checkPay0Order(row.provider_order_id || row.id);
      fresh = applyPay0State(row, state);
    }
    const user = db.prepare("SELECT * FROM users WHERE id = ?").get(req.user._id);
    const credited = fresh.status === "paid";
    res.json({
      order: pay0OrderJson(fresh),
      walletBalance: user.balance_paise / 100,
      credited,
      message: credited
        ? "Payment received and added to your wallet."
        : fresh.status === "failed"
          ? "Payment was not completed. Please start a new payment."
          : "Payment is still pending.",
    });
  } catch (error) {
    next(error);
  }
});

// Called when the member closes the payment page or taps Cancel. The gateway is
// asked one last time: a payment that already went through is credited; any
// other order is closed as failed, so it never shows as Pending without money.
appRouter.post("/payments/orders/:id/cancel", requireUser, async (req, res, next) => {
  try {
    const row = db
      .prepare("SELECT * FROM deposits WHERE id = ? AND user_id = ?")
      .get(String(req.params.id), req.user._id);
    if (!row) throw new HttpError(404, "Payment order not found.");
    enforceLimit(`pay-cancel-user:${req.user._id}`, 20, 60 * 1000, "Too many status checks.");
    let fresh = row;
    if (row.status === "processing") {
      let state = null;
      try {
        state = await checkPay0Order(row.provider_order_id || row.id);
      } catch {
        state = null;
      }
      if (state) {
        fresh = applyPay0State(row, state, { closed: true });
      } else {
        // Gateway not reachable. The order is closed here; if the money did go
        // through, the webhook or a later history check still credits it.
        db.prepare("UPDATE deposits SET status = 'failed' WHERE id = ? AND status = 'processing'").run(row.id);
        fresh = db.prepare("SELECT * FROM deposits WHERE id = ?").get(row.id);
      }
    }
    const user = db.prepare("SELECT * FROM users WHERE id = ?").get(req.user._id);
    const credited = fresh.status === "paid";
    res.json({
      order: pay0OrderJson(fresh),
      walletBalance: user.balance_paise / 100,
      credited,
      message: credited
        ? "Payment received and added to your wallet."
        : fresh.status === "failed"
          ? "Payment was not completed. Please start a new payment."
          : "Payment is still pending.",
    });
  } catch (error) {
    next(error);
  }
});

// Pay0 calls this URL after a payment. The hash proves it is genuine.
appRouter.post("/payments/webhook", (req, res) => {
  const secret = pay0Secret();
  if (!secret) return res.status(503).json({ error: "Webhook secret is not set." });
  const body = req.body || {};
  const orderId = String(body.order_id ?? "");
  const received = String(body.hash ?? "");
  const expected = crypto.createHmac("sha256", secret).update(orderId).digest("hex");
  const a = Buffer.from(expected, "utf8");
  const b = Buffer.from(received, "utf8");
  if (a.length !== b.length || !crypto.timingSafeEqual(a, b)) {
    return res.status(403).json({ error: "Invalid signature." });
  }
  if (String(body.status ?? "").toUpperCase() === "SUCCESS") {
    creditPay0Deposit(orderId, String(body.utr ?? ""));
  }
  res.json({ ok: true });
});

appRouter.get("/payments/return", (_req, res) => {
  res
    .type("html")
    .send(
      "<!doctype html><meta name=viewport content='width=device-width,initial-scale=1'>" +
        "<title>Payment</title><body style='font-family:sans-serif;text-align:center;padding:40px'>" +
        "<h2>Payment submitted</h2><p>Return to the Royal Club Pro app and tap Check Status.</p></body>",
    );
});

appRouter.get("/withdrawals", requireUser, (req, res) => {
  const rows = db
    .prepare("SELECT * FROM withdrawals WHERE user_id = ? ORDER BY created_at DESC LIMIT 100")
    .all(req.user._id);
  res.json(
    rows.map((row) => ({
      _id: row.id,
      id: row.id,
      amountPaise: row.amount_paise,
      method: row.method,
      status: row.status,
      adminNote: row.admin_note || "",
      createdAt: row.created_at,
      // Shapes used by the Android app (MemberWithdrawalDto).
      destination: row.method === "bank" ? "Bank account" : "UPI",
      payoutDetails: row.payment_details || "",
      amount: row.amount_paise / 100,
      timestamp: row.created_at,
    })),
  );
});

/** True only inside the admin-set withdrawal hours (India time). */
function inWithdrawalWindow(settings) {
  const start = minutesOf(settings.withdrawalStart) ?? 9 * 60;
  const end = minutesOf(settings.withdrawalEnd) ?? 23 * 60 + 59;
  const nowMinutes = istClock().minutes;
  return start <= end ? nowMinutes >= start && nowMinutes <= end : nowMinutes >= start || nowMinutes <= end;
}

// Sends the withdrawal OTP to the member's email address.
appRouter.post("/withdrawals/otp", requireUser, async (req, res, next) => {
  try {
    const settings = getSettings();
    if (!settings.withdrawEnabled) throw bad("Withdrawals are paused right now.");
    if (!inWithdrawalWindow(settings)) {
      throw bad(
        `Withdrawal requests are accepted between ${to12Hour(settings.withdrawalStart)} and ${to12Hour(settings.withdrawalEnd)}.`,
      );
    }
    const amountPaise = readAmountPaise(req.body);
    if (!validAmount(amountPaise)) throw bad("Enter a valid amount.");
    if (amountPaise < settings.minWithdrawalPaise) {
      throw bad(`Minimum withdrawal is ₹${(settings.minWithdrawalPaise / 100).toFixed(0)}.`);
    }
    if (amountPaise > settings.maxWithdrawalPaise) {
      throw bad(`Maximum withdrawal is ₹${(settings.maxWithdrawalPaise / 100).toFixed(0)}.`);
    }
    if (amountPaise > MAX_WITHDRAWAL_PAISE) {
      throw bad(`Maximum withdrawal is ${inr(MAX_WITHDRAWAL_PAISE)}.`);
    }
    const user = db.prepare("SELECT * FROM users WHERE id = ?").get(req.user._id);
    if (!user) throw new HttpError(401, "Authentication required.");
    if (user.balance_paise < amountPaise) throw bad("Wallet balance is too low.");

    // The withdrawal email is locked once verified. Only admin can change it.
    const email = String(user.email || "").trim();
    if (!email || !user.email_verified) {
      throw bad("Verify your email first. Only admin can change your withdrawal email.");
    }
    if (!emailOtpConfigured()) {
      throw new HttpError(503, "Email OTP is not set up on the server yet. Please contact support.");
    }
    const info = await issueWithdrawOtp({
      userId: user.id,
      email,
      name: user.name,
      amountPaise,
    });
    res.json({ sent: true, email: info.email, message: `OTP sent to ${info.email}` });
  } catch (error) {
    next(error);
  }
});

appRouter.post("/withdrawals", requireUser, idempotent("withdrawals", (req, res) => {
  const settings = getSettings();
  if (!settings.withdrawEnabled) throw bad("Withdrawals are paused right now.");
  if (!inWithdrawalWindow(settings)) {
    throw bad(
      `Withdrawal requests are accepted between ${to12Hour(settings.withdrawalStart)} and ${to12Hour(settings.withdrawalEnd)}.`,
    );
  }
  const amountPaise = readAmountPaise(req.body);
  if (!validAmount(amountPaise)) throw bad("Enter a valid amount.");
  if (amountPaise < settings.minWithdrawalPaise) {
    throw bad(`Minimum withdrawal is ₹${(settings.minWithdrawalPaise / 100).toFixed(0)}.`);
  }
  if (amountPaise > settings.maxWithdrawalPaise) {
    throw bad(`Maximum withdrawal is ₹${(settings.maxWithdrawalPaise / 100).toFixed(0)}.`);
  }
  if (amountPaise > MAX_WITHDRAWAL_PAISE) {
    throw bad(`Maximum withdrawal is ${inr(MAX_WITHDRAWAL_PAISE)}.`);
  }
  const user = db.prepare("SELECT * FROM users WHERE id = ?").get(req.user._id);
  if (user.balance_paise < amountPaise) throw bad("Wallet balance is too low.");

  // Method and payout details are checked before the OTP so a bad request
  // never uses up the code.
  const method = String(req.body?.method ?? "").toLowerCase() === "bank" ? "bank" : "upi";
  if (method === "upi" && settings.upiWithdrawEnabled === false) {
    throw bad("UPI withdrawal is currently unavailable. Please choose Bank.");
  }
  let details = {};
  try {
    details = req.body?.paymentDetails ?? req.body?.details ?? JSON.parse(user.bank_details || "{}");
  } catch {
    details = {};
  }
  const pendingOf = (userId) =>
    db
      .prepare("SELECT COALESCE(SUM(amount_paise),0) AS n FROM withdrawals WHERE user_id = ? AND status = 'pending'")
      .get(userId).n;
  if (pendingOf(user.id) > 0) throw bad("You already have a pending withdrawal request.");

  enforceLimit(`withdraw-request-user:${user.id}`, 10, 10 * 60 * 1000, "Too many withdrawal requests.");

  // Every withdrawal needs the code sent to the member's email.
  const otp = String(req.body?.otp ?? "").trim();
  if (!hasPendingOtp(user.id)) throw bad("Press Send OTP first. The code goes to your email.");
  if (!otp) throw bad("Enter the OTP sent to your email.");
  const verified = verifyWithdrawOtp(user.id, otp);
  if (verified.amountPaise !== amountPaise) {
    throw bad("This OTP was for a different amount. Please request a new OTP.");
  }

  const id = newId();
  const stamp = now();
  let newBalancePaise = user.balance_paise - amountPaise;
  // Hold the money at request time: the wallet is debited and the request is
  // saved in one transaction. A rejected request gets a refund. An approved
  // one is already paid, so the admin review never debits again.
  db.transaction(() => {
    if (pendingOf(user.id) > 0) throw bad("You already have a pending withdrawal request.");
    newBalancePaise = debit(user.id, amountPaise, "withdrawal", "Withdrawal request", id);
    db.prepare(
      `INSERT INTO withdrawals (id, user_id, amount_paise, method, payment_details, status, created_at, held_paise)
       VALUES (?, ?, ?, ?, ?, 'pending', ?, ?)`,
    ).run(id, user.id, amountPaise, method, JSON.stringify(details ?? {}), stamp, amountPaise);
  })();
  const withdrawal = {
    _id: id,
    id,
    amountPaise,
    amount: amountPaise / 100,
    status: "pending",
    method,
    destination: method === "bank" ? "Bank account" : "UPI",
    payoutDetails: JSON.stringify(details ?? {}),
    adminNote: "",
    timestamp: stamp,
  };
  res.status(201).json({
    ...withdrawal,
    walletBalance: newBalancePaise / 100,
    withdrawal,
    // The amount is held from the wallet now. A rejected request is refunded.
    passbookEntry: {
      id,
      title: "Withdrawal request",
      referenceCode: id,
      dateTimeLabel: stamp,
      categoryLabel: "withdrawal",
      transactionType: "withdrawal",
      gameType: "",
      session: "",
      numberValue: "",
      isDebit: true,
      amount: amountPaise / 100,
      balanceBefore: user.balance_paise / 100,
      balanceAfter: newBalancePaise / 100,
      details: [
        "Withdrawal pending review",
        "Amount held from wallet",
        method === "bank" ? "Bank transfer" : "UPI",
        method === "bank"
          ? [details?.bankName, details?.accountNumber, details?.ifscCode]
              .map((part) => String(part || "").trim())
              .filter(Boolean)
              .join(" • ")
          : [details?.upiName || details?.holderName, details?.upiId || details?.upiIdOrPhone]
              .map((part) => String(part || "").trim())
              .filter(Boolean)
              .join(" • "),
      ]
        .filter(Boolean)
        .join("\n"),
    },
  });
}));

appRouter.put("/session/payout-details", requireUser, (req, res) => {
  const user = db.prepare("SELECT * FROM users WHERE id = ?").get(req.user._id);
  let existing = {};
  try {
    existing = JSON.parse(user?.bank_details || "{}") || {};
  } catch {
    existing = {};
  }
  const body = req.body && typeof req.body === "object" ? req.body : {};
  const text = (value) => (typeof value === "string" ? value.trim() : "");
  const pick = (...keys) => {
    for (const key of keys) {
      const v = text(body[key]);
      if (v) return v;
    }
    for (const key of keys) {
      const v = text(existing[key]);
      if (v) return v;
    }
    return "";
  };
  const holder = pick(
    "accountHolderName", "accountHolder", "account_holder_name", "holderName", "upiName",
  );
  const upi = pick("upiIdOrPhone", "upiId", "upi_id_or_phone", "upi_id");
  const accountNumber = pick("bankAccountNumber", "accountNumber", "bank_account_number", "account_number");
  const ifsc = pick("ifscCode", "bankIfsc", "ifsc_code").toUpperCase();
  const bankName = pick("bankName", "bank_name");
  // Keep both naming styles: the app reads camelCase, the admin panel reads
  // accountHolder/accountNumber/upiName/upiId.
  const details = {
    upiIdOrPhone: upi,
    upiId: upi,
    accountHolderName: holder,
    accountHolder: holder,
    upiName: holder,
    bankAccountNumber: accountNumber,
    accountNumber,
    ifscCode: ifsc,
    bankName,
  };
  db.prepare("UPDATE users SET bank_details = ? WHERE id = ?").run(
    JSON.stringify(details),
    req.user._id,
  );
  res.json(details);
});

const clockLabel = (iso) => {
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) return "";
  return date.toLocaleTimeString("en-IN", { hour: "2-digit", minute: "2-digit", hour12: true });
};

const dateLabel = (iso) => {
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) return "";
  return date.toLocaleDateString("en-IN", { day: "2-digit", month: "short", year: "numeric" });
};

const notificationTranslationQueue = new Set();
/** Fills missing title and body translations in the background, once per row. */
function queueNotificationTranslations(row) {
  if (!row || notificationTranslationQueue.has(row.id)) return;
  const hasTitle = Object.keys(parseTranslations(row.title_translations)).length > 0;
  const hasBody = Object.keys(parseTranslations(row.body_translations)).length > 0;
  if (hasTitle && hasBody) return;
  notificationTranslationQueue.add(row.id);
  void Promise.all([
    hasTitle ? Promise.resolve(null) : translateAll(row.title),
    hasBody ? Promise.resolve(null) : translateAll(row.body),
  ])
    .then(([titleTranslations, bodyTranslations]) => {
      if (titleTranslations && Object.keys(titleTranslations).length > 0) {
        db.prepare("UPDATE notifications SET title_translations = ? WHERE id = ?").run(JSON.stringify(titleTranslations), row.id);
      }
      if (bodyTranslations && Object.keys(bodyTranslations).length > 0) {
        db.prepare("UPDATE notifications SET body_translations = ? WHERE id = ?").run(JSON.stringify(bodyTranslations), row.id);
      }
    })
    .catch((error) => console.error(`notification translation failed: ${error.message}`))
    .finally(() => notificationTranslationQueue.delete(row.id));
}

appRouter.get("/notifications", requireUser, (req, res) => {
  const rows = db
    .prepare("SELECT * FROM notifications WHERE user_id IS NULL OR user_id = ? ORDER BY created_at DESC LIMIT 100")
    .all(req.user._id);
  rows.slice(0, 8).forEach(queueNotificationTranslations);
  res.json(
    rows.map((row) => ({
      // Shapes used by the Android app (NotificationDto).
      id: row.id,
      title: row.title,
      description: row.body,
      titleTranslations: parseTranslations(row.title_translations),
      descriptionTranslations: parseTranslations(row.body_translations),
      category: row.thread_id ? "ACCOUNT" : "ANNOUNCEMENT",
      threadId: row.thread_id || "",
      dateLabel: dateLabel(row.created_at),
      timeLabel: clockLabel(row.created_at),
      isRead: Boolean(row.read),
      _id: row.id,
      body: row.body,
      read: Boolean(row.read),
      createdAt: row.created_at,
    })),
  );
});

appRouter.get("/announcements", (_req, res) => {
  res.json([]);
});

/* ---------------------------------------------------------------- support */

const ticketJson = (row) => ({
  id: row.id,
  subject: row.subject,
  category: row.category,
  priority: row.priority,
  message: row.message,
  status: row.status,
  adminReply: row.admin_reply || "",
  createdAt: row.created_at,
});

appRouter.get("/support/tickets", requireUser, (req, res) => {
  const rows = db
    .prepare("SELECT * FROM support_tickets WHERE user_id = ? ORDER BY created_at DESC LIMIT 50")
    .all(req.user._id);
  res.json(rows.map(ticketJson));
});

appRouter.post("/support/tickets", requireUser, (req, res) => {
  const subject = String(req.body?.subject ?? "").trim();
  const message = String(req.body?.message ?? "").trim();
  if (!subject || !message) throw bad("Enter a subject and a message.");
  const id = newId();
  db.prepare(
    `INSERT INTO support_tickets (id, user_id, subject, category, priority, message, status, created_at)
     VALUES (?, ?, ?, ?, ?, ?, 'OPEN', ?)`,
  ).run(
    id,
    req.user._id,
    subject,
    String(req.body?.category ?? "TECHNICAL"),
    String(req.body?.priority ?? "NORMAL"),
    message,
    now(),
  );
  res.status(201).json(ticketJson(db.prepare("SELECT * FROM support_tickets WHERE id = ?").get(id)));
});

/* ----------------------------------------------- support live chat */

const VALID_SUPPORT_CHAT_CATEGORIES = new Set([
  "ACCOUNT_ACCESS",
  "SECURITY_MPIN",
  "NOTIFICATIONS",
  "MEMBERSHIP",
  "TECHNICAL",
]);
const SUPPORT_CHAT_KINDS = new Set(["IMAGE", "VIDEO", "AUDIO"]);
const MAX_SUPPORT_ATTACHMENT_BYTES = 6 * 1024 * 1024;
const SUPPORT_WELCOME_TEXT =
  "Welcome to Royal Club Pro \u{1F389}\n\nNamaste \u{1F64F} How can I help you today?";

/** Formats an ISO time as "19/12/2026 • 08:44 PM" in India time, like the app expects. */
export function chatStamp(iso) {
  const date = iso ? new Date(iso) : new Date();
  if (Number.isNaN(date.getTime())) return "";
  const parts = new Intl.DateTimeFormat("en-GB", {
    timeZone: "Asia/Kolkata",
    day: "2-digit",
    month: "2-digit",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
    hour12: true,
  }).formatToParts(date);
  const get = (type) => parts.find((part) => part.type === type)?.value || "";
  const hour = String(Number(get("hour")) || 12).padStart(2, "0");
  return `${get("day")}/${get("month")}/${get("year")} \u2022 ${hour}:${get("minute")} ${get("dayPeriod").toUpperCase()}`;
}

/** Reads one chat attachment. The app sends the file as base64 inside JSON. */
function parseSupportChatAttachment(raw) {
  if (!raw || typeof raw !== "object") return { attachment: null, error: null };
  const kind = String(raw.kind ?? "").trim().toUpperCase();
  const mime = String(raw.mime ?? "").trim().toLowerCase();
  const fileName = String(raw.fileName ?? "").trim().slice(0, 180);
  const rawData = String(raw.dataBase64 ?? "").trim();
  if (!rawData) return { attachment: null, error: null };
  if (!SUPPORT_CHAT_KINDS.has(kind)) {
    return { attachment: null, error: "Attach an image, a video or an audio file." };
  }
  if (!/^(image|video|audio)\//.test(mime)) {
    return { attachment: null, error: "This file type is not supported." };
  }
  const data = rawData.replace(/^data:[^;]+;base64,/, "").replace(/\s+/g, "");
  if (!/^[A-Za-z0-9+/]+={0,2}$/.test(data)) {
    return { attachment: null, error: "The attached file is damaged. Choose it again." };
  }
  const size = Math.floor((data.length * 3) / 4);
  if (size > MAX_SUPPORT_ATTACHMENT_BYTES) {
    return { attachment: null, error: "The file is larger than 6 MB. Choose a smaller one." };
  }
  return { attachment: { kind, mime, fileName, size, data }, error: null };
}

function chatMessageJson(row) {
  return {
    id: row.id,
    sender: row.sender,
    senderName: row.sender_name || "",
    body: row.body || "",
    attachment: row.attachment_id
      ? {
          id: row.attachment_id,
          kind: row.attachment_kind || "",
          url: `/support/attachments/${row.attachment_id}`,
          fileName: row.attachment_name || "",
        }
      : null,
    createdAt: chatStamp(row.created_at),
  };
}

export function chatThreadJson(row, messages) {
  return {
    id: row.id,
    category: row.category,
    reason: row.reason || "",
    status: row.status,
    unread: Number(row.user_unread || 0),
    lastMessage: row.last_body || "",
    lastMessageAt: chatStamp(row.last_message_at || row.created_at),
    createdAt: chatStamp(row.created_at),
    messages: (messages || []).map(chatMessageJson),
  };
}

export function chatMessagesFor(threadId) {
  return db
    .prepare("SELECT * FROM support_chat_messages WHERE thread_id = ? ORDER BY created_at ASC, rowid ASC LIMIT 500")
    .all(threadId);
}

function supportThreadForUser(threadId, userId) {
  const row = db
    .prepare(
      `SELECT t.*, (SELECT m.body FROM support_chat_messages m
                     WHERE m.thread_id = t.id ORDER BY m.created_at DESC, m.rowid DESC LIMIT 1) AS last_body
         FROM support_chat_threads t
        WHERE t.id = ? AND t.user_id = ? LIMIT 1`,
    )
    .get(threadId, userId);
  if (!row) throw new HttpError(404, "Chat not found.");
  return row;
}

export function insertSupportChatMessage({ threadId, sender, senderName = "", body = "", attachment = null }) {
  const messageId = newId();
  let attachmentId = null;
  if (attachment) {
    attachmentId = newId();
    db.prepare(
      `INSERT INTO support_chat_attachments (id, thread_id, kind, mime, file_name, size_bytes, data, created_at)
       VALUES (?, ?, ?, ?, ?, ?, ?, ?)`,
    ).run(attachmentId, threadId, attachment.kind, attachment.mime, attachment.fileName || "", Number(attachment.size || 0), attachment.data, now());
  }
  db.prepare(
    `INSERT INTO support_chat_messages (id, thread_id, sender, sender_name, body, attachment_id, attachment_kind, attachment_name, created_at)
     VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)`,
  ).run(messageId, threadId, sender, senderName, body, attachmentId, attachment ? attachment.kind : null, attachment ? attachment.fileName || "" : null, now());
  return messageId;
}

appRouter.get("/support/chat/threads", requireUser, (req, res) => {
  const rows = db
    .prepare(
      `SELECT t.*, (SELECT m.body FROM support_chat_messages m
                     WHERE m.thread_id = t.id ORDER BY m.created_at DESC, m.rowid DESC LIMIT 1) AS last_body
         FROM support_chat_threads t
        WHERE t.user_id = ?
        ORDER BY t.last_message_at DESC
        LIMIT 50`,
    )
    .all(req.user._id);
  res.json(rows.map((row) => chatThreadJson(row)));
});

appRouter.post("/support/chat/threads", requireUser, (req, res) => {
  const category = String(req.body?.category ?? "").trim().toUpperCase();
  const reason = String(req.body?.reason ?? "").trim().slice(0, 120);
  const message = String(req.body?.message ?? "").trim().slice(0, 4000);
  if (!VALID_SUPPORT_CHAT_CATEGORIES.has(category)) throw bad("Choose the problem type first.");
  if (!reason) throw bad("Choose the reason for your problem.");
  const id = newId();
  const ts = now();
  db.prepare(
    `INSERT INTO support_chat_threads (id, user_id, category, reason, status, user_unread, admin_unread, last_message_at, created_at, updated_at)
     VALUES (?, ?, ?, ?, 'OPEN', 0, 1, ?, ?, ?)`,
  ).run(id, req.user._id, category, reason, ts, ts, ts);
  // Every new chat opens with a welcome message from the support team.
  insertSupportChatMessage({
    threadId: id,
    sender: "ADMIN",
    senderName: "Support Team",
    body: SUPPORT_WELCOME_TEXT,
  });
  if (message) {
    insertSupportChatMessage({ threadId: id, sender: "USER", senderName: req.user.name || "", body: message });
  }
  db.prepare("UPDATE support_chat_threads SET last_message_at = ?, admin_unread = ?, updated_at = ? WHERE id = ?").run(
    now(),
    message ? 1 : 0,
    now(),
    id,
  );
  const row = supportThreadForUser(id, req.user._id);
  res.status(201).json(chatThreadJson(row, chatMessagesFor(id)));
});

appRouter.get("/support/chat/threads/:id", requireUser, (req, res) => {
  const row = supportThreadForUser(req.params.id, req.user._id);
  db.prepare("UPDATE support_chat_threads SET user_unread = 0 WHERE id = ?").run(row.id);
  row.user_unread = 0;
  res.json(chatThreadJson(row, chatMessagesFor(row.id)));
});

appRouter.post("/support/chat/threads/:id/messages", requireUser, (req, res) => {
  const body = String(req.body?.body ?? "").trim().slice(0, 4000);
  const parsed = parseSupportChatAttachment(req.body?.attachment);
  if (parsed.error) throw bad(parsed.error);
  if (!body && !parsed.attachment) throw bad("Write a message or attach a file.");
  const row = supportThreadForUser(req.params.id, req.user._id);
  if (row.status === "RESOLVED") throw bad("This chat is closed. Start a new chat.");
  insertSupportChatMessage({
    threadId: row.id,
    sender: "USER",
    senderName: req.user.name || "",
    body,
    attachment: parsed.attachment,
  });
  const ts = now();
  db.prepare(
    `UPDATE support_chat_threads
        SET last_message_at = ?, updated_at = ?, admin_unread = admin_unread + 1, user_unread = 0
      WHERE id = ?`,
  ).run(ts, ts, row.id);
  const updated = supportThreadForUser(row.id, req.user._id);
  res.status(201).json(chatThreadJson(updated, chatMessagesFor(row.id)));
});

appRouter.post("/support/chat/threads/:id/close", requireUser, (req, res) => {
  const row = supportThreadForUser(req.params.id, req.user._id);
  const ts = now();
  db.prepare("UPDATE support_chat_threads SET status = 'RESOLVED', user_unread = 0, updated_at = ? WHERE id = ?").run(ts, row.id);
  const updated = supportThreadForUser(row.id, req.user._id);
  res.json(chatThreadJson(updated, chatMessagesFor(row.id)));
});

appRouter.post("/support/chat/threads/:id/rating", requireUser, (req, res) => {
  const row = supportThreadForUser(req.params.id, req.user._id);
  const rating = Number(req.body?.rating);
  if (!Number.isInteger(rating) || rating < 1 || rating > 5) {
    throw bad("Choose a rating from 1 to 5.");
  }
  db.prepare("UPDATE support_chat_threads SET rating = ?, updated_at = ? WHERE id = ?").run(rating, now(), row.id);
  res.json({ message: "Thanks for your feedback." });
});

// Random attachment ids let the app image loader open these links without a token.
// Range support lets phone players stream and seek voice notes and videos.
appRouter.get("/support/attachments/:id", (req, res) => {
  const row = db.prepare("SELECT * FROM support_chat_attachments WHERE id = ? LIMIT 1").get(req.params.id);
  if (!row) throw new HttpError(404, "Attachment not found.");
  const buffer = Buffer.from(row.data, "base64");
  const total = buffer.length;
  const safeName = String(row.file_name || "attachment").replace(/[^A-Za-z0-9._-]/g, "_") || "attachment";
  res.setHeader("Content-Type", row.mime || "application/octet-stream");
  res.setHeader("Accept-Ranges", "bytes");
  res.setHeader("Cache-Control", "private, max-age=86400");
  res.setHeader("Content-Disposition", `inline; filename="${safeName}"`);
  const rangeHeader = req.headers.range ? String(req.headers.range).trim() : "";
  const match = rangeHeader ? /^bytes=(\d*)-(\d*)$/.exec(rangeHeader) : null;
  if (rangeHeader && !match) {
    res.status(416);
    res.setHeader("Content-Range", `bytes */${total}`);
    res.end();
    return;
  }
  if (match) {
    let start;
    let end;
    if (match[1] === "") {
      const suffix = Number(match[2]);
      if (!Number.isFinite(suffix) || suffix <= 0) {
        res.status(416);
        res.setHeader("Content-Range", `bytes */${total}`);
        res.end();
        return;
      }
      start = Math.max(0, total - suffix);
      end = total - 1;
    } else {
      start = Number(match[1]);
      end = match[2] === "" ? total - 1 : Math.min(Number(match[2]), total - 1);
    }
    if (!Number.isFinite(start) || !Number.isFinite(end) || start > end || start < 0 || start >= total) {
      res.status(416);
      res.setHeader("Content-Range", `bytes */${total}`);
      res.end();
      return;
    }
    res.status(206);
    res.setHeader("Content-Range", `bytes ${start}-${end}/${total}`);
    res.setHeader("Content-Length", String(end - start + 1));
    res.end(buffer.subarray(start, end + 1));
    return;
  }
  res.setHeader("Content-Length", String(total));
  res.end(buffer);
});

appRouter.post("/notifications/fcm-token", requireUser, (req, res) => {
  const token = String(req.body?.token ?? "").trim();
  if (!token) throw bad("FCM registration token is required.");
  saveDeviceToken({
    userId: req.user._id,
    token,
    platform: req.body?.platform,
    topics: req.body?.topics,
    appVersion: req.body?.appVersion,
  });
  res.json({ message: "FCM device token synced." });
});

appRouter.post("/notifications/:id/read", requireUser, (req, res) => {
  // Only the owner's own notifications can be marked. Broadcast rows (user_id NULL)
  // are shared, so a member must never change them.
  db.prepare("UPDATE notifications SET read = 1 WHERE id = ? AND user_id = ?").run(
    req.params.id,
    req.user._id,
  );
  res.status(204).end();
});

appRouter.get("/referrals/stats", requireUser, (req, res) => {
  const members = db
    .prepare("SELECT id, name, phone, disabled, created_at FROM users WHERE referred_by = ?")
    .all(req.user._id);
  res.json({
    referralCode: req.user.referralCode,
    referredCount: members.length,
    referredUsers: members.map((row) => ({
      _id: row.id,
      name: row.name,
      phone: maskPhone(row.phone),
      disabled: Boolean(row.disabled),
      createdAt: row.created_at,
    })),
  });
});

export function credit(userId, amountPaise, kind, particulars, referenceId = "") {
  const user = db.prepare("SELECT * FROM users WHERE id = ?").get(userId);
  // A deleted member can still have old bids; skip the wallet write safely.
  if (!user) return null;
  const before = user.balance_paise;
  const after = before + amountPaise;
  db.prepare("UPDATE users SET balance_paise = ? WHERE id = ?").run(after, userId);
  // Every bonus credit also counts in total_bonus_paise.
  if (kind === "bonus") {
    db.prepare("UPDATE users SET total_bonus_paise = total_bonus_paise + ? WHERE id = ?").run(
      amountPaise,
      userId,
    );
  }
  db.prepare(
    `INSERT INTO transactions (id, user_id, amount_paise, previous_balance_paise, balance_after_paise,
      kind, direction, reference_id, particulars, created_at) VALUES (?, ?, ?, ?, ?, ?, 'credit', ?, ?, ?)`,
  ).run(newId(), userId, amountPaise, before, after, kind, referenceId, particulars, now());
  return after;
}

export function debit(userId, amountPaise, kind, particulars, referenceId = "") {
  const user = db.prepare("SELECT * FROM users WHERE id = ?").get(userId);
  // A deleted member can still have old bids; skip the wallet write safely.
  if (!user) return null;
  const before = user.balance_paise;
  const after = before - amountPaise;
  if (after < 0) throw bad("Wallet balance is too low.");
  db.prepare("UPDATE users SET balance_paise = ? WHERE id = ?").run(after, userId);
  db.prepare(
    `INSERT INTO transactions (id, user_id, amount_paise, previous_balance_paise, balance_after_paise,
      kind, direction, reference_id, particulars, created_at) VALUES (?, ?, ?, ?, ?, ?, 'debit', ?, ?, ?)`,
  ).run(newId(), userId, amountPaise, before, after, kind, referenceId, particulars, now());
  return after;
}
