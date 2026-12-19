// Checks account holder verification: UPI and bank checks return the bank
// registered name, are stored once (no double charge), and the admin sees the
// verified name next to the withdrawal request.
// Run from the api folder: node --test
import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import express from "express";

const tempDir = fs.mkdtempSync(path.join(os.tmpdir(), "rcp-account-verify-"));
process.env.DATABASE_FILE = path.join(tempDir, "test.db");
delete process.env.BILAPI_API_KEY;

const { db, newId, now } = await import("../src/db.js");
const { appRouter } = await import("../src/routes/app.js");
const { HttpError } = await import("../src/http.js");
const { withdrawalRequestJson } = await import("../src/serialize.js");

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
test.after(() => server.close());

const userId = newId();
const token = "verify-test-token";
db.prepare(
  "INSERT INTO users (id, phone, name, password_hash, balance_paise, created_at) VALUES (?, ?, ?, ?, ?, ?)",
).run(userId, "9000000013", "Verify Member", "x", 100000, now());
db.prepare(
  `INSERT INTO user_sessions (id, user_id, access_token, refresh_token, created_at, expires_at)
   VALUES (?, ?, ?, ?, ?, ?)`,
).run(newId(), userId, token, "verify-refresh-token", now(), new Date(Date.now() + 86400000).toISOString());

const auth = { authorization: `Bearer ${token}`, "content-type": "application/json" };
async function post(endpoint, body) {
  const res = await fetch(`${base}${endpoint}`, { method: "POST", headers: auth, body: JSON.stringify(body) });
  return { status: res.status, body: await res.json() };
}

// Fake BILAPI: never leaves the test process.
const realFetch = globalThis.fetch.bind(globalThis);
let bilapiCalls = 0;
let bilapiReply = {};
let bilapiStatus = 200;
globalThis.fetch = async (url, options) => {
  const target = String(url);
  if (target.startsWith("https://api.bilapi.com/")) {
    bilapiCalls += 1;
    const payload = bilapiReply[target.split("api.bilapi.com")[1]] ?? { success: false };
    return new Response(JSON.stringify(payload), {
      status: bilapiStatus,
      headers: { "content-type": "application/json" },
    });
  }
  return realFetch(url, options);
};
test.after(() => {
  globalThis.fetch = realFetch;
});

test("without an API key the check reports it is not set up", async () => {
  const res = await post("/bank/verify-upi", { upiId: "rahul@okhdfcbank" });
  assert.equal(res.status, 503);
  assert.match(res.body.error, /not set up/i);
});

test("bad UPI ID and bad account details are rejected before any call", async () => {
  assert.equal((await post("/bank/verify-upi", { upiId: "not-a-upi" })).status, 400);
  assert.equal((await post("/bank/verify-account", { accountNumber: "123", ifsc: "HDFC0001234" })).status, 400);
  assert.equal((await post("/bank/verify-account", { accountNumber: "123456789012", ifsc: "bad" })).status, 400);
});

test("UPI and bank checks return the holder name and are stored once", async () => {
  process.env.BILAPI_API_KEY = "test-key";
  bilapiReply = {
    "/v1/upi-verification-basic": {
      status_code: 200,
      success: true,
      message: "VPA verified",
      data: { vpa: "rahul@okhdfcbank", payee_name: "RAHUL SHARMA", is_valid: true },
    },
    "/v1/bank-verification-penny-drop": {
      status_code: 200,
      success: true,
      data: {
        account_number: "123456789012",
        ifsc: "HDFC0001234",
        account_holder_name: "RAHUL KUMAR SHARMA",
        name_match: true,
        account_status: "VALID",
        bank_name: "HDFC Bank",
      },
    },
  };
  const upi = await post("/bank/verify-upi", { upiId: "rahul@okhdfcbank" });
  assert.equal(upi.status, 200);
  assert.equal(upi.body.verified, true);
  assert.equal(upi.body.holderName, "RAHUL SHARMA");
  assert.equal(upi.body.bank, "HDFC Bank");
  assert.equal(bilapiCalls, 1);

  // Second call uses the stored result, so the wallet is not charged again.
  const again = await post("/bank/verify-upi", { upiId: "rahul@okhdfcbank" });
  assert.equal(again.body.holderName, "RAHUL SHARMA");
  assert.equal(bilapiCalls, 1);

  const bank = await post("/bank/verify-account", { accountNumber: "123456789012", ifsc: "HDFC0001234" });
  assert.equal(bank.status, 200);
  assert.equal(bank.body.verified, true);
  assert.equal(bank.body.holderName, "RAHUL KUMAR SHARMA");
  assert.equal(bank.body.bankName, "HDFC Bank");
  assert.equal(bilapiCalls, 2);

  const bankAgain = await post("/bank/verify-account", { accountNumber: "123456789012", ifsc: "HDFC0001234" });
  assert.equal(bankAgain.body.verified, true);
  assert.equal(bilapiCalls, 2);
});

