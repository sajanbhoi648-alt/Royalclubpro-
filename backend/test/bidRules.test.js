import test from "node:test";
import assert from "node:assert/strict";
import { bidRule, bidSide, settleDecision, evaluateBidWin, winningBidsForSession } from "../src/store/adminFinanceStore.js";

// Declared result used in most cases: open 128 (ank 1), close 359 (ank 7),
// so the jodi is 17.
const result = { openPanna: "128", jodi: "17", closePanna: "359" };

function bid(game_type, session_label, number_value) {
  return { game_type, session_label, number_value };
}

test("game tags map to the right rule", () => {
  assert.equal(bidRule("SINGLE"), "SINGLE");
  assert.equal(bidRule("Single Digit"), "SINGLE");
  assert.equal(bidRule("single_digit"), "SINGLE");
  assert.equal(bidRule("JODI"), "JODI");
  assert.equal(bidRule("TWINS"), "JODI");
  assert.equal(bidRule("RED-JODI"), "JODI");
  assert.equal(bidRule("TP"), "PANNA");
  assert.equal(bidRule("PANNA"), "PANNA");
  assert.equal(bidRule("SP MOTOR"), "PANNA");
  assert.equal(bidRule("CYCLE PATTI"), "PANNA");
  assert.equal(bidRule("SANGAM"), "SANGAM");
});

test("single digit bids win on their own session digit", () => {
  assert.equal(settleDecision({ bid: bid("SINGLE", "OPEN", "1"), ...result }).win, true);
  assert.equal(settleDecision({ bid: bid("SINGLE", "CLOSE", "7"), ...result }).win, true);
  assert.equal(settleDecision({ bid: bid("SINGLE", "OPEN", "7"), ...result }).win, false);
  assert.equal(settleDecision({ bid: bid("SINGLE", "CLOSE", "1"), ...result }).win, false);
});

test("single digit waits until its session is declared", () => {
  const openOnly = { openPanna: "128", jodi: "1*", closePanna: "***" };
  assert.equal(settleDecision({ bid: bid("SINGLE", "OPEN", "1"), ...openOnly }).ready, true);
  assert.equal(settleDecision({ bid: bid("SINGLE", "CLOSE", "7"), ...openOnly }).ready, false);
});

test("jodi waits for both sides and then matches", () => {
  assert.equal(settleDecision({ bid: bid("JODI", "FULL", "17"), ...result }).win, true);
  assert.equal(settleDecision({ bid: bid("JODI", "FULL", "71"), ...result }).win, false);
  const openOnly = { openPanna: "128", jodi: "1*", closePanna: "***" };
  assert.equal(settleDecision({ bid: bid("JODI", "FULL", "17"), ...openOnly }).ready, false);
});

test("twins and red jodi tags settle like jodi", () => {
  assert.equal(settleDecision({ bid: bid("TWINS", "FULL", "17"), ...result }).win, true);
  assert.equal(settleDecision({ bid: bid("TWINS", "FULL", "71"), ...result }).win, false);
  const twinResult = { openPanna: "118", jodi: "11", closePanna: "123" };
  assert.equal(settleDecision({ bid: bid("TWINS", "FULL", "11"), ...twinResult }).win, true);
  assert.equal(settleDecision({ bid: bid("RED-JODI", "FULL", "11"), ...twinResult }).win, true);
});

test("panna bids match the panna of their side only", () => {
  assert.equal(settleDecision({ bid: bid("PANNA", "OPEN", "128"), ...result }).win, true);
  assert.equal(settleDecision({ bid: bid("TP", "CLOSE", "359"), ...result }).win, true);
  assert.equal(settleDecision({ bid: bid("PANNA", "CLOSE", "128"), ...result }).win, false);
});

test("half sangam needs its panna plus the other side digit", () => {
  assert.equal(settleDecision({ bid: bid("SANGAM", "FULL", "128-7"), ...result }).win, true);
  assert.equal(settleDecision({ bid: bid("SANGAM", "FULL", "1-359"), ...result }).win, true);
  assert.equal(settleDecision({ bid: bid("SANGAM", "FULL", "128-1"), ...result }).win, false);
});

test("full sangam needs both pannas", () => {
  assert.equal(settleDecision({ bid: bid("SANGAM", "FULL", "128-359"), ...result }).win, true);
  assert.equal(settleDecision({ bid: bid("SANGAM", "FULL", "128-358"), ...result }).win, false);
  const openOnly = { openPanna: "128", jodi: "1*", closePanna: "***" };
  assert.equal(settleDecision({ bid: bid("SANGAM", "FULL", "128-359"), ...openOnly }).ready, false);
});

test("bid side is read from the session label", () => {
  assert.equal(bidSide("OPEN"), "OPEN");
  assert.equal(bidSide("close"), "CLOSE");
  assert.equal(bidSide("FULL"), "FULL");
  assert.equal(bidSide(""), "FULL");
});

test("evaluateBidWin keeps the old signature", () => {
  assert.equal(evaluateBidWin({ bid: bid("SINGLE", "OPEN", "1"), ...result }), true);
  assert.equal(evaluateBidWin({ bid: bid("SANGAM", "FULL", "128-7"), ...result }), true);
});

test("open session winners are only open-side bids", () => {
  const bids = [
    bid("SINGLE", "OPEN", "1"),
    bid("PANNA", "OPEN", "128"),
    bid("SINGLE", "OPEN", "7"),
    bid("SINGLE", "CLOSE", "7"),
    bid("JODI", "FULL", "17")
  ];
  const winners = winningBidsForSession({ bids, session: "OPEN", ...result });
  assert.equal(winners.length, 2);
  assert.deepEqual(
    winners.map((w) => w.number_value),
    ["1", "128"]
  );
});

test("close session winners include close-side and full-cycle bids", () => {
  const bids = [
    bid("SINGLE", "OPEN", "1"),
    bid("SINGLE", "CLOSE", "7"),
    bid("TP", "CLOSE", "359"),
    bid("JODI", "FULL", "17"),
    bid("JODI", "FULL", "71")
  ];
  const winners = winningBidsForSession({ bids, session: "CLOSE", ...result });
  assert.deepEqual(
    winners.map((w) => w.number_value),
    ["7", "359", "17"]
  );
});

test("close session waits while the open side is missing", () => {
  const bids = [bid("JODI", "FULL", "17"), bid("SINGLE", "CLOSE", "7")];
  const winners = winningBidsForSession({
    bids,
    session: "CLOSE",
    openPanna: "",
    jodi: "",
    closePanna: "359"
  });
  assert.deepEqual(
    winners.map((w) => w.number_value),
    ["7"]
  );
});

test("winningBidsForSession keeps an unknown game tag out of the winners", () => {
  const bids = [bid("MYSTERY", "OPEN", "1"), bid("SINGLE", "OPEN", "1")];
  const winners = winningBidsForSession({ bids, session: "OPEN", ...result });
  assert.equal(winners.length, 1);
});
