const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_guest_101";
const BOB_UID = "bob_guest_202";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validReservationPayload(uid, overrides = {}) {
  const nowPast = new Date(Date.now() - 2000);
  return {
    userId: uid,
    confirmationCode: "JC-4821",
    customerName: "Aarav Sharma",
    phoneNumber: "+91 98765 43210",
    guestCount: 4,
    preferredDate: "2026-12-05",
    preferredTime: "07:30 PM",
    specialRequests: "Window table near the patio if available",
    status: "CONFIRMED",
    createdAt: nowPast,
    updatedAt: nowPast,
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

test("Unauthenticated user: cannot read, list, or create reservations", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("reservations").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("reservations")
      .doc("res_1")
      .set(validReservationPayload(ALICE_UID))
  );
});

test("Authenticated owner: Kotlin create, list, reschedule, and cancel payloads succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const resRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("reservations")
    .doc("res_valid_01");

  // 1. Empty subcollection list query succeeds (matches Kotlin observeReservations)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reservations").get()
  );

  // 2. Create with specialRequests omitted (matches Kotlin .filterValues { it != null })
  const createWithoutNotes = validReservationPayload(ALICE_UID);
  delete createWithoutNotes.specialRequests;
  await assertSucceeds(resRef.set(createWithoutNotes));

  // 3. Create with specialRequests included
  const resRef2 = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("reservations")
    .doc("res_valid_02");
  await assertSucceeds(resRef2.set(validReservationPayload(ALICE_UID)));

  // 4. Partial update (reschedule while CONFIRMED)
  await assertSucceeds(
    resRef.update({
      preferredTime: "08:30 PM",
      guestCount: 6,
      specialRequests: "Birthday dinner table",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // 5. Partial update (cancel -> terminal CANCELLED state)
  await assertSucceeds(
    resRef.update({
      status: "CANCELLED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // 6. Terminal state lock: once CANCELLED, no further updates allowed
  await assertFails(
    resRef.update({
      preferredTime: "09:00 PM",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    resRef.update({
      status: "CONFIRMED",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // 7. Owner can delete own reservation
  await assertSucceeds(resRef.delete());
});

test("Cross-user isolation: another authenticated user cannot read, list, write, or cancel Alice's reservation", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("users")
      .doc(ALICE_UID)
      .collection("reservations")
      .doc("alice_res_1")
      .set(validReservationPayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceCol = bobDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("reservations");

  await assertFails(aliceCol.get());
  await assertFails(aliceCol.doc("alice_res_1").get());
  await assertFails(
    aliceCol.doc("alice_res_1").update({
      status: "CANCELLED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(aliceCol.doc("alice_res_1").delete());
  await assertFails(
    aliceCol.doc("spoof_res").set(validReservationPayload(ALICE_UID))
  );
});

test("Red Team validation bounds: rejects ghost fields, id key, invalid guestCount, future timestamps, and immutable mutations", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const col = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("reservations");

  // Reject @DocumentId 'id' written into payload
  await assertFails(
    col.doc("res_id_leak").set(validReservationPayload(ALICE_UID, { id: "res_id_leak" }))
  );

  // Reject ghost/shadow field
  await assertFails(
    col.doc("res_ghost").set(validReservationPayload(ALICE_UID, { isVip: true }))
  );

  // Reject spoofed userId
  await assertFails(
    col.doc("res_spoof_uid").set(validReservationPayload(BOB_UID))
  );

  // Reject out-of-range guestCount
  await assertFails(
    col.doc("res_guests_zero").set(validReservationPayload(ALICE_UID, { guestCount: 0 }))
  );
  await assertFails(
    col.doc("res_guests_many").set(validReservationPayload(ALICE_UID, { guestCount: 25 }))
  );

  // Reject tampered future timestamp
  await assertFails(
    col.doc("res_future").set(
      validReservationPayload(ALICE_UID, {
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
    )
  );

  // Create valid doc, then verify immutable fields (createdAt, confirmationCode, userId) cannot be modified
  await assertSucceeds(col.doc("res_immut").set(validReservationPayload(ALICE_UID)));
  await assertFails(
    col.doc("res_immut").update({
      confirmationCode: "JC-9999",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    col.doc("res_immut").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

// --- CONTACT INQUIRY SECURITY & PARITY TESTS ---

function validInquiryPayload(uid, overrides = {}) {
  return {
    userId: uid,
    referenceCode: "INQ-4102",
    senderName: "Meera Nair",
    senderEmail: "meera@example.com",
    senderPhone: "+91 98111 22334",
    message: "Do you host private evening dinners for 12 guests on the garden patio?",
    createdAt: new Date(Date.now() - 1000),
    ...overrides,
  };
}

test("Contact inquiries: owner create/read/delete succeed; unauth, cross-user, updates, and invalid payloads fail", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Unauthenticated rejected
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("inquiries")
      .doc("inq_unauth")
      .set(validInquiryPayload(ALICE_UID))
  );

  // Owner create without optional phone (matches .filterValues { it != null })
  const payloadNoPhone = validInquiryPayload(ALICE_UID);
  delete payloadNoPhone.senderPhone;
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("inquiries")
      .doc("inq_1")
      .set(payloadNoPhone)
  );

  // Owner create with phone
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("inquiries")
      .doc("inq_2")
      .set(validInquiryPayload(ALICE_UID))
  );

  // Append-only: updates are denied even for owner
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("inquiries")
      .doc("inq_1")
      .update({ message: "Tampered inquiry body" })
  );

  // Cross-user PII isolation
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("inquiries").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("inquiries").doc("inq_1").get()
  );

  // Reject ghost field and too-short message
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("inquiries")
      .doc("inq_ghost")
      .set(validInquiryPayload(ALICE_UID, { adminFlag: true }))
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("inquiries")
      .doc("inq_short")
      .set(validInquiryPayload(ALICE_UID, { message: "Hi" }))
  );

  // Owner delete succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("inquiries").doc("inq_1").delete()
  );
});
