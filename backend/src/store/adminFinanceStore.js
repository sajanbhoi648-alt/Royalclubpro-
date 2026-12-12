import { generateId } from "../crypto/security.js";

export function formatTimestampLabel(date = new Date()) {
  const d = date instanceof Date ? date : new Date(date);
  const day = String(d.getDate()).padStart(2, "0");
  const month = String(d.getMonth() + 1).padStart(2, "0");
  const year = d.getFullYear();
  const time = d.toLocaleTimeString("en-US", {
    hour: "2-digit",
    minute: "2-digit",
    hour12: true
  });
  return `${day}/${month}/${year} • ${time}`;
}

/** "10:20 AM" or "22:10" to minutes after midnight. */
function parseClockMinutes(raw) {
  const text = String(raw ?? "").trim().toUpperCase();
  const match = /^(\d{1,2})[:.](\d{2})\s*(AM|PM)?$/.exec(text);
  if (!match) return null;
  let hour = Number(match[1]);
  const minute = Number(match[2]);
  const suffix = match[3] || "";
  if (!Number.isFinite(hour) || minute < 0 || minute > 59) return null;
  if (suffix) {
    if (hour < 1 || hour > 12) return null;
    if (suffix === "PM" && hour !== 12) hour += 12;
    if (suffix === "AM" && hour === 12) hour = 0;
  }
  if (hour < 0 || hour > 23) return null;
  return hour * 60 + minute;
}

/** Minutes after midnight in India (IST), whatever the server timezone is. */
export function istMinutesNow(date = new Date()) {
  const parts = new Intl.DateTimeFormat("en-GB", {
    timeZone: "Asia/Kolkata",
    hour: "2-digit",
    minute: "2-digit",
    hour12: false
  }).formatToParts(date);
  const hour = Number(parts.find((p) => p.type === "hour")?.value ?? 0) % 24;
  const minute = Number(parts.find((p) => p.type === "minute")?.value ?? 0);
  return hour * 60 + minute;
}

/**
 * Which bid session a market is taking right now: OPEN until the open time,
 * CLOSE from the open time to the close time, then CLOSED for the day.
 * "ALL" means the market has no usable timings.
 */
export function marketSessionNow(openTime, closeTime, nowMinutes = istMinutesNow()) {
  const open = parseClockMinutes(openTime);
  const close = parseClockMinutes(closeTime);
  if (open === null || close === null || open === close) return "ALL";
  const overnight = close < open;
  const inOpen = overnight
    ? nowMinutes >= close && nowMinutes < open
    : nowMinutes < open;
  if (inOpen) return "OPEN";
  const inClose = overnight
    ? nowMinutes >= open || nowMinutes < close
    : nowMinutes >= open && nowMinutes < close;
  return inClose ? "CLOSE" : "CLOSED";
}

/**
 * True when the bid's own session is running. A full bid needs its open part,
 * so it closes with the open time. No timings means open all day.
 */
export function isWithinBiddingWindow(openTime, closeTime, sessionLabel, nowMinutes = istMinutesNow()) {
  const phase = marketSessionNow(openTime, closeTime, nowMinutes);
  if (phase === "ALL") return true;
  const wanted = String(sessionLabel ?? "").trim().toUpperCase();
  if (wanted === "OPEN" || wanted === "FULL") return phase === "OPEN";
  if (wanted === "CLOSE") return phase === "CLOSE";
  return phase !== "CLOSED";
}

export function recentChartDateLabel(daysAgo = 0) {
  const d = new Date(Date.now() - daysAgo * 86_400_000);
  return d.toLocaleDateString("en-US", { month: "short", day: "2-digit" });
}

export function formatTimeLabel(date = new Date()) {
  const d = date instanceof Date ? date : new Date(date);
  return d.toLocaleTimeString("en-US", {
    hour: "2-digit",
    minute: "2-digit",
    hour12: true
  });
}

export function mapMarketRow(market, chartRows = []) {
  return {
    id: market.id,
    marketName: market.market_name,
    openTime: market.open_time,
    closeTime: market.close_time,
    resultDisplay: market.result_display,
    isOpen: Boolean(market.is_open),
    statusMode: market.status_mode || (market.is_open ? "RUNNING_NOW" : "CLOSED_FOR_TODAY"),
    playEnabled: market.play_enabled === undefined ? Boolean(market.is_open) : Boolean(market.play_enabled),
    sortOrder: Number(market.sort_order ?? 0),
    declaredAt: market.declared_at ?? "",
    marketType: market.market_type ?? "regular",
    gameStatus: market.game_status ?? (market.is_open ? "OPEN" : "CLOSE"),
    saturdayOpen: market.saturday_open === undefined ? true : Boolean(market.saturday_open),
    sundayOpen: market.sunday_open === undefined ? true : Boolean(market.sunday_open),
    openResult: market.open_result ?? "---",
    closeResult: market.close_result ?? "---",
    createdAt: market.created_at ? formatTimestampLabel(market.created_at) : "",
    chartRows: chartRows.map((row) => [row.date_label, row.result_display])
  };
}

function mapAppConfigRow(row) {
  const r = row || {};
  return {
    marqueeText: r.marquee_text ?? "Minimum Bid ₹10 • Maximum Bid ₹10000 • Welcome to ROYAL CLUB PRO",
    marqueeActive: r.marquee_active === undefined ? true : Boolean(r.marquee_active),
    homeBannerTitle: r.home_banner_title ?? "ROYAL CLUB Pro",
    homeBannerSubtitle: r.home_banner_subtitle ?? "Welcome to Success",
    appVersion: r.app_version ?? "v1.0.0",
    supportPhone: r.support_phone ?? "+91 9172264511",
    supportWhatsapp: r.support_whatsapp ?? "+91 9172264511",
    supportTelegram: r.support_telegram ?? "https://t.me/RoyalClubMatka",
    supportEmail: r.support_email ?? "support@royalclubpro.store",
    supportHours: r.support_hours ?? "Mon – Sun • 08:00 AM – 11:30 PM IST (24/7 Priority Desk)",
    minBid: Number(r.min_bid ?? 10),
    maxBid: Number(r.max_bid ?? 10000),
    maintenanceMode: Boolean(r.maintenance_mode ?? false),
    maintenanceMessage:
      r.maintenance_message ?? "Scheduled maintenance in progress. Please try again shortly.",
    referralEnabled: r.referral_enabled === undefined ? true : Boolean(r.referral_enabled),
    referralBonusAmount: Number(r.referral_bonus_amount ?? 50),
    referralBannerText:
      r.referral_banner_text ?? "Invite friends with your member code and earn referral rewards.",
    updatedAt: r.updated_at ? formatTimestampLabel(r.updated_at) : formatTimestampLabel()
  };
}

function mapBidRow(r) {
  return {
    id: r.id,
    marketId: r.market_id ?? "",
    marketName: r.market_name,
    sessionLabel: r.session_label,
    referenceValue: r.reference_value,
    dateLabel: r.date_label,
    statusLabel: r.status_label,
    gameType: r.game_type,
    numberValue: r.number_value,
    amount: Number(r.amount),
    multiplier: Number(r.multiplier ?? 95),
    payoutAmount: Number(r.payout_amount ?? 0),
    createdAt: r.created_at ? formatTimestampLabel(r.created_at) : r.date_label
  };
}

function mapAdminBidRow(r) {
  return {
    ...mapBidRow(r),
    userId: r.user_id,
    memberId: r.member_id ?? "",
    userName: r.full_name ?? "Member",
    userPhone: r.phone ?? "",
    settledBy: r.settled_by ?? ""
  };
}

function mapPassbookRow(r) {
  return {
    id: r.id,
    title: r.title,
    referenceCode: r.reference_code,
    dateTimeLabel: r.date_time_label,
    categoryLabel: r.category_label,
    transactionType: r.transaction_type,
    gameType: r.game_type,
    session: r.session,
    numberValue: r.number_value,
    isDebit: Boolean(r.is_debit),
    amount: Number(r.amount),
    balanceBefore: Number(r.balance_before),
    balanceAfter: Number(r.balance_after)
  };
}

function mapDepositRow(r) {
  return {
    id: r.id,
    method: r.method,
    amount: Number(r.amount),
    status: r.status,
    referenceCode: r.reference_code ?? "",
    utr: r.utr ?? "",
    proofNote: r.proof_note ?? "",
    adminNote: r.admin_note ?? "",
    timestamp: r.timestamp_label
  };
}

function mapWithdrawalRow(r) {
  return {
    id: r.id,
    destination: r.destination,
    method: r.method ?? (String(r.destination).includes("@") ? "UPI" : "Bank"),
    payoutDetails: r.payout_details ?? "",
    amount: Number(r.amount),
    status: r.status,
    adminNote: r.admin_note ?? "",
    txnRef: r.txn_ref ?? "",
    timestamp: r.timestamp_label
  };
}

/* ------------------------------------------------ review rules (spec 4 and 5)
 * The admin panel only sends a request. Every check runs here on the server.
 *   - A rejection needs a reason of 5 characters or more.
 *   - A deposit must have a positive amount, a UTR that no approved deposit
 *     uses, and a user that is not blocked.
 *   - A withdrawal approval needs the transfer reference of the money sent.
 * A guard returns null when the request can go on.
 */

