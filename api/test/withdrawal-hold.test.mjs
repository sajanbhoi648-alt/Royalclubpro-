// Checks that a withdrawal request holds the money from the wallet at once,
// a rejection returns it, and an approval never debits it a second time.
// Run from the api folder: node --test
import test from "node:test";
import assert from "node:assert/strict";
import crypto from "node:crypto";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import express from "express";

const tempDir = fs.mkdtempSync(path.join(os.tmpdir(), "rcp-withdrawal-hold-"));
process.env.DATABASE_FILE = path.join(tempDir, "test.db");

const { db, newId, now, saveSettings, saveOtpChallenge } = await import("../src/db.js");
const { appRouter } = await import("../src/routes/app.js");
const { adminRouter } = await import("../src/routes/admin.js");
const { HttpError } = await import("../src/http.js");

saveSettings({ withdrawEnabled: true, withdrawalStart: "00:00", withdrawalEnd: "23:59", upiWithdrawEnabled: true });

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
const token = "test-access-token";
db.prepare(
  "INSERT INTO users (id, phone, name, password_hash, balance_paise, created_at) VALUES (?, ?, ?, ?, ?, ?)",
).run(userId, "9000000099", "Hold Test", "x", 100000, now());
db.prepare(
  `INSERT INTO user_sessions (id, user_id, access_token, refresh_token, created_at, expires_at)
   VALUES (?, ?, ?, ?, ?, ?)`,
).run(newId(), userId, token, "test-refresh-token", now(), new Date(Date.now() + 86400000).toISOString());

const adminId = newId();
const adminToken = "test-admin-session";
db.prepare(
  "INSERT INTO admins (id, email, name, password_hash, permissions, disabled, created_at) VALUES (?, ?, ?, ?, NULL, 0, ?)",
).run(adminId, "admin@test.local", "Test Admin", "x", now());
db.prepare(
  "INSERT INTO admin_sessions (id, admin_id, created_at, expires_at) VALUES (?, ?, ?, ?)",
).run(adminToken, adminId, now(), new Date(Date.now() + 86400000).toISOString());

const balancePaise = () => db.prepare("SELECT balance_paise FROM users WHERE id = ?").get(userId).balance_paise;
const txCount = (kind, direction) =>
  db
    .prepare("SELECT COUNT(*) AS n FROM transactions WHERE user_id = ? AND kind = ? AND direction = ?")
    .get(userId, kind, direction).n;

function putOtp(code, amountRupees) {
  saveOtpChallenge({
    scope: `withdraw:${userId}`,
    target: "hold@example.com",
    hash: crypto.createHash("sha256").update(code).digest("hex"),
    expires_at: Date.now() + 10 * 60 * 1000,
    attempts: 0,
    sent_at: Date.now(),
    flow_type: "WITHDRAW",
    meta: JSON.stringify({ amountPaise: amountRupees * 100 }),
  });
}

function requestWithdrawal(key, { amount, method, otp, destination }) {
  return fetch(`${base}/withdrawals`, {
    method: "POST",
    headers: {
      "content-type": "application/json",
      authorization: `Bearer ${token}`,
      "Idempotency-Key": key,
    },
    body: JSON.stringify({ amount, method, otp, destination }),
  });
}

function review(id, action, key) {
  return fetch(`${base}/admin/withdrawals/${id}/${action}`, {
    method: "POST",
    headers: { "content-type": "application/json", cookie: `rc_admin=${adminToken}`, "Idempotency-Key": key },
    body: JSON.stringify({}),
  });
}

let firstWithdrawalId = "";

test("a paused UPI withdrawal does not use up the email OTP", async () => {
  putOtp("123456", 500);
  saveSettings({ upiWithdrawEnabled: false });
  const blocked = await requestWithdrawal("wd-hold-1", {
    amount: 500,
    method: "upi",
    otp: "123456",
    destination: "hold@upi",
  });
  assert.equal(blocked.status, 400);
  assert.equal(balancePaise(), 100000, "no money may move on a refused request");
  saveSettings({ upiWithdrawEnabled: true });
});

test("a withdrawal request holds the money from the wallet at once", async () => {
  const res = await requestWithdrawal("wd-hold-2", {
    amount: 500,
    method: "upi",
    otp: "123456",
    destination: "hold@upi",
  });
  const body = await res.json();
  assert.equal(res.status, 201);
  firstWithdrawalId = body.id;
  assert.equal(balancePaise(), 50000, "₹500 must be held from a ₹1000 wallet");
  assert.equal(body.walletBalance, 500, "the reply carries the new balance");
  assert.equal(body.passbookEntry.balanceBefore, 1000);
  assert.equal(body.passbookEntry.balanceAfter, 500);
  const row = db.prepare("SELECT * FROM withdrawals WHERE id = ?").get(body.id);
  assert.equal(row.status, "pending");
  assert.equal(row.held_paise, 50000);
  assert.equal(txCount("withdrawal", "debit"), 1, "one wallet debit row must exist");
});

test("an approval does not debit the held money a second time", async () => {
  const res = await review(firstWithdrawalId, "accept", "adm-hold-1");
  assert.equal(res.status, 200);
  assert.equal(balancePaise(), 50000, "the wallet must stay at ₹500 after approval");
  assert.equal(txCount("withdrawal", "debit"), 1, "approval must not add another debit");
  const user = db.prepare("SELECT total_withdraw_paise FROM users WHERE id = ?").get(userId);
  assert.equal(user.total_withdraw_paise, 50000);
});

test("a rejection returns the held money to the wallet", async () => {
  putOtp("654321", 300);
  const created = await requestWithdrawal("wd-hold-3", {
    amount: 300,
    method: "upi",
    otp: "654321",
    destination: "hold@upi",
  });
  const body = await created.json();
  assert.equal(created.status, 201);
  assert.equal(balancePaise(), 20000);

  const rejected = await review(body.id, "reject", "adm-hold-2");
  assert.equal(rejected.status, 200);
  assert.equal(balancePaise(), 50000, "₹300 must come back to the wallet");
  assert.equal(txCount("refund", "credit"), 1);
  const row = db.prepare("SELECT status FROM withdrawals WHERE id = ?").get(body.id);
  assert.equal(row.status, "rejected");
});

test("an old pending withdrawal that never held money is debited on approval", async () => {
  const oldId = newId();
  db.prepare(
    `INSERT INTO withdrawals (id, user_id, amount_paise, method, payment_details, status, created_at)
     VALUES (?, ?, ?, ?, ?, 'pending', ?)`,
  ).run(oldId, userId, 10000, "upi", "{}", now());
  const before = balancePaise();
  const res = await review(oldId, "accept", "adm-hold-3");
  assert.equal(res.status, 200);
  assert.equal(before - balancePaise(), 10000, "the old pending row is debited once on approval");
});

test.after(() => {
  server.close();
  fs.rmSync(tempDir, { recursive: true, force: true });
});
