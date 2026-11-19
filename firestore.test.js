const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_traveler_01";
const BOB_UID = "bob_traveler_02";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

function validProfile(uid, ts) {
  return {
    userId: uid,
    displayName: "Somchai Driver",
    homeProvince: "กรุงเทพมหานคร",
    darkModeEnabled: true,
    voiceGuidanceEnabled: true,
    alertRadiusMeters: 1000,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validRoute(uid, ts) {
  return {
    userId: uid,
    name: "เลี่ยงด่านอโศก-พระราม 9",
    originName: "อนุสาวรีย์ชัยสมรภูมิ",
    destinationName: "เมกาบางนา",
    originLat: 13.7649,
    originLng: 100.5383,
    destLat: 13.6462,
    destLng: 100.6801,
    avoidCheckpoints: true,
    distanceKm: 24.6,
    estimatedMinutes: 38,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validCheckpoint(uid, ts) {
  return {
    reporterId: uid,
    reporterName: "Somchai Driver",
    title: "ด่านตรวจแอลกอฮอล์ ถนนพระราม 9 ขาออก",
    roadName: "ถนนพระราม 9 ขาออก หน้าห้าง RCA",
    province: "กรุงเทพมหานคร",
    category: "ALCOHOL",
    severity: "HIGH",
    source: "CHECKDAN_COMMUNITY",
    status: "active",
    visibility: "public",
    lat: 13.7519,
    lng: 100.5764,
    confirmCount: 1,
    clearVotes: 0,
    description: "ตั้งกรวย 2 เลนซ้าย ชะลอตัวสะสม 500 เมตร",
    detourHint: "เบี่ยงซ้ายเข้าถนนเพชรบุรี หรือขึ้นทางด่วนศรีรัช",
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, now)));
  await assertFails(
    unauthDb
      .collection("checkpoints")
      .where("visibility", "==", "public")
      .where("status", "==", "active")
      .get()
  );
  await assertFails(
    unauthDb.collection("checkpoints").doc("cp_1").set(validCheckpoint(ALICE_UID, now))
  );
});

test("User profile: owner CRUD succeeds, cross-user access and shadow fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, created))
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Partial update allowed fields
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      darkModeEnabled: false,
      alertRadiusMeters: 1500,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user PII read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Shadow field injection denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Future Time",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Saved routes subcollection: owner CRUD & list succeed; cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Empty subcollection list succeeds without undefined property error
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_routes").get()
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("saved_routes")
      .doc("route_1")
      .set(validRoute(ALICE_UID, created))
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_routes").get()
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("saved_routes")
      .doc("route_1")
      .update({
        avoidCheckpoints: false,
        estimatedMinutes: 42,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("saved_routes")
      .doc("route_1")
      .update({
        createdAt: new Date(Date.now() - 500),
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Cross-user list and read rejected
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("saved_routes").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("saved_routes").doc("route_1").get()
  );
});

test("Checkpoints: Kotlin-aligned create, filtered list, community votes, and terminal lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 8000);

  // Create valid crowdsourced checkpoint
  await assertSucceeds(
    aliceDb.collection("checkpoints").doc("cp_rama9").set(validCheckpoint(ALICE_UID, created))
  );

  // Reject extra @DocumentId 'id' field on create
  await assertFails(
    aliceDb.collection("checkpoints").doc("cp_bad_id").set({
      ...validCheckpoint(ALICE_UID, created),
      id: "cp_bad_id",
    })
  );

  // Reject out-of-Thailand coordinates
  await assertFails(
    aliceDb.collection("checkpoints").doc("cp_outside").set({
      ...validCheckpoint(ALICE_UID, created),
      lat: 40.7128,
      lng: -74.006,
    })
  );

  // Filtered Kotlin query succeeds; unfiltered query rejected
  await assertSucceeds(
    bobDb
      .collection("checkpoints")
      .where("visibility", "==", "public")
      .where("status", "==", "active")
      .get()
  );
  await assertFails(bobDb.collection("checkpoints").get());

  // Community traveler Bob can confirm (+1) but cannot jump by +5 or edit Alice's title
  await assertSucceeds(
    bobDb.collection("checkpoints").doc("cp_rama9").update({
      confirmCount: 2,
      updatedAt: new Date(Date.now() - 4000),
    })
  );
  await assertFails(
    bobDb.collection("checkpoints").doc("cp_rama9").update({
      confirmCount: 10,
      updatedAt: new Date(Date.now() - 3000),
    })
  );
  await assertFails(
    bobDb.collection("checkpoints").doc("cp_rama9").update({
      title: "Vandalized Title",
      updatedAt: new Date(Date.now() - 3000),
    })
  );

  // Bob votes clear 3 times; on 3rd vote status can transition to cleared
  await assertSucceeds(
    bobDb.collection("checkpoints").doc("cp_rama9").update({
      clearVotes: 1,
      updatedAt: new Date(Date.now() - 2500),
    })
  );
  await assertSucceeds(
    bobDb.collection("checkpoints").doc("cp_rama9").update({
      clearVotes: 2,
      updatedAt: new Date(Date.now() - 2000),
    })
  );
  await assertSucceeds(
    bobDb.collection("checkpoints").doc("cp_rama9").update({
      clearVotes: 3,
      status: "cleared",
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  // Terminal state lock: cleared checkpoint cannot be mutated again
  await assertFails(
    aliceDb.collection("checkpoints").doc("cp_rama9").update({
      status: "active",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    bobDb.collection("checkpoints").doc("cp_rama9").update({
      confirmCount: 3,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Non-reporter cannot delete; reporter can delete
  await assertFails(bobDb.collection("checkpoints").doc("cp_rama9").delete());
  await assertSucceeds(aliceDb.collection("checkpoints").doc("cp_rama9").delete());
});
