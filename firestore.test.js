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
const BOB_UID = "bob_finder_456";
const CHARLIE_UID = "charlie_intruder_789";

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

function validLostPetPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    authorName: "Ana G.",
    petName: "Toby",
    species: "PERRO",
    breedOrType: "Mestizo",
    color: "Dorado y blanco",
    size: "MEDIANO",
    characteristics: "Collar rojo con chapita",
    observations: "Muy docil, responde a Toby",
    province: "Buenos Aires",
    department: "La Plata",
    locality: "Tolosa",
    locationMode: "BOTH",
    latitude: -34.9011,
    longitude: -57.9689,
    radiusMeters: 1500,
    hasMapPoint: true,
    locationApproximate: true,
    status: "LOST",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validSightingPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    authorName: "Carlos R.",
    species: "PERRO",
    color: "Negro con manchas blancas",
    size: "MEDIANO",
    careStatus: "SHELTERED_AT_HOME",
    details: "Con collar azul, muy manso",
    observations: "Lo encontre en la esquina y lo resguardo hasta ubicar a su familia.",
    province: "Buenos Aires",
    department: "La Plata",
    locality: "Centro",
    photoBase64: "/9j/4AAQSkZJRgABAQAAAQABAAD/2wBDAA==",
    capturedWithAppCamera: true,
    capturedAtMillis: Date.now() - 5000,
    latitude: -34.9205,
    longitude: -57.9536,
    locationApproximate: true,
    status: "OPEN",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Users & blocked_users: strict owner-only isolation for PII and blocklist", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Ana Gomez",
      publicAlias: "Ana G.",
      email: "ana@example.com",
      fuzzyLocationDefault: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      publicAlias: "Vecina Tolosa",
      fuzzyLocationDefault: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Blocked user subcollection
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("blocked_users")
      .doc(CHARLIE_UID)
      .set({
        blockedUid: CHARLIE_UID,
        reason: "Spam",
        createdAt: now,
      })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("blocked_users").get()
  );
  // Cannot block self
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("blocked_users")
      .doc(ALICE_UID)
      .set({
        blockedUid: ALICE_UID,
        createdAt: now,
      })
  );

  // Cross-user PII & blocklist read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("blocked_users").get()
  );
});

test("Lost pets & Reported sightings: sheltered home mode, privacy flags, and camera guard", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("lost_pets").doc("pet_1").set(validLostPetPayload(ALICE_UID))
  );

  await assertSucceeds(
    bobDb
      .collection("reported_sightings")
      .doc("sight_sheltered")
      .set(validSightingPayload(BOB_UID))
  );

  // Reject invalid careStatus enum
  await assertFails(
    bobDb
      .collection("reported_sightings")
      .doc("sight_bad_care")
      .set(validSightingPayload(BOB_UID, { careStatus: "SOLD" }))
  );

  // Reject fake gallery upload without in-app camera flag
  await assertFails(
    bobDb
      .collection("reported_sightings")
      .doc("sight_fake")
      .set(validSightingPayload(BOB_UID, { capturedWithAppCamera: false }))
  );

  // Owner can list active community sightings & lost pets
  await assertSucceeds(
    aliceDb.collection("reported_sightings").where("status", "==", "OPEN").get()
  );
  await assertSucceeds(
    bobDb.collection("lost_pets").where("status", "==", "LOST").get()
  );
  // Unfiltered list queries rejected
  await assertFails(aliceDb.collection("reported_sightings").get());
  await assertFails(bobDb.collection("lost_pets").get());
});