test("an invalid UPI ID is reported as not verified", async () => {
  bilapiReply = {
    "/v1/upi-verification-basic": {
      status_code: 200,
      success: true,
      data: { vpa: "nouser@okicici", payee_name: "", is_valid: false },
    },
  };
  const res = await post("/bank/verify-upi", { upiId: "nouser@okicici" });
  assert.equal(res.status, 200);
  assert.equal(res.body.verified, false);
  assert.equal(res.body.holderName, "");
});

test("BILAPI error envelope and service problems are parsed correctly", async () => {
  // { error: true, message } with HTTP 200 is a normal "not verified" answer.
  bilapiStatus = 200;
  bilapiReply = {
    "/v1/upi-verification-basic": { error: true, message: "Invalid VPA" },
  };
  const bad = await post("/bank/verify-upi", { upiId: "wrong@okaxis" });
  assert.equal(bad.status, 200);
  assert.equal(bad.body.verified, false);

  // Empty wallet is our problem, not bad input: the app gets an error and stays silent.
  bilapiStatus = 402;
  bilapiReply = {
    "/v1/bank-verification-penny-drop": { error: true, message: "Insufficient wallet balance" },
  };
  const outage = await post("/bank/verify-account", { accountNumber: "987654321098", ifsc: "HDFC0001234" });
  assert.equal(outage.status, 502);
  bilapiStatus = 200;
});

test("a reply without the success flag but with status_code 200 is accepted", async () => {
  bilapiReply = {
    "/v1/upi-verification-basic": {
      status_code: 200,
      data: { vpa: "sita@oksbi", payee_name: "SITA DEVI", is_valid: true },
    },
  };
  const res = await post("/bank/verify-upi", { upiId: "sita@oksbi" });
  assert.equal(res.status, 200);
  assert.equal(res.body.verified, true);
  assert.equal(res.body.holderName, "SITA DEVI");
});

test("admin withdrawal request shows the verified name and UPI bank", () => {
  const row = {
    id: "wd-1",
    user_id: userId,
    amount_paise: 50000,
    method: "upi",
    payment_details: JSON.stringify({ upiId: "rahul@okhdfcbank", upiName: "Rahul" }),
    status: "pending",
    admin_note: "",
    reviewed_at: null,
    created_at: now(),
  };
  const json = withdrawalRequestJson(row);
  assert.equal(json.paymentDetails.verifiedName, "RAHUL SHARMA");
  assert.equal(json.paymentDetails.upiBank, "HDFC Bank");
  assert.ok(json.paymentDetails.verifiedAt);

  const bankRow = {
    ...row,
    id: "wd-2",
    method: "bank",
    payment_details: JSON.stringify({
      accountNumber: "123456789012",
      ifscCode: "HDFC0001234",
      accountHolder: "Rahul",
    }),
  };
  const bankJson = withdrawalRequestJson(bankRow);
  assert.equal(bankJson.paymentDetails.verifiedName, "RAHUL KUMAR SHARMA");
});
