import Database from "better-sqlite3";
import crypto from "node:crypto";
import fs from "node:fs";
import path from "node:path";
import bcrypt from "bcryptjs";
import { newReferralCode, normalizeReferralCode } from "./referrals.js";

export const newId = () => crypto.randomBytes(12).toString("hex");
export const now = () => new Date().toISOString();

function pickDataDir() {
  const wanted = process.env.DATA_DIR || path.join(process.cwd(), "data");
  try {
    fs.mkdirSync(wanted, { recursive: true });
    return wanted;
  } catch (error) {
    const fallback = path.join(process.cwd(), "data");
    console.error(`DATA_DIR ${wanted} is not usable (${error.message}). Using ${fallback}.`);
    fs.mkdirSync(fallback, { recursive: true });
    return fallback;
  }
}

const dataDir = pickDataDir();

const dbFile = process.env.DATABASE_FILE || path.join(dataDir, "royalclub.db");
export const db = new Database(dbFile);
db.pragma("journal_mode = WAL");

db.exec(`
CREATE TABLE IF NOT EXISTS admins (
  id TEXT PRIMARY KEY,
  email TEXT UNIQUE NOT NULL,
  name TEXT,
  password_hash TEXT NOT NULL,
  permissions TEXT,
  disabled INTEGER NOT NULL DEFAULT 0,
  created_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS admin_sessions (
  id TEXT PRIMARY KEY,
  admin_id TEXT NOT NULL,
  created_at TEXT NOT NULL,
  expires_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS user_sessions (
  id TEXT PRIMARY KEY,
  user_id TEXT NOT NULL,
  access_token TEXT UNIQUE NOT NULL,
  refresh_token TEXT UNIQUE NOT NULL,
  created_at TEXT NOT NULL,
  expires_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS users (
  id TEXT PRIMARY KEY,
  phone TEXT UNIQUE NOT NULL,
  email TEXT,
  name TEXT,
  password_hash TEXT NOT NULL,
  referral_code TEXT,
  referred_by TEXT,
  disabled INTEGER NOT NULL DEFAULT 0,
  block_reason TEXT,
  balance_paise INTEGER NOT NULL DEFAULT 0,
  total_game_paise INTEGER NOT NULL DEFAULT 0,
  total_won_paise INTEGER NOT NULL DEFAULT 0,
  total_withdraw_paise INTEGER NOT NULL DEFAULT 0,
  total_bonus_paise INTEGER NOT NULL DEFAULT 0,
  bank_details TEXT,
  created_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS markets (
  id TEXT PRIMARY KEY,
  slug TEXT UNIQUE NOT NULL,
  name TEXT NOT NULL,
  open_time TEXT NOT NULL,
  close_time TEXT NOT NULL,
  open_bid_last_time TEXT,
  close_bid_last_time TEXT,
  cutoff_minutes INTEGER NOT NULL DEFAULT 10,
  active INTEGER NOT NULL DEFAULT 1,
  saturday_open INTEGER NOT NULL DEFAULT 1,
  sunday_open INTEGER NOT NULL DEFAULT 1,
  jodi_chart_url TEXT,
  panna_chart_url TEXT,
  rate_card TEXT NOT NULL,
  min_paise INTEGER NOT NULL DEFAULT 1000,
  max_paise INTEGER NOT NULL DEFAULT 100000,
  sort_order INTEGER NOT NULL DEFAULT 0,
  created_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS results (
  id TEXT PRIMARY KEY,
  market_id TEXT NOT NULL,
  date TEXT NOT NULL,
  open_panna TEXT,
  close_panna TEXT,
  line TEXT NOT NULL DEFAULT '***-**-***',
  cancelled INTEGER NOT NULL DEFAULT 0,
  open_declared_at TEXT,
  close_declared_at TEXT,
  created_at TEXT NOT NULL,
  UNIQUE (market_id, date)
);

CREATE TABLE IF NOT EXISTS bids (
  id TEXT PRIMARY KEY,
  slip_id TEXT NOT NULL,
  user_id TEXT NOT NULL,
  market_id TEXT NOT NULL,
  market_name TEXT NOT NULL,
  date TEXT NOT NULL,
  session TEXT NOT NULL,
  game TEXT NOT NULL,
  number TEXT NOT NULL,
  amount_paise INTEGER NOT NULL,
  rate_numerator REAL NOT NULL,
  rate_denominator REAL NOT NULL,
  winning_paise INTEGER,
  status TEXT NOT NULL DEFAULT 'pending',
  created_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS transactions (
  id TEXT PRIMARY KEY,
  user_id TEXT NOT NULL,
  amount_paise INTEGER NOT NULL,
  previous_balance_paise INTEGER NOT NULL,
  balance_after_paise INTEGER NOT NULL,
  kind TEXT NOT NULL,
  direction TEXT NOT NULL,
  reference_id TEXT,
  particulars TEXT,
  created_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS deposits (
  id TEXT PRIMARY KEY,
  user_id TEXT NOT NULL,
  amount_paise INTEGER NOT NULL,
  provider TEXT NOT NULL DEFAULT 'manual',
  provider_order_id TEXT,
  status TEXT NOT NULL DEFAULT 'processing',
  created_at TEXT NOT NULL,
  paid_at TEXT
);

CREATE TABLE IF NOT EXISTS withdrawals (
  id TEXT PRIMARY KEY,
  user_id TEXT NOT NULL,
  amount_paise INTEGER NOT NULL,
  method TEXT NOT NULL,
  payment_details TEXT,
  status TEXT NOT NULL DEFAULT 'pending',
  admin_note TEXT,
  reviewed_at TEXT,
  created_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS account_verifications (
  id TEXT PRIMARY KEY,
  user_id TEXT NOT NULL,
  kind TEXT NOT NULL,
  value TEXT NOT NULL,
  ifsc TEXT NOT NULL DEFAULT '',
  holder_name TEXT NOT NULL,
  bank_name TEXT NOT NULL DEFAULT '',
  verified_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS idempotency_keys (
  key TEXT PRIMARY KEY,
  user_id TEXT NOT NULL,
  route TEXT NOT NULL,
  status_code INTEGER NOT NULL,
  body TEXT NOT NULL,
  body_hash TEXT,
  created_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS banners (
  id TEXT PRIMARY KEY,
  title TEXT NOT NULL,
  translations TEXT,
  image_data TEXT,
  link_url TEXT,
  platform TEXT NOT NULL DEFAULT 'both',
  active INTEGER NOT NULL DEFAULT 1,
  sort_order INTEGER NOT NULL DEFAULT 0,
  created_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS faqs (
  id TEXT PRIMARY KEY,
  question TEXT NOT NULL,
  answer TEXT NOT NULL,
  translations TEXT,
  active INTEGER NOT NULL DEFAULT 1,
  sort_order INTEGER NOT NULL DEFAULT 0,
  created_at TEXT NOT NULL,
  updated_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS app_releases (
  id TEXT PRIMARY KEY,
  version_code INTEGER NOT NULL,
  version_name TEXT NOT NULL,
  release_notes TEXT,
  file_name TEXT NOT NULL,
  file_size_bytes INTEGER NOT NULL DEFAULT 0,
  sha256 TEXT,
  force_update INTEGER NOT NULL DEFAULT 0,
  active INTEGER NOT NULL DEFAULT 1,
  created_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS notifications (
  id TEXT PRIMARY KEY,
  user_id TEXT,
  title TEXT NOT NULL,
  body TEXT NOT NULL,
  read INTEGER NOT NULL DEFAULT 0,
  created_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS support_tickets (
  id TEXT PRIMARY KEY,
  user_id TEXT NOT NULL,
  subject TEXT NOT NULL,
  category TEXT NOT NULL,
  priority TEXT NOT NULL,
  message TEXT NOT NULL,
  status TEXT NOT NULL DEFAULT 'OPEN',
  admin_reply TEXT,
  created_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS support_chat_threads (
  id TEXT PRIMARY KEY,
  user_id TEXT NOT NULL,
  category TEXT NOT NULL,
  reason TEXT NOT NULL DEFAULT '',
  status TEXT NOT NULL DEFAULT 'OPEN',
  rating INTEGER,
  user_unread INTEGER NOT NULL DEFAULT 0,
  admin_unread INTEGER NOT NULL DEFAULT 0,
  last_message_at TEXT NOT NULL,
  created_at TEXT NOT NULL,
  updated_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS support_chat_messages (
  id TEXT PRIMARY KEY,
  thread_id TEXT NOT NULL,
  sender TEXT NOT NULL,
  sender_name TEXT NOT NULL DEFAULT '',
  body TEXT NOT NULL DEFAULT '',
  attachment_id TEXT,
  attachment_kind TEXT,
  attachment_name TEXT,
  created_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS support_chat_attachments (
  id TEXT PRIMARY KEY,
  thread_id TEXT NOT NULL,
  kind TEXT NOT NULL,
  mime TEXT NOT NULL,
  file_name TEXT NOT NULL DEFAULT '',
  size_bytes INTEGER NOT NULL DEFAULT 0,
  data TEXT NOT NULL,
  created_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS fcm_tokens (
  id TEXT PRIMARY KEY,
  user_id TEXT,
  token TEXT UNIQUE NOT NULL,
  platform TEXT NOT NULL DEFAULT 'android',
  topics TEXT,
  app_version TEXT,
  is_active INTEGER NOT NULL DEFAULT 1,
  last_seen_at TEXT,
  created_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS settings (
  id INTEGER PRIMARY KEY CHECK (id = 1),
  json TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS user_status_logs (
  id TEXT PRIMARY KEY,
  user_id TEXT NOT NULL,
  action TEXT NOT NULL,
  reason TEXT,
  actor TEXT,
  created_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS badge_seen (
  tab TEXT PRIMARY KEY,
  seen_at TEXT NOT NULL
);

-- OTP challenges live in the database so a server restart or a second worker
-- does not lose a code that was just sent.
CREATE TABLE IF NOT EXISTS otp_challenges (
  scope TEXT PRIMARY KEY,
  target TEXT,
  hash TEXT NOT NULL,
  expires_at INTEGER NOT NULL,
  attempts INTEGER NOT NULL DEFAULT 0,
  sent_at INTEGER NOT NULL,
  flow_type TEXT,
  meta TEXT
);

-- Indexes for the queries the app runs on every sync and screen open.
-- Without these, SQLite scans the whole table as the data grows.
CREATE INDEX IF NOT EXISTS idx_bids_user_created ON bids(user_id, created_at);
CREATE INDEX IF NOT EXISTS idx_bids_user_date ON bids(user_id, date);
CREATE INDEX IF NOT EXISTS idx_bids_market ON bids(market_id);
CREATE INDEX IF NOT EXISTS idx_transactions_user_created ON transactions(user_id, created_at);
CREATE INDEX IF NOT EXISTS idx_deposits_user_created ON deposits(user_id, created_at);
CREATE INDEX IF NOT EXISTS idx_withdrawals_user_created ON withdrawals(user_id, created_at);
CREATE INDEX IF NOT EXISTS idx_notifications_user_created ON notifications(user_id, created_at);
CREATE INDEX IF NOT EXISTS idx_notifications_created ON notifications(created_at);
CREATE INDEX IF NOT EXISTS idx_support_tickets_user ON support_tickets(user_id);
CREATE INDEX IF NOT EXISTS idx_support_chat_threads_user ON support_chat_threads(user_id, last_message_at);
CREATE INDEX IF NOT EXISTS idx_support_chat_messages_thread ON support_chat_messages(thread_id, created_at);
CREATE INDEX IF NOT EXISTS idx_fcm_tokens_user ON fcm_tokens(user_id);
CREATE INDEX IF NOT EXISTS idx_results_market_date ON results(market_id, date);
`);

