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

function validConfig(uid) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    initialBet: 1.0,
    maxSteps: 7,
    multiplier: 2.0,
    resetAmount: 1.0,
    maxBetLimit: 500.0,
    stopLossLimit: 200.0,
    takeProfitLimit: 300.0,
    virtualBalance: 1000.0,
    startingBalance: 1000.0,
    language: "bn",
    darkTheme: true,
    soundEnabled: true,
    selectedPlatform: "DKWIN",
    currentStep: 1,
    totalBets: 0,
    totalWins: 0,
    totalLosses: 0,
    netProfitLoss: 0.0,
    createdAt: now,
    updatedAt: now,
  };
}

function validRound() {
  return {
    roundId: "SIM-20261226-0001",
    signal: "BIG",
    confidence: 61,
    betAmount: 1.0,
    resultNumber: 7,
    resultLabel: "BIG",
    outcome: "WIN",
    stepNumber: 1,
    balanceAfter: 1000.96,
    profitDelta: 0.96,
    aiReason: "Simulated streak pattern analysis (not guaranteed).",
    mode: "AUTO",
    dataSource: "SIMULATED",
    createdAt: new Date(Date.now() - 1000),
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

test("Unauthenticated user denied on all paths", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).set(validConfig(ALICE_UID)));
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("rounds").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("chatMessages").get());
});

test("Owner can create, read, and partially update UserConfig", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ref = alice.collection("users").doc(ALICE_UID);

  await assertSucceeds(ref.set(validConfig(ALICE_UID)));
  await assertSucceeds(ref.get());
  await assertSucceeds(
    ref.update({
      virtualBalance: 1005.5,
      currentStep: 2,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field
  await assertFails(
    ref.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Reject immutable userId / createdAt change
  await assertFails(
    ref.update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 300),
    })
  );
  await assertFails(
    ref.update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject future timestamp
  await assertFails(
    ref.update({
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject out-of-range maxSteps
  await assertFails(
    ref.update({
      maxSteps: 50,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Cross-user access blocked for config, rounds, and chat", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(alice.collection("users").doc(ALICE_UID).set(validConfig(ALICE_UID)));
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("rounds").doc("r1").set(validRound())
  );

  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").doc(ALICE_UID).update({ darkTheme: false }));
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("rounds").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("rounds").doc("r1").delete());
});

test("Rounds are immutable ledger entries scoped to owner", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const roundsRef = alice.collection("users").doc(ALICE_UID).collection("rounds");

  await assertSucceeds(roundsRef.doc("round_1").set(validRound()));
  await assertSucceeds(roundsRef.orderBy("createdAt", "desc").limit(50).get());
  await assertFails(roundsRef.doc("round_1").update({ outcome: "WIN" }));
  await assertFails(
    roundsRef.doc("round_bad").set({
      ...validRound(),
      dataSource: "LIVE_VERIFIED",
    })
  );
  await assertFails(
    roundsRef.doc("round_with_id").set({
      ...validRound(),
      id: "round_with_id",
    })
  );
  await assertSucceeds(roundsRef.doc("round_1").delete());
});

test("ChatMessages accept optional roundContext and reject invalid sender", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const chatRef = alice.collection("users").doc(ALICE_UID).collection("chatMessages");

  await assertSucceeds(
    chatRef.doc("m1").set({
      sender: "USER",
      text: "বর্তমান সিগন্যাল ব্যাখ্যা করো",
      roundContext: "SIM-20261226-0001",
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    chatRef.doc("m2").set({
      sender: "AI",
      text: "সতর্কতা: এটি সম্পূর্ণ সিমুলেশন।",
      createdAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(chatRef.orderBy("createdAt", "asc").limit(100).get());
  await assertFails(
    chatRef.doc("m3").set({
      sender: "SYSTEM",
      text: "bad",
      createdAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(chatRef.doc("m1").update({ text: "tampered" }));
});
