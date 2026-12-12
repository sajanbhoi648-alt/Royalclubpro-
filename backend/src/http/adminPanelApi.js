/* ROYAL CLUB PRO — Admin Console v2 API.
 * Adds the dashboard, app data, slider, gift, profit, market result,
 * predictor, transaction, notification and sub-admin modules on top of the
 * existing admin endpoints. All routes require a valid admin session.
 */
import {
  generateId,
  hashSecretAsync,
  hashToken,
  verifySecretAsync
} from "../crypto/security.js";
import { winningBidsForSession } from "../store/adminFinanceStore.js";

const RESULT_PLACEHOLDER = "--- - -- - ---";

/* Ank digit of a pana: the last digit of the digit sum. 128 -> 11 -> 1. */
function digitFromPana(pana) {
  const clean = String(pana ?? "").replace(/\D/g, "");
  if (clean.length !== 3) return "*";
  const sum = clean.split("").reduce((total, ch) => total + Number(ch), 0);
  return String(sum % 10);
}

const GAME_TYPE_DEFAULTS = {
  general: [
    "single_digit",
    "jodi_digit",
    "single_pana",
    "double_pana",
    "triple_pana",
    "half_sangam_a",
    "half_sangam_b",
    "full_sangam"
  ],
  star_line: ["single_digit", "single_pana", "double_pana", "triple_pana"],
  disawar: ["jodi", "andar", "bahar"]
};

const SUB_ADMIN_PERMISSIONS = new Set([
  "add-bids",
  "add-balance",
  "auto-login-blocked-change",
  "edit-result",
  "markets",
  "create-markets",
  "edit-markets",
  "delete-users",
  "user-list",
  "create-starline-markets",
  "edit-starline-markets",
  "starline-markets",
  "starline-results",
  "game-types",
  "update-game-types",
  "transactions",
  "notifications",
  "deposit-history",
  "withdraw-history",
  "withdraw-request-accept",
  "withdraw-request-reject"
]);

export const WEBSITE_CONFIG_DEFAULTS = {
  brandName: "ROYAL CLUB PRO",
  welcomeLabel: "Welcome to",
  heroTaglineA: "Play Big.",
  heroTaglineB: "Win Big.",
  welcomeLines:
    "✨ Welcome to new beginnings ✨\nनए आरंभ में आपका स्वागत है\nનવી શરૂઆતમાં તમારું સ્વાગત છે",
  heroImage: "./assets/hero.jpg",
  logoImage: "./assets/logo.jpg",
  downloadButtonText: "DOWNLOAD APP",
  downloadHeading: "Get Royal Club Pro",
  downloadVersion: "Version 1.70",
  downloadSize: "6 MB",
  downloadNote: "Android 8 and above",
  downloadUrl:
    "https://github.com/sajanbhoi648-alt/Royalclubpro-/releases/latest/download/royalclubpro.apk",
  ctaDownloadText: "Download App",
  ctaHowToText: "How to Play",
  trustCards:
    "5 Star Rated | Players' Top Choice\nFast Withdrawal | No Delay Payments\n24/7 Live Help | Dedicated VIP Care\n100% Safe & Secure | Fully Protected System",
  winnersTitle: "Today's Top Winners",
  winners:
    "Rahul Verma | ₹94,520\nPriya Nair | ₹91,300\nSameer Khan | ₹88,150\nDeepak Sahu | ₹83,940\nAnil Yadav | ₹79,610\nKavita Rao | ₹76,280\nManoj Tiwari | ₹72,430\nSunita Patel | ₹69,800\nVikas Joshi | ₹66,120\nRamesh Gupta | ₹62,750",
  winnersNote: "Sample winner board. Live payouts show inside the app.",
  ratesTitle: "Games Rates",
  rates:
    "Single Digit | 1 Ka 95\nJodi Digit | 1 Ka 950\nSingle Panna | 1 Ka 1400\nDouble Panna | 1 Ka 2800\nTriple Panna | 1 Ka 7000\nRed Jodi | 1 Ka 950\nHalf Sangam | 1 Ka 10000\nFull Sangam | 1 Ka 10000",
  footerText:
    "Royal Club Pro is an Android app for Satta Matka markets. Results, charts and wallet services run inside the app. This website gives app download, market timings and game rates only.",
  ageNote:
    "Players must be 18 or older to register. Underage play is not allowed.",
  copyrightText: "Royal Club Pro. All Rights Reserved.",
  legalPrivacy:
    "We collect only the details you give at sign up: mobile number, name and wallet activity.\nWe use this data to run your account, process deposits and withdrawals, and send result alerts.\nWe do not sell your data. Write to in-app support to ask for a copy or deletion of your data.",
  legalTerms:
    "You must be 18 or older to register and play.\nOne account per player. Multiple accounts can be closed.\nWallet balance is for play inside the app and is not transferable.\nBids placed on a market cannot be changed after that market closes.",
  legalDisclaimer:
    "This website gives app download, market timings and game rates. It does not take bids or payments.\nResults and wallet services work only inside the Royal Club Pro app.\nPlay with care. Do not spend money you cannot afford to lose.",
  legalRules:
    "Single Digit: pick one digit for open or close. Rate 1 Ka 95.\nJodi: pick a two-digit pair. Rate 1 Ka 950.\nSingle Panna, Double Panna and Triple Panna follow the standard 3-digit rules.\nHalf Sangam and Full Sangam pair a panna with a digit or another panna.\nA bid is valid only before the market close time shown in the app."
};

const APP_DATA_DEFAULTS = {
  website: WEBSITE_CONFIG_DEFAULTS,
  gateway: {
    autoPayApi: "",
    payPrime247Key: "",
    withdrawFee: 0,
    minWithdraw: 100,
    maxDeposit: 100000,
    qrImage: "",
    autoResultApi: "",
    withdrawOpenTime: "10:00",
    withdrawCloseTime: "18:00",
    payoutMethod: "UPI",
    paymentMethod: "UPI",
    upiGatewayKey: "",
    smsApiKey: "",
    panKey: "",
    withdrawEnable: true,
    upiWithdrawEnable: true
  },
  static_data: {
    withdrawInformation:
      "Withdrawal requests are checked by the accounts desk. Payouts are sent to the saved UPI ID or bank account within 24 hours.",
    withdrawCondition:
      "Minimum withdrawal ₹100. The wallet balance must cover the request. Bonus money is not paid out."
  },
  support: {
    supportNumber: "+91 9172264511",
    supportTime: "Mon – Sun • 08:00 AM – 11:30 PM IST",
    telegramLink: "https://t.me/RoyalClubMatka",
    whatsappNumber: "+91 9172264511",
    whatsappEnable: true,
    telegramEnable: true,
    maintenanceMode: false
  },
  common: {
    videoImage: "",
    homePageVideo: "",
    version: "v1.0.0",
    homeMessage: "Minimum Bid ₹10 • Maximum Bid ₹10000 • RoyalClubMatka",
    minBid: 10,
    maxBid: 10000,
    inviteSystemEnable: true,
    enableRegister: true,
    playStoreEnable: false,
    showOnlyResults: false
  },
  bonus: {
    inviteBonusFirst: 5,
    inviteBonusAfter: 2,
    welcomeBonus: 0,
    selfRechargeBonus: 0
  }
};

function label(value) {
  if (!value) return "";
  const date = value instanceof Date ? value : new Date(value);
  if (Number.isNaN(date.getTime())) return String(value);
  const pad = (n) => String(n).padStart(2, "0");
  let hours = date.getHours();
  const suffix = hours >= 12 ? "PM" : "AM";
  hours = hours % 12 || 12;
  return `${pad(date.getDate())}/${pad(date.getMonth() + 1)}/${date.getFullYear()} • ${pad(hours)}:${pad(date.getMinutes())} ${suffix}`;
}

function toNumber(value, fallback = 0) {
  const n = Number(value);
  return Number.isFinite(n) ? n : fallback;
}

function cleanDate(value) {
  const text = String(value ?? "").trim();
  return /^\d{4}-\d{2}-\d{2}$/.test(text) ? text : "";
}

function dateLabelFromIso(isoDate) {
  const date = new Date(`${isoDate}T00:00:00`);
  if (Number.isNaN(date.getTime())) return "";
  return date.toLocaleDateString("en-US", { month: "short", day: "2-digit" });
}

