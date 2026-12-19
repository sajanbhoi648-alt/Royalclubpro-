// Checks that admin read routes require the matching permission and that
// sidebar badge counts are hidden from admins who cannot open that section.
// Run from the api folder: node --test
import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import express from "express";

const tempDir = fs.mkdtempSync(path.join(os.tmpdir(), "rcp-admin-perms-"));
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

function seedAdmin(email, permissions) {
  const id = newId();
  const token = `token-${id}`;
  db.prepare(
    "INSERT INTO admins (id, email, name, password_hash, permissions, disabled, created_at) VALUES (?, ?, ?, ?, ?, 0, ?)",
  ).run(id, email, email, "x", permissions === null ? null : JSON.stringify(permissions), now());
  db.prepare("INSERT INTO admin_sessions (id, admin_id, created_at, expires_at) VALUES (?, ?, ?, ?)").run(
    token,
    id,
    now(),
    new Date(Date.now() + 86400000).toISOString(),
  );
  return { id, token };
}

async function get(token, url) {
  return fetch(`${base}${url}`, {
    headers: token ? { cookie: `rc_admin=${token}` } : {},
  });
}

test.after(() => server.close());

// Seed rows so badge counts are non-zero.
db.prepare("INSERT INTO users (id, phone, name, password_hash, balance_paise, created_at) VALUES (?, ?, ?, ?, ?, ?)").run(
  newId(), "9000000001", "Member", "x", 0, now(),
);
db.prepare("INSERT INTO deposits (id, user_id, amount_paise, provider, status, created_at) VALUES (?, ?, ?, ?, 'processing', ?)").run(
  newId(), db.prepare("SELECT id FROM users LIMIT 1").get().id, 5000, "manual", now(),
);
db.prepare("INSERT INTO withdrawals (id, user_id, amount_paise, method, status, created_at) VALUES (?, ?, ?, ?, 'pending', ?)").run(
  newId(), db.prepare("SELECT id FROM users LIMIT 1").get().id, 5000, "upi", now(),
);
// Online gateway deposits confirm by themselves and must not count as pending approval.
db.prepare("INSERT INTO deposits (id, user_id, amount_paise, provider, status, created_at) VALUES (?, ?, ?, 'pay0', 'processing', ?)").run(
  newId(), db.prepare("SELECT id FROM users LIMIT 1").get().id, 9900, now(),
);

const full = seedAdmin("full@test.local", null);
const noPerms = seedAdmin("none@test.local", []);
const markets = seedAdmin("markets@test.local", ["markets"]);
const results = seedAdmin("results@test.local", ["results"]);
const notifications = seedAdmin("notify@test.local", ["notifications"]);
const usersOnly = seedAdmin("users@test.local", ["users"]);
const finance = seedAdmin("finance@test.local", ["transactions"]);

test("unauthenticated requests are refused", async () => {
  for (const url of ["/admin/markets", "/admin/results/history", "/admin/results/winners-preview", "/admin/notifications/status"]) {
    const res = await get(null, url);
    assert.equal(res.status, 401, url);
  }
});

test("markets list needs markets or results permission", async () => {
  assert.equal((await get(noPerms.token, "/admin/markets")).status, 403);
  assert.equal((await get(markets.token, "/admin/markets")).status, 200);
  assert.equal((await get(results.token, "/admin/markets")).status, 200);
  assert.equal((await get(full.token, "/admin/markets")).status, 200);
});

test("results history and winners preview need results permission", async () => {
  for (const url of ["/admin/results/history", "/admin/results/winners-preview"]) {
    assert.equal((await get(noPerms.token, url)).status, 403, url);
    assert.equal((await get(markets.token, url)).status, 403, url);
    assert.equal((await get(results.token, url)).status, 200, url);
    assert.equal((await get(full.token, url)).status, 200, url);
  }
});

test("notification push status needs notifications permission", async () => {
  assert.equal((await get(noPerms.token, "/admin/notifications/status")).status, 403);
  assert.equal((await get(notifications.token, "/admin/notifications/status")).status, 200);
  assert.equal((await get(full.token, "/admin/notifications/status")).status, 200);
});

test("sidebar badges hide counts the admin may not see", async () => {
  const all = await (await get(full.token, "/admin/sidebar-badges")).json();
  assert.deepEqual(all, { users: 1, deposits: 1, withdrawals: 1, support: 0 });

  const none = await (await get(noPerms.token, "/admin/sidebar-badges")).json();
  assert.deepEqual(none, { users: 0, deposits: 0, withdrawals: 0, support: 0 });

  const users = await (await get(usersOnly.token, "/admin/sidebar-badges")).json();
  assert.deepEqual(users, { users: 1, deposits: 0, withdrawals: 0, support: 0 });

  const money = await (await get(finance.token, "/admin/sidebar-badges")).json();
  assert.deepEqual(money, { users: 0, deposits: 1, withdrawals: 1, support: 0 });
});

test("dashboard pending counts skip auto gateway deposits", async () => {
  const res = await get(full.token, "/admin/dashboard");
  assert.equal(res.status, 200);
  const data = await res.json();
  assert.equal(data.pendingDeposits, 1);
  assert.equal(data.pendingDepositPaise, 5000);
  assert.equal(data.pendingWithdrawals, 1);
  assert.equal(data.pendingWithdrawalPaise, 5000);
});
