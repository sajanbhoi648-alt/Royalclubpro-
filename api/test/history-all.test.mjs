// Checks that the history endpoints return all rows when all=1 is passed,
// and stay capped at the latest 200 rows for the normal app screen load.
// Run from the api folder: node --test
import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import express from "express";

const tempDir = fs.mkdtempSync(path.join(os.tmpdir(), "rcp-history-all-"));
process.env.DATABASE_FILE = path.join(tempDir, "test.db");

const { db, newId, now } = await import("../src/db.js");
const { appRouter } = await import("../src/routes/app.js");
const { HttpError } = await import("../src/http.js");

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
const token = "history-test-token";
db.prepare(
  "INSERT INTO users (id, phone, name, password_hash, balance_paise, created_at) VALUES (?, ?, ?, ?, ?, ?)",
).run(userId, "9000000002", "History Member", "x", 100000, now());
db.prepare(
  `INSERT INTO user_sessions (id, user_id, access_token, refresh_token, created_at, expires_at)
   VALUES (?, ?, ?, ?, ?, ?)`,
).run(newId(), userId, token, "history-refresh-token", now(), new Date(Date.now() + 86400000).toISOString());

const TOTAL = 250;
const startMs = Date.parse("2026-01-01T00:00:00.000Z");
const insertBid = db.prepare(
  `INSERT INTO bids (id, slip_id, user_id, market_id, market_name, date, session, game, number,
    amount_paise, rate_numerator, rate_denominator, winning_paise, status, created_at)
   VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
);
const insertTx = db.prepare(
  `INSERT INTO transactions (id, user_id, amount_paise, previous_balance_paise, balance_after_paise,
    kind, direction, reference_id, particulars, created_at)
   VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
);
for (let i = 0; i < TOTAL; i++) {
  const stamp = new Date(startMs + i * 60000).toISOString();
  const date = stamp.slice(0, 10);
  insertBid.run(
    `bid-${i}`, `slip-${i}`, userId, "market-1", "Test Market", date, "open", "single", String(i % 10),
    1000, 9.5, 1, null, "pending", stamp,
  );
  insertTx.run(
    `tx-${i}`, userId, 1000, i * 1000, (i + 1) * 1000, "deposit", "credit",
    `dep-${i}`, "Test deposit", stamp,
  );
}

function authHeaders() {
  return { authorization: `Bearer ${token}` };
}

async function getJson(endpoint, headers = authHeaders()) {
  const res = await fetch(`${base}${endpoint}`, { headers });
  return { status: res.status, body: await res.json() };
}

test("bids without all keeps the latest 200 cap", async () => {
  const { status, body } = await getJson("/bids");
  assert.equal(status, 200);
  assert.equal(body.length, 200);
  assert.equal(body[0].id, "bid-249", "newest bid must be first");
});

test("bids with all=1 returns the full history", async () => {
  const { status, body } = await getJson("/bids?all=1");
  assert.equal(status, 200);
  assert.equal(body.length, TOTAL);
  assert.equal(body[0].id, "bid-249", "newest bid must be first");
  assert.equal(body[body.length - 1].id, "bid-0", "oldest bid must be present");
});

test("bids with all=true returns the full history", async () => {
  const { status, body } = await getJson("/bids?all=true");
  assert.equal(status, 200);
  assert.equal(body.length, TOTAL);
});

test("passbook without all keeps the latest 200 cap", async () => {
  const { status, body } = await getJson("/passbook");
  assert.equal(status, 200);
  assert.equal(body.length, 200);
  assert.equal(body[0].id, "tx-249", "newest entry must be first");
});

test("passbook with all=1 returns the full history", async () => {
  const { status, body } = await getJson("/passbook?all=1");
  assert.equal(status, 200);
  assert.equal(body.length, TOTAL);
  assert.equal(body[0].id, "tx-249", "newest entry must be first");
  assert.equal(body[body.length - 1].id, "tx-0", "oldest entry must be present");
});

test("all=1 still needs a signed-in member", async () => {
  const bids = await getJson("/bids?all=1", {});
  const passbook = await getJson("/passbook?all=1", {});
  assert.equal(bids.status, 401);
  assert.equal(passbook.status, 401);
});

test.after(() => {
  server.close();
  fs.rmSync(tempDir, { recursive: true, force: true });
});
