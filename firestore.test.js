const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const PATIENT_ALICE_UID = "anon_alice_uid";
const PATIENT_ALICE_PHONE = "01012345678";
const PATIENT_BOB_UID = "anon_bob_uid";
const PATIENT_BOB_PHONE = "01198765432";
const PHARMACIST_UID = "anon_pharmacist_uid";
const PHARMACIST_PHONE = "01006598259";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validSessionPayload(uid, phone, name, role = "patient") {
  return {
    uid,
    phone,
    name,
    role,
    updatedAt: new Date(Date.now() - 1000),
  };
}

function validConversationPayload(patientId, overrides = {}) {
  return {
    patientId,
    patientName: "Sara Ahmed",
    patientPhone: patientId,
    lastMessage: "Hello pharmacist",
    lastMessageType: "text",
    lastMessageAt: new Date(Date.now() - 1000),
    unreadForPharmacist: 1,
    unreadForPatient: 0,
    status: "open",
    ...overrides,
  };
}

function validTextMessagePayload(senderId, senderRole = "patient", overrides = {}) {
  return {
    senderId,
    senderRole,
    type: "text",
    text: "Is Panadol Extra safe with blood pressure meds?",
    status: "sent",
    createdAt: new Date(Date.now() - 1000),
    ...overrides,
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

test("1. Anonymous patient registers phone session and reads/writes own conversation, long audio (>120s), and file attachments -> allowed", async () => {
  const aliceDb = testEnv.authenticatedContext(PATIENT_ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb
      .collection("chatSessions")
      .doc(PATIENT_ALICE_UID)
      .set(validSessionPayload(PATIENT_ALICE_UID, PATIENT_ALICE_PHONE, "Sara Ahmed", "patient"))
  );

  const chatRef = aliceDb.collection("chats").doc(PATIENT_ALICE_PHONE);
  await assertSucceeds(
    chatRef.set(validConversationPayload(PATIENT_ALICE_PHONE, { lastMessage: "", unreadForPharmacist: 0 }))
  );
  await assertSucceeds(chatRef.get());
  await assertSucceeds(
    chatRef.update({
      patientName: "Sara M. Ahmed",
      patientPhone: PATIENT_ALICE_PHONE,
    })
  );

  await assertSucceeds(
    chatRef.collection("messages").doc("msg_1").set(validTextMessagePayload(PATIENT_ALICE_UID, "patient"))
  );

  // Long voice note (10 minutes = 600s, no duration cap)
  await assertSucceeds(
    chatRef.collection("messages").doc("msg_audio_long").set({
      senderId: PATIENT_ALICE_UID,
      senderRole: "patient",
      type: "audio",
      mediaUrl: "https://firebasestorage.googleapis.com/v0/b/bucket/o/chats%2F01012345678%2Faudio%2Fa.m4a",
      mediaDuration: 600,
      mediaName: "voice_note.m4a",
      mediaSize: 4800000,
      mediaMimeType: "audio/mp4",
      status: "sent",
      createdAt: new Date(Date.now() - 300),
    })
  );

  // File attachment (PDF up to 50 MB)
  await assertSucceeds(
    chatRef.collection("messages").doc("msg_file_1").set({
      senderId: PATIENT_ALICE_UID,
      senderRole: "patient",
      type: "file",
      mediaUrl: "https://firebasestorage.googleapis.com/v0/b/bucket/o/chats%2F01012345678%2Ffiles%2Flab.pdf",
      mediaName: "blood_test_report.pdf",
      mediaSize: 12 * 1024 * 1024,
      mediaMimeType: "application/pdf",
      status: "sent",
      createdAt: new Date(Date.now() - 200),
    })
  );
});

test("2. Patient cannot spoof pharmacist role in chatSessions or read/write another patient's conversation -> denied", async () => {
  const aliceDb = testEnv.authenticatedContext(PATIENT_ALICE_UID).firestore();
  // Attempting to register pharmacist role with a non-pharmacist phone -> denied
  await assertFails(
    aliceDb
      .collection("chatSessions")
      .doc(PATIENT_ALICE_UID)
      .set(validSessionPayload(PATIENT_ALICE_UID, PATIENT_ALICE_PHONE, "Fake Pharmacist", "pharmacist"))
  );

  // Register legitimate patient session
  await assertSucceeds(
    aliceDb
      .collection("chatSessions")
      .doc(PATIENT_ALICE_UID)
      .set(validSessionPayload(PATIENT_ALICE_UID, PATIENT_ALICE_PHONE, "Sara Ahmed", "patient"))
  );

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("chats").doc(PATIENT_BOB_PHONE).set(validConversationPayload(PATIENT_BOB_PHONE));
    await db
      .collection("chats")
      .doc(PATIENT_BOB_PHONE)
      .collection("messages")
      .doc("bob_msg")
      .set(validTextMessagePayload(PATIENT_BOB_UID, "patient"));
  });

  await assertFails(aliceDb.collection("chats").doc(PATIENT_BOB_PHONE).get());
  await assertFails(aliceDb.collection("chats").get());
  await assertFails(
    aliceDb.collection("chats").doc(PATIENT_BOB_PHONE).collection("messages").get()
  );
  await assertFails(
    aliceDb
      .collection("chats")
      .doc(PATIENT_BOB_PHONE)
      .collection("messages")
      .doc("intrude")
      .set(validTextMessagePayload(PATIENT_ALICE_UID, "patient"))
  );
});

test("3. Pharmacist (registered phone 01006598259) reads all conversations, replies, marks read, and resolves -> allowed", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("chats").doc(PATIENT_ALICE_PHONE).set(validConversationPayload(PATIENT_ALICE_PHONE));
    await db
      .collection("chats")
      .doc(PATIENT_ALICE_PHONE)
      .collection("messages")
      .doc("m_patient")
      .set(validTextMessagePayload(PATIENT_ALICE_UID, "patient"));
  });

  const pharmacistDb = testEnv.authenticatedContext(PHARMACIST_UID).firestore();
  await assertSucceeds(
    pharmacistDb
      .collection("chatSessions")
      .doc(PHARMACIST_UID)
      .set(validSessionPayload(PHARMACIST_UID, PHARMACIST_PHONE, "Dawak Pharmacist", "pharmacist"))
  );

  await assertSucceeds(pharmacistDb.collection("chats").orderBy("lastMessageAt", "desc").get());
  await assertSucceeds(
    pharmacistDb.collection("chats").doc(PATIENT_ALICE_PHONE).collection("messages").get()
  );
  await assertSucceeds(
    pharmacistDb
      .collection("chats")
      .doc(PATIENT_ALICE_PHONE)
      .collection("messages")
      .doc("m_patient")
      .update({ status: "read" })
  );
  await assertSucceeds(
    pharmacistDb
      .collection("chats")
      .doc(PATIENT_ALICE_PHONE)
      .collection("messages")
      .doc("m_pharm_reply")
      .set(validTextMessagePayload(PHARMACIST_UID, "pharmacist", { text: "Yes, safe at standard dose." }))
  );
  await assertSucceeds(
    pharmacistDb.collection("chats").doc(PATIENT_ALICE_PHONE).update({
      status: "resolved",
      unreadForPatient: 1,
      unreadForPharmacist: 0,
      lastMessage: "Yes, safe at standard dose.",
      lastMessageType: "text",
      lastMessageAt: new Date(Date.now() - 200),
    })
  );
});

test("4. Unauthenticated users are denied everywhere", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("chats").get());
  await assertFails(unauthDb.collection("chats").doc(PATIENT_ALICE_PHONE).get());
  await assertFails(
    unauthDb
      .collection("chatSessions")
      .doc("unauth")
      .set(validSessionPayload("unauth", PATIENT_ALICE_PHONE, "Anon", "patient"))
  );
});

test("5. Validation blocks base64 data URIs in mediaUrl, files > 50 MB, and text > 2000 chars", async () => {
  const aliceDb = testEnv.authenticatedContext(PATIENT_ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb
      .collection("chatSessions")
      .doc(PATIENT_ALICE_UID)
      .set(validSessionPayload(PATIENT_ALICE_UID, PATIENT_ALICE_PHONE, "Sara Ahmed", "patient"))
  );
  const chatRef = aliceDb.collection("chats").doc(PATIENT_ALICE_PHONE);
  await assertSucceeds(chatRef.set(validConversationPayload(PATIENT_ALICE_PHONE)));

  // Reject base64 data URI in Firestore
  await assertFails(
    chatRef.collection("messages").doc("bad_base64").set({
      senderId: PATIENT_ALICE_UID,
      senderRole: "patient",
      type: "audio",
      mediaUrl: "data:audio/mp4;base64,AAAA",
      status: "sent",
      createdAt: new Date(Date.now() - 300),
    })
  );

  // Reject > 50 MB metadata size
  await assertFails(
    chatRef.collection("messages").doc("too_big_file").set({
      senderId: PATIENT_ALICE_UID,
      senderRole: "patient",
      type: "file",
      mediaUrl: "https://firebasestorage.googleapis.com/v0/b/bucket/o/big.zip",
      mediaName: "big.zip",
      mediaSize: 50 * 1024 * 1024 + 1,
      status: "sent",
      createdAt: new Date(Date.now() - 300),
    })
  );

  // Reject > 2000 chars text
  await assertFails(
    chatRef
      .collection("messages")
      .doc("too_long")
      .set(validTextMessagePayload(PATIENT_ALICE_UID, "patient", { text: "a".repeat(2001) }))
  );
});