/* ------------------------------------------- member side rules (app spec)
 * The app checks these before it sends the request. The server checks them
 * again, because the app is never trusted with money (spec A1 and A3).
 */

export function memberDepositGuard({ amount, referenceCode = "", duplicateReference = null }) {
  const value = Number(amount);
  if (!Number.isFinite(value) || value < 100 || value > 500000) {
    return { status: 400, message: "Deposit amount must be between ₹100 and ₹5,00,000." };
  }
  if (String(referenceCode ?? "").trim() && duplicateReference) {
    return {
      status: 409,
      message: "This UTR was already used for an earlier deposit. Check your deposit history."
    };
  }
  return null;
}

export function memberWithdrawGuard({ amount, hasPendingWithdrawal = false }) {
  const value = Number(amount);
  if (!Number.isFinite(value) || value < 200 || value > 500000) {
    return { status: 400, message: "Withdrawal amount must be between ₹200 and ₹5,00,000." };
  }
  if (hasPendingWithdrawal) {
    return { status: 409, message: "You already have a withdrawal in review. Wait for its decision." };
  }
  return null;
}

export function isBlockedUser(user) {
  if (!user) return false;
  const status = `${user.status ?? ""} ${user.status_label ?? ""}`.toLowerCase();
  return status.includes("block");
}

export function depositReviewGuard({ action, adminNote = "", deposit = null, duplicateUtr = false }) {
  const note = String(adminNote ?? "").trim();
  if (String(action).startsWith("REJECT")) {
    if (note.length < 5) return "Rejection reason is required. Write 5 characters or more.";
    return null;
  }
  if (deposit) {
    const amount = Number(deposit.amount);
    if (!(amount > 0)) return "Deposit amount must be more than zero.";
  }
  if (duplicateUtr) return "This UTR already belongs to an approved deposit.";
  return null;
}

export function withdrawalReviewGuard({ action, adminNote = "", txnRef = "" }) {
  const note = String(adminNote ?? "").trim();
  const ref = String(txnRef ?? "").trim();
  if (String(action).startsWith("APPROVE")) {
    if (ref.length < 4) return "Transfer reference (UTR) is required before approval.";
    return null;
  }
  if (note.length < 5) return "Rejection reason is required. Write 5 characters or more.";
  return null;
}

/* --------------------------------------------------------------- bid rules
 * One place that decides two things for a pending bid:
 *   ready -> the declared result is complete enough to settle it
 *   win   -> the bid number matches the declared result
 *
 * The app sends short game tags: SINGLE, JODI, TWINS, RED-JODI, CUT-JODI,
 * TP, PANNA, SP MOTOR, CYCLE PATTI, SANGAM. So the rule is read from the
 * words in the tag, never from one exact string.
 */

function normalizeGameType(raw) {
  return String(raw ?? "")
    .toUpperCase()
    .replace(/[^A-Z0-9]+/g, " ")
    .trim();
}

function cleanPanna(value) {
  const digits = String(value ?? "").replace(/\D/g, "");
  return digits.length === 3 ? digits : "";
}

/** Ank of a panna: last digit of the digit sum. 589 -> 22 -> 2. */
function ankOfPanna(value) {
  const panna = cleanPanna(value);
  if (!panna) return "";
  const sum = panna.split("").reduce((total, ch) => total + Number(ch), 0);
  return String(sum % 10);
}

/** Which rule a game tag follows. */
export function bidRule(gameType) {
  const tag = normalizeGameType(gameType);
  if (!tag) return "UNKNOWN";
  if (tag.includes("SANGAM")) return "SANGAM";
  if (tag.includes("JODI") || tag.includes("TWIN")) return "JODI";
  if (tag.includes("PANNA") || tag.includes("PATTI") || tag.includes("MOTOR")) return "PANNA";
  if (/\b(SP|DP|TP)\b/.test(tag)) return "PANNA";
  if (tag.includes("SINGLE") || tag.includes("DIGIT") || tag === "ANK") return "SINGLE";
  return "UNKNOWN";
}

/** OPEN, CLOSE, or FULL for jodi / sangam style bids. */
export function bidSide(sessionLabel) {
  const session = String(sessionLabel ?? "").toUpperCase().trim();
  if (session === "OPEN" || session === "CLOSE") return session;
  return "FULL";
}

/** Ready flag plus win flag for one bid against the declared result. */
export function settleDecision({ bid, openPanna, jodi, closePanna }) {
  const rule = bidRule(bid?.game_type);
  const side = bidSide(bid?.session_label);
  const num = String(bid?.number_value ?? "").trim();
  const open = cleanPanna(openPanna);
  const close = cleanPanna(closePanna);
  const openDigit = ankOfPanna(open);
  const closeDigit = ankOfPanna(close);
  const jodiFromPannas = openDigit && closeDigit ? `${openDigit}${closeDigit}` : "";
  const jodiText = /^\d{2}$/.test(String(jodi ?? "").trim()) ? String(jodi).trim() : jodiFromPannas;

  if (rule === "SINGLE") {
    const target = side === "CLOSE" ? closeDigit : openDigit;
    if (target === "") return { rule, ready: false, win: false };
    return { rule, ready: true, win: /^\d$/.test(num) && num === target };
  }

  if (rule === "PANNA") {
    const target = side === "CLOSE" ? close : open;
    if (target === "") return { rule, ready: false, win: false };
    return { rule, ready: true, win: /^\d{3}$/.test(num) && num === target };
  }

  if (rule === "JODI") {
    if (!/^\d{2}$/.test(jodiText)) return { rule, ready: false, win: false };
    return { rule, ready: true, win: /^\d{2}$/.test(num) && num === jodiText };
  }

  if (rule === "SANGAM") {
    const halfA = /^(\d{3})-(\d)$/.exec(num);
    const halfB = /^(\d)-(\d{3})$/.exec(num);
    const full = /^(\d{3})-(\d{3})$/.exec(num);

    if (halfA) {
      if (!open || !closeDigit) return { rule, ready: false, win: false };
      return { rule, ready: true, win: halfA[1] === open && halfA[2] === closeDigit };
    }
    if (halfB) {
      if (!openDigit || !close) return { rule, ready: false, win: false };
      return { rule, ready: true, win: halfB[1] === openDigit && halfB[2] === close };
    }
    if (full) {
      if (!open || !close) return { rule, ready: false, win: false };
      return { rule, ready: true, win: full[1] === open && full[2] === close };
    }
    return { rule, ready: false, win: false };
  }

  // Unknown tag: keep the bid pending instead of paying or writing it off.
  return { rule: "UNKNOWN", ready: false, win: false };
}

/** True only when the bid is ready to settle and the number won. */
export function evaluateBidWin({ bid, openPanna, jodi, closePanna }) {
  const decision = settleDecision({ bid, openPanna, jodi, closePanna });
  return decision.ready && decision.win;
}

/**
 * Winning bids for one declared session. OPEN pays open-side bids. CLOSE pays
 * close-side bids plus the full-cycle bids (jodi, sangam) that need both sides.
 */
export function winningBidsForSession({ bids = [], session = "OPEN", openPanna = "", jodi = "", closePanna = "" }) {
  const allowedSides = String(session ?? "").toUpperCase() === "OPEN" ? ["OPEN"] : ["CLOSE", "FULL"];
  return bids.filter((bid) => {
    if (!allowedSides.includes(bidSide(bid?.session_label))) return false;
    const decision = settleDecision({ bid, openPanna, jodi, closePanna });
    return decision.ready && decision.win;
  });
}

