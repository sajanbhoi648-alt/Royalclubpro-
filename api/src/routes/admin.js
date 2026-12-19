import { Router } from "express";
import bcrypt from "bcryptjs";
import crypto from "node:crypto";
import fs from "node:fs";
import path from "node:path";
import { db, defaultRateCard, getSettings, newId, now, saveSettings } from "../db.js";
import {
  adminPermissions,
  adminPublic,
  checkPassword,
  clearAdminSessions,
  clearUserSessions,
  createAdminSession,
  currentAdmin,
  requireAdmin,
  requireAnyPermission,
  requirePermission,
  userPublic,
} from "../auth.js";
import { HttpError, asInt, bad, today } from "../http.js";
import { canonicalPanna, splitSangam } from "../panna.js";
import {
  appReleaseJson,
  bannerJson,
  bidJson,
  depositJson,
  faqJson,
  marketJson,
  resultJson,
  transactionJson,
  withdrawalRequestJson,
} from "../serialize.js";
import {
  chatMessagesFor,
  chatStamp,
  chatThreadJson,
  credit,
  debit,
  insertSupportChatMessage,
  reconcilePay0Deposits,
} from "./app.js";
import { idempotent } from "../idempotency.js";
import { isConfigured as pushConfigured, pushStatus, sendPush } from "../fcm.js";
import { parseTranslations, translateAll, translateFaq } from "../translate.js";
import { clientIp, consume, enforceLimit, resetLimit } from "../rateLimit.js";
import {
  MAX_BID_PAISE,
  MAX_DEPOSIT_PAISE,
  MAX_WALLET_ADJUST_PAISE,
  MAX_WITHDRAWAL_PAISE,
  MIN_MARKET_BID_PAISE,
  inr,
} from "../amounts.js";

export const adminRouter = Router();

const pageSizeOf = (value) => Math.min(Math.max(asInt(value, 25), 1), 200);

adminRouter.post("/admin/login", (req, res) => {
  const email = String(req.body?.email ?? "").trim().toLowerCase();
  const password = String(req.body?.password ?? "");
  if (!email || !password) throw bad("Enter email and password.");
  if (!/^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(email)) throw bad("Invalid email address");
  const ip = clientIp(req);
  const failKey = `admin-login-email:${email}:${ip}`;
  const admin = db.prepare("SELECT * FROM admins WHERE email = ?").get(email);
  // The correct password always works, so nobody can lock the admin out.
  if (!admin || !checkPassword(password, admin.password_hash)) {
    const ipAttempt = consume(`admin-login-ip:${ip}`, 10, 15 * 60 * 1000);
    if (!ipAttempt.allowed) {
      const minutes = Math.max(1, Math.ceil(ipAttempt.retryAfterSec / 60));
      throw new HttpError(429, `Too many admin login attempts. Try again in ${minutes} minute(s).`);
    }
    const attempt = consume(failKey, 5, 15 * 60 * 1000);
    if (!attempt.allowed) {
      const minutes = Math.max(1, Math.ceil(attempt.retryAfterSec / 60));
      throw new HttpError(429, `Too many admin login attempts. Try again in ${minutes} minute(s).`);
    }
    throw new HttpError(401, "Invalid credentials.");
  }
  if (admin.disabled) throw new HttpError(403, "This admin account is disabled.");
  resetLimit(failKey);
  createAdminSession(res, admin.id);
  const publicAdmin = adminPublic(admin);
  res.json({ email: publicAdmin.email, permissions: publicAdmin.permissions });
});

adminRouter.post("/admin/logout", (req, res) => {
  const admin = currentAdmin(req);
  clearAdminSessions(res, admin?._id);
  res.status(204).end();
});

adminRouter.get("/admin/session", requireAdmin, (req, res) => {
  res.json({ email: req.admin.email, permissions: req.admin.permissions });
});

adminRouter.post("/admin/password", requireAdmin, (req, res) => {
  const current = String(req.body?.currentPassword ?? "");
  const next = String(req.body?.newPassword ?? "");
  if (next.length < 8) throw bad("New password must be at least 8 characters.");
  const row = db.prepare("SELECT * FROM admins WHERE id = ?").get(req.admin._id);
  if (!checkPassword(current, row.password_hash)) throw bad("Current password is incorrect.");
  db.prepare("UPDATE admins SET password_hash = ? WHERE id = ?").run(bcrypt.hashSync(next, 10), row.id);
  clearAdminSessions(res, row.id);
  res.status(204).end();
});

/* ---------------------------------------------------------------- markets */

adminRouter.get("/admin/markets", requireAdmin, requireAnyPermission("markets", "results"), (_req, res) => {
  const rows = db.prepare("SELECT * FROM markets ORDER BY sort_order, name").all();
  res.json(rows.map(marketJson));
});

adminRouter.post("/admin/markets", requireAdmin, requirePermission("markets"), (req, res) => {
  const body = req.body ?? {};
  const name = String(body.name ?? "").trim();
  const slug = String(body.slug ?? "").trim().toLowerCase().replace(/[^a-z0-9-]+/g, "-");
  if (!name) throw bad("Enter a market name.");
  if (!slug) throw bad("Enter a market slug.");
  if (db.prepare("SELECT id FROM markets WHERE slug = ?").get(slug)) {
    throw bad("This slug is already used.");
  }
  const id = newId();
  db.prepare(
    `INSERT INTO markets (id, slug, name, open_time, close_time, open_bid_last_time, close_bid_last_time,
      active, saturday_open, sunday_open, rate_card, sort_order, created_at)
     VALUES (?, ?, ?, ?, ?, ?, ?, 1, ?, ?, ?, ?, ?)`,
  ).run(
    id,
    slug,
    name,
    String(body.openTime ?? "00:00").slice(0, 5),
    String(body.closeTime ?? "00:00").slice(0, 5),
    String(body.openBidLastTime ?? "").slice(0, 5) || null,
    String(body.closeBidLastTime ?? "").slice(0, 5) || null,
    body.saturdayOpen === false ? 0 : 1,
    body.sundayOpen === false ? 0 : 1,
    JSON.stringify(body.rateCard ?? defaultRateCard),
    asInt(body.sortOrder, db.prepare("SELECT COUNT(*) AS n FROM markets").get().n),
    now(),
  );
  res.status(201).json(marketJson(db.prepare("SELECT * FROM markets WHERE id = ?").get(id)));
});

adminRouter.patch("/admin/markets/reorder", requireAdmin, requirePermission("markets"), (req, res) => {
  const order = Array.isArray(req.body?.ids) ? req.body.ids : [];
  const update = db.prepare("UPDATE markets SET sort_order = ? WHERE id = ?");
  const run = db.transaction(() => order.forEach((id, index) => update.run(index, String(id))));
  run();
  res.status(204).end();
});

adminRouter.patch("/admin/markets/:id", requireAdmin, requirePermission("markets"), (req, res) => {
  const row = db.prepare("SELECT * FROM markets WHERE id = ?").get(req.params.id);
  if (!row) throw new HttpError(404, "Market not found.");
  const body = req.body ?? {};
  const minPaise = body.limits?.minPaise !== undefined ? asInt(body.limits.minPaise) : row.min_paise;
  const maxPaise = body.limits?.maxPaise !== undefined ? asInt(body.limits.maxPaise) : row.max_paise;
  if (minPaise < MIN_MARKET_BID_PAISE) {
    throw bad(`Minimum bid must be at least ${inr(MIN_MARKET_BID_PAISE)}.`);
  }
  if (maxPaise > MAX_BID_PAISE) {
    throw bad(`Maximum bid cannot be more than ${inr(MAX_BID_PAISE)}.`);
  }
  if (maxPaise < minPaise) throw bad("Maximum bid must be at least the minimum bid.");
  const fields = {
    name: body.name !== undefined ? String(body.name).trim() : row.name,
    slug: body.slug !== undefined ? String(body.slug).trim() : row.slug,
    open_time: body.openTime !== undefined ? String(body.openTime).slice(0, 5) : row.open_time,
    close_time: body.closeTime !== undefined ? String(body.closeTime).slice(0, 5) : row.close_time,
    open_bid_last_time:
      body.openBidLastTime !== undefined ? String(body.openBidLastTime).slice(0, 5) : row.open_bid_last_time,
    close_bid_last_time:
      body.closeBidLastTime !== undefined ? String(body.closeBidLastTime).slice(0, 5) : row.close_bid_last_time,
    active: body.active !== undefined ? (body.active ? 1 : 0) : row.active,
    saturday_open: body.saturdayOpen !== undefined ? (body.saturdayOpen ? 1 : 0) : row.saturday_open,
    sunday_open: body.sundayOpen !== undefined ? (body.sundayOpen ? 1 : 0) : row.sunday_open,
    jodi_chart_url: body.jodiChartUrl !== undefined ? String(body.jodiChartUrl) : row.jodi_chart_url,
    panna_chart_url: body.pannaChartUrl !== undefined ? String(body.pannaChartUrl) : row.panna_chart_url,
    rate_card:
      body.rateCard !== undefined ? JSON.stringify(body.rateCard) : row.rate_card,
    min_paise: minPaise,
    max_paise: maxPaise,
    sort_order: body.sortOrder !== undefined ? asInt(body.sortOrder) : row.sort_order,
  };
  db.prepare(
    `UPDATE markets SET name=?, slug=?, open_time=?, close_time=?, open_bid_last_time=?,
      close_bid_last_time=?, active=?, saturday_open=?, sunday_open=?, jodi_chart_url=?,
      panna_chart_url=?, rate_card=?, min_paise=?, max_paise=?, sort_order=? WHERE id=?`,
  ).run(
    fields.name,
    fields.slug,
    fields.open_time,
    fields.close_time,
    fields.open_bid_last_time,
    fields.close_bid_last_time,
    fields.active,
    fields.saturday_open,
    fields.sunday_open,
    fields.jodi_chart_url,
    fields.panna_chart_url,
    fields.rate_card,
    fields.min_paise,
    fields.max_paise,
    fields.sort_order,
    row.id,
  );
  res.json(marketJson(db.prepare("SELECT * FROM markets WHERE id = ?").get(row.id)));
});

adminRouter.put("/admin/markets/:id/charts", requireAdmin, requirePermission("market.chart"), (req, res) => {
  const body = req.body ?? {};
  db.prepare("UPDATE markets SET jodi_chart_url = ?, panna_chart_url = ? WHERE id = ?").run(
    String(body.jodiChartUrl ?? ""),
    String(body.pannaChartUrl ?? ""),
    req.params.id,
  );
  res.status(204).end();
});

