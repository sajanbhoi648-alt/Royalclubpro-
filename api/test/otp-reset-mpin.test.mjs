// Checks that Forgot MPIN changes the MPIN with a phone OTP and clears the MPIN lock.
// Run from the api folder: node --test
import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import express from "express";
import bcrypt from "bcryptjs";

const tempDir = fs.mkdtempSync(path.join(os.tmpdir(), "rcp-otp-mpin-"));
process.env.DATABASE_FILE = path.join(tempDir, "test.db");
process.env.OTP_DEBUG = "1";

const { db, newId, now } = await import("../src/db.js");
const { resetAllLimits } = await import("../src/rateLimit.js");
const { otpRouter } = await import("../src/otp.js");
const { legacyAppRoutes } = await import("../src/legacy.js");
const { appRouter } = await import("../src/routes/app.js");
const { HttpError } = await import("../src/http.js");

const app = express();
app.use(express.json());
app.use("/api", otpRouter);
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

// OTP_DEBUG prints the code to the log, so the test can read it.
const sentOtps = [];
const originalLog = console.log;
console.log = (...args) => {
  const line = args.join(" ");
  const match = line.match(/OTP for (\d+) is (\d{6})/);
  if (match) sentOtps.push({ phone: match[1], otp: match[2] });
  originalLog(...args);
};

test.after(() => {
  console.log = originalLog;
  server.close();
});
test.beforeEach(() => resetAllLimits());

const phone = "9222222222";
const easyPhone = "9222222223";
const password = "secret123";
const lockedUntil = new Date(Date.now() + 15 * 60 * 1000).toISOString();
db.prepare(
  "INSERT INTO users (id, phone, name, password_hash, mpin_hash, mpin_failed_attempts, mpin_locked_until, balance_paise, created_at) VALUES (?, ?, ?, ?, ?, 5, ?, 0, ?)",
).run(
  newId(),
  phone,
  "Forgot MPIN Member",
  bcrypt.hashSync(password, 4),
  bcrypt.hashSync("2580", 4),
  lockedUntil,
  now(),
);
db.prepare(
  "INSERT INTO users (id, phone, name, password_hash, mpin_hash, balance_paise, created_at) VALUES (?, ?, ?, ?, ?, 0, ?)",
).run(
  newId(),
  easyPhone,
  "Easy PIN Member",
  bcrypt.hashSync(password, 4),
  bcrypt.hashSync("2580", 4),
  now(),
);

async function requestOtp(targetPhone) {
  const res = await post("/otp_auth.php", { action: "forgot_mpin", phone: targetPhone });
  await new Promise((resolve) => setTimeout(resolve, 20));
  return { res, otp: sentOtps.filter((item) => item.phone === targetPhone).at(-1)?.otp };
}

test("Forgot MPIN changes the MPIN with OTP and clears the server lock", async () => {
  const unknown = await post("/otp_auth.php", { action: "forgot_mpin", phone: "9000000099" });
  assert.equal(unknown.status, 404);

  const { res: request, otp } = await requestOtp(phone);
  assert.equal(request.status, 200);
  assert.match((await request.json()).message, /OTP Sent/);
  assert.ok(otp, "OTP should be generated");

  const wrongOtp = await post("/otp_auth.php", {
    action: "reset_mpin",
    phone,
    otp: "000000",
    new_mpin: "4826",
  });
  assert.equal(wrongOtp.status, 401);

  const changed = await post("/otp_auth.php", {
    action: "reset_mpin",
    phone,
    otp,
    new_mpin: "4826",
  });
  assert.equal(changed.status, 200);
  assert.match((await changed.json()).message, /MPIN changed/);

  const row = db
    .prepare("SELECT mpin_hash, mpin_failed_attempts, mpin_locked_until FROM users WHERE phone = ?")
    .get(phone);
  assert.ok(row.mpin_hash && bcrypt.compareSync("4826", row.mpin_hash));
  assert.equal(row.mpin_failed_attempts, 0);
  assert.equal(row.mpin_locked_until, null);

  const login = await post("/auth/login", { phone, password });
  assert.equal(login.status, 200);
  const token = (await login.json()).accessToken;
  const oldMpin = await post("/session.php", { action: "verify_mpin", mpin: "2580" }, token);
  assert.equal(oldMpin.status, 401);
  const newMpin = await post("/session.php", { action: "verify_mpin", mpin: "4826" }, token);
  assert.equal(newMpin.status, 200);
});

test("Forgot MPIN rejects an easy new MPIN but keeps the same OTP for a retry", async () => {
  const { res: request, otp } = await requestOtp(easyPhone);
  assert.equal(request.status, 200);
  assert.ok(otp);

  const easy = await post("/otp_auth.php", {
    action: "reset_mpin",
    phone: easyPhone,
    otp,
    new_mpin: "1234",
  });
  assert.equal(easy.status, 400);
  assert.match((await easy.json()).error, /too easy/i);

  // The member corrects the MPIN with the same code: no new OTP is needed.
  const changed = await post("/otp_auth.php", {
    action: "reset_mpin",
    phone: easyPhone,
    otp,
    new_mpin: "4826",
  });
  assert.equal(changed.status, 200);
  assert.match((await changed.json()).message, /MPIN changed/);

  // The same code cannot be used again after the MPIN is saved.
  const reused = await post("/otp_auth.php", {
    action: "reset_mpin",
    phone: easyPhone,
    otp,
    new_mpin: "5826",
  });
  assert.equal(reused.status, 401);
  assert.match((await reused.json()).error, /expired|request a new OTP/i);

  const wrongOtp = await post("/otp_auth.php", {
    action: "reset_mpin",
    phone: easyPhone,
    otp: "123456",
    new_mpin: "12",
  });
  assert.equal(wrongOtp.status, 401);
});