export function createAdminFinanceStore({
  pool,
  invalidateMarketsCache,
  invalidateAnnouncementsCache
}) {
  let configCache = { data: null, expiresAt: 0 };

  async function ensureAppConfigRow(queryable = pool) {
    await queryable.query(`INSERT INTO app_config (id) VALUES ('default') ON CONFLICT (id) DO NOTHING`);
    const { rows } = await queryable.query(`SELECT * FROM app_config WHERE id = 'default' LIMIT 1`);
    return mapAppConfigRow(rows[0]);
  }

  return {
    async getAppConfig() {
      const now = Date.now();
      if (configCache.data && now < configCache.expiresAt) {
        return configCache.data;
      }
      const cfg = await ensureAppConfigRow(pool);
      configCache = { data: cfg, expiresAt: now + 0 };
      return cfg;
    },

    async adminUpdateAppConfig(patch, actorName) {
      const client = await pool.connect();
      try {
        await client.query("BEGIN");
        const current = await ensureAppConfigRow(client);
        const next = {
          marqueeText: patch.marqueeText !== undefined ? String(patch.marqueeText).trim() : current.marqueeText,
          marqueeActive: patch.marqueeActive !== undefined ? Boolean(patch.marqueeActive) : current.marqueeActive,
          homeBannerTitle:
            patch.homeBannerTitle !== undefined ? String(patch.homeBannerTitle).trim() : current.homeBannerTitle,
          homeBannerSubtitle:
            patch.homeBannerSubtitle !== undefined
              ? String(patch.homeBannerSubtitle).trim()
              : current.homeBannerSubtitle,
          appVersion: patch.appVersion !== undefined ? String(patch.appVersion).trim() : current.appVersion,
          supportPhone: patch.supportPhone !== undefined ? String(patch.supportPhone).trim() : current.supportPhone,
          supportWhatsapp:
            patch.supportWhatsapp !== undefined ? String(patch.supportWhatsapp).trim() : current.supportWhatsapp,
          supportTelegram:
            patch.supportTelegram !== undefined ? String(patch.supportTelegram).trim() : current.supportTelegram,
          supportEmail: patch.supportEmail !== undefined ? String(patch.supportEmail).trim() : current.supportEmail,
          supportHours: patch.supportHours !== undefined ? String(patch.supportHours).trim() : current.supportHours,
          minBid: patch.minBid !== undefined ? Number(patch.minBid) : current.minBid,
          maxBid: patch.maxBid !== undefined ? Number(patch.maxBid) : current.maxBid,
          maintenanceMode:
            patch.maintenanceMode !== undefined ? Boolean(patch.maintenanceMode) : current.maintenanceMode,
          maintenanceMessage:
            patch.maintenanceMessage !== undefined
              ? String(patch.maintenanceMessage).trim()
              : current.maintenanceMessage,
          referralEnabled:
            patch.referralEnabled !== undefined ? Boolean(patch.referralEnabled) : current.referralEnabled,
          referralBonusAmount:
            patch.referralBonusAmount !== undefined
              ? Number(patch.referralBonusAmount)
              : current.referralBonusAmount,
          referralBannerText:
            patch.referralBannerText !== undefined
              ? String(patch.referralBannerText).trim()
              : current.referralBannerText
        };
        const { rows } = await client.query(
          `UPDATE app_config
           SET marquee_text = $1,
               marquee_active = $2,
               home_banner_title = $3,
               home_banner_subtitle = $4,
               app_version = $5,
               support_phone = $6,
               support_whatsapp = $7,
               support_telegram = $8,
               support_email = $9,
               support_hours = $10,
               min_bid = $11,
               max_bid = $12,
               maintenance_mode = $13,
               maintenance_message = $14,
               referral_enabled = $15,
               referral_bonus_amount = $16,
               referral_banner_text = $17,
               updated_at = NOW()
           WHERE id = 'default'
           RETURNING *`,
          [
            next.marqueeText,
            next.marqueeActive,
            next.homeBannerTitle,
            next.homeBannerSubtitle,
            next.appVersion,
            next.supportPhone,
            next.supportWhatsapp,
            next.supportTelegram,
            next.supportEmail,
            next.supportHours,
            next.minBid,
            next.maxBid,
            next.maintenanceMode,
            next.maintenanceMessage,
            next.referralEnabled,
            next.referralBonusAmount,
            next.referralBannerText
          ]
        );
        await client.query(
          `INSERT INTO admin_audit_logs (id, actor, action, target) VALUES ($1, $2, $3, $4)`,
          [generateId("AUD"), actorName, "Updated Platform Config", `minBid=${next.minBid}, maxBid=${next.maxBid}, maintenance=${next.maintenanceMode}`]
        );
        await client.query("COMMIT");
        const mapped = mapAppConfigRow(rows[0]);
        configCache = { data: mapped, expiresAt: Date.now() + 0 };
        return mapped;
      } catch (err) {
        await client.query("ROLLBACK");
        throw err;
      } finally {
        client.release();
      }
    },

    async updateUserPayoutDetails(userId, details) {
      const { rows } = await pool.query(
        `UPDATE users
         SET upi_id_or_phone = $2,
             account_holder_name = $3,
             bank_account_number = $4,
             ifsc_code = $5,
             bank_name = $6,
             updated_at = NOW()
         WHERE id = $1
         RETURNING upi_id_or_phone, account_holder_name, bank_account_number, ifsc_code, bank_name`,
        [
          userId,
          String(details.upiIdOrPhone ?? "").trim(),
          String(details.accountHolderName ?? "").trim(),
          String(details.bankAccountNumber ?? "").trim(),
          String(details.ifscCode ?? "").trim().toUpperCase(),
          String(details.bankName ?? "").trim()
        ]
      );
      const r = rows[0] ?? {};
      return {
        upiIdOrPhone: r.upi_id_or_phone ?? "",
        accountHolderName: r.account_holder_name ?? "",
        bankAccountNumber: r.bank_account_number ?? "",
        ifscCode: r.ifsc_code ?? "",
        bankName: r.bank_name ?? ""
      };
    },

    async listUserBids(userId) {
      const { rows } = await pool.query(
        `SELECT * FROM bids WHERE user_id = $1 ORDER BY created_at DESC LIMIT 200`,
        [userId]
      );
      return rows.map(mapBidRow);
    },

    async listUserDeposits(userId) {
      const { rows } = await pool.query(
        `SELECT * FROM deposits WHERE user_id = $1 ORDER BY created_at DESC LIMIT 200`,
        [userId]
      );
      return rows.map(mapDepositRow);
    },

    async listUserWithdrawals(userId) {
      const { rows } = await pool.query(
        `SELECT * FROM withdrawals WHERE user_id = $1 ORDER BY created_at DESC LIMIT 200`,
        [userId]
      );
      return rows.map(mapWithdrawalRow);
    },

    async listUserPassbook(userId) {
      const { rows } = await pool.query(
        `SELECT * FROM passbook_entries WHERE user_id = $1 ORDER BY created_at DESC LIMIT 250`,
        [userId]
      );
      return rows.map(mapPassbookRow);
    },

    async getUserReferralStats(userId) {
      const cfg = await this.getAppConfig();
      const { rows: userRows } = await pool.query(
        `SELECT member_id FROM users WHERE id = $1 LIMIT 1`,
        [userId]
      );
      const memberCode = userRows[0]?.member_id ?? "";
      const { rows: countRows } = await pool.query(
        `SELECT COUNT(*)::int AS cnt FROM users WHERE UPPER(COALESCE(referral_code, '')) = UPPER($1) AND $1 <> ''`,
        [memberCode]
      );
      const totalReferred = Number(countRows[0]?.cnt ?? 0);
      return {
        referralCode: memberCode,
        totalReferred,
        referralEnabled: cfg.referralEnabled,
        bonusAmount: cfg.referralBonusAmount,
        bannerText: cfg.referralBannerText
      };
    },

    async placeMemberBids(userId, { marketId, marketName, sessionLabel, bids }) {
      const client = await pool.connect();
      try {
        await client.query("BEGIN");
        const cfg = await ensureAppConfigRow(client);
        if (cfg.maintenanceMode) {
          const err = new Error(cfg.maintenanceMessage || "Platform is under maintenance.");
          err.statusCode = 503;
          throw err;
        }
        const { rows: marketRows } = await client.query(
          `SELECT * FROM markets WHERE id = $1 OR UPPER(market_name) = UPPER($2) LIMIT 1`,
          [marketId || "", marketName || ""]
        );
        const market = marketRows[0];
        if (!market) {
          const err = new Error("Selected market was not found.");
          err.statusCode = 404;
          throw err;
        }
        const playAllowed =
          Boolean(market.is_open) &&
          (market.play_enabled === undefined || Boolean(market.play_enabled)) &&
          market.status_mode !== "PAUSED" &&
          market.status_mode !== "CLOSED_FOR_TODAY";
        if (!playAllowed) {
          const err = new Error(`${market.market_name} is currently closed for bidding.`);
          err.statusCode = 409;
          throw err;
        }
        if (!isWithinBiddingWindow(market.open_time, market.close_time, sessionLabel)) {
          const phase = marketSessionNow(market.open_time, market.close_time);
          const message = phase === "CLOSED"
            ? `${market.market_name} is closed for today. Open ${market.open_time} – Close ${market.close_time}.`
            : phase === "CLOSE"
              ? `${market.market_name} open bid is closed. Close bid runs until ${market.close_time}.`
              : `${market.market_name} close bid is closed. Opens at ${market.open_time}.`;
          const err = new Error(message);
          err.statusCode = 409;
          throw err;
        }

        const totalCost = bids.reduce((sum, b) => sum + Number(b.amount), 0);
        for (const b of bids) {
          const amt = Number(b.amount);
          if (!Number.isFinite(amt) || amt < cfg.minBid || amt > cfg.maxBid) {
            const err = new Error(`Each bid amount must be between ₹${cfg.minBid} and ₹${cfg.maxBid}.`);
            err.statusCode = 400;
            throw err;
          }
        }

        const { rows: userRows } = await client.query(
          `SELECT * FROM users WHERE id = $1 FOR UPDATE`,
          [userId]
        );
        const user = userRows[0];
        if (!user) {
          const err = new Error("Member account not found.");
          err.statusCode = 404;
          throw err;
        }
        const currentBalance = Number(user.wallet_balance ?? 0);
        if (totalCost > currentBalance) {
          const err = new Error("Insufficient wallet balance for this bid stake.");
          err.statusCode = 400;
          throw err;
        }

        const stamp = formatTimestampLabel(new Date());
        let runningBalance = currentBalance;
        const insertedBids = [];
        const insertedPassbook = [];

        for (const item of bids) {
          const amt = Number(item.amount);
          const before = runningBalance;
          const after = before - amt;
          runningBalance = after;
          const bidId = generateId("BID");
          const txnId = generateId("TXN");
          const numberVal = String(item.number ?? "").trim();
          const gameTypeLabel = String(item.gameType || item.typeLabel || "Single Digit").trim();
          const mult = Number(item.multiplier ?? 95);

          const { rows: bRows } = await client.query(
            `INSERT INTO bids (
               id, user_id, market_id, market_name, session_label, reference_value,
               date_label, status_label, game_type, number_value, amount, multiplier
             ) VALUES ($1, $2, $3, $4, $5, $6, $7, 'PLACED', $8, $9, $10, $11)
             RETURNING *`,
            [
              bidId,
              userId,
              market.id,
              market.market_name,
              String(sessionLabel || "OPEN").toUpperCase(),
              numberVal,
              stamp,
              gameTypeLabel,
              numberVal,
              amt,
              mult
            ]
          );
          insertedBids.push(mapBidRow(bRows[0]));

          const { rows: pRows } = await client.query(
            `INSERT INTO passbook_entries (
               id, user_id, title, reference_code, date_time_label, category_label,
               transaction_type, game_type, session, number_value, is_debit, amount,
               balance_before, balance_after
             ) VALUES ($1, $2, $3, $4, $5, 'DEBIT', 'BID', $6, $7, $8, TRUE, $9, $10, $11)
             RETURNING *`,
            [
              txnId,
              userId,
              `Bid (${market.market_name})`,
              txnId,
              stamp,
              gameTypeLabel,
              String(sessionLabel || "OPEN").toUpperCase(),
              numberVal,
              amt,
              before,
              after
            ]
          );
          insertedPassbook.push(mapPassbookRow(pRows[0]));
        }

        await client.query(
          `UPDATE users SET wallet_balance = $2, last_active_at = NOW(), updated_at = NOW() WHERE id = $1`,
          [userId, runningBalance]
        );
        await client.query("COMMIT");
        return {
          walletBalance: runningBalance,
          bids: insertedBids,
          passbookEntries: insertedPassbook
        };
      } catch (err) {
        await client.query("ROLLBACK");
        throw err;
      } finally {
        client.release();
      }
    },

    async findDepositByReference(userId, referenceCode) {
      const ref = String(referenceCode ?? "").trim();
      if (!ref) return null;
      const { rows } = await pool.query(
        `SELECT id, status FROM deposits
         WHERE user_id = $1 AND UPPER(COALESCE(reference_code, '')) = UPPER($2)
         ORDER BY created_at DESC LIMIT 1`,
        [userId, ref]
      );
      return rows[0] ?? null;
    },

    async hasPendingWithdrawal(userId) {
      const { rows } = await pool.query(
        `SELECT 1 FROM withdrawals WHERE user_id = $1 AND UPPER(status) = 'PENDING' LIMIT 1`,
        [userId]
      );
      return rows.length > 0;
    },

    async createMemberDeposit(userId, { amount, method, referenceCode = "", proofNote = "" }) {
      const id = generateId("DEP");
      const stamp = formatTimestampLabel(new Date());
      const { rows } = await pool.query(
        `INSERT INTO deposits (id, user_id, method, amount, status, reference_code, utr, proof_note, timestamp_label)
         VALUES ($1, $2, $3, $4, 'PENDING', $5, $5, $6, $7)
         RETURNING *`,
        [id, userId, method, amount, referenceCode, proofNote, stamp]
      );
      return mapDepositRow(rows[0]);
    },

    async createMemberWithdrawal(userId, { amount, method, destination }) {
      const client = await pool.connect();
      try {
        await client.query("BEGIN");
        const { rows: userRows } = await client.query(
          `SELECT * FROM users WHERE id = $1 FOR UPDATE`,
          [userId]
        );
        const user = userRows[0];
        if (!user) {
          const err = new Error("Member account not found.");
          err.statusCode = 404;
          throw err;
        }
        const { rows: pendingRows } = await client.query(
          `SELECT 1 FROM withdrawals WHERE user_id = $1 AND UPPER(status) = 'PENDING' LIMIT 1`,
          [userId]
        );
        const guard = memberWithdrawGuard({ amount, hasPendingWithdrawal: pendingRows.length > 0 });
        if (guard) {
          const err = new Error(guard.message);
          err.statusCode = guard.status;
          throw err;
        }
        const before = Number(user.wallet_balance ?? 0);
        if (amount > before) {
          const err = new Error("Insufficient wallet balance for withdrawal.");
          err.statusCode = 400;
          throw err;
        }
        const after = before - amount;
        const wdrId = generateId("WDR");
        const txnId = generateId("TXN");
        const stamp = formatTimestampLabel(new Date());
        const payoutSnapshot =
          method.toUpperCase() === "UPI"
            ? `UPI: ${destination || user.upi_id_or_phone} (${user.account_holder_name || user.full_name})`
            : `Bank: ${user.bank_name || "Bank"} | A/C: ${destination || user.bank_account_number} | IFSC: ${user.ifsc_code} | Holder: ${user.account_holder_name || user.full_name}`;

        await client.query(
          `UPDATE users SET wallet_balance = $2, updated_at = NOW() WHERE id = $1`,
          [userId, after]
        );
        const { rows: wRows } = await client.query(
          `INSERT INTO withdrawals (id, user_id, method, destination, payout_details, amount, status, timestamp_label)
           VALUES ($1, $2, $3, $4, $5, $6, 'PENDING', $7)
           RETURNING *`,
          [wdrId, userId, method, destination, payoutSnapshot, amount, stamp]
        );
        const { rows: pRows } = await client.query(
          `INSERT INTO passbook_entries (
             id, user_id, title, reference_code, date_time_label, category_label,
             transaction_type, game_type, session, number_value, is_debit, amount,
             balance_before, balance_after
           ) VALUES ($1, $2, 'Withdrawal Request', $3, $4, 'DEBIT', 'WITHDRAWAL', $5, 'WALLET', $6, TRUE, $7, $8, $9)
           RETURNING *`,
          [txnId, userId, txnId, stamp, method, wdrId, amount, before, after]
        );
        await client.query("COMMIT");
        return {
          walletBalance: after,
          withdrawal: mapWithdrawalRow(wRows[0]),
          passbookEntry: mapPassbookRow(pRows[0])
        };
      } catch (err) {
        await client.query("ROLLBACK");
        throw err;
      } finally {
        client.release();
      }
    },

    async adminGetSummary() {
      const [userAgg, depAgg, wdrAgg, bidAgg, mktAgg, tktAgg] = await Promise.all([
        pool.query(`
          SELECT
            COUNT(*)::int AS total_users,
            COALESCE(SUM(CASE WHEN status = 'Active' THEN 1 ELSE 0 END), 0)::int AS active_users,
            COALESCE(SUM(wallet_balance), 0)::numeric(14,2) AS total_wallet
          FROM users
        `),
        pool.query(`
          SELECT
            COALESCE(SUM(CASE WHEN status = 'PENDING' THEN 1 ELSE 0 END), 0)::int AS pending_cnt,
            COALESCE(COALESCE(SUM(CASE WHEN status = 'PENDING' THEN amount ELSE 0 END), 0), 0)::numeric(14,2) AS pending_amt
          FROM deposits
        `),
        pool.query(`
          SELECT
            COALESCE(SUM(CASE WHEN status = 'PENDING' THEN 1 ELSE 0 END), 0)::int AS pending_cnt,
            COALESCE(COALESCE(SUM(CASE WHEN status = 'PENDING' THEN amount ELSE 0 END), 0), 0)::numeric(14,2) AS pending_amt
          FROM withdrawals
        `),
        pool.query(`
          SELECT
            COALESCE(SUM(CASE WHEN created_at >= CURRENT_DATE THEN 1 ELSE 0 END), 0)::int AS today_cnt,
            COALESCE(COALESCE(SUM(CASE WHEN created_at >= CURRENT_DATE THEN amount ELSE 0 END), 0), 0)::numeric(14,2) AS today_amt
          FROM bids
        `),
        pool.query(`
          SELECT
            COUNT(*)::int AS total_markets,
            COALESCE(SUM(CASE WHEN is_open = TRUE AND COALESCE(status_mode, 'RUNNING_NOW') NOT IN ('PAUSED', 'CLOSED_FOR_TODAY') THEN 1 ELSE 0 END), 0)::int AS live_markets
          FROM markets
        `),
        pool.query(`
          SELECT COALESCE(SUM(CASE WHEN status <> 'RESOLVED' THEN 1 ELSE 0 END), 0)::int AS open_tickets
          FROM support_tickets
        `)
      ]);

      return {
        totalUsers: Number(userAgg.rows[0]?.total_users ?? 0),
        activeUsers: Number(userAgg.rows[0]?.active_users ?? 0),
        totalWalletBalance: Number(userAgg.rows[0]?.total_wallet ?? 0),
        pendingDepositsCount: Number(depAgg.rows[0]?.pending_cnt ?? 0),
        pendingDepositsAmount: Number(depAgg.rows[0]?.pending_amt ?? 0),
        pendingWithdrawalsCount: Number(wdrAgg.rows[0]?.pending_cnt ?? 0),
        pendingWithdrawalsAmount: Number(wdrAgg.rows[0]?.pending_amt ?? 0),
        todayBidsCount: Number(bidAgg.rows[0]?.today_cnt ?? 0),
        todayBidsAmount: Number(bidAgg.rows[0]?.today_amt ?? 0),
        liveMarketsCount: Number(mktAgg.rows[0]?.live_markets ?? 0),
        totalMarketsCount: Number(mktAgg.rows[0]?.total_markets ?? 0),
        openSupportTicketsCount: Number(tktAgg.rows[0]?.open_tickets ?? 0)
      };
    },

    async adminListUsersDetailed(search = "", statusFilter = "") {
      const q = `%${String(search ?? "").trim()}%`;
      const st = String(statusFilter ?? "").trim();
      const { rows } = await pool.query(
        `SELECT
           u.id, u.member_id, u.full_name, u.email, u.phone, u.tier, u.status,
           u.wallet_balance, u.referral_code, u.blocked_reason, u.last_active_at, u.created_at,
           COALESCE(b.bid_cnt, 0)::int AS total_bids_count,
           COALESCE(b.bid_amt, 0)::numeric(14,2) AS total_bid_amount,
           COALESCE((SELECT SUM(payout_amount) FROM bids WHERE user_id = u.id), 0)::numeric(14,2) AS total_win_amount,
           COALESCE((SELECT SUM(amount) FROM withdrawals WHERE user_id = u.id AND status IN ('APPROVED','COMPLETED')), 0)::numeric(14,2) AS total_withdraw
         FROM users u
         LEFT JOIN (
           SELECT user_id, COUNT(*) AS bid_cnt, SUM(amount) AS bid_amt
           FROM bids
           GROUP BY user_id
         ) b ON b.user_id = u.id
         WHERE ($1 = '%%' OR u.full_name LIKE $1 OR u.phone LIKE $1 OR u.member_id LIKE $1 OR COALESCE(u.email, '') LIKE $1)
           AND ($2 = '' OR LOWER(u.status) = LOWER($2))
         ORDER BY u.created_at DESC
         LIMIT 250`,
        [q, st]
      );
      return rows.map((u) => ({
        id: u.id,
        memberId: u.member_id,
        fullName: u.full_name,
        email: u.email ?? "",
        phone: u.phone,
        tier: u.tier,
        status: u.status,
        walletBalance: Number(u.wallet_balance ?? 0),
        totalBidsCount: Number(u.total_bids_count ?? 0),
        totalBidAmount: Number(u.total_bid_amount ?? 0),
        totalWinAmount: Number(u.total_win_amount ?? 0),
        totalWithdraw: Number(u.total_withdraw ?? 0),
        passwordMasked: "••••••••",
        referralCode: u.referral_code ?? "",
        blockedReason: u.blocked_reason ?? "",
        createdAt: u.created_at ? formatTimestampLabel(u.created_at) : "",
        lastActive: formatTimestampLabel(u.last_active_at)
      }));
    },

    async adminCreateMarket({ marketName, openTime, closeTime, statusMode = "RUNNING_NOW", playEnabled = true, isOpen = true, sortOrder = 99, marketType = "regular", gameStatus = "OPEN", saturdayOpen = true, sundayOpen = true, openResult = "---", closeResult = "---" }, actorName) {
      const client = await pool.connect();
      try {
        await client.query("BEGIN");
        const id = `mkt-${generateId("M").toLowerCase()}`;
        const { rows } = await client.query(
          `INSERT INTO markets (id, market_name, open_time, close_time, result_display, is_open, status_mode, play_enabled, sort_order, market_type, game_status, saturday_open, sunday_open, open_result, close_result)
           VALUES ($1, $2, $3, $4, '*** - ** - ***', $5, $6, $7, $8, $9, $10, $11, $12, $13, $14)
           RETURNING *`,
          [
            id,
            marketName.toUpperCase(),
            openTime,
            closeTime,
            Boolean(isOpen),
            statusMode,
            Boolean(playEnabled),
            Number(sortOrder),
            String(marketType || "regular").toLowerCase(),
            String(gameStatus || "OPEN").toUpperCase(),
            Boolean(saturdayOpen),
            Boolean(sundayOpen),
            String(openResult || "---"),
            String(closeResult || "---")
          ]
        );
        const today = recentChartDateLabel(0);
        await client.query(
          `INSERT INTO market_chart_rows (market_id, date_label, result_display, sort_order)
           VALUES ($1, $2, '*** - ** - ***', 0)
           ON CONFLICT (market_id, date_label) DO NOTHING`,
          [id, today]
        );
        const { rows: charts } = await client.query(
          `SELECT * FROM market_chart_rows WHERE market_id = $1 ORDER BY sort_order ASC, id ASC`,
          [id]
        );
        await client.query(
          `INSERT INTO admin_audit_logs (id, actor, action, target) VALUES ($1, $2, $3, $4)`,
          [generateId("AUD"), actorName, "Created Market", marketName.toUpperCase()]
        );
        await client.query("COMMIT");
        invalidateMarketsCache();
        return mapMarketRow(rows[0], charts);
      } catch (err) {
        await client.query("ROLLBACK");
        throw err;
      } finally {
        client.release();
      }
    },

    async adminReorderMarkets(orderedIds, actorName) {
      const client = await pool.connect();
      try {
        await client.query("BEGIN");
        for (let idx = 0; idx < orderedIds.length; idx++) {
          await client.query(
            `UPDATE markets SET sort_order = $2, updated_at = NOW() WHERE id = $1`,
            [orderedIds[idx], idx + 1]
          );
        }
        await client.query(
          `INSERT INTO admin_audit_logs (id, actor, action, target) VALUES ($1, $2, $3, $4)`,
          [generateId("AUD"), actorName, "Reordered Markets", `${orderedIds.length} markets`]
        );
        await client.query("COMMIT");
        invalidateMarketsCache();
        const [{ rows: markets }, { rows: charts }] = await Promise.all([
          pool.query(`SELECT * FROM markets ORDER BY sort_order ASC, id ASC`),
          pool.query(`SELECT * FROM market_chart_rows ORDER BY sort_order ASC, id ASC`)
        ]);
        const byMarket = new Map();
        for (const c of charts) {
          if (!byMarket.has(c.market_id)) byMarket.set(c.market_id, []);
          byMarket.get(c.market_id).push(c);
        }
        return markets.map((m) => mapMarketRow(m, byMarket.get(m.id) ?? []));
      } catch (err) {
        await client.query("ROLLBACK");
        throw err;
      } finally {
        client.release();
      }
    },

    async adminUpdateMarketCharts(marketId, rowsInput, actorName) {
      const client = await pool.connect();
      try {
        await client.query("BEGIN");
        const { rows: mRows } = await client.query(`SELECT * FROM markets WHERE id = $1 LIMIT 1`, [marketId]);
        if (mRows.length === 0) {
          await client.query("ROLLBACK");
          return null;
        }
        const market = mRows[0];
        await client.query(`DELETE FROM market_chart_rows WHERE market_id = $1`, [marketId]);
        for (let i = 0; i < rowsInput.length; i++) {
          const item = rowsInput[i];
          const dateLabel = String(item.dateLabel ?? "").trim();
          const resultDisplay = String(item.resultDisplay ?? "--- - -- - ---").trim();
          if (!dateLabel) continue;
          await client.query(
            `INSERT INTO market_chart_rows (market_id, date_label, result_display, sort_order)
             VALUES ($1, $2, $3, $4)
             ON CONFLICT (market_id, date_label) DO UPDATE SET result_display = EXCLUDED.result_display, sort_order = EXCLUDED.sort_order`,
            [marketId, dateLabel, resultDisplay, i]
          );
        }
        const { rows: chartRows } = await client.query(
          `SELECT * FROM market_chart_rows WHERE market_id = $1 ORDER BY sort_order ASC, id ASC`,
          [marketId]
        );
        await client.query(
          `INSERT INTO admin_audit_logs (id, actor, action, target) VALUES ($1, $2, $3, $4)`,
          [generateId("AUD"), actorName, `Updated Chart Rows (${chartRows.length})`, market.market_name]
        );
        await client.query("COMMIT");
        invalidateMarketsCache();
        return mapMarketRow(market, chartRows);
      } catch (err) {
        await client.query("ROLLBACK");
        throw err;
      } finally {
        client.release();
      }
    },

    async adminListBids({ market = "", date = "", user = "", status = "" }) {
      const mFilter = String(market ?? "").trim();
      const dFilter = String(date ?? "").trim();
      const uFilter = String(user ?? "").trim();
      const sFilter = String(status ?? "").trim();
      const { rows } = await pool.query(
        `SELECT b.*, u.member_id, u.full_name, u.phone
         FROM bids b
         JOIN users u ON u.id = b.user_id
         WHERE ($1 = '' OR UPPER(b.market_name) LIKE UPPER('%' || $1 || '%'))
           AND ($2 = '' OR b.date_label LIKE '%' || $2 || '%')
           AND ($3 = '' OR u.full_name LIKE '%' || $3 || '%' OR u.phone LIKE '%' || $3 || '%' OR u.member_id LIKE '%' || $3 || '%')
           AND ($4 = '' OR UPPER(b.status_label) = UPPER($4))
         ORDER BY b.created_at DESC
         LIMIT 250`,
        [mFilter, dFilter, uFilter, sFilter]
      );
      return rows.map(mapAdminBidRow);
    },

    async adminSettleBid(bidId, { outcome, payoutAmount }, actorName) {
      const client = await pool.connect();
      try {
        await client.query("BEGIN");
        const { rows: bidRows } = await client.query(`SELECT * FROM bids WHERE id = $1 FOR UPDATE`, [bidId]);
        if (bidRows.length === 0) {
          await client.query("ROLLBACK");
          return { notFound: true };
        }
        const bid = bidRows[0];
        if (bid.status_label !== "PLACED" && bid.status_label !== "PENDING") {
          await client.query("ROLLBACK");
          return { conflict: `Bid ${bidId} is already settled as ${bid.status_label}.` };
        }

        const { rows: userRows } = await client.query(`SELECT * FROM users WHERE id = $1 FOR UPDATE`, [bid.user_id]);
        const user = userRows[0];
        let creditAmount = 0;
        if (outcome === "WON") {
          creditAmount =
            payoutAmount !== undefined && payoutAmount !== null && Number(payoutAmount) >= 0
              ? Number(payoutAmount)
              : Number(bid.amount) * Number(bid.multiplier ?? 95);
        } else if (outcome === "REFUNDED") {
          creditAmount = Number(bid.amount);
        }

        if (creditAmount > 0 && user) {
          const before = Number(user.wallet_balance ?? 0);
          const after = before + creditAmount;
          const txnId = generateId("TXN");
          const stamp = formatTimestampLabel(new Date());
          const txType = outcome === "WON" ? "WIN" : "REFUND";
          await client.query(
            `UPDATE users SET wallet_balance = $2, updated_at = NOW() WHERE id = $1`,
            [user.id, after]
          );
          await client.query(
            `INSERT INTO passbook_entries (
               id, user_id, title, reference_code, date_time_label, category_label,
               transaction_type, game_type, session, number_value, is_debit, amount,
               balance_before, balance_after
             ) VALUES ($1, $2, $3, $4, $5, 'CREDIT', $6, $7, $8, $9, FALSE, $10, $11, $12)`,
            [
              txnId,
              user.id,
              outcome === "WON" ? `Win Payout (${bid.market_name})` : `Bid Refund (${bid.market_name})`,
              txnId,
              stamp,
              txType,
              bid.game_type,
              bid.session_label,
              bid.number_value,
              creditAmount,
              before,
              after
            ]
          );
        }

        const { rows: updated } = await client.query(
          `UPDATE bids
           SET status_label = $2, payout_amount = $3, settled_at = NOW(), settled_by = $4
           WHERE id = $1
           RETURNING *`,
          [bidId, outcome, creditAmount, actorName]
        );
        await client.query(
          `INSERT INTO admin_audit_logs (id, actor, action, target) VALUES ($1, $2, $3, $4)`,
          [generateId("AUD"), actorName, `Settled Bid -> ${outcome} (₹${creditAmount})`, bidId]
        );
        await client.query("COMMIT");
        return {
          bid: mapAdminBidRow({
            ...updated[0],
            member_id: user?.member_id,
            full_name: user?.full_name,
            phone: user?.phone
          })
        };
      } catch (err) {
        await client.query("ROLLBACK");
        throw err;
      } finally {
        client.release();
      }
    },

    async adminBulkSettleMarketBids(marketIdOrName, { openPanna, jodi, closePanna, session = "ALL" }, actorName) {
      const client = await pool.connect();
      try {
        await client.query("BEGIN");
        const { rows: mRows } = await client.query(
          `SELECT * FROM markets WHERE id = $1 OR UPPER(market_name) = UPPER($1) LIMIT 1`,
          [marketIdOrName]
        );
        if (mRows.length === 0) {
          await client.query("ROLLBACK");
          return null;
        }
        const market = mRows[0];
        const sessUpper = String(session || "ALL").toUpperCase();
        const { rows: pendingBids } = await client.query(
          `SELECT * FROM bids
           WHERE UPPER(market_name) = UPPER($1)
             AND status_label IN ('PLACED', 'PENDING')
           FOR UPDATE`,
          [market.market_name]
        );

        // OPEN settles open-side bets. CLOSE settles close-side bets and the
        // full-cycle bets (jodi, sangam) once both sides are declared.
        const allowedSides =
          sessUpper === "OPEN"
            ? ["OPEN"]
            : sessUpper === "CLOSE"
              ? ["CLOSE", "FULL"]
              : ["OPEN", "CLOSE", "FULL"];

        let wonCount = 0;
        let lostCount = 0;
        let skippedCount = 0;
        let totalPayout = 0;
        const stamp = formatTimestampLabel(new Date());

        for (const bid of pendingBids) {
          if (!allowedSides.includes(bidSide(bid.session_label))) continue;
          const decision = settleDecision({ bid, openPanna, jodi, closePanna });
          if (!decision.ready) {
            skippedCount += 1;
            continue;
          }
          const isWin = decision.win;
          if (isWin) {
            wonCount += 1;
            const payout = Number(bid.amount) * Number(bid.multiplier ?? 95);
            totalPayout += payout;
            const { rows: uRows } = await client.query(
              `SELECT * FROM users WHERE id = $1 FOR UPDATE`,
              [bid.user_id]
            );
            const user = uRows[0];
            if (user) {
              const before = Number(user.wallet_balance ?? 0);
              const after = before + payout;
              const txnId = generateId("TXN");
              await client.query(
                `UPDATE users SET wallet_balance = $2, updated_at = NOW() WHERE id = $1`,
                [user.id, after]
              );
              await client.query(
                `INSERT INTO passbook_entries (
                   id, user_id, title, reference_code, date_time_label, category_label,
                   transaction_type, game_type, session, number_value, is_debit, amount,
                   balance_before, balance_after
                 ) VALUES ($1, $2, $3, $4, $5, 'CREDIT', 'WIN', $6, $7, $8, FALSE, $9, $10, $11)`,
                [
                  txnId,
                  user.id,
                  `Win Payout (${market.market_name})`,
                  txnId,
                  stamp,
                  bid.game_type,
                  bid.session_label,
                  bid.number_value,
                  payout,
                  before,
                  after
                ]
              );
            }
            await client.query(
              `UPDATE bids SET status_label = 'WON', payout_amount = $2, settled_at = NOW(), settled_by = $3 WHERE id = $1`,
              [bid.id, payout, actorName]
            );
          } else {
            lostCount += 1;
            await client.query(
              `UPDATE bids SET status_label = 'LOST', payout_amount = 0, settled_at = NOW(), settled_by = $2 WHERE id = $1`,
              [bid.id, actorName]
            );
          }
        }

        await client.query(
          `INSERT INTO admin_audit_logs (id, actor, action, target) VALUES ($1, $2, $3, $4)`,
          [
            generateId("AUD"),
            actorName,
            `Bulk Settled Bids (${wonCount}W/${lostCount}L, ₹${totalPayout})`,
            market.market_name
          ]
        );
        await client.query("COMMIT");
        return {
          settledCount: wonCount + lostCount,
          wonCount,
          lostCount,
          skippedCount,
          totalPayout
        };
      } catch (err) {
        await client.query("ROLLBACK");
        throw err;
      } finally {
        client.release();
      }
    },

    async adminListDeposits({ status = "", search = "" }) {
      const st = String(status ?? "").trim();
      const q = `%${String(search ?? "").trim()}%`;
      const { rows } = await pool.query(
        `SELECT d.*, u.member_id, u.full_name, u.phone
         FROM deposits d
         JOIN users u ON u.id = d.user_id
         WHERE ($1 = '' OR UPPER(d.status) = UPPER($1))
           AND ($2 = '%%' OR u.full_name LIKE $2 OR u.phone LIKE $2 OR u.member_id LIKE $2 OR d.id LIKE $2 OR d.reference_code LIKE $2)
         ORDER BY CASE WHEN d.status = 'PENDING' THEN 0 ELSE 1 END, d.created_at DESC
         LIMIT 250`,
        [st, q]
      );
      return rows.map((r) => ({
        ...mapDepositRow(r),
        userId: r.user_id,
        memberId: r.member_id ?? "",
        userName: r.full_name ?? "Member",
        userPhone: r.phone ?? "",
        reviewedBy: r.reviewed_by ?? ""
      }));
    },

    async adminReviewDeposit(depositId, { action, adminNote = "", utr = "" }, actorName) {
      const client = await pool.connect();
      try {
        await client.query("BEGIN");
        const { rows: dRows } = await client.query(`SELECT * FROM deposits WHERE id = $1 FOR UPDATE`, [depositId]);
        if (dRows.length === 0) {
          await client.query("ROLLBACK");
          return { notFound: true };
        }
        const dep = dRows[0];
        if (dep.status !== "PENDING") {
          await client.query("ROLLBACK");
          return { conflict: `Deposit ${depositId} was already ${dep.status}.` };
        }

        const nextStatus = action === "APPROVE" ? "APPROVED" : "REJECTED";
        const { rows: uRows } = await client.query(`SELECT * FROM users WHERE id = $1 FOR UPDATE`, [dep.user_id]);
        const user = uRows[0];

        // The bank reference can be typed by the admin at approval time.
        const utrValue = String(utr ?? "").trim() || String(dep.utr ?? dep.reference_code ?? "").trim();
        let duplicateUtr = false;
        if (nextStatus === "APPROVED" && utrValue) {
          const { rows: dup } = await client.query(
            `SELECT 1 FROM deposits
             WHERE id <> $1 AND UPPER(COALESCE(utr, '')) = UPPER($2) AND UPPER(status) = 'APPROVED'
             LIMIT 1`,
            [depositId, utrValue]
          );
          duplicateUtr = dup.length > 0;
        }

        const guard = depositReviewGuard({ action: nextStatus, adminNote, deposit: dep, duplicateUtr });
        if (guard) {
          await client.query("ROLLBACK");
          return { invalid: guard };
        }
        if (nextStatus === "APPROVED" && isBlockedUser(user)) {
          await client.query("ROLLBACK");
          return { conflict: `User ${user.member_id ?? dep.user_id} is blocked. Deposit not credited.` };
        }

        if (nextStatus === "APPROVED" && user) {
          const before = Number(user.wallet_balance ?? 0);
          const amt = Number(dep.amount);
          const after = before + amt;
          const txnId = generateId("TXN");
          const stamp = formatTimestampLabel(new Date());
          await client.query(`UPDATE users SET wallet_balance = $2, updated_at = NOW() WHERE id = $1`, [user.id, after]);
          await client.query(
            `INSERT INTO passbook_entries (
               id, user_id, title, reference_code, date_time_label, category_label,
               transaction_type, game_type, session, number_value, is_debit, amount,
               balance_before, balance_after
             ) VALUES ($1, $2, $3, $4, $5, 'CREDIT', 'DEPOSIT', $6, 'WALLET', $7, FALSE, $8, $9, $10)`,
            [txnId, user.id, `Deposit Approved (${dep.method})`, dep.reference_code || txnId, stamp, dep.method, dep.id, amt, before, after]
          );
        }

        const { rows: updated } = await client.query(
          `UPDATE deposits
           SET status = $2, admin_note = $3, reviewed_by = $4, reviewed_at = NOW(),
               utr = COALESCE(NULLIF($5, ''), utr)
           WHERE id = $1
           RETURNING *`,
          [depositId, nextStatus, adminNote, actorName, utrValue]
        );
        await client.query(
          `INSERT INTO notifications (id, user_id, title, description, category, date_label, time_label)
           VALUES ($1, $2, $3, $4, 'ACCOUNT', $5, $6)`,
          [
            generateId("NTF"),
            dep.user_id,
            `Deposit ${nextStatus}`,
            nextStatus === "APPROVED"
              ? `Your deposit request ${dep.id} for ₹${Number(dep.amount)} has been approved and credited.`
              : `Your deposit request ${dep.id} for ₹${Number(dep.amount)} was rejected.${adminNote ? ` Note: ${adminNote}` : ""}`,
            formatTimestampLabel(new Date()).split(" • ")[0],
            formatTimeLabel(new Date())
          ]
        );
        await client.query(
          `INSERT INTO admin_audit_logs (id, actor, action, target) VALUES ($1, $2, $3, $4)`,
          [generateId("AUD"), actorName, `Deposit ${nextStatus} (₹${dep.amount})`, `${dep.id} (${user?.member_id ?? dep.user_id})`]
        );
        await client.query("COMMIT");
        return {
          deposit: {
            ...mapDepositRow(updated[0]),
            userId: dep.user_id,
            memberId: user?.member_id ?? "",
            userName: user?.full_name ?? "Member",
            userPhone: user?.phone ?? "",
            reviewedBy: actorName
          }
        };
      } catch (err) {
        await client.query("ROLLBACK");
        throw err;
      } finally {
        client.release();
      }
    },

    async adminListWithdrawals({ status = "", search = "" }) {
      const st = String(status ?? "").trim();
      const q = `%${String(search ?? "").trim()}%`;
      const { rows } = await pool.query(
        `SELECT w.*, u.member_id, u.full_name, u.phone,
                u.upi_id_or_phone, u.bank_name, u.bank_account_number, u.ifsc_code, u.account_holder_name
         FROM withdrawals w
         JOIN users u ON u.id = w.user_id
         WHERE ($1 = '' OR UPPER(w.status) = UPPER($1))
           AND ($2 = '%%' OR u.full_name LIKE $2 OR u.phone LIKE $2 OR u.member_id LIKE $2 OR w.id LIKE $2 OR w.destination LIKE $2)
         ORDER BY CASE WHEN w.status = 'PENDING' THEN 0 ELSE 1 END, w.created_at DESC
         LIMIT 250`,
        [st, q]
      );
      return rows.map((r) => {
        const fallbackPayout = r.payout_details
          ? r.payout_details
          : `UPI: ${r.upi_id_or_phone || "-"} | Bank: ${r.bank_name || "-"} ${r.bank_account_number || ""} ${r.ifsc_code || ""}`;
        return {
          ...mapWithdrawalRow(r),
          payoutDetails: fallbackPayout,
          userId: r.user_id,
          memberId: r.member_id ?? "",
          userName: r.full_name ?? "Member",
          userPhone: r.phone ?? "",
          reviewedBy: r.reviewed_by ?? ""
        };
      });
    },

    async adminReviewWithdrawal(withdrawalId, { action, adminNote = "", txnRef = "" }, actorName) {
      const client = await pool.connect();
      try {
        await client.query("BEGIN");
        const { rows: wRows } = await client.query(`SELECT * FROM withdrawals WHERE id = $1 FOR UPDATE`, [withdrawalId]);
        if (wRows.length === 0) {
          await client.query("ROLLBACK");
          return { notFound: true };
        }
        const wdr = wRows[0];
        if (wdr.status !== "PENDING") {
          await client.query("ROLLBACK");
          return { conflict: `Withdrawal ${withdrawalId} was already ${wdr.status}.` };
        }

        const nextStatus = action === "APPROVE" ? "APPROVED" : "REJECTED";
        const reference = String(txnRef ?? "").trim() || String(wdr.txn_ref ?? "").trim();
        const guard = withdrawalReviewGuard({ action: nextStatus, adminNote, txnRef: reference });
        if (guard) {
          await client.query("ROLLBACK");
          return { invalid: guard };
        }
        const { rows: uRows } = await client.query(`SELECT * FROM users WHERE id = $1 FOR UPDATE`, [wdr.user_id]);
        const user = uRows[0];

        if (nextStatus === "REJECTED" && user) {
          const before = Number(user.wallet_balance ?? 0);
          const amt = Number(wdr.amount);
          const after = before + amt;
          const txnId = generateId("TXN");
          const stamp = formatTimestampLabel(new Date());
          await client.query(`UPDATE users SET wallet_balance = $2, updated_at = NOW() WHERE id = $1`, [user.id, after]);
          await client.query(
            `INSERT INTO passbook_entries (
               id, user_id, title, reference_code, date_time_label, category_label,
               transaction_type, game_type, session, number_value, is_debit, amount,
               balance_before, balance_after
             ) VALUES ($1, $2, 'Withdrawal Rejected Refund', $3, $4, 'CREDIT', 'REFUND', $5, 'WALLET', $6, FALSE, $7, $8, $9)`,
            [txnId, user.id, txnId, stamp, wdr.method || "Payout", wdr.id, amt, before, after]
          );
        }

        const { rows: updated } = await client.query(
          `UPDATE withdrawals
           SET status = $2::varchar,
               admin_note = $3,
               reviewed_by = $4,
               reviewed_at = NOW(),
               txn_ref = COALESCE(NULLIF($5, ''), txn_ref),
               refunded_at = CASE WHEN $2::varchar = 'REJECTED'::varchar THEN NOW() ELSE refunded_at END
           WHERE id = $1
           RETURNING *`,
          [withdrawalId, nextStatus, adminNote, actorName, nextStatus === "APPROVED" ? reference : ""]
        );
        await client.query(
          `INSERT INTO notifications (id, user_id, title, description, category, date_label, time_label)
           VALUES ($1, $2, $3, $4, 'ACCOUNT', $5, $6)`,
          [
            generateId("NTF"),
            wdr.user_id,
            `Withdrawal ${nextStatus}`,
            nextStatus === "APPROVED"
              ? `Your withdrawal request ${wdr.id} for ₹${Number(wdr.amount)} has been approved for payout.`
              : `Your withdrawal request ${wdr.id} for ₹${Number(wdr.amount)} was rejected and refunded to your wallet.${adminNote ? ` Note: ${adminNote}` : ""}`,
            formatTimestampLabel(new Date()).split(" • ")[0],
            formatTimeLabel(new Date())
          ]
        );
        await client.query(
          `INSERT INTO admin_audit_logs (id, actor, action, target) VALUES ($1, $2, $3, $4)`,
          [generateId("AUD"), actorName, `Withdrawal ${nextStatus} (₹${wdr.amount})`, `${wdr.id} (${user?.member_id ?? wdr.user_id})`]
        );
        await client.query("COMMIT");
        return {
          withdrawal: {
            ...mapWithdrawalRow(updated[0]),
            userId: wdr.user_id,
            memberId: user?.member_id ?? "",
            userName: user?.full_name ?? "Member",
            userPhone: user?.phone ?? "",
            reviewedBy: actorName
          }
        };
      } catch (err) {
        await client.query("ROLLBACK");
        throw err;
      } finally {
        client.release();
      }
    },

    async adminAdjustUserWallet(userIdOrMemberId, { direction, amount, reason }, actorName) {
      const client = await pool.connect();
      try {
        await client.query("BEGIN");
        const { rows: uRows } = await client.query(
          `SELECT * FROM users WHERE id::text = $1 OR member_id = $1 FOR UPDATE`,
          [userIdOrMemberId]
        );
        if (uRows.length === 0) {
          await client.query("ROLLBACK");
          return { notFound: true };
        }
        const user = uRows[0];
        const before = Number(user.wallet_balance ?? 0);
        const isDebit = direction === "DEBIT";
        if (isDebit && amount > before) {
          await client.query("ROLLBACK");
          return { invalid: `Cannot debit ₹${amount}; current balance is ₹${before}.` };
        }
        const after = isDebit ? before - amount : before + amount;
        const txnId = generateId("TXN");
        const stamp = formatTimestampLabel(new Date());

        await client.query(
          `UPDATE users SET wallet_balance = $2, updated_at = NOW() WHERE id = $1`,
          [user.id, after]
        );
        const { rows: pRows } = await client.query(
          `INSERT INTO passbook_entries (
             id, user_id, title, reference_code, date_time_label, category_label,
             transaction_type, game_type, session, number_value, is_debit, amount,
             balance_before, balance_after
           ) VALUES ($1, $2, $3, $4, $5, $6, 'ADJUSTMENT', 'ADMIN', 'WALLET', $7, $8, $9, $10, $11)
           RETURNING *`,
          [
            txnId,
            user.id,
            `Admin Adjustment: ${reason}`,
            txnId,
            stamp,
            isDebit ? "DEBIT" : "CREDIT",
            actorName,
            isDebit,
            amount,
            before,
            after
          ]
        );
        await client.query(
          `INSERT INTO admin_audit_logs (id, actor, action, target) VALUES ($1, $2, $3, $4)`,
          [generateId("AUD"), actorName, `Wallet ${direction} ₹${amount} (${reason})`, user.member_id]
        );
        await client.query("COMMIT");
        return {
          walletBalance: after,
          passbookEntry: mapPassbookRow(pRows[0]),
          userId: user.id,
          memberId: user.member_id
        };
      } catch (err) {
        await client.query("ROLLBACK");
        throw err;
      } finally {
        client.release();
      }
    },

    async adminListPassbook({ type = "", search = "" }) {
      const tFilter = String(type ?? "").trim();
      const q = `%${String(search ?? "").trim()}%`;
      const { rows } = await pool.query(
        `SELECT p.*, u.member_id, u.full_name, u.phone
         FROM passbook_entries p
         JOIN users u ON u.id = p.user_id
         WHERE ($1 = '' OR UPPER(p.transaction_type) = UPPER($1))
           AND ($2 = '%%' OR u.full_name LIKE $2 OR u.member_id LIKE $2 OR u.phone LIKE $2 OR p.title LIKE $2 OR p.reference_code LIKE $2)
         ORDER BY p.created_at DESC
         LIMIT 300`,
        [tFilter, q]
      );
      return rows.map((r) => ({
        ...mapPassbookRow(r),
        userId: r.user_id,
        memberId: r.member_id ?? "",
        userName: r.full_name ?? "Member",
        userPhone: r.phone ?? ""
      }));
    },

    async adminListSupportTickets() {
      const { rows } = await pool.query(
        `SELECT t.*, u.member_id, u.full_name, u.phone
         FROM support_tickets t
         JOIN users u ON u.id = t.user_id
         ORDER BY CASE WHEN t.status <> 'RESOLVED' THEN 0 ELSE 1 END, t.created_at DESC
         LIMIT 200`
      );
      return rows.map((r) => ({
        id: r.id,
        userId: r.user_id,
        memberId: r.member_id ?? "",
        userName: r.full_name ?? "Member",
        userPhone: r.phone ?? "",
        subject: r.subject,
        category: r.category,
        priority: r.priority,
        message: r.message,
        status: r.status,
        adminReply: r.admin_reply ?? "",
        createdAt: formatTimestampLabel(r.created_at)
      }));
    },

    async adminUpdateSupportTicket(ticketId, { status, adminReply }, actorName) {
      const client = await pool.connect();
      try {
        await client.query("BEGIN");
        const { rows: existingRows } = await client.query(`SELECT * FROM support_tickets WHERE id = $1 LIMIT 1`, [ticketId]);
        if (existingRows.length === 0) {
          await client.query("ROLLBACK");
          return null;
        }
        const cur = existingRows[0];
        const nextStatus = status ?? cur.status;
        const nextReply = adminReply !== undefined ? adminReply : cur.admin_reply;
        const { rows } = await client.query(
          `UPDATE support_tickets
           SET status = $2, admin_reply = $3, updated_at = NOW()
           WHERE id = $1
           RETURNING *`,
          [ticketId, nextStatus, nextReply]
        );
        const { rows: uRows } = await client.query(`SELECT member_id, full_name, phone FROM users WHERE id = $1 LIMIT 1`, [cur.user_id]);
        await client.query(
          `INSERT INTO admin_audit_logs (id, actor, action, target) VALUES ($1, $2, $3, $4)`,
          [generateId("AUD"), actorName, `Updated Support Ticket -> ${nextStatus}`, ticketId]
        );
        await client.query("COMMIT");
        const r = rows[0];
        return {
          id: r.id,
          userId: r.user_id,
          memberId: uRows[0]?.member_id ?? "",
          userName: uRows[0]?.full_name ?? "Member",
          userPhone: uRows[0]?.phone ?? "",
          subject: r.subject,
          category: r.category,
          priority: r.priority,
          message: r.message,
          status: r.status,
          adminReply: r.admin_reply ?? "",
          createdAt: formatTimestampLabel(r.created_at)
        };
      } catch (err) {
        await client.query("ROLLBACK");
        throw err;
      } finally {
        client.release();
      }
    },

    async adminUpdateAnnouncement(announcementId, { isPinned, title, summary, badge }, actorName) {
      const client = await pool.connect();
      try {
        await client.query("BEGIN");
        const { rows: existing } = await client.query(`SELECT * FROM announcements WHERE id = $1 LIMIT 1`, [announcementId]);
        if (existing.length === 0) {
          await client.query("ROLLBACK");
          return null;
        }
        const cur = existing[0];
        const nextTitle = title !== undefined ? title : cur.title;
        const nextSummary = summary !== undefined ? summary : cur.summary;
        const nextBadge = badge !== undefined ? badge : cur.badge;
        const nextPinned = isPinned !== undefined ? Boolean(isPinned) : cur.is_pinned;
        const { rows } = await client.query(
          `UPDATE announcements
           SET title = $2, summary = $3, full_content = $3, badge = $4, is_pinned = $5
           WHERE id = $1
           RETURNING *`,
          [announcementId, nextTitle, nextSummary, nextBadge, nextPinned]
        );
        await client.query(
          `INSERT INTO admin_audit_logs (id, actor, action, target) VALUES ($1, $2, $3, $4)`,
          [generateId("AUD"), actorName, `${nextPinned ? "Pinned" : "Updated"} Announcement`, nextTitle]
        );
        await client.query("COMMIT");
        invalidateAnnouncementsCache();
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
      } catch (err) {
        await client.query("ROLLBACK");
        throw err;
      } finally {
        client.release();
      }
    },

    async adminDeleteAnnouncement(announcementId, actorName) {
      const { rows } = await pool.query(
        `DELETE FROM announcements WHERE id = $1 RETURNING id, title`,
        [announcementId]
      );
      if (rows.length === 0) return false;
      await pool.query(
        `INSERT INTO admin_audit_logs (id, actor, action, target) VALUES ($1, $2, 'Deleted Announcement', $3)`,
        [generateId("AUD"), actorName, rows[0].title]
      );
      invalidateAnnouncementsCache();
      return true;
    },

    async adminGetReferralsOverview() {
      const cfg = await this.getAppConfig();
      const { rows } = await pool.query(`
        SELECT
          UPPER(u.referral_code) AS referrer_code,
          COALESCE(ref.full_name, 'Promo / External Code') AS referrer_name,
          COALESCE(ref.member_id, UPPER(u.referral_code)) AS referrer_member_id,
          COUNT(*)::int AS referred_count,
          MAX(u.created_at) AS latest_joined_at
        FROM users u
        LEFT JOIN users ref ON UPPER(ref.member_id) = UPPER(u.referral_code)
        WHERE COALESCE(u.referral_code, '') <> ''
        GROUP BY UPPER(u.referral_code), ref.full_name, ref.member_id
        ORDER BY referred_count DESC, latest_joined_at DESC
        LIMIT 100
      `);
      const totalReferredUsers = rows.reduce((s, r) => s + Number(r.referred_count ?? 0), 0);
      return {
        referralEnabled: cfg.referralEnabled,
        referralBonusAmount: cfg.referralBonusAmount,
        referralBannerText: cfg.referralBannerText,
        totalReferredUsers,
        activeReferrersCount: rows.length,
        entries: rows.map((r) => ({
          referrerCode: r.referrer_code,
          referrerName: r.referrer_name,
          referrerMemberId: r.referrer_member_id,
          referredCount: Number(r.referred_count ?? 0),
          latestJoinedAt: r.latest_joined_at ? formatTimestampLabel(r.latest_joined_at) : ""
        }))
      };
    }
  };
}
