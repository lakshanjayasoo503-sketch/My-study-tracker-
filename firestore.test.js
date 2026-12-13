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

test("Unauthenticated user cannot read or write tasks or focusLogs", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("tasks").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("focusLogs").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").set({
      userId: ALICE_UID,
      title: "Rotational motion past paper",
      subject: "Physics",
      alarmTime: "18:30",
      alarmTriggeredDate: "",
      completed: false,
      spentMinutes: 0,
      createdDate: "2026-12-12",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated owner can create, list, partially update, and delete StudyTask", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const tasksRef = aliceDb.collection("users").doc(ALICE_UID).collection("tasks");
  const now = new Date(Date.now() - 2000);

  // Create without @DocumentId 'id' field
  await assertSucceeds(
    tasksRef.doc("task_1").set({
      userId: ALICE_UID,
      title: "Integration past paper 2024",
      subject: "Combined Maths",
      alarmTime: "20:00",
      alarmTriggeredDate: "",
      completed: false,
      spentMinutes: 0,
      createdDate: "2026-12-12",
      createdAt: now,
      updatedAt: now,
    })
  );

  // List subcollection (matches repository observeTasks)
  await assertSucceeds(tasksRef.get());

  // Partial update: toggle completed
  await assertSucceeds(
    tasksRef.doc("task_1").update({
      completed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Partial update: increment spentMinutes
  await assertSucceeds(
    tasksRef.doc("task_1").update({
      spentMinutes: 25,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Partial update: mark alarmTriggeredDate
  await assertSucceeds(
    tasksRef.doc("task_1").update({
      alarmTriggeredDate: "2026-12-12",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject ghost field 'id'
  await assertFails(
    tasksRef.doc("task_2").set({
      id: "task_2",
      userId: ALICE_UID,
      title: "Ghost ID",
      subject: "Physics",
      alarmTime: "",
      alarmTriggeredDate: "",
      completed: false,
      spentMinutes: 0,
      createdDate: "2026-12-12",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject invalid subject
  await assertFails(
    tasksRef.doc("task_3").set({
      userId: ALICE_UID,
      title: "Invalid Subject",
      subject: "Biology",
      alarmTime: "",
      alarmTriggeredDate: "",
      completed: false,
      spentMinutes: 0,
      createdDate: "2026-12-12",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    tasksRef.doc("task_1").update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Delete allowed for owner
  await assertSucceeds(tasksRef.doc("task_1").delete());
});

test("Authenticated owner can create, read, and update DailyFocusLog", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const logsRef = aliceDb.collection("users").doc(ALICE_UID).collection("focusLogs");
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    logsRef.doc("2026-12-12").set({
      userId: ALICE_UID,
      date: "2026-12-12",
      totalMinutes: 25,
      combinedMathsMinutes: 25,
      physicsMinutes: 0,
      chemistryMinutes: 0,
      otherMinutes: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(logsRef.doc("2026-12-12").get());
  await assertSucceeds(logsRef.get());

  await assertSucceeds(
    logsRef.doc("2026-12-12").update({
      totalMinutes: 50,
      physicsMinutes: 25,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject mismatched date vs document ID
  await assertFails(
    logsRef.doc("2026-12-13").set({
      userId: ALICE_UID,
      date: "2026-12-12",
      totalMinutes: 25,
      combinedMathsMinutes: 25,
      physicsMinutes: 0,
      chemistryMinutes: 0,
      otherMinutes: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Cross-user isolation: Alice cannot read or write Bob's tasks or focusLogs", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const bobDb = context.firestore();
    const now = new Date(Date.now() - 5000);
    await bobDb.collection("users").doc(BOB_UID).collection("tasks").doc("bob_task").set({
      userId: BOB_UID,
      title: "Organic mechanisms",
      subject: "Chemistry",
      alarmTime: "",
      alarmTriggeredDate: "",
      completed: false,
      spentMinutes: 0,
      createdDate: "2026-12-12",
      createdAt: now,
      updatedAt: now,
    });
    await bobDb.collection("users").doc(BOB_UID).collection("focusLogs").doc("2026-12-12").set({
      userId: BOB_UID,
      date: "2026-12-12",
      totalMinutes: 30,
      combinedMathsMinutes: 0,
      physicsMinutes: 0,
      chemistryMinutes: 30,
      otherMinutes: 0,
      createdAt: now,
      updatedAt: now,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("tasks").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("tasks").doc("bob_task").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("tasks").doc("bob_task").update({
      completed: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("focusLogs").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("focusLogs").doc("2026-12-12").get());
});
