import { Router } from "express";
import bcrypt from "bcryptjs";
import { db, getSettings, newId, now } from "../db.js";
import {
  clearUserSessions,
  createUserSession,
  currentUser,
  requireUser,
  userPublic,
} from "../auth.js";
import { HttpError, asInt, bad, today } from "../http.js";
import { saveDeviceToken } from "../fcm.js";
import { cutoffOf, istClock, marketState } from "../marketTime.js";
import { bidJson, marketJson, transactionJson } from "../serialize.js";

export const appRouter = Router();

const findByPhone = (phone) => db.prepare("SELECT * FROM users WHERE phone = ?").get(phone);

appRouter.post("/auth/login", (req, res) => {
  const phone = String(req.body?.phone ?? "").trim();
  const password = String(req.body?.password ?? "");
  if (!phone || !password) throw bad("Enter your phone number and password.");
  const user = findByPhone(phone);
  if (!user || !bcrypt.compareSync(password, user.password_hash)) {
    throw new HttpError(401, "Invalid phone number or password.");
  }
  if (user.disabled) throw new HttpError(403, user.block_reason || "Your account is blocked.");
  const tokens = createUserSession(res, user.id);
  const payload = userPublic(user);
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
  const tokens = createUserSession(res, user.id);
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
  if (findByPhone(phone)) throw bad("This phone number is already registered.");
  const settings = getSettings();
  const id = newId();
  const referralCode = `RC${phone.slice(-4)}${Math.floor(Math.random() * 90 + 10)}`;
  const referrer = req.body?.referralCode
    ? db.prepare("SELECT * FROM users WHERE referral_code = ?").get(String(req.body.referralCode).trim())
    : null;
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
    credit(referrer.id, settings.referralBonusPaise, "bonus", "Referral bonus", "referral");
  }
  const user = db.prepare("SELECT * FROM users WHERE id = ?").get(id);
  const tokens = createUserSession(res, id);
  const payload = userPublic(user);
  res.status(201).json({ ...payload, user: payload, ...tokens, requiresOtp: false });
});

appRouter.get("/me", requireUser, (req, res) => {
  // userPublic adds the rupee "balance" field the app reads.
  res.json({ ...userPublic(req.user), stats: userStats(req.user._id) });
});

// Profile edit from the app. The old PHP path (session.php) is gone.
const updateMe = (req, res) => {
  const name = String(req.body?.name ?? req.body?.fullName ?? "").trim();
  const email = String(req.body?.email ?? "").trim();
  const phone = String(req.body?.phone ?? "")
    .replace(/\D/g, "")
    .slice(-10);
  if (name) db.prepare("UPDATE users SET name = ? WHERE id = ?").run(name, req.user._id);
  if (email) db.prepare("UPDATE users SET email = ? WHERE id = ?").run(email, req.user._id);
  if (phone.length === 10) {
    const clash = db
      .prepare("SELECT id FROM users WHERE phone = ? AND id != ?")
      .get(phone, req.user._id);
    if (clash) throw bad("This phone number is already used by another account.");
    db.prepare("UPDATE users SET phone = ? WHERE id = ?").run(phone, req.user._id);
  }
  const updated = db.prepare("SELECT * FROM users WHERE id = ?").get(req.user._id);
  res.json({ ...userPublic(updated), stats: userStats(updated.id) });
};

appRouter.patch("/me", requireUser, updateMe);
appRouter.put("/me", requireUser, updateMe);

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
  if (!text || /(am|pm)/i.test(text)) return text;
  const match = /^(\d{1,2}):(\d{2})$/.exec(text);
  if (!match) return text;
  const hour24 = Number(match[1]);
  const suffix = hour24 < 12 ? "AM" : "PM";
  const hour12 = hour24 % 12 === 0 ? 12 : hour24 % 12;
  return `${hour12}:${match[2]} ${suffix}`;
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
        const closeCutoff = cutoffOf(row, "close");
        state.close = closeCutoff !== null && clock.minutes < closeCutoff;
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

appRouter.get("/bids", requireUser, (req, res) => {
  const rows = db
    .prepare("SELECT * FROM bids WHERE user_id = ? ORDER BY created_at DESC LIMIT 200")
    .all(req.user._id);
  res.json(rows.map(bidJson));
});

appRouter.post("/bids", requireUser, (req, res) => {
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
      const closeCutoff = cutoffOf(market, "close");
      state.close = closeCutoff !== null && clock.minutes < closeCutoff;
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
  if (session === "open" && !state.open) {
    throw bad("Open bids are closed. Close bids are running now.");
  }
  if (session === "close" && !state.close) {
    throw bad("Close bids are not open yet.");
  }
  if (date !== clock.date) throw bad("Bids can be placed only for today.");
  const list = Array.isArray(body.bids) ? body.bids : [body];
  if (list.length === 0) throw bad("Add at least one bid.");
  const rateCard = JSON.parse(market.rate_card);
  const clean = [];
  const slipId = newId();
  for (const item of list) {
    const game = normaliseGame(item?.game ?? item?.gameType ?? item?.type);
    const number = String(item?.number ?? item?.numberValue ?? item?.value ?? "").trim();
    // amountPaise is in paise; amount (app) is in rupees.
    const amountPaise =
      item?.amountPaise !== undefined && item?.amountPaise !== null
        ? asInt(item.amountPaise)
        : Math.round(Number(item?.amount ?? 0) * 100);
    if (!game) throw bad("Choose a valid game type.");
    if (!number) throw bad("Enter the number for each bid.");
    if (amountPaise < market.min_paise) {
      throw bad(`Minimum bid is ₹${(market.min_paise / 100).toFixed(0)}.`);
    }
    if (amountPaise > market.max_paise) {
      throw bad(`Maximum bid is ₹${(market.max_paise / 100).toFixed(0)}.`);
    }
    const rate = rateCard[game] ?? { numerator: 1, denominator: 1 };
    clean.push({ game, number, amountPaise, rate });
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
        session,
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
      .map(transactionJson),
  });
});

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
  const rows = db
    .prepare("SELECT * FROM transactions WHERE user_id = ? ORDER BY created_at DESC LIMIT 200")
    .all(req.user._id);
  res.json(rows.map(transactionJson));
});

