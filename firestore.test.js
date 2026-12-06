const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_001";
const ADMIN_EMAIL = "mylaptop9468@gmail.com";
const STUDENT_A_UID = "student_a_001";
const STUDENT_A_EMAIL = "ananya@example.com";
const STUDENT_B_UID = "student_b_002";
const STUDENT_B_EMAIL = "kavya@example.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true });
}
function studentAContext() {
  return testEnv.authenticatedContext(STUDENT_A_UID, { email: STUDENT_A_EMAIL, email_verified: true });
}
function studentBContext() {
  return testEnv.authenticatedContext(STUDENT_B_UID, { email: STUDENT_B_EMAIL, email_verified: true });
}

function buildTenantPayload(uid, email, overrides = {}) {
  const now = new Date(Date.now() - 1500);
  return {
    studentName: "Ananya Verma",
    studentEmail: email,
    studentUid: uid,
    fatherName: "Rajesh Verma",
    motherName: "Sunita Verma",
    phone: "9876543210",
    parentPhone: "9876500001",
    permanentAddress: "14 Civil Lines",
    homeCityState: "Jaipur, Rajasthan",
    instituteOrCompany: "Allen Career Institute",
    aadhaarEncrypted: "AESGCM:v1:encryptedPayload",
    aadhaarLast4: "4321",
    aadhaarPhotoUri: "",
    passportPhotoUri: "",
    emergencyContact: "9876500001",
    roomNumber: "101",
    bedLabel: "Bed A",
    joiningDate: "2026-12-01",
    monthlyRent: 8500,
    entryFee: 2500,
    entryFeePaid: false,
    dueDayOfMonth: 5,
    residenceStatus: "ACTIVE",
    createdBy: uid,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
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

test("Student self-registration & KYC update enforces isolation and locks rent/room fields", async () => {
  const sADb = studentAContext().firestore();
  const sBDb = studentBContext().firestore();
  const adminDb = adminContext().firestore();

  // Student A can self-register her own KYC profile
  await assertSucceeds(
    sADb.collection("tenants").doc("tenant_a").set(buildTenantPayload(STUDENT_A_UID, STUDENT_A_EMAIL))
  );

  // Student A can update her personal contact/institute info
  await assertSucceeds(
    sADb.collection("tenants").doc("tenant_a").update({
      phone: "9999900000",
      instituteOrCompany: "MNIT Jaipur",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Student A CANNOT change her own monthlyRent or entryFeePaid
  await assertFails(
    sADb.collection("tenants").doc("tenant_a").update({
      monthlyRent: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    sADb.collection("tenants").doc("tenant_a").update({
      entryFeePaid: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Student B cannot read Student A's KYC/Aadhaar data
  await assertFails(sBDb.collection("tenants").doc("tenant_a").get());
  await assertFails(sBDb.collection("tenants").get());

  // Admin can update room allotment & entryFeePaid
  await assertSucceeds(
    adminDb.collection("tenants").doc("tenant_a").update({
      roomNumber: "205",
      entryFeePaid: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Complaints, Leave Requests, Food Menu, Announcements, and Admin Logs enforce RBAC", async () => {
  const sADb = studentAContext().firestore();
  const sBDb = studentBContext().firestore();
  const adminDb = adminContext().firestore();
  const now = new Date(Date.now() - 1500);

  await assertSucceeds(
    sADb.collection("tenants").doc("tenant_a").set(buildTenantPayload(STUDENT_A_UID, STUDENT_A_EMAIL))
  );

  // Student A creates complaint & leave request
  await assertSucceeds(
    sADb.collection("complaints").doc("comp_1").set({
      tenantId: "tenant_a",
      studentName: "Ananya Verma",
      studentEmail: STUDENT_A_EMAIL,
      studentUid: STUDENT_A_UID,
      roomNumber: "101",
      category: "WIFI",
      description: "Floor 1 WiFi signal is slow since morning",
      photoUri: "",
      complaintStatus: "PENDING",
      adminReply: "",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    sADb.collection("leave_requests").doc("leave_1").set({
      tenantId: "tenant_a",
      studentName: "Ananya Verma",
      studentEmail: STUDENT_A_EMAIL,
      studentUid: STUDENT_A_UID,
      roomNumber: "101",
      fromDate: "2026-12-10",
      toDate: "2026-12-12",
      reason: "Visiting parents in Jaipur",
      approvalStatus: "PENDING",
      adminNote: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student cannot self-approve leave or resolve own complaint
  await assertFails(
    sADb.collection("leave_requests").doc("leave_1").update({
      approvalStatus: "APPROVED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(sBDb.collection("complaints").doc("comp_1").get());

  // Admin can resolve complaint, approve leave, publish menu & announcement, and write immutable admin log
  await assertSucceeds(
    adminDb.collection("complaints").doc("comp_1").update({
      complaintStatus: "RESOLVED",
      adminReply: "Router restarted and bandwidth upgraded.",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    adminDb.collection("leave_requests").doc("leave_1").update({
      approvalStatus: "APPROVED",
      adminNote: "Approved, inform warden before leaving.",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    adminDb.collection("food_menu").doc("MONDAY").set({
      dayOfWeek: "MONDAY",
      breakfast: "Aloo Paratha & Curd",
      lunch: "Rajma Chawal, Salad",
      snacks: "Tea & Poha",
      dinner: "Paneer Butter Masala & Roti",
      updatedBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("pg_announcements").doc("notice_1").set({
      title: "Holi Celebration",
      message: "PG function at 5 PM on terrace.",
      noticeType: "EVENT",
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("admin_logs").doc("log_1").set({
      adminUid: ADMIN_UID,
      adminEmail: ADMIN_EMAIL,
      action: "APPROVE_LEAVE",
      targetSummary: "Approved leave for Ananya Verma",
      createdAt: now,
    })
  );

  // Students can read food menu and announcements, cannot modify them or read admin logs
  await assertSucceeds(sADb.collection("food_menu").get());
  await assertSucceeds(sADb.collection("pg_announcements").get());
  await assertFails(sADb.collection("admin_logs").get());
  await assertFails(
    sADb.collection("food_menu").doc("MONDAY").update({
      dinner: "Pizza",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Student can check and create own auto fee notification without PERMISSION_DENIED", async () => {
  const sADb = studentAContext().firestore();
  const sBDb = studentBContext().firestore();
  const now = new Date(Date.now() - 1500);
  const tenantId = `stu_${STUDENT_A_UID}`;
  const notifId = `auto_${tenantId}_2026_12_ENTRY_FEE`;

  await assertSucceeds(
    sADb.collection("tenants").doc(tenantId).set(buildTenantPayload(STUDENT_A_UID, STUDENT_A_EMAIL))
  );

  // Student queries her own notifications first (empty list must succeed)
  await assertSucceeds(
    sADb.collection("notifications").where("studentEmail", "==", STUDENT_A_EMAIL).get()
  );

  // Student creates her own auto fee notification
  await assertSucceeds(
    sADb.collection("notifications").doc(notifId).set({
      tenantId,
      studentEmail: STUDENT_A_EMAIL,
      studentUid: STUDENT_A_UID,
      title: "Divyanshi PG: Entry Fee Due",
      message: "Your PG admission entry fee of ₹2500 (Room 101) is pending.",
      notificationType: "ENTRY_FEE",
      billingMonth: "2026-12",
      amountDue: 2500,
      readFlag: false,
      createdBy: STUDENT_A_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student B cannot read or spoof notifications for Student A
  await assertFails(sBDb.collection("notifications").doc(notifId).get());
  await assertFails(
    sBDb.collection("notifications").doc(`auto_${tenantId}_2026_12_MONTHLY_RENT`).set({
      tenantId,
      studentEmail: STUDENT_A_EMAIL,
      studentUid: STUDENT_B_UID,
      title: "Spoof",
      message: "Spoofed notification",
      notificationType: "MONTHLY_RENT",
      billingMonth: "2026-12",
      amountDue: 8500,
      readFlag: false,
      createdBy: STUDENT_B_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
});

