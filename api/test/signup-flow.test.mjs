// Checks that an unfinished signup (phone verified, profile not saved) can ask for
// a new OTP and continues on the same account. Run from the api folder: node --test
import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import express from "express";

const tempDir = fs.mkdtempSync(path.join(os.tmpdir(), "rcp-signup-"));
process.env.DATABASE_FILE = path.join(tempDir, "test.db");
process.env.OTP_DEBUG = "1";

const { db } = await import("../src/db.js");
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

async function send(method, url, body, token) {
  return fetch(`${base}${url}`, {
    method,
    headers: {
      "content-type": "application/json",
      ...(token ? { authorization: `Bearer ${token}` } : {}),
    },
    body: body ? JSON.stringify(body) : undefined,
  });
}
const post = (url, body, token) => send("POST", url, body, token);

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

async function requestSignupOtp(phone) {
  const res = await post("/otp_auth.php", { action: "request_otp", phone, flow_type: "SIGNUP" });
  await new Promise((resolve) => setTimeout(resolve, 20));
  return { res, otp: sentOtps.filter((item) => item.phone === phone).at(-1)?.otp };
}

test("unfinished signup keeps the same account and does not block a retry", async () => {
  const phone = "9333333333";
  const { res: first, otp } = await requestSignupOtp(phone);
  assert.equal(first.status, 200);
  assert.ok(otp);

  const wrong = await post("/otp_auth.php", {
    action: "verify_otp",
    phone: `+91${phone}`,
    otp: "000000",
    flow_type: "SIGNUP",
  });
  assert.equal(wrong.status, 401);

  const verified = await post("/otp_auth.php", {
    action: "verify_otp",
    phone: `+91${phone}`,
    otp,
    flow_type: "SIGNUP",
  });
  assert.equal(verified.status, 200);
  const firstBody = await verified.json();
  assert.ok(firstBody.token, "signup OTP verify returns a session token");
  const row = db.prepare("SELECT id, signup_complete FROM users WHERE phone = ?").get(phone);
  assert.equal(Number(row.signup_complete), 0, "account stays open until the profile is saved");

  // The member leaves the app and starts signup again with the same number.
  const { res: retry, otp: secondOtp } = await requestSignupOtp(phone);
  assert.equal(retry.status, 200, "an unfinished signup can request a fresh OTP");
  assert.ok(secondOtp);
  const again = await post("/otp_auth.php", {
    action: "verify_otp",
    phone,
    otp: secondOtp,
    flow_type: "SIGNUP",
  });
  assert.equal(again.status, 200);
  const againBody = await again.json();
  assert.equal(againBody.id ?? againBody._id, row.id, "same account is reused, no duplicate");

  // Password login is not ready before the profile password is saved.
  const earlyLogin = await post("/auth/login", { phone, password: "secret123" });
  assert.equal(earlyLogin.status, 401);

  const saved = await send(
    "PATCH",
    "/me",
    {
      name: "Retry Member",
      pincode: "400001",
      city: "Mumbai",
      state: "Maharashtra",
      password: "secret123",
    },
    againBody.token,
  );
  assert.equal(saved.status, 200);
  assert.equal(
    Number(db.prepare("SELECT signup_complete FROM users WHERE id = ?").get(row.id).signup_complete),
    1,
  );

  // Now the number is a real account: signup is blocked and login works.
  const blocked = await post("/otp_auth.php", {
    action: "request_otp",
    phone,
    flow_type: "SIGNUP",
  });
  assert.equal(blocked.status, 409);
  const login = await post("/auth/login", { phone, password: "secret123" });
  assert.equal(login.status, 200);
});
