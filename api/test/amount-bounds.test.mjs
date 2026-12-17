// Checks the absolute money limits and the amount parsing on money routes.
// Run from the api folder: node --test
import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import express from "express";

const tempDir = fs.mkdtempSync(path.join(os.tmpdir(), "rcp-amount-bounds-"));
process.env.DATABASE_FILE = path.join(tempDir, "test.db");

const { db, newId, now, defaultRateCard } = await import("../src/db.js");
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
test.after(() => server.close());

async function call(method, url, body, token, adminToken) {
  const headers = { "content-type": "application/json" };
  if (token) headers.authorization = `Bearer ${token}`;
  if (adminToken) headers.cookie = `rc_admin=${adminToken}`;
  return fetch(`${base}${url}`, {
    method,
    headers,
    body: body === undefined ? undefined : JSON.stringify(body),
  });
}

const userId = newId();
const userToken = "test-user-token";
db.prepare(
  "INSERT INTO users (id, phone, name, password_hash, balance_paise, created_at) VALUES (?, ?, ?, ?, ?, ?)",
).run(userId, "9000000005", "Member", "x", 100_000_000, now());
db.prepare(
  "INSERT INTO user_sessions (id, user_id, access_token, refresh_token, created_at, expires_at) VALUES (?, ?, ?, ?, ?, ?)",
).run(newId(), userId, userToken, "refresh-token", now(), new Date(Date.now() + 86400000).toISOString());

const adminId = newId();
const adminToken = "test-admin-session";
db.prepare(
  "INSERT INTO admins (id, email, name, password_hash, permissions, disabled, created_at) VALUES (?, ?, ?, ?, NULL, 0, ?)",
).run(adminId, "admin@test.local", "Admin", "x", now());
db.prepare(
  "INSERT INTO admin_sessions (id, admin_id, created_at, expires_at) VALUES (?, ?, ?, ?)",
).run(adminToken, adminId, now(), new Date(Date.now() + 86400000).toISOString());

const marketId = newId();
db.prepare(
  `INSERT INTO markets (id, slug, name, open_time, close_time, active, saturday_open, sunday_open,
    rate_card, min_paise, max_paise, cutoff_minutes, created_at)
   VALUES (?, ?, ?, '00:00', '23:59', 1, 1, 1, ?, 1000, 100000, 0, ?)`,
).run(marketId, "test-market", "Test Market", JSON.stringify(defaultRateCard), now());

test("a deposit with a non-numeric amount is rejected with 400", async () => {
  for (const body of [{ amount: "abc" }, { amountPaise: "xyz" }, {}, { amount: null }]) {
    const res = await call("POST", "/deposits", body, userToken);
    assert.equal(res.status, 400, JSON.stringify(body));
  }
});

test("a deposit above the absolute maximum is rejected", async () => {
  const res = await call("POST", "/deposits", { amountPaise: 50_000_001 }, userToken);
  assert.equal(res.status, 400);
  const body = await res.json();
  assert.match(body.error, /Maximum deposit/);
  const ok = await call("POST", "/deposits", { amountPaise: 50_000_000 }, userToken);
  assert.equal(ok.status, 201);
});

test("a payment order above the absolute maximum is rejected", async () => {
  const res = await call("POST", "/payments/orders", { amountPaise: 50_000_001 }, userToken);
  assert.equal(res.status, 400);
  assert.match((await res.json()).error, /Maximum deposit/);
});

test("a withdrawal with a non-numeric or too large amount is rejected", async () => {
  for (const body of [{ amount: "abc" }, { amountPaise: "xyz" }]) {
    const res = await call("POST", "/withdrawals", body, userToken);
    assert.equal(res.status, 400, JSON.stringify(body));
  }
  const tooBig = await call("POST", "/withdrawals", { amountPaise: 999_999_999 }, userToken);
  assert.equal(tooBig.status, 400);
});

test("withdrawal OTP rejects a non-numeric amount", async () => {
  const res = await call("POST", "/withdrawals/otp", { amount: "abc" }, userToken);
  assert.equal(res.status, 400);
});

