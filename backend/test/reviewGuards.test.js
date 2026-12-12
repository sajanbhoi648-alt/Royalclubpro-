import assert from "node:assert/strict";
import { test } from "node:test";
import {
  depositReviewGuard,
  isBlockedUser,
  withdrawalReviewGuard
} from "../src/store/adminFinanceStore.js";

/* Deposit and withdrawal review rules from the developer spec (sections 4, 5). */

test("a deposit approval passes with a positive amount and a free UTR", () => {
  assert.equal(
    depositReviewGuard({ action: "APPROVED", deposit: { amount: 100 }, duplicateUtr: false }),
    null
  );
});

test("a zero or negative deposit amount is refused", () => {
  assert.match(depositReviewGuard({ action: "APPROVED", deposit: { amount: 0 } }), /more than zero/);
  assert.match(depositReviewGuard({ action: "APPROVED", deposit: { amount: -50 } }), /more than zero/);
});

test("a used UTR is refused", () => {
  assert.match(
    depositReviewGuard({ action: "APPROVED", deposit: { amount: 100 }, duplicateUtr: true }),
    /already belongs/
  );
});

test("a deposit rejection needs a reason of 5 characters or more", () => {
  assert.match(depositReviewGuard({ action: "REJECTED", adminNote: "" }), /reason/i);
  assert.match(depositReviewGuard({ action: "REJECTED", adminNote: "no" }), /reason/i);
  assert.equal(depositReviewGuard({ action: "REJECTED", adminNote: "fake UTR" }), null);
});

test("a withdrawal approval needs the transfer reference", () => {
  assert.match(withdrawalReviewGuard({ action: "APPROVED", txnRef: "" }), /reference/i);
  assert.match(withdrawalReviewGuard({ action: "APPROVED", txnRef: "12" }), /reference/i);
  assert.equal(withdrawalReviewGuard({ action: "APPROVED", txnRef: "UTR998877" }), null);
});

test("a withdrawal rejection needs a reason of 5 characters or more", () => {
  assert.match(withdrawalReviewGuard({ action: "REJECTED", adminNote: "" }), /reason/i);
  assert.equal(withdrawalReviewGuard({ action: "REJECTED", adminNote: "wrong bank account" }), null);
});

test("a blocked user is spotted from status or status label", () => {
  assert.equal(isBlockedUser({ status: "Blocked", status_label: "" }), true);
  assert.equal(isBlockedUser({ status: "Active", status_label: "Blocked by admin" }), true);
  assert.equal(isBlockedUser({ status: "Active", status_label: "Active Membership" }), false);
  assert.equal(isBlockedUser(null), false);
});