adminRouter.delete("/admin/markets/:id", requireAdmin, requirePermission("markets"), (req, res) => {
  db.prepare("DELETE FROM markets WHERE id = ?").run(req.params.id);
  res.status(204).end();
});

/* ---------------------------------------------------------------- results */

function findResult(marketId, date) {
  return db.prepare("SELECT * FROM results WHERE market_id = ? AND date = ?").get(marketId, date);
}

function ensureResult(marketId, date) {
  const existing = findResult(marketId, date);
  if (existing) return existing;
  const id = newId();
  db.prepare(
    "INSERT INTO results (id, market_id, date, line, cancelled, created_at) VALUES (?, ?, ?, '***-**-***', 0, ?)",
  ).run(id, marketId, date, now());
  return findResult(marketId, date);
}

const digits = (panna) =>
  String(panna || "")
    .replace(/\D/g, "")
    .split("")
    .reduce((sum, digit) => sum + Number(digit), 0) % 10;

function lineOf(result) {
  const open = result.open_panna || "***";
  const close = result.close_panna || "***";
  const openSingle = result.open_panna ? digits(result.open_panna) : "*";
  const closeSingle = result.close_panna ? digits(result.close_panna) : "*";
  return `${open}-${openSingle}${closeSingle}-${close}`;
}

function validatePanna(side, panna) {
  const value = canonicalPanna(panna);
  if (value.length !== 3) {
    if (side === "open" || side === "close") throw bad("Enter a 3 digit panna.");
  }
  return value;
}

function winnerFor(bid, result) {
  const openSingle = result.open_panna ? digits(result.open_panna) : null;
  const closeSingle = result.close_panna ? digits(result.close_panna) : null;
  const jodi = openSingle !== null && closeSingle !== null ? `${openSingle}${closeSingle}` : null;
  const number = String(bid.number);
  const payout = (amount) =>
    Math.round((amount * bid.rate_numerator) / (bid.rate_denominator || 1));

  switch (bid.game) {
    case "single":
      // Keep the bid pending until its own side result is declared.
      if (bid.session === "open") {
        if (openSingle === null) return null;
        return number === String(openSingle) ? payout(bid.amount_paise) : 0;
      }
      if (closeSingle === null) return null;
      return number === String(closeSingle) ? payout(bid.amount_paise) : 0;
    case "jodi":
      if (jodi && number.padStart(2, "0") === jodi) return payout(bid.amount_paise);
      return null;
    case "sp":
    case "dp":
    case "tp": {
      const panna = canonicalPanna(number);
      if (bid.session === "open") {
        if (!result.open_panna) return null;
        return panna === canonicalPanna(result.open_panna) ? payout(bid.amount_paise) : 0;
      }
      if (!result.close_panna) return null;
      return panna === canonicalPanna(result.close_panna) ? payout(bid.amount_paise) : 0;
    }
    case "halfSangam": {
      const parts = splitSangam(number) || number.split("-");
      const [left, right] = parts;
      if (bid.session === "open") {
        if (!result.open_panna || closeSingle === null) return null;
        return canonicalPanna(left) === canonicalPanna(result.open_panna) && right === String(closeSingle)
          ? payout(bid.amount_paise)
          : 0;
      }
      if (openSingle === null || !result.close_panna) return null;
      return left === String(openSingle) && canonicalPanna(right) === canonicalPanna(result.close_panna)
        ? payout(bid.amount_paise)
        : 0;
    }
    case "fullSangam": {
      const parts = splitSangam(number) || number.split("-");
      const [left, right] = parts;
      if (!result.open_panna || !result.close_panna) return null;
      return canonicalPanna(left) === canonicalPanna(result.open_panna) &&
        canonicalPanna(right) === canonicalPanna(result.close_panna)
        ? payout(bid.amount_paise)
        : 0;
    }
    default:
      return null;
  }
}

const rupees = (paise) =>
  `₹${(Number(paise || 0) / 100).toLocaleString("en-IN", { maximumFractionDigits: 2 })}`;

function gameLabelFor(game) {
  switch (String(game || "")) {
    case "single":
      return "SINGLE";
    case "jodi":
      return "JODI";
    case "sp":
      return "SINGLE PANNA";
    case "dp":
      return "DOUBLE PANNA";
    case "tp":
      return "TRIPLE PANNA";
    case "halfSangam":
      return "HALF SANGAM";
    case "fullSangam":
      return "FULL SANGAM";
    default:
      return String(game || "").toUpperCase();
  }
}

/** Title and body of one win notification. */
function winText(bid, winPaise) {
  const amount = rupees(winPaise);
  const details = [
    bid.market_name,
    String(bid.session || "").toUpperCase(),
    gameLabelFor(bid.game),
    String(bid.number ?? ""),
  ]
    .filter(Boolean)
    .join(" • ");
  return { title: `You Won ${amount}`, body: `${details}. ${amount} added to your wallet.` };
}

/** Writes the win into the member's notification list and sends one push. */
function notifyWin(bid, winPaise) {
  const { title, body } = winText(bid, winPaise);
  // One fixed id per bid: a re-declared result updates this row in place,
  // so the member never gets two "You Won" rows for the same win.
  db.prepare(
    `INSERT INTO notifications (id, user_id, title, body, read, created_at)
     VALUES (?, ?, ?, ?, 0, ?)
     ON CONFLICT(id) DO UPDATE SET user_id = excluded.user_id, title = excluded.title,
       body = excluded.body, read = 0, created_at = excluded.created_at`,
  ).run(`win-${bid.id}`, bid.user_id, title, body, now());
  void Promise.all([translateAll(title), translateAll(body)])
    .then(([titleTranslations, bodyTranslations]) => {
      db.prepare("UPDATE notifications SET title_translations = ?, body_translations = ? WHERE id = ?").run(
        Object.keys(titleTranslations).length > 0 ? JSON.stringify(titleTranslations) : null,
        Object.keys(bodyTranslations).length > 0 ? JSON.stringify(bodyTranslations) : null,
        `win-${bid.id}`,
      );
    })
    .catch((error) => console.error(`win notification translation failed: ${error.message}`));
  if (pushConfigured()) {
    sendPush({
      userId: bid.user_id,
      title,
      body,
      data: { type: "notification", navigate_to: "notifications" },
    }).catch((error) => console.error(`win push failed: ${error.message}`));
  }
}

/**
 * Removes the win from the member's notification list. Rows made before the
 * fixed id change have a random id, so they are matched by their text and the
 * days around the bid date.
 */
function removeWinNotification(bid, winPaise) {
  db.prepare("DELETE FROM notifications WHERE id = ?").run(`win-${bid.id}`);
  const { title, body } = winText(bid, winPaise);
  const from = new Date(`${bid.date}T00:00:00+05:30`);
  from.setDate(from.getDate() - 2);
  const to = new Date(`${bid.date}T00:00:00+05:30`);
  to.setDate(to.getDate() + 5);
  db.prepare(
    `DELETE FROM notifications
     WHERE user_id = ? AND title = ? AND body = ? AND id NOT LIKE 'win-%'
       AND created_at >= ? AND created_at <= ?`,
  ).run(bid.user_id, title, body, from.toISOString(), to.toISOString());
}

function settle(marketId, date) {
  const result = findResult(marketId, date);
  if (!result || result.cancelled) return;
  const bids = db
    .prepare("SELECT * FROM bids WHERE market_id = ? AND date = ? AND status = 'pending'")
    .all(marketId, date);
  const update = db.prepare("UPDATE bids SET status = ?, winning_paise = ? WHERE id = ?");
  for (const bid of bids) {
    const win = winnerFor(bid, result);
    if (win === null) continue;
    update.run(win > 0 ? "won" : "lost", win, bid.id);
    if (win > 0) {
      credit(bid.user_id, win, "win", `${bid.market_name} winning`, bid.id);
      db.prepare(
        "UPDATE users SET total_won_paise = total_won_paise + ? WHERE id = ?",
      ).run(win, bid.user_id);
      notifyWin(bid, win);
    }
  }
}

function revertMarketDay(marketId, date) {
  const wins = db
    .prepare("SELECT * FROM bids WHERE market_id = ? AND date = ? AND status = 'won'")
    .all(marketId, date);
  for (const bid of wins) {
    const amount = bid.winning_paise ?? 0;
    if (amount > 0) {
      debit(bid.user_id, amount, "reversal", `${bid.market_name} winning reverted`, bid.id);
      removeWinNotification(bid, amount);
      db.prepare("UPDATE users SET total_won_paise = MAX(total_won_paise - ?, 0) WHERE id = ?").run(
        amount,
        bid.user_id,
      );
    }
  }
  db.prepare(
    "UPDATE bids SET status = 'pending', winning_paise = NULL WHERE market_id = ? AND date = ?",
  ).run(marketId, date);
}

adminRouter.get("/admin/results/history", requireAdmin, requirePermission("results"), (req, res) => {
  const params = [];
  const where = [];
  if (req.query.date) {
    where.push("date = ?");
    params.push(String(req.query.date));
  }
  if (req.query.search) {
    where.push("market_id IN (SELECT id FROM markets WHERE name LIKE ?)");
    params.push(`%${String(req.query.search)}%`);
  }
  const limit = pageSizeOf(req.query.pageSize ?? 100);
  const page = Math.max(asInt(req.query.page, 1), 1);
  // Hide empty placeholder rows: a day with no panna and no cancel is not a result.
  where.push("(r.cancelled = 1 OR r.open_panna IS NOT NULL OR r.close_panna IS NOT NULL)");
  const clause = where.length ? `WHERE ${where.join(" AND ")}` : "";
  const rows = db
    .prepare(
      `SELECT r.*, m.name AS market_name FROM results r LEFT JOIN markets m ON m.id = r.market_id
       ${clause} ORDER BY r.date DESC, m.sort_order LIMIT ? OFFSET ?`,
    )
    .all(...params, limit, (page - 1) * limit);
  res.json(rows.map(resultJson));
});