test("6. Chunked Firestore voice message lifecycle: create sending -> write <=500KB chunks -> flip sent -> pharmacist reads chunks; oversized chunk & outsider denied", async () => {
  const aliceDb = testEnv.authenticatedContext(PATIENT_ALICE_UID).firestore();
  const pharmacistDb = testEnv.authenticatedContext(PHARMACIST_UID).firestore();
  const bobDb = testEnv.authenticatedContext(PATIENT_BOB_UID).firestore();

  await assertSucceeds(
    aliceDb
      .collection("chatSessions")
      .doc(PATIENT_ALICE_UID)
      .set(validSessionPayload(PATIENT_ALICE_UID, PATIENT_ALICE_PHONE, "Sara Ahmed", "patient"))
  );
  await assertSucceeds(
    pharmacistDb
      .collection("chatSessions")
      .doc(PHARMACIST_UID)
      .set(validSessionPayload(PHARMACIST_UID, PHARMACIST_PHONE, "Dawak Pharmacist", "pharmacist"))
  );
  await assertSucceeds(
    bobDb
      .collection("chatSessions")
      .doc(PATIENT_BOB_UID)
      .set(validSessionPayload(PATIENT_BOB_UID, PATIENT_BOB_PHONE, "Bob", "patient"))
  );

  const chatRef = aliceDb.collection("chats").doc(PATIENT_ALICE_PHONE);
  await assertSucceeds(chatRef.set(validConversationPayload(PATIENT_ALICE_PHONE)));

  const msgRef = chatRef.collection("messages").doc("voice_chunked_1");
  // 1. Main doc created with status='sending', type='voice', chunkCount=2, and 40-bar waveform
  await assertSucceeds(
    msgRef.set({
      senderId: PATIENT_ALICE_UID,
      senderRole: "patient",
      type: "voice",
      mediaDuration: 420,
      mediaMimeType: "audio/ogg;codecs=opus",
      mediaSize: 600000,
      chunkCount: 2,
      waveform: Array.from({ length: 40 }, (_, i) => 15 + ((i * 7) % 80)),
      status: "sending",
      createdAt: new Date(Date.now() - 500),
    })
  );

  // Oversized waveform (> 64 bars) must be rejected
  await assertFails(
    chatRef.collection("messages").doc("voice_bad_wave").set({
      senderId: PATIENT_ALICE_UID,
      senderRole: "patient",
      type: "voice",
      mediaDuration: 10,
      chunkCount: 1,
      waveform: Array.from({ length: 65 }, () => 50),
      status: "sending",
      createdAt: new Date(Date.now() - 450),
    })
  );

  // 2. Write two <= 500 KB base64 chunks
  await assertSucceeds(
    msgRef.collection("chunks").doc("0").set({
      index: 0,
      data: "AAAA".repeat(1000),
      senderId: PATIENT_ALICE_UID,
      createdAt: new Date(Date.now() - 400),
    })
  );
  await assertSucceeds(
    msgRef.collection("chunks").doc("1").set({
      index: 1,
      data: "BBBB".repeat(500),
      senderId: PATIENT_ALICE_UID,
      createdAt: new Date(Date.now() - 350),
    })
  );

  // Oversized chunk (> 512 KB) must be rejected
  await assertFails(
    msgRef.collection("chunks").doc("2").set({
      index: 2,
      data: "A".repeat(524289),
      senderId: PATIENT_ALICE_UID,
      createdAt: new Date(Date.now() - 320),
    })
  );

  // 3. Flip main doc status from sending -> sent after all chunks are written
  await assertSucceeds(msgRef.update({ status: "sent" }));

  // 4. Pharmacist reads chunks in order and can toggle mark-unread -> allowed
  await assertSucceeds(
    pharmacistDb
      .collection("chats")
      .doc(PATIENT_ALICE_PHONE)
      .collection("messages")
      .doc("voice_chunked_1")
      .collection("chunks")
      .orderBy("index", "asc")
      .get()
  );
  await assertSucceeds(
    pharmacistDb.collection("chats").doc(PATIENT_ALICE_PHONE).update({ unreadForPharmacist: 1 })
  );

  // 5. Another patient (Bob) cannot read or write Alice's voice chunks -> denied
  await assertFails(
    bobDb
      .collection("chats")
      .doc(PATIENT_ALICE_PHONE)
      .collection("messages")
      .doc("voice_chunked_1")
      .collection("chunks")
      .get()
  );
});

