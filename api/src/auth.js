import bcrypt from "bcryptjs";
import { db, newId, now } from "./db.js";
import { HttpError, newToken, parseCookies, setSessionCookie, clearSessionCookie } from "./http.js";

const ADMIN_COOKIE = "rc_admin";
const USER_COOKIE = "rc_user";
const ADMIN_TTL_DAYS = 7;

export const adminPermissions = [
  "dashboard",
  "users",
  "users.manage",
  "users.wallet",
  "markets",
  "market.chart",
  "market.records",
  "results",
  "market.winners",
  "market.data",
  "reports",
  "transactions",
  "withdrawals.approve",
  "support",
  "banners",
  "notifications",
  "appUpdate",
  "content",
  "settings",
  "staff",
];

export function adminPublic(row) {
  return {
    _id: row.id,
    email: row.email,
    name: row.name,
    permissions: row.permissions ? JSON.parse(row.permissions) : adminPermissions,
    disabled: Boolean(row.disabled),
    createdAt: row.created_at,
  };
}

export function userPublic(row) {
  const mpinLockedUntil =
    row.mpin_locked_until && new Date(row.mpin_locked_until).getTime() > Date.now()
      ? row.mpin_locked_until
      : null;
  return {
    _id: row.id,
    id: row.id,
    name: row.name,
    phone: row.phone,
    email: row.email,
    emailVerified: Boolean(row.email_verified),
    address: row.address ?? "",
    pincode: row.pincode ?? "",
    city: row.city ?? "",
    state: row.state ?? "",
    pan: row.pan ?? "",
    referralCode: row.referral_code,
    disabled: Boolean(row.disabled),
    balancePaise: row.balance_paise,
    // Rupee amount for the Android app, which reads "balance".
    balance: (row.balance_paise ?? 0) / 100,
    walletBalance: (row.balance_paise ?? 0) / 100,
    totalGameAmountPaise: row.total_game_paise,
    totalWonPaise: row.total_won_paise,
    totalWithdrawPaise: row.total_withdraw_paise,
    totalBonusPaise: row.total_bonus_paise,
    bankDetails: row.bank_details ? JSON.parse(row.bank_details) : null,
    createdAt: row.created_at,
    // The app uses these to skip MPIN setup while the server lock is active.
    mpinSet: Boolean(row.mpin_hash),
    mpinLocked: Boolean(mpinLockedUntil),
    mpinLockedUntil,
  };
}

export function createAdminSession(res, adminId) {
  const id = newToken();
  const expires = new Date(Date.now() + ADMIN_TTL_DAYS * 86400000).toISOString();
  db.prepare("INSERT INTO admin_sessions (id, admin_id, created_at, expires_at) VALUES (?, ?, ?, ?)").run(
    id,
    adminId,
    now(),
    expires,
  );
  setSessionCookie(res, ADMIN_COOKIE, id, ADMIN_TTL_DAYS * 86400);
  return id;
}

export function clearAdminSessions(res, adminId) {
  if (adminId) db.prepare("DELETE FROM admin_sessions WHERE admin_id = ?").run(adminId);
  clearSessionCookie(res, ADMIN_COOKIE);
}

export function currentAdmin(req) {
  const cookies = parseCookies(req.headers.cookie);
  const token = cookies[ADMIN_COOKIE];
  if (!token) return null;
  const session = db
    .prepare("SELECT * FROM admin_sessions WHERE id = ? AND expires_at > ?")
    .get(token, now());
  if (!session) return null;
  const admin = db.prepare("SELECT * FROM admins WHERE id = ? AND disabled = 0").get(session.admin_id);
  return admin ? adminPublic(admin) : null;
}

export function requireAdmin(req, _res, next) {
  const admin = currentAdmin(req);
  if (!admin) return next(new HttpError(401, "Authentication required."));
  req.admin = admin;
  return next();
}

export function requirePermission(permission) {
  return (req, _res, next) => {
    if (!req.admin) return next(new HttpError(401, "Authentication required."));
    if (req.admin.permissions && !req.admin.permissions.includes(permission)) {
      return next(new HttpError(403, "You do not have access to this section."));
    }
    return next();
  };
}

export function requireAnyPermission(...permissions) {
  return (req, _res, next) => {
    if (!req.admin) return next(new HttpError(401, "Authentication required."));
    if (req.admin.permissions && !permissions.some((item) => req.admin.permissions.includes(item))) {
      return next(new HttpError(403, "You do not have access to this section."));
    }
    return next();
  };
}

export function createUserSession(res, userId, meta = {}) {
  const accessToken = newToken();
  const refreshToken = newToken();
  const expires = new Date(Date.now() + 30 * 86400000).toISOString();
  const deviceId = String(meta.deviceId || "").trim();
  const deviceName = String(meta.deviceName || "").trim();
  const ip = String(meta.ip || "").trim();
  // One device at a time: a new sign-in ends every older session of this user.
  if (deviceId) db.prepare("DELETE FROM user_sessions WHERE user_id = ?").run(userId);
  db.prepare(
    `INSERT INTO user_sessions (id, user_id, access_token, refresh_token, created_at, expires_at,
      device_id, device_name, ip) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)`,
  ).run(newId(), userId, accessToken, refreshToken, now(), expires, deviceId || null, deviceName || null, ip || null);
  if (deviceId) {
    db.prepare("UPDATE users SET last_login_at = ?, last_login_ip = ?, last_login_device = ? WHERE id = ?").run(
      now(),
      ip || null,
      deviceName || deviceId,
      userId,
    );
  }
  setSessionCookie(res, USER_COOKIE, accessToken, 30 * 86400);
  return { accessToken, refreshToken };
}

export function currentUser(req) {
  let token = null;
  const header = req.headers.authorization;
  if (header && header.startsWith("Bearer ")) token = header.slice(7).trim();
  if (!token) {
    token = parseCookies(req.headers.cookie)[USER_COOKIE] || null;
  }
  if (!token) return null;
  const session = db
    .prepare("SELECT * FROM user_sessions WHERE access_token = ? AND expires_at > ?")
    .get(token, now());
  if (!session) return null;
  const user = db.prepare("SELECT * FROM users WHERE id = ?").get(session.user_id);
  if (!user || user.disabled) return null;
  return userPublic(user);
}

export function requireUser(req, _res, next) {
  const user = currentUser(req);
  if (!user) return next(new HttpError(401, "Authentication required."));
  req.user = user;
  return next();
}

export function clearUserSessions(res, userId) {
  db.prepare("DELETE FROM user_sessions WHERE user_id = ?").run(userId);
  clearSessionCookie(res, USER_COOKIE);
}

export function checkPassword(plain, hash) {
  try {
    return bcrypt.compareSync(plain, hash);
  } catch {
    return false;
  }
}
