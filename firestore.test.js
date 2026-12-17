const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";
const ADMIN_UID = "admin_uid_789";
const ADMIN_EMAIL = "sitarambhagavandhole@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

test("Unauthenticated users: denied read and write across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("bids").get());
  await assertFails(unauthDb.collection("markets").get());
  await assertFails(unauthDb.collection("announcements").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      memberId: "RCP-1001",
      fullName: "Unauth User",
      email: "unauth@example.com",
      phone: "9999999999",
      tier: "ROYAL_PLATINUM",
      walletBalance: 1000,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("User profile: owner create, partial update, cross-user isolation, and ghost-field rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();

  const created = pastDate(10000);
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      memberId: "RCP-8842-VIP",
      fullName: "Alice Royal",
      email: "alice@example.com",
      phone: "+91 9876543210",
      tier: "ROYAL_PLATINUM",
      walletBalance: 0,
      appLanguage: "हिन्दी",
      createdAt: created,
      updatedAt: created,
    })
  );

  // New account cannot start with money
  const carolDb = testEnv.authenticatedContext("carol_uid_999", {
    email: "carol@example.com",
    email_verified: true,
  }).firestore();
  await assertFails(
    carolDb.collection("users").doc("carol_uid_999").set({
      userId: "carol_uid_999",
      memberId: "RCP-7777",
      fullName: "Carol",
      email: "carol@example.com",
      phone: "9999999990",
      tier: "ROYAL_PLATINUM",
      walletBalance: 500,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Ghost field rejected (Shadow Update Test)
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      memberId: "RCP-9999",
      fullName: "Spoof",
      email: "spoof@example.com",
      phone: "1234567890",
      tier: "ROYAL_PLATINUM",
      walletBalance: 100,
      isAdmin: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update on allowed profile keys succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      fullName: "Alice Malhotra",
      email: "alice.m@example.com",
      phone: "+91 9876543211",
      updatedAt: pastDate(1000),
    })
  );

  // Client wallet balance update is rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      walletBalance: 101477.5,
      updatedAt: pastDate(500),
    })
  );

  // Tampered future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      walletBalance: 999999,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Immutable createdAt mutation rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(200),
      updatedAt: pastDate(200),
    })
  );

  // Cross-user PII read/list/write rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      walletBalance: 0,
      updatedAt: pastDate(500),
    })
  );
});

test("User subcollections (bids, passbook, deposits, withdrawals, supportTickets, notifications): owner access and isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  // Bid create by client is rejected (server only); list still works
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("bids").doc("BID-101").set({
      userId: ALICE_UID,
      marketName: "KALYAN",
      sessionLabel: "OPEN",
      referenceValue: "5",
      dateLabel: "04/12/2026 • 08:12 PM",
      statusLabel: "PLACED",
      gameType: "Single Digit (Open)",
      numberValue: "5",
      amount: 100.0,
      multiplier: 95,
      createdAt: created,
      updatedAt: created,
    })
  );
  // Reject @DocumentId 'id' leakage
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("bids").doc("BID-102").set({
      id: "BID-102",
      userId: ALICE_UID,
      marketName: "KALYAN",
      sessionLabel: "OPEN",
      referenceValue: "5",
      dateLabel: "04/12/2026 • 08:12 PM",
      statusLabel: "PLACED",
      gameType: "Single Digit",
      numberValue: "5",
      amount: 100.0,
      multiplier: 95,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("bids").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("bids").get());

  // Passbook create by client is rejected (server only); update stays denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("passbook").doc("TXN-101").set({
      userId: ALICE_UID,
      title: "Bid",
      referenceCode: "TXN-101",
      dateTimeLabel: "04/12/2026 • 08:12 PM",
      categoryLabel: "DEBIT",
      transactionType: "BID PLACED",
      gameType: "Single Digit",
      session: "OPEN",
      numberValue: "5",
      debit: true,
      amount: 100.0,
      balanceBefore: 100977.5,
      balanceAfter: 100877.5,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("passbook").doc("TXN-101").update({
      amount: 1.0,
    })
  );

  // Deposit create by client is rejected (server only); withdrawal mirror is unchanged
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("deposits").doc("DEP-101").set({
      userId: ALICE_UID,
      method: "UPI",
      amount: 500.0,
      status: "CREDITED",
      timestampLabel: "04/12/2026 • 08:15 PM",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("withdrawals").doc("WDR-101").set({
      userId: ALICE_UID,
      destination: "alice@upi",
      amount: 500.0,
      status: "PENDING",
      timestampLabel: "04/12/2026 • 08:20 PM",
      createdAt: created,
      updatedAt: created,
    })
  );
  // Cannot self-approve withdrawal
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("withdrawals").doc("WDR-102").set({
      userId: ALICE_UID,
      destination: "alice@upi",
      amount: 500.0,
      status: "APPROVED",
      timestampLabel: "04/12/2026 • 08:20 PM",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Support ticket create + mark notification read
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("supportTickets").doc("TKT-101").set({
      userId: ALICE_UID,
      subject: "Deposit Query",
      category: "ACCOUNT_ACCESS",
      priority: "NORMAL",
      message: "Checking my recent UPI deposit confirmation status.",
      status: "OPEN",
      createdAtLabel: "04/12/2026 • 08:25 PM",
      adminReply: "",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("NOTIF-101").set({
      userId: ALICE_UID,
      title: "Welcome",
      description: "Welcome to Royal Club Pro.",
      category: "ANNOUNCEMENT",
      dateLabel: "Today",
      timeLabel: "08:30 PM",
      read: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("NOTIF-101").update({
      read: true,
      updatedAt: pastDate(500),
    })
  );
});

test("Shared markets & announcements: verified admin writes, unverified email spoofing fails, members read-only", async () => {
  const memberDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const spoofAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const created = pastDate(10000);

  // Spoofed unverified admin email rejected
  await assertFails(
    spoofAdminDb.collection("markets").doc("mkt-1").set({
      marketName: "KALYAN",
      openTime: "04:10 PM",
      closeTime: "06:10 PM",
      resultDisplay: "248 - 46 - 150",
      openStatus: true,
      chartRows: ["Dec 04|248 - 46 - 150"],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Verified admin creates market and announcement
  await assertSucceeds(
    realAdminDb.collection("markets").doc("mkt-1").set({
      marketName: "KALYAN",
      openTime: "04:10 PM",
      closeTime: "06:10 PM",
      resultDisplay: "248 - 46 - 150",
      openStatus: true,
      chartRows: ["Dec 04|248 - 46 - 150"],
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    realAdminDb.collection("announcements").doc("ann-1").set({
      title: "VIP Notice",
      summary: "Markets open on schedule.",
      fullContent: "All 14 markets are open for live status tracking.",
      badge: "OFFICIAL",
      timestampLabel: "Today",
      pinned: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Members can read markets & announcements, but cannot mutate them
  await assertSucceeds(memberDb.collection("markets").get());
  await assertSucceeds(memberDb.collection("announcements").get());
  await assertFails(
    memberDb.collection("markets").doc("mkt-1").update({
      resultDisplay: "999 - 99 - 999",
      openStatus: false,
      updatedAt: pastDate(500),
    })
  );
});
