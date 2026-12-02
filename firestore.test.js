const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_skin_123";
const BOB_UID = "bob_skin_456";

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

function validProfilePayload(uid, now) {
  return {
    userId: uid,
    displayName: "Amina",
    email: "amina@example.com",
    ageRange: "25-34",
    skinType: "Combination",
    concerns: ["Dryness", "Dullness"],
    currentProductsNote: "Gentle cleanser and SPF",
    sensitivities: ["Fragrance"],
    currentRoutineLevel: "Beginner",
    skincareGoals: ["Hydration", "Barrier support"],
    language: "English",
    onboardingCompleted: true,
    demoSeeded: true,
    morningReminderEnabled: true,
    eveningReminderEnabled: true,
    expirationReminderEnabled: true,
    trackingReminderEnabled: false,
    morningReminderTime: "07:30",
    eveningReminderTime: "21:30",
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated user cannot read or write any SkinCare AI collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("routine_steps")
      .get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .set(validProfilePayload(ALICE_UID, new Date(Date.now() - 1000)))
  );
});

test("Owner can create, update, and read their UserSkinProfile; ghost fields & cross-user fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .set(validProfilePayload(ALICE_UID, past))
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Partial update preserving createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      language: "Roman Urdu",
      morningReminderEnabled: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field (Shadow Update Test)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Future",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user isolation (Bob cannot read or write Alice's profile)
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .update({ displayName: "Hacked", updatedAt: new Date(Date.now() - 500) })
  );
});

test("Owner can manage routine_steps, products, progress_logs, and routine_completions", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  // Routine step create & toggle completion
  const stepRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("routine_steps")
    .doc("step_am_1");
  await assertSucceeds(
    stepRef.set({
      userId: ALICE_UID,
      period: "MORNING",
      stepNumber: 1,
      category: "Cleanser",
      productName: "Hydrating Cream Cleanser",
      instructions: "Massage gently for 30 seconds on damp skin.",
      frequency: "Daily AM",
      precautions: "Use lukewarm water; avoid hot water.",
      completedDate: "",
      demoItem: false,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    stepRef.update({
      completedDate: "2026-12-02",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject @DocumentId 'id' in write payload
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("routine_steps")
      .doc("step_bad")
      .set({
        id: "step_bad",
        userId: ALICE_UID,
        period: "MORNING",
        stepNumber: 2,
        category: "Moisturizer",
        productName: "Barrier Cream",
        instructions: "Apply evenly.",
        frequency: "Daily",
        precautions: "Patch test first.",
        completedDate: "",
        demoItem: false,
        createdAt: past,
        updatedAt: past,
      })
  );

  // Product create & list
  const prodRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("products")
    .doc("prod_1");
  await assertSucceeds(
    prodRef.set({
      userId: ALICE_UID,
      name: "Barrier Ceramide Cream",
      brand: "Botanica",
      category: "Moisturizer",
      ingredients: "Water, Glycerin, Ceramide NP, Squalane",
      usageInstructions: "Apply morning and evening after cleansing.",
      dateStarted: "2026-11-01",
      expirationDate: "2027-05-01",
      notes: "Very soothing on dry patches.",
      demoItem: false,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("products").get()
  );

  // Progress log create & update
  const logRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("progress_logs")
    .doc("log_1");
  await assertSucceeds(
    logRef.set({
      userId: ALICE_UID,
      dateIso: "2026-12-02",
      overallScore: 4,
      drynessLevel: 2,
      oilinessLevel: 3,
      irritationLevel: 1,
      breakoutsLevel: 2,
      notes: "Skin feels calmer today.",
      localPhotoUri: "",
      demoItem: false,
      createdAt: past,
      updatedAt: past,
    })
  );
  // Reject out-of-range rating (overallScore = 6)
  await assertFails(
    logRef.update({
      overallScore: 6,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Routine completion create
  const compRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("routine_completions")
    .doc("2026-12-02");
  await assertSucceeds(
    compRef.set({
      userId: ALICE_UID,
      dateIso: "2026-12-02",
      morningCompletedCount: 2,
      morningTotalCount: 3,
      eveningCompletedCount: 1,
      eveningTotalCount: 3,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Cross-user subcollection list denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("progress_logs").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("products").get()
  );
});