appRouter.get("/transactions", requireUser, (req, res) => {
  const rows = db
    .prepare("SELECT * FROM transactions WHERE user_id = ? ORDER BY created_at DESC LIMIT 200")
    .all(req.user._id);
  res.json({ rows: rows.map(transactionJson), total: rows.length });
});

appRouter.get("/deposits", requireUser, (req, res) => {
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
});

appRouter.post("/deposits", requireUser, (req, res) => {
  const settings = getSettings();
  // The app sends amount in rupees; amountPaise stays in paise.
  const amountPaise = asInt(
    req.body?.amountPaise ?? Math.round(Number(req.body?.amount ?? 0) * 100),
  );
  if (amountPaise < settings.minDepositPaise) {
    throw bad(`Minimum deposit is ₹${(settings.minDepositPaise / 100).toFixed(0)}.`);
  }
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

appRouter.post("/withdrawals", requireUser, (req, res) => {
  const settings = getSettings();
  if (!settings.withdrawEnabled) throw bad("Withdrawals are paused right now.");
  const amountPaise = asInt(
    req.body?.amountPaise ?? Math.round(Number(req.body?.amount ?? 0) * 100),
  );
  if (amountPaise < settings.minWithdrawalPaise) {
    throw bad(`Minimum withdrawal is ₹${(settings.minWithdrawalPaise / 100).toFixed(0)}.`);
  }
  if (amountPaise > settings.maxWithdrawalPaise) {
    throw bad(`Maximum withdrawal is ₹${(settings.maxWithdrawalPaise / 100).toFixed(0)}.`);
  }
  const user = db.prepare("SELECT * FROM users WHERE id = ?").get(req.user._id);
  if (user.balance_paise < amountPaise) throw bad("Wallet balance is too low.");
  const pending = db
    .prepare("SELECT COALESCE(SUM(amount_paise),0) AS n FROM withdrawals WHERE user_id = ? AND status = 'pending'")
    .get(user.id).n;
  if (pending > 0) throw bad("You already have a pending withdrawal request.");
  const method = req.body?.method === "bank" ? "bank" : "upi";
  const details = req.body?.paymentDetails ?? req.body?.details ?? JSON.parse(user.bank_details || "{}");
  const id = newId();
  db.prepare(
    `INSERT INTO withdrawals (id, user_id, amount_paise, method, payment_details, status, created_at)
     VALUES (?, ?, ?, ?, ?, 'pending', ?)`,
  ).run(id, user.id, amountPaise, method, JSON.stringify(details ?? {}), now());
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
    timestamp: now(),
  };
  res.status(201).json({
    ...withdrawal,
    walletBalance: user.balance_paise / 100,
    withdrawal,
    // No money moves until an admin approves, so the entry is a placeholder.
    passbookEntry: {
      id,
      title: "Withdrawal request",
      referenceCode: id,
      dateTimeLabel: withdrawal.timestamp,
      categoryLabel: "withdrawal",
      transactionType: "withdrawal",
      gameType: "",
      session: "",
      numberValue: "",
      isDebit: true,
      amount: amountPaise / 100,
      balanceBefore: user.balance_paise / 100,
      balanceAfter: user.balance_paise / 100,
    },
  });
});

appRouter.put("/session/payout-details", requireUser, (req, res) => {
  const details = req.body ?? {};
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

appRouter.get("/notifications", requireUser, (req, res) => {
  const rows = db
    .prepare("SELECT * FROM notifications WHERE user_id IS NULL OR user_id = ? ORDER BY created_at DESC LIMIT 100")
    .all(req.user._id);
  res.json(
    rows.map((row) => ({
      // Shapes used by the Android app (NotificationDto).
      id: row.id,
      title: row.title,
      description: row.body,
      category: "ANNOUNCEMENT",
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

appRouter.get("/support/chat/threads", requireUser, (_req, res) => {
  res.json([]);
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
  db.prepare("UPDATE notifications SET read = 1 WHERE id = ?").run(req.params.id);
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
      phone: row.phone,
      disabled: Boolean(row.disabled),
      createdAt: row.created_at,
    })),
  });
});

export function credit(userId, amountPaise, kind, particulars, referenceId = "") {
  const user = db.prepare("SELECT * FROM users WHERE id = ?").get(userId);
  const before = user.balance_paise;
  const after = before + amountPaise;
  db.prepare("UPDATE users SET balance_paise = ? WHERE id = ?").run(after, userId);
  db.prepare(
    `INSERT INTO transactions (id, user_id, amount_paise, previous_balance_paise, balance_after_paise,
      kind, direction, reference_id, particulars, created_at) VALUES (?, ?, ?, ?, ?, ?, 'credit', ?, ?, ?)`,
  ).run(newId(), userId, amountPaise, before, after, kind, referenceId, particulars, now());
  return after;
}

export function debit(userId, amountPaise, kind, particulars, referenceId = "") {
  const user = db.prepare("SELECT * FROM users WHERE id = ?").get(userId);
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