test("Private chats & messages: strict 2-participant access, anti-spoofing, and immutability", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Bob publishes a sheltered dog sighting
  await assertSucceeds(
    bobDb
      .collection("reported_sightings")
      .doc("sight_99")
      .set(validSightingPayload(BOB_UID))
  );

  const chatId = `SIGHTING_sight_99_${ALICE_UID}`;

  // Charlie cannot forge a chat claiming Charlie is requester with wrong ownerUid
  await assertFails(
    charlieDb.collection("private_chats").doc(`SIGHTING_sight_99_${CHARLIE_UID}`).set({
      postId: "sight_99",
      postType: "SIGHTING",
      postTitle: "Perro · Resguardado",
      ownerUid: ALICE_UID, // Wrong owner! Bob owns sight_99
      requesterUid: CHARLIE_UID,
      participantUids: [ALICE_UID, CHARLIE_UID],
      ownerAlias: "Ana G.",
      requesterAlias: "Charlie",
      careStatus: "SHELTERED_AT_HOME",
      status: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice (pet owner) starts private chat with Bob (finder sheltering the dog)
  await assertSucceeds(
    aliceDb.collection("private_chats").doc(chatId).set({
      postId: "sight_99",
      postType: "SIGHTING",
      postTitle: "Perro · Negro con manchas blancas",
      ownerUid: BOB_UID,
      requesterUid: ALICE_UID,
      participantUids: [BOB_UID, ALICE_UID],
      ownerAlias: "Carlos R.",
      requesterAlias: "Ana G.",
      careStatus: "SHELTERED_AT_HOME",
      lastMessagePreview: "Hola! Creo que es mi perro Toby",
      lastSenderUid: ALICE_UID,
      status: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice sends first message; Bob reads chat & replies
  await assertSucceeds(
    aliceDb
      .collection("private_chats")
      .doc(chatId)
      .collection("messages")
      .doc("msg_1")
      .set({
        chatId,
        senderUid: ALICE_UID,
        senderAlias: "Ana G.",
        participantUids: [BOB_UID, ALICE_UID],
        text: "Hola! Tiene collar azul? Lo estoy buscando por Tolosa.",
        createdAt: now,
      })
  );

  await assertSucceeds(
    bobDb
      .collection("private_chats")
      .where("participantUids", "array-contains", BOB_UID)
      .get()
  );
  await assertSucceeds(
    bobDb
      .collection("private_chats")
      .doc(chatId)
      .collection("messages")
      .where("participantUids", "array-contains", BOB_UID)
      .get()
  );

  // Charlie (intruder) CANNOT read, list, or send messages to Alice<->Bob private chat
  await assertFails(charlieDb.collection("private_chats").doc(chatId).get());
  await assertFails(charlieDb.collection("private_chats").get());
  await assertFails(
    charlieDb
      .collection("private_chats")
      .doc(chatId)
      .collection("messages")
      .where("participantUids", "array-contains", BOB_UID)
      .get()
  );
  await assertFails(
    charlieDb
      .collection("private_chats")
      .doc(chatId)
      .collection("messages")
      .doc("msg_intrude")
      .set({
        chatId,
        senderUid: CHARLIE_UID,
        senderAlias: "Intruder",
        participantUids: [BOB_UID, CHARLIE_UID],
        text: "Hola",
        createdAt: now,
      })
  );

  // Messages are immutable (cannot edit sent messages)
  await assertFails(
    aliceDb
      .collection("private_chats")
      .doc(chatId)
      .collection("messages")
      .doc("msg_1")
      .update({ text: "Edited" })
  );
});

test("Safety reports: reporter-scoped write and read only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("safety_reports").doc("rep_1").set({
      reporterUid: ALICE_UID,
      targetId: "sight_99",
      targetType: "SIGHTING",
      reason: "Contenido sospechoso o inapropiado",
      createdAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("safety_reports").where("reporterUid", "==", ALICE_UID).get()
  );
  await assertFails(bobDb.collection("safety_reports").doc("rep_1").get());
  await assertFails(bobDb.collection("safety_reports").get());
});

test("Adoption pets: valid create, zero-PII field guard, and ADOPTION private chat", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  const adoptionPayload = {
    userId: ALICE_UID,
    authorName: "Ana G.",
    petName: "Nube",
    species: "GATO",
    situationDetails: "Cachorra de 4 meses vacunada, busca hogar responsable con red en balcones.",
    photoBase64: "/9j/4AAQSkZJRgABAQAAAQABAAD/2wBDAA==",
    province: "Buenos Aires",
    department: "La Plata",
    locality: "Centro",
    status: "AVAILABLE",
    createdAt: now,
    updatedAt: now,
  };

  await assertFails(unauthDb.collection("adoption_pets").doc("adopt_1").set(adoptionPayload));
  await assertSucceeds(aliceDb.collection("adoption_pets").doc("adopt_1").set(adoptionPayload));

  // Reject any unexpected contact/PII field on adoption_pets
  await assertFails(
    aliceDb.collection("adoption_pets").doc("adopt_pii").set({
      ...adoptionPayload,
      contactNote: "11-5555-5555",
    })
  );

  // Filtered query succeeds, unfiltered query fails
  await assertSucceeds(
    bobDb.collection("adoption_pets").where("status", "==", "AVAILABLE").get()
  );
  await assertFails(bobDb.collection("adoption_pets").get());

  // Cross-user cannot mark someone else's adoption post as adopted
  await assertFails(
    bobDb.collection("adoption_pets").doc("adopt_1").update({
      status: "ADOPTED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Interested adopter Bob starts private chat on adoption post
  const adoptionChatId = `ADOPTION_adopt_1_${BOB_UID}`;
  await assertSucceeds(
    bobDb.collection("private_chats").doc(adoptionChatId).set({
      postId: "adopt_1",
      postType: "ADOPTION",
      postTitle: "Nube (Gato)",
      ownerUid: ALICE_UID,
      requesterUid: BOB_UID,
      participantUids: [ALICE_UID, BOB_UID],
      ownerAlias: "Ana G.",
      requesterAlias: "Carlos R.",
      careStatus: "ADOPTION",
      lastMessagePreview: "Hola, me interesa adoptar a Nube",
      lastSenderUid: BOB_UID,
      status: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Charlie cannot read adoption chat
  await assertFails(charlieDb.collection("private_chats").doc(adoptionChatId).get());

  // Alice marks adoption as completed
  await assertSucceeds(
    aliceDb.collection("adoption_pets").doc("adopt_1").update({
      status: "ADOPTED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