export const defaultRateCard = {
  single: { numerator: 95, denominator: 10 },
  jodi: { numerator: 950, denominator: 10 },
  sp: { numerator: 1400, denominator: 10 },
  dp: { numerator: 2800, denominator: 10 },
  tp: { numerator: 6000, denominator: 10 },
  halfSangam: { numerator: 14000, denominator: 10 },
  fullSangam: { numerator: 100000, denominator: 10 },
};

export const defaultSettings = {
  minDepositPaise: 10000,
  minWithdrawalPaise: 5000,
  maxWithdrawalPaise: 5000000,
  withdrawalStart: "09:00",
  withdrawalEnd: "23:59",
  firstDepositBonusPercent: 0,
  referralBonusPaise: 0,
  whatsappNumber: "",
  telegramLink: "",
  withdrawTerms: "",
  noticeTickerText: "",
  noticeBoardHtml: "",
  withdrawEnabled: true,
  upiWithdrawEnabled: true,
  whatsappEnabled: true,
  telegramEnabled: true,
  maintenanceMode: false,
};

// Live databases keep their data, so new columns are added in place.
const addColumn = (table, column, type) => {
  const cols = db.prepare(`PRAGMA table_info(${table})`).all().map((row) => row.name);
  if (!cols.includes(column)) db.exec(`ALTER TABLE ${table} ADD COLUMN ${column} ${type}`);
};
addColumn("deposits", "payment_url", "TEXT");
addColumn("deposits", "utr", "TEXT");
// One-device login and login alerts.
addColumn("user_sessions", "device_id", "TEXT");
addColumn("user_sessions", "device_name", "TEXT");
addColumn("user_sessions", "ip", "TEXT");
addColumn("users", "last_login_at", "TEXT");
addColumn("users", "last_login_ip", "TEXT");
addColumn("users", "last_login_device", "TEXT");
// Signup profile details collected by the app's fast signup flow.
addColumn("users", "address", "TEXT");
addColumn("users", "pincode", "TEXT");
addColumn("users", "city", "TEXT");
addColumn("users", "state", "TEXT");
addColumn("users", "pan", "TEXT");
addColumn("users", "email_verified", "INTEGER DEFAULT 0");
// Password and MPIN lockouts are saved on the server so a reinstall cannot reset them.
addColumn("users", "failed_login_attempts", "INTEGER DEFAULT 0");
addColumn("users", "login_locked_until", "TEXT");
addColumn("users", "mpin_hash", "TEXT");
addColumn("users", "mpin_failed_attempts", "INTEGER DEFAULT 0");
addColumn("users", "mpin_locked_until", "TEXT");
// 0 while the fast signup is still on the profile or MPIN step.
addColumn("users", "signup_complete", "INTEGER DEFAULT 1");
// Money held from the wallet when the withdrawal was requested.
// Old pending rows keep 0, so approving them still debits the wallet.
addColumn("withdrawals", "held_paise", "INTEGER NOT NULL DEFAULT 0");
// FAQ translations for the five app languages (JSON keyed by language code).
addColumn("faqs", "translations", "TEXT");
// Banner title translations for the five app languages.
addColumn("banners", "translations", "TEXT");
// Notification title and body translations for the five app languages.
addColumn("notifications", "title_translations", "TEXT");
addColumn("notifications", "body_translations", "TEXT");
addColumn("notifications", "thread_id", "TEXT");

