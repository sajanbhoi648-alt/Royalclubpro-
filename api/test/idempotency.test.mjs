// Checks that the API stops a duplicate bid or withdrawal request.
// Run from the api folder: node --test
import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import http from "node:http";
import express from "express";

const tempDir = fs.mkdtempSync(path.join(os.tmpdir(), "rcp-idempotency-"));
process.env.DATABASE_FILE = path.join(tempDir, "test.db");

// A fake Pay0 gateway so payment order tests never call the real service.
let gatewayCalls = 0;
const gateway = http.createServer((_req, res) => {
  gatewayCalls += 1;
  res.writeHead(200, { "content-type": "application/json" });
  res.end(
    JSON.stringify({
      status: true,
      result: { payment_url: "https://pay.example/checkout", orderid: `gw-${gatewayCalls}` },
    }),
  );
});
await new Promise((resolve) => gateway.listen(0, "127.0.0.1", resolve));
process.env.PAY0_API_KEY = "testkey123";
process.env.PAY0_BASE_URL = `http://127.0.0.1:${gateway.address().port}`;

const { db, newId, now, defaultRateCard, saveSettings } = await import("../src/db.js");
const { appRouter } = await import("../src/routes/app.js");
const { istClock } = await import("../src/marketTime.js");
const { HttpError } = await import("../src/http.js");

// Settings: withdrawals open all day for the test.
saveSettings({ withdrawEnabled: true, withdrawalStart: "00:00", withdrawalEnd: "23:59" });

const app = express();
app.use(express.json());
app.use("/api", appRouter);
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
).run(userId, "9000000001", "Test Member", "x", 100000, now());
db.prepare(
  `INSERT INTO user_sessions (id, user_id, access_token, refresh_token, created_at, expires_at)
   VALUES (?, ?, ?, ?, ?, ?)`,
).run(newId(), userId, token, "test-refresh-token", now(), new Date(Date.now() + 86400000).toISOString());

