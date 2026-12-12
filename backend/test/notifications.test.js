import assert from "node:assert/strict";
import { test } from "node:test";
import {
  NOTIFICATION_TYPES,
  createNotificationService,
  groupFor,
  isQuietHours,
  planDelivery,
  priorityFor,
  renderNotification,
  validateNotificationText
} from "../src/services/notificationService.js";

/* Notification Spec v1.0 checks. */

test("priority follows the spec table", () => {
  assert.equal(priorityFor("deposit_approved"), "high");
  assert.equal(priorityFor("withdraw_processing"), "normal");
  assert.equal(priorityFor("offer"), "low");
  assert.equal(priorityFor("bet_won"), "high");
  assert.equal(priorityFor("bet_lost"), "low");
  assert.equal(priorityFor("security_alert"), "high");
});

test("every spec key has a group", () => {
  for (const key of Object.keys(NOTIFICATION_TYPES)) {
    assert.ok(["money", "game", "offer", "security", "system"].includes(groupFor(key)), key);
  }
  assert.equal(groupFor("deposit_approved"), "money");
  assert.equal(groupFor("referral_joined"), "offer");
});

test("deposit approved text shows the amount first", () => {
  const out = renderNotification("deposit_approved", {
    amount: 1500,
    utr_last4: "1234",
    balance: 4500
  });
  assert.equal(out.title, "Deposit approved");
  assert.equal(out.body, "₹1,500 added to your balance.");
  assert.match(out.inbox, /₹1,500/);
  assert.match(out.inbox, /1234/);
  assert.match(out.inbox, /₹4,500/);
});

test("a rejected message carries the admin reason", () => {
  const out = renderNotification("deposit_rejected", { amount: 500, reason: "UTR not found" });
  assert.match(out.body, /Reason: UTR not found/);
  assert.match(out.inbox, /UTR not found/);
});

test("withdrawal approved includes the reference", () => {
  const out = renderNotification("withdraw_approved", { amount: 2000, txn_ref: "UTR9988" });
  assert.equal(out.body, "₹2,000 sent to your bank. Ref: UTR9988");
});

