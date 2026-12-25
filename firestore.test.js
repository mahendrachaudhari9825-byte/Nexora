const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_nexora_123";
const BOB_UID = "bob_nexora_456";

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

const past = () => new Date(Date.now() - 2000);
const future = () => new Date(Date.now() + 60000);

test("Unauthenticated users cannot read or write any NEXORA collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection(`users/${ALICE_UID}/projects`).get());
  await assertFails(db.collection(`users/${ALICE_UID}/daily_tasks`).get());
  await assertFails(db.collection(`users/${ALICE_UID}/drafts`).get());
  await assertFails(db.collection(`users/${ALICE_UID}/assets`).get());
  await assertFails(db.collection(`users/${ALICE_UID}/decisions`).get());
  await assertFails(db.collection(`users/${ALICE_UID}/stuck_solves`).get());
  await assertFails(db.collection(`users/${ALICE_UID}/timeline`).get());
  await assertFails(db.collection(`users/${ALICE_UID}/playground_sessions`).get());
  await assertFails(
    db.doc(`users/${ALICE_UID}/projects/p1`).set({
      title: "Hack",
      initials: "HK",
      accentKey: "VIOLET",
      progress: 10,
      summary: "",
      stackApps: [],
      notes: "",
      createdAt: past(),
      updatedAt: past(),
    })
  );
});

