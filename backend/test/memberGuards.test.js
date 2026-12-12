import assert from "node:assert/strict";
import { test } from "node:test";
import { memberDepositGuard, memberWithdrawGuard } from "../src/store/adminFinanceStore.js";

/* Member side rules from the app spec (sections 7 and 8). */

test("a deposit inside the limit with a new UTR passes", () => {
  assert.equal(memberDepositGuard({ amount: 100, referenceCode: "123456789012" }), null);
});

test("a deposit outside the limit is refused", () => {
  assert.equal(memberDepositGuard({ amount: 50 }).status, 400);
  assert.equal(memberDepositGuard({ amount: 600000 }).status, 400);
  assert.equal(memberDepositGuard({ amount: "abc" }).status, 400);
});

test("a used UTR is refused with 409", () => {
  const guard = memberDepositGuard({
    amount: 500,
    referenceCode: "123456789012",
    duplicateReference: { id: "DEP1", status: "PENDING" }
  });
  assert.equal(guard.status, 409);
  assert.match(guard.message, /UTR/);
});

test("an empty UTR is not checked for duplicates", () => {
  assert.equal(
    memberDepositGuard({ amount: 500, referenceCode: "", duplicateReference: { id: "DEP1" } }),
    null
  );
});

test("a withdrawal with no other request in review passes", () => {
  assert.equal(memberWithdrawGuard({ amount: 500 }), null);
});

test("a withdrawal while another one is in review is refused", () => {
  const guard = memberWithdrawGuard({ amount: 500, hasPendingWithdrawal: true });
  assert.equal(guard.status, 409);
  assert.match(guard.message, /review/);
});

test("a withdrawal outside the limit is refused", () => {
  assert.equal(memberWithdrawGuard({ amount: 100 }).status, 400);
  assert.equal(memberWithdrawGuard({ amount: 900000 }).status, 400);
});