// Referral codes must be unique. Old databases can hold duplicate or bad codes
// from the old generator, so give those users a new code before adding the index.
function ensureUniqueReferralCodes() {
  const rows = db.prepare("SELECT id, referral_code FROM users ORDER BY created_at, id").all();
  const used = new Set();
  const update = db.prepare("UPDATE users SET referral_code = ? WHERE id = ?");
  for (const row of rows) {
    let code = normalizeReferralCode(row.referral_code);
    if (!code || used.has(code)) {
      do {
        code = newReferralCode();
      } while (used.has(code));
    }
    used.add(code);
    if (code !== row.referral_code) update.run(code, row.id);
  }
  db.exec("CREATE UNIQUE INDEX IF NOT EXISTS idx_users_referral_code ON users(referral_code)");
}
ensureUniqueReferralCodes();

const selectOtpChallenge = db.prepare("SELECT * FROM otp_challenges WHERE scope = ?");
const upsertOtpChallenge = db.prepare(
  `INSERT INTO otp_challenges (scope, target, hash, expires_at, attempts, sent_at, flow_type, meta)
   VALUES (@scope, @target, @hash, @expires_at, @attempts, @sent_at, @flow_type, @meta)
   ON CONFLICT(scope) DO UPDATE SET target = excluded.target, hash = excluded.hash,
     expires_at = excluded.expires_at, attempts = excluded.attempts, sent_at = excluded.sent_at,
     flow_type = excluded.flow_type, meta = excluded.meta`,
);
const updateOtpAttempts = db.prepare("UPDATE otp_challenges SET attempts = ? WHERE scope = ?");
const deleteOtpRow = db.prepare("DELETE FROM otp_challenges WHERE scope = ?");

