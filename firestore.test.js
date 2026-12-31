const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_A = "owner_alpha";
const OWNER_B = "owner_beta";
const MEMBER_A = "member_alpha";
const ADMIN_EMAIL = "virajpatil1016@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write gyms or members", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("gyms").get());
  await assertFails(unauth.collection("gyms").doc("gym_a").get());
  await assertFails(
    unauth.collection("users").doc(OWNER_A).set({
      userId: OWNER_A,
      displayName: "Rogue",
      role: "owner",
      preferredLang: "en",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Multi-gym strict tenant isolation: Owner B cannot access Owner A gym or members", async () => {
  const ownerA = testEnv.authenticatedContext(OWNER_A).firestore();
  const ownerB = testEnv.authenticatedContext(OWNER_B).firestore();
  const ts = pastDate(10000);

  await assertSucceeds(
    ownerA.collection("gyms").doc("gym_a").set({
      ownerId: OWNER_A,
      name: "Royal Iron Pune",
      city: "Pune",
      address: "FC Road, Pune",
      phone: "9876543210",
      gymCode: "CC1001",
      logoPreset: "crest",
      logoUri: "",
      planTier: "PRO",
      subscriptionStatus: "TRIAL",
      trialEndsEpochMs: Date.now() + 86400000 * 14,
      monthlyFeeInr: 1499,
      activeMembersCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    ownerA.collection("gyms").doc("gym_a").collection("members").doc("mem_1").set({
      gymId: "gym_a",
      ownerId: OWNER_A,
      memberUid: MEMBER_A,
      fullName: "Rohan Deshmukh",
      phone: "9822012345",
      email: "rohan@example.com",
      planId: "plan_1",
      planName: "Gold Annual",
      feeAmountInr: 12000,
      paidAmountInr: 8000,
      dueAmountInr: 4000,
      status: "ACTIVE",
      expiryEpochMs: Date.now() + 86400000 * 60,
      joinEpochMs: Date.now() - 86400000 * 30,
      assignedTrainerId: "tr_1",
      assignedTrainerName: "Vikram Shinde",
      workoutSplit: "Push Pull Legs",
      qrToken: "CC-GYM_A-MEM_1",
      reminderSentCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Owner A filtered query succeeds; unfiltered query fails
  await assertSucceeds(ownerA.collection("gyms").where("ownerId", "==", OWNER_A).get());
  await assertFails(ownerA.collection("gyms").get());
  await assertSucceeds(
    ownerA.collection("gyms").doc("gym_a").collection("members").where("ownerId", "==", OWNER_A).get()
  );

  // Owner B cannot read, list, update, or delete Owner A's gym or members
  await assertFails(ownerB.collection("gyms").doc("gym_a").get());
  await assertFails(ownerB.collection("gyms").doc("gym_a").collection("members").doc("mem_1").get());
  await assertFails(
    ownerB.collection("gyms").doc("gym_a").collection("members").where("ownerId", "==", OWNER_A).get()
  );
  await assertFails(
    ownerB.collection("gyms").doc("gym_a").collection("members").doc("mem_1").update({
      fullName: "Hacked",
      updatedAt: pastDate(),
    })
  );

  // Linked Member A can read their own member record only via memberUid filter
  const memberA = testEnv.authenticatedContext(MEMBER_A).firestore();
  await assertSucceeds(memberA.collection("gyms").doc("gym_a").collection("members").doc("mem_1").get());
  await assertSucceeds(
    memberA.collection("gyms").doc("gym_a").collection("members").where("memberUid", "==", MEMBER_A).get()
  );
  await assertFails(memberA.collection("gyms").doc("gym_a").collection("members").doc("mem_1").delete());
});

test("Shadow fields, DocumentId injection, and future timestamps are rejected", async () => {
  const ownerA = testEnv.authenticatedContext(OWNER_A).firestore();
  const ts = pastDate();

  await assertFails(
    ownerA.collection("users").doc(OWNER_A).set({
      id: OWNER_A,
      userId: OWNER_A,
      displayName: "Bad ID Field",
      role: "owner",
      preferredLang: "en",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(
    ownerA.collection("users").doc(OWNER_A).set({
      userId: OWNER_A,
      displayName: "Admin Escalation",
      role: "admin",
      preferredLang: "en",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(
    ownerA.collection("users").doc(OWNER_A).set({
      userId: OWNER_A,
      displayName: "Future TS",
      role: "owner",
      preferredLang: "en",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: ts,
    })
  );
});

test("Verified Super-Admin can list all gyms and reply to support tickets; spoofed email denied", async () => {
  const ownerA = testEnv.authenticatedContext(OWNER_A).firestore();
  const verifiedAdmin = testEnv.authenticatedContext("admin_uid", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const spoofedAdmin = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    ownerA.collection("support_tickets").doc("tk_1").set({
      gymId: "gym_a",
      gymName: "Royal Iron Pune",
      ownerId: OWNER_A,
      subject: "Razorpay activation",
      message: "Need help activating live payments",
      status: "OPEN",
      priority: "HIGH",
      adminReply: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(spoofedAdmin.collection("support_tickets").get());
  await assertSucceeds(verifiedAdmin.collection("support_tickets").get());
  await assertSucceeds(
    verifiedAdmin.collection("support_tickets").doc("tk_1").update({
      status: "RESOLVED",
      adminReply: "Activated for your account.",
      updatedAt: pastDate(),
    })
  );
});
