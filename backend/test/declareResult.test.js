import assert from "node:assert/strict";
import { after, before, test } from "node:test";
import express from "express";
import { registerAdminPanelRoutes } from "../src/http/adminPanelApi.js";

/* These tests drive the real admin route with a small fake database, so the
 * result engine is checked end to end without Postgres. */

const market = {
  id: "mkt-1",
  market_name: "ANMOL MORNING",
  open_result: "128",
  close_result: "---",
  result_display: "128 - 1* - ***",
  declared_at: "",
  is_open: true
};

const bids = [
  { id: "b1", user_id: "u1", member_id: "M-1", full_name: "Ravi", phone: "9000000001", session_label: "OPEN", game_type: "SINGLE", number_value: "1", amount: 100, multiplier: 9.5 },
  { id: "b2", user_id: "u2", member_id: "M-2", full_name: "Sita", phone: "9000000002", session_label: "OPEN", game_type: "PANNA", number_value: "128", amount: 50, multiplier: 140 },
  { id: "b3", user_id: "u3", member_id: "M-3", full_name: "Gita", phone: "9000000003", session_label: "OPEN", game_type: "SINGLE", number_value: "7", amount: 20, multiplier: 9.5 },
  { id: "b4", user_id: "u4", member_id: "M-4", full_name: "Rahul", phone: "9000000004", session_label: "CLOSE", game_type: "SINGLE", number_value: "7", amount: 10, multiplier: 9.5 }
];

function fakeDeps() {
  const writes = [];
  const store = {
    pool: {
      query(text, params = []) {
        if (/FROM markets WHERE id = \$1/i.test(text)) return { rows: [market] };
        if (/FROM bids b JOIN users/i.test(text)) return { rows: bids };
        writes.push({ text: text.replace(/\s+/g, " ").trim(), params });
        return { rows: [] };
      }
    },
    async recordAdminAudit() {},
    async adminBulkSettleMarketBids() {
      return { settledCount: 0, wonCount: 0, lostCount: 0, skippedCount: 0, totalPayout: 0 };
    }
  };
  return { store, writes };
}

function buildApp(deps) {
  const app = express();
  app.use(express.json());
  const asyncHandler = (fn) => (req, res, next) => Promise.resolve(fn(req, res, next)).catch(next);
  registerAdminPanelRoutes(app, {
    store: deps.store,
    requireAdminAuth: (req, _res, next) => {
      req.admin = { id: "adm-1", full_name: "Chief Admin" };
      next();
    },
    requireAdminRole: (_req, _res, next) => next(),
    asyncHandler,
    fcmService: null
  });
  app.use((err, _req, res, _next) => res.status(err.statusCode || 500).json({ message: err.message }));
  return app;
}

let server;
let baseUrl;

before(async () => {
  const deps = fakeDeps();
  const app = buildApp(deps);
  await new Promise((resolve) => {
    server = app.listen(0, "127.0.0.1", () => {
      baseUrl = `http://127.0.0.1:${server.address().port}`;
      resolve();
    });
  });
});

after(() => new Promise((resolve) => server.close(resolve)));

async function declare(body) {
  const res = await fetch(baseUrl + "/admin/markets/declare-result", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(body)
  });
  return { status: res.status, body: await res.json() };
}

test("preview lists winners and writes nothing", async () => {
  const deps = fakeDeps();
  const app = buildApp(deps);
  const local = await new Promise((resolve) => {
    const s = app.listen(0, "127.0.0.1", () => resolve(s));
  });
  const url = `http://127.0.0.1:${local.address().port}/admin/markets/declare-result`;
  const res = await fetch(url, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ marketId: "mkt-1", session: "OPEN", pana: "128", preview: true })
  });
  const body = await res.json();
  await new Promise((resolve) => local.close(resolve));

  assert.equal(res.status, 200);
  assert.equal(body.preview, true);
  assert.equal(body.resultDisplay, "128 - 1* - ***");
  assert.deepEqual(
    body.winners.map((w) => w.number),
    ["1", "128"]
  );
  assert.equal(body.winners[0].winAmount, 950);
  assert.deepEqual(deps.writes, []);
});

test("declaring a close result saves market, chart and history", async () => {
  const deps = fakeDeps();
  const app = buildApp(deps);
  const local = await new Promise((resolve) => {
    const s = app.listen(0, "127.0.0.1", () => resolve(s));
  });
  const url = `http://127.0.0.1:${local.address().port}/admin/markets/declare-result`;
  const res = await fetch(url, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ marketId: "mkt-1", session: "CLOSE", pana: "359", settle: false })
  });
  const body = await res.json();
  await new Promise((resolve) => local.close(resolve));

  assert.equal(res.status, 200);
  assert.equal(body.resultDisplay, "128 - 17 - 359");
  assert.deepEqual(
    body.winners.map((w) => w.number),
    ["7"]
  );
  const sql = deps.writes.map((w) => w.text);
  assert.ok(sql.some((q) => q.startsWith("UPDATE markets")));
  assert.ok(sql.some((q) => q.includes("INSERT INTO market_result_history")));
  assert.ok(sql.some((q) => q.includes("INSERT INTO market_chart_rows")));
});

test("a pana that is not three digits is rejected", async () => {
  const bad = await declare({ marketId: "mkt-1", session: "OPEN", pana: "12" });
  assert.equal(bad.status, 400);
  assert.match(bad.body.message, /3 digits/);
});

test("a missing market is rejected", async () => {
  const bad = await declare({ session: "OPEN", pana: "128" });
  assert.equal(bad.status, 400);
});