export const getOtpChallenge = (scope) => selectOtpChallenge.get(scope) || null;
export const saveOtpChallenge = (row) =>
  upsertOtpChallenge.run({ target: null, flow_type: null, meta: null, ...row });
export const setOtpChallengeAttempts = (scope, attempts) => updateOtpAttempts.run(attempts, scope);
export const deleteOtpChallenge = (scope) => deleteOtpRow.run(scope);

export function getSettings() {
  const row = db.prepare("SELECT json FROM settings WHERE id = 1").get();
  return row ? JSON.parse(row.json) : { ...defaultSettings };
}

export function saveSettings(patch) {
  const next = { ...getSettings(), ...patch };
  db.prepare(
    "INSERT INTO settings (id, json) VALUES (1, ?) ON CONFLICT(id) DO UPDATE SET json = excluded.json",
  ).run(JSON.stringify(next));
  return next;
}

export function seed() {
  const adminEmail = (process.env.ADMIN_EMAIL || "admin@royalclubpro.com").trim().toLowerCase();
  const adminPassword = process.env.ADMIN_PASSWORD || "Royal@12345";
  const existing = db.prepare("SELECT id FROM admins WHERE email = ?").get(adminEmail);
  if (!existing) {
    db.prepare(
      "INSERT INTO admins (id, email, name, password_hash, permissions, created_at) VALUES (?, ?, ?, ?, NULL, ?)",
    ).run(newId(), adminEmail, "Owner", bcrypt.hashSync(adminPassword, 10), now());
    console.log(`Seeded admin: ${adminEmail} (password from ADMIN_PASSWORD or default)`);
  }

  if (!db.prepare("SELECT id FROM settings WHERE id = 1").get()) {
    saveSettings({});
  }

  if (db.prepare("SELECT COUNT(*) AS n FROM markets").get().n === 0) {
    const markets = [
      ["kalyan", "Kalyan", "15:45", "17:45"],
      ["milan-day", "Milan Day", "13:15", "15:15"],
      ["milan-night", "Milan Night", "20:45", "22:45"],
      ["rajdhani-day", "Rajdhani Day", "13:30", "15:30"],
      ["rajdhani-night", "Rajdhani Night", "20:30", "22:30"],
      ["main-bazar", "Main Bazar", "14:00", "16:00"],
      ["time-bazar", "Time Bazar", "12:30", "14:30"],
      ["madhur-day", "Madhur Day", "13:00", "15:00"],
    ];
    const insert = db.prepare(
      `INSERT INTO markets (id, slug, name, open_time, close_time, open_bid_last_time, close_bid_last_time,
        rate_card, sort_order, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
    );
    markets.forEach(([slug, name, openTime, closeTime], index) => {
      insert.run(
        newId(),
        slug,
        name,
        openTime,
        closeTime,
        shiftTime(openTime, -10),
        shiftTime(closeTime, -10),
        JSON.stringify(defaultRateCard),
        index,
        now(),
      );
    });
    console.log(`Seeded ${markets.length} markets.`);
  }
}

function shiftTime(time24, minutes) {
  const [h, m] = time24.split(":").map(Number);
  const total = ((h * 60 + m + minutes) % 1440 + 1440) % 1440;
  return `${String(Math.floor(total / 60)).padStart(2, "0")}:${String(total % 60).padStart(2, "0")}`;
}
