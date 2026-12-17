// Checks rate limits on member login, admin login and phone OTP routes.
// Run from the api folder: node --test
import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import express from "express";
import bcrypt from "bcryptjs";

const tempDir = fs.mkdtempSync(path.join(os.tmpdir(), "rcp-rate-limit-"));
process.env.DATABASE_FILE = path.join(tempDir, "test.db");
process.env.OTP_DEBUG = "1";

const { db, newId, now } = await import("../src/db.js");
const { consume, enforceLimit, resetAllLimits, resetLimit } = await import("../src/rateLimit.js");
const { appRouter } = await import("../src/routes/app.js");
const { adminRouter } = await import("../src/routes/admin.js");
const { otpRouter } = await import("../src/otp.js");
const { HttpError } = await import("../src/http.js");

const app = express();
app.use(express.json());
app.use("/api", otpRouter);
app.use("/api", adminRouter);
app.use("/api", appRouter);
app.use((error, _req, res, _next) => {
  const status = error instanceof HttpError ? error.status : 500;
  res.status(status).json({ error: error.message });
});
const server = await new Promise((resolve) => {
  const s = app.listen(0, "127.0.0.1", () => resolve(s));
});
const base = `http://127.0.0.1:${server.address().port}/api`;

async function post(url, body, headers = {}) {
  return fetch(`${base}${url}`, {
    method: "POST",
    headers: { "content-type": "application/json", ...headers },
    body: JSON.stringify(body),
  });
}

test.after(() => server.close());
test.beforeEach(() => resetAllLimits());

const userPass = "secret123";
db.prepare(
  "INSERT INTO users (id, phone, name, password_hash, balance_paise, created_at) VALUES (?, ?, ?, ?, 0, ?)",
).run(newId(), "9000000001", "Member", bcrypt.hashSync(userPass, 4), now());

db.prepare(
  "INSERT INTO admins (id, email, name, password_hash, permissions, disabled, created_at) VALUES (?, ?, ?, ?, NULL, 0, ?)",
).run(newId(), "admin@test.local", "Admin", bcrypt.hashSync("adminpass1", 4), now());

test("limiter blocks after max hits and frees the key after reset", () => {
  assert.equal(consume("unit-key", 2, 60_000).allowed, true);
  assert.equal(consume("unit-key", 2, 60_000).allowed, true);
  const third = consume("unit-key", 2, 60_000);
  assert.equal(third.allowed, false);
  assert.ok(third.retryAfterSec >= 1);
  assert.throws(() => enforceLimit("unit-key", 2, 60_000, "Too many."), (error) => error.status === 429);
  resetLimit("unit-key");
  assert.equal(consume("unit-key", 2, 60_000).allowed, true);
});

test("member account locks for 15 minutes after 5 wrong passwords", async () => {
  for (let i = 0; i < 4; i += 1) {
    const res = await post("/auth/login", { phone: "9000000001", password: "wrong" });
    assert.equal(res.status, 401, `try ${i + 1}`);
  }
  const fifth = await post("/auth/login", { phone: "9000000001", password: "wrong" });
  assert.equal(fifth.status, 423);
  assert.match((await fifth.json()).error, /locked for 15 minutes/);
  const blocked = await post("/auth/login", { phone: "9000000001", password: userPass });
  assert.equal(blocked.status, 423);
  assert.match((await blocked.json()).error, /locked for 15 minutes/);
  const row = db.prepare("SELECT login_locked_until FROM users WHERE phone = ?").get("9000000001");
  const left = new Date(row.login_locked_until).getTime() - Date.now();
  assert.ok(left > 13 * 60 * 1000 && left <= 15 * 60 * 1000, "lock should be about 15 minutes");
  // Simulate the lock time passing.
  db.prepare("UPDATE users SET login_locked_until = ? WHERE phone = ?").run(
    new Date(Date.now() - 1000).toISOString(),
    "9000000001",
  );
  assert.equal((await post("/auth/login", { phone: "9000000001", password: userPass })).status, 200);
});

