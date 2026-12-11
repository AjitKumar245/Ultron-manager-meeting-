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

test("Unauthenticated user cannot read or write any Ultron AI collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/tasks`).get());
  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}/tasks/t1`).set({
      userId: ALICE_UID,
      title: "Unauthorized",
      category: "GENERAL",
      priority: "HIGH",
      completed: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(unauthDb.doc(`users/${ALICE_UID}`).get());
});

test("User profile create, partial update, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}`).set({
      userId: ALICE_UID,
      displayName: "Ajit Kumar",
      language: "EN",
      biometricLockEnabled: true,
      voiceAutoSpeak: true,
      voicePitch: 0.85,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}`).update({
      language: "HI",
      dailyBriefing: "Good morning, Sir. Priority briefing ready.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification and ghost fields
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}`).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}`).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user isolation
  await assertFails(bobDb.doc(`users/${ALICE_UID}`).get());
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}`).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Tasks CRUD, validation, @DocumentId exclusion, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/tasks/task_1`).set({
      userId: ALICE_UID,
      title: "Review Quantum Computing Paper",
      category: "RESEARCH",
      priority: "HIGH",
      completed: false,
      dueLabel: "Today 5:00 PM",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/tasks`).get());

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/tasks/task_1`).update({
      completed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject extra @DocumentId `id` field
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/tasks/task_2`).set({
      id: "task_2",
      userId: ALICE_UID,
      title: "Invalid",
      category: "GENERAL",
      priority: "LOW",
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/tasks/task_3`).set({
      userId: ALICE_UID,
      title: "Future",
      category: "GENERAL",
      priority: "LOW",
      completed: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user isolation
  await assertFails(bobDb.collection(`users/${ALICE_UID}/tasks`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/tasks/task_1`).delete());
});

test("Meetings terminal state locking after COMPLETED", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/meetings/meet_1`).set({
      userId: ALICE_UID,
      title: "ULTRON AI Architecture Review",
      agenda: "Milestone 1 roadmap and Google Meet coordination",
      scheduledLabel: "Tomorrow 10:30 AM",
      meetUrl: "https://meet.google.com/abc-defg-hij",
      venue: "Tech Hub Studio",
      notes: "Prepare holographic UI prototype.",
      status: "SCHEDULED",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/meetings/meet_1`).update({
      status: "COMPLETED",
      notes: "Completed architecture walkthrough.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal state lock: once COMPLETED, updates must fail
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/meetings/meet_1`).update({
      notes: "Tampered post-completion",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Research entries CRUD and domain validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/research/res_1`).set({
      userId: ALICE_UID,
      title: "Scientific Method & Epistemology",
      domain: "PHILOSOPHY",
      summary: "Popper falsifiability and empirical synthesis.",
      nextStep: "Compare with Bayesian inference.",
      pinned: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/research/res_2`).set({
      userId: ALICE_UID,
      title: "Bad Domain",
      domain: "INVALID_DOMAIN",
      summary: "Test",
      nextStep: "Test",
      pinned: false,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Communication drafts approval state machine and terminal lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/communications/comm_1`).set({
      userId: ALICE_UID,
      channel: "WHATSAPP",
      recipient: "Research Group",
      subject: "AI Lab Sync",
      draftBody: "Reminder: Google Meet sync at 10:30 AM.",
      approvalStatus: "PENDING_APPROVAL",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cannot skip APPROVED straight to DISPATCHED? Actually let's test PENDING -> APPROVED -> DISPATCHED
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/communications/comm_1`).update({
      approvalStatus: "DISPATCHED",
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/communications/comm_1`).update({
      approvalStatus: "APPROVED",
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/communications/comm_1`).update({
      approvalStatus: "DISPATCHED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal lock after DISPATCHED
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/communications/comm_1`).update({
      draftBody: "Edited after dispatch",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