export function registerAdminPanelRoutes(app, deps) {
  const { store, requireAdminAuth, requireAdminRole, asyncHandler, fcmService } = deps;

  async function db(text, params = []) {
    if (!store.pool) {
      const error = new Error("Database is not configured on this server.");
      error.statusCode = 503;
      throw error;
    }
    return store.pool.query(text, params);
  }

  const guarded = [asyncHandler(requireAdminAuth)];
  const guardedWrite = [asyncHandler(requireAdminAuth), requireAdminRole];

  /* ------------------------------------------------------------------ auth */

  app.post(
    "/admin/auth/change-password",
    ...guardedWrite,
    asyncHandler(async (req, res) => {
      const currentPassword = String(req.body?.currentPassword ?? "");
      const newPassword = String(req.body?.newPassword ?? "");
      const confirmPassword = String(req.body?.confirmPassword ?? "");
      if (!currentPassword) {
        return res.status(400).json({ message: "Enter your current password." });
      }
      if (newPassword.length < 8) {
        return res.status(400).json({ message: "New password must have at least 8 characters." });
      }
      if (newPassword !== confirmPassword) {
        return res.status(400).json({ message: "New password and confirm password do not match." });
      }
      const { rows } = await db(`SELECT * FROM admins WHERE id = $1 LIMIT 1`, [req.admin.id]);
      const admin = rows[0];
      if (!admin || !(await verifySecretAsync(currentPassword, admin.password_hash))) {
        return res.status(400).json({ message: "Current password is not correct." });
      }
      const passwordHash = await hashSecretAsync(newPassword);
      await db(
        `UPDATE admins SET password_hash = $2, reset_token_hash = NULL, reset_expires_at = NULL WHERE id = $1`,
        [admin.id, passwordHash]
      );
      await store.recordAdminAudit({
        actor: req.admin.full_name,
        action: "Admin Changed Password",
        target: req.admin.email
      });
      return res.status(200).json({ message: "Password updated. Sign in again on other devices." });
    })
  );

  app.post(
    "/admin/auth/forgot-password",
    asyncHandler(async (req, res) => {
      const identifier = String(req.body?.adminEmail ?? req.body?.identifier ?? "").trim();
      if (!identifier) {
        return res.status(400).json({ message: "Enter your admin email, phone or username." });
      }
      const { rows } = await db(
        `SELECT * FROM admins
         WHERE LOWER(email) = LOWER($1)
            OR LOWER(COALESCE(username, '')) = LOWER($1)
            OR COALESCE(phone, '') = $1
         LIMIT 1`,
        [identifier]
      );
      if (rows.length === 0) {
        return res.status(404).json({ message: "No admin account found for that login." });
      }
      const code = String(Math.floor(100000 + Math.random() * 900000));
      await db(
        `UPDATE admins SET reset_token_hash = $2, reset_expires_at = NOW() + INTERVAL '15 minutes' WHERE id = $1`,
        [rows[0].id, hashToken(code)]
      );
      await store.recordAdminAudit({
        actor: rows[0].full_name,
        action: "Admin Password Reset Requested",
        target: rows[0].email
      });
      return res.status(200).json({
        message: "Reset code created. It is valid for 15 minutes.",
        resetCode: code
      });
    })
  );

  app.post(
    "/admin/auth/reset-password",
    asyncHandler(async (req, res) => {
      const identifier = String(req.body?.adminEmail ?? req.body?.identifier ?? "").trim();
      const code = String(req.body?.code ?? "").trim();
      const newPassword = String(req.body?.newPassword ?? "");
      const confirmPassword = String(req.body?.confirmPassword ?? "");
      if (!identifier || code.length !== 6) {
        return res.status(400).json({ message: "Enter your login and the 6-digit reset code." });
      }
      if (newPassword.length < 8) {
        return res.status(400).json({ message: "New password must have at least 8 characters." });
      }
      if (newPassword !== confirmPassword) {
        return res.status(400).json({ message: "Passwords do not match." });
      }
      const { rows } = await db(
        `SELECT * FROM admins
         WHERE LOWER(email) = LOWER($1)
            OR LOWER(COALESCE(username, '')) = LOWER($1)
            OR COALESCE(phone, '') = $1
         LIMIT 1`,
        [identifier]
      );
      const admin = rows[0];
      if (
        !admin ||
        !admin.reset_token_hash ||
        !admin.reset_expires_at ||
        new Date(admin.reset_expires_at).getTime() < Date.now() ||
        admin.reset_token_hash !== hashToken(code)
      ) {
        return res.status(400).json({ message: "Reset code is invalid or expired." });
      }
      const passwordHash = await hashSecretAsync(newPassword);
      await db(
        `UPDATE admins
         SET password_hash = $2, reset_token_hash = NULL, reset_expires_at = NULL
         WHERE id = $1`,
        [admin.id, passwordHash]
      );
      await db(
        `UPDATE admin_sessions SET revoked_at = NOW() WHERE admin_pk = $1 AND revoked_at IS NULL`,
        [admin.id]
      );
      await store.recordAdminAudit({
        actor: admin.full_name,
        action: "Admin Password Reset Completed",
        target: admin.email
      });
      return res.status(200).json({ message: "Password reset. Sign in with the new password." });
    })
  );

  /* ------------------------------------------------------------- dashboard */

  app.get(
    "/admin/dashboard/overview",
    ...guarded,
    asyncHandler(async (_req, res) => {
      const { rows } = await db(`
        SELECT
          (SELECT COUNT(*)::int FROM markets) AS total_markets,
          (SELECT COUNT(*)::int FROM users) AS total_users,
          (SELECT COUNT(*)::int FROM users WHERE DATE(created_at) = CURRENT_DATE) AS users_today,
          (SELECT COALESCE(SUM(amount), 0) FROM bids WHERE DATE(created_at) = CURRENT_DATE) AS today_bid_amount,
          (SELECT COUNT(*)::int FROM bids WHERE DATE(created_at) = CURRENT_DATE) AS today_bids_count,
          (SELECT COUNT(*)::int FROM bids) AS total_bids_count,
          (SELECT COALESCE(SUM(amount), 0) FROM bids) AS total_bid_amount,
          (SELECT COALESCE(SUM(payout_amount), 0) FROM bids WHERE DATE(created_at) = CURRENT_DATE) AS today_win_amount,
          (SELECT COALESCE(SUM(amount), 0) FROM deposits WHERE DATE(created_at) = CURRENT_DATE AND status IN ('CREDITED', 'APPROVED')) AS today_deposit,
          (SELECT COALESCE(SUM(amount), 0) FROM withdrawals WHERE DATE(created_at) = CURRENT_DATE AND status IN ('APPROVED', 'COMPLETED')) AS today_withdraw,
          (SELECT COALESCE(SUM(wallet_balance), 0) FROM users) AS total_wallet,
          (SELECT COALESCE(SUM(amount), 0) FROM passbook_entries WHERE transaction_type = 'ADJUSTMENT' AND category_label = 'CREDIT') AS total_manual_wallet,
          (SELECT COALESCE(SUM(amount), 0) FROM deposits WHERE status IN ('CREDITED', 'APPROVED')) AS total_deposit,
          (SELECT COALESCE(SUM(amount), 0) FROM withdrawals WHERE status IN ('APPROVED', 'COMPLETED')) AS total_withdraw,
          (SELECT COUNT(*)::int FROM deposits WHERE status = 'PENDING') AS pending_deposits_count,
          (SELECT COUNT(*)::int FROM withdrawals WHERE status = 'PENDING') AS pending_withdrawals_count,
          (SELECT COUNT(*)::int FROM support_tickets WHERE status <> 'RESOLVED') AS open_tickets
      `);
      const r = rows[0] || {};
      const todayBid = toNumber(r.today_bid_amount);
      const todayWin = toNumber(r.today_win_amount);
      return res.status(200).json({
        totalMarkets: toNumber(r.total_markets),
        totalUsers: toNumber(r.total_users),
        usersToday: toNumber(r.users_today),
        todayBidAmount: todayBid,
        todayBidsCount: toNumber(r.today_bids_count),
        totalBidsCount: toNumber(r.total_bids_count),
        totalBidAmount: toNumber(r.total_bid_amount),
        totalEarned: todayBid - todayWin,
        todayWinAmount: todayWin,
        todayDeposit: toNumber(r.today_deposit),
        totalDeposit: toNumber(r.total_deposit),
        todayWithdraw: toNumber(r.today_withdraw),
        totalWithdraw: toNumber(r.total_withdraw),
        totalWalletBalance: toNumber(r.total_wallet),
        totalManualWallet: toNumber(r.total_manual_wallet),
        pendingDepositsCount: toNumber(r.pending_deposits_count),
        pendingWithdrawalsCount: toNumber(r.pending_withdrawals_count),
        openSupportTicketsCount: toNumber(r.open_tickets)
      });
    })
  );

  app.get(
    "/admin/dashboard/ank-bids",
    ...guarded,
    asyncHandler(async (req, res) => {
      const date = cleanDate(req.query?.date);
      const market = String(req.query?.market ?? "").trim();
      const type = String(req.query?.type ?? "").trim().toUpperCase();
      const { rows } = await db(
        `SELECT RIGHT(REGEXP_REPLACE(COALESCE(b.number_value, ''), '[^0-9]', ''), 1) AS ank,
                COUNT(*)::int AS total_bids,
                COALESCE(SUM(b.amount), 0)::numeric(14,2) AS total_amount
         FROM bids b
         WHERE ($1 = '' OR DATE(b.created_at) = NULLIF($1, '')::date)
           AND ($2 = '' OR UPPER(b.market_name) = UPPER($2))
           AND ($3 = '' OR UPPER(COALESCE(b.session_label, '')) LIKE $3 || '%')
           AND UPPER(COALESCE(b.game_type, '')) LIKE '%SINGLE%'
           AND REGEXP_REPLACE(COALESCE(b.number_value, ''), '[^0-9]', '') <> ''
         GROUP BY ank`,
        [date, market, type]
      );
      const byAnk = new Map(rows.map((r) => [String(r.ank), r]));
      const items = Array.from({ length: 10 }, (_, ank) => {
        const row = byAnk.get(String(ank));
        return {
          ank,
          totalBids: toNumber(row?.total_bids),
          totalAmount: toNumber(row?.total_amount)
        };
      });
      return res.status(200).json({ items });
    })
  );

  /* --------------------------------------------------------------- sliders */

  app.get(
    "/admin/sliders",
    ...guarded,
    asyncHandler(async (_req, res) => {
      const { rows } = await db(
        `SELECT id, title, image_data, sort_order, created_at FROM slider_images ORDER BY sort_order ASC, created_at DESC`
      );
      return res.status(200).json(
        rows.map((r) => ({
          id: r.id,
          title: r.title,
          image: r.image_data,
          sortOrder: toNumber(r.sort_order),
          createdAt: label(r.created_at)
        }))
      );
    })
  );

  app.post(
    "/admin/sliders",
    ...guardedWrite,
    asyncHandler(async (req, res) => {
      const image = String(req.body?.image ?? req.body?.imageData ?? "");
      const title = String(req.body?.title ?? "").trim();
      if (!/^data:image\/(png|jpe?g|webp|gif);base64,/i.test(image)) {
        return res.status(400).json({ message: "Choose a PNG, JPG, WEBP or GIF image." });
      }
      if (image.length > 3_000_000) {
        return res.status(400).json({ message: "Image is too large. Use an image below 2 MB." });
      }
      const id = generateId("SLD");
      const { rows } = await db(
        `INSERT INTO slider_images (id, title, image_data) VALUES ($1, $2, $3)
         RETURNING id, title, image_data, sort_order, created_at`,
        [id, title, image]
      );
      await store.recordAdminAudit({
        actor: req.admin.full_name,
        action: "Added Slider Image",
        target: title || id
      });
      const r = rows[0];
      return res.status(201).json({
        id: r.id,
        title: r.title,
        image: r.image_data,
        sortOrder: toNumber(r.sort_order),
        createdAt: label(r.created_at)
      });
    })
  );

  app.delete(
    "/admin/sliders/:id",
    ...guardedWrite,
    asyncHandler(async (req, res) => {
      const { rowCount } = await db(`DELETE FROM slider_images WHERE id = $1`, [req.params.id]);
      if (!rowCount) return res.status(404).json({ message: "Slider image not found." });
      await store.recordAdminAudit({
        actor: req.admin.full_name,
        action: "Deleted Slider Image",
        target: req.params.id
      });
      return res.status(200).json({ message: "Slider image deleted." });
    })
  );

  /* ----------------------------------------------------------------- gifts */

  app.get(
    "/admin/gifts",
    ...guarded,
    asyncHandler(async (_req, res) => {
      const { rows } = await db(
        `SELECT * FROM gift_codes ORDER BY created_at DESC LIMIT 200`
      );
      return res.status(200).json(
        rows.map((r) => ({
          id: r.id,
          limit: toNumber(r.user_limit),
          remaining: toNumber(r.remaining),
          amount: toNumber(r.amount),
          status: r.status,
          code: r.code,
          createdAt: label(r.created_at)
        }))
      );
    })
  );

  app.post(
    "/admin/gifts",
    ...guardedWrite,
    asyncHandler(async (req, res) => {
      const limit = Math.trunc(toNumber(req.body?.userLimit));
      const amount = toNumber(req.body?.amount);
      if (limit <= 0) return res.status(400).json({ message: "User limit must be more than 0." });
      if (amount <= 0) return res.status(400).json({ message: "Amount must be more than 0." });
      const id = generateId("GFT");
      const code = `RCG${Math.random().toString(36).slice(2, 8).toUpperCase()}`;
      const { rows } = await db(
        `INSERT INTO gift_codes (id, user_limit, remaining, amount, status, code)
         VALUES ($1, $2, $3, $4, 'ACTIVE', $5)
         RETURNING *`,
        [id, limit, limit, amount, code]
      );
      await store.recordAdminAudit({
        actor: req.admin.full_name,
        action: `Created Gift Code (₹${amount} x ${limit})`,
        target: code
      });
      const r = rows[0];
      return res.status(201).json({
        id: r.id,
        limit: toNumber(r.user_limit),
        remaining: toNumber(r.remaining),
        amount: toNumber(r.amount),
        status: r.status,
        code: r.code,
        createdAt: label(r.created_at)
      });
    })
  );

  app.patch(
    "/admin/gifts/:id/status",
    ...guardedWrite,
    asyncHandler(async (req, res) => {
      const status = String(req.body?.status ?? "").trim().toUpperCase();
      if (!["ACTIVE", "INACTIVE"].includes(status)) {
        return res.status(400).json({ message: "Status must be ACTIVE or INACTIVE." });
      }
      const { rowCount } = await db(`UPDATE gift_codes SET status = $2 WHERE id = $1`, [
        req.params.id,
        status
      ]);
      if (!rowCount) return res.status(404).json({ message: "Gift not found." });
      return res.status(200).json({ message: `Gift marked ${status}.` });
    })
  );

  app.delete(
    "/admin/gifts/:id",
    ...guardedWrite,
    asyncHandler(async (req, res) => {
      const { rowCount } = await db(`DELETE FROM gift_codes WHERE id = $1`, [req.params.id]);
      if (!rowCount) return res.status(404).json({ message: "Gift not found." });
      return res.status(200).json({ message: "Gift deleted." });
    })
  );

  app.get(
    "/admin/bids",
    ...guarded,
    asyncHandler(async (req, res) => {
      const date = cleanDate(req.query?.date);
      const search = `%${String(req.query?.search ?? "").trim()}%`;
      const market = String(req.query?.market ?? "").trim();
      const status = String(req.query?.status ?? "").trim().toUpperCase();
      const { rows } = await db(
        `SELECT b.*, u.member_id, u.full_name, u.phone,
                COUNT(*) OVER() AS total_count,
                COALESCE(SUM(b.amount) OVER(), 0)::numeric(14,2) AS total_amount,
                COALESCE(SUM(b.payout_amount) OVER(), 0)::numeric(14,2) AS total_payout
         FROM bids b
         LEFT JOIN users u ON u.id = b.user_id
         WHERE ($1 = '' OR DATE(b.created_at) = NULLIF($1, '')::date)
           AND ($2 = '%%' OR u.full_name LIKE $2 OR u.phone LIKE $2 OR u.member_id LIKE $2 OR b.id LIKE $2)
           AND ($3 = '' OR b.market_id::text = $3 OR UPPER(b.market_name) = UPPER($3))
           AND ($4 = '' OR UPPER(COALESCE(b.status_label, '')) = $4)
         ORDER BY b.created_at DESC
         LIMIT 1000`,
        [date, search, market, status]
      );
      return res.status(200).json({
        summary: {
          totalBids: toNumber(rows[0]?.total_count),
          totalAmount: toNumber(rows[0]?.total_amount),
          totalWin: toNumber(rows[0]?.total_payout)
        },
        items: rows.map((b) => ({
          id: b.id,
          memberId: b.member_id ?? "",
          name: b.full_name ?? "",
          phone: b.phone ?? "",
          marketName: b.market_name,
          session: b.session_label,
          gameType: b.game_type,
          number: b.number_value,
          amount: toNumber(b.amount),
          multiplier: toNumber(b.multiplier),
          winAmount: toNumber(b.payout_amount),
          status: b.status_label,
          createdAt: label(b.created_at)
        }))
      });
    })
  );

  /* --------------------------------------------------------------- profits */

  app.get(
    "/admin/profits",
    ...guarded,
    asyncHandler(async (req, res) => {
      const scope = String(req.query?.type ?? "markets").trim().toLowerCase();
      const year = Math.trunc(toNumber(req.query?.year, new Date().getFullYear()));
      const month = String(req.query?.month ?? "").trim();
      const day = String(req.query?.day ?? "").trim();
      const marketType =
        scope === "starline" || scope === "star_line"
          ? "starline"
          : scope === "disawar"
            ? "disawar"
            : "regular";
      const monthNumber = month && month !== "all" ? Number(month) : null;
      const dayNumber = day && day !== "all" ? Number(day) : null;
      const { rows } = await db(
        `SELECT
           COALESCE(SUM(b.amount), 0)::numeric(14,2) AS bid_amount,
           COALESCE(SUM(b.payout_amount), 0)::numeric(14,2) AS win_amount,
           COUNT(*)::int AS bid_count
         FROM bids b
         LEFT JOIN markets m ON m.market_name = b.market_name
         WHERE ($1 = 'regular' OR COALESCE(m.market_type, 'regular') = $1)
           AND EXTRACT(YEAR FROM b.created_at) = $2
           AND ($3::int IS NULL OR EXTRACT(MONTH FROM b.created_at) = $3)
           AND ($4::int IS NULL OR EXTRACT(DAY FROM b.created_at) = $4)`,
        [marketType, year, monthNumber, dayNumber]
      );
      const r = rows[0] || {};
      const bidAmount = toNumber(r.bid_amount);
      const winAmount = toNumber(r.win_amount);
      return res.status(200).json({
        scope: marketType,
        year,
        month: monthNumber,
        day: dayNumber,
        totalBids: toNumber(r.bid_count),
        bidAmount,
        winAmount,
        profit: bidAmount - winAmount
      });
    })
  );

  /* ----------------------------------------------------------------- users */

  app.get(
    "/admin/users/:id/details",
    ...guarded,
    asyncHandler(async (req, res) => {
      const { rows } = await db(
        `SELECT u.*,
           COALESCE((SELECT SUM(amount) FROM bids WHERE user_id = u.id), 0)::numeric(14,2) AS total_bid_amount,
           COALESCE((SELECT SUM(payout_amount) FROM bids WHERE user_id = u.id), 0)::numeric(14,2) AS total_win_amount,
           COALESCE((SELECT SUM(amount) FROM withdrawals WHERE user_id = u.id AND status IN ('APPROVED','COMPLETED')), 0)::numeric(14,2) AS total_withdraw,
           COALESCE((SELECT SUM(amount) FROM deposits WHERE user_id = u.id AND status IN ('CREDITED','APPROVED')), 0)::numeric(14,2) AS total_deposit
         FROM users u WHERE u.id::text = $1 OR u.member_id = $1 LIMIT 1`,
        [req.params.id]
      );
      if (rows.length === 0) return res.status(404).json({ message: "User not found." });
      const u = rows[0];
      const recentBids = await db(
        `SELECT id, market_name, session_label, game_type, number_value, amount, payout_amount, status_label, created_at
         FROM bids WHERE user_id = $1 ORDER BY created_at DESC LIMIT 10`,
        [u.id]
      );
      const recentWithdrawals = await db(
        `SELECT id, destination, amount, status, created_at FROM withdrawals
         WHERE user_id = $1 ORDER BY created_at DESC LIMIT 10`,
        [u.id]
      );
      return res.status(200).json({
        id: u.id,
        memberId: u.member_id,
        fullName: u.full_name,
        username: u.username ?? "",
        email: u.email ?? "",
        phone: u.phone,
        tier: u.tier,
        status: u.status,
        blockedReason: u.blocked_reason ?? "",
        walletBalance: toNumber(u.wallet_balance),
        totalBidAmount: toNumber(u.total_bid_amount),
        totalWinAmount: toNumber(u.total_win_amount),
        totalWithdraw: toNumber(u.total_withdraw),
        totalDeposit: toNumber(u.total_deposit),
        upiIdOrPhone: u.upi_id_or_phone ?? "",
        accountHolderName: u.account_holder_name ?? "",
        bankAccountNumber: u.bank_account_number ?? "",
        ifscCode: u.ifsc_code ?? "",
        createdAt: label(u.created_at),
        recentBids: recentBids.rows.map((b) => ({
          id: b.id,
          marketName: b.market_name,
          session: b.session_label,
          gameType: b.game_type,
          number: b.number_value,
          amount: toNumber(b.amount),
          winAmount: toNumber(b.payout_amount),
          status: b.status_label,
          createdAt: label(b.created_at)
        })),
        recentWithdrawals: recentWithdrawals.rows.map((w) => ({
          id: w.id,
          destination: w.destination,
          amount: toNumber(w.amount),
          status: w.status,
          createdAt: label(w.created_at)
        }))
      });
    })
  );

  app.get(
    "/admin/withdraw-details",
    ...guarded,
    asyncHandler(async (_req, res) => {
      const { rows } = await db(
        `SELECT id, member_id, full_name, phone, upi_id_or_phone, account_holder_name,
                bank_account_number, ifsc_code, created_at
         FROM users
         WHERE COALESCE(upi_id_or_phone, '') <> ''
            OR COALESCE(bank_account_number, '') <> ''
         ORDER BY created_at DESC LIMIT 250`
      );
      return res.status(200).json(
        rows.map((u) => ({
          id: u.member_id || u.id,
          name: u.full_name,
          phone: u.phone,
          upiName: u.account_holder_name ?? "",
          accountNumber: u.bank_account_number ?? "",
          ifscCode: u.ifsc_code ?? "",
          upiId: u.upi_id_or_phone ?? "",
          createdAt: label(u.created_at)
        }))
      );
    })
  );

  /* -------------------------------------------------------------- app data */

  app.get(
    "/admin/app-data",
    ...guarded,
    asyncHandler(async (_req, res) => {
      const [{ rows }, appConfig] = await Promise.all([
        db(`SELECT section, data FROM app_settings`),
        store.getAppConfig()
      ]);
      const merged = {};
      for (const section of Object.keys(APP_DATA_DEFAULTS)) {
        merged[section] = { ...APP_DATA_DEFAULTS[section] };
      }
      for (const row of rows) {
        if (merged[row.section]) merged[row.section] = { ...merged[row.section], ...(row.data || {}) };
      }
      merged.common = {
        ...merged.common,
        version: appConfig.appVersion,
        homeMessage: appConfig.marqueeText,
        minBid: appConfig.minBid,
        maxBid: appConfig.maxBid,
        inviteSystemEnable: appConfig.referralEnabled
      };
      merged.support = {
        ...merged.support,
        supportNumber: appConfig.supportPhone,
        telegramLink: appConfig.supportTelegram,
        whatsappNumber: appConfig.supportWhatsapp,
        maintenanceMode: appConfig.maintenanceMode
      };
      return res.status(200).json(merged);
    })
  );

  app.put(
    "/admin/app-data/:section",
    ...guardedWrite,
    asyncHandler(async (req, res) => {
      const section = String(req.params.section ?? "").trim();
      if (!APP_DATA_DEFAULTS[section]) {
        return res.status(404).json({ message: "Unknown app data section." });
      }
      const incoming = req.body && typeof req.body === "object" ? req.body : {};
      const payload = { ...APP_DATA_DEFAULTS[section], ...incoming };
      await db(
        `INSERT INTO app_settings (section, data, updated_at) VALUES ($1, $2::jsonb, NOW())
         ON CONFLICT (section) DO UPDATE SET data = EXCLUDED.data, updated_at = NOW()`,
        [section, JSON.stringify(payload)]
      );

      const configPatch = {};
      if (section === "common") {
        if (payload.version !== undefined) configPatch.appVersion = String(payload.version);
        if (payload.homeMessage !== undefined) configPatch.marqueeText = String(payload.homeMessage);
        if (payload.minBid !== undefined) configPatch.minBid = toNumber(payload.minBid, 10);
        if (payload.maxBid !== undefined) configPatch.maxBid = toNumber(payload.maxBid, 10000);
        if (payload.inviteSystemEnable !== undefined) {
          configPatch.referralEnabled = Boolean(payload.inviteSystemEnable);
        }
      }
      if (section === "support") {
        if (payload.supportNumber !== undefined) configPatch.supportPhone = String(payload.supportNumber);
        if (payload.whatsappNumber !== undefined) configPatch.supportWhatsapp = String(payload.whatsappNumber);
        if (payload.telegramLink !== undefined) configPatch.supportTelegram = String(payload.telegramLink);
        if (payload.maintenanceMode !== undefined) {
          configPatch.maintenanceMode = Boolean(payload.maintenanceMode);
        }
      }
      if (Object.keys(configPatch).length > 0) {
        await store.adminUpdateAppConfig(configPatch, req.admin.full_name);
      }
      await store.recordAdminAudit({
        actor: req.admin.full_name,
        action: `Updated App Data (${section})`,
        target: section
      });
      return res.status(200).json({ message: "Settings saved.", section, data: payload });
    })
  );

  /* --------------------------------------------------------- result engine */

  app.post(
    "/admin/markets/declare-result",
    ...guardedWrite,
    asyncHandler(async (req, res) => {
      const marketId = String(req.body?.marketId ?? "").trim();
      const session = String(req.body?.session ?? "OPEN").trim().toUpperCase();
      const pana = String(req.body?.pana ?? "").trim();
      const isoDate = cleanDate(req.body?.date);
      // Settlement is on by default. A caller must send settle:false to skip it.
      const settle = req.body?.settle === undefined ? true : Boolean(req.body.settle);
      // A preview lists the winners and writes nothing.
      const preview = req.body?.preview === true;

      if (!marketId) return res.status(400).json({ message: "Select a market." });
      if (!["OPEN", "CLOSE"].includes(session)) {
        return res.status(400).json({ message: "Session must be OPEN or CLOSE." });
      }
      if (!/^\d{3}$/.test(pana)) {
        return res.status(400).json({ message: "Pana must have exactly 3 digits." });
      }
      const digit = digitFromPana(pana);

      const { rows } = await db(`SELECT * FROM markets WHERE id = $1 LIMIT 1`, [marketId]);
      const market = rows[0];
      if (!market) return res.status(404).json({ message: "Market not found." });

      const previous = market.result_display || RESULT_PLACEHOLDER;
      let openPana = market.open_result && /\d/.test(market.open_result) ? market.open_result : "";
      let closePana = market.close_result && /\d/.test(market.close_result) ? market.close_result : "";
      if (session === "OPEN") openPana = pana;
      else closePana = pana;

      const openDigit = openPana ? digitFromPana(openPana) : "*";
      const closeDigit = closePana ? digitFromPana(closePana) : "*";
      const jodi = `${openDigit}${closeDigit}`;
      const display = `${openPana || "***"} - ${jodi} - ${closePana || "***"}`;
      const stamp = label(new Date());
      const chartLabel = isoDate ? dateLabelFromIso(isoDate) : dateLabelFromIso(new Date().toISOString().slice(0, 10));
      const winnerPayload = (w) => ({
        id: w.id,
        memberId: w.member_id,
        name: w.full_name,
        phone: w.phone,
        session: w.session_label,
        gameType: w.game_type,
        number: w.number_value,
        amount: toNumber(w.amount),
        winAmount: toNumber(w.amount) * toNumber(w.multiplier, 95)
      });
      const pendingRows = await db(
        `SELECT b.id, b.user_id, u.member_id, u.full_name, u.phone, b.session_label, b.game_type,
                b.number_value, b.amount, b.multiplier
         FROM bids b JOIN users u ON u.id = b.user_id
         WHERE b.market_name = $1
           AND UPPER(COALESCE(b.status_label, 'PLACED')) = 'PLACED'
         ORDER BY b.created_at DESC LIMIT 500`,
        [market.market_name]
      );
      const winners = {
        rows: winningBidsForSession({
          bids: pendingRows.rows,
          session,
          openPanna: openPana,
          jodi,
          closePanna: closePana
        })
      };

      if (preview) {
        return res.status(200).json({
          message: "Preview only. The result is not saved.",
          preview: true,
          resultDisplay: display,
          openPana,
          closePana,
          jodi,
          chartLabel,
          winners: winners.rows.map(winnerPayload)
        });
      }

      await db(
        `UPDATE markets
         SET open_result = $2, close_result = $3, result_display = $4,
             declared_at = $5, updated_at = NOW()
         WHERE id = $1`,
        [marketId, openPana || "---", closePana || "---", display, stamp]
      );
      if (chartLabel) {
        await db(
          `INSERT INTO market_chart_rows (market_id, date_label, result_display, sort_order)
           VALUES ($1, $2, $3, 0)
           ON CONFLICT (market_id, date_label) DO UPDATE SET result_display = EXCLUDED.result_display`,
          [marketId, chartLabel, display]
        );
      }
      await db(
        `INSERT INTO market_result_history (market_id, session, pana, digit, previous_result, declared_by)
         VALUES ($1, $2, $3, $4, $5, $6)`,
        [marketId, session, pana, digit, previous, req.admin.full_name]
      );
      await store.recordAdminAudit({
        actor: req.admin.full_name,
        action: `Declared ${session} Result (${pana} / ${digit})`,
        target: market.market_name
      });

      let settleResult = null;
      if (settle) {
        try {
          settleResult = await store.adminBulkSettleMarketBids(
            marketId,
            {
              openPanna: openPana || "***",
              jodi,
              closePanna: closePana || "***",
              session: session === "OPEN" ? "OPEN" : "CLOSE"
            },
            req.admin.full_name
          );
        } catch (err) {
          settleResult = { error: err?.message || String(err) };
        }
      }

      // Every winner gets their own win push, so the app can show the
      // congratulations popup. Sent only after the payout is credited.
      const winPushes = [];
      if (
        settle &&
        settleResult &&
        !settleResult.error &&
        winners.rows.length > 0 &&
        fcmService &&
        typeof fcmService.sendToUser === "function"
      ) {
        const byUser = new Map();
        for (const w of winners.rows) {
          const key = String(w.user_id || "");
          if (!key) continue;
          const entry = byUser.get(key) || { userId: key, count: 0, amount: 0, numbers: [], gameTypes: [] };
          entry.count += 1;
          entry.amount += toNumber(w.amount) * toNumber(w.multiplier, 95);
          if (w.number_value) entry.numbers.push(String(w.number_value));
          if (w.game_type) entry.gameTypes.push(String(w.game_type));
          byUser.set(key, entry);
        }
        const dayKey = new Date().toISOString().slice(0, 10);
        for (const entry of byUser.values()) {
          try {
            const result = await fcmService.sendToUser({
              userId: entry.userId,
              title: "CONGRATULATIONS! YOU WON",
              body: `${market.market_name} • ₹${entry.amount.toFixed(2)} added to your wallet.`,
              data: {
                type: "win",
                market: market.market_name,
                session,
                win_amount: entry.amount.toFixed(2),
                win_count: entry.count,
                numbers: entry.numbers.slice(0, 5).join(", "),
                game_type: entry.gameTypes[0] || "",
                navigate_to: "dashboard",
                event_id: `win_${entry.userId}_${marketId}_${session}_${dayKey}`
              },
              // The app draws its own celebration card.
              dataOnly: true
            });
            winPushes.push({ userId: entry.userId, ...result });
          } catch (err) {
            winPushes.push({ userId: entry.userId, ok: false, error: err?.message || String(err) });
          }
        }
      }

      let push = null;
      if (fcmService) {
        try {
          push = await fcmService.sendToAllUsers({
            title: `ROYAL CLUB PRO • ${market.market_name} RESULT`,
            body: `${session} RESULT DECLARED • ${display.replace(/\s*-\s*/g, "  •  ")}`,
            data: {
              type: "result",
              market: market.market_name,
              session,
              result: display,
              navigate_to: "dashboard",
              open_patti: openPana || "",
              jodi: jodi || "",
              close_patti: closePana || "",
              // Deterministic: one open/close result per market and day.
              event_id: `result_${marketId}_${session}_${new Date().toISOString().slice(0, 10)}`
            },
            // Data-only so the app draws its own styled result card.
            dataOnly: true
          });
        } catch (err) {
          push = { ok: false, sent: 0, failed: 0, error: err?.message || String(err) };
        }
      }

      return res.status(200).json({
        message: "Result declared.",
        resultDisplay: display,
        openPana,
        closePana,
        jodi,
        chartLabel,
        winners: winners.rows.map(winnerPayload),
        settle: settleResult,
        winPushes,
        push
      });
    })
  );

  app.get(
    "/admin/results/history",
    ...guarded,
    asyncHandler(async (_req, res) => {
      const { rows } = await db(
        `SELECT h.*, m.market_name FROM market_result_history h
         LEFT JOIN markets m ON m.id = h.market_id
         ORDER BY h.created_at DESC LIMIT 100`
      );
      return res.status(200).json(
        rows.map((h) => ({
          id: h.id,
          marketId: h.market_id,
          marketName: h.market_name ?? h.market_id,
          session: h.session,
          pana: h.pana,
          digit: h.digit,
          previousResult: h.previous_result,
          declaredBy: h.declared_by,
          createdAt: label(h.created_at)
        }))
      );
    })
  );

  app.post(
    "/admin/results/:id/revert",
    ...guardedWrite,
    asyncHandler(async (req, res) => {
      const { rows } = await db(
        `SELECT h.*, m.market_name FROM market_result_history h
         LEFT JOIN markets m ON m.id = h.market_id WHERE h.id = $1 LIMIT 1`,
        [req.params.id]
      );
      const history = rows[0];
      if (!history) return res.status(404).json({ message: "Result record not found." });
      const marketRes = await db(`SELECT * FROM markets WHERE id = $1 LIMIT 1`, [history.market_id]);
      if (!marketRes.rows[0]) return res.status(404).json({ message: "Market not found." });
      // Revert only the session that was undone. The other side stays as it is.
      const revertSession = String(history.session ?? "").toUpperCase();
      const keptOpen =
        revertSession === "OPEN" ? "" : marketRes.rows[0].open_result && /\d/.test(marketRes.rows[0].open_result) ? marketRes.rows[0].open_result : "";
      const keptClose =
        revertSession === "CLOSE" ? "" : marketRes.rows[0].close_result && /\d/.test(marketRes.rows[0].close_result) ? marketRes.rows[0].close_result : "";
      const keptOpenDigit = keptOpen ? digitFromPana(keptOpen) : "*";
      const keptCloseDigit = keptClose ? digitFromPana(keptClose) : "*";
      const nextDisplay =
        keptOpen || keptClose
          ? `${keptOpen || "***"} - ${keptOpenDigit}${keptCloseDigit} - ${keptClose || "***"}`
          : history.previous_result || RESULT_PLACEHOLDER;
      await db(
        `UPDATE markets SET result_display = $2, open_result = $3, close_result = $4,
                            declared_at = $5, updated_at = NOW()
         WHERE id = $1`,
        [history.market_id, nextDisplay, keptOpen || "---", keptClose || "---", label(new Date())]
      );
      await db(
        `INSERT INTO market_chart_rows (market_id, date_label, result_display, sort_order)
         VALUES ($1, $2, $3, 0)
         ON CONFLICT (market_id, date_label) DO UPDATE SET result_display = EXCLUDED.result_display`,
        [history.market_id, dateLabelFromIso(new Date().toISOString().slice(0, 10)), nextDisplay]
      );
      await db(`DELETE FROM market_result_history WHERE id = $1`, [req.params.id]);
      await store.recordAdminAudit({
        actor: req.admin.full_name,
        action: `Reverted ${history.session} Result`,
        target: history.market_name ?? history.market_id
      });
      return res.status(200).json({
        message: "Result reverted to the previous value. Settled payouts are not reversed."
      });
    })
  );

  app.post(
    "/admin/markets/predict",
    ...guardedWrite,
    asyncHandler(async (req, res) => {
      const marketId = String(req.body?.marketId ?? "").trim();
      const session = String(req.body?.session ?? "OPEN").trim().toUpperCase();
      const pana = String(req.body?.pana ?? "").trim();
      const digit = String(req.body?.digit ?? "").trim();
      if (!marketId) return res.status(400).json({ message: "Select a market." });
      if (pana && !/^\d{3}$/.test(pana)) {
        return res.status(400).json({ message: "Pana must have 3 digits." });
      }
      if (digit && !/^\d$/.test(digit)) {
        return res.status(400).json({ message: "Digit must be 0 to 9." });
      }
      const marketRes = await db(`SELECT * FROM markets WHERE id = $1 LIMIT 1`, [marketId]);
      const market = marketRes.rows[0];
      if (!market) return res.status(404).json({ message: "Market not found." });

      const summary = await db(
        `SELECT COUNT(*)::int AS total_bids, COALESCE(SUM(amount), 0)::numeric(14,2) AS total_amount
         FROM bids
         WHERE market_name = $1
           AND UPPER(COALESCE(status_label, 'PLACED')) = 'PLACED'
           AND ($2 = 'ALL' OR UPPER(session_label) = UPPER($2) OR UPPER(session_label) = 'FULL')`,
        [market.market_name, session]
      );
      // MySQL needs at least one value in IN (...). A null never matches.
      const matchedNumbers = [pana, digit].filter(Boolean);
      const numberList = matchedNumbers.length ? matchedNumbers : [null];
      const matched = await db(
        `SELECT COUNT(*)::int AS matched_bids,
                COALESCE(SUM(amount), 0)::numeric(14,2) AS matched_amount,
                COALESCE(SUM(amount * GREATEST(multiplier, 1)), 0)::numeric(14,2) AS payout_exposure
         FROM bids
         WHERE market_name = $1
           AND UPPER(COALESCE(status_label, 'PLACED')) = 'PLACED'
           AND ($2 = 'ALL' OR UPPER(session_label) = UPPER($2) OR UPPER(session_label) = 'FULL')
           AND number_value IN ($3)`,
        [market.market_name, session, numberList]
      );
      const totals = summary.rows[0] || {};
      const hits = matched.rows[0] || {};
      const bidAmount = toNumber(totals.total_amount);
      const payout = toNumber(hits.payout_exposure);
      return res.status(200).json({
        marketName: market.market_name,
        session,
        pana,
        digit,
        totalBids: toNumber(totals.total_bids),
        bidAmount,
        matchedBids: toNumber(hits.matched_bids),
        matchedAmount: toNumber(hits.matched_amount),
        payoutExposure: payout,
        profitIfThisWins: bidAmount - payout
      });
    })
  );

  app.get(
    "/admin/win-history",
    ...guarded,
    asyncHandler(async (req, res) => {
      const marketType = String(req.query?.type ?? "").trim().toLowerCase();
      const { rows } = await db(
        `SELECT b.*, u.member_id, u.full_name, u.phone, m.market_type
         FROM bids b
         JOIN users u ON u.id = b.user_id
         LEFT JOIN markets m ON m.market_name = b.market_name
         WHERE UPPER(b.status_label) = 'WON'
           AND ($1 = '' OR COALESCE(m.market_type, 'regular') = $1)
         ORDER BY b.created_at DESC LIMIT 250`,
        [marketType]
      );
      return res.status(200).json(
        rows.map((b) => ({
          id: b.id,
          marketName: b.market_name,
          winnerName: b.full_name,
          session: b.session_label,
          amount: toNumber(b.amount),
          number: b.number_value,
          winAmount: toNumber(b.payout_amount),
          createdAt: label(b.created_at)
        }))
      );
    })
  );

  app.get(
    "/admin/digit-bid-load",
    ...guarded,
    asyncHandler(async (req, res) => {
      const date = cleanDate(req.query?.date);
      const marketInput = String(req.query?.market ?? "").trim();
      const type = String(req.query?.type ?? "").trim().toUpperCase();
      if (type && !["OPEN", "CLOSE"].includes(type)) {
        return res.status(400).json({ message: "Market time must be OPEN, CLOSE or empty." });
      }
      // The page sends a market id. Bids store the market name, so resolve one
      // to the other. A name still works too.
      let marketName = "";
      if (marketInput) {
        const found = await db(
          `SELECT market_name FROM markets WHERE id = $1 OR UPPER(market_name) = UPPER($1) LIMIT 1`,
          [marketInput]
        );
        if (!found.rows[0]) return res.status(404).json({ message: "Market not found." });
        marketName = found.rows[0].market_name;
      }
      const { rows } = await db(
        `SELECT
           COALESCE(SUM(CASE WHEN UPPER(game_type) LIKE '%JODI%' THEN amount END), 0) AS jodi,
           COALESCE(SUM(CASE WHEN UPPER(game_type) LIKE '%HALF%' AND UPPER(game_type) LIKE '%A%' THEN amount END), 0) AS half_sangam_a,
           COALESCE(SUM(CASE WHEN UPPER(game_type) LIKE '%HALF%' AND UPPER(game_type) LIKE '%B%' THEN amount END), 0) AS half_sangam_b,
           COALESCE(SUM(CASE WHEN UPPER(game_type) LIKE '%FULL%SANGAM%' OR UPPER(game_type) LIKE '%SANGAM%FULL%' THEN amount END), 0) AS full_sangam,
           COALESCE(SUM(CASE WHEN UPPER(game_type) LIKE '%SINGLE%' AND UPPER(game_type) NOT LIKE '%PANA%' THEN amount END), 0) AS single_digit,
           COALESCE(SUM(CASE WHEN UPPER(game_type) LIKE '%SINGLE%PANA%' THEN amount END), 0) AS single_pana,
           COALESCE(SUM(CASE WHEN UPPER(game_type) LIKE '%DOUBLE%PANA%' THEN amount END), 0) AS double_pana,
           COALESCE(SUM(CASE WHEN UPPER(game_type) LIKE '%TRIPLE%PANA%' THEN amount END), 0) AS triple_pana,
           COUNT(*)::int AS total_bids,
           COALESCE(SUM(amount), 0)::numeric(14,2) AS total_amount
         FROM bids
         WHERE ($1::date IS NULL OR DATE(created_at) = $1::date)
           AND ($2 = '' OR UPPER(market_name) = UPPER($2))
           AND ($3 = '' OR UPPER(COALESCE(session_label, '')) = $3
                OR ($3 = 'CLOSE' AND UPPER(COALESCE(session_label, '')) = 'FULL'))`,
        [date || null, marketName, type]
      );
      const r = rows[0] || {};
      return res.status(200).json({
        date: date || new Date().toISOString().slice(0, 10),
        market: marketName || "All markets",
        marketTime: type || "ALL",
        jodi: toNumber(r.jodi),
        halfSangamA: toNumber(r.half_sangam_a),
        halfSangamB: toNumber(r.half_sangam_b),
        fullSangam: toNumber(r.full_sangam),
        singleDigit: toNumber(r.single_digit),
        singlePana: toNumber(r.single_pana),
        doublePana: toNumber(r.double_pana),
        triplePana: toNumber(r.triple_pana),
        totalBids: toNumber(r.total_bids),
        totalAmount: toNumber(r.total_amount)
      });
    })
  );

  /* ------------------------------------------------------------ game types */

  async function readGameTypes() {
    const { rows } = await db(`SELECT scope, game_key, multiplier FROM game_types`);
    const grouped = {};
    for (const scope of Object.keys(GAME_TYPE_DEFAULTS)) grouped[scope] = {};
    for (const scope of Object.keys(GAME_TYPE_DEFAULTS)) {
      for (const key of GAME_TYPE_DEFAULTS[scope]) grouped[scope][key] = 0;
    }
    for (const row of rows) {
      if (!grouped[row.scope]) grouped[row.scope] = {};
      grouped[row.scope][row.game_key] = toNumber(row.multiplier);
    }
    return grouped;
  }

  app.get(
    "/admin/game-types",
    ...guarded,
    asyncHandler(async (_req, res) => {
      return res.status(200).json(await readGameTypes());
    })
  );

  app.put(
    "/admin/game-types",
    ...guardedWrite,
    asyncHandler(async (req, res) => {
      const scope = String(req.body?.scope ?? "").trim();
      const multipliers = req.body?.multipliers;
      if (!GAME_TYPE_DEFAULTS[scope]) {
        return res.status(400).json({ message: "Scope must be general, star_line or disawar." });
      }
      if (!multipliers || typeof multipliers !== "object") {
        return res.status(400).json({ message: "Provide multipliers object." });
      }
      for (const [key, value] of Object.entries(multipliers)) {
        if (!GAME_TYPE_DEFAULTS[scope].includes(key)) continue;
        const num = toNumber(value, -1);
        if (num < 0) return res.status(400).json({ message: `Invalid multiplier for ${key}.` });
        await db(
          `INSERT INTO game_types (scope, game_key, multiplier, updated_at)
           VALUES ($1, $2, $3, NOW())
           ON CONFLICT (scope, game_key) DO UPDATE SET multiplier = EXCLUDED.multiplier, updated_at = NOW()`,
          [scope, key, num]
        );
      }
      await store.recordAdminAudit({
        actor: req.admin.full_name,
        action: "Updated Game Type Multipliers",
        target: scope
      });
      return res.status(200).json({ message: "Game type multipliers saved.", data: await readGameTypes() });
    })
  );

  /* ---------------------------------------------------------- transactions */

  app.get(
    "/admin/transactions",
    ...guarded,
    asyncHandler(async (req, res) => {
      const type = String(req.query?.type ?? "").trim().toLowerCase();
      const search = `%${String(req.query?.search ?? "").trim()}%`;
      const { rows } = await db(
        `SELECT p.*, u.member_id, u.full_name, u.phone
         FROM passbook_entries p
         JOIN users u ON u.id = p.user_id
         WHERE ($1 = '' OR
                ($1 = 'credit' AND p.is_debit = FALSE AND UPPER(p.transaction_type) <> 'PLAY') OR
                ($1 = 'debit' AND p.is_debit = TRUE) OR
                ($1 = 'play' AND UPPER(p.transaction_type) = 'PLAY'))
           AND ($2 = '%%' OR u.full_name LIKE $2 OR u.phone LIKE $2 OR u.member_id LIKE $2 OR p.id LIKE $2)
         ORDER BY p.created_at DESC LIMIT 500`,
        [type, search]
      );
      return res.status(200).json(
        rows.map((p) => ({
          id: p.id,
          name: p.full_name,
          phone: p.phone,
          memberId: p.member_id,
          previousAmount: toNumber(p.balance_before),
          transactionAmount: toNumber(p.amount),
          currentAmount: toNumber(p.balance_after),
          type: /PLAY/i.test(p.transaction_type)
            ? "play"
            : p.is_debit
              ? "debit"
              : "credit",
          details: `${p.title} • ${p.game_type} • ${p.session} • ${p.number_value}`.trim(),
          createdAt: label(p.created_at)
        }))
      );
    })
  );

  /* --------------------------------------------------------- notifications */

  app.get(
    "/admin/notifications",
    ...guarded,
    asyncHandler(async (_req, res) => {
      const { rows } = await db(
        `SELECT id, title, description, category, created_at FROM notifications
         WHERE user_id IS NULL ORDER BY created_at DESC LIMIT 200`
      );
      return res.status(200).json(
        rows.map((n) => ({
          id: n.id,
          title: n.title,
          description: n.description,
          category: n.category,
          createdAt: label(n.created_at)
        }))
      );
    })
  );

  app.delete(
    "/admin/notifications/:id",
    ...guardedWrite,
    asyncHandler(async (req, res) => {
      const { rowCount } = await db(`DELETE FROM notifications WHERE id = $1`, [req.params.id]);
      if (!rowCount) return res.status(404).json({ message: "Notification not found." });
      await store.recordAdminAudit({
        actor: req.admin.full_name,
        action: "Deleted Notification",
        target: req.params.id
      });
      return res.status(200).json({ message: "Notification deleted." });
    })
  );

  app.post(
    "/admin/notifications/send",
    ...guardedWrite,
    asyncHandler(async (req, res) => {
      const title = String(req.body?.title ?? "").trim();
      const body = String(req.body?.description ?? req.body?.body ?? "").trim();
      if (!title || !body) {
        return res.status(400).json({ message: "Enter notification title and description." });
      }
      await store.adminBroadcastNotification(
        { title, body, category: "ANNOUNCEMENT" },
        req.admin.full_name
      );
      let push = null;
      if (fcmService) {
        try {
          push = await fcmService.sendToAllUsers({
            title,
            body,
            data: {
              type: "notification",
              event_id: `broadcast_notification_${`${title} ${body}`
                .toLowerCase()
                .replace(/[^a-z0-9]+/g, "_")
                .slice(0, 80)}`
            }
          });
        } catch (err) {
          push = { ok: false, error: err?.message || String(err) };
        }
      }
      return res.status(201).json({ message: "Notification sent.", push });
    })
  );

  /* ----------------------------------------------------------- push setup */

  app.get(
    "/admin/push/settings",
    ...guarded,
    asyncHandler(async (_req, res) => {
      const status = fcmService && typeof fcmService.status === "function"
        ? await fcmService.status()
        : { configured: Boolean(fcmService && fcmService.isConfigured && fcmService.isConfigured()), source: "unknown", projectId: "", topic: "royal_club_all", channelId: "rcp_top_alerts", devices: 0, lastError: "" };
      return res.status(200).json(status);
    })
  );

  app.put(
    "/admin/push/settings",
    ...guardedWrite,
    asyncHandler(async (req, res) => {
      const raw = String(req.body?.serviceAccountJson ?? "").trim();
      const projectId = String(req.body?.projectId ?? "").trim();
      if (!raw) return res.status(400).json({ message: "Paste the Firebase service account JSON." });
      let parsed;
      try {
        parsed = JSON.parse(raw);
      } catch (_err) {
        return res.status(400).json({ message: "The service account text is not valid JSON." });
      }
      if (!parsed.client_email || !parsed.private_key) {
        return res.status(400).json({ message: "The service account JSON must contain client_email and private_key." });
      }
      const payload = { serviceAccountJson: raw, projectId: projectId || parsed.project_id || "" };
      await db(
        `INSERT INTO app_settings (section, data, updated_at) VALUES ('push', $1::jsonb, NOW())
         ON CONFLICT (section) DO UPDATE SET data = EXCLUDED.data, updated_at = NOW()`,
        [JSON.stringify(payload)]
      );
      if (fcmService && typeof fcmService.refresh === "function") {
        try {
          await fcmService.refresh();
        } catch (_err) {
          /* ignore */
        }
      }
      await store.recordAdminAudit({
        actor: req.admin.full_name,
        action: "Updated Push Settings",
        target: "push"
      });
      const status = fcmService && typeof fcmService.status === "function"
        ? await fcmService.status()
        : { configured: true };
      return res.status(200).json({ message: "Push settings saved.", status });
    })
  );

  app.post(
    "/admin/push/test",
    ...guardedWrite,
    asyncHandler(async (req, res) => {
      if (!fcmService) return res.status(400).json({ message: "Push service is not available." });
      const result = await fcmService.sendToAllUsers({
        title: "ROYAL CLUB PRO test alert",
        body: "This is a test push from the admin panel. If you see this on your phone, push is working.",
        data: { type: "notification", event_id: `test_${Date.now()}` }
      });
      return res.status(200).json({ message: result.ok ? "Test push sent." : "Test push failed.", push: result });
    })
  );

  /* ----------------------------------------------------------- sub admins */

  app.get(
    "/admin/sub-admins",
    ...guarded,
    asyncHandler(async (_req, res) => {
      const { rows } = await db(
        `SELECT id, name, phone, is_blocked, permissions, created_at FROM sub_admins ORDER BY created_at DESC`
      );
      return res.status(200).json(
        rows.map((r) => ({
          id: r.id,
          name: r.name,
          phone: r.phone,
          blocked: Boolean(r.is_blocked),
          permissions: Array.isArray(r.permissions) ? r.permissions : [],
          createdAt: label(r.created_at)
        }))
      );
    })
  );

  app.post(
    "/admin/sub-admins",
    ...guardedWrite,
    asyncHandler(async (req, res) => {
      const name = String(req.body?.name ?? "").trim();
      const phone = String(req.body?.phone ?? "").trim();
      const password = String(req.body?.password ?? "");
      const confirmPassword = String(req.body?.confirmPassword ?? "");
      const permissions = Array.isArray(req.body?.permissions)
        ? req.body.permissions.filter((p) => SUB_ADMIN_PERMISSIONS.has(String(p)))
        : [];
      if (name.length < 2) return res.status(400).json({ message: "Enter the sub admin name." });
      if (!/^[0-9+\s-]{7,16}$/.test(phone)) {
        return res.status(400).json({ message: "Enter a valid phone number." });
      }
      if (password.length < 6) {
        return res.status(400).json({ message: "Password must have at least 6 characters." });
      }
      if (password !== confirmPassword) {
        return res.status(400).json({ message: "Passwords do not match." });
      }
      const { rows: existing } = await db(`SELECT id FROM sub_admins WHERE phone = $1 LIMIT 1`, [phone]);
      if (existing.length > 0) {
        return res.status(409).json({ message: "A sub admin with this phone already exists." });
      }
      const passwordHash = await hashSecretAsync(password);
      const id = generateId("SUB");
      const { rows } = await db(
        `INSERT INTO sub_admins (id, name, phone, password_hash, permissions)
         VALUES ($1, $2, $3, $4, $5::jsonb)
         RETURNING id, name, phone, is_blocked, permissions, created_at`,
        [id, name, phone, passwordHash, JSON.stringify(permissions)]
      );
      await store.recordAdminAudit({
        actor: req.admin.full_name,
        action: "Created Sub Admin",
        target: phone
      });
      const r = rows[0];
      return res.status(201).json({
        id: r.id,
        name: r.name,
        phone: r.phone,
        blocked: Boolean(r.is_blocked),
        permissions: r.permissions,
        createdAt: label(r.created_at)
      });
    })
  );

  app.patch(
    "/admin/sub-admins/:id",
    ...guardedWrite,
    asyncHandler(async (req, res) => {
      const { rows: existing } = await db(`SELECT * FROM sub_admins WHERE id = $1 LIMIT 1`, [
        req.params.id
      ]);
      if (existing.length === 0) return res.status(404).json({ message: "Sub admin not found." });
      const cur = existing[0];
      const nextBlocked =
        typeof req.body?.blocked === "boolean" ? req.body.blocked : Boolean(cur.is_blocked);
      const nextPermissions = Array.isArray(req.body?.permissions)
        ? req.body.permissions.filter((p) => SUB_ADMIN_PERMISSIONS.has(String(p)))
        : cur.permissions;
      const nextPassword = String(req.body?.password ?? "");
      let passwordHash = cur.password_hash;
      if (nextPassword) {
        if (nextPassword.length < 6) {
          return res.status(400).json({ message: "Password must have at least 6 characters." });
        }
        passwordHash = await hashSecretAsync(nextPassword);
      }
      const { rows } = await db(
        `UPDATE sub_admins SET is_blocked = $2, permissions = $3::jsonb, password_hash = $4
         WHERE id = $1
         RETURNING id, name, phone, is_blocked, permissions, created_at`,
        [req.params.id, nextBlocked, JSON.stringify(nextPermissions), passwordHash]
      );
      const r = rows[0];
      return res.status(200).json({
        id: r.id,
        name: r.name,
        phone: r.phone,
        blocked: Boolean(r.is_blocked),
        permissions: r.permissions,
        createdAt: label(r.created_at)
      });
    })
  );

  app.delete(
    "/admin/sub-admins/:id",
    ...guardedWrite,
    asyncHandler(async (req, res) => {
      const { rowCount } = await db(`DELETE FROM sub_admins WHERE id = $1`, [req.params.id]);
      if (!rowCount) return res.status(404).json({ message: "Sub admin not found." });
      await store.recordAdminAudit({
        actor: req.admin.full_name,
        action: "Deleted Sub Admin",
        target: req.params.id
      });
      return res.status(200).json({ message: "Sub admin deleted." });
    })
  );
}
