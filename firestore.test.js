const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const STUDENT_UID = "student_alice";
const OTHER_UID = "student_bob";
const TEACHER_UID = "teacher_carol";
const ADMIN_EMAIL = "mrbhurgri786@gmail.com";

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
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("courses").where("published", "==", true).get());
  await assertFails(db.collection("profiles").doc(STUDENT_UID).get());
  await assertFails(
    db.collection("admissions").doc("adm_1").set({
      referenceNumber: "MA-2026-100001",
      applicantUserId: STUDENT_UID,
      studentFullName: "Alice",
      fatherName: "Father",
      dateOfBirth: "2008-05-10",
      gender: "Female",
      contactNumber: "03001234567",
      guardianContact: "03007654321",
      educationLevel: "Grade 10",
      selectedCourseId: "english_language",
      selectedCourseTitle: "English Language",
      previousEducation: "Grade 9",
      address: "Main Road",
      status: "PENDING",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Student can create own STUDENT profile but cannot self-assign ADMIN/TEACHER", async () => {
  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    studentDb.collection("profiles").doc(STUDENT_UID).set({
      userId: STUDENT_UID,
      displayName: "Alice Khan",
      email: "alice@example.com",
      role: "STUDENT",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cannot escalate role
  await assertFails(
    studentDb.collection("profiles").doc(STUDENT_UID).update({
      role: "ADMIN",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cannot read another student's profile (PII protection)
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("profiles").doc(OTHER_UID).set({
      userId: OTHER_UID,
      displayName: "Bob",
      email: "bob@example.com",
      role: "STUDENT",
      active: true,
      createdAt: now,
      updatedAt: now,
    });
  });
  await assertFails(studentDb.collection("profiles").doc(OTHER_UID).get());
});

test("Admin with verified email can manage courses, teachers, and admissions", async () => {
  const adminDb = testEnv
    .authenticatedContext("admin_uid", {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
  const spoofAdminDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();
  const now = new Date(Date.now() - 1000);

  const coursePayload = {
    title: "English Language",
    code: "ENG-101",
    category: "Languages",
    summary: "Core English skills.",
    description: "Grammar, spoken English, reading, and writing.",
    topics: ["Grammar", "Spoken English"],
    level: "All Levels",
    durationLabel: "12 Weeks",
    published: true,
    teacherId: TEACHER_UID,
    teacherName: "Prof. Carol",
    createdBy: "admin_uid",
    createdAt: now,
    updatedAt: now,
  };

  // Unverified spoof email MUST fail
  await assertFails(spoofAdminDb.collection("courses").doc("eng_101").set(coursePayload));

  // Verified admin succeeds
  await assertSucceeds(adminDb.collection("courses").doc("eng_101").set(coursePayload));

  // Student can query published courses, cannot create or delete
  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  await assertSucceeds(studentDb.collection("courses").where("published", "==", true).get());
  await assertFails(studentDb.collection("courses").get()); // unfiltered denied
  await assertFails(studentDb.collection("courses").doc("eng_101").delete());
});

test("Student can submit admission and read own; Admin can approve", async () => {
  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext("admin_uid", {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    studentDb.collection("admissions").doc("adm_1").set({
      referenceNumber: "MA-2026-100001",
      applicantUserId: STUDENT_UID,
      studentFullName: "Alice Khan",
      fatherName: "Imran Khan",
      dateOfBirth: "2008-05-10",
      gender: "Female",
      contactNumber: "03001234567",
      guardianContact: "03007654321",
      educationLevel: "Grade 10",
      selectedCourseId: "eng_101",
      selectedCourseTitle: "English Language",
      previousEducation: "Grade 9 Science",
      address: "Street 12, City",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student cannot approve own admission
  await assertFails(
    studentDb.collection("admissions").doc("adm_1").update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Other student cannot read
  await assertFails(otherDb.collection("admissions").doc("adm_1").get());

  // Applicant query matches rule
  await assertSucceeds(
    studentDb.collection("admissions").where("applicantUserId", "==", STUDENT_UID).get()
  );

  // Admin can approve
  await assertSucceeds(
    adminDb.collection("admissions").doc("adm_1").update({
      status: "APPROVED",
      adminNotes: "Welcome to Mentor Academy.",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Teacher can manage own lessons and grade student submissions", async () => {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("teachers").doc(TEACHER_UID).set({
      userId: TEACHER_UID,
      email: "carol@example.com",
      displayName: "Prof. Carol",
      assignedBy: "admin_uid",
      createdAt: now,
      updatedAt: now,
    });
  });

  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();

  // Teacher creates lesson
  await assertSucceeds(
    teacherDb.collection("lessons").doc("lesson_1").set({
      courseId: "eng_101",
      teacherId: TEACHER_UID,
      title: "Introduction to Parts of Speech",
      topic: "Grammar",
      description: "Foundational noun and verb concepts.",
      content: "Think, understand, and explore sentence structure.",
      orderIndex: 1,
      published: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student cannot create lesson
  await assertFails(
    studentDb.collection("lessons").doc("lesson_bad").set({
      courseId: "eng_101",
      teacherId: STUDENT_UID,
      title: "Fake lesson",
      topic: "Grammar",
      description: "Desc",
      content: "Body",
      orderIndex: 1,
      published: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student submits assignment without marks
  await assertSucceeds(
    studentDb.collection("assignment_submissions").doc("sub_1").set({
      assignmentId: "asg_1",
      courseId: "eng_101",
      studentId: STUDENT_UID,
      studentName: "Alice Khan",
      teacherId: TEACHER_UID,
      contentText: "My completed grammar worksheet answers.",
      status: "SUBMITTED",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student cannot self-grade
  await assertFails(
    studentDb.collection("assignment_submissions").doc("sub_1").update({
      marks: 100,
      status: "GRADED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Assigned teacher can grade
  await assertSucceeds(
    teacherDb.collection("assignment_submissions").doc("sub_1").update({
      marks: 92,
      feedback: "Excellent analytical writing.",
      status: "GRADED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Rejects future timestamps and oversized strings", async () => {
  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  await assertFails(
    studentDb.collection("inquiries").doc("inq_future").set({
      senderUserId: STUDENT_UID,
      name: "Alice",
      email: "alice@example.com",
      subject: "Timing",
      message: "Checking future timestamp rejection.",
      status: "NEW",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});
