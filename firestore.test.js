const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const ADMIN_UID = "admin_uid_789";
const ADMIN_EMAIL = "gosaijani950@gmail.com";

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

test("Unauthenticated user: cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("community_messages").where("roomTag", "==", "NEET_2027_GLOBAL").get());
  await assertFails(unauthDb.collection("quiz_activity_logs").where("examTarget", "==", "NEET_2027").get());
  await assertFails(
    unauthDb.collection("emergency_tickets").doc("t1").set({
      userId: ALICE_UID,
      fullName: "Alice",
      username: "alice",
      mobileNumber: "9999999999",
      streakDays: 12,
      shieldTier: "GOLD",
      status: "OPEN",
      createdAt: new Date(Date.now() - 1000),
    })
  );
});

test("UserProfile & PII Private Security: owner succeeds, cross-user fails, ghost fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_neet",
      fullName: "Alice Sharma",
      shieldTier: "BRONZE",
      shieldProtectorsLeft: 2,
      streakDays: 1,
      totalPoints: 120,
      totalCorrect: 30,
      totalWrong: 5,
      examTarget: "NEET_2027",
      presenceOnline: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject ghost field / @DocumentId id leak
  await assertFails(
    aliceDb.collection("users").doc("alice_ghost").set({
      id: "alice_ghost",
      userId: "alice_ghost",
      username: "alice_neet",
      fullName: "Alice",
      shieldTier: "BRONZE",
      shieldProtectorsLeft: 2,
      streakDays: 1,
      totalPoints: 0,
      totalCorrect: 0,
      totalWrong: 0,
      examTarget: "NEET_2027",
      presenceOnline: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // PII isolated under private/security
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("security").set({
      userId: ALICE_UID,
      email: "alice@example.com",
      mobileNumber: "9876543210",
      securityCode: "4829",
      secretCode: "NEET720",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot read Alice's profile or PII
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("private").doc("security").get());
  // Unfiltered list on users rejected for Bob
  await assertFails(bobDb.collection("users").get());
  // Filtered list for Alice succeeds
  await assertSucceeds(aliceDb.collection("users").where("userId", "==", ALICE_UID).get());
});

test("Email spoofing test: unverified admin email cannot access admin resources", async () => {
  const spoofAdminDb = testEnv.authenticatedContext("spoof_1", { email: ADMIN_EMAIL, email_verified: false }).firestore();
  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(
    spoofAdminDb.collection("app_config").doc("global").set({
      lockMode: "NONE",
      activeAccessKey: "DINU27",
      keyExpiresAtMillis: Date.now() + 86400000,
      updatedBy: "spoof_1",
      updatedAt: now,
    })
  );

  await assertSucceeds(
    realAdminDb.collection("app_config").doc("global").set({
      lockMode: "NONE",
      activeAccessKey: "DINU27",
      keyExpiresAtMillis: Date.now() + 86400000,
      updatedBy: ADMIN_UID,
      updatedAt: now,
    })
  );

  // Regular user can read global app_config doc by ID, cannot list or write
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("app_config").doc("global").get());
  await assertFails(aliceDb.collection("app_config").get());
  await assertFails(aliceDb.collection("app_config").doc("global").update({ lockMode: "ALL" }));
});

test("Quiz activity logs & Arena Squads: aligned queries succeed, unfiltered fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("quiz_activity_logs").doc("log_1").set({
      userId: ALICE_UID,
      username: "alice_neet",
      shieldTier: "GOLD",
      correctCount: 18,
      wrongCount: 2,
      scoreDelta: 70,
      examTarget: "NEET_2027",
      createdAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("quiz_activity_logs").where("examTarget", "==", "NEET_2027").get()
  );
  await assertFails(aliceDb.collection("quiz_activity_logs").get());

  // Squad create & join
  await assertSucceeds(
    aliceDb.collection("squads").doc("sq_1").set({
      name: "AIIMS Dreamers",
      inviteCode: "AIIMS7",
      leaderUid: ALICE_UID,
      memberUids: [ALICE_UID],
      totalScore: 70,
      totalCorrect: 18,
      totalAttempts: 20,
      examTarget: "NEET_2027",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    bobDb.collection("squads").doc("sq_1").update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot hijack leaderUid
  await assertFails(
    bobDb.collection("squads").doc("sq_1").update({
      leaderUid: BOB_UID,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Secret Rooms, Self-Destruct Messages, Community Chat, Reports & Emergency Box", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  // Community chat
  await assertSucceeds(
    aliceDb.collection("community_messages").doc("c1").set({
      userId: ALICE_UID,
      username: "alice_neet",
      shieldTier: "GOLD",
      text: "@dinu Explain Bohr radius formula!",
      roomTag: "NEET_2027_GLOBAL",
      aiGenerated: false,
      createdAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("community_messages").where("roomTag", "==", "NEET_2027_GLOBAL").get());
  await assertFails(aliceDb.collection("community_messages").get());

  // Secret room
  await assertSucceeds(
    aliceDb.collection("secret_rooms").doc("room_1").set({
      roomCode: "BIO99",
      title: "Genetics Co-Study",
      creatorUid: ALICE_UID,
      memberUids: [ALICE_UID],
      roomMode: "SECRET_CHAT",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot post message before joining
  await assertFails(
    bobDb.collection("secret_rooms").doc("room_1").collection("messages").doc("m1").set({
      senderId: BOB_UID,
      senderName: "Bob",
      memberUids: [ALICE_UID, BOB_UID],
      text: "Intruder",
      ttlSeconds: 90,
      expiresAtMillis: Date.now() + 90000,
      seenByUids: [BOB_UID],
      createdAt: now,
    })
  );

  // Bob joins, then posts
  await assertSucceeds(
    bobDb.collection("secret_rooms").doc("room_1").update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    bobDb.collection("secret_rooms").doc("room_1").collection("messages").doc("m1").set({
      senderId: BOB_UID,
      senderName: "Bob",
      memberUids: [ALICE_UID, BOB_UID],
      text: "/formula optics",
      commandTag: "formula",
      ttlSeconds: 90,
      expiresAtMillis: Date.now() + 90000,
      seenByUids: [BOB_UID],
      createdAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("secret_rooms").doc("room_1").collection("messages")
      .where("memberUids", "array-contains", ALICE_UID).get()
  );

  // Question report & Emergency ticket
  await assertSucceeds(
    aliceDb.collection("question_reports").doc("rep_1").set({
      userId: ALICE_UID,
      username: "alice_neet",
      questionId: "phy_1",
      questionPreview: "Dimensional formula of Planck constant",
      reason: "Wrong Answer Key",
      note: "Should be ML2T-1",
      status: "OPEN",
      examTarget: "NEET_2027",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("question_reports").doc("rep_1").get());
  await assertSucceeds(adminDb.collection("question_reports").doc("rep_1").update({
    status: "RESOLVED",
    updatedAt: new Date(Date.now() - 500),
  }));

  await assertSucceeds(
    aliceDb.collection("emergency_tickets").doc("em_1").set({
      userId: ALICE_UID,
      fullName: "Alice Sharma",
      username: "alice_neet",
      mobileNumber: "9876543210",
      streakDays: 12,
      shieldTier: "GOLD",
      status: "OPEN",
      createdAt: now,
    })
  );
  await assertFails(aliceDb.collection("emergency_tickets").doc("em_1").delete());
  await assertSucceeds(adminDb.collection("emergency_tickets").doc("em_1").delete());
});

test("App UI Tap Config: Admin can write header 1/2/3-tap bindings, users can get global doc only", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const now = new Date(Date.now() - 1000);

  const validPayload = {
    bindings: {
      LOGO: { tap1: "SYNC_REFRESH", tap2: "OPEN_HIDDEN_VAULT_1", tap3: "OPEN_DIAGNOSTIC_INSPECTOR" },
      BRAND_DINU: { tap1: "NAVIGATE_HOME", tap2: "OPEN_HIDDEN_VAULT_2", tap3: "OPEN_ADMIN_LOGIN" },
      SHIELD_XP: { tap1: "TOGGLE_SHIELD_XP_INLINE", tap2: "OPEN_SHIELD_RULES", tap3: "NONE" },
    },
    updatedBy: ADMIN_UID,
    updatedAt: now,
  };

  // Unauthenticated or non-admin write rejected
  await assertFails(unauthDb.collection("app_ui_tap_config").doc("global").set(validPayload));
  await assertFails(aliceDb.collection("app_ui_tap_config").doc("global").set(validPayload));

  // Verified admin write succeeds
  await assertSucceeds(adminDb.collection("app_ui_tap_config").doc("global").set(validPayload));

  // Signed-in student can get("global"), cannot list or tamper
  await assertSucceeds(aliceDb.collection("app_ui_tap_config").doc("global").get());
  await assertFails(aliceDb.collection("app_ui_tap_config").get());
  await assertFails(aliceDb.collection("app_ui_tap_config").doc("global").update({ updatedBy: ALICE_UID, updatedAt: now }));
});

test("Published Modules & Sub-Admins: Admin only write, students read published_modules only", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const now = new Date(Date.now() - 1000);

  const modPayload = {
    moduleId: "mod_bio_01",
    title: "NEET 2027 Ultra Botany",
    subject: "BOTANY",
    chapter: "Molecular Basis of Inheritance",
    versionNumber: 1,
    questionCount: 15,
    questionsJson: "[]",
    publishedBy: ADMIN_UID,
    examTarget: "NEET_2027",
    createdAt: now,
    updatedAt: now,
  };

  await assertFails(unauthDb.collection("published_modules").doc("mod_bio_01").set(modPayload));
  await assertFails(aliceDb.collection("published_modules").doc("mod_bio_01").set(modPayload));
  await assertSucceeds(adminDb.collection("published_modules").doc("mod_bio_01").set(modPayload));

  await assertSucceeds(aliceDb.collection("published_modules").where("examTarget", "==", "NEET_2027").get());
  await assertFails(aliceDb.collection("published_modules").doc("mod_bio_01").delete());

  const subAdminPayload = {
    subAdminId: "sa_1",
    name: "Dr. Verma",
    handleOrEmail: "verma_bio",
    accessKey: "VERMA27",
    resolveReports: true,
    publishContent: true,
    editUserCodes: false,
    manageAppLock: false,
    manageEmergencyBox: false,
    manageSquads: true,
    createdBy: ADMIN_UID,
    createdAt: now,
    updatedAt: now,
  };

  await assertFails(aliceDb.collection("sub_admins").doc("sa_1").set(subAdminPayload));
  await assertSucceeds(adminDb.collection("sub_admins").doc("sa_1").set(subAdminPayload));
  await assertFails(aliceDb.collection("sub_admins").get());
  await assertSucceeds(adminDb.collection("sub_admins").get());
});


