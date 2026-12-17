// Checks that MPIN is stored on the server and its 5-try lock is saved there too.
// Run from the api folder: node --test
import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import express from "express";
import bcrypt from "bcryptjs";

const tempDir = fs.mkdtempSync(path.join(os.tmpdir(), "rcp-mpin-lock-"));
process.env.DATABASE_FILE = path.join(tempDir, "test.db");

const { db, newId, now } = await import("../src/db.js");
const { resetAllLimits } = await import("../src/rateLimit.js");
const { legacyAppRoutes } = await import("../src/legacy.js");
const { appRouter } = await import("../src/routes/app.js");
const { HttpError } = await import("../src/http.js");

const app = express();
app.use(express.json());
app.use("/api", legacyAppRoutes);
app.use("/api", appRouter);
app.use((error, _req, res, _next) => {
  const status = error instanceof HttpError ? error.status : 500;
  res.status(status).json({ error: error.message });
});
const server = await new Promise((resolve) => {
  const s = app.listen(0, "127.0.0.1", () => resolve(s));
});
const base = `http://127.0.0.1:${server.address().port}/api`;

async function post(url, body, token) {
  return fetch(`${base}${url}`, {
    method: "POST",
    headers: {
      "content-type": "application/json",
      ...(token ? { authorization: `Bearer ${token}` } : {}),
    },
    body: JSON.stringify(body),
  });
}

test.after(() => server.close());
test.beforeEach(() => resetAllLimits());

const phone = "9111111111";
const password = "secret123";
db.prepare(
  "INSERT INTO users (id, phone, name, password_hash, balance_paise, created_at) VALUES (?, ?, ?, ?, 0, ?)",
).run(newId(), phone, "MPIN Member", bcrypt.hashSync(password, 4), now());

async function login() {
  const res = await post("/auth/login", { phone, password });
  assert.equal(res.status, 200);
  const body = await res.json();
  assert.ok(body.accessToken);
  return body.accessToken;
}

test("MPIN is saved on the server and easy PINs are rejected", async () => {
  const token = await login();
  const easy = await post("/session.php", { action: "set_mpin", mpin: "1234" }, token);
  assert.equal(easy.status, 400);
  assert.match((await easy.json()).error, /too easy/i);
  const bad = await post("/session.php", { action: "set_mpin", mpin: "12" }, token);
  assert.equal(bad.status, 400);
  const saved = await post("/session.php", { action: "set_mpin", mpin: "2580" }, token);
  assert.equal(saved.status, 200);
  const row = db.prepare("SELECT mpin_hash FROM users WHERE phone = ?").get(phone);
  assert.ok(row.mpin_hash && row.mpin_hash !== "2580", "MPIN must be hashed on the server");
  assert.ok(bcrypt.compareSync("2580", row.mpin_hash));
});

test("correct MPIN verifies on the server and returns a session", async () => {
  const token = await login();
  const res = await post("/session.php", { action: "verify_mpin", mpin: "2580" }, token);
  assert.equal(res.status, 200);
  const body = await res.json();
  assert.ok(body.accessToken, "verify_mpin should return a fresh access token");
});

test("MPIN locks on the server after 5 wrong tries and stays locked after re-login until password login", async () => {
  let token = await login();
  for (let i = 0; i < 4; i += 1) {
    const res = await post("/session.php", { action: "verify_mpin", mpin: "0000" }, token);
    assert.equal(res.status, 401, `try ${i + 1}`);
    assert.match((await res.json()).error, /Incorrect MPIN/);
  }
  const fifth = await post("/session.php", { action: "verify_mpin", mpin: "0000" }, token);
  assert.equal(fifth.status, 423);
  assert.match((await fifth.json()).error, /MPIN is locked/);
  const row = db.prepare("SELECT mpin_failed_attempts, mpin_locked_until FROM users WHERE phone = ?").get(phone);
  assert.ok(row.mpin_locked_until, "lock time must be saved in the database");
  assert.ok(row.mpin_failed_attempts >= 5);
  // Even the correct MPIN stays blocked while the server lock is on.
  const locked = await post("/session.php", { action: "verify_mpin", mpin: "2580" }, token);
  assert.equal(locked.status, 423);
  assert.match((await locked.json()).error, /MPIN is locked/);
  // Password login unlocks MPIN.
  token = await login();
  const unlocked = await post("/session.php", { action: "verify_mpin", mpin: "2580" }, token);
  assert.equal(unlocked.status, 200);
});

test("verify_mpin without a valid session is rejected", async () => {
  const res = await post("/session.php", { action: "verify_mpin", mpin: "2580" });
  assert.equal(res.status, 401);
});
