const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_creator_123";
const BOB_UID = "bob_creator_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, timestamp = new Date(Date.now() - 10000)) {
  return {
    userId: uid,
    fullName: "Aarav Mehta",
    username: "aaravcreates",
    bio: "Tech creator covering cameras, workflows, and productivity.",
    niche: "Technology",
    preferredLanguage: "English",
    mainPlatform: "YouTube",
    otherPlatforms: ["Instagram", "LinkedIn"],
    followerRange: "Growing (10K - 50K)",
    experienceLevel: "Intermediate",
    primaryObjective: "Land Brand Deals",
    monthlyContentGoal: 16,
    monthlyFollowerGoal: 2500,
    currencyCode: "INR",
    onboardingCompleted: true,
    createdAt: timestamp,
    updatedAt: timestamp,
  };
}

function validIdeaPayload(uid, timestamp = new Date(Date.now() - 10000)) {
  return {
    userId: uid,
    title: "5 Desk Upgrades Under ₹3,000",
    summary: "Practical budget desk tweaks that elevate camera quality and focus.",
    targetAudience: "Beginner YouTube creators and students",
    hook: "You don't need a ₹1 lakh studio to look cinematic on camera.",
    contentFormat: "YouTube long-form",
    platform: "YouTube",
    category: "Technology",
    language: "English",
    tone: "Crisp & practical",
    objective: "Grow Audience",
    valueProposition: "Immediate visual upgrade on a tight budget.",
    thumbnailConcept: "Split before/after desk lighting with minimal gold badge",
    suggestedDuration: "8 - 10 minutes",
    suggestedCta: "Comment your desk setup budget for part 2.",
    contentStructure: ["Hook", "Lighting tweak", "Cable discipline", "Mic placement", "CTA"],
    favorite: false,
    queuedForPlanner: false,
    plannerNote: "",
    createdAt: timestamp,
    updatedAt: timestamp,
  };
}

function validScriptPayload(uid, timestamp = new Date(Date.now() - 10000)) {
  return {
    userId: uid,
    title: "Minimalist Studio Tour",
    topic: "Creator desk lighting and audio",
    platform: "YouTube",
    format: "YouTube long-form",
    language: "English",
    duration: "8 minutes",
    targetAudience: "Tech creators",
    tone: "Calm & authoritative",
    storytellingStyle: "Problem to solution",
    objective: "Grow Audience",
    folder: "YouTube",
    content: "## Opening Hook\nMost creators spend money in the wrong order.",
    wordCount: 9,
    estimatedSeconds: 4,
    favorite: false,
    revisionCount: 1,
    lastEditedSummary: "Initial draft",
    createdAt: timestamp,
    updatedAt: timestamp,
  };
}

function validBrainMessagePayload(uid, role = "user", timestamp = new Date(Date.now() - 10000)) {
  return {
    userId: uid,
    role,
    text: "Suggest three high-retention hooks for a camera gear video.",
    saved: false,
    createdAt: timestamp,
    updatedAt: timestamp,
  };
}

function validPlannerItemPayload(uid, timestamp = new Date(Date.now() - 10000)) {
  return {
    userId: uid,
    title: "Film Camera Lighting Comparison",
    description: "Compare softbox vs LED tube setups for small bedrooms.",
    platform: "YouTube",
    format: "YouTube long-form",
    status: "In Progress",
    priority: "High",
    scheduledDate: "2026-12-30",
    scheduledTime: "18:30",
    reminderEnabled: true,
    reminderMinutesBefore: 60,
    checklistNotes: "Test mic gain before rolling",
    createdAt: timestamp,
    updatedAt: timestamp,
  };
}

function validTaskPayload(uid, timestamp = new Date(Date.now() - 10000)) {
  return {
    userId: uid,
    title: "Export final thumbnail variants",
    dueDate: "2026-12-30",
    category: "Editing",
    priority: "Medium",
    completed: false,
    createdAt: timestamp,
    updatedAt: timestamp,
  };
}

function validGrowthSnapshotPayload(uid, timestamp = new Date(Date.now() - 10000)) {
  return {
    userId: uid,
    platform: "YouTube",
    snapshotDate: "2026-12-28",
    followers: 12400,
    views: 84200,
    engagementRate: 4.8,
    postsCount: 6,
    notes: "End of December snapshot",
    createdAt: timestamp,
    updatedAt: timestamp,
  };
}

function validBrandDealPayload(uid, timestamp = new Date(Date.now() - 10000)) {
  return {
    userId: uid,
    brandName: "Luma Optics",
    contactName: "Maya Patel",
    contactEmail: "maya@lumaoptics.example",
    campaignTitle: "Key Light Studio Integration",
    platform: "YouTube",
    deliverables: "1x 60s mid-roll integration + 1 Short",
    stage: "Signed",
    currencyCode: "INR",
    dealAmount: 45000,
    amountReceived: 22500,
    dueDate: "2027-01-15",
    notes: "50% advance received",
    createdAt: timestamp,
    updatedAt: timestamp,
  };
}

