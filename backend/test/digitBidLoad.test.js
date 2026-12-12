import assert from "node:assert/strict";
import { after, before, test } from "node:test";
import express from "express";
import { registerAdminPanelRoutes } from "../src/http/adminPanelApi.js";

/* Drives the General Markets Record route with a small fake database. */

const calls = [];

const totals = {
  jodi: "150.00",
  half_sangam_a: "20.00",
  half_sangam_b: "30.00",
  full_sangam: "40.00",
  single_digit: "500.00",
  single_pana: "200.00",
  double_pana: "100.00",
  triple_pana: "50.00",
  total_bids: 17,
  total_amount: "1090.00"
};

function buildApp() {
  const store = {
    pool: {
      query(text, params = []) {
        calls.push({ text: text.replace(/\s+/g, " ").trim(), params });
        if (/SELECT market_name FROM markets/i.test(text)) {
          return { rows: params[0] === "mkt-1" ? [{ market_name: "SRIDEVI" }] : [] };
        }
        return { rows: [totals] };
      }
    },
    async recordAdminAudit() {}
  };
  const app = express();
  app.use(express.json());
  const asyncHandler = (fn) => (req, res, next) => Promise.resolve(fn(req, res, next)).catch(next);
  registerAdminPanelRoutes(app, {
    store,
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
  const app = buildApp();
  await new Promise((resolve) => {
    server = app.listen(0, "127.0.0.1", () => {
      baseUrl = `http://127.0.0.1:${server.address().port}`;
      resolve();
    });
  });
});

after(() => new Promise((resolve) => server.close(resolve)));

test("a market id is turned into the market name for the record", async () => {
  calls.length = 0;
  const res = await fetch(baseUrl + "/admin/digit-bid-load?date=2026-12-12&market=mkt-1&type=OPEN");
  const body = await res.json();

  assert.equal(res.status, 200);
  assert.equal(body.market, "SRIDEVI");
  assert.equal(body.date, "2026-12-12");
  assert.equal(body.marketTime, "OPEN");
  assert.equal(body.jodi, 150);
  assert.equal(body.singleDigit, 500);
  assert.equal(body.totalBids, 17);
  assert.equal(body.totalAmount, 1090);

  const sumQuery = calls.find((c) => /SUM\(CASE/i.test(c.text));
  assert.ok(sumQuery, "the totals query runs");
  assert.deepEqual(sumQuery.params, ["2026-12-12", "SRIDEVI", "OPEN"]);
  assert.match(sumQuery.text, /session_label, ''\)\) = \$3/);
});

test("without a market the record covers every market", async () => {
  calls.length = 0;
  const res = await fetch(baseUrl + "/admin/digit-bid-load?date=2026-12-12");
  const body = await res.json();

  assert.equal(res.status, 200);
  assert.equal(body.market, "All markets");
  assert.equal(body.marketTime, "ALL");
  const sumQuery = calls.find((c) => /SUM\(CASE/i.test(c.text));
  assert.deepEqual(sumQuery.params, ["2026-12-12", "", ""]);
});

test("an unknown market is rejected", async () => {
  const res = await fetch(baseUrl + "/admin/digit-bid-load?market=mkt-404");
  assert.equal(res.status, 404);
});

test("a bad market time is rejected", async () => {
  const res = await fetch(baseUrl + "/admin/digit-bid-load?type=wrong");
  assert.equal(res.status, 400);
});
