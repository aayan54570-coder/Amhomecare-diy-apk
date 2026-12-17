const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_customer_1";
const BOB_UID = "bob_customer_2";
const TECH_UID = "tech_raj_3";
const ADMIN_UID = "admin_aayan_4";
const ADMIN_EMAIL = "aayan54570@gmail.com";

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

test("Unauthenticated user: cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("bookings").get());
  await assertFails(unauthDb.collection("technicians").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("bookings").doc("b1").set({
      customerId: ALICE_UID,
      customerName: "Alice",
      customerPhone: "9876543210",
      address: "12 MG Road, Bengaluru",
      serviceType: "AC_REPAIR",
      issueNotes: "Cooling low",
      scheduledDate: "2026-12-18",
      scheduledSlot: "10:00 AM - 12:00 PM",
      estimatedPriceInr: 599,
      paymentMethod: "UPI",
      paymentStatus: "PENDING",
      status: "REQUESTED",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("UserProfile: owner can create/update language & workspace; cross-user & ghost fields rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      preferredLanguage: "KN",
      activeWorkspace: "CUSTOMER",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "HI",
      activeWorkspace: "TECHNICIAN",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read/write rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "EN",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Booking: customer creates valid booking, tracks via filtered query, and pays", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Valid Kotlin create payload (no @DocumentId id key, no technician fields)
  await assertSucceeds(
    aliceDb.collection("bookings").doc("booking_1").set({
      customerId: ALICE_UID,
      customerName: "Alice Sharma",
      customerPhone: "9876543210",
      address: "42 Indiranagar, Bengaluru",
      serviceType: "AC_REPAIR",
      issueNotes: "Not cooling properly",
      scheduledDate: "2026-12-18",
      scheduledSlot: "10:00 AM - 12:00 PM",
      estimatedPriceInr: 599,
      paymentMethod: "UPI",
      paymentStatus: "PENDING",
      status: "REQUESTED",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject `@DocumentId` `id` field in payload
  await assertFails(
    aliceDb.collection("bookings").doc("booking_bad_id").set({
      id: "booking_bad_id",
      customerId: ALICE_UID,
      customerName: "Alice Sharma",
      customerPhone: "9876543210",
      address: "42 Indiranagar, Bengaluru",
      serviceType: "AC_REPAIR",
      issueNotes: "Noise",
      scheduledDate: "2026-12-18",
      scheduledSlot: "10:00 AM - 12:00 PM",
      estimatedPriceInr: 599,
      paymentMethod: "UPI",
      paymentStatus: "PENDING",
      status: "REQUESTED",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Customer can query own bookings; unfiltered query fails for non-admin
  await assertSucceeds(
    aliceDb.collection("bookings").where("customerId", "==", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("bookings").get());

  // Bob cannot read or hijack Alice's booking
  await assertFails(bobDb.collection("bookings").doc("booking_1").get());

  // Alice can pay for her booking
  await assertSucceeds(
    aliceDb.collection("bookings").doc("booking_1").update({
      paymentMethod: "CARD",
      paymentStatus: "PAID",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice cannot self-complete or change price
  await assertFails(
    aliceDb.collection("bookings").doc("booking_1").update({
      status: "COMPLETED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Admin & Technician workflow: email spoofing blocked, verified admin assigns tech, terminal lock enforced", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const techDb = testEnv.authenticatedContext(TECH_UID).firestore();
  const spoofedAdminDb = testEnv
    .authenticatedContext("spoof_1", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("bookings").doc("booking_flow").set({
      customerId: ALICE_UID,
      customerName: "Alice",
      customerPhone: "9876543210",
      address: "100 Feet Road, Bengaluru",
      serviceType: "FRIDGE_REPAIR",
      issueNotes: "Freezer frost",
      scheduledDate: "2026-12-19",
      scheduledSlot: "02:00 PM - 04:00 PM",
      estimatedPriceInr: 499,
      paymentMethod: "CASH_ON_SERVICE",
      paymentStatus: "PENDING",
      status: "REQUESTED",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Spoofed admin (email_verified: false) is rejected
  await assertFails(spoofedAdminDb.collection("bookings").get());

  // Verified admin creates technician & lists all bookings
  await assertSucceeds(
    adminDb.collection("technicians").doc("tech_1").set({
      ownerUid: TECH_UID,
      name: "Rajesh Kumar",
      phone: "9988776655",
      specialty: "ALL",
      availability: "AVAILABLE",
      rating: 4.9,
      completedJobs: 12,
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(adminDb.collection("bookings").get());

  // Admin assigns technician
  await assertSucceeds(
    adminDb.collection("bookings").doc("booking_flow").update({
      technicianId: "tech_1",
      technicianUid: TECH_UID,
      technicianName: "Rajesh Kumar",
      status: "ASSIGNED",
      updatedAt: new Date(Date.now() - 5000),
    })
  );

  // Technician queries assigned bookings & completes job
  await assertSucceeds(
    techDb.collection("bookings").where("technicianUid", "==", TECH_UID).get()
  );
  await assertSucceeds(
    techDb.collection("bookings").doc("booking_flow").update({
      status: "COMPLETED",
      technicianNotes: "Replaced thermostat and verified cooling.",
      paymentStatus: "PAID",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal state lock: technician and customer cannot mutate COMPLETED booking
  await assertFails(
    techDb.collection("bookings").doc("booking_flow").update({
      status: "IN_PROGRESS",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("bookings").doc("booking_flow").update({
      status: "CANCELLED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
