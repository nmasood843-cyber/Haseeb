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

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validSavePayload(uid, now) {
  return {
    userId: uid,
    slotName: "Slot 1 - Foyer",
    levelIndex: 1,
    missionTitle: "The Abandoned Mansion",
    playerX: 2.5,
    playerY: 1.7,
    playerZ: 3.0,
    playerYaw: 90.0,
    playerPitch: 0.0,
    flashlightBattery: 88.5,
    sanity: 95.0,
    inventoryItems: ["brass_key"],
    discoveredNotes: ["note_foyer"],
    solvedPuzzles: [],
    unlockedDoors: ["door_study"],
    moralChoice: "UNDECIDED",
    playTimeSeconds: 142,
    deathsCount: 0,
    createdAt: now,
    updatedAt: now,
  };
}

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user cannot read or write saveSlots or endings", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("saveSlots").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("saveSlots").doc("slot_1").set(validSavePayload(ALICE_UID, now))
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("endings").get());
});

test("Owner can create, list, partially update, and delete saveSlot without id field", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const slotRef = aliceDb.collection("users").doc(ALICE_UID).collection("saveSlots").doc("slot_1");

  await assertSucceeds(slotRef.set(validSavePayload(ALICE_UID, created)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("saveSlots").get());

  await assertSucceeds(
    slotRef.update({
      levelIndex: 2,
      missionTitle: "The Whispering Hallway",
      flashlightBattery: 62.0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject tampering createdAt
  await assertFails(
    slotRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field / @DocumentId id field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("saveSlots").doc("slot_2").set({
      ...validSavePayload(ALICE_UID, created),
      id: "slot_2",
    })
  );

  await assertSucceeds(slotRef.delete());
});

test("Cross-user access to saveSlots and endings is denied", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(BOB_UID).collection("saveSlots").doc("slot_1").set(validSavePayload(BOB_UID, created));
    await ctx.firestore().collection("users").doc(BOB_UID).collection("endings").doc("TRUTH_SEEKER").set({
      userId: BOB_UID,
      endingType: "TRUTH_SEEKER",
      completionSeconds: 420,
      notesCollected: 10,
      createdAt: created,
      updatedAt: created,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("saveSlots").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("saveSlots").doc("slot_1").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("saveSlots").doc("slot_1").update({ levelIndex: 5 }));
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("endings").get());
});

test("Owner can record and update unlocked endings with valid bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const endingRef = aliceDb.collection("users").doc(ALICE_UID).collection("endings").doc("RITUAL_SEALER");

  await assertSucceeds(
    endingRef.set({
      userId: ALICE_UID,
      endingType: "RITUAL_SEALER",
      completionSeconds: 615,
      notesCollected: 8,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject invalid endingType
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("endings").doc("INVALID").set({
      userId: ALICE_UID,
      endingType: "HACKED_ENDING",
      completionSeconds: 10,
      notesCollected: 1,
      createdAt: created,
      updatedAt: created,
    })
  );
});