test("member login success resets the failed password counter and MPIN lock", async () => {
  db.prepare(
    "UPDATE users SET failed_login_attempts = 0, login_locked_until = NULL, mpin_locked_until = ? WHERE phone = ?",
  ).run(new Date().toISOString(), "9000000001");
  for (let i = 0; i < 4; i += 1) {
    assert.equal((await post("/auth/login", { phone: "9000000001", password: "wrong" })).status, 401);
  }
  assert.equal((await post("/auth/login", { phone: "9000000001", password: userPass })).status, 200);
  const row = db.prepare("SELECT failed_login_attempts, mpin_locked_until FROM users WHERE phone = ?").get("9000000001");
  assert.equal(row.failed_login_attempts, 0);
  assert.equal(row.mpin_locked_until, null);
  assert.equal((await post("/auth/login", { phone: "9000000001", password: "wrong" })).status, 401);
  assert.equal((await post("/auth/login", { phone: "9000000001", password: userPass })).status, 200);
});

test("member login is blocked after 30 tries from one IP", async () => {
  for (let i = 0; i < 30; i += 1) {
    const res = await post("/auth/login", { phone: `90000000${String(i).padStart(2, "0")}`, password: "x" });
    assert.equal(res.status, 401, `try ${i + 1}`);
  }
  const blocked = await post("/auth/login", { phone: "9000000099", password: "x" });
  assert.equal(blocked.status, 429);
});

test("a spoofed first X-Forwarded-For entry does not bypass the IP limit", async () => {
  for (let i = 0; i < 30; i += 1) {
    const res = await post(
      "/auth/login",
      { phone: `80000000${String(i).padStart(2, "0")}`, password: "x" },
      { "x-forwarded-for": `1.2.3.${i}, 9.9.9.9` },
    );
    assert.equal(res.status, 401, `try ${i + 1}`);
  }
  const blocked = await post(
    "/auth/login",
    { phone: "8000000099", password: "x" },
    { "x-forwarded-for": "5.6.7.8, 9.9.9.9" },
  );
  assert.equal(blocked.status, 429);
});

test("admin login is blocked after 5 wrong tries for one email", async () => {
  for (let i = 0; i < 5; i += 1) {
    const res = await post("/admin/login", { email: "admin@test.local", password: "wrong" });
    assert.equal(res.status, 401, `try ${i + 1}`);
  }
  const blocked = await post("/admin/login", { email: "admin@test.local", password: "adminpass1" });
  assert.equal(blocked.status, 429);
});

test("admin login is blocked after 10 tries from one IP", async () => {
  for (let i = 0; i < 10; i += 1) {
    const res = await post("/admin/login", { email: `other${i}@test.local`, password: "wrong" });
    assert.equal(res.status, 401, `try ${i + 1}`);
  }
  const blocked = await post("/admin/login", { email: "another@test.local", password: "wrong" });
  assert.equal(blocked.status, 429);
});

test("OTP requests are blocked after 10 sends from one IP", async () => {
  for (let i = 0; i < 10; i += 1) {
    const res = await post("/otp_auth.php", {
      action: "request_otp",
      phone: `77000000${String(i).padStart(2, "0")}`,
    });
    assert.equal(res.status, 200, `send ${i + 1}`);
  }
  const blocked = await post("/otp_auth.php", { action: "request_otp", phone: "7700000099" });
  assert.equal(blocked.status, 429);
});

test("OTP verify is blocked after 30 tries from one IP", async () => {
  for (let i = 0; i < 30; i += 1) {
    const res = await post("/otp_auth.php", {
      action: "verify_otp",
      phone: `66000000${String(i).padStart(2, "0")}`,
      otp: "000000",
    });
    assert.equal(res.status, 401, `try ${i + 1}`);
  }
  const blocked = await post("/otp_auth.php", {
    action: "verify_otp",
    phone: "6600000099",
    otp: "000000",
  });
  assert.equal(blocked.status, 429);
});