test("7. Promotions collection: public read for everyone (including unauthenticated); only pharmacist can create/update/delete", async () => {
  const pharmacistDb = testEnv.authenticatedContext(PHARMACIST_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(PATIENT_ALICE_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  await assertSucceeds(
    pharmacistDb
      .collection("chatSessions")
      .doc(PHARMACIST_UID)
      .set(validSessionPayload(PHARMACIST_UID, PHARMACIST_PHONE, "Dawak Pharmacist", "pharmacist"))
  );
  await assertSucceeds(
    aliceDb
      .collection("chatSessions")
      .doc(PATIENT_ALICE_UID)
      .set(validSessionPayload(PATIENT_ALICE_UID, PATIENT_ALICE_PHONE, "Sara Ahmed", "patient"))
  );

  const validPromo = {
    id: "promo_1",
    title: "لاروش بوزيه أنثيليوس واقي شمس +SPF 50",
    imageUrl: "",
    imageBase64: "",
    price: 680,
    oldPrice: 850,
    label: "خصم 20%",
    productId: 15,
    order: 0,
    active: true,
    createdAt: new Date(Date.now() - 500),
  };

  // Pharmacist creates and updates promotion -> allowed
  await assertSucceeds(pharmacistDb.collection("promotions").doc("promo_1").set(validPromo));
  await assertSucceeds(
    pharmacistDb.collection("promotions").doc("promo_1").update({
      price: 650,
      active: false,
    })
  );

  // Everyone (patient and unauthenticated guest) can read and list promotions -> allowed
  await assertSucceeds(aliceDb.collection("promotions").doc("promo_1").get());
  await assertSucceeds(aliceDb.collection("promotions").get());
  await assertSucceeds(unauthDb.collection("promotions").doc("promo_1").get());
  await assertSucceeds(unauthDb.collection("promotions").get());

  // Patient and unauthenticated guest cannot create, update, or delete promotions -> denied
  await assertFails(aliceDb.collection("promotions").doc("promo_2").set({ ...validPromo, id: "promo_2" }));
  await assertFails(aliceDb.collection("promotions").doc("promo_1").update({ price: 10 }));
  await assertFails(aliceDb.collection("promotions").doc("promo_1").delete());
  await assertFails(unauthDb.collection("promotions").doc("promo_1").delete());

  // Pharmacist deletes promotion -> allowed
  await assertSucceeds(pharmacistDb.collection("promotions").doc("promo_1").delete());
});

test("8. Prescriptions collection & chunks: patient creates and reads own prescription + chat card; pharmacist reads all and updates status; other patients denied", async () => {
  const aliceDb = testEnv.authenticatedContext(PATIENT_ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(PATIENT_BOB_UID).firestore();
  const pharmacistDb = testEnv.authenticatedContext(PHARMACIST_UID).firestore();

  await assertSucceeds(
    aliceDb
      .collection("chatSessions")
      .doc(PATIENT_ALICE_UID)
      .set(validSessionPayload(PATIENT_ALICE_UID, PATIENT_ALICE_PHONE, "Sara Ahmed", "patient"))
  );
  await assertSucceeds(
    bobDb
      .collection("chatSessions")
      .doc(PATIENT_BOB_UID)
      .set(validSessionPayload(PATIENT_BOB_UID, PATIENT_BOB_PHONE, "Bob", "patient"))
  );
  await assertSucceeds(
    pharmacistDb
      .collection("chatSessions")
      .doc(PHARMACIST_UID)
      .set(validSessionPayload(PHARMACIST_UID, PHARMACIST_PHONE, "Dawak Pharmacist", "pharmacist"))
  );

  const rxId = "rx_alice_1";
  const rxRef = aliceDb.collection("prescriptions").doc(rxId);

  // 1. Alice writes image chunks first
  await assertSucceeds(
    rxRef.collection("chunks").doc("0").set({
      index: 0,
      data: "AAAA".repeat(1200),
      senderId: PATIENT_ALICE_UID,
      patientId: PATIENT_ALICE_PHONE,
      createdAt: new Date(Date.now() - 600),
    })
  );

  // 2. Alice writes prescription document
  const createdTime = new Date(Date.now() - 500);
  await assertSucceeds(
    rxRef.set({
      uid: PATIENT_ALICE_UID,
      patientId: PATIENT_ALICE_PHONE,
      name: "Sara Ahmed",
      phone: PATIENT_ALICE_PHONE,
      address: "15 El Tahrir St, Dokki",
      notes: "برجاء توفير البديل لو الصنف الأول ناقص",
      status: "new",
      chunksPath: `prescriptions/${rxId}/chunks`,
      chunkCount: 1,
      thumbnailBase64: "AAAA".repeat(100),
      imageMimeType: "image/jpeg",
      imageSize: 180000,
      imageWidth: 1200,
      imageHeight: 1600,
      chatMessageId: "msg_rx_1",
      createdAt: createdTime,
      updatedAt: createdTime,
    })
  );

  // 3. Alice sends prescription card message in her chat with pharmacist
  const chatRef = aliceDb.collection("chats").doc(PATIENT_ALICE_PHONE);
  await assertSucceeds(
    chatRef.set(
      validConversationPayload(PATIENT_ALICE_PHONE, {
        lastMessage: "روشتة طبية",
        lastMessageType: "prescription",
      })
    )
  );
  await assertSucceeds(
    chatRef.collection("messages").doc("msg_rx_1").set({
      senderId: PATIENT_ALICE_UID,
      senderRole: "patient",
      type: "prescription",
      text: "روشتة طبية",
      caption: "برجاء توفير البديل لو الصنف الأول ناقص",
      prescriptionId: rxId,
      prescriptionStatus: "new",
      thumbnailBase64: "AAAA".repeat(100),
      chunkCount: 1,
      mediaMimeType: "image/jpeg",
      status: "sent",
      createdAt: new Date(Date.now() - 400),
    })
  );

  // 4. Alice can read her own prescription and chunks
  await assertSucceeds(rxRef.get());
  await assertSucceeds(
    aliceDb.collection("prescriptions").where("patientId", "==", PATIENT_ALICE_PHONE).get()
  );
  await assertSucceeds(rxRef.collection("chunks").orderBy("index", "asc").get());

  // 5. Bob cannot read or update Alice's prescription or chunks
  await assertFails(bobDb.collection("prescriptions").doc(rxId).get());
  await assertFails(bobDb.collection("prescriptions").doc(rxId).collection("chunks").get());
  await assertFails(
    bobDb.collection("prescriptions").doc(rxId).update({
      status: "delivered",
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // 6. Pharmacist can list all prescriptions, read chunks, and update status + chat card status
  await assertSucceeds(pharmacistDb.collection("prescriptions").orderBy("createdAt", "desc").get());
  await assertSucceeds(
    pharmacistDb.collection("prescriptions").doc(rxId).collection("chunks").orderBy("index", "asc").get()
  );
  await assertSucceeds(
    pharmacistDb.collection("prescriptions").doc(rxId).update({
      status: "reviewing",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertSucceeds(
    pharmacistDb
      .collection("chats")
      .doc(PATIENT_ALICE_PHONE)
      .collection("messages")
      .doc("msg_rx_1")
      .update({
        prescriptionStatus: "reviewing",
      })
  );
});

test("14. Women's Health: owner-only female access allowed; unauthenticated, male, and cross-user denied", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const femaleDb = testEnv.authenticatedContext(PATIENT_ALICE_UID).firestore();
  const maleDb = testEnv.authenticatedContext(PATIENT_BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Unauthenticated user cannot read or write /users or /womenHealth
  await assertFails(unauthDb.collection("users").doc(PATIENT_ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(PATIENT_ALICE_UID).collection("womenHealth").get()
  );

  // Female user creates her own /users/{uid} profile with gender = "female"
  await assertSucceeds(
    femaleDb.collection("users").doc(PATIENT_ALICE_UID).set({
      uid: PATIENT_ALICE_UID,
      gender: "female",
      updatedAt: now,
    })
  );

  // Male user creates his own /users/{uid} profile with gender = "male"
  await assertSucceeds(
    maleDb.collection("users").doc(PATIENT_BOB_UID).set({
      uid: PATIENT_BOB_UID,
      gender: "male",
      updatedAt: now,
    })
  );

  // Male user is DENIED access to his own womenHealth subcollection
  await assertFails(
    maleDb.collection("users").doc(PATIENT_BOB_UID).collection("womenHealth").get()
  );
  await assertFails(
    maleDb
      .collection("users")
      .doc(PATIENT_BOB_UID)
      .collection("womenHealth")
      .doc("cycleConfig")
      .set({
        docType: "cycle_config",
        uid: PATIENT_BOB_UID,
        setupCompleted: true,
        lastPeriodStartDate: "2026-11-10",
        averageCycleLength: 28,
        periodLength: 5,
        reminderEnabled: false,
        createdAt: now,
        updatedAt: now,
      })
  );

  // Female owner can create & update cycleConfig, period_cycle, and daily_log
  const whCol = femaleDb.collection("users").doc(PATIENT_ALICE_UID).collection("womenHealth");
  await assertSucceeds(
    whCol.doc("cycleConfig").set({
      docType: "cycle_config",
      uid: PATIENT_ALICE_UID,
      setupCompleted: true,
      lastPeriodStartDate: "2026-11-10",
      averageCycleLength: 28,
      periodLength: 5,
      reminderEnabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    whCol.doc("cycleConfig").update({
      averageCycleLength: 29,
      reminderEnabled: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    whCol.doc("cycle_1").set({
      docType: "period_cycle",
      uid: PATIENT_ALICE_UID,
      startDate: "2026-11-10",
      endDate: "2026-11-14",
      note: "Mild cramps",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    whCol.doc("log_2026-11-11").set({
      docType: "daily_log",
      uid: PATIENT_ALICE_UID,
      date: "2026-11-11",
      symptoms: ["cramps", "fatigue"],
      note: "Rested well",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Female owner can list her own womenHealth documents
  await assertSucceeds(whCol.get());

  // Cross-user access denied even if another user is female
  const otherFemaleUid = "female_other_uid";
  const otherFemaleDb = testEnv.authenticatedContext(otherFemaleUid).firestore();
  await assertSucceeds(
    otherFemaleDb.collection("users").doc(otherFemaleUid).set({
      uid: otherFemaleUid,
      gender: "female",
      updatedAt: now,
    })
  );
  await assertFails(
    otherFemaleDb.collection("users").doc(PATIENT_ALICE_UID).collection("womenHealth").get()
  );
  await assertFails(
    otherFemaleDb
      .collection("users")
      .doc(PATIENT_ALICE_UID)
      .collection("womenHealth")
      .doc("cycle_1")
      .delete()
  );

  // Schema & immutability validation rejects invalid payloads
  await assertFails(
    whCol.doc("cycle_bad").set({
      docType: "period_cycle",
      uid: PATIENT_ALICE_UID,
      startDate: "2026-11-15",
      endDate: "2026-11-10", // endDate before startDate
      note: "",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    whCol.doc("cycleConfig").update({
      createdAt: new Date(Date.now() - 200), // immutable createdAt
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Female owner can toggle fertileReminderEnabled and write/update/delete ovulation_log
  await assertSucceeds(
    whCol.doc("cycleConfig").update({
      fertileReminderEnabled: true,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  await assertSucceeds(
    whCol.doc("ovul_2026-11-24").set({
      docType: "ovulation_log",
      uid: PATIENT_ALICE_UID,
      date: "2026-11-24",
      lhResult: "positive",
      basalTempC: 36.7,
      cervicalMucusNote: "شفاف مطاطي",
      note: "Peak day",
      createdAt: now,
      updatedAt: now,
    })
  );
  // Updating without basalTempC (when optional field omitted) succeeds
  await assertSucceeds(
    whCol.doc("ovul_2026-11-25").set({
      docType: "ovulation_log",
      uid: PATIENT_ALICE_UID,
      date: "2026-11-25",
      lhResult: "negative",
      cervicalMucusNote: "",
      note: "",
      createdAt: now,
      updatedAt: now,
    })
  );
  // Invalid LH result or out-of-range temperature denied
  await assertFails(
    whCol.doc("ovul_2026-11-26").set({
      docType: "ovulation_log",
      uid: PATIENT_ALICE_UID,
      date: "2026-11-26",
      lhResult: "invalid_val",
      cervicalMucusNote: "",
      note: "",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    whCol.doc("ovul_2026-11-26").set({
      docType: "ovulation_log",
      uid: PATIENT_ALICE_UID,
      date: "2026-11-26",
      lhResult: "positive",
      basalTempC: 45.5,
      cervicalMucusNote: "",
      note: "",
      createdAt: now,
      updatedAt: now,
    })
  );
  // Other female user denied reading or writing Alice's ovulation log
  await assertFails(
    otherFemaleDb
      .collection("users")
      .doc(PATIENT_ALICE_UID)
      .collection("womenHealth")
      .doc("ovul_2026-11-24")
      .get()
  );

  // Female owner can create/update pregnancy_config, appointments, weight, symptoms, and kick sessions
  await assertSucceeds(
    whCol.doc("pregnancyConfig").set({
      docType: "pregnancy_config",
      uid: PATIENT_ALICE_UID,
      active: true,
      entryMode: "lmp",
      lmpDate: "2026-08-20",
      dueDate: "2027-05-27",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    whCol.doc("pregnancyConfig").update({
      active: false,
      updatedAt: new Date(Date.now() - 300),
    })
  );

  await assertSucceeds(
    whCol.doc("preg_appt_1").set({
      docType: "pregnancy_appointment",
      uid: PATIENT_ALICE_UID,
      date: "2026-12-15",
      time: "10:30",
      doctorOrPlace: "Dr. Mona Clinic",
      note: "Routine checkup",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    whCol.doc("preg_wt_1").set({
      docType: "pregnancy_weight",
      uid: PATIENT_ALICE_UID,
      date: "2026-12-02",
      weightKg: 64.5,
      note: "Morning weight",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    whCol.doc("preg_sym_1").set({
      docType: "pregnancy_symptom",
      uid: PATIENT_ALICE_UID,
      date: "2026-12-02",
      note: "Mild fatigue in the afternoon",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    whCol.doc("preg_kick_1").set({
      docType: "pregnancy_kick_session",
      uid: PATIENT_ALICE_UID,
      date: "2026-12-02",
      startedAtMillis: Date.now() - 600000,
      durationSeconds: 480,
      kickCount: 10,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Invalid pregnancy payloads denied (out-of-range weight, invalid time format, cross-user access)
  await assertFails(
    whCol.doc("preg_wt_bad").set({
      docType: "pregnancy_weight",
      uid: PATIENT_ALICE_UID,
      date: "2026-12-02",
      weightKg: 500.0,
      note: "",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    whCol.doc("preg_appt_bad").set({
      docType: "pregnancy_appointment",
      uid: PATIENT_ALICE_UID,
      date: "2026-12-15",
      time: "99:99",
      doctorOrPlace: "Clinic",
      note: "",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    otherFemaleDb
      .collection("users")
      .doc(PATIENT_ALICE_UID)
      .collection("womenHealth")
      .doc("pregnancyConfig")
      .get()
  );

  // Female owner can delete her own cycle, daily log, ovulation logs, and pregnancy docs
  await assertSucceeds(whCol.doc("cycle_1").delete());
  await assertSucceeds(whCol.doc("log_2026-11-11").delete());
  await assertSucceeds(whCol.doc("ovul_2026-11-24").delete());
  await assertSucceeds(whCol.doc("ovul_2026-11-25").delete());
  await assertSucceeds(whCol.doc("preg_appt_1").delete());
  await assertSucceeds(whCol.doc("preg_wt_1").delete());
  await assertSucceeds(whCol.doc("preg_sym_1").delete());
  await assertSucceeds(whCol.doc("preg_kick_1").delete());
});

test("15. Daily Tracking is strictly owner-only and Pharmacist has zero access to Daily Tracking & Women's Health", async () => {
  const now = new Date(Date.now() - 1000);
  const aliceDb = testEnv.authenticatedContext(PATIENT_ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(PATIENT_BOB_UID).firestore();
  const pharmDb = testEnv.authenticatedContext(PHARMACIST_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  await assertSucceeds(
    aliceDb
      .collection("chatSessions")
      .doc(PATIENT_ALICE_UID)
      .set(validSessionPayload(PATIENT_ALICE_UID, PATIENT_ALICE_PHONE, "Alice", "patient"))
  );
  await assertSucceeds(
    bobDb
      .collection("chatSessions")
      .doc(PATIENT_BOB_UID)
      .set(validSessionPayload(PATIENT_BOB_UID, PATIENT_BOB_PHONE, "Bob", "patient"))
  );
  await assertSucceeds(
    pharmDb
      .collection("chatSessions")
      .doc(PHARMACIST_UID)
      .set(validSessionPayload(PHARMACIST_UID, PHARMACIST_PHONE, "Dr. Pharmacist", "pharmacist"))
  );

  // Seed Alice's female user profile and a womenHealth doc to verify pharmacist denial on womenHealth too
  await assertSucceeds(
    aliceDb.collection("users").doc(PATIENT_ALICE_UID).set({
      uid: PATIENT_ALICE_UID,
      gender: "female",
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(PATIENT_ALICE_UID)
      .collection("womenHealth")
      .doc("cycleConfig")
      .set({
        docType: "cycle_config",
        uid: PATIENT_ALICE_UID,
        setupCompleted: true,
        lastPeriodStartDate: "2026-11-10",
        averageCycleLength: 28,
        periodLength: 5,
        reminderEnabled: false,
        createdAt: now,
        updatedAt: now,
      })
  );

  // Any authenticated owner (male or female) can read/write their own dailyTracking docs
  const aliceDt = aliceDb.collection("users").doc(PATIENT_ALICE_UID).collection("dailyTracking");
  const bobDt = bobDb.collection("users").doc(PATIENT_BOB_UID).collection("dailyTracking");

  await assertSucceeds(
    aliceDt.doc("sugar_1").set({
      docType: "blood_sugar",
      uid: PATIENT_ALICE_UID,
      valueMgDl: 105,
      context: "fasting",
      timestampMillis: Date.now() - 5000,
      note: "Morning fasting",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDt.doc("bp_1").set({
      docType: "blood_pressure",
      uid: PATIENT_ALICE_UID,
      systolic: 118,
      diastolic: 76,
      pulse: 72,
      timestampMillis: Date.now() - 5000,
      note: "",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDt.doc("weight_1").set({
      docType: "weight",
      uid: PATIENT_BOB_UID,
      weightKg: 78.5,
      dateMillis: Date.now() - 5000,
      note: "",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDt.doc("cal_1").set({
      docType: "calorie",
      uid: PATIENT_BOB_UID,
      mealType: "breakfast",
      foodName: "Oatmeal",
      calories: 320,
      dateStr: "2026-12-02",
      timestampMillis: Date.now() - 5000,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDt.doc("prefs").set({
      docType: "prefs",
      uid: PATIENT_BOB_UID,
      heightCm: 178,
      goalWeightKg: 75,
      dailyCalorieGoal: 2100,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDt.get());
  await assertSucceeds(bobDt.get());

  // Unauthenticated and other users denied on Alice's dailyTracking
  await assertFails(
    unauthDb.collection("users").doc(PATIENT_ALICE_UID).collection("dailyTracking").doc("sugar_1").get()
  );
  await assertFails(
    bobDb.collection("users").doc(PATIENT_ALICE_UID).collection("dailyTracking").doc("sugar_1").get()
  );
  await assertFails(
    bobDb.collection("users").doc(PATIENT_ALICE_UID).collection("dailyTracking").get()
  );
  await assertFails(
    bobDb.collection("users").doc(PATIENT_ALICE_UID).collection("dailyTracking").doc("sugar_bad").set({
      docType: "blood_sugar",
      uid: PATIENT_ALICE_UID,
      valueMgDl: 100,
      context: "fasting",
      timestampMillis: Date.now() - 5000,
      note: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Pharmacist gets ZERO access (no get, list, create, update, delete) on patient's dailyTracking or womenHealth
  const pharmAliceDt = pharmDb.collection("users").doc(PATIENT_ALICE_UID).collection("dailyTracking");
  const pharmAliceWh = pharmDb.collection("users").doc(PATIENT_ALICE_UID).collection("womenHealth");

  await assertFails(pharmAliceDt.doc("sugar_1").get());
  await assertFails(pharmAliceDt.get());
  await assertFails(pharmAliceDt.doc("sugar_1").delete());
  await assertFails(
    pharmAliceDt.doc("sugar_pharm").set({
      docType: "blood_sugar",
      uid: PATIENT_ALICE_UID,
      valueMgDl: 100,
      context: "fasting",
      timestampMillis: Date.now() - 5000,
      note: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(pharmAliceWh.doc("cycleConfig").get());
  await assertFails(pharmAliceWh.get());
  await assertFails(pharmAliceWh.doc("cycleConfig").delete());
  await assertFails(
    pharmAliceWh.doc("cycleConfig").update({
      reminderEnabled: true,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Invalid dailyTracking payload rejected for owner
  await assertFails(
    aliceDt.doc("sugar_invalid").set({
      docType: "blood_sugar",
      uid: PATIENT_ALICE_UID,
      valueMgDl: 5000,
      context: "fasting",
      timestampMillis: Date.now() - 5000,
      note: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Owner can delete own dailyTracking docs
  await assertSucceeds(aliceDt.doc("sugar_1").delete());
  await assertSucceeds(bobDt.doc("weight_1").delete());
});

test("16. Favorite Medicines (My Medicines) are strictly owner-only with schema validation", async () => {
  const now = new Date(Date.now() - 1000);
  const aliceDb = testEnv.authenticatedContext(PATIENT_ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(PATIENT_BOB_UID).firestore();
  const pharmDb = testEnv.authenticatedContext(PHARMACIST_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  await assertSucceeds(
    pharmDb
      .collection("chatSessions")
      .doc(PHARMACIST_UID)
      .set(validSessionPayload(PHARMACIST_UID, PHARMACIST_PHONE, "Dr. Pharmacist", "pharmacist"))
  );

  const aliceFavs = aliceDb.collection("users").doc(PATIENT_ALICE_UID).collection("favoriteMedicines");
  const validFav = {
    uid: PATIENT_ALICE_UID,
    productId: 101,
    stableKey: "panadol_extra_500",
    nameAr: "بانادول إكسترا",
    nameEn: "Panadol Extra",
    categoryAr: "مسكنات",
    categoryEn: "Pain Relief",
    activeIngredient: "Paracetamol + Caffeine",
    dosageForm: "Tablets",
    strength: "500mg",
    price: 45.5,
    imageUrl: "https://example.com/panadol.png",
    section: "medicine",
    addedAt: now,
  };

  // Owner can create, read, list, update, and delete their own favorites
  await assertSucceeds(aliceFavs.doc("prod_101").set(validFav));
  await assertSucceeds(aliceFavs.doc("prod_101").get());
  await assertSucceeds(aliceFavs.get());
  await assertSucceeds(
    aliceFavs.doc("prod_101").set({
      ...validFav,
      price: 48.0,
      addedAt: new Date(Date.now() - 500),
    })
  );

  // Unauthenticated, other patients, and pharmacist are all denied read/write/delete
  const bobAliceFavs = bobDb.collection("users").doc(PATIENT_ALICE_UID).collection("favoriteMedicines");
  const pharmAliceFavs = pharmDb.collection("users").doc(PATIENT_ALICE_UID).collection("favoriteMedicines");
  const unauthAliceFavs = unauthDb.collection("users").doc(PATIENT_ALICE_UID).collection("favoriteMedicines");

  await assertFails(unauthAliceFavs.doc("prod_101").get());
  await assertFails(unauthAliceFavs.get());
  await assertFails(bobAliceFavs.doc("prod_101").get());
  await assertFails(bobAliceFavs.get());
  await assertFails(bobAliceFavs.doc("prod_102").set({ ...validFav, productId: 102 }));
  await assertFails(bobAliceFavs.doc("prod_101").delete());

  await assertFails(pharmAliceFavs.doc("prod_101").get());
  await assertFails(pharmAliceFavs.get());
  await assertFails(pharmAliceFavs.doc("prod_103").set({ ...validFav, productId: 103 }));
  await assertFails(pharmAliceFavs.doc("prod_101").delete());

  // Schema validation rejects bad payloads (negative price, mismatched uid, unexpected field)
  await assertFails(
    aliceFavs.doc("prod_bad_uid").set({
      ...validFav,
      uid: PATIENT_BOB_UID,
    })
  );
  await assertFails(
    aliceFavs.doc("prod_bad_price").set({
      ...validFav,
      price: -10,
    })
  );
  await assertFails(
    aliceFavs.doc("prod_bad_extra").set({
      ...validFav,
      hacked: true,
    })
  );

  // Owner can delete their own favorite
  await assertSucceeds(aliceFavs.doc("prod_101").delete());

  // Cross-device logged-in app-account sync: Alice on Device 1 and Device 2 share
  // users/{PATIENT_ALICE_PHONE}/favoriteMedicines while Bob, Pharmacist, and unauth are denied
  await assertSucceeds(
    aliceDb
      .collection("chatSessions")
      .doc(PATIENT_ALICE_UID)
      .set(validSessionPayload(PATIENT_ALICE_UID, PATIENT_ALICE_PHONE, "Alice", "patient"))
  );
  await assertSucceeds(
    bobDb
      .collection("chatSessions")
      .doc(PATIENT_BOB_UID)
      .set(validSessionPayload(PATIENT_BOB_UID, PATIENT_BOB_PHONE, "Bob", "patient"))
  );
  const aliceDevice2Uid = "patient_alice_device_2";
  const aliceDevice2Db = testEnv.authenticatedContext(aliceDevice2Uid).firestore();
  await assertSucceeds(
    aliceDevice2Db
      .collection("chatSessions")
      .doc(aliceDevice2Uid)
      .set(validSessionPayload(aliceDevice2Uid, PATIENT_ALICE_PHONE, "Alice", "patient"))
  );

  const aliceAcctFavsD1 = aliceDb.collection("users").doc(PATIENT_ALICE_PHONE).collection("favoriteMedicines");
  const aliceAcctFavsD2 = aliceDevice2Db.collection("users").doc(PATIENT_ALICE_PHONE).collection("favoriteMedicines");
  const bobAcctFavs = bobDb.collection("users").doc(PATIENT_ALICE_PHONE).collection("favoriteMedicines");
  const pharmAcctFavs = pharmDb.collection("users").doc(PATIENT_ALICE_PHONE).collection("favoriteMedicines");
  const unauthAcctFavs = unauthDb.collection("users").doc(PATIENT_ALICE_PHONE).collection("favoriteMedicines");

  const validAcctFav = {
    ...validFav,
    uid: PATIENT_ALICE_PHONE,
    productId: 202,
  };

  await assertSucceeds(aliceAcctFavsD1.doc("prod_202").set(validAcctFav));
  await assertSucceeds(aliceAcctFavsD2.doc("prod_202").get());
  await assertSucceeds(aliceAcctFavsD2.get());
  await assertFails(bobAcctFavs.doc("prod_202").get());
  await assertFails(bobAcctFavs.get());
  await assertFails(pharmAcctFavs.doc("prod_202").get());
  await assertFails(pharmAcctFavs.get());
  await assertFails(unauthAcctFavs.doc("prod_202").get());
  await assertSucceeds(aliceAcctFavsD2.doc("prod_202").delete());
});

test("17. Orders collection: owner reads own orders, pharmacist reads all and updates status matching fulfillment, customers cannot update status", async () => {
  const now = new Date(Date.now() - 1000);
  const aliceDb = testEnv.authenticatedContext(PATIENT_ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(PATIENT_BOB_UID).firestore();
  const pharmDb = testEnv.authenticatedContext(PHARMACIST_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  await assertSucceeds(
    aliceDb
      .collection("chatSessions")
      .doc(PATIENT_ALICE_UID)
      .set(validSessionPayload(PATIENT_ALICE_UID, PATIENT_ALICE_PHONE, "Sara Ahmed", "patient"))
  );
  await assertSucceeds(
    bobDb
      .collection("chatSessions")
      .doc(PATIENT_BOB_UID)
      .set(validSessionPayload(PATIENT_BOB_UID, PATIENT_BOB_PHONE, "Bob", "patient"))
  );
  await assertSucceeds(
    pharmDb
      .collection("chatSessions")
      .doc(PHARMACIST_UID)
      .set(validSessionPayload(PHARMACIST_UID, PHARMACIST_PHONE, "Dr. Pharmacist", "pharmacist"))
  );

  const deliveryOrder = {
    uid: PATIENT_ALICE_UID,
    patientId: PATIENT_ALICE_PHONE,
    localOrderId: 1,
    orderNumber: "DWK-1001",
    customerName: "Sara Ahmed",
    phone: PATIENT_ALICE_PHONE,
    address: "15 El Tahrir St, Dokki",
    paymentMethod: "cod",
    fulfillment: "delivery",
    status: "received",
    subtotal: 120.0,
    deliveryFee: 25.0,
    totalAmount: 145.0,
    itemsJson: '[{"productId":101,"name":"Panadol","nameAr":"بانادول","quantity":2,"price":60}]',
    createdAt: now,
    updatedAt: now,
  };

  const pickupOrder = {
    ...deliveryOrder,
    localOrderId: 2,
    orderNumber: "DWK-1002",
    address: "",
    fulfillment: "pickup",
    deliveryFee: 0.0,
    totalAmount: 120.0,
  };

  // Alice creates delivery order (with address) and pickup order (empty address allowed)
  await assertSucceeds(aliceDb.collection("orders").doc("ord_delivery_1").set(deliveryOrder));
  await assertSucceeds(aliceDb.collection("orders").doc("ord_pickup_1").set(pickupOrder));

  // Delivery order without address is rejected
  await assertFails(
    aliceDb.collection("orders").doc("ord_bad_addr").set({
      ...deliveryOrder,
      address: "",
    })
  );

  // Customer cannot create order already marked on_the_way
  await assertFails(
    aliceDb.collection("orders").doc("ord_bad_status").set({
      ...deliveryOrder,
      status: "on_the_way",
    })
  );

  // Alice can read & query her own orders; Bob and unauthenticated cannot
  await assertSucceeds(aliceDb.collection("orders").doc("ord_delivery_1").get());
  await assertSucceeds(aliceDb.collection("orders").where("patientId", "==", PATIENT_ALICE_PHONE).get());
  await assertFails(bobDb.collection("orders").doc("ord_delivery_1").get());
  await assertFails(unauthDb.collection("orders").doc("ord_delivery_1").get());

  // Customer CANNOT update order status
  await assertFails(
    aliceDb.collection("orders").doc("ord_delivery_1").update({
      status: "on_the_way",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Pharmacist reads all orders
  await assertSucceeds(pharmDb.collection("orders").get());

  // Pharmacist CANNOT set wrong status for fulfillment (e.g., ready_for_pickup on delivery order)
  await assertFails(
    pharmDb.collection("orders").doc("ord_delivery_1").update({
      status: "ready_for_pickup",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    pharmDb.collection("orders").doc("ord_pickup_1").update({
      status: "on_the_way",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Pharmacist updates delivery -> on_the_way, pickup -> ready_for_pickup
  await assertSucceeds(
    pharmDb.collection("orders").doc("ord_delivery_1").update({
      status: "on_the_way",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    pharmDb.collection("orders").doc("ord_pickup_1").update({
      status: "ready_for_pickup",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Nobody can delete orders
  await assertFails(aliceDb.collection("orders").doc("ord_delivery_1").delete());
  await assertFails(pharmDb.collection("orders").doc("ord_delivery_1").delete());
});

test("18. Water Tracker: enforces min 3L goal, intake cap (goal + 2L), 3 valid HH:mm reminder times, and strict owner-only uid isolation", async () => {
  const now = new Date(Date.now() - 1000);
  const aliceDb = testEnv.authenticatedContext(PATIENT_ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(PATIENT_BOB_UID).firestore();
  const pharmDb = testEnv.authenticatedContext(PHARMACIST_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  await assertSucceeds(
    pharmDb
      .collection("chatSessions")
      .doc(PHARMACIST_UID)
      .set(validSessionPayload(PHARMACIST_UID, PHARMACIST_PHONE, "Dr. Pharmacist", "pharmacist"))
  );

  const aliceWater = aliceDb.collection("users").doc(PATIENT_ALICE_UID).collection("waterTracker");

  const validConfig = {
    docType: "water_config",
    uid: PATIENT_ALICE_UID,
    dailyGoalLiters: 3.0,
    remindersEnabled: true,
    reminderTimes: ["09:00", "14:00", "20:00"],
    createdAt: now,
    updatedAt: now,
  };

  // Owner creates default 3.0L config -> allowed
  await assertSucceeds(aliceWater.doc("config").set(validConfig));

  // Owner increases daily goal to 4.5L and updates 3 reminder times -> allowed
  await assertSucceeds(
    aliceWater.doc("config").update({
      dailyGoalLiters: 4.5,
      remindersEnabled: true,
      reminderTimes: ["08:30", "13:15", "21:00"],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject daily goal below 3.0L on update and on create!
  await assertFails(
    aliceWater.doc("config").update({
      dailyGoalLiters: 2.5,
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(PATIENT_BOB_UID)
      .collection("waterTracker")
      .doc("config")
      .set({
        ...validConfig,
        uid: PATIENT_BOB_UID,
        dailyGoalLiters: 2.0,
      })
  );

  // Reject wrong reminderTimes length (not 3) or invalid HH:mm time string
  await assertFails(
    aliceWater.doc("config").update({
      reminderTimes: ["09:00", "14:00"],
      updatedAt: new Date(Date.now() - 350),
    })
  );
  await assertFails(
    aliceWater.doc("config").update({
      reminderTimes: ["25:00", "14:00", "20:00"],
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Reject mutating immutable createdAt or adding unexpected ghost field
  await assertFails(
    aliceWater.doc("config").update({
      createdAt: new Date(Date.now() - 250),
      updatedAt: new Date(Date.now() - 250),
    })
  );
  await assertFails(
    aliceWater.doc("config").update({
      dailyGoalLiters: 4.0,
      hacked: true,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Owner creates valid daily log (intake within goal + 2.0L) -> allowed
  const validDayLog = {
    docType: "water_daily_log",
    uid: PATIENT_ALICE_UID,
    date: "2026-12-10",
    goalLiters: 3.0,
    intakeLiters: 3.0,
    entries: [1.0, 2.0],
    createdAt: now,
    updatedAt: now,
  };
  await assertSucceeds(aliceWater.doc("day_2026-12-10").set(validDayLog));

  // Owner updates intake up to cap (goal 3.0 + 2.0 margin = 5.0L) -> allowed
  await assertSucceeds(
    aliceWater.doc("day_2026-12-10").update({
      goalLiters: 3.0,
      intakeLiters: 5.0,
      entries: [1.0, 2.0, 2.0],
      updatedAt: new Date(Date.now() - 150),
    })
  );

  // Owner undoes last entry -> allowed
  await assertSucceeds(
    aliceWater.doc("day_2026-12-10").update({
      goalLiters: 3.0,
      intakeLiters: 3.0,
      entries: [1.0, 2.0],
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject intake exceeding cap (goal 3.0 + 2.0 = 5.0 -> 5.5 must FAIL)
  await assertFails(
    aliceWater.doc("day_2026-12-10").update({
      goalLiters: 3.0,
      intakeLiters: 5.5,
      entries: [1.0, 2.0, 2.5],
      updatedAt: new Date(Date.now() - 50),
    })
  );

  // Reject daily log with goalLiters < 3.0 or mismatched docId
  await assertFails(
    aliceWater.doc("day_2026-12-09").set({
      ...validDayLog,
      date: "2026-12-09",
      goalLiters: 2.0,
      intakeLiters: 1.0,
      entries: [1.0],
    })
  );
  await assertFails(
    aliceWater.doc("wrong_id").set({
      ...validDayLog,
      date: "2026-12-08",
    })
  );

  // Owner can list & read own waterTracker subcollection
  await assertSucceeds(aliceWater.get());
  await assertSucceeds(aliceWater.doc("config").get());
  await assertSucceeds(aliceWater.doc("day_2026-12-10").get());

  // Unauthenticated, other user (Bob), and Pharmacist are ALL denied read/write/delete
  const bobAliceWater = bobDb.collection("users").doc(PATIENT_ALICE_UID).collection("waterTracker");
  const pharmAliceWater = pharmDb.collection("users").doc(PATIENT_ALICE_UID).collection("waterTracker");
  const unauthAliceWater = unauthDb.collection("users").doc(PATIENT_ALICE_UID).collection("waterTracker");

  await assertFails(unauthAliceWater.get());
  await assertFails(unauthAliceWater.doc("config").get());
  await assertFails(bobAliceWater.get());
  await assertFails(bobAliceWater.doc("config").get());
  await assertFails(bobAliceWater.doc("day_2026-12-10").delete());
  await assertFails(pharmAliceWater.get());
  await assertFails(pharmAliceWater.doc("config").get());
  await assertFails(pharmAliceWater.doc("day_2026-12-10").delete());
});

test("26. Chat swipe-to-reply metadata validation and sender-only Delete for everyone enforcement", async () => {
  const rutPath = require.resolve("@firebase/rules-unit-testing");
  const firebaseCompat = require(require.resolve("firebase/compat/app", { paths: [rutPath] })).default;
  require(require.resolve("firebase/compat/firestore", { paths: [rutPath] }));
  const FieldValue = firebaseCompat.firestore.FieldValue;
  const aliceDb = testEnv.authenticatedContext(PATIENT_ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(PATIENT_BOB_UID).firestore();
  const pharmDb = testEnv.authenticatedContext(PHARMACIST_UID).firestore();

  // Register sessions
  await assertSucceeds(
    aliceDb
      .collection("chatSessions")
      .doc(PATIENT_ALICE_UID)
      .set(validSessionPayload(PATIENT_ALICE_UID, PATIENT_ALICE_PHONE, "Sara Ahmed", "patient"))
  );
  await assertSucceeds(
    bobDb
      .collection("chatSessions")
      .doc(PATIENT_BOB_UID)
      .set(validSessionPayload(PATIENT_BOB_UID, PATIENT_BOB_PHONE, "Bob", "patient"))
  );
  await assertSucceeds(
    pharmDb
      .collection("chatSessions")
      .doc(PHARMACIST_UID)
      .set(validSessionPayload(PHARMACIST_UID, PHARMACIST_PHONE, "Dawak Pharmacy", "pharmacist"))
  );

  const aliceChat = aliceDb.collection("chats").doc(PATIENT_ALICE_PHONE);
  const pharmChat = pharmDb.collection("chats").doc(PATIENT_ALICE_PHONE);
  const bobChat = bobDb.collection("chats").doc(PATIENT_ALICE_PHONE);

  await assertSucceeds(aliceChat.set(validConversationPayload(PATIENT_ALICE_PHONE)));

  // Patient sends original text message
  const pMsg1 = aliceChat.collection("messages").doc("p_msg_1");
  await assertSucceeds(pMsg1.set(validTextMessagePayload(PATIENT_ALICE_UID, "patient", { text: "Does Panadol Extra cause drowsiness?" })));

  // Patient cannot create a pre-deleted message -> denied
  await assertFails(
    aliceChat.collection("messages").doc("pre_deleted").set(
      validTextMessagePayload(PATIENT_ALICE_UID, "patient", { deleted: true, deletedAt: new Date(Date.now() - 100) })
    )
  );

  // Pharmacist sends reply quoting patient's message -> allowed
  const phMsg1 = pharmChat.collection("messages").doc("ph_msg_1");
  await assertSucceeds(
    phMsg1.set(
      validTextMessagePayload(PHARMACIST_UID, "pharmacist", {
        text: "No, it contains caffeine so it does not cause drowsiness.",
        replyToMessageId: "p_msg_1",
        replyToSenderRole: "patient",
        replyToSenderName: "Sara Ahmed",
        replyToText: "Does Panadol Extra cause drowsiness?",
        replyToType: "text",
      })
    )
  );

  // Invalid reply metadata (oversized replyToText > 240 chars or invalid replyToSenderRole) -> denied
  await assertFails(
    aliceChat.collection("messages").doc("bad_reply_1").set(
      validTextMessagePayload(PATIENT_ALICE_UID, "patient", {
        text: "Thanks!",
        replyToMessageId: "ph_msg_1",
        replyToSenderRole: "admin",
        replyToSenderName: "Dawak Pharmacy",
        replyToText: "No, it contains caffeine",
        replyToType: "text",
      })
    )
  );
  await assertFails(
    aliceChat.collection("messages").doc("bad_reply_2").set(
      validTextMessagePayload(PATIENT_ALICE_UID, "patient", {
        text: "Thanks!",
        replyToMessageId: "ph_msg_1",
        replyToSenderRole: "pharmacist",
        replyToSenderName: "Dawak Pharmacy",
        replyToText: "x".repeat(250),
        replyToType: "text",
      })
    )
  );

  // Patient replies to pharmacist message -> allowed
  const pMsg2 = aliceChat.collection("messages").doc("p_msg_2");
  await assertSucceeds(
    pMsg2.set(
      validTextMessagePayload(PATIENT_ALICE_UID, "patient", {
        text: "Thank you doctor!",
        replyToMessageId: "ph_msg_1",
        replyToSenderRole: "pharmacist",
        replyToSenderName: "Dawak Pharmacy",
        replyToText: "No, it contains caffeine so it does not cause drowsiness.",
        replyToType: "text",
      })
    )
  );

  // Patient sends voice message with chunk
  const pVoice = aliceChat.collection("messages").doc("p_voice_1");
  await assertSucceeds(
    pVoice.set({
      senderId: PATIENT_ALICE_UID,
      senderRole: "patient",
      type: "voice",
      mediaDuration: 5,
      mediaSize: 12000,
      mediaMimeType: "audio/mp4",
      chunkCount: 1,
      status: "sent",
      createdAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    pVoice.collection("chunks").doc("0").set({
      index: 0,
      data: "UklGRg==",
      senderId: PATIENT_ALICE_UID,
      createdAt: new Date(Date.now() - 400),
    })
  );

  const softDeleteUpdate = {
    deleted: true,
    deletedAt: new Date(Date.now() - 50),
    text: FieldValue.delete(),
    caption: FieldValue.delete(),
    mediaUrl: FieldValue.delete(),
    mediaName: FieldValue.delete(),
    mediaSize: FieldValue.delete(),
    mediaMimeType: FieldValue.delete(),
    mediaDuration: FieldValue.delete(),
    chunkCount: FieldValue.delete(),
    waveform: FieldValue.delete(),
    thumbnailBase64: FieldValue.delete(),
    prescriptionId: FieldValue.delete(),
    prescriptionStatus: FieldValue.delete(),
    replyToMessageId: FieldValue.delete(),
    replyToSenderRole: FieldValue.delete(),
    replyToSenderName: FieldValue.delete(),
    replyToText: FieldValue.delete(),
    replyToType: FieldValue.delete(),
  };

  // --- ENFORCE SENDER-ONLY DELETE ---
  // Patient CANNOT soft-delete or hard-delete pharmacist's message
  await assertFails(aliceChat.collection("messages").doc("ph_msg_1").update(softDeleteUpdate));
  await assertFails(aliceChat.collection("messages").doc("ph_msg_1").delete());

  // Pharmacist CANNOT soft-delete or hard-delete patient's message or voice chunks
  await assertFails(pharmChat.collection("messages").doc("p_msg_1").update(softDeleteUpdate));
  await assertFails(pharmChat.collection("messages").doc("p_msg_1").delete());
  await assertFails(pharmChat.collection("messages").doc("p_voice_1").collection("chunks").doc("0").delete());

  // Bob CANNOT soft-delete or hard-delete Alice's message
  await assertFails(bobChat.collection("messages").doc("p_msg_1").update(softDeleteUpdate));
  await assertFails(bobChat.collection("messages").doc("p_msg_1").delete());

  // Patient CANNOT tamper with text during update or keep text while setting deleted=true
  await assertFails(pMsg1.update({ text: "Edited text" }));
  await assertFails(pMsg1.update({ deleted: true, deletedAt: new Date(Date.now() - 50) }));

  // Patient CAN soft-delete own text message and own voice message + chunks
  await assertSucceeds(pMsg1.update(softDeleteUpdate));
  await assertSucceeds(pVoice.collection("chunks").doc("0").delete());
  await assertSucceeds(pVoice.update(softDeleteUpdate));

  // Patient CANNOT un-delete or delete an already deleted message again
  await assertFails(pMsg1.update({ deleted: false, text: "Restored" }));
  await assertFails(pMsg1.update(softDeleteUpdate));

  // Pharmacist CAN soft-delete own message (which also had replyTo* fields)
  await assertSucceeds(phMsg1.update(softDeleteUpdate));
});

test("20. Staff RBAC: owner-only staff management, per-permission enforcement, view-only chat, repliedBy, suspended/replaced lockout", async () => {
  const now = new Date(Date.now() - 1000);
  const ownerDb = testEnv.authenticatedContext(PHARMACIST_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(PATIENT_ALICE_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  const STAFF_VIEW_UID = "staff_view_only_uid";
  const STAFF_VIEW_PHONE = "01011112222";
  const STAFF_FULL_UID = "staff_reply_orders_uid";
  const STAFF_FULL_PHONE = "01122223333";
  const STAFF_SUSPENDED_UID = "staff_suspended_uid";
  const STAFF_SUSPENDED_PHONE = "01233334444";

  const staffViewDb = testEnv.authenticatedContext(STAFF_VIEW_UID).firestore();
  const staffFullDb = testEnv.authenticatedContext(STAFF_FULL_UID).firestore();
  const staffSuspDb = testEnv.authenticatedContext(STAFF_SUSPENDED_UID).firestore();

  // Owner & patient establish chatSessions
  await assertSucceeds(
    ownerDb.collection("chatSessions").doc(PHARMACIST_UID).set(
      validSessionPayload(PHARMACIST_UID, PHARMACIST_PHONE, "Owner", "pharmacist")
    )
  );
  await assertSucceeds(
    aliceDb.collection("chatSessions").doc(PATIENT_ALICE_UID).set(
      validSessionPayload(PATIENT_ALICE_UID, PATIENT_ALICE_PHONE, "Alice", "patient")
    )
  );

  function buildStaffDoc(name, phone, role, permsOverrides = {}, extra = {}) {
    return {
      name,
      phone,
      role,
      active: true,
      replaced: false,
      aliasVersion: 1,
      perms: {
        products_edit: false,
        products_delete: false,
        prices: false,
        availability: false,
        import: false,
        orders: false,
        chat_view: false,
        chat_reply: false,
        prescriptions: false,
        services: false,
        offers: false,
        reports: false,
        ...permsOverrides,
      },
      shift: {
        enabled: false,
        days: [7, 1, 2, 3, 4, 5],
        fromHour: 9,
        fromMinute: 0,
        toHour: 17,
        toMinute: 0,
      },
      createdBy: PHARMACIST_UID,
      createdAt: now,
      updatedBy: PHARMACIST_UID,
      updatedAt: now,
      ...extra,
    };
  }

  // 1. Owner creates staff docs + staffLogin version docs
  await assertSucceeds(
    ownerDb.collection("staff").doc(STAFF_VIEW_UID).set(
      buildStaffDoc("Mona View", STAFF_VIEW_PHONE, "worker", { chat_view: true, reports: true })
    )
  );
  await assertSucceeds(
    ownerDb.collection("staff").doc(STAFF_FULL_UID).set(
      buildStaffDoc("Karim Manager", STAFF_FULL_PHONE, "manager", {
        chat_view: true,
        chat_reply: true,
        orders: true,
        prescriptions: true,
        offers: true,
      })
    )
  );
  await assertSucceeds(
    ownerDb.collection("staff").doc(STAFF_SUSPENDED_UID).set(
      buildStaffDoc(
        "Suspended User",
        STAFF_SUSPENDED_PHONE,
        "worker",
        { chat_view: true, chat_reply: true, orders: true, offers: true },
        { active: false }
      )
    )
  );
  await assertSucceeds(
    ownerDb.collection("staffLogin").doc("hash_staff_1").set({ version: 1, updatedAt: now })
  );

  // Coupling rule enforced in rules: chat_reply=true with chat_view=false -> DENIED
  await assertFails(
    ownerDb.collection("staff").doc("bad_coupling_uid").set(
      buildStaffDoc("Bad Coupling", "01555556666", "worker", { chat_view: false, chat_reply: true })
    )
  );

  // 2. Staff isolation on /staff and /staffLogin
  await assertSucceeds(staffViewDb.collection("staff").doc(STAFF_VIEW_UID).get()); // own doc ok
  await assertFails(staffViewDb.collection("staff").doc(STAFF_FULL_UID).get()); // other staff denied
  await assertFails(staffViewDb.collection("staff").get()); // list denied
  await assertFails(
    staffViewDb.collection("staff").doc(STAFF_VIEW_UID).update({
      "perms.chat_reply": true,
      updatedAt: new Date(Date.now() - 200),
    })
  ); // self-escalation denied
  await assertFails(aliceDb.collection("staff").doc(STAFF_VIEW_UID).get());
  await assertFails(unauthDb.collection("staff").get());

  // staffLogin: single doc get ok (version lookup), list denied, staff write denied
  await assertSucceeds(unauthDb.collection("staffLogin").doc("hash_staff_1").get());
  await assertFails(unauthDb.collection("staffLogin").get());
  await assertFails(
    staffFullDb.collection("staffLogin").doc("hash_staff_1").set({ version: 2, updatedAt: now })
  );

  // 3. Seed a customer chat, order, and prescription
  await assertSucceeds(aliceDb.collection("chats").doc(PATIENT_ALICE_PHONE).set(validConversationPayload(PATIENT_ALICE_PHONE)));
  await assertSucceeds(
    aliceDb
      .collection("chats")
      .doc(PATIENT_ALICE_PHONE)
      .collection("messages")
      .doc("m_alice")
      .set(validTextMessagePayload(PATIENT_ALICE_UID, "patient"))
  );
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_staff_1").set({
      uid: PATIENT_ALICE_UID,
      patientId: PATIENT_ALICE_PHONE,
      localOrderId: 9,
      orderNumber: "DWK-9001",
      customerName: "Alice",
      phone: PATIENT_ALICE_PHONE,
      address: "10 Nile St, Giza",
      paymentMethod: "cod",
      fulfillment: "delivery",
      status: "received",
      subtotal: 100.0,
      deliveryFee: 20.0,
      totalAmount: 120.0,
      itemsJson: "[]",
      createdAt: now,
      updatedAt: now,
    })
  );

  // 4. View-only staff (chat_view=true, chat_reply=false, reports=true):
  // CAN read chats, messages, and orders (via reports)
  await assertSucceeds(staffViewDb.collection("chats").get());
  await assertSucceeds(
    staffViewDb.collection("chats").doc(PATIENT_ALICE_PHONE).collection("messages").get()
  );
  await assertSucceeds(staffViewDb.collection("orders").get());

  // CANNOT reply in chat, mark chat read, update order status, or write offers
  await assertFails(
    staffViewDb
      .collection("chats")
      .doc(PATIENT_ALICE_PHONE)
      .collection("messages")
      .doc("m_view_illegal")
      .set(validTextMessagePayload(STAFF_VIEW_UID, "pharmacist", { text: "Illegal reply" }))
  );
  await assertFails(
    staffViewDb
      .collection("chats")
      .doc(PATIENT_ALICE_PHONE)
      .collection("messages")
      .doc("m_alice")
      .update({ status: "read" })
  );
  await assertFails(
    staffViewDb.collection("orders").doc("ord_staff_1").update({
      status: "on_the_way",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(staffViewDb.collection("prescriptions").get());
  await assertFails(
    staffViewDb.collection("promotions").doc("promo_illegal").set({
      id: "promo_illegal",
      title: "Unauthorized Promo",
      price: 50,
      order: 1,
      active: true,
      createdAt: now,
    })
  );

  // 5. Authorized staff (chat_reply, orders, prescriptions, offers):
  // CAN establish pharmacist chatSession, reply with repliedBy/repliedByName, update order & offers
  await assertSucceeds(
    staffFullDb.collection("chatSessions").doc(STAFF_FULL_UID).set(
      validSessionPayload(STAFF_FULL_UID, STAFF_FULL_PHONE, "Karim Manager", "pharmacist")
    )
  );
  await assertSucceeds(
    staffFullDb
      .collection("chats")
      .doc(PATIENT_ALICE_PHONE)
      .collection("messages")
      .doc("m_staff_reply")
      .set(
        validTextMessagePayload(STAFF_FULL_UID, "pharmacist", {
          text: "Hello, your medicine is ready.",
          repliedBy: STAFF_FULL_UID,
          repliedByName: "Karim Manager",
        })
      )
  );
  await assertSucceeds(
    staffFullDb.collection("orders").doc("ord_staff_1").update({
      status: "on_the_way",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertSucceeds(
    staffFullDb.collection("promotions").doc("promo_staff_ok").set({
      id: "promo_staff_ok",
      title: "Authorized Promo",
      price: 75,
      order: 1,
      active: true,
      createdAt: now,
    })
  );

  // 6. Suspended staff is DENIED everywhere (even though perms booleans are true)
  await assertFails(staffSuspDb.collection("chats").get());
  await assertFails(staffSuspDb.collection("orders").get());
  await assertFails(
    staffSuspDb.collection("promotions").doc("promo_susp").set({
      id: "promo_susp",
      title: "Suspended Promo",
      price: 10,
      order: 2,
      active: true,
      createdAt: now,
    })
  );

  // 7. Staff has ZERO access to patient private health data
  await assertFails(
    staffFullDb.collection("users").doc(PATIENT_ALICE_UID).collection("dailyTracking").get()
  );
  await assertFails(
    staffFullDb.collection("users").doc(PATIENT_ALICE_UID).collection("womenHealth").get()
  );
});