adminRouter.post("/admin/results/declare", requireAdmin, requirePermission("results"), idempotent("admin-result-declare", (req, res) => {
  const marketId = String(req.body?.marketId ?? "");
  const date = String(req.body?.date ?? today());
  const side = req.body?.side === "close" ? "close" : "open";
  const panna = validatePanna(side, req.body?.panna);
  if (!db.prepare("SELECT id FROM markets WHERE id = ?").get(marketId)) {
    throw new HttpError(404, "Market not found.");
  }
  let result = ensureResult(marketId, date);
  const already = side === "open" ? result.open_panna : result.close_panna;
  if (already && already === panna) {
    return res.json({ line: result.line, noop: true });
  }
  if (already) throw bad("This side is already declared. Reverse it first.");
  if (side === "open") {
    db.prepare("UPDATE results SET open_panna = ?, open_declared_at = ? WHERE id = ?").run(
      panna,
      now(),
      result.id,
    );
  } else {
    db.prepare("UPDATE results SET close_panna = ?, close_declared_at = ? WHERE id = ?").run(
      panna,
      now(),
      result.id,
    );
  }
  result = findResult(marketId, date);
  const line = lineOf(result);
  db.prepare("UPDATE results SET line = ? WHERE id = ?").run(line, result.id);
  settle(marketId, date);
  const market = db.prepare("SELECT name FROM markets WHERE id = ?").get(marketId);
  if (pushConfigured()) {
    sendPush({
      title: `${market?.name || "Market"} ${side === "open" ? "Open" : "Close"} Result`,
      body: line,
      data: {
        type: "result",
        market: market?.name || "",
        session: side,
        result: line,
        date,
        navigate_to: "results",
      },
    }).catch(() => {});
  }
  res.json({ line, noop: false });
}));

adminRouter.get("/admin/results/winners-preview", requireAdmin, requirePermission("results"), (req, res) => {
  const marketId = String(req.query.marketId ?? "");
  const date = String(req.query.date ?? today());
  const side = req.query.side === "close" ? "close" : "open";
  const panna = String(req.query.panna ?? "");
  const stored = findResult(marketId, date) || {};
  const preview = {
    ...stored,
    open_panna: side === "open" ? panna : stored.open_panna,
    close_panna: side === "close" ? panna : stored.close_panna,
  };
  const bids = db
    .prepare("SELECT * FROM bids WHERE market_id = ? AND date = ? AND status = 'pending'")
    .all(marketId, date);
  let totalBidding = 0;
  let totalWinning = 0;
  const winners = [];
  for (const bid of bids) {
    totalBidding += bid.amount_paise;
    const win = winnerFor(bid, preview);
    if (win && win > 0) {
      totalWinning += win;
      const user = db.prepare("SELECT * FROM users WHERE id = ?").get(bid.user_id) || {};
      winners.push({
        _id: bid.id,
        userName: user.name || "",
        userPhone: user.phone || "",
        marketName: bid.market_name,
        session: bid.session,
        numberLabel: bid.number,
        date: bid.date,
        winningPaise: win,
        amountPaise: bid.amount_paise,
        createdAt: bid.created_at,
      });
    }
  }
  res.json({
    totalBiddingPaise: totalBidding,
    totalWinningPaise: totalWinning,
    winners: winners.slice(0, 50),
    requiresOpenPanna: side === "close" && !stored.open_panna,
  });
});

adminRouter.post("/admin/results/reverse", requireAdmin, requirePermission("results"), idempotent("admin-result-reverse", (req, res) => {
  const marketId = String(req.body?.marketId ?? "");
  const date = String(req.body?.date ?? today());
  const result = findResult(marketId, date);
  if (!result) throw new HttpError(404, "Result not found.");
  const rawSide = String(req.body?.side ?? "").toLowerCase();
  const side = rawSide === "open" || rawSide === "close" ? rawSide : "all";
  // Undo winnings and put all bids of the day back to pending.
  revertMarketDay(marketId, date);
  // Revert only the chosen side when asked and the other side stays declared.
  if (side === "open" && result.close_panna) {
    db.prepare("UPDATE results SET open_panna = NULL, open_declared_at = NULL WHERE id = ?").run(result.id);
  } else if (side === "close" && result.open_panna) {
    db.prepare("UPDATE results SET close_panna = NULL, close_declared_at = NULL WHERE id = ?").run(result.id);
  } else {
    // Delete the day so it leaves the result list and the app shows no result.
    db.prepare("DELETE FROM results WHERE id = ?").run(result.id);
    return res.json({ ok: true, deleted: true, marketId, date });
  }
  const updated = findResult(marketId, date);
  const line = lineOf(updated);
  db.prepare("UPDATE results SET line = ? WHERE id = ?").run(line, updated.id);
  settle(marketId, date);
  res.json({ ok: true, deleted: false, side, line, marketId, date });
}));

adminRouter.post("/admin/results/cancel", requireAdmin, requirePermission("results"), idempotent("admin-result-cancel", (req, res) => {
  const marketId = String(req.body?.marketId ?? "");
  const date = String(req.body?.date ?? today());
  const result = findResult(marketId, date);
  if (!result) throw new HttpError(404, "Result not found.");
  if (result.cancelled) throw bad("This market day is already cancelled.");
  revertMarketDay(marketId, date);
  // Only bids that were not refunded yet, so a cancel can never pay twice.
  const bids = db
    .prepare("SELECT * FROM bids WHERE market_id = ? AND date = ? AND status != 'refunded'")
    .all(marketId, date);
  for (const bid of bids) {
    credit(bid.user_id, bid.amount_paise, "refund", `${bid.market_name} day cancelled`, bid.id);
    db.prepare("UPDATE bids SET status = 'refunded', winning_paise = 0 WHERE id = ?").run(bid.id);
  }
  db.prepare("UPDATE results SET cancelled = 1, open_panna = NULL, close_panna = NULL, line = 'Cancelled' WHERE id = ?").run(
    result.id,
  );
  res.json({ ok: true, cancelled: true, marketId, date });
}));

/* -------------------------------------------------------------- dashboard */

adminRouter.get("/admin/dashboard", requireAdmin, requirePermission("dashboard"), (_req, res) => {
  // Online payments confirm themselves; check them with the gateway in the background.
  void reconcilePay0Deposits();
  const day = today();
  const users = db.prepare("SELECT COUNT(*) AS n FROM users").get().n;
  const todayUsers = db.prepare("SELECT COUNT(*) AS n FROM users WHERE created_at >= ?").get(`${day}T00:00`).n;
  const markets = db.prepare("SELECT COUNT(*) AS n FROM markets WHERE active = 1").get().n;
  const bets = db.prepare("SELECT COUNT(*) AS n FROM bids").get().n;
  const results = db.prepare("SELECT COUNT(*) AS n FROM results").get().n;
  const todayBid = db.prepare("SELECT COALESCE(SUM(amount_paise),0) AS n FROM bids WHERE created_at >= ?").get(`${day}T00:00`).n;
  const todayDeposit = db
    .prepare("SELECT COALESCE(SUM(amount_paise),0) AS n FROM transactions WHERE kind = 'deposit' AND created_at >= ?")
    .get(`${day}T00:00`).n;
  const totalDeposit = db
    .prepare("SELECT COALESCE(SUM(amount_paise),0) AS n FROM transactions WHERE kind = 'deposit'")
    .get().n;
  const todayWithdrawal = db
    .prepare("SELECT COALESCE(SUM(amount_paise),0) AS n FROM withdrawals WHERE status = 'approved' AND reviewed_at >= ?")
    .get(`${day}T00:00`).n;
  const wallet = db.prepare("SELECT COALESCE(SUM(balance_paise),0) AS n FROM users").get().n;
  const totalWin = db.prepare("SELECT COALESCE(SUM(winning_paise),0) AS n FROM bids").get().n;
  const manualAdded = db
    .prepare("SELECT COALESCE(SUM(amount_paise),0) AS n FROM transactions WHERE kind = 'adjustment' AND direction = 'credit'")
    .get().n;
  const online = db
    .prepare("SELECT COALESCE(SUM(amount_paise),0) AS n FROM deposits WHERE status = 'paid'")
    .get().n;
  const totalWithdraw = db
    .prepare("SELECT COALESCE(SUM(amount_paise),0) AS n FROM withdrawals WHERE status = 'approved'")
    .get().n;
  // Requests still waiting for an admin decision, for the dashboard cards.
  // Online gateway deposits never need approval, so only other deposits count.
  const pendingDeposit = db
    .prepare(
      "SELECT COUNT(*) AS n, COALESCE(SUM(amount_paise),0) AS total FROM deposits WHERE status = 'processing' AND provider != 'pay0'",
    )
    .get();
  const pendingWithdraw = db
    .prepare("SELECT COUNT(*) AS n, COALESCE(SUM(amount_paise),0) AS total FROM withdrawals WHERE status = 'pending'")
    .get();
  res.json({
    users,
    todayUsers,
    markets,
    bets,
    results,
    todayBidPaise: todayBid,
    todayDepositPaise: todayDeposit,
    totalDepositPaise: totalDeposit,
    todayWithdrawalPaise: todayWithdrawal,
    walletBalancePaise: wallet,
    totalWinPaise: totalWin,
    totalManualAddedPaise: manualAdded,
    totalOnlineDepositPaise: online,
    totalWithdrawalPaise: totalWithdraw,
    pendingDeposits: pendingDeposit.n,
    pendingDepositPaise: pendingDeposit.total,
    pendingWithdrawals: pendingWithdraw.n,
    pendingWithdrawalPaise: pendingWithdraw.total,
  });
});

adminRouter.get("/admin/dashboard/single-ank", requireAdmin, requirePermission("dashboard"), (req, res) => {
  const date = String(req.query.date ?? today());
  const side = req.query.side === "close" ? "close" : "open";
  const marketId = String(req.query.marketId ?? "");
  const markets = db
    .prepare("SELECT id, name FROM markets WHERE active = 1 ORDER BY sort_order, name")
    .all()
    .map((row) => ({ _id: row.id, name: row.name }));
  const anks = Array.from({ length: 10 }, (_, ank) => ({ ank, totalBids: 0, amountPaise: 0 }));
  const rows = db
    .prepare(
      `SELECT number, COUNT(*) AS n, COALESCE(SUM(amount_paise), 0) AS amount
       FROM bids
       WHERE date = ? AND session = ? AND game = 'single' AND status != 'refunded'
         AND (? = '' OR market_id = ?)
       GROUP BY number`,
    )
    .all(date, side, marketId, marketId);
  for (const row of rows) {
    const digit = String(row.number).replace(/\D/g, "");
    if (digit.length === 0) continue;
    const ank = Number(digit.slice(-1));
    anks[ank].totalBids += row.n;
    anks[ank].amountPaise += row.amount;
  }
  res.json({ date, markets, marketId, anks });
});

