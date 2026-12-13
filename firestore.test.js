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

function buildLeaderboardEntry(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    displayName: "Allanur UTAM",
    airportIcao: "UTAM",
    visibility: "public",
    totalScore: 50,
    quizCorrectCount: 3,
    phraseologyPassCount: 1,
    emergencyPassCount: 1,
    rankTitle: "Tälimçi Dispetçer",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Unauthenticated users cannot read or write leaderboard or training_logs", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("leaderboard").where("visibility", "==", "public").get());
  await assertFails(unauthDb.collection("leaderboard").doc(ALICE_UID).set(buildLeaderboardEntry(ALICE_UID)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("training_logs").get());
});

test("Authenticated owner can create, update, and query leaderboard", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const payload = buildLeaderboardEntry(ALICE_UID);

  // Empty leaderboard query & owner non-existent doc get (ensureUserProfile flow) must succeed
  await assertSucceeds(
    aliceDb.collection("leaderboard").where("visibility", "==", "public").get()
  );
  await assertSucceeds(aliceDb.collection("leaderboard").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("leaderboard").doc(ALICE_UID).get());

  await assertSucceeds(aliceDb.collection("leaderboard").doc(ALICE_UID).set(payload));

  // Partial update aligned with Kotlin repository
  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).update({
      totalScore: 80,
      quizCorrectCount: 4,
      rankTitle: "Kämil Dispetçer",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Query aligned with Kotlin repository: whereEqualTo("visibility", "public")
  await assertSucceeds(
    aliceDb.collection("leaderboard").where("visibility", "==", "public").get()
  );

  // Unfiltered query must fail
  await assertFails(aliceDb.collection("leaderboard").get());
});

test("Cross-user write, shadow field, and immutable createdAt tampering are rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("leaderboard").doc(ALICE_UID).set(buildLeaderboardEntry(ALICE_UID)));

  // Bob cannot overwrite or update Alice's leaderboard entry
  await assertFails(
    bobDb.collection("leaderboard").doc(ALICE_UID).update({
      totalScore: 9999,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Shadow field injection rejected
  await assertFails(
    bobDb.collection("leaderboard").doc(BOB_UID).set(
      buildLeaderboardEntry(BOB_UID, { isAdmin: true })
    )
  );

  // Immutable createdAt mutation rejected
  await assertFails(
    aliceDb.collection("leaderboard").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("User training_logs subcollection enforces strict ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const logPayload = {
    userId: ALICE_UID,
    module: "EMERGENCY",
    title: "Engine Fire RWY 35L",
    scoreAwarded: 25,
    passed: true,
    protocol: "ICAO",
    createdAt: new Date(Date.now() - 1500),
  };

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("training_logs").doc("log_1").set(logPayload)
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("training_logs").doc("log_tower").set({
      ...logPayload,
      module: "TOWER",
      title: "UTAM Tower Landing RWY 35L",
      scoreAwarded: 15,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("training_logs").get()
  );

  // Bob cannot read or write Alice's training logs
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("training_logs").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("training_logs").doc("log_2").set({
      ...logPayload,
      userId: BOB_UID,
    })
  );
});