// A market that is open right now: the window starts an hour ago and ends in an hour.
const clock = istClock();
const clockText = (minutes) => {
  const m = ((minutes % 1440) + 1440) % 1440;
  return `${String(Math.floor(m / 60)).padStart(2, "0")}:${String(m % 60).padStart(2, "0")}`;
};
const marketId = newId();
db.prepare(
  `INSERT INTO markets (id, slug, name, open_time, close_time, cutoff_minutes, active,
    saturday_open, sunday_open, rate_card, created_at)
   VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
).run(
  marketId,
  "test-market",
  "Test Market",
  clockText(clock.minutes - 60),
  clockText(clock.minutes + 60),
  0,
  1,
  1,
  1,
  JSON.stringify(defaultRateCard),
  now(),
);

const bidBody = {
  marketId,
  marketName: "Test Market",
  sessionLabel: "CLOSE",
  bids: [{ gameType: "single", number: "7", amount: 20, session: "CLOSE" }],
};

function authHeaders(extra = {}) {
  return {
    "content-type": "application/json",
    authorization: `Bearer ${token}`,
    ...extra,
  };
}

async function postBid(key, body = bidBody) {
  const res = await fetch(`${base}/bids`, {
    method: "POST",
    headers: authHeaders(key ? { "Idempotency-Key": key } : {}),
    body: JSON.stringify(body),
  });
  return { status: res.status, body: await res.json() };
}

function snapshot() {
  const user = db.prepare("SELECT balance_paise FROM users WHERE id = ?").get(userId);
  const slips = db.prepare("SELECT COUNT(DISTINCT slip_id) AS n FROM bids WHERE user_id = ?").get(userId).n;
  return { balancePaise: user.balance_paise, slips };
}

test("a repeated bid with the same key books only one slip", async () => {
  const before = snapshot();
  const first = await postBid("tap-1");
  const second = await postBid("tap-1");
  const after = snapshot();

  assert.equal(first.status, 201);
  assert.equal(second.status, 201);
  assert.equal(second.body.slipId, first.body.slipId);
  assert.equal(after.slips - before.slips, 1, "only one slip must be saved");
  assert.equal(before.balancePaise - after.balancePaise, 2000, "the stake must be taken once");
});

test("the same key with different bid details is refused", async () => {
  const before = snapshot();
  const first = await postBid("tap-2");
  const changed = {
    ...bidBody,
    bids: [{ gameType: "single", number: "8", amount: 20, session: "CLOSE" }],
  };
  const second = await postBid("tap-2", changed);
  const after = snapshot();

  assert.equal(first.status, 201);
  assert.equal(second.status, 409);
  assert.equal(after.slips - before.slips, 1);
  assert.equal(before.balancePaise - after.balancePaise, 2000);
});

test("a new tap with a new key books a new slip", async () => {
  const before = snapshot();
  const first = await postBid("tap-3");
  const second = await postBid("tap-4");
  const after = snapshot();

  assert.equal(first.status, 201);
  assert.equal(second.status, 201);
  assert.notEqual(second.body.slipId, first.body.slipId);
  assert.equal(after.slips - before.slips, 2);
  assert.equal(before.balancePaise - after.balancePaise, 4000);
});

test("a failed bid is not saved, so the same key can be tried again", async () => {
  const tooLow = { ...bidBody, bids: [{ gameType: "single", number: "7", amount: 1 }] };
  const failed = await postBid("tap-5", tooLow);
  const retried = await postBid("tap-5");

  assert.equal(failed.status, 400);
  assert.equal(retried.status, 201);
});

test("a member with a pending withdrawal cannot send a second one", async () => {
  db.prepare(
    `INSERT INTO withdrawals (id, user_id, amount_paise, method, payment_details, status, created_at)
     VALUES (?, ?, ?, ?, ?, 'pending', ?)`,
  ).run(newId(), userId, 5000, "upi", "{}", now());

  const res = await fetch(`${base}/withdrawals`, {
    method: "POST",
    headers: authHeaders({ "Idempotency-Key": "wd-1" }),
    body: JSON.stringify({ amount: 50, method: "upi", otp: "123456", destination: "test@upi" }),
  });
  const body = await res.json();

  assert.equal(res.status, 400);
  assert.match(body.error, /pending withdrawal/i);
});

async function postJson(path, key, body) {
  const res = await fetch(`${base}${path}`, {
    method: "POST",
    headers: authHeaders(key ? { "Idempotency-Key": key } : {}),
    body: JSON.stringify(body),
  });
  return { status: res.status, body: await res.json() };
}

function depositCount() {
  return db.prepare("SELECT COUNT(*) AS n FROM deposits WHERE user_id = ?").get(userId).n;
}

test("a repeated deposit request with the same key saves one deposit", async () => {
  const before = depositCount();
  const first = await postJson("/deposits", "dep-1", { amount: 100, provider: "manual" });
  const second = await postJson("/deposits", "dep-1", { amount: 100, provider: "manual" });
  const after = depositCount();

  assert.equal(first.status, 201);
  assert.equal(second.status, 201);
  assert.equal(second.body.id, first.body.id);
  assert.equal(after - before, 1, "only one deposit request must be saved");
});

test("the same key with different deposit details is refused", async () => {
  const before = depositCount();
  const first = await postJson("/deposits", "dep-2", { amount: 100, provider: "manual" });
  const second = await postJson("/deposits", "dep-2", { amount: 200, provider: "manual" });
  const after = depositCount();

  assert.equal(first.status, 201);
  assert.equal(second.status, 409);
  assert.equal(after - before, 1);
});

test("a new deposit tap with a new key saves a new deposit", async () => {
  const before = depositCount();
  const first = await postJson("/deposits", "dep-3", { amount: 100, provider: "manual" });
  const second = await postJson("/deposits", "dep-4", { amount: 100, provider: "manual" });
  const after = depositCount();

  assert.equal(first.status, 201);
  assert.equal(second.status, 201);
  assert.notEqual(second.body.id, first.body.id);
  assert.equal(after - before, 2);
});

test("a repeated payment order with the same key creates one order", async () => {
  const before = depositCount();
  const callsBefore = gatewayCalls;
  const first = await postJson("/payments/orders", "pay-1", { amount: 100 });
  const second = await postJson("/payments/orders", "pay-1", { amount: 100 });
  const after = depositCount();

  assert.equal(first.status, 201);
  assert.equal(second.status, 201);
  assert.equal(second.body.order.id, first.body.order.id);
  assert.equal(after - before, 1, "only one payment order must be saved");
  assert.equal(gatewayCalls - callsBefore, 1, "the gateway must be called once");
});

test("the same key with a different payment amount is refused", async () => {
  const before = depositCount();
  const callsBefore = gatewayCalls;
  const first = await postJson("/payments/orders", "pay-2", { amount: 100 });
  const second = await postJson("/payments/orders", "pay-2", { amount: 200 });
  const after = depositCount();

  assert.equal(first.status, 201);
  assert.equal(second.status, 409);
  assert.equal(after - before, 1);
  assert.equal(gatewayCalls - callsBefore, 1);
});

test.after(() => {
  server.close();
  gateway.close();
  fs.rmSync(tempDir, { recursive: true, force: true });
});
