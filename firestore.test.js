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

test("Unauthenticated user: cannot read, list, or write user profiles", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      alias: "Anon",
      dailyGoalMinutes: 50,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated owner: valid create and partial update payloads succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      alias: "Kyou",
      bio: "Menikmati detail suara tanpa tergesa.",
      dailyGoalMinutes: 50,
      archetype: "Kolektor Sunyi",
      totalMinutes: 120,
      totalPlays: 24,
      topArtist: "YOASOBI",
      signatureTitle: "Yoru ni Kakeru",
      signatureArtist: "YOASOBI",
      accentTheme: "SAGE",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      alias: "Kyou Senja",
      dailyGoalMinutes: 90,
      accentTheme: "LAVENDER",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated owner: rejects shadow fields, id key, tampered timestamps, and collection list", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Reject list scraping on /users
  await assertFails(aliceDb.collection("users").get());

  // Reject ghost/shadow field on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      alias: "Kyou",
      dailyGoalMinutes: 50,
      isAdmin: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject extra @DocumentId 'id' field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      id: ALICE_UID,
      userId: ALICE_UID,
      alias: "Kyou",
      dailyGoalMinutes: 50,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      alias: "Kyou",
      dailyGoalMinutes: 50,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Create valid doc, then test immutable createdAt / userId guards & invalid bounds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      alias: "Kyou",
      dailyGoalMinutes: 50,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dailyGoalMinutes: 2000,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cross-user isolation: Alice cannot read, write, update, or delete Bob's profile", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      alias: "Bob",
      dailyGoalMinutes: 30,
      createdAt: new Date(Date.now() - 10000),
      updatedAt: new Date(Date.now() - 10000),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).update({
      alias: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(aliceDb.collection("users").doc(BOB_UID).delete());
});

test("SonicBlends: owner create/update, signed-in get lookup, reject list & cross-user hijack", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);
  const code = "KYB1A2B3C4";

  // Unauthenticated cannot read or write
  await assertFails(unauthDb.collection("sonicBlends").doc(code).get());
  await assertFails(
    unauthDb.collection("sonicBlends").doc(code).set({
      blendCode: code,
      ownerUid: ALICE_UID,
      alias: "Alice",
      archetypeTitle: "Arsitek Fokus",
      badgeCode: "KYO-FC",
      payloadCode: "KYB1:eyJhIjoiQWxpY2UifQ",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice publishes her Sonic Blend
  await assertSucceeds(
    aliceDb.collection("sonicBlends").doc(code).set({
      blendCode: code,
      ownerUid: ALICE_UID,
      alias: "Alice",
      archetypeTitle: "Arsitek Fokus",
      badgeCode: "KYO-FC",
      payloadCode: "KYB1:eyJhIjoiQWxpY2UifQ",
      topArtist: "Lamp",
      accentTheme: "SAGE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob can look up Alice's blend by exact code, but CANNOT list collection or modify/delete it
  await assertSucceeds(bobDb.collection("sonicBlends").doc(code).get());
  await assertFails(bobDb.collection("sonicBlends").get());
  await assertFails(
    bobDb.collection("sonicBlends").doc(code).update({
      alias: "Hijack",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("sonicBlends").doc(code).delete());

  // Alice can update her own blend, cannot mutate ownerUid or blendCode
  await assertSucceeds(
    aliceDb.collection("sonicBlends").doc(code).update({
      alias: "Alice Senja",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("sonicBlends").doc(code).update({
      ownerUid: BOB_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