adminRouter.get("/admin/sidebar-badges", requireAdmin, (req, res) => {
  void reconcilePay0Deposits();
  const seen = db.prepare("SELECT tab, seen_at FROM badge_seen").all();
  const seenMap = Object.fromEntries(seen.map((row) => [row.tab, row.seen_at]));
  const countSince = (table, tab) => {
    const since = seenMap[tab];
    const row = since
      ? db.prepare(`SELECT COUNT(*) AS n FROM ${table} WHERE created_at > ?`).get(since)
      : db.prepare(`SELECT COUNT(*) AS n FROM ${table}`).get();
    return row.n;
  };
  const can = (permission) => req.admin.permissions.includes(permission);
  res.json({
    users: can("users") ? countSince("users", "users") : 0,
    deposits: can("transactions")
      ? db.prepare("SELECT COUNT(*) AS n FROM deposits WHERE status = 'processing' AND provider != 'pay0'").get().n
      : 0,
    withdrawals: can("transactions")
      ? db.prepare("SELECT COUNT(*) AS n FROM withdrawals WHERE status = 'pending'").get().n

      : 0,
    support: can("support")
      ? (seenMap.support
          ? db
              .prepare(
                "SELECT COUNT(*) AS n FROM support_chat_threads WHERE admin_unread > 0 AND last_message_at > ?",
              )
              .get(seenMap.support).n
          : db.prepare("SELECT COUNT(*) AS n FROM support_chat_threads WHERE admin_unread > 0").get().n)
      : 0,
  });
});

adminRouter.post("/admin/sidebar-badges/seen", requireAdmin, (req, res) => {
  const tab = String(req.body?.tab ?? "");
  if (!["users", "deposits", "withdrawals", "support"].includes(tab)) throw bad("Unknown tab.");
  db.prepare(
    "INSERT INTO badge_seen (tab, seen_at) VALUES (?, ?) ON CONFLICT(tab) DO UPDATE SET seen_at = excluded.seen_at",
  ).run(tab, now());
  res.status(204).end();
});

/* ------------------------------------------------------------------ users */

const userSortColumns = {
  createdAt: "created_at",
  createdAtAsc: "created_at ASC",
  balance: "balance_paise",
  name: "name",
};

adminRouter.get("/admin/users", requireAdmin, requirePermission("users"), (req, res) => {
  const page = Math.max(asInt(req.query.page, 1), 1);
  const pageSize = pageSizeOf(req.query.pageSize ?? 25);
  const where = [];
  const params = [];
  const search = String(req.query.search ?? "").trim();
  if (search) {
    where.push("(name LIKE ? OR phone LIKE ? OR email LIKE ?)");
    params.push(`%${search}%`, `%${search}%`, `%${search}%`);
  }
  if (req.query.status === "blocked") where.push("disabled = 1");
  if (req.query.status === "active") where.push("disabled = 0");
  const clause = where.length ? `WHERE ${where.join(" AND ")}` : "";
  const sortKey = String(req.query.sort ?? "createdAt");
  const dir = req.query.dir === "asc" ? "ASC" : "DESC";
  const column = userSortColumns[sortKey] ?? "created_at";
  const orderBy = column.includes(" ") ? column : `${column} ${dir}`;
  const total = db.prepare(`SELECT COUNT(*) AS n FROM users ${clause}`).get(...params).n;
  const rows = db
    .prepare(`SELECT * FROM users ${clause} ORDER BY ${orderBy} LIMIT ? OFFSET ?`)
    .all(...params, pageSize, (page - 1) * pageSize);
  res.json({ users: rows.map(userPublic), total, page, pageSize });
});

adminRouter.get("/admin/users/withdraw-details", requireAdmin, requirePermission("users"), (req, res) => {
  const page = Math.max(asInt(req.query.page, 1), 1);
  const pageSize = pageSizeOf(req.query.pageSize ?? 25);
  const total = db
    .prepare("SELECT COUNT(*) AS n FROM users WHERE bank_details IS NOT NULL")
    .get().n;
  const rows = db
    .prepare("SELECT * FROM users WHERE bank_details IS NOT NULL ORDER BY created_at DESC LIMIT ? OFFSET ?")
    .all(pageSize, (page - 1) * pageSize);
  res.json({
    rows: rows.map((row) => ({
      _id: row.id,
      name: row.name,
      phone: row.phone,
      email: row.email,
      disabled: Boolean(row.disabled),
      createdAt: row.created_at,
      bankDetails: JSON.parse(row.bank_details || "{}"),
    })),
    total,
    page,
    pageSize,
  });
});

adminRouter.get("/admin/users/:id/profile", requireAdmin, requirePermission("users"), (req, res) => {
  const row = db.prepare("SELECT * FROM users WHERE id = ?").get(req.params.id);
  if (!row) throw new HttpError(404, "Player not found.");
  const user = userPublic(row);
  const statusHistory = db
    .prepare("SELECT * FROM user_status_logs WHERE user_id = ? ORDER BY created_at DESC")
    .all(row.id)
    .map((log) => ({
      _id: log.id,
      action: log.action,
      reason: log.reason || "",
      actorName: log.actor || "",
      createdAt: log.created_at,
    }));
  const bids = db
    .prepare("SELECT * FROM bids WHERE user_id = ? ORDER BY created_at DESC LIMIT 50")
    .all(row.id)
    .map((bid) => ({
      _id: bid.id,
      marketName: bid.market_name,
      date: bid.date,
      game: bid.game,
      slipsCount: 1,
      totalStakePaise: bid.amount_paise,
      winningPaise: bid.winning_paise ?? 0,
      status: bid.status,
      createdAt: bid.created_at,
    }));
  const transactions = db
    .prepare("SELECT * FROM transactions WHERE user_id = ? ORDER BY created_at DESC LIMIT 50")
    .all(row.id)
    .map(transactionJson)
    .map((row2) => ({
      _id: row2._id,
      amountPaise: row2.amountPaise,
      balanceAfterPaise: row2.balanceAfterPaise,
      kind: row2.kind,
      direction: row2.kind === "bet" || row2.kind === "withdrawal" ? "debit" : "credit",
      referenceId: row2.referenceId,
      particulars: row2.details,
      createdAt: row2.createdAt,
    }));
  const withdrawals = db
    .prepare("SELECT * FROM withdrawals WHERE user_id = ? ORDER BY created_at DESC LIMIT 20")
    .all(row.id)
    .map(withdrawalRequestJson)
    .map((item) => ({
      _id: item._id,
      amountPaise: item.amountPaise,
      method: item.method,
      paymentDetails: item.paymentDetails,
      status: item.status,
      adminNote: item.adminNote,
      reviewedAt: item.reviewedAt,
      createdAt: item.createdAt,
    }));
  const referred = db.prepare("SELECT * FROM users WHERE referred_by = ?").all(row.id);
  const referrer = row.referred_by
    ? db.prepare("SELECT * FROM users WHERE id = ?").get(row.referred_by)
    : null;
  const bidsSum = db
    .prepare("SELECT COALESCE(SUM(amount_paise),0) AS n FROM bids WHERE user_id = ?")
    .get(row.id).n;
  const todayBids = db
    .prepare("SELECT COALESCE(SUM(amount_paise),0) AS n FROM bids WHERE user_id = ? AND date = ?")
    .get(row.id, today()).n;
  const deposits = db
    .prepare("SELECT COALESCE(SUM(amount_paise),0) AS n FROM transactions WHERE user_id = ? AND kind = 'deposit'")
    .get(row.id).n;
  res.json({
    user,
    statusHistory,
    paymentInfo: {
      savedDetails: JSON.parse(row.bank_details || "{}"),
      paymentOrders: db
        .prepare("SELECT * FROM deposits WHERE user_id = ? ORDER BY created_at DESC LIMIT 20")
        .all(row.id)
        .map((order) => ({
          _id: order.id,
          providerOrderId: order.provider_order_id || "",
          amountPaise: order.amount_paise,
          status: order.status,
          createdAt: order.created_at,
        })),
    },
    referral: {
      referralCode: row.referral_code,
      referredBy: referrer
        ? { _id: referrer.id, name: referrer.name, phone: referrer.phone }
        : null,
      referredCount: referred.length,
      referredUsers: referred.map((item) => ({
        _id: item.id,
        name: item.name,
        phone: item.phone,
        disabled: Boolean(item.disabled),
        createdAt: item.created_at,
      })),
    },
    stats: {
      todayBidPaise: todayBids,
      totalBidPaise: bidsSum,
      totalWinPaise: row.total_won_paise,
      depositsPaise: deposits,
      withdrawalsPaise: row.total_withdraw_paise,
    },
    withdrawalRequests: withdrawals,
    bids,
    transactions,
  });
});

adminRouter.patch("/admin/users/:id", requireAdmin, requirePermission("users.manage"), (req, res) => {
  const row = db.prepare("SELECT * FROM users WHERE id = ?").get(req.params.id);
  if (!row) throw new HttpError(404, "Player not found.");
  const body = req.body ?? {};
  if (body.disabled !== undefined) {
    const disabled = body.disabled ? 1 : 0;
    db.prepare("UPDATE users SET disabled = ?, block_reason = ? WHERE id = ?").run(
      disabled,
      disabled ? String(body.reason ?? "") : null,
      row.id,
    );
    db.prepare(
      "INSERT INTO user_status_logs (id, user_id, action, reason, actor, created_at) VALUES (?, ?, ?, ?, ?, ?)",
    ).run(
      newId(),
      row.id,
      disabled ? "block" : "unblock",
      String(body.reason ?? ""),
      req.admin.email,
      now(),
    );
    if (disabled) db.prepare("DELETE FROM user_sessions WHERE user_id = ?").run(row.id);
  }
  if (body.name !== undefined) {
    db.prepare("UPDATE users SET name = ? WHERE id = ?").run(String(body.name), row.id);
  }
  if (body.email !== undefined) {
    const email = String(body.email ?? "").trim();
    if (!/^[^\s@]+@[^\s@]+\.[A-Za-z]{2,}$/.test(email)) throw bad("Enter a valid email address.");
    const clash = db
      .prepare("SELECT id FROM users WHERE lower(email) = lower(?) AND id != ?")
      .get(email, row.id);
    if (clash) throw bad("This email is already used by another account.");
    db.prepare("UPDATE users SET email = ?, email_verified = 1 WHERE id = ?").run(email, row.id);
  }
  res.json(userPublic(db.prepare("SELECT * FROM users WHERE id = ?").get(row.id)));
});

adminRouter.delete("/admin/users/:id", requireAdmin, requirePermission("users.manage"), (req, res) => {
  const id = String(req.params.id);
  // Remove the player and all rows that belong to the player in one step.
  db.transaction(() => {
    for (const table of [
      "user_sessions",
      "transactions",
      "bids",
      "deposits",
      "withdrawals",
      "notifications",
      "support_tickets",
      "fcm_tokens",
      "user_status_logs",
      "idempotency_keys",
    ]) {
      db.prepare(`DELETE FROM ${table} WHERE user_id = ?`).run(id);
    }
    db.prepare("UPDATE users SET referred_by = NULL WHERE referred_by = ?").run(id);
    db.prepare("DELETE FROM users WHERE id = ?").run(id);
  })();
  res.status(204).end();
});

