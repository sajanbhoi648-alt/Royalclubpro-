// Checks that deleting a player also removes the rows linked to that player.
// Run from the api folder: node --test
import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import express from "express";

const tempDir = fs.mkdtempSync(path.join(os.tmpdir(), "rcp-admin-delete-"));
process.env.DATABASE_FILE = path.join(tempDir, "test.db");

const { db, newId, now } = await import("../src/db.js");
const { adminRouter } = await import("../src/routes/admin.js");
const { HttpError } = await import("../src/http.js");

const app = express();
app.use(express.json());
app.use("/api", adminRouter);
app.use((error, _req, res, _next) => {
  const status = error instanceof HttpError ? error.status : 500;
  res.status(status).json({ error: error.message });
});
const server = await new Promise((resolve) => {
  const s = app.listen(0, "127.0.0.1", () => resolve(s));
});
const base = `http://127.0.0.1:${server.address().port}/api`;

test.after(() => {
  server.close();
  fs.rmSync(tempDir, { recursive: true, force: true });
});

const adminId = newId();
const token = `token-${adminId}`;
db.prepare(
  "INSERT INTO admins (id, email, name, password_hash, permissions, disabled, created_at) VALUES (?, ?, ?, ?, NULL, 0, ?)",
).run(adminId, "owner@test.local", "Owner", "x", now());
db.prepare("INSERT INTO admin_sessions (id, admin_id, created_at, expires_at) VALUES (?, ?, ?, ?)").run(
  token,
  adminId,
  now(),
  new Date(Date.now() + 86400000).toISOString(),
);

test("deleting a player removes linked rows and keeps other players", async () => {
  const userId = newId();
  const otherId = newId();
  for (const [id, phone] of [[userId, "9000000001"], [otherId, "9000000002"]]) {
    db.prepare(
      "INSERT INTO users (id, phone, name, password_hash, created_at) VALUES (?, ?, ?, 'x', ?)",
    ).run(id, phone, "Player", now());
    db.prepare(
      `INSERT INTO transactions (id, user_id, amount_paise, previous_balance_paise, balance_after_paise,
        kind, direction, created_at) VALUES (?, ?, 1000, 0, 1000, 'deposit', 'credit', ?)`,
    ).run(newId(), id, now());
    db.prepare(
      `INSERT INTO bids (id, slip_id, user_id, market_id, market_name, date, session, game, number,
        amount_paise, rate_numerator, rate_denominator, created_at)
       VALUES (?, 's1', ?, 'm1', 'Market', '2026-01-01', 'open', 'single', '1', 100, 9.5, 1, ?)`,
    ).run(newId(), id, now());
    db.prepare(
      "INSERT INTO deposits (id, user_id, amount_paise, created_at) VALUES (?, ?, 1000, ?)",
    ).run(newId(), id, now());
    db.prepare(
      "INSERT INTO withdrawals (id, user_id, amount_paise, method, created_at) VALUES (?, ?, 500, 'upi', ?)",
    ).run(newId(), id, now());
    db.prepare(
      "INSERT INTO user_sessions (id, user_id, access_token, refresh_token, created_at, expires_at) VALUES (?, ?, ?, ?, ?, ?)",
    ).run(newId(), id, `a-${id}`, `r-${id}`, now(), new Date(Date.now() + 86400000).toISOString());
    db.prepare(
      "INSERT INTO notifications (id, user_id, title, body, created_at) VALUES (?, ?, 'Hi', 'Body', ?)",
    ).run(newId(), id, now());
    db.prepare(
      "INSERT INTO support_tickets (id, user_id, subject, category, priority, message, created_at) VALUES (?, ?, 's', 'c', 'LOW', 'm', ?)",
    ).run(newId(), id, now());
    db.prepare(
      "INSERT INTO fcm_tokens (id, user_id, token, created_at) VALUES (?, ?, ?, ?)",
    ).run(newId(), id, `fcm-${id}`, now());
    db.prepare(
      "INSERT INTO user_status_logs (id, user_id, action, created_at) VALUES (?, ?, 'block', ?)",
    ).run(newId(), id, now());
  }
  // A referred member points at the deleted player.
  db.prepare("UPDATE users SET referred_by = ? WHERE id = ?").run(userId, otherId);

  const response = await fetch(`${base}/admin/users/${userId}`, {
    method: "DELETE",
    headers: { cookie: `rc_admin=${token}` },
  });
  assert.equal(response.status, 204);

  for (const table of [
    "transactions",
    "bids",
    "deposits",
    "withdrawals",
    "user_sessions",
    "notifications",
    "support_tickets",
    "fcm_tokens",
    "user_status_logs",
  ]) {
    const left = db.prepare(`SELECT COUNT(*) AS n FROM ${table} WHERE user_id = ?`).get(userId).n;
    const other = db.prepare(`SELECT COUNT(*) AS n FROM ${table} WHERE user_id = ?`).get(otherId).n;
    assert.equal(left, 0, `${table} rows for the deleted player are removed`);
    assert.equal(other, 1, `${table} rows for the other player stay`);
  }
  assert.equal(db.prepare("SELECT COUNT(*) AS n FROM users WHERE id = ?").get(userId).n, 0);
  assert.equal(db.prepare("SELECT referred_by FROM users WHERE id = ?").get(otherId).referred_by, null);
});
