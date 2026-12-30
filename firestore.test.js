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
const ADMIN_UID = "admin_uid_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfile(uid, ts) {
  return {
    userId: uid,
    displayName: "Rohan Nair",
    age: 29,
    sex: "Male",
    heightCm: 174,
    weightKg: 68.5,
    waistCm: 84,
    hipsCm: 96,
    chestCm: 98,
    dietPreference: "Vegetarian",
    goal: "muscle",
    purchasedSupplement: "Plant / Whey Protein",
    exerciseLevel: "Moderate",
    allergies: ["Peanuts"],
    medicalFlag: false,
    alarmTime: "6:30 AM",
    wakeTime: "6:30 AM",
    sleepTime: "10:30 PM",
    goesToGym: true,
    gymFocus: "Strength & Hypertrophy",
    notificationsEnabled: true,
    onboardingDone: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validSpecialist(adminUid, ts) {
  return {
    name: "Arjun Kulkarni",
    role: "trainer",
    specialty: "Strength & Indian Athletics",
    experienceYears: 7,
    certification: "CSCS · ACE Certified",
    monthlyFee: "₹3,499/mo",
    availability: "Mon–Sat · 6 AM – 9 PM",
    bio: "Specialises in progressive overload and sustainable body recomposition.",
    active: true,
    createdBy: adminUid,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot access user data, specialists, or coach requests", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 5000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, past)));
  await assertFails(unauthDb.collection("specialists").get());
  await assertFails(unauthDb.collection("coachRequests").get());
});

test("Owner can create/update profile including wake, sleep, gym, and notifications fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, created))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      wakeTime: "7:00 AM",
      sleepTime: "11:00 PM",
      alarmTime: "7:00 AM",
      goesToGym: false,
      notificationsEnabled: true,
      updatedAt: updated,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: updated,
    })
  );
});

test("Verified admin manages specialists; non-admins and spoofed unverified email are rejected", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "deven.ascent@gmail.com",
    email_verified: true,
  }).firestore();
  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: "deven.ascent@gmail.com",
    email_verified: false,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  // Non-admin & unverified spoof cannot write specialists
  await assertFails(
    aliceDb.collection("specialists").doc("spec_1").set(validSpecialist(ALICE_UID, created))
  );
  await assertFails(
    spoofDb.collection("specialists").doc("spec_1").set(validSpecialist("spoof_uid", created))
  );

  // Verified admin creates & updates specialist
  await assertSucceeds(
    adminDb.collection("specialists").doc("spec_1").set(validSpecialist(ADMIN_UID, created))
  );
  await assertSucceeds(
    adminDb.collection("specialists").doc("spec_1").update({
      monthlyFee: "₹3,999/mo",
      updatedAt: updated,
    })
  );

  // Signed-in user can read specialists directory
  await assertSucceeds(aliceDb.collection("specialists").get());
  await assertSucceeds(aliceDb.collection("specialists").doc("spec_1").get());
});

test("Coach requests isolate users and allow admin approval/assignment", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "deven.ascent@gmail.com",
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    adminDb.collection("specialists").doc("spec_1").set(validSpecialist(ADMIN_UID, created))
  );

  // Alice creates a valid coach request with status 'requested'
  await assertSucceeds(
    aliceDb.collection("coachRequests").doc("req_1").set({
      userId: ALICE_UID,
      userName: "Alice Rao",
      specialistId: "spec_1",
      specialistName: "Arjun Kulkarni",
      specialistRole: "trainer",
      notes: "Looking for 4-day gym split guidance.",
      status: "requested",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Alice cannot self-assign status to 'assigned'
  await assertFails(
    aliceDb.collection("coachRequests").doc("req_1").update({
      status: "assigned",
      updatedAt: updated,
    })
  );

  // Alice can read her filtered list; Bob cannot read Alice's request
  await assertSucceeds(
    aliceDb.collection("coachRequests").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(bobDb.collection("coachRequests").doc("req_1").get());

  // Admin can list all requests and approve/assign
  await assertSucceeds(adminDb.collection("coachRequests").get());
  await assertSucceeds(
    adminDb.collection("coachRequests").doc("req_1").update({
      status: "assigned",
      updatedAt: updated,
    })
  );
});