adminRouter.post("/admin/users/:id/wallet", requireAdmin, requirePermission("users.wallet"), idempotent("admin-wallet-adjust", (req, res) => {
  const row = db.prepare("SELECT * FROM users WHERE id = ?").get(req.params.id);
  if (!row) throw new HttpError(404, "Player not found.");
  const amount = asInt(req.body?.amountPaise ?? 0);
  if (amount === 0) throw bad("Enter an amount.");
  if (Math.abs(amount) > MAX_WALLET_ADJUST_PAISE) {
    throw bad(`Maximum wallet adjustment is ${inr(MAX_WALLET_ADJUST_PAISE)}.`);
  }
  const referenceId = String(req.body?.referenceId ?? "");
  const balance =
    amount > 0
      ? credit(row.id, amount, "adjustment", referenceId || "Wallet adjustment", referenceId)
      : debit(row.id, Math.abs(amount), "adjustment", referenceId || "Wallet adjustment", referenceId);
  res.json({ balancePaise: balance });
}));

adminRouter.post("/admin/users/:id/password", requireAdmin, requirePermission("users.manage"), (req, res) => {
  const password = String(req.body?.newPassword ?? "");
  if (password.length < 6) throw bad("Password must be at least 6 characters.");
  const row = db.prepare("SELECT * FROM users WHERE id = ?").get(req.params.id);
  if (!row) throw new HttpError(404, "Player not found.");
  db.prepare("UPDATE users SET password_hash = ? WHERE id = ?").run(bcrypt.hashSync(password, 10), row.id);
  db.prepare("DELETE FROM user_sessions WHERE user_id = ?").run(row.id);
  res.status(204).end();
});

/* ----------------------------------------------------- money and history */

adminRouter.get("/admin/transactions", requireAdmin, requirePermission("transactions"), (req, res) => {
  const page = Math.max(asInt(req.query.page, 1), 1);
  const pageSize = pageSizeOf(req.query.pageSize ?? 25);
  const where = [];
  const params = [];
  if (req.query.kind) {
    where.push("kind = ?");
    params.push(String(req.query.kind));
  }
  if (req.query.date) {
    where.push("date(created_at) = ?");
    params.push(String(req.query.date));
  }
  const clause = where.length ? `WHERE ${where.join(" AND ")}` : "";
  const total = db.prepare(`SELECT COUNT(*) AS n FROM transactions ${clause}`).get(...params).n;
  const rows = db
    .prepare(`SELECT * FROM transactions ${clause} ORDER BY created_at DESC LIMIT ? OFFSET ?`)
    .all(...params, pageSize, (page - 1) * pageSize);
  const todayTotal = db
    .prepare("SELECT COALESCE(SUM(amount_paise),0) AS n FROM transactions WHERE date(created_at) = ?")
    .get(today()).n;
  res.json({ rows: rows.map(transactionJson), total, page, pageSize, todayTotalPaise: todayTotal });
});

adminRouter.get("/admin/deposits", requireAdmin, requirePermission("transactions"), (req, res) => {
  // Credit paid online orders or close expired ones before the list is read.
  void reconcilePay0Deposits();
  const page = Math.max(asInt(req.query.page, 1), 1);
  const pageSize = pageSizeOf(req.query.pageSize ?? 25);
  const total = db.prepare("SELECT COUNT(*) AS n FROM deposits").get().n;
  const rows = db
    .prepare(
      "SELECT * FROM deposits ORDER BY CASE WHEN status = 'processing' THEN 0 ELSE 1 END, created_at DESC LIMIT ? OFFSET ?",
    )
    .all(pageSize, (page - 1) * pageSize);
  res.json({ rows: rows.map(depositJson), total, page, pageSize });
});

adminRouter.patch("/admin/deposits/:id/review", requireAdmin, requirePermission("transactions"), idempotent("admin-deposit-review", (req, res) => {
  const row = db.prepare("SELECT * FROM deposits WHERE id = ?").get(req.params.id);
  if (!row) throw new HttpError(404, "Deposit not found.");
  const status = req.body?.status === "paid" ? "paid" : "failed";
  if (row.status !== "processing") throw bad("This deposit is already reviewed.");
  if (status === "paid") {
    credit(row.user_id, row.amount_paise, "deposit", "Deposit approved", row.id);
    // Settings page: first deposit bonus percent applies to the first paid deposit only.
    const settings = getSettings();
    const previousPaid = db
      .prepare("SELECT COUNT(*) AS n FROM deposits WHERE user_id = ? AND status = 'paid' AND id != ?")
      .get(row.user_id, row.id).n;
    const percent = Number(settings.firstDepositBonusPercent) || 0;
    const bonus = Math.round((row.amount_paise * percent) / 100);
    if (previousPaid === 0 && percent > 0 && bonus > 0) {
      credit(row.user_id, bonus, "bonus", `First deposit bonus (${percent}%)`, row.id);
    }
  }
  db.prepare("UPDATE deposits SET status = ?, paid_at = ? WHERE id = ?").run(
    status,
    status === "paid" ? now() : null,
    row.id,
  );
  res.json(depositJson(db.prepare("SELECT * FROM deposits WHERE id = ?").get(row.id)));
}));

adminRouter.get("/admin/withdrawals", requireAdmin, requirePermission("withdrawals.approve"), (_req, res) => {
  const rows = db
    .prepare("SELECT * FROM withdrawals WHERE status = 'pending' ORDER BY created_at DESC")
    .all();
  res.json(rows.map(withdrawalRequestJson));
});

adminRouter.get("/admin/withdrawals/history", requireAdmin, requirePermission("transactions"), (req, res) => {
  const page = Math.max(asInt(req.query.page, 1), 1);
  const pageSize = pageSizeOf(req.query.pageSize ?? 25);
  const where = [];
  const params = [];
  if (req.query.status) {
    where.push("status = ?");
    params.push(String(req.query.status));
  }
  const clause = where.length ? `WHERE ${where.join(" AND ")}` : "";
  const total = db.prepare(`SELECT COUNT(*) AS n FROM withdrawals ${clause}`).get(...params).n;
  const rows = db
    .prepare(`SELECT * FROM withdrawals ${clause} ORDER BY created_at DESC LIMIT ? OFFSET ?`)
    .all(...params, pageSize, (page - 1) * pageSize);
  const todayTotal = db
    .prepare("SELECT COALESCE(SUM(amount_paise),0) AS n FROM withdrawals WHERE status = 'approved' AND date(reviewed_at) = ?")
    .get(today()).n;
  res.json({
    rows: rows.map((row) => {
      const user = db.prepare("SELECT * FROM users WHERE id = ?").get(row.user_id) || {};
      const details = JSON.parse(row.payment_details || "{}");
      return {
        _id: row.id,
        displayId: row.id.slice(-6).toUpperCase(),
        userId: row.user_id,
        userName: user.name || "",
        userPhone: user.phone || "",
        userEmail: user.email || "",
        userBalancePaise: user.balance_paise ?? 0,
        amountPaise: row.amount_paise,
        payableAmountPaise: row.amount_paise,
        requestType: row.method,
        method: row.method,
        upiName: details.upiName || "",
        upiId: details.upiId || "",
        bankName: details.bankName || "",
        bankNumber: details.accountNumber || "",
        bankIfsc: details.ifscCode || "",
        status: row.status,
        statusLabel: row.status === "approved" ? "Paid" : row.status === "rejected" ? "Rejected" : "Pending",
        failedReason: row.status === "rejected" ? row.admin_note || "" : "",
        reviewedAt: row.reviewed_at,
        createdAt: row.created_at,
      };
    }),
    total,
    page,
    pageSize,
    todayTotalPaise: todayTotal,
  });
});

for (const action of ["accept", "reject"]) {
  adminRouter.post(
    `/admin/withdrawals/:id/${action}`,
    requireAdmin,
    requirePermission("withdrawals.approve"),
    idempotent(`admin-withdrawal-${action}`, (req, res) => {
      const row = db.prepare("SELECT * FROM withdrawals WHERE id = ?").get(req.params.id);
      if (!row) throw new HttpError(404, "Withdrawal not found.");
      if (row.status !== "pending") throw bad("This withdrawal is already reviewed.");
      const note = String(req.body?.note ?? "");
      const heldPaise = Math.max(0, Number(row.held_paise) || 0);
      db.transaction(() => {
        if (action === "accept") {
          // New requests hold the money already. Old pending rows never held it,
          // so only the missing part is debited here.
          const toDebit = row.amount_paise - heldPaise;
          if (toDebit > 0) {
            debit(row.user_id, toDebit, "withdrawal", "Withdrawal approved", row.id);
          }
          db.prepare(
            "UPDATE users SET total_withdraw_paise = total_withdraw_paise + ? WHERE id = ?",
          ).run(row.amount_paise, row.user_id);
        } else if (heldPaise > 0) {
          // Rejected: give the held money back to the member's wallet.
          credit(row.user_id, heldPaise, "refund", "Withdrawal rejected - amount returned", row.id);
        }
        db.prepare(
          "UPDATE withdrawals SET status = ?, admin_note = ?, reviewed_at = ? WHERE id = ?",
        ).run(action === "accept" ? "approved" : "rejected", note, now(), row.id);
      })();
      res.json({
        ok: true,
        id: row.id,
        status: action === "accept" ? "approved" : "rejected",
      });
    }),
  );
}

/* --------------------------------------------------------------- reports */

adminRouter.get("/admin/reports/profit", requireAdmin, requirePermission("reports"), (req, res) => {
  const params = [];
  const where = [];
  if (req.query.marketId) {
    where.push("market_id = ?");
    params.push(String(req.query.marketId));
  }
  if (req.query.day) {
    where.push("date = ?");
    params.push(String(req.query.day));
  }
  const clause = where.length ? `WHERE ${where.join(" AND ")}` : "";
  const rows = db
    .prepare(
      `SELECT market_id, COALESCE(SUM(amount_paise),0) AS staked, COALESCE(SUM(winning_paise),0) AS won
       FROM bids ${clause} GROUP BY market_id`,
    )
    .all(...params);
  const markets = db.prepare("SELECT id, name FROM markets ORDER BY sort_order, name").all();
  const totalAmount = rows.reduce((sum, row) => sum + row.staked, 0);
  const totalWin = rows.reduce((sum, row) => sum + row.won, 0);
  res.json({
    markets: markets.map((row) => ({ _id: row.id, name: row.name })),
    byMarket: rows.map((row) => ({
      _id: row.market_id,
      name: markets.find((market) => market.id === row.market_id)?.name || "",
      amountPaise: row.staked,
      winPaise: row.won,
      profitPaise: row.staked - row.won,
    })),
    totalAmountPaise: totalAmount,
    totalWinAmountPaise: totalWin,
    profitPaise: totalAmount - totalWin,
  });
});

