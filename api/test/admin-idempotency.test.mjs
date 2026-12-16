// Checks that the admin panel cannot approve or reject the same deposit or
// withdrawal twice with one Idempotency-Key.
// Run from the api folder: node --test
import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import express from "express";

const tempDir = fs.mkdtempSync(path.join(os.tmpdir(), "rcp-admin-idempotency-"));
process.env.DATABASE_FILE = path.join(tempDir, "test.db");

const { db, newId, now } = await import("../src/db.js");
const { appRouter } = await import("../src/routes/app.js");
const { adminRouter } = await import("../src/routes/admin.js");
const { HttpError } = await import("../src/http.js");

const app = express();
app.use(express.json());
app.use("/api", appRouter);
app.use("/api", adminRouter);
app.use((error, _req, res, _next) => {
  const status = error instanceof HttpError ? error.status : 500;
  res.status(status).json({ error: error.message });
});
const server = await new Promise((resolve) => {
  const s = app.listen(0, "127.0.0.1", () => resolve(s));
});
const base = `http://127.0.0.1:${server.address().port}/api`;

const userId = newId();
db.prepare(
  "INSERT INTO users (id, phone, name, password_hash, balance_paise, created_at) VALUES (?, ?, ?, ?, ?, ?)",
).run(userId, "9000000002", "Test Member", "x", 100000, now());

const adminId = newId();
const adminToken = "test-admin-session";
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

function balancePaise() {
  return db.prepare("SELECT balance_paise FROM users WHERE id = ?").get(userId).balance_paise;
}

test("a repeated deposit approval with the same key credits the wallet once", async () => {
  const depositId = newId();
  db.prepare(
    "INSERT INTO deposits (id, user_id, amount_paise, provider, status, created_at) VALUES (?, ?, ?, ?, 'processing', ?)",
  ).run(depositId, userId, 5000, "manual", now());

  const review = () =>
    fetch(`${base}/admin/deposits/${depositId}/review`, {
      method: "PATCH",
      headers: adminHeaders({ "Idempotency-Key": "adm-dep-1" }),
      body: JSON.stringify({ status: "paid" }),
    });

  const before = balancePaise();
  const first = await review();
  const afterFirst = balancePaise();
  const second = await review();
  const afterSecond = balancePaise();

  assert.equal(first.status, 200);
  assert.equal(second.status, 200);
  assert.ok(afterFirst > before, "the first approval must credit the wallet");
  assert.equal(afterSecond, afterFirst, "the second approval must not credit again");
});

test("the same review key with a different decision is refused", async () => {
  const depositId = newId();
  db.prepare(
    "INSERT INTO deposits (id, user_id, amount_paise, provider, status, created_at) VALUES (?, ?, ?, ?, 'processing', ?)",
  ).run(depositId, userId, 2000, "manual", now());

  const first = await fetch(`${base}/admin/deposits/${depositId}/review`, {
    method: "PATCH",
    headers: adminHeaders({ "Idempotency-Key": "adm-dep-2" }),
    body: JSON.stringify({ status: "paid" }),
  });
  const second = await fetch(`${base}/admin/deposits/${depositId}/review`, {
    method: "PATCH",
    headers: adminHeaders({ "Idempotency-Key": "adm-dep-2" }),
    body: JSON.stringify({ status: "failed" }),
  });

  assert.equal(first.status, 200);
  assert.equal(second.status, 409);
});

test("a repeated withdrawal approval with the same key debits the wallet once", async () => {
  const withdrawalId = newId();
  db.prepare(
    `INSERT INTO withdrawals (id, user_id, amount_paise, method, payment_details, status, created_at)
     VALUES (?, ?, ?, ?, ?, 'pending', ?)`,
  ).run(withdrawalId, userId, 3000, "upi", "{}", now());

  const accept = () =>
    fetch(`${base}/admin/withdrawals/${withdrawalId}/accept`, {
      method: "POST",
      headers: adminHeaders({ "Idempotency-Key": "adm-wd-1" }),
      body: JSON.stringify({}),
    });

  const before = balancePaise();
  const first = await accept();
  const afterFirst = balancePaise();
  const second = await accept();
  const afterSecond = balancePaise();

  assert.equal(first.status, 200);
  assert.equal(second.status, 200);
  assert.equal(before - afterFirst, 3000, "the first approval must debit once");
  assert.equal(afterSecond, afterFirst, "the second approval must not debit again");
  const row = db.prepare("SELECT status FROM withdrawals WHERE id = ?").get(withdrawalId);
  assert.equal(row.status, "approved");
});

test("a second decision on an already reviewed withdrawal is refused", async () => {
  const withdrawalId = newId();
  db.prepare(
    `INSERT INTO withdrawals (id, user_id, amount_paise, method, payment_details, status, created_at)
     VALUES (?, ?, ?, ?, ?, 'pending', ?)`,
  ).run(withdrawalId, userId, 2000, "upi", "{}", now());

  const first = await fetch(`${base}/admin/withdrawals/${withdrawalId}/accept`, {
    method: "POST",
    headers: adminHeaders({ "Idempotency-Key": "adm-wd-2" }),
    body: JSON.stringify({}),
  });
  const second = await fetch(`${base}/admin/withdrawals/${withdrawalId}/reject`, {
    method: "POST",
    headers: adminHeaders({ "Idempotency-Key": "adm-wd-3" }),
    body: JSON.stringify({}),
  });

  assert.equal(first.status, 200);
  assert.equal(second.status, 400);
  const row = db.prepare("SELECT status FROM withdrawals WHERE id = ?").get(withdrawalId);
  assert.equal(row.status, "approved");
});

test.after(() => {
  server.close();
  fs.rmSync(tempDir, { recursive: true, force: true });
});
