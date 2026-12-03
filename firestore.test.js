const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_ssc_01";
const BOB_UID = "bob_ssc_02";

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

test("Unauthenticated user cannot read or write any user collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("studyLogs").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Hacker",
      dailyGoalMinutes: 180,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Owner can create, read, and update UserProfile; invalid payloads and ghost fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Valid create (matches Kotlin payload without @DocumentId `id`)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Nafisa Rahman",
      dailyGoalMinutes: 240,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Valid partial update of dailyGoalMinutes
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dailyGoalMinutes: 300,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject out-of-range goal (denial-of-bounds)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dailyGoalMinutes: 5000,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Spoof",
      dailyGoalMinutes: 180,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("StudyLogs: empty list succeeds, owner CRUD succeeds, extra id field & future timestamps fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Empty subcollection list must succeed (critical Check!)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("studyLogs").get()
  );

  // Valid create (no "id", no null "notes")
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("studyLogs").doc("log_1").set({
      userId: ALICE_UID,
      subjectId: "physics",
      subjectTitle: "পদার্থবিজ্ঞান",
      dateKey: "2026-12-02",
      minutes: 90,
      notes: "Completed Chapter 2 MCQs",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("studyLogs").doc("log_1").update({
      minutes: 120,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject @DocumentId "id" key inside payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("studyLogs").doc("log_2").set({
      id: "log_2",
      userId: ALICE_UID,
      subjectId: "physics",
      subjectTitle: "পদার্থবিজ্ঞান",
      dateKey: "2026-12-02",
      minutes: 45,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("studyLogs").doc("log_3").set({
      userId: ALICE_UID,
      subjectId: "physics",
      subjectTitle: "পদার্থবিজ্ঞান",
      dateKey: "2026-12-02",
      minutes: 45,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("ExamSchedules & ExamResults: cross-user isolation, completion toggle, and immutable results", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Create schedule
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("examSchedules").doc("sched_1").set({
      userId: ALICE_UID,
      subjectId: "general_math",
      subjectTitle: "সাধারণ গণিত",
      examTitle: "SSC Model Test 1",
      examDateEpochMs: Date.now() + 86400000 * 5,
      targetScore: 90,
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Toggle completed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("examSchedules").doc("sched_1").update({
      completed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot read or modify Alice's schedule
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("examSchedules").doc("sched_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("examSchedules").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("examSchedules").doc("sched_1").update({
      completed: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Create ExamResult
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("examResults").doc("res_1").set({
      userId: ALICE_UID,
      subjectId: "chemistry",
      subjectTitle: "রসায়ন",
      mode: "EXAM",
      correctCount: 23,
      totalCount: 25,
      percentage: 92,
      durationSeconds: 740,
      gpaLabel: "A+",
      createdAt: created,
      updatedAt: created,
    })
  );

  // ExamResult cannot be tampered with via update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("examResults").doc("res_1").update({
      percentage: 100,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