adminRouter.get("/admin/reports/markets", requireAdmin, requirePermission("reports"), (req, res) => {
  const date = String(req.query.date ?? today());
  const rows = db
    .prepare(
      `SELECT market_id, market_name, COALESCE(SUM(amount_paise),0) AS staked,
        COALESCE(SUM(winning_paise),0) AS won,
        SUM(CASE WHEN status = 'won' THEN 1 ELSE 0 END) AS winners
       FROM bids WHERE date = ? GROUP BY market_id, market_name`,
    )
    .all(date);
  res.json(
    rows.map((row) => ({
      marketId: row.market_id,
      marketName: row.market_name,
      bidPaise: row.staked,
      winningPaise: row.won,
      profitPaise: row.staked - row.won,
      winners: row.winners ?? 0,
    })),
  );
});

adminRouter.get("/admin/reports/winners", requireAdmin, requirePermission("market.winners"), (req, res) => {
  const where = ["status = 'won'"];
  const params = [];
  if (req.query.date) {
    where.push("date = ?");
    params.push(String(req.query.date));
  }
  if (req.query.marketId) {
    where.push("market_id = ?");
    params.push(String(req.query.marketId));
  }
  const rows = db
    .prepare(`SELECT * FROM bids WHERE ${where.join(" AND ")} ORDER BY created_at DESC LIMIT 200`)
    .all(...params);
  res.json(
    rows.map((row) => {
      const user = db.prepare("SELECT * FROM users WHERE id = ?").get(row.user_id) || {};
      return {
        _id: row.id,
        userName: user.name || "",
        userPhone: user.phone || "",
        marketName: row.market_name,
        session: row.session,
        amountPaise: row.amount_paise,
        numberLabel: row.number,
        date: row.date,
        winningPaise: row.winning_paise ?? 0,
        createdAt: row.created_at,
      };
    }),
  );
});

adminRouter.get("/admin/market/records", requireAdmin, requirePermission("market.records"), (req, res) => {
  const page = Math.max(asInt(req.query.page, 1), 1);
  const pageSize = pageSizeOf(req.query.pageSize ?? 25);
  const total = db.prepare("SELECT COUNT(*) AS n FROM bids").get().n;
  const rows = db
    .prepare("SELECT * FROM bids ORDER BY created_at DESC LIMIT ? OFFSET ?")
    .all(pageSize, (page - 1) * pageSize);
  res.json({
    rows: rows.map((row) => {
      const user = db.prepare("SELECT * FROM users WHERE id = ?").get(row.user_id) || {};
      return {
        betId: row.id,
        slipIndex: 0,
        displayId: row.id.slice(-6).toUpperCase(),
        marketName: row.market_name,
        userName: user.name || "",
        userPhone: user.phone || "",
        session: row.session,
        numberLabel: row.number,
        slipType: row.game,
        editable: row.status === "pending",
        editValue: row.number,
        editHint: row.game,
        amountPaise: row.amount_paise,
        winningPaise: row.winning_paise,
        status: row.status,
        createdAt: row.created_at,
      };
    }),
    total,
    page,
    pageSize,
  });
});

adminRouter.patch(
  "/admin/market/records/:betId/:slipIndex",
  requireAdmin,
  requirePermission("market.records"),
  (req, res) => {
    const row = db.prepare("SELECT * FROM bids WHERE id = ?").get(req.params.betId);
    if (!row) throw new HttpError(404, "Bid not found.");
    if (row.status !== "pending") throw bad("Declared bids cannot be edited.");
    db.prepare("UPDATE bids SET number = ? WHERE id = ?").run(String(req.body?.value ?? row.number), row.id);
    res.status(204).end();
  },
);

adminRouter.get("/admin/market/data", requireAdmin, requirePermission("market.data"), (req, res) => {
  const date = String(req.query.date ?? today());
  const markets = db
    .prepare("SELECT id, name FROM markets WHERE active = 1 ORDER BY sort_order, name")
    .all()
    .map((row) => ({ _id: row.id, name: row.name }));
  const marketId = String(req.query.marketId ?? markets[0]?._id ?? "");
  const side = req.query.side === "close" ? "close" : "open";
  const rows = db
    .prepare("SELECT game, number, COALESCE(SUM(amount_paise),0) AS amount FROM bids WHERE date = ? AND market_id = ? AND session = ? GROUP BY game, number")
    .all(date, marketId, side);
  const columns = {
    jodiDigit: [],
    halfSangamA: [],
    halfSangamB: [],
    fullSangam: [],
    singleDigit: [],
    singlePana: [],
    doublePana: [],
    triplePana: [],
  };
  const bucket = {
    single: "singleDigit",
    jodi: "jodiDigit",
    sp: "singlePana",
    dp: "doublePana",
    tp: "triplePana",
    halfSangam: "halfSangamA",
    fullSangam: "fullSangam",
  };
  for (const row of rows) {
    const key = bucket[row.game] ?? "singleDigit";
    columns[key].push({ number: row.number, amountPaise: row.amount });
  }
  res.json({ date, marketId, side, markets, columns });
});

adminRouter.get("/admin/market/chart", requireAdmin, requirePermission("market.chart"), (req, res) => {
  const date = String(req.query.date ?? today());
  const markets = db
    .prepare("SELECT id, name FROM markets WHERE active = 1 ORDER BY sort_order, name")
    .all()
    .map((row) => ({ _id: row.id, name: row.name }));
  const marketId = String(req.query.marketId ?? markets[0]?._id ?? "");
  const rows = db
    .prepare("SELECT game, number, COALESCE(SUM(amount_paise),0) AS amount FROM bids WHERE date = ? AND market_id = ? GROUP BY game, number")
    .all(date, marketId);
  const toRows = (game) =>
    rows
      .filter((row) => row.game === game)
      .sort((a, b) => a.number.localeCompare(b.number))
      .map((row) => ({ cells: [{ panna: row.number, amountPaise: row.amount }], totalPaise: row.amount }));
  res.json({
    date,
    marketId,
    session: "all",
    markets,
    singlePana: toRows("sp"),
    doublePana: toRows("dp"),
    triplePana: toRows("tp"),
  });
});

/* ------------------------------------------------------- banners and faqs */

adminRouter.get("/admin/banners", requireAdmin, requirePermission("banners"), (_req, res) => {
  res.json(db.prepare("SELECT * FROM banners ORDER BY sort_order, created_at").all().map(bannerJson));
});

adminRouter.post("/admin/banners", requireAdmin, requirePermission("banners"), async (req, res, next) => {
  try {
    const body = req.body ?? {};
    const title = String(body.title ?? "").trim();
    if (!title) throw bad("Enter a banner title.");
    const translations = await translateAll(title);
    const id = newId();
    db.prepare(
      "INSERT INTO banners (id, title, translations, image_data, link_url, platform, active, sort_order, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
    ).run(
      id,
      title,
      JSON.stringify(translations),
      String(body.imageData ?? ""),
      String(body.linkUrl ?? ""),
      ["app", "website", "both"].includes(body.platform) ? body.platform : "both",
      body.active === false ? 0 : 1,
      asInt(body.sortOrder, 0),
      now(),
    );
    res.status(201).json(bannerJson(db.prepare("SELECT * FROM banners WHERE id = ?").get(id)));
  } catch (error) {
    next(error);
  }
});

adminRouter.patch("/admin/banners/:id", requireAdmin, requirePermission("banners"), async (req, res, next) => {
  try {
    const row = db.prepare("SELECT * FROM banners WHERE id = ?").get(req.params.id);
    if (!row) throw new HttpError(404, "Banner not found.");
    const body = req.body ?? {};
    const title = body.title !== undefined ? String(body.title) : row.title;
    let translations = row.translations || "";
    if (body.translations && typeof body.translations === "object") {
      translations = JSON.stringify(body.translations);
    } else if (title !== row.title || !translations) {
      translations = JSON.stringify(await translateAll(title));
    }
    db.prepare(
      "UPDATE banners SET title = ?, translations = ?, image_data = ?, link_url = ?, platform = ?, active = ?, sort_order = ? WHERE id = ?",
    ).run(
      title,
      translations,
      body.imageData !== undefined ? String(body.imageData) : row.image_data,
      body.linkUrl !== undefined ? String(body.linkUrl) : row.link_url,
      body.platform !== undefined ? String(body.platform) : row.platform,
      body.active !== undefined ? (body.active ? 1 : 0) : row.active,
      body.sortOrder !== undefined ? asInt(body.sortOrder) : row.sort_order,
      row.id,
    );
    res.json(bannerJson(db.prepare("SELECT * FROM banners WHERE id = ?").get(row.id)));
  } catch (error) {
    next(error);
  }
});

adminRouter.delete("/admin/banners/:id", requireAdmin, requirePermission("banners"), (req, res) => {
  db.prepare("DELETE FROM banners WHERE id = ?").run(req.params.id);
  res.status(204).end();
});

adminRouter.get("/admin/faqs", requireAdmin, requirePermission("settings"), (_req, res) => {
  res.json(db.prepare("SELECT * FROM faqs ORDER BY sort_order, created_at").all().map(faqJson));
});

adminRouter.post("/admin/faqs", requireAdmin, requirePermission("settings"), async (req, res, next) => {
  try {
    const body = req.body ?? {};
    const question = String(body.question ?? "").trim();
    const answer = String(body.answer ?? "").trim();
    if (!question || !answer) throw bad("Enter a question and an answer.");
    const translations = await translateFaq(question, answer);
    const id = newId();
    db.prepare(
      "INSERT INTO faqs (id, question, answer, translations, active, sort_order, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
    ).run(
      id,
      question,
      answer,
      JSON.stringify(translations),
      body.active === false ? 0 : 1,
      asInt(body.sortOrder, 0),
      now(),
      now(),
    );
    res.status(201).json(faqJson(db.prepare("SELECT * FROM faqs WHERE id = ?").get(id)));
  } catch (error) {
    next(error);
  }
});

