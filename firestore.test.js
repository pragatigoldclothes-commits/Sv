const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_owner_123";
const BOB_UID = "bob_intruder_456";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any Beauty collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(db.collection("users").doc(ALICE_UID).collection("memories").get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("memories").doc("mem_1").set({
      userId: ALICE_UID,
      title: "Secret",
      content: "No auth",
      category: "Personal",
      tags: "owner",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(db.collection("users").doc(ALICE_UID).get());
});

test("Owner can manage memories; cross-user, ghost fields, and @DocumentId 'id' are rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  // Valid create (no 'id' field)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_1").set({
      userId: ALICE_UID,
      title: "Tea Pref",
      content: "Likes ginger chai",
      category: "Prefs",
      tags: "drink,owner",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid partial update (preserves createdAt and userId)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_1").update({
      title: "Favorite Chai",
      updatedAt: updated,
    })
  );

  // Subcollection list succeeds for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").get()
  );

  // Reject immutable createdAt tamper
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_1").update({
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Reject @DocumentId 'id' key in payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_2").set({
      id: "mem_2",
      userId: ALICE_UID,
      title: "Bad",
      content: "Contains id",
      category: "Prefs",
      tags: "bad",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_3").set({
      userId: ALICE_UID,
      title: "Future",
      content: "Tampered clock",
      category: "Prefs",
      tags: "bad",
      createdAt: new Date(Date.now() + 120000),
      updatedAt: created,
    })
  );

  // Reject cross-user read and write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("memories").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_1").delete()
  );
});

test("Tasks support timer tick updates, reject invalid types and shadow fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").set({
      userId: ALICE_UID,
      type: "TIMER",
      title: "Chai Timer",
      detail: "Countdown active",
      targetTimeLabel: "02:00",
      durationSeconds: 120,
      remainingSeconds: 120,
      running: true,
      done: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Timer tick update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").update({
      remainingSeconds: 119,
      running: true,
      done: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject invalid task type enum
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_bad").set({
      userId: ALICE_UID,
      type: "UNKNOWN",
      title: "Bad",
      detail: "",
      targetTimeLabel: "",
      durationSeconds: 0,
      remainingSeconds: 0,
      running: false,
      done: false,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Audit logs are immutable after creation; messages allow streaming text updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("auditLogs").doc("log_1").set({
      userId: ALICE_UID,
      command: "Lock screen",
      status: "BLOCKED",
      voiceScorePercent: 42,
      tier: "LOCK",
      detail: "Owner voice mismatch",
      createdAt: created,
    })
  );

  // Audit logs cannot be tampered with
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("auditLogs").doc("log_1").update({
      status: "VERIFIED",
    })
  );

  // Messages support create without optional null keys + streaming text update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("messages").doc("msg_1").set({
      userId: ALICE_UID,
      sender: "BEAUTY",
      text: "Thinking...",
      voiceScorePercent: 94,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("messages").doc("msg_1").update({
      text: "Ji bilkul! Aapka din ready hai.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
