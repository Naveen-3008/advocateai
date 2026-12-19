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

test("Unauthenticated users cannot read or write any NYAYA AI collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("matters").get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("matters").doc("m1").set({
      userId: ALICE_UID,
      title: "Unauth matter",
      category: "Employment",
      jurisdiction: "Tamil Nadu",
      status: "OPEN",
      description: "Salary unpaid",
      timelineEntries: [],
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("User profile create, update, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Ananya R",
      email: "ananya@example.com",
      preferredLanguage: "TA_EN",
      jurisdictionState: "Tamil Nadu",
      hearingRemindersEnabled: true,
      caseStatusAlertsEnabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cross-user read/write must fail
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Ghost field and future timestamp must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Ananya",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Valid partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "TA",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Conversations and nested messages enforce ownership and reject @DocumentId id key", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1").set({
      userId: ALICE_UID,
      title: "Unpaid Salary Help",
      topic: "Employment",
      languageCode: "EN",
      messageCount: 1,
      lastMessagePreview: "My employer has not paid my salary.",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject extra `id` field matching Kotlin @DocumentId guard
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_2").set({
      id: "conv_2",
      userId: ALICE_UID,
      title: "Bad payload",
      topic: "Other",
      languageCode: "EN",
      messageCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("conversations")
      .doc("conv_1")
      .collection("messages")
      .doc("msg_1")
      .set({
        userId: ALICE_UID,
        role: "user",
        text: "My employer has not paid my salary for two months.",
        languageCode: "EN",
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("conversations")
      .doc("conv_1")
      .collection("messages")
      .get()
  );

  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("conversations")
      .doc("conv_1")
      .collection("messages")
      .get()
  );
});

test("Legal matters enforce schema, terminal CLOSED lock, and owner-only list", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("matters").doc("mat_1").set({
      userId: ALICE_UID,
      title: "Security Deposit Dispute",
      category: "Property",
      jurisdiction: "Tamil Nadu",
      status: "OPEN",
      description: "Landlord withholding Rs. 50,000 deposit after vacating.",
      parties: "Tenant (Self) vs Landlord",
      timelineEntries: ["2026-11-01 | Vacated flat | Handed over keys"],
      evidenceChecklist: ["[ ] Rental Agreement", "[x] Bank Transfer Receipt"],
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("matters").doc("mat_1").update({
      evidenceChecklist: ["[x] Rental Agreement", "[x] Bank Transfer Receipt"],
      updatedAt: new Date(Date.now() - 3000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("matters").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("matters").get()
  );

  // Close matter (terminal state)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("matters").doc("mat_1").update({
      status: "CLOSED",
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Subsequent update after CLOSED must be rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("matters").doc("mat_1").update({
      status: "OPEN",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Tracked cases, documents, reminders, and bookmarks enforce parity and isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("trackedCases").doc("case_1").set({
      userId: ALICE_UID,
      cnrNumber: "TNCH010012342025",
      caseNumber: "OS/124/2025",
      caseTitle: "Kumar vs Rajan",
      courtName: "City Civil Court, Chennai",
      courtLevel: "DISTRICT",
      currentStatus: "Pending - Issues Framing",
      officialSourceUrl: "https://services.ecourts.gov.in/",
      lastVerifiedAtText: "2026-12-01 10:30 IST",
      availableOrdersSummary: "Daily order dated 2026-11-20 uploaded on eCourts",
      timelineLogs: ["2026-12-01 | Case added to NYAYA tracker"],
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("trackedCases").doc("case_1").update({
      currentStatus: "Arguments",
      lastVerifiedAtText: "2026-12-15 11:00 IST",
      availableOrdersSummary: "Order for notice issued",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("documents").doc("doc_1").set({
      userId: ALICE_UID,
      title: "Salary Demand Notice Draft",
      kind: "DRAFT",
      documentType: "Demand Notice",
      extractedOrDraftText: "DRAFT NOTICE - FOR REVIEW BEFORE SENDING...",
      draftVerifiedDisclaimer: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reminders").doc("rem_1").set({
      userId: ALICE_UID,
      title: "Next Hearing - City Civil Court",
      dueDateText: "2027-01-10",
      sourceType: "USER_REMINDER",
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("bm_1").set({
      userId: ALICE_UID,
      bookmarkType: "SECTION",
      title: "BNS Section 318 - Cheating",
      citationOrAct: "Bharatiya Nyaya Sanhita, 2023",
      summary: "Replaced IPC Section 415/420 on cheating.",
      officialUrl: "https://www.indiacode.nic.in/",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cross-user access blocked across all subcollections
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("trackedCases").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("documents").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("reminders").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("bookmarks").get());
});
