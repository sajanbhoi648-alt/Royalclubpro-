// Checks that the deposit history shows the true payment state:
// - payment not done -> Failed (not Pending)
// - payment done but not credited yet -> credited on the spot (Success)
// - payment still in progress -> Pending
// Run from the api folder: node --test
import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import http from "node:http";
import express from "express";

const tempDir = fs.mkdtempSync(path.join(os.tmpdir(), "rcp-deposit-status-"));
process.env.DATABASE_FILE = path.join(tempDir, "test.db");

// A fake Pay0 gateway. Each order answers the state kept in orderStates
// (PENDING by default), like a real unpaid payment page.
const orderStates = new Map();
const gateway = http.createServer((req, res) => {
  let raw = "";
  req.on("data", (chunk) => (raw += chunk));
  req.on("end", () => {
    const form = new URLSearchParams(raw);
    const orderId = form.get("order_id") || "";
    res.writeHead(200, { "content-type": "application/json" });
    if (String(req.url).includes("check-order-status")) {
      const state = orderStates.get(orderId) || "PENDING";
      res.end(
        JSON.stringify({
          status: true,
          result: { txnStatus: state, utr: state === "SUCCESS" ? `UTR-${orderId}` : "", amount: "200" },
        }),
      );
      return;
    }
    res.end(
      JSON.stringify({
        status: true,
        result: { payment_url: `https://pay.example/checkout/${orderId}`, orderid: orderId },
      }),
    );
  });
});
await new Promise((resolve) => gateway.listen(0, "127.0.0.1", resolve));
process.env.PAY0_API_KEY = "testkey123";
process.env.PAY0_BASE_URL = `http://127.0.0.1:${gateway.address().port}`;

const { db, newId, now, saveSettings } = await import("../src/db.js");
const { appRouter } = await import("../src/routes/app.js");
const { HttpError } = await import("../src/http.js");

saveSettings({ firstDepositBonusPercent: 0 });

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
test.after(() => {
  server.close();
  gateway.close();
  fs.rmSync(tempDir, { recursive: true, force: true });
});

let seq = 0;
const START_BALANCE = 100_000;
function makeUser() {
  seq += 1;
  const id = newId();
  const token = `deposit-status-token-${seq}`;
  db.prepare(
    "INSERT INTO users (id, phone, name, password_hash, balance_paise, created_at) VALUES (?, ?, ?, ?, ?, ?)",
  ).run(id, `90000001${String(seq).padStart(2, "0")}`, "Test Member", "x", START_BALANCE, now());
  db.prepare(
    "INSERT INTO user_sessions (id, user_id, access_token, refresh_token, created_at, expires_at) VALUES (?, ?, ?, ?, ?, ?)",
  ).run(newId(), id, token, `refresh-${seq}`, now(), new Date(Date.now() + 86400000).toISOString());
  return { id, token };
}

async function call(method, url, body, token) {
  const res = await fetch(`${base}${url}`, {
    method,
    headers: { "content-type": "application/json", authorization: `Bearer ${token}` },
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  return { status: res.status, body: await res.json() };
}

async function createOrder(user, amount = 200) {
  const res = await call("POST", "/payments/orders", { amount }, user.token);
  assert.equal(res.status, 201);
  return res.body.order.id;
}

const depositRow = (id) => db.prepare("SELECT * FROM deposits WHERE id = ?").get(id);
const balanceOf = (user) => db.prepare("SELECT balance_paise FROM users WHERE id = ?").get(user.id).balance_paise;

async function listDeposits(user) {
  const res = await call("GET", "/deposits", undefined, user.token);
  assert.equal(res.status, 200);
  return res.body;
}

test("closing the payment page without paying marks the deposit failed", async () => {
  const user = makeUser();
  const id = await createOrder(user);
  const res = await call("POST", `/payments/orders/${id}/cancel`, {}, user.token);
  assert.equal(res.status, 200);
  assert.equal(res.body.credited, false);
  assert.equal(res.body.order.status, "FAILED");
  assert.equal(depositRow(id).status, "failed");
  assert.equal(balanceOf(user), START_BALANCE);

  const list = await listDeposits(user);
  assert.equal(list.find((d) => d.id === id).status, "failed");
});

test("closing the payment page after a successful payment credits the wallet", async () => {
  const user = makeUser();
  const id = await createOrder(user);
  orderStates.set(id, "SUCCESS");
  const res = await call("POST", `/payments/orders/${id}/cancel`, {}, user.token);
  assert.equal(res.status, 200);
  assert.equal(res.body.credited, true);
  assert.equal(res.body.order.status, "PAID");
  assert.equal(depositRow(id).status, "paid");
  assert.equal(balanceOf(user), START_BALANCE + 20_000);
});

test("history marks an old unpaid order as failed", async () => {
  const user = makeUser();
  const id = await createOrder(user);
  db.prepare("UPDATE deposits SET created_at = ? WHERE id = ?").run(
    new Date(Date.now() - 10 * 60 * 1000).toISOString(),
    id,
  );
  const list = await listDeposits(user);
  assert.equal(list.find((d) => d.id === id).status, "failed");
  assert.equal(balanceOf(user), START_BALANCE);
});

test("a payment that just started stays pending", async () => {
  const user = makeUser();
  const id = await createOrder(user);
  const list = await listDeposits(user);
  assert.equal(list.find((d) => d.id === id).status, "processing");
  assert.equal(balanceOf(user), START_BALANCE);
});

test("history credits a payment that went through but was not added", async () => {
  const user = makeUser();
  const id = await createOrder(user);
  orderStates.set(id, "SUCCESS");
  const list = await listDeposits(user);
  assert.equal(list.find((d) => d.id === id).status, "paid");
  assert.equal(balanceOf(user), START_BALANCE + 20_000);
});

test("a failed order paid later is credited when history is opened again", async () => {
  const user = makeUser();
  const id = await createOrder(user);
  const cancel = await call("POST", `/payments/orders/${id}/cancel`, {}, user.token);
  assert.equal(cancel.body.order.status, "FAILED");
  orderStates.set(id, "SUCCESS");
  const list = await listDeposits(user);
  assert.equal(list.find((d) => d.id === id).status, "paid");
  assert.equal(balanceOf(user), START_BALANCE + 20_000);
});