function validFinanceEntryPayload(uid, timestamp = new Date(Date.now() - 10000)) {
  return {
    userId: uid,
    entryType: "Income",
    title: "Luma Optics Advance",
    category: "Brand Deal",
    amount: 22500,
    currencyCode: "INR",
    entryDate: "2026-12-28",
    paymentStatus: "Received",
    counterparty: "Luma Optics",
    notes: "50% deposit",
    createdAt: timestamp,
    updatedAt: timestamp,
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

test("Unauthenticated user cannot read, list, create, update, or delete profiles or Milestone 2 data", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("ideas").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("scripts").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("conversations").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("plannerItems").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("tasks").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("growthSnapshots").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("brandDeals").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("financeEntries").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("ideas").doc("idea_1").set(validIdeaPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("plannerItems").doc("plan_1").set(validPlannerItemPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("brandDeals").doc("deal_1").set(validBrandDealPayload(ALICE_UID))
  );
});

test("Authenticated owner CRUD works for profile, ideas, scripts, and conversations", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const later = new Date(Date.now() - 1000);

  // Profile
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created)));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      monthlyContentGoal: 20,
      updatedAt: later,
    })
  );

  // Ideas
  const ideaRef = aliceDb.collection("users").doc(ALICE_UID).collection("ideas").doc("idea_1");
  await assertSucceeds(ideaRef.set(validIdeaPayload(ALICE_UID, created)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("ideas").get());
  await assertSucceeds(ideaRef.update({ favorite: true, queuedForPlanner: true, plannerNote: "Shoot Friday", updatedAt: later }));
  await assertSucceeds(ideaRef.delete());

  // Scripts
  const scriptRef = aliceDb.collection("users").doc(ALICE_UID).collection("scripts").doc("script_1");
  await assertSucceeds(scriptRef.set(validScriptPayload(ALICE_UID, created)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("scripts").get());
  await assertSucceeds(scriptRef.update({ content: "Updated hook", wordCount: 2, estimatedSeconds: 1, revisionCount: 2, updatedAt: later }));
  await assertSucceeds(scriptRef.delete());

  // Conversations
  const msgRef = aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("msg_1");
  await assertSucceeds(msgRef.set(validBrainMessagePayload(ALICE_UID, "model", created)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("conversations").get());
  await assertSucceeds(msgRef.update({ saved: true, updatedAt: later }));
  await assertSucceeds(msgRef.delete());

  // PlannerItems
  const planRef = aliceDb.collection("users").doc(ALICE_UID).collection("plannerItems").doc("plan_1");
  await assertSucceeds(planRef.set(validPlannerItemPayload(ALICE_UID, created)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("plannerItems").get());
  await assertSucceeds(planRef.update({ status: "Published", reminderEnabled: false, updatedAt: later }));
  await assertSucceeds(planRef.delete());

  // Tasks
  const taskRef = aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1");
  await assertSucceeds(taskRef.set(validTaskPayload(ALICE_UID, created)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("tasks").get());
  await assertSucceeds(taskRef.update({ completed: true, updatedAt: later }));
  await assertSucceeds(taskRef.delete());

  // GrowthSnapshots
  const snapRef = aliceDb.collection("users").doc(ALICE_UID).collection("growthSnapshots").doc("snap_1");
  await assertSucceeds(snapRef.set(validGrowthSnapshotPayload(ALICE_UID, created)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("growthSnapshots").get());
  await assertSucceeds(snapRef.update({ followers: 12650, updatedAt: later }));
  await assertSucceeds(snapRef.delete());

  // BrandDeals
  const dealRef = aliceDb.collection("users").doc(ALICE_UID).collection("brandDeals").doc("deal_1");
  await assertSucceeds(dealRef.set(validBrandDealPayload(ALICE_UID, created)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("brandDeals").get());
  await assertSucceeds(dealRef.update({ stage: "Paid", amountReceived: 45000, updatedAt: later }));
  await assertSucceeds(dealRef.delete());

  // FinanceEntries
  const finRef = aliceDb.collection("users").doc(ALICE_UID).collection("financeEntries").doc("fin_1");
  await assertSucceeds(finRef.set(validFinanceEntryPayload(ALICE_UID, created)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("financeEntries").get());
  await assertSucceeds(finRef.update({ amount: 23000, updatedAt: later }));
  await assertSucceeds(finRef.delete());
});

test("Cross-user access is strictly denied across all Milestone 2 subcollections", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const bobRoot = context.firestore().collection("users").doc(BOB_UID);
    await bobRoot.set(validProfilePayload(BOB_UID));
    await bobRoot.collection("ideas").doc("idea_b").set(validIdeaPayload(BOB_UID));
    await bobRoot.collection("scripts").doc("script_b").set(validScriptPayload(BOB_UID));
    await bobRoot.collection("conversations").doc("msg_b").set(validBrainMessagePayload(BOB_UID, "model"));
    await bobRoot.collection("plannerItems").doc("plan_b").set(validPlannerItemPayload(BOB_UID));
    await bobRoot.collection("tasks").doc("task_b").set(validTaskPayload(BOB_UID));
    await bobRoot.collection("growthSnapshots").doc("snap_b").set(validGrowthSnapshotPayload(BOB_UID));
    await bobRoot.collection("brandDeals").doc("deal_b").set(validBrandDealPayload(BOB_UID));
    await bobRoot.collection("financeEntries").doc("fin_b").set(validFinanceEntryPayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobRoot = aliceDb.collection("users").doc(BOB_UID);
  await assertFails(bobRoot.get());
  await assertFails(bobRoot.collection("ideas").get());
  await assertFails(bobRoot.collection("scripts").get());
  await assertFails(bobRoot.collection("conversations").get());
  await assertFails(bobRoot.collection("plannerItems").get());
  await assertFails(bobRoot.collection("tasks").get());
  await assertFails(bobRoot.collection("growthSnapshots").get());
  await assertFails(bobRoot.collection("brandDeals").get());
  await assertFails(bobRoot.collection("financeEntries").get());
  await assertFails(bobRoot.collection("ideas").doc("idea_b").delete());
  await assertFails(bobRoot.collection("plannerItems").doc("plan_b").delete());
  await assertFails(bobRoot.collection("brandDeals").doc("deal_b").delete());
  await assertFails(bobRoot.collection("financeEntries").doc("fin_b").delete());
  await assertFails(bobRoot.collection("tasks").doc("task_b").update({ completed: true, updatedAt: new Date(Date.now() - 500) }));
  await assertFails(bobRoot.collection("scripts").doc("script_b").update({ title: "Hijack", updatedAt: new Date(Date.now() - 500) }));
  await assertFails(bobRoot.collection("conversations").doc("msg_b").update({ saved: true, updatedAt: new Date(Date.now() - 500) }));
});

test("Invalid roles, shadow fields, immutable mutations, and future timestamps are rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Reject @DocumentId id field on idea
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("ideas").doc("bad_idea")
      .set({ ...validIdeaPayload(ALICE_UID), id: "bad_idea" })
  );

  // Reject invalid role on conversation message
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("bad_msg")
      .set(validBrainMessagePayload(ALICE_UID, "system"))
  );

  // Reject mutating role on conversation message
  const msgRef = aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("ok_msg");
  await assertSucceeds(msgRef.set(validBrainMessagePayload(ALICE_UID, "model")));
  await assertFails(msgRef.update({ role: "user", updatedAt: new Date(Date.now() - 500) }));

  // Reject future timestamp on script
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("scripts").doc("future_script")
      .set(validScriptPayload(ALICE_UID, new Date(Date.now() + 60000)))
  );

  // Reject oversized content script mutation
  const scriptRef = aliceDb.collection("users").doc(ALICE_UID).collection("scripts").doc("ok_script");
  await assertSucceeds(scriptRef.set(validScriptPayload(ALICE_UID)));
  await assertFails(scriptRef.update({ createdAt: new Date(Date.now() - 500), updatedAt: new Date(Date.now() - 500) }));
  await assertFails(scriptRef.update({ wordCount: 999999, updatedAt: new Date(Date.now() - 500) }));

  // Reject invalid status/date/time on plannerItem
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("plannerItems").doc("bad_status")
      .set({ ...validPlannerItemPayload(ALICE_UID), status: "Archived" })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("plannerItems").doc("bad_date")
      .set({ ...validPlannerItemPayload(ALICE_UID), scheduledDate: "30-12-2026" })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("plannerItems").doc("bad_time")
      .set({ ...validPlannerItemPayload(ALICE_UID), scheduledTime: "25:99" })
  );

  // Reject invalid priority or shadow field on task
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("bad_task")
      .set({ ...validTaskPayload(ALICE_UID), priority: "Urgent" })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("bad_shadow")
      .set({ ...validTaskPayload(ALICE_UID), id: "bad_shadow" })
  );

  // Reject invalid stage, negative amount, invalid currency, invalid entryType on Milestone 4
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("growthSnapshots").doc("bad_eng")
      .set({ ...validGrowthSnapshotPayload(ALICE_UID), engagementRate: 150 })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("brandDeals").doc("bad_stage")
      .set({ ...validBrandDealPayload(ALICE_UID), stage: "Pending" })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("brandDeals").doc("neg_amt")
      .set({ ...validBrandDealPayload(ALICE_UID), dealAmount: -100 })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("financeEntries").doc("bad_type")
      .set({ ...validFinanceEntryPayload(ALICE_UID), entryType: "Refund" })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("financeEntries").doc("bad_curr")
      .set({ ...validFinanceEntryPayload(ALICE_UID), currencyCode: "JPY" })
  );
});
