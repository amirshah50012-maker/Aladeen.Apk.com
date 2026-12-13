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

function validUserProfile(uid, ts) {
  return {
    userId: uid,
    displayName: "Aamir Darvish",
    assistantName: "Aladeen",
    wakeWord: "Hey Aladeen",
    language: "Roman Urdu",
    speakingStyle: "Friendly",
    personality: "Helpful",
    selectedVoiceId: "default_tts",
    selectedVoiceName: "Aladeen Original",
    useClonedVoice: false,
    voiceSpeed: 1.0,
    voicePitch: 1.0,
    continuousListening: false,
    memoryEnabled: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users cannot read or write any user data", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID, ts))
  );
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("memories").get()
  );
});

test("User profile create, partial update, cross-user denial, and ghost field rejection", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID, created))
  );

  // Partial update succeeds while preserving createdAt and userId
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      assistantName: "Aladeen Pro",
      voiceSpeed: 1.15,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field on update
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject createdAt mutation
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      displayName: "Future",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Bob cannot read or update Alice's profile
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bob.collection("users").doc(ALICE_UID).update({
      displayName: "Hacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Memories subcollection CRUD and @DocumentId exclusion", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("memories").doc("mem_1").set({
      userId: ALICE_UID,
      title: "Preferred City",
      content: "Karachi, Pakistan",
      category: "FACT",
      approved: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("memories").get()
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("memories").doc("mem_1").update({
      content: "Lahore, Pakistan",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject unexpected @DocumentId `id` key inside document body
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("memories").doc("mem_2").set({
      id: "mem_2",
      userId: ALICE_UID,
      title: "Bad",
      content: "Includes id field",
      category: "FACT",
      approved: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cross-user list denied
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("memories").get()
  );
});

test("Conversations and append-only messages subcollection", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1").set({
      userId: ALICE_UID,
      title: "Karachi Weather",
      preview: "Weather kaisa hai?",
      language: "Roman Urdu",
      messageCount: 2,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    alice
      .collection("users")
      .doc(ALICE_UID)
      .collection("conversations")
      .doc("conv_1")
      .collection("messages")
      .doc("msg_1")
      .set({
        userId: ALICE_UID,
        role: "assistant",
        text: "Karachi ka mausam abhi 28°C hai.",
        weatherCity: "Karachi",
        weatherTempC: 28,
        weatherCondition: "Partly Cloudy",
        createdAt: ts,
      })
  );

  // Messages are append-only (update denied)
  await assertFails(
    alice
      .collection("users")
      .doc(ALICE_UID)
      .collection("conversations")
      .doc("conv_1")
      .collection("messages")
      .doc("msg_1")
      .update({ text: "Tampered" })
  );
});

test("Reminders, Voice Profiles, and Smart Devices CRUD", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("reminders").doc("rem_1").set({
      userId: ALICE_UID,
      title: "Drink Water",
      details: "Subah 9 baje",
      kind: "REMINDER",
      triggerAtMillis: Date.now() + 3600000,
      recurrence: "DAILY",
      completed: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("reminders").doc("rem_1").update({
      completed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("voice_profiles").doc("vp_1").set({
      userId: ALICE_UID,
      name: "Aamir Cloned Voice",
      provider: "ElevenLabs",
      externalVoiceId: "el_voice_abc123",
      sampleCount: 3,
      status: "READY",
      consentGranted: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("smart_devices").doc("dev_1").set({
      userId: ALICE_UID,
      name: "Living Room Lights",
      room: "Lounge",
      deviceType: "LIGHT",
      powerOn: true,
      level: 85,
      webhookUrl: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("smart_devices").doc("dev_1").update({
      powerOn: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("smart_devices").doc("dev_1").delete()
  );
});
