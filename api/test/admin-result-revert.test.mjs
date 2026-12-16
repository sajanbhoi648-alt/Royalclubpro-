// Checks that reverting a result does not crash when a winning bid belongs to
// a deleted member. The wallet write is skipped and the rest of the revert
// still completes. Declaring again must also skip the credit safely.
// Run from the api folder: node --test
import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import express from "express";

const tempDir = fs.mkdtempSync(path.join(os.tmpdir(), "rcp-admin-result-revert-"));
process.env.DATABASE_FILE = path.join(tempDir, "test.db");

const { db, newId, now, defaultRateCard } = await import("../src/db.js");
const { adminRouter } = await import("../src/routes/admin.js");
const { HttpError } = await import("../src/http.js");

const app = express();
app.use(express.json());
app.use("/api", adminRouter);
app.use((error, _req, res, _next) => {
  const status = error instanceof HttpError ? error.status : 500;
  res.status(status).json({ error: error instanceof HttpError ? error.message : "Server error." });
});
const server = await new Promise((resolve) => {
  const s = app.listen(0, "127.0.0.1", () => resolve(s));
});
const base = `http://127.0.0.1:${server.address().port}/api`;

const adminId = newId();
const adminToken = "revert-test-admin-session";
db.prepare(
  "INSERT INTO admins (id, email, name, password_hash, permissions, disabled, created_at) VALUES (?, ?, ?, ?, NULL, 0, ?)",
).run(adminId, "admin@test.local", "Test Admin", "x", now());
db.prepare(
  "INSERT INTO admin_sessions (id, admin_id, created_at, expires_at) VALUES (?, ?, ?, ?)",
).run(adminToken, adminId, now(), new Date(Date.now() + 86400000).toISOString());

function adminHeaders(extra = {}) {
  return {
    "content-type": "application/json",
    cookie: `rc_admin=${adminToken}`,
    ...extra,
  };
}

test("reverting a result skips the deleted member's winning bid and still completes", async () => {
  const marketId = newId();
  const date = "2026-12-16";
  db.prepare(
    `INSERT INTO markets (id, slug, name, open_time, close_time, cutoff_minutes, active,
      saturday_open, sunday_open, rate_card, created_at)
     VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
  ).run(marketId, "revert-test-market", "Revert Test Market", "10:00", "11:00", 0, 1, 1, 1, JSON.stringify(defaultRateCard), now());

  const resultId = newId();
  db.prepare(
    `INSERT INTO results (id, market_id, date, open_panna, line, created_at)
     VALUES (?, ?, ?, ?, ?, ?)`,
  ).run(resultId, marketId, date, "128", "***-*1-", now());

  // The member row is missing on purpose, like a deleted account.
  const deletedUserId = "deleted-user-id";
  const bidId = newId();
  db.prepare(
    `INSERT INTO bids (id, slip_id, user_id, market_id, market_name, date, session, game, number,
      amount_paise, rate_numerator, rate_denominator, winning_paise, status, created_at)
     VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'won', ?)`,
  ).run(bidId, newId(), deletedUserId, marketId, "Revert Test Market", date, "open", "single", "1", 1000, 9.5, 1, 9500, now());
  const notificationId = `win-${bidId}`;
  db.prepare(
    "INSERT INTO notifications (id, user_id, title, body, read, created_at) VALUES (?, ?, ?, ?, 0, ?)",
  ).run(notificationId, deletedUserId, "You Won ₹95", "Revert Test Market winning", now());

  const reverse = await fetch(`${base}/admin/results/reverse`, {
    method: "POST",
    headers: adminHeaders({ "Idempotency-Key": "revert-deleted-user-1" }),
    body: JSON.stringify({ marketId, date }),
  });
  const reverseBody = await reverse.json();

  assert.equal(reverse.status, 200, `revert must not fail: ${JSON.stringify(reverseBody)}`);
  assert.equal(reverseBody.deleted, true);
  assert.equal(db.prepare("SELECT id FROM results WHERE id = ?").get(resultId), undefined, "result row must be removed");
  const bidAfterRevert = db.prepare("SELECT status, winning_paise FROM bids WHERE id = ?").get(bidId);
  assert.equal(bidAfterRevert.status, "pending", "bid must go back to pending");
  assert.equal(bidAfterRevert.winning_paise, null);
  assert.equal(
    db.prepare("SELECT id FROM notifications WHERE id = ?").get(notificationId),
    undefined,
    "win notification must be removed",
  );

  // Declaring again settles the pending bid and calls credit for the missing
  // member. That credit must also be skipped without a server error.
  const declare = await fetch(`${base}/admin/results/declare`, {
    method: "POST",
    headers: adminHeaders({ "Idempotency-Key": "declare-deleted-user-1" }),
    body: JSON.stringify({ marketId, date, side: "open", panna: "128" }),
  });
  const declareBody = await declare.json();

  assert.equal(declare.status, 200, `declare must not fail: ${JSON.stringify(declareBody)}`);
  assert.equal(declareBody.noop, false);
  const bidAfterDeclare = db.prepare("SELECT status, winning_paise FROM bids WHERE id = ?").get(bidId);
  assert.equal(bidAfterDeclare.status, "won", "bid must settle as won without crashing");
  assert.equal(bidAfterDeclare.winning_paise, 9500);
});

test.after(() => {
  server.close();
  fs.rmSync(tempDir, { recursive: true, force: true });
});
