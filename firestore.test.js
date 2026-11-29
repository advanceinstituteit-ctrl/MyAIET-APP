const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_suresh_001";
const TEACHER_UID = "teacher_ravi_002";
const STUDENT_A_UID = "student_ananya_003";
const STUDENT_B_UID = "student_rohit_004";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTime(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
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

function adminDb() {
  return testEnv
    .authenticatedContext(ADMIN_UID, {
      email: "suresh.solanky@gmail.com",
      email_verified: true,
    })
    .firestore();
}

function spoofedAdminDb() {
  return testEnv
    .authenticatedContext("spoof_999", {
      email: "suresh.solanky@gmail.com",
      email_verified: false,
    })
    .firestore();
}

function teacherDb() {
  return testEnv
    .authenticatedContext(TEACHER_UID, {
      email: "ravi.instructor@aiet.edu",
      email_verified: true,
    })
    .firestore();
}

function studentADb() {
  return testEnv
    .authenticatedContext(STUDENT_A_UID, {
      email: "ananya@student.aiet.edu",
      email_verified: true,
    })
    .firestore();
}

function studentBDb() {
  return testEnv
    .authenticatedContext(STUDENT_B_UID, {
      email: "rohit@student.aiet.edu",
      email_verified: true,
    })
    .firestore();
}

async function seedCategoryAndCourse() {
  const now = pastTime();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("teachers").doc(TEACHER_UID).set({
      userId: TEACHER_UID,
      email: "ravi.instructor@aiet.edu",
      assignedBy: ADMIN_UID,
      createdAt: now,
    });
    await db.collection("categories").doc("cat_prog").set({
      name: "Programming & Coding",
      description: "Core programming languages and DSA",
      iconKey: "code",
      sortOrder: 2,
      courseCount: 12,
      status: "PUBLISHED",
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("categories").doc("cat_draft").set({
      name: "Upcoming Quantum",
      description: "Draft category hidden from students",
      iconKey: "science",
      sortOrder: 9,
      courseCount: 0,
      status: "DRAFT",
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("courses").doc("course_py101").set({
      categoryId: "cat_prog",
      categoryName: "Programming & Coding",
      title: "Python Programming",
      shortCode: "PY-101",
      description: "Complete Python programming from basics to automation and APIs.",
      duration: "12 Weeks",
      level: "BEGINNER",
      language: "English & Hindi",
      feeInr: 2499,
      instructorId: TEACHER_UID,
      instructorName: "Prof. Ravi Sharma",
      thumbnailKey: "programming",
      syllabus: ["Python Basics", "OOP & Modules", "File & API Handling"],
      outcomes: ["Write clean Python apps", "Build automation scripts"],
      featured: true,
      popular: true,
      enrolledCount: 120,
      status: "PUBLISHED",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("assignments").doc("asgn_py1").set({
      courseId: "course_py101",
      courseTitle: "Python Programming",
      title: "Build a CLI Expense Tracker",
      instructions: "Implement add, list, and total functions using Python lists and dicts.",
      dueDateLabel: "15 Dec 2026",
      maxMarks: 100,
      instructorId: TEACHER_UID,
      status: "PUBLISHED",
      createdAt: now,
      updatedAt: now,
    });
  });
}

test("Unauthenticated users cannot read or write any collection", async () => {
  await seedCategoryAndCourse();
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("categories").where("status", "==", "PUBLISHED").get());
  await assertFails(unauth.collection("courses").where("status", "==", "PUBLISHED").get());
  await assertFails(unauth.collection("users").doc(STUDENT_A_UID).get());
  await assertFails(
    unauth.collection("users").doc("anon_1").set({
      userId: "anon_1",
      displayName: "Anon",
      role: "STUDENT",
      language: "en",
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );
});

test("User profile PII isolation & anti-privilege escalation", async () => {
  const now = pastTime();
  // Student A can create own profile as STUDENT
  await assertSucceeds(
    studentADb().collection("users").doc(STUDENT_A_UID).set({
      userId: STUDENT_A_UID,
      displayName: "Ananya Verma",
      email: "ananya@student.aiet.edu",
      role: "STUDENT",
      language: "en",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student B cannot create profile with ADMIN role
  await assertFails(
    studentBDb().collection("users").doc(STUDENT_B_UID).set({
      userId: STUDENT_B_UID,
      displayName: "Rohit",
      role: "ADMIN",
      language: "en",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student A can update own displayName & language, NOT role
  await assertSucceeds(
    studentADb().collection("users").doc(STUDENT_A_UID).update({
      displayName: "Ananya V.",
      language: "hi",
      updatedAt: pastTime(1000),
    })
  );
  await assertFails(
    studentADb().collection("users").doc(STUDENT_A_UID).update({
      role: "ADMIN",
      updatedAt: pastTime(1000),
    })
  );

  // PII Isolation: Student B cannot read Student A's profile or list users
  await assertFails(studentBDb().collection("users").doc(STUDENT_A_UID).get());
  await assertFails(studentBDb().collection("users").get());

  // Bootstrapped Admin can list & read users; spoofed admin (unverified email) CANNOT
  await assertSucceeds(adminDb().collection("users").get());
  await assertFails(spoofedAdminDb().collection("users").get());
});

test("Admin manages dynamic categories & courses; students query PUBLISHED only", async () => {
  await seedCategoryAndCourse();
  const now = pastTime();

  // Admin creates a new category & course
  await assertSucceeds(
    adminDb().collection("categories").doc("cat_devops").set({
      name: "DevOps & Cloud",
      description: "Linux, Docker, Kubernetes, CI/CD, AWS, Azure, GCP",
      iconKey: "cloud",
      sortOrder: 5,
      courseCount: 13,
      status: "PUBLISHED",
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student cannot create category or inject ghost field
  await assertFails(
    studentADb().collection("categories").doc("cat_hack").set({
      name: "Fake",
      description: "Unauthorized",
      iconKey: "code",
      sortOrder: 1,
      courseCount: 0,
      status: "PUBLISHED",
      createdBy: STUDENT_A_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Shadow update & @DocumentId 'id' injection fail even for Admin
  await assertFails(
    adminDb().collection("categories").doc("cat_ghost").set({
      id: "cat_ghost",
      name: "Ghost Cat",
      description: "Has forbidden id field",
      iconKey: "code",
      sortOrder: 1,
      courseCount: 0,
      status: "PUBLISHED",
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Future timestamp rejected
  await assertFails(
    adminDb().collection("categories").doc("cat_future").set({
      name: "Future Cat",
      description: "Invalid timestamp",
      iconKey: "code",
      sortOrder: 1,
      courseCount: 0,
      status: "PUBLISHED",
      createdBy: ADMIN_UID,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: now,
    })
  );

  // Student filtered query succeeds; unfiltered query fails (rules are not filters)
  await assertSucceeds(
    studentADb().collection("categories").where("status", "==", "PUBLISHED").get()
  );
  await assertFails(studentADb().collection("categories").get());
  await assertFails(studentADb().collection("categories").doc("cat_draft").get());

  // Teacher can add lessons, materials, exam questions to course
  await assertSucceeds(
    teacherDb().collection("lessons").doc("les_py_1").set({
      courseId: "course_py101",
      courseTitle: "Python Programming",
      title: "Variables & Data Types",
      summary: "Understanding Python dynamic typing and collections.",
      videoUrl: "https://storage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
      durationMinutes: 18,
      orderIndex: 1,
      downloadable: true,
      instructorId: TEACHER_UID,
      status: "PUBLISHED",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    studentADb()
      .collection("lessons")
      .where("courseId", "==", "course_py101")
      .where("status", "==", "PUBLISHED")
      .get()
  );
});

test("Enrollment, assignment grading terminal-lock, exam result, certificate, and Q&A isolation", async () => {
  await seedCategoryAndCourse();
  const now = pastTime();

  // Student A enrolls in course_py101
  await assertSucceeds(
    studentADb().collection("enrollments").doc("enr_a_py101").set({
      userId: STUDENT_A_UID,
      studentName: "Ananya Verma",
      courseId: "course_py101",
      courseTitle: "Python Programming",
      categoryName: "Programming & Coding",
      completedLessonIds: [],
      totalLessons: 5,
      progressPercent: 0,
      status: "ACTIVE",
      feePaidInr: 2499,
      paymentRef: "RZP_TEST_1001",
      enrolledAt: now,
      updatedAt: now,
    })
  );

  // Student A updates own progress
  await assertSucceeds(
    studentADb().collection("enrollments").doc("enr_a_py101").update({
      completedLessonIds: ["les_py_1"],
      progressPercent: 20,
      updatedAt: pastTime(1000),
    })
  );

  // Student A filtered enrollment query succeeds; unfiltered & cross-user fail
  await assertSucceeds(
    studentADb().collection("enrollments").where("userId", "==", STUDENT_A_UID).get()
  );
  await assertFails(studentADb().collection("enrollments").get());
  await assertFails(studentBDb().collection("enrollments").doc("enr_a_py101").get());

  // Assignment submission & teacher grading terminal state lock
  await assertSucceeds(
    studentADb().collection("submissions").doc("sub_a_py1").set({
      userId: STUDENT_A_UID,
      studentName: "Ananya Verma",
      assignmentId: "asgn_py1",
      assignmentTitle: "Build a CLI Expense Tracker",
      courseId: "course_py101",
      answerText: "def add_expense(items, amount): items.append(amount)",
      status: "SUBMITTED",
      score: 0,
      submittedAt: now,
      updatedAt: now,
    })
  );

  // Student cannot self-grade
  await assertFails(
    studentADb().collection("submissions").doc("sub_a_py1").update({
      status: "GRADED",
      score: 100,
      updatedAt: pastTime(1000),
    })
  );

  // Teacher grades submission
  await assertSucceeds(
    teacherDb().collection("submissions").doc("sub_a_py1").update({
      status: "GRADED",
      score: 94,
      teacherFeedback: "Clean implementation with clear modular design.",
      updatedAt: pastTime(1000),
    })
  );

  // Terminal state lock: Student cannot edit after GRADED
  await assertFails(
    studentADb().collection("submissions").doc("sub_a_py1").update({
      answerText: "Tampered answer after grading",
      updatedAt: pastTime(500),
    })
  );

  // Exam result & Certificate verification
  await assertSucceeds(
    studentADb().collection("exam_results").doc("res_a_py1").set({
      userId: STUDENT_A_UID,
      studentName: "Ananya Verma",
      courseId: "course_py101",
      courseTitle: "Python Programming",
      totalQuestions: 5,
      correctAnswers: 5,
      scorePercent: 100,
      passed: true,
      durationSeconds: 180,
      takenAt: now,
    })
  );

  await assertSucceeds(
    studentADb().collection("certificates").doc("AIET-2026-PY101A").set({
      certificateCode: "AIET-2026-PY101A",
      userId: STUDENT_A_UID,
      studentName: "Ananya Verma",
      courseId: "course_py101",
      courseTitle: "Python Programming",
      grade: "Distinction",
      issuedBy: "AIET Academic Council",
      verified: true,
      issuedAt: now,
    })
  );

  // Student B can verify certificate by exact code (get), but cannot list Student A's certificates
  await assertSucceeds(studentBDb().collection("certificates").doc("AIET-2026-PY101A").get());
  await assertFails(studentBDb().collection("certificates").get());

  // Course Q&A message thread isolation
  await assertSucceeds(
    studentADb().collection("messages").doc("msg_1").set({
      courseId: "course_py101",
      courseTitle: "Python Programming",
      studentId: STUDENT_A_UID,
      senderId: STUDENT_A_UID,
      senderName: "Ananya Verma",
      senderRole: "STUDENT",
      body: "How do virtual environments isolate packages?",
      createdAt: now,
    })
  );
  await assertSucceeds(
    teacherDb().collection("messages").doc("msg_2").set({
      courseId: "course_py101",
      courseTitle: "Python Programming",
      studentId: STUDENT_A_UID,
      senderId: TEACHER_UID,
      senderName: "Prof. Ravi Sharma",
      senderRole: "TEACHER",
      body: "Use python3 -m venv .venv to create an isolated site-packages folder.",
      createdAt: pastTime(1000),
    })
  );
  await assertSucceeds(
    studentADb().collection("messages").where("studentId", "==", STUDENT_A_UID).get()
  );
  await assertFails(studentBDb().collection("messages").doc("msg_1").get());
});
