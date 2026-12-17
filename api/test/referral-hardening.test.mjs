// Checks referral limits on signup: valid active referrer, unique code, daily
// bonus cap, signup rate limit, and masked phones in the referral list.
// Run from the api folder: node --test
import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import express from "express";

const tempDir = fs.mkdtempSync(path.join(os.tmpdir(), "rcp-referral-hardening-"));
process.env.DATABASE_FILE = path.join(tempDir, "test.db");

const { db, newId, now, saveSettings } = await import("../src/db.js");
const { appRouter } = await import("../src/routes/app.js");
const { HttpError } = await import("../src/http.js");
const { resetAllLimits } = await import("../src/rateLimit.js");
const { MAX_REFERRAL_BONUS_PER_DAY } = await import("../src/referrals.js");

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

test.beforeEach(() => resetAllLimits());
test.after(() => {
  server.close();
  fs.rmSync(tempDir, { recursive: true, force: true });
});

saveSettings({ referralBonusPaise: 5000 });

function makeUser(phone, code, { disabled = 0 } = {}) {
  const id = newId();
  db.prepare(
    `INSERT INTO users (id, phone, name, password_hash, referral_code, disabled, balance_paise, created_at)
     VALUES (?, ?, ?, 'x', ?, ?, 0, ?)`,
  ).run(id, phone, "Referrer", code, disabled, now());
  return id;
}

function signup(phone, referralCode) {
  return fetch(`${base}/auth/signup`, {
    method: "POST",
    headers: { "content-type": "application/json" },
    body: JSON.stringify({ phone, password: "secret123", name: "New Member", referralCode }),
  });
}

function balance(id) {
  return db.prepare("SELECT balance_paise FROM users WHERE id = ?").get(id).balance_paise;
}

function bonusCount(id) {
  return db
    .prepare("SELECT COUNT(*) AS n FROM transactions WHERE user_id = ? AND kind = 'bonus'")
    .get(id).n;
}

test("a valid referral code in lower case links the member and pays once", async () => {
  const referrerId = makeUser("9111111111", "RC111111");
  const response = await signup("9222222222", "rc111111");
  assert.equal(response.status, 201);
  const member = db.prepare("SELECT * FROM users WHERE phone = ?").get("9222222222");
  assert.equal(member.referred_by, referrerId);
  assert.equal(balance(referrerId), 5000);
  assert.equal(bonusCount(referrerId), 1);
  assert.equal(
    db.prepare("SELECT total_bonus_paise FROM users WHERE id = ?").get(referrerId).total_bonus_paise,
    5000,
    "bonus credit also counts in total_bonus_paise",
  );
  const row = db
    .prepare("SELECT reference_id FROM transactions WHERE user_id = ? AND kind = 'bonus'")
    .get(referrerId);
  assert.equal(row.reference_id, member.id, "bonus points at the new member id");
});

test("an unknown or badly formed referral code is ignored without an error", async () => {
  const referrerId = makeUser("9111111122", "RC222222");
  const unknown = await signup("9222222322", "RC999999");
  const bad = await signup("9222222422", "not-a-code");
  const empty = await signup("9222222522", "   ");
  for (const response of [unknown, bad, empty]) {
    assert.equal(response.status, 201);
  }
  for (const phone of ["9222222322", "9222222422", "9222222522"]) {
    const row = db.prepare("SELECT referred_by FROM users WHERE phone = ?").get(phone);
    assert.equal(row.referred_by, null);
  }
  assert.equal(balance(referrerId), 0);
  assert.equal(bonusCount(referrerId), 0);
});

test("a disabled referrer gets no bonus and no linked member", async () => {
  const referrerId = makeUser("9111111133", "RC333333", { disabled: 1 });
  const response = await signup("9222222333", "RC333333");
  assert.equal(response.status, 201);
  const member = db.prepare("SELECT referred_by FROM users WHERE phone = ?").get("9222222333");
  assert.equal(member.referred_by, null);
  assert.equal(balance(referrerId), 0);
});

test("the same phone number cannot refer its own new account", async () => {
  const referrerId = makeUser("+919111111144", "RC444444");
  const response = await signup("9111111144", "RC444444");
  assert.equal(response.status, 201);
  const member = db.prepare("SELECT referred_by FROM users WHERE phone = ?").get("9111111144");
  assert.equal(member.referred_by, null);
  assert.equal(balance(referrerId), 0);
});

test("one referrer earns bonus for at most the daily cap", async () => {
  const referrerId = makeUser("9111111155", "RC555555");
  for (let i = 0; i < MAX_REFERRAL_BONUS_PER_DAY; i++) {
    resetAllLimits();
    const response = await signup(`93${String(10000000 + i)}`, "RC555555");
    assert.equal(response.status, 201);
  }
  assert.equal(bonusCount(referrerId), MAX_REFERRAL_BONUS_PER_DAY);
  assert.equal(balance(referrerId), MAX_REFERRAL_BONUS_PER_DAY * 5000);

  resetAllLimits();
  const extra = await signup("9399999999", "RC555555");
  assert.equal(extra.status, 201);
  const member = db.prepare("SELECT referred_by FROM users WHERE phone = ?").get("9399999999");
  assert.equal(member.referred_by, referrerId, "the member is still linked to the referrer");
  assert.equal(bonusCount(referrerId), MAX_REFERRAL_BONUS_PER_DAY, "no bonus above the cap");
});

test("many signups from one IP are rate limited", async () => {
  for (let i = 0; i < 10; i++) {
    const response = await signup(`94${String(10000000 + i)}`, "");
    assert.equal(response.status, 201);
  }
  const blocked = await signup("9499999999", "");
  assert.equal(blocked.status, 429);
  assert.match((await blocked.json()).error, /signup/i);
});

test("new referral codes are valid and unique", async () => {
  const first = await signup("9511111111", "");
  const second = await signup("9522222222", "");
  assert.equal(first.status, 201);
  assert.equal(second.status, 201);
  const code1 = db.prepare("SELECT referral_code FROM users WHERE phone = ?").get("9511111111").referral_code;
  const code2 = db.prepare("SELECT referral_code FROM users WHERE phone = ?").get("9522222222").referral_code;
  assert.match(code1, /^RC[A-Z0-9]{6}$/);
  assert.match(code2, /^RC[A-Z0-9]{6}$/);
  assert.notEqual(code1, code2);
  assert.throws(() => makeUser("9533333333", code1), /UNIQUE/);
});

test("the referral list masks phone numbers", async () => {
  const referrerId = makeUser("9611111111", "RC666666");
  const member = await signup("9876543210", "RC666666");
  assert.equal(member.status, 201);
  const token = "test-referral-token";
  db.prepare(
    "INSERT INTO user_sessions (id, user_id, access_token, refresh_token, created_at, expires_at) VALUES (?, ?, ?, ?, ?, ?)",
  ).run(newId(), referrerId, token, "refresh-token", now(), new Date(Date.now() + 86400000).toISOString());

  const response = await fetch(`${base}/referrals/stats`, {
    headers: { authorization: `Bearer ${token}` },
  });
  assert.equal(response.status, 200);
  const body = await response.json();
  assert.equal(body.referredCount, 1);
  assert.equal(body.referredUsers[0].phone, "98******10");
  assert.equal(JSON.stringify(body).includes("9876543210"), false);
});