test("a bid with a non-numeric amount is rejected with 400", async () => {
  for (const body of [
    { marketId, session: "close", game: "single", number: "5", amount: "abc" },
    { marketId, session: "close", game: "single", number: "5", amountPaise: "xyz" },
  ]) {
    const res = await call("POST", "/bids", body, userToken);
    assert.equal(res.status, 400, JSON.stringify(body));
  }
});

test("a bid above the absolute maximum is rejected even if the market allows it", async () => {
  db.prepare("UPDATE markets SET max_paise = ? WHERE id = ?").run(50_000_000, marketId);
  const res = await call("POST", "/bids", {
    marketId,
    session: "close",
    game: "single",
    number: "5",
    amountPaise: 10_000_001,
  }, userToken);
  assert.equal(res.status, 400);
  assert.match((await res.json()).error, /Maximum bid/);
  db.prepare("UPDATE markets SET max_paise = ? WHERE id = ?").run(100000, marketId);
});

test("a slip cannot hold more than 50 bids", async () => {
  const bids = Array.from({ length: 51 }, () => ({
    game: "single",
    number: "5",
    amountPaise: 1000,
    session: "close",
  }));
  const res = await call("POST", "/bids", { marketId, bids }, userToken);
  assert.equal(res.status, 400);
});

test("a valid bid still works", async () => {
  const res = await call("POST", "/bids", {
    marketId,
    session: "close",
    game: "single",
    number: "5",
    amountPaise: 1000,
  }, userToken);
  assert.equal(res.status, 201);
});

test("admin wallet adjustment has an upper limit", async () => {
  const blocked = await call("POST", `/admin/users/${userId}/wallet`, { amountPaise: 100_000_001 }, null, adminToken);
  assert.equal(blocked.status, 400);
  assert.match((await blocked.json()).error, /Maximum wallet adjustment/);
  const negative = await call("POST", `/admin/users/${userId}/wallet`, { amountPaise: -100_000_001 }, null, adminToken);
  assert.equal(negative.status, 400);
  const ok = await call("POST", `/admin/users/${userId}/wallet`, { amountPaise: 100_000_000 }, null, adminToken);
  assert.equal(ok.status, 200);
});

test("market bid limits are validated on update", async () => {
  const tooHigh = await call("PATCH", `/admin/markets/${marketId}`, { limits: { minPaise: 1000, maxPaise: 10_000_001 } }, null, adminToken);
  assert.equal(tooHigh.status, 400);
  const inverted = await call("PATCH", `/admin/markets/${marketId}`, { limits: { minPaise: 5000, maxPaise: 1000 } }, null, adminToken);
  assert.equal(inverted.status, 400);
  const tooLow = await call("PATCH", `/admin/markets/${marketId}`, { limits: { minPaise: 50, maxPaise: 1000 } }, null, adminToken);
  assert.equal(tooLow.status, 400);
  const ok = await call("PATCH", `/admin/markets/${marketId}`, { limits: { minPaise: 1000, maxPaise: 2000 } }, null, adminToken);
  assert.equal(ok.status, 200);
});

test("money settings are validated on save", async () => {
  const badMax = await call("PUT", "/admin/settings", { maxWithdrawalPaise: 1e15 }, null, adminToken);
  assert.equal(badMax.status, 400);
  const badDeposit = await call("PUT", "/admin/settings", { minDepositPaise: 0 }, null, adminToken);
  assert.equal(badDeposit.status, 400);
  const badOrder = await call(
    "PUT",
    "/admin/settings",
    { minWithdrawalPaise: 6000000, maxWithdrawalPaise: 5000000 },
    null,
    adminToken,
  );
  assert.equal(badOrder.status, 400);
  const textValue = await call("PUT", "/admin/settings", { referralBonusPaise: "lots" }, null, adminToken);
  assert.equal(textValue.status, 400);
  const ok = await call(
    "PUT",
    "/admin/settings",
    { minDepositPaise: 10000, maxWithdrawalPaise: 5000000, referralBonusPaise: 5000 },
    null,
    adminToken,
  );
  assert.equal(ok.status, 200);
});