test("Owner can list empty user-scoped collections and CRUD projects", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = past();

  // Empty list queries must succeed
  await assertSucceeds(db.collection(`users/${ALICE_UID}/projects`).get());
  await assertSucceeds(db.collection(`users/${ALICE_UID}/daily_tasks`).get());
  await assertSucceeds(db.collection(`users/${ALICE_UID}/assets`).get());
  await assertSucceeds(db.collection(`users/${ALICE_UID}/decisions`).get());
  await assertSucceeds(db.collection(`users/${ALICE_UID}/timeline`).get());

  // Valid create (no @DocumentId `id` field)
  await assertSucceeds(
    db.doc(`users/${ALICE_UID}/projects/proj_1`).set({
      title: "Brand film",
      initials: "BF",
      accentKey: "VIOLET",
      progress: 62,
      summary: "Launch teaser film cut.",
      stackApps: ["Figma", "Premiere", "GitHub", "Notion"],
      notes: "Color grade pass pending.",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update preserving createdAt
  await assertSucceeds(
    db.doc(`users/${ALICE_UID}/projects/proj_1`).update({
      progress: 75,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field on create
  await assertFails(
    db.doc(`users/${ALICE_UID}/projects/proj_bad`).set({
      id: "proj_bad",
      title: "Ghost",
      initials: "GH",
      accentKey: "VIOLET",
      progress: 10,
      summary: "",
      stackApps: [],
      notes: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject invalid progress & future timestamp
  await assertFails(
    db.doc(`users/${ALICE_UID}/projects/proj_1`).update({
      progress: 150,
      updatedAt: past(),
    })
  );
  await assertFails(
    db.doc(`users/${ALICE_UID}/projects/proj_1`).update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: past(),
    })
  );
  await assertFails(
    db.doc(`users/${ALICE_UID}/projects/proj_future`).set({
      title: "Future",
      initials: "FT",
      accentKey: "MINT",
      progress: 0,
      summary: "",
      stackApps: [],
      notes: "",
      createdAt: future(),
      updatedAt: future(),
    })
  );

  await assertSucceeds(db.doc(`users/${ALICE_UID}/projects/proj_1`).delete());
});

test("Cross-user isolation blocks Bob from reading or modifying Alice's data", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().doc(`users/${ALICE_UID}/decisions/dec_1`).set({
      title: "Theme palette",
      decisionMade: "Electric violet primary",
      rationale: "High contrast neo-brutalist feel",
      alternatives: "Neutral slate",
      createdAt: past(),
      updatedAt: past(),
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.doc(`users/${ALICE_UID}/decisions/dec_1`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/decisions`).get());
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/decisions/dec_1`).update({
      title: "Hijacked",
      updatedAt: past(),
    })
  );
  await assertFails(bobDb.doc(`users/${ALICE_UID}/decisions/dec_1`).delete());
});

test("Daily tasks, drafts, assets, decisions, stuck_solves, and timeline match rules", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = past();

  // Daily task with clean `completed` field
  await assertSucceeds(
    db.doc(`users/${ALICE_UID}/daily_tasks/task_1`).set({
      title: "Export brand film v2",
      completed: false,
      sortOrder: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    db.doc(`users/${ALICE_UID}/daily_tasks/task_1`).update({
      completed: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Draft
  await assertSucceeds(
    db.doc(`users/${ALICE_UID}/drafts/draft_1`).set({
      title: "Brand film",
      appsCount: 4,
      progress: 62,
      snapshotNote: "Auto-saved working stack.",
      hoursLeft: 23,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Asset
  await assertSucceeds(
    db.doc(`users/${ALICE_UID}/assets/asset_1`).set({
      title: "Handoff spec",
      category: "SPEC",
      content: "Compose component tokens",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Decision (unlocked full access)
  await assertSucceeds(
    db.doc(`users/${ALICE_UID}/decisions/dec_1`).set({
      title: "Lamp theme switch",
      decisionMade: "Hanging pull-cord lamp",
      rationale: "Playful tactile signature",
      alternatives: "Standard toggle",
      aiSummary: "Strong brand recall with low cognitive load.",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Stuck solve (immutable)
  await assertSucceeds(
    db.doc(`users/${ALICE_UID}/stuck_solves/solve_1`).set({
      blocker: "Build failing on Hilt",
      steps: ["Sync Gradle", "Check KSP", "Rebuild"],
      source: "STUCK_SOLVER",
      createdAt: ts,
    })
  );
  await assertFails(
    db.doc(`users/${ALICE_UID}/stuck_solves/solve_1`).update({
      blocker: "Tampered",
    })
  );

  // Timeline event (immutable)
  await assertSucceeds(
    db.doc(`users/${ALICE_UID}/timeline/ev_1`).set({
      eventType: "TASK_DONE",
      title: "Completed Export brand film v2",
      detail: "Daily Top 3",
      accentKey: "MINT",
      createdAt: ts,
    })
  );
  await assertFails(
    db.doc(`users/${ALICE_UID}/timeline/ev_1`).update({
      title: "Tampered",
    })
  );

  // Playground sessions (AI Studio Replica)
  await assertSucceeds(
    db.doc(`users/${ALICE_UID}/playground_sessions/sess_1`).set({
      title: "Compose pricing card",
      projectId: "proj_1",
      modelId: "gemini-4-hydrogen",
      effortKey: "HIGH",
      systemInstruction: "You are a principal Android engineer.",
      temperature: 0.7,
      topP: 0.95,
      maxOutputTokens: 4096,
      toolsEnabled: ["SEARCH"],
      messagesJson: "[]",
      messageCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    db.doc(`users/${ALICE_UID}/playground_sessions/sess_1`).update({
      modelId: "gemini-helium",
      effortKey: "MAX",
      messageCount: 2,
      messagesJson: '[{"id":"1","role":"user","text":"hi"}]',
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(
    db.doc(`users/${ALICE_UID}/playground_sessions/sess_bad`).set({
      title: "Bad effort",
      modelId: "gemini-4-hydrogen",
      effortKey: "TURBO_INVALID",
      systemInstruction: "",
      temperature: 0.7,
      topP: 0.95,
      maxOutputTokens: 4096,
      toolsEnabled: [],
      messagesJson: "[]",
      messageCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(db.doc(`users/${ALICE_UID}/playground_sessions/sess_1`).delete());
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection(`users/${ALICE_UID}/playground_sessions`).get());
});