test("a won bet says the amount in the title", () => {
  const out = renderNotification("bet_won", {
    win: 450,
    round_no: 881,
    result: "red",
    balance: 1200,
    amount: 100,
    choice: "red"
  });
  assert.equal(out.title, "You won ₹450");
  assert.match(out.body, /Round #881/);
});

test("the admin text limits are enforced", () => {
  assert.equal(validateNotificationText("Offer", "₹50 bonus added."), null);
  assert.match(validateNotificationText("", "body"), /title/i);
  assert.match(validateNotificationText("x".repeat(41), "body"), /40/);
  assert.match(validateNotificationText("Offer", "x".repeat(121)), /120/);
});

test("a long number in the text is refused", () => {
  assert.match(
    validateNotificationText("Payout", "Sent to account 1234567890123456"),
    /long number/i
  );
  assert.equal(validateNotificationText("Payout", "Sent to account ending 3456"), null);
});

test("more than one exclamation mark is refused", () => {
  assert.match(validateNotificationText("Win!", "You won!!"), /one exclamation/);
});

test("quiet hours cover 22:00 to 08:00", () => {
  assert.equal(isQuietHours(new Date("2026-12-12T23:30:00")), true);
  assert.equal(isQuietHours(new Date("2026-12-12T03:00:00")), true);
  assert.equal(isQuietHours(new Date("2026-12-12T12:00:00")), false);
  assert.equal(isQuietHours(new Date("2026-12-12T08:00:00")), false);
});

test("money and security cannot be switched off", () => {
  const money = planDelivery({
    type: "deposit_approved",
    priority: "high",
    prefs: { offers: false, game_results: false }
  });
  assert.equal(money.push, true);

  const game = planDelivery({ type: "bet_won", priority: "high", prefs: { game_results: false } });
  assert.equal(game.push, false);
  assert.equal(game.saveInbox, true);
  assert.equal(game.reason, "prefs-off");
});

test("quiet hours silence a normal push but keep a high one loud", () => {
  const night = new Date("2026-12-12T23:00:00");
  const normal = planDelivery({ type: "bet_won", priority: "normal", prefs: { quiet_hours: true }, now: night });
  assert.equal(normal.silent, true);
  assert.equal(normal.push, true);

  const high = planDelivery({ type: "deposit_approved", priority: "high", prefs: { quiet_hours: true }, now: night });
  assert.equal(high.silent, false);
});

test("five pushes in one hour block the sixth, money is exempt", () => {
  const full = planDelivery({ type: "round_started", priority: "low", pushesLastHour: 5 });
  assert.equal(full.push, false);
  assert.equal(full.reason, "rate-limit");

  const money = planDelivery({ type: "commission_credited", priority: "normal", pushesLastHour: 9 });
  assert.equal(money.push, true);
});

function fakePool(overrides = {}) {
  const calls = [];
  const pool = {
    calls,
    async query(sql, params = []) {
      calls.push({ sql, params });
      if (/SELECT id FROM notifications/.test(sql)) return { rows: overrides.duplicate ? [{ id: "NTF-DUP" }] : [] };
      if (/SELECT \* FROM notification_prefs/.test(sql)) return { rows: overrides.prefs ? [overrides.prefs] : [] };
      if (/COUNT\(\*\)::int/.test(sql)) return { rows: [{ count: overrides.pushesLastHour ?? 0 }] };
      if (/INSERT INTO notifications/.test(sql)) return { rows: [{ id: params[0] }], rowCount: 1 };
      return { rows: [], rowCount: 1 };
    }
  };
  return pool;
}

test("one event writes the inbox row and pushes the short body", async () => {
  const pool = fakePool();
  const pushes = [];
  const service = createNotificationService({
    pool,
    fcmService: {
      async sendToUser(args) {
        pushes.push(args);
        return { ok: true, sent: 1 };
      }
    },
    now: () => new Date("2026-12-12T10:00:00")
  });

  const result = await service.send({
    userId: "u1",
    type: "deposit_approved",
    payload: { amount: 500, utr: "ABCD1234", balance: 900, ref_id: "DEP1" },
    deliver: "await"
  });

  assert.equal(result.ok, true);
  const insert = pool.calls.find((call) => /INSERT INTO notifications/.test(call.sql));
  assert.ok(insert, "the inbox row must be written");
  assert.equal(insert.params[2], "deposit_approved");
  assert.equal(insert.params[3], "Deposit approved");
  assert.equal(insert.params[5], "₹500 added to your balance.");
  assert.equal(insert.params[7], "high");

  assert.equal(pushes.length, 1);
  assert.equal(pushes[0].title, "Deposit approved");
  assert.equal(pushes[0].body, "₹500 added to your balance.");
  assert.equal(pushes[0].data.type, "deposit_approved");
  assert.equal(pushes[0].data.deep_link, "wallet/ledger");

  const log = pool.calls.filter((call) => /INSERT INTO notification_log/.test(call.sql));
  assert.ok(log.length >= 2, "inbox and push are both logged");
});

test("a duplicate event in 60 seconds is skipped", async () => {
  const pool = fakePool({ duplicate: true });
  const pushes = [];
  const service = createNotificationService({
    pool,
    fcmService: { async sendToUser(args) { pushes.push(args); return { ok: true, sent: 1 }; } }
  });
  const result = await service.send({
    userId: "u1",
    type: "deposit_approved",
    payload: { amount: 500, ref_id: "DEP1" },
    deliver: "await"
  });
  assert.equal(result.skipped, true);
  assert.equal(result.reason, "duplicate");
  assert.equal(pushes.length, 0);
});

test("an unknown type is rejected", async () => {
  const service = createNotificationService({ pool: fakePool(), fcmService: null });
  await assert.rejects(
    () => service.send({ userId: "u1", type: "not_a_type" }),
    /Unknown notification type/
  );
});
