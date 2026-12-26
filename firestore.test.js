const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_dairy_owner";
const BOB_UID = "bob_other_owner";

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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("customers").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("customers")
      .doc("cust_1")
      .set({
        userId: ALICE_UID,
        name: "Rahul Sharma",
        phone: "9876543210",
        address: "Main Road",
        defaultMorningLiters: 2,
        defaultEveningLiters: 0,
        active: true,
        createdAt: past,
        updatedAt: past,
      })
  );
});

test("Owner can manage extended customer profiles, shift rate overrides, audited entries, and bank transfer payments", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 10000);

  const custRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("customers")
    .doc("cust_rahul");

  await assertSucceeds(
    custRef.set({
      userId: ALICE_UID,
      customerCode: "ML-1001",
      name: "Rahul Sharma",
      phone: "9876543210",
      email: "rahul@example.com",
      address: "Sector 12",
      joiningDate: "2026-12-01",
      notes: "Buffalo milk preferred",
      defaultMorningLiters: 2,
      defaultEveningLiters: 1,
      active: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Invalid joiningDate rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("customers")
      .doc("cust_invalid_date")
      .set({
        userId: ALICE_UID,
        name: "Bad Date",
        phone: "",
        address: "",
        joiningDate: "12-01-2026",
        defaultMorningLiters: 1,
        defaultEveningLiters: 0,
        active: true,
        createdAt: past,
        updatedAt: past,
      })
  );

  // Daily rate with morning/evening overrides
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("dailyRates")
      .doc("2026-12-26")
      .set({
        userId: ALICE_UID,
        dateKey: "2026-12-26",
        ratePerLiter: 60,
        morningRate: 60,
        eveningRate: 62,
        note: "Evening premium",
        createdAt: past,
        updatedAt: past,
      })
  );

  // Entry with edited audit flag
  const entryRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("entries")
    .doc("2026-12-26_MORNING_cust_rahul");
  await assertSucceeds(
    entryRef.set({
      userId: ALICE_UID,
      customerId: "cust_rahul",
      customerName: "Rahul Sharma",
      dateKey: "2026-12-26",
      monthKey: "2026-12",
      shift: "MORNING",
      liters: 2,
      ratePerLiter: 60,
      amount: 120,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    entryRef.update({
      liters: 2.5,
      ratePerLiter: 60,
      amount: 150,
      edited: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Payment with BANK_TRANSFER and referenceId
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("payments")
      .doc("pay_bank_1")
      .set({
        userId: ALICE_UID,
        customerId: "cust_rahul",
        customerName: "Rahul Sharma",
        amount: 2000,
        method: "BANK_TRANSFER",
        dateKey: "2026-12-26",
        monthKey: "2026-12",
        referenceId: "UTR123456789",
        note: "IMPS settled",
        createdAt: past,
        updatedAt: past,
      })
  );

  // Cross-user read denied
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("payments")
      .doc("pay_bank_1")
      .get()
  );
});
