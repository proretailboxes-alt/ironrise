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

function validProfilePayload(uid, ts) {
  return {
    userId: uid,
    name: "Ayan",
    age: 24,
    gender: "Male",
    heightCm: 175.0,
    weightKg: 78.0,
    goalWeightKg: 72.0,
    goal: "LOSE_FAT",
    fitnessLevel: "INTERMEDIATE",
    equipment: "DUMBBELLS",
    daysPerWeek: 4,
    foodPreference: "BALANCED",
    injuries: "None",
    totalXp: 250,
    currentStreak: 3,
    bestStreak: 5,
    lastActiveDate: "2026-12-17",
    onboardingCompleted: true,
    strengthBonus: 4,
    staminaBonus: 3,
    agilityBonus: 2,
    disciplineBonus: 5,
    difficultyModifier: 1,
    completedWorkoutsCount: 4,
    pregnantOrBreastfeeding: false,
    reminderEnabled: true,
    reminderHour: 19,
    reminderMinute: 0,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validDailyPayload(uid, date, ts) {
  return {
    userId: uid,
    date,
    workoutDone: true,
    stepsDone: false,
    waterDone: true,
    mealsDone: false,
    restDayDone: false,
    stepsCount: 4500,
    waterMl: 2500,
    streakAwarded: true,
    fullDayBonusAwarded: false,
    createdAt: ts,
    updatedAt: ts,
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user: denied across all IronRise paths", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, past)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("dailyActivities").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("workoutLogs").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("mealLogs").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("weightLogs").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("bodyMeasurements").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("achievements").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("rewardChests").get());
});

test("Owner: user profile create, partial update, immutable guards, and shadow field denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      totalXp: 400,
      currentStreak: 4,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject createdAt tampering
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamps
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject user list scraping
  await assertFails(aliceDb.collection("users").get());
});

test("Cross-user isolation: Bob cannot read, write, or delete Alice's profile or subcollections", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, past)));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("dailyActivities").doc("2026-12-17")
      .set(validDailyPayload(ALICE_UID, "2026-12-17", past))
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ name: "Hijack", updatedAt: past }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).delete());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("dailyActivities").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("workoutLogs").doc("w_1").set({
      userId: BOB_UID,
      date: "2026-12-17",
      title: "Hack",
      focusArea: "Strength",
      durationMinutes: 20,
      exercisesSummary: "None",
      xpEarned: 100,
      clientTimestampMs: 1700000000,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Owner: subcollection CRUD (dailyActivities, workoutLogs, mealLogs, weightLogs, bodyMeasurements, achievements, rewardChests)", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const now = new Date(Date.now() - 1000);
  const userRef = aliceDb.collection("users").doc(ALICE_UID);

  // dailyActivities
  await assertSucceeds(
    userRef.collection("dailyActivities").doc("2026-12-17").set(validDailyPayload(ALICE_UID, "2026-12-17", past))
  );
  await assertSucceeds(
    userRef.collection("dailyActivities").doc("2026-12-17").update({
      stepsDone: true,
      stepsCount: 9000,
      updatedAt: now,
    })
  );
  await assertSucceeds(userRef.collection("dailyActivities").get());

  // workoutLogs (no redundant 'id' field allowed)
  await assertSucceeds(
    userRef.collection("workoutLogs").doc("wl_001").set({
      userId: ALICE_UID,
      date: "2026-12-17",
      title: "Push & Core Forge",
      focusArea: "Strength",
      durationMinutes: 35,
      exercisesSummary: "4/4 exercises • Just Right",
      xpEarned: 110,
      clientTimestampMs: 1700000001,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    userRef.collection("workoutLogs").doc("wl_bad_id").set({
      id: "wl_bad_id",
      userId: ALICE_UID,
      date: "2026-12-17",
      title: "Push",
      focusArea: "Strength",
      durationMinutes: 20,
      exercisesSummary: "Test",
      xpEarned: 50,
      clientTimestampMs: 1700000001,
      createdAt: past,
      updatedAt: past,
    })
  );

  // mealLogs
  await assertSucceeds(
    userRef.collection("mealLogs").doc("ml_001").set({
      userId: ALICE_UID,
      date: "2026-12-17",
      mealType: "Lunch",
      name: "Daal Chawal",
      calories: 480,
      proteinGrams: 18,
      carbsGrams: 76,
      fatGrams: 10,
      portionLabel: "1 plate",
      xpEarned: 20,
      clientTimestampMs: 1700000002,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(userRef.collection("mealLogs").where("date", "==", "2026-12-17").get());
  await assertSucceeds(userRef.collection("mealLogs").doc("ml_001").delete());

  // weightLogs
  await assertSucceeds(
    userRef.collection("weightLogs").doc("wt_001").set({
      userId: ALICE_UID,
      date: "2026-12-17",
      weightKg: 77.5,
      note: "Morning",
      clientTimestampMs: 1700000003,
      createdAt: past,
      updatedAt: past,
    })
  );

  // bodyMeasurements
  await assertSucceeds(
    userRef.collection("bodyMeasurements").doc("bm_001").set({
      userId: ALICE_UID,
      date: "2026-12-17",
      waistCm: 84.0,
      chestCm: 98.0,
      hipsCm: 96.0,
      armsCm: 34.0,
      thighsCm: 56.0,
      clientTimestampMs: 1700000004,
      createdAt: past,
      updatedAt: past,
    })
  );

  // achievements
  await assertSucceeds(
    userRef.collection("achievements").doc("first_quest").set({
      userId: ALICE_UID,
      achievementId: "first_quest",
      unlockedDate: "2026-12-17",
      xpAwarded: 30,
      createdAt: past,
      updatedAt: past,
    })
  );

  // rewardChests
  await assertSucceeds(
    userRef.collection("rewardChests").doc("2026-W51").set({
      userId: ALICE_UID,
      weekKey: "2026-W51",
      xpAwarded: 150,
      claimedDate: "2026-12-17",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Owner can delete their own profile + subcollections for Delete My Account
  await assertSucceeds(userRef.collection("rewardChests").doc("2026-W51").delete());
  await assertSucceeds(userRef.delete());
});
