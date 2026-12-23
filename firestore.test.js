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

function validLoanPayload(userId, overrides = {}) {
  const ts = new Date(Date.now() - 5000);
  return {
    userId,
    trackingCode: "BDL-2026-1001",
    categoryId: "PERSONAL",
    applicantName: "Rahim Uddin",
    phoneNumber: "01712345678",
    nidNumber: "1234567890",
    occupation: "Business",
    monthlyIncome: 50000,
    address: "Motijheel, Dhaka-1000",
    loanAmount: 100000,
    tenureMonths: 12,
    annualRatePercent: 12.0,
    processingFee: 1000,
    monthlyEmi: 8885,
    totalInterest: 6620,
    totalPayable: 106620,
    paidAmount: 0,
    disbursementMethodId: "BKASH",
    disbursementAccount: "01712345678",
    purpose: "Personal expense",
    statusId: "PENDING",
    reviewNote: "",
    createdAt: ts,
    updatedAt: ts,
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

test("Unauthenticated user cannot read or write loans, repayments, or company settings", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("loans").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("loans").doc("loan_1").set(validLoanPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("settings").doc("company").get()
  );
});

test("Owner can create, list, review, repay, and delete a loan with valid Kotlin-aligned payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const loansCol = aliceDb.collection("users").doc(ALICE_UID).collection("loans");
  const loanRef = loansCol.doc("loan_1");

  // Create without @DocumentId `id` field
  await assertSucceeds(loanRef.set(validLoanPayload(ALICE_UID)));

  // List matches Kotlin query on user-scoped subcollection
  await assertSucceeds(loansCol.orderBy("createdAt", "desc").get());

  // Review action: PENDING -> APPROVED
  await assertSucceeds(
    loanRef.update({
      statusId: "APPROVED",
      reviewNote: "Approved",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Record repayment subcollection document
  const repayRef = loanRef.collection("repayments").doc("rep_1");
  await assertSucceeds(
    repayRef.set({
      userId: ALICE_UID,
      amount: 8885,
      methodId: "BKASH",
      referenceId: "TRX123",
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Repayment progress update on APPROVED loan
  await assertSucceeds(
    loanRef.update({
      paidAmount: 8885,
      statusId: "APPROVED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Complete repayment -> PAID (terminal)
  await assertSucceeds(
    loanRef.update({
      paidAmount: 106620,
      statusId: "PAID",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Terminal state lock: PAID loan cannot be modified again
  await assertFails(
    loanRef.update({
      statusId: "REJECTED",
      reviewNote: "Try reopen",
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Repayments are immutable (no update), owner can delete on loan removal
  await assertFails(repayRef.update({ amount: 1 }));
  await assertSucceeds(repayRef.delete());
  await assertSucceeds(loanRef.delete());
});

test("Rejects shadow fields, @DocumentId id field, invalid status, future timestamp, and cross-user access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Extra @DocumentId 'id' field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("loans").doc("loan_bad_id").set({
      id: "loan_bad_id",
      ...validLoanPayload(ALICE_UID),
    })
  );

  // Shadow/ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("loans").doc("loan_shadow").set({
      ...validLoanPayload(ALICE_UID),
      isAdmin: true,
    })
  );

  // Cannot create directly as APPROVED
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("loans").doc("loan_skip").set(
      validLoanPayload(ALICE_UID, { statusId: "APPROVED" })
    )
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("loans").doc("loan_future").set(
      validLoanPayload(ALICE_UID, {
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
    )
  );

  // Seed Alice's loan and confirm Bob cannot read/modify/delete it
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("loans").doc("loan_private").set(
      validLoanPayload(ALICE_UID)
    )
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("loans").doc("loan_private").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("loans").doc("loan_private").update({
      statusId: "REJECTED",
      reviewNote: "Hijack",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("loans").doc("loan_private").delete()
  );
});

test("Company profile settings allow owner create/update at doc 'company' and block arbitrary IDs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const companyRef = aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("company");

  await assertSucceeds(
    companyRef.set({
      userId: ALICE_UID,
      companyName: "BD LOAN SITE",
      tagline: "Easy Loan",
      hotline: "+880 1700-000000",
      email: "support@bdloansite.com",
      officeAddress: "Motijheel, Dhaka",
      businessHours: "9:30 - 6:00",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update preserves createdAt
  await assertSucceeds(
    companyRef.update({
      companyName: "Dhaka Finance",
      tagline: "Trusted Finance",
      hotline: "+880 1711-111111",
      email: "info@dhakafinance.com",
      officeAddress: "Gulshan, Dhaka",
      businessHours: "9:00 - 6:00",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cannot mutate createdAt
  await assertFails(
    companyRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Arbitrary settings doc ID rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("other").set({
      userId: ALICE_UID,
      companyName: "Evil",
      tagline: "",
      hotline: "",
      email: "",
      officeAddress: "",
      businessHours: "",
      createdAt: created,
      updatedAt: created,
    })
  );
});