adminRouter.patch("/admin/faqs/:id", requireAdmin, requirePermission("settings"), async (req, res, next) => {
  try {
    const row = db.prepare("SELECT * FROM faqs WHERE id = ?").get(req.params.id);
    if (!row) throw new HttpError(404, "FAQ not found.");
    const body = req.body ?? {};
    const question = body.question !== undefined ? String(body.question) : row.question;
    const answer = body.answer !== undefined ? String(body.answer) : row.answer;
    let translations = row.translations || "";
    if (body.translations && typeof body.translations === "object") {
      translations = JSON.stringify(body.translations);
    } else if (question !== row.question || answer !== row.answer || !translations) {
      translations = JSON.stringify(await translateFaq(question, answer));
    }
    db.prepare(
      "UPDATE faqs SET question = ?, answer = ?, translations = ?, active = ?, sort_order = ?, updated_at = ? WHERE id = ?",
    ).run(
      question,
      answer,
      translations,
      body.active !== undefined ? (body.active ? 1 : 0) : row.active,
      body.sortOrder !== undefined ? asInt(body.sortOrder) : row.sort_order,
      now(),
      row.id,
    );
    res.json(faqJson(db.prepare("SELECT * FROM faqs WHERE id = ?").get(row.id)));
  } catch (error) {
    next(error);
  }
});

adminRouter.delete("/admin/faqs/:id", requireAdmin, requirePermission("settings"), (req, res) => {
  db.prepare("DELETE FROM faqs WHERE id = ?").run(req.params.id);
  res.status(204).end();
});

/* -------------------------------------------------------------- settings */

adminRouter.get("/admin/settings", requireAdmin, requirePermission("settings"), (_req, res) => {
  res.json({ _id: "settings", ...getSettings() });
});

adminRouter.put("/admin/settings", requireAdmin, requirePermission("settings"), async (req, res, next) => {
  try {
    const body = req.body ?? {};
    const current = getSettings();
    const allowed = {};
    for (const key of Object.keys(current)) {
      if (key === "noticeTickerTranslations") continue;
      if (body[key] !== undefined) allowed[key] = body[key];
    }
    const moneyBounds = {
      minDepositPaise: { min: 100, max: MAX_DEPOSIT_PAISE, label: "Minimum deposit" },
      minWithdrawalPaise: { min: 100, max: MAX_WITHDRAWAL_PAISE, label: "Minimum withdrawal" },
      maxWithdrawalPaise: { min: 100, max: MAX_WITHDRAWAL_PAISE, label: "Maximum withdrawal" },
      referralBonusPaise: { min: 0, max: MAX_WALLET_ADJUST_PAISE, label: "Referral bonus" },
    };
    for (const [key, bounds] of Object.entries(moneyBounds)) {
      if (allowed[key] === undefined) continue;
      const value = Number(allowed[key]);
      if (!Number.isFinite(value) || value < bounds.min || value > bounds.max) {
        throw bad(`${bounds.label} must be between ${inr(bounds.min)} and ${inr(bounds.max)}.`);
      }
      allowed[key] = Math.trunc(value);
    }
    const nextMinWithdrawal = allowed.minWithdrawalPaise ?? current.minWithdrawalPaise;
    const nextMaxWithdrawal = allowed.maxWithdrawalPaise ?? current.maxWithdrawalPaise;
    if (nextMinWithdrawal > nextMaxWithdrawal) {
      throw bad("Maximum withdrawal must be at least the minimum withdrawal.");
    }
    if (allowed.noticeTickerText !== undefined) {
      const nextText = String(allowed.noticeTickerText ?? "");
      const prevText = String(current.noticeTickerText ?? "");
      const hasTranslations = Object.keys(parseTranslations(current.noticeTickerTranslations)).length > 0;
      if (nextText.trim() && (nextText !== prevText || !hasTranslations)) {
        allowed.noticeTickerTranslations = await translateAll(nextText);
      }
    }
    res.json({ _id: "settings", ...saveSettings(allowed) });
  } catch (error) {
    next(error);
  }
});

/* -------------------------------------------------------- support live chat */

const ADMIN_CHAT_SELECT = `
  SELECT t.*, u.name AS user_name, u.phone AS user_phone, u.email AS user_email,
         (SELECT m.body FROM support_chat_messages m
           WHERE m.thread_id = t.id ORDER BY m.created_at DESC, m.rowid DESC LIMIT 1) AS last_body,
         (SELECT m.attachment_kind FROM support_chat_messages m
           WHERE m.thread_id = t.id ORDER BY m.created_at DESC, m.rowid DESC LIMIT 1) AS last_attachment_kind
    FROM support_chat_threads t
    LEFT JOIN users u ON u.id = t.user_id`;

function adminChatAttachmentLabel(kind) {
  if (kind === "IMAGE") return "[Photo]";
  if (kind === "VIDEO") return "[Video]";
  if (kind === "AUDIO") return "[Voice note]";
  return "[Attachment]";
}

// One row for the chat list. The preview text shows the last message or attachment.
function adminChatListJson(row) {
  const body = String(row.last_body ?? "").trim();
  const preview = body || (row.last_attachment_kind ? adminChatAttachmentLabel(row.last_attachment_kind) : "");
  return {
    id: row.id,
    userId: row.user_id,
    userName: row.user_name || "Member",
    userPhone: row.user_phone || "",
    userEmail: row.user_email || "",
    category: row.category,
    reason: row.reason || "",
    status: row.status,
    rating: row.rating ?? null,
    unread: Number(row.admin_unread || 0),
    lastMessage: preview.slice(0, 180),
    lastMessageAt: chatStamp(row.last_message_at || row.created_at),
    createdAt: chatStamp(row.created_at),
  };
}

function adminChatRow(threadId) {
  const row = db.prepare(`${ADMIN_CHAT_SELECT} WHERE t.id = ? LIMIT 1`).get(threadId);
  if (!row) throw new HttpError(404, "Chat not found.");
  return row;
}

// The full chat plus member details, used by the reply console.
function adminChatDetailJson(row) {
  return {
    thread: chatThreadJson(row, chatMessagesFor(row.id)),
    user: {
      id: row.user_id,
      name: row.user_name || "Member",
      phone: row.user_phone || "",
      email: row.user_email || "",
    },
    rating: row.rating ?? null,
  };
}

adminRouter.get("/admin/support/chats", requireAdmin, requirePermission("support"), (req, res) => {
  const status = String(req.query.status ?? "").trim().toUpperCase();
  const filter = status === "OPEN" || status === "RESOLVED" ? " WHERE t.status = ?" : "";
  const rows = db
    .prepare(
      `${ADMIN_CHAT_SELECT}${filter}
        ORDER BY CASE WHEN t.status = 'OPEN' THEN 0 ELSE 1 END, t.last_message_at DESC
        LIMIT 200`,
    )
    .all(...(filter ? [status] : []));
  res.json(rows.map(adminChatListJson));
});

adminRouter.get("/admin/support/chats/:id", requireAdmin, requirePermission("support"), (req, res) => {
  const row = adminChatRow(req.params.id);
  // Opening the chat marks the member's messages as read for the admin side.
  if (Number(row.admin_unread || 0) > 0) {
    db.prepare("UPDATE support_chat_threads SET admin_unread = 0 WHERE id = ?").run(row.id);
    row.admin_unread = 0;
  }
  res.json(adminChatDetailJson(row));
});

adminRouter.post("/admin/support/chats/:id/messages", requireAdmin, requirePermission("support"), (req, res) => {
  const body = String(req.body?.body ?? "").trim();
  if (!body) throw bad("Write a reply first.");
  if (body.length > 4000) throw bad("Reply is too long. Keep it under 4000 characters.");
  const row = adminChatRow(req.params.id);
  if (row.status === "RESOLVED") throw bad("This chat is closed. Ask the member to start a new chat.");
  const senderName = String(req.admin.name ?? "").trim() || "Support Team";
  const messageId = insertSupportChatMessage({
    threadId: row.id,
    sender: "ADMIN",
    senderName,
    body,
  });
  const ts = now();
  db.prepare(
    `UPDATE support_chat_threads
        SET last_message_at = ?, updated_at = ?, user_unread = user_unread + 1, admin_unread = 0
      WHERE id = ?`,
  ).run(ts, ts, row.id);
  // Keep the reply in the member's in-app notification list too. The thread id
  // lets the app open this chat when the member taps the notification.
  const notifTitle = `${senderName} replied to your chat`;
  db.prepare(
    `INSERT INTO notifications (id, user_id, title, body, read, thread_id, created_at)
     VALUES (?, ?, ?, ?, 0, ?, ?)
     ON CONFLICT(id) DO UPDATE SET user_id = excluded.user_id, title = excluded.title,
       body = excluded.body, read = 0, thread_id = excluded.thread_id, created_at = excluded.created_at`,
  ).run(`support-${messageId}`, row.user_id, notifTitle, body.slice(0, 4000), row.id, ts);
  // Wake the member's phone: tray alert when the app is closed or in the
  // background, and an in-app banner when the app is open on any screen.
  if (pushConfigured()) {
    const preview = body.replace(/\s+/g, " ").trim();
    const short = preview.length > 160 ? `${preview.slice(0, 157)}...` : preview;
    sendPush({
      userId: row.user_id,
      title: notifTitle,
      body: short,
      data: {
        type: "support_chat",
        category: "ACCOUNT",
        navigate_to: "support",
        thread_id: row.id,
        event_id: `support-${messageId}`,
      },
    }).catch((error) => console.error(`support reply push failed: ${error.message}`));
  }
  res.status(201).json(adminChatDetailJson(adminChatRow(row.id)));
});

adminRouter.post("/admin/support/chats/:id/close", requireAdmin, requirePermission("support"), (req, res) => {
  const row = adminChatRow(req.params.id);
  db.prepare("UPDATE support_chat_threads SET status = 'RESOLVED', admin_unread = 0, updated_at = ? WHERE id = ?").run(
    now(),
    row.id,
  );
  res.json(adminChatDetailJson(adminChatRow(row.id)));
});

/* ----------------------------------------------------------------- staff */

// A full admin has every permission. A staff account has a shorter list.
function adminHasEvery(actor, permissions) {
  return permissions.every((item) => actor.permissions.includes(item));
}

function storedPermissions(row) {
  return row.permissions ? JSON.parse(row.permissions) : adminPermissions;
}

function cleanPermissions(value) {
  return (Array.isArray(value) ? value : []).filter((item) => adminPermissions.includes(item));
}

adminRouter.get("/admin/staff", requireAdmin, requirePermission("staff"), (req, res) => {
  const rows = db
    .prepare("SELECT * FROM admins WHERE id != ? ORDER BY created_at")
    .all(req.admin._id);
  res.json(
    rows.map((row) => ({
      _id: row.id,
      email: row.email,
      name: row.name,
      adminPermissions: row.permissions ? JSON.parse(row.permissions) : null,
      disabled: Boolean(row.disabled),
      createdAt: row.created_at,
    })),
  );
});

adminRouter.post("/admin/staff", requireAdmin, requirePermission("staff"), (req, res) => {
  const body = req.body ?? {};
  const email = String(body.email ?? "").trim().toLowerCase();
  const password = String(body.password ?? "");
  if (!/^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(email)) throw bad("Enter a valid email address.");
  if (password.length < 8) throw bad("Password must be at least 8 characters.");
  if (db.prepare("SELECT id FROM admins WHERE email = ?").get(email)) {
    throw bad("This email already has admin access.");
  }
  const permissions = cleanPermissions(body.permissions);
  if (!adminHasEvery(req.admin, permissions)) {
    throw new HttpError(403, "You cannot grant permissions you do not have.");
  }
  const id = newId();
  db.prepare(
    "INSERT INTO admins (id, email, name, password_hash, permissions, created_at) VALUES (?, ?, ?, ?, ?, ?)",
  ).run(
    id,
    email,
    String(body.name ?? "").trim() || null,
    bcrypt.hashSync(password, 10),
    JSON.stringify(permissions),
    now(),
  );
  res.status(201).json({
    _id: id,
    email,
    name: String(body.name ?? "").trim() || null,
    adminPermissions: permissions,
    disabled: false,
    createdAt: now(),
  });
});

adminRouter.patch("/admin/staff/:id", requireAdmin, requirePermission("staff"), (req, res) => {
  const row = db.prepare("SELECT * FROM admins WHERE id = ?").get(req.params.id);
  if (!row) throw new HttpError(404, "Staff member not found.");
  const body = req.body ?? {};
  if (row.id === req.admin._id) throw bad("You cannot change your own access here.");
  if (!adminHasEvery(req.admin, storedPermissions(row))) {
    throw new HttpError(403, "You cannot change an admin who has permissions you do not have.");
  }
  const nextPermissions = cleanPermissions(body.permissions);
  if (body.permissions !== undefined && !adminHasEvery(req.admin, nextPermissions)) {
    throw new HttpError(403, "You cannot grant permissions you do not have.");
  }
  db.prepare("UPDATE admins SET disabled = ?, permissions = ? WHERE id = ?").run(
    body.disabled !== undefined ? (body.disabled ? 1 : 0) : row.disabled,
    body.permissions !== undefined ? JSON.stringify(nextPermissions) : row.permissions,
    row.id,
  );
  if (body.disabled) db.prepare("DELETE FROM admin_sessions WHERE admin_id = ?").run(row.id);
  res.status(204).end();
});

adminRouter.delete("/admin/staff/:id", requireAdmin, requirePermission("staff"), (req, res) => {
  if (req.params.id === req.admin._id) throw bad("You cannot delete your own account.");
  const row = db.prepare("SELECT * FROM admins WHERE id = ?").get(req.params.id);
  if (!row) throw new HttpError(404, "Staff member not found.");
  if (!adminHasEvery(req.admin, storedPermissions(row))) {
    throw new HttpError(403, "You cannot delete an admin who has permissions you do not have.");
  }
  db.prepare("DELETE FROM admin_sessions WHERE admin_id = ?").run(row.id);
  db.prepare("DELETE FROM admins WHERE id = ?").run(row.id);
  res.status(204).end();
});

/* -------------------------------------------------------- app releases */

adminRouter.get("/admin/app-releases", requireAdmin, requirePermission("appUpdate"), (_req, res) => {
  res.json(db.prepare("SELECT * FROM app_releases ORDER BY version_code DESC").all().map(appReleaseJson));
});

const DEFAULT_APK_MAX_BYTES = 200 * 1024 * 1024;
const ZIP_MAGIC = Buffer.from([0x50, 0x4b, 0x03, 0x04]);

function apkMaxBytes() {
  const value = Number(process.env.MAX_APK_BYTES);
  return Number.isFinite(value) && value > 0 ? value : DEFAULT_APK_MAX_BYTES;
}

// Only a plain .apk file name is allowed. No folders, no "..", no other extension.
function safeApkName(value) {
  const name = String(value ?? "app.apk").trim();
  if (name.includes("..")) return null;
  if (!/^[A-Za-z0-9][A-Za-z0-9._-]*\.apk$/i.test(name)) return null;
  return name;
}

adminRouter.post("/admin/app-releases/upload", requireAdmin, requirePermission("appUpdate"), (req, res) => {
  const versionCode = asInt(req.query.versionCode, 0);
  const versionName = String(req.query.versionName ?? "").trim();
  if (!versionCode || !versionName) throw bad("Version code and name are required.");
  const fileName = safeApkName(req.query.fileName);
  if (!fileName) throw bad("File name must be a simple .apk name.");
  const apkDir = path.resolve(process.env.DATA_DIR || path.join(process.cwd(), "data"), "apk");
  fs.mkdirSync(apkDir, { recursive: true });
  const target = path.resolve(apkDir, fileName);
  if (path.dirname(target) !== apkDir) throw bad("File name must be a simple .apk name.");
  const maxBytes = apkMaxBytes();
  const declared = Number(req.headers["content-length"]);
  if (Number.isFinite(declared) && declared > maxBytes) {
    throw new HttpError(413, "APK is too large.");
  }

  // Stream to a temp file so a big upload never sits in memory. The file and the
  // database row are kept only when the whole upload is valid.
  const temp = path.join(apkDir, `.upload-${newId()}.part`);
  const out = fs.createWriteStream(temp);
  const hash = crypto.createHash("sha256");
  let size = 0;
  let magic = Buffer.alloc(0);
  let settled = false;

  const stop = (status, message) => {
    if (settled) return;
    settled = true;
    // Remove the temp file only after the stream has closed its file handle.
    const finish = () => {
      fs.rm(temp, { force: true }, () => {
        if (!res.headersSent) res.status(status).json({ error: message });
      });
    };
    if (out.closed) finish();
    else {
      out.once("close", finish);
      out.destroy();
    }
    req.resume();
  };

  req.on("data", (chunk) => {
    if (settled) return;
    size += chunk.length;
    if (size > maxBytes) {
      stop(413, "APK is too large.");
      return;
    }
    if (magic.length < 4) magic = Buffer.concat([magic, chunk.subarray(0, 4 - magic.length)]);
    hash.update(chunk);
    if (!out.write(chunk)) req.pause();
  });
  out.on("drain", () => {
    if (!settled) req.resume();
  });
  out.on("error", () => stop(500, "Could not save the APK on the server."));
  req.on("error", () => stop(400, "Upload failed."));
  req.on("aborted", () => stop(400, "Upload was cancelled."));
  req.on("end", () => {
    if (settled) return;
    if (magic.length < 4 || !magic.equals(ZIP_MAGIC)) {
      stop(400, "File is not a valid Android APK.");
      return;
    }
    out.end(() => {
      if (settled) return;
      settled = true;
      try {
        fs.renameSync(temp, target);
      } catch {
        fs.rm(temp, { force: true }, () => {});
        if (!res.headersSent) res.status(500).json({ error: "Could not save the APK on the server." });
        return;
      }
      const sha256 = hash.digest("hex");
      const id = newId();
      db.prepare("UPDATE app_releases SET active = 0").run();
      db.prepare(
        `INSERT INTO app_releases (id, version_code, version_name, release_notes, file_name,
          file_size_bytes, sha256, force_update, active, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, 1, ?)`,
      ).run(
        id,
        versionCode,
        versionName,
        String(req.query.releaseNotes ?? ""),
        fileName,
        size,
        sha256,
        req.query.forceUpdate === "true" ? 1 : 0,
        now(),
      );
      res.status(201).json({
        ...appReleaseJson(db.prepare("SELECT * FROM app_releases WHERE id = ?").get(id)),
        firebaseLive: pushConfigured(),
      });
      if (pushConfigured()) {
        sendPush({
          title: `New app update v${versionName}`,
          body: String(req.query.releaseNotes ?? "") || "Tap to install the new version.",
          data: { navigate_to: "app_update", version: versionName },
        }).catch(() => {});
      }
    });
  });
});

adminRouter.patch("/admin/app-releases/:id", requireAdmin, requirePermission("appUpdate"), (req, res) => {
  const row = db.prepare("SELECT * FROM app_releases WHERE id = ?").get(req.params.id);
  if (!row) throw new HttpError(404, "Release not found.");
  if (req.body?.active === true) {
    db.prepare("UPDATE app_releases SET active = 0").run();
  }
  db.prepare("UPDATE app_releases SET active = ? WHERE id = ?").run(
    req.body?.active !== undefined ? (req.body.active ? 1 : 0) : row.active,
    row.id,
  );
  res.json(appReleaseJson(db.prepare("SELECT * FROM app_releases WHERE id = ?").get(row.id)));
});

adminRouter.delete("/admin/app-releases/:id", requireAdmin, requirePermission("appUpdate"), (req, res) => {
  db.prepare("DELETE FROM app_releases WHERE id = ?").run(req.params.id);
  res.status(204).end();
});

/* -------------------------------------------------------- notifications */

adminRouter.get("/admin/notifications/status", requireAdmin, requirePermission("notifications"), (_req, res) => {
  res.json(pushStatus());
});


adminRouter.post("/admin/notifications", requireAdmin, requirePermission("notifications"), async (req, res, next) => {
  const title = String(req.body?.title ?? "").trim();
  const description = String(req.body?.description ?? "").trim();
  if (!title || !description) return next(bad("Enter a title and a message."));
  let titleTranslations = {};
  let bodyTranslations = {};
  try {
    [titleTranslations, bodyTranslations] = await Promise.all([translateAll(title), translateAll(description)]);
  } catch (error) {
    console.error(`notification translation failed: ${error.message}`);
  }
  db.prepare(
    "INSERT INTO notifications (id, user_id, title, body, read, created_at, title_translations, body_translations) VALUES (?, NULL, ?, ?, 0, ?, ?, ?)",
  ).run(
    newId(),
    title,
    description,
    now(),
    Object.keys(titleTranslations).length > 0 ? JSON.stringify(titleTranslations) : null,
    Object.keys(bodyTranslations).length > 0 ? JSON.stringify(bodyTranslations) : null,
  );
  if (!pushConfigured()) {
    return res.status(201).json({ firebaseLive: false, sent: 0, failed: 0, error: "FIREBASE_SERVICE_ACCOUNT_KEY is not set." });
  }
  return sendPush({ title, body: description, data: { navigate_to: "notifications" } })
    .then((push) =>
      res.status(201).json({
        firebaseLive: push.ok,
        sent: push.sent || 0,
        failed: push.failed || 0,
        error: push.error || "",
      }),
    )
    .catch(next);
});
