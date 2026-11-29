package com.example.data

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class AietRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        const val BOOTSTRAPPED_ADMIN_EMAIL = "suresh.solanky@gmail.com"
    }

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun isBootstrappedAdminUser(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

    private inline fun <reified T : Any> observeQuery(
        path: String,
        crossinline queryProvider: (uid: String) -> Query
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        emitAll(
            queryProvider(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        T::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // ==================== USER PROFILE & ROLE RESOLUTION ====================

    suspend fun ensureUserProfile(): Result<UserProfile> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        val uid = user.uid
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            val adminMarkerExists = isBootstrappedAdminUser() ||
                db.collection("admins").document(uid).get().await().exists()
            val teacherMarkerExists = !adminMarkerExists &&
                db.collection("teachers").document(uid).get().await().exists()

            val effectiveRole = when {
                adminMarkerExists -> UserRole.ADMIN
                teacherMarkerExists -> UserRole.TEACHER
                else -> UserRole.STUDENT
            }

            if (snap.exists()) {
                val existing = snap.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: UserProfile(userId = uid, displayName = user.displayName ?: "AIET Learner")
                val resolved = existing.copy(role = effectiveRole.name)
                if (existing.role != effectiveRole.name && adminMarkerExists) {
                    docRef.update(
                        mapOf("role" to effectiveRole.name, "updatedAt" to FieldValue.serverTimestamp())
                    ).await()
                }
                Result.success(resolved)
            } else {
                val initialRole = if (isBootstrappedAdminUser()) UserRole.ADMIN.name else UserRole.STUDENT.name
                val name = (user.displayName?.takeIf { it.isNotBlank() } ?: "AIET Student").take(120)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to name,
                    "email" to user.email?.take(200),
                    "photoUrl" to user.photoUrl?.toString()?.take(600),
                    "role" to initialRole,
                    "language" to "en",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
                Result.success(
                    UserProfile(
                        id = uid,
                        userId = uid,
                        displayName = name,
                        email = user.email,
                        photoUrl = user.photoUrl?.toString(),
                        role = initialRole,
                        language = "en"
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeCurrentUserProfile(uid: String): Flow<UserProfile?> = flow {
        val currentUid = requireUserId()
        require(currentUid == uid) { "Cannot observe another user's private profile" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    snap.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun updateOwnProfile(
        displayName: String,
        phone: String?,
        bio: String?,
        language: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val cleanName = displayName.trim().take(120)
            require(cleanName.isNotEmpty()) { "Display name cannot be empty." }
            val safeLang = if (language == "hi") "hi" else "en"
            val updates = mutableMapOf<String, Any>(
                "displayName" to cleanName,
                "language" to safeLang,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!phone.isNullOrBlank()) updates["phone"] = phone.trim().take(32)
            if (!bio.isNullOrBlank()) updates["bio"] = bio.trim().take(400)
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeAllUsersForAdmin(): Flow<List<UserProfile>> =
        observeQuery("users") { db.collection("users") }

    suspend fun assignUserRole(targetUser: UserProfile, newRole: UserRole): Result<Unit> {
        val adminUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val targetUid = targetUser.userId.ifBlank { targetUser.id }
        val path = "users/$targetUid"
        return try {
            require(targetUid.isNotBlank()) { "Target user ID required" }
            val batch = db.batch()
            batch.update(
                db.collection("users").document(targetUid),
                mapOf("role" to newRole.name, "updatedAt" to FieldValue.serverTimestamp())
            )
            val adminRef = db.collection("admins").document(targetUid)
            val teacherRef = db.collection("teachers").document(targetUid)
            val marker = mapOf(
                "userId" to targetUid,
                "email" to targetUser.email?.take(200),
                "assignedBy" to adminUid,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            when (newRole) {
                UserRole.ADMIN -> {
                    batch.set(adminRef, marker)
                    batch.delete(teacherRef)
                }
                UserRole.TEACHER -> {
                    batch.set(teacherRef, marker)
                    batch.delete(adminRef)
                }
                UserRole.STUDENT -> {
                    batch.delete(adminRef)
                    batch.delete(teacherRef)
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ==================== CATEGORIES ====================

    fun observeCategories(includeDrafts: Boolean): Flow<List<CourseCategory>> =
        observeQuery("categories") {
            if (includeDrafts) db.collection("categories")
            else db.collection("categories").whereEqualTo("status", PublishStatus.PUBLISHED.name)
        }

    suspend fun saveCategory(
        categoryId: String?,
        name: String,
        description: String,
        iconKey: String,
        sortOrder: Int,
        status: PublishStatus
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanId = categoryId?.takeIf { it.isNotBlank() } ?: "cat_${UUID.randomUUID().toString().take(8)}"
        val path = "categories/$cleanId"
        return try {
            val cleanName = name.trim().take(100)
            val cleanDesc = description.trim().take(400)
            require(cleanName.length >= 2) { "Category name must be at least 2 characters." }
            require(cleanDesc.length >= 2) { "Category description must be at least 2 characters." }
            val docRef = db.collection("categories").document(cleanId)
            if (categoryId.isNullOrBlank()) {
                docRef.set(
                    mapOf(
                        "name" to cleanName,
                        "description" to cleanDesc,
                        "iconKey" to iconKey.ifBlank { "computer" }.take(40),
                        "sortOrder" to sortOrder.coerceIn(0, 1000),
                        "courseCount" to 0,
                        "status" to status.name,
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "name" to cleanName,
                        "description" to cleanDesc,
                        "iconKey" to iconKey.ifBlank { "computer" }.take(40),
                        "sortOrder" to sortOrder.coerceIn(0, 1000),
                        "status" to status.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(cleanId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCategory(categoryId: String): Result<Unit> {
        val path = "categories/$categoryId"
        return try {
            requireUserId()
            require(categoryId.isNotBlank())
            db.collection("categories").document(categoryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ==================== COURSES ====================

    fun observeCourses(includeDrafts: Boolean): Flow<List<Course>> =
        observeQuery("courses") {
            if (includeDrafts) db.collection("courses")
            else db.collection("courses").whereEqualTo("status", PublishStatus.PUBLISHED.name)
        }

    suspend fun saveCourse(
        courseId: String?,
        categoryId: String,
        categoryName: String,
        title: String,
        shortCode: String,
        description: String,
        duration: String,
        level: CourseLevel,
        language: String,
        feeInr: Int,
        instructorName: String,
        syllabus: List<String>,
        outcomes: List<String>,
        featured: Boolean,
        popular: Boolean,
        status: PublishStatus
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanId = courseId?.takeIf { it.isNotBlank() } ?: "crs_${UUID.randomUUID().toString().take(8)}"
        val path = "courses/$cleanId"
        return try {
            val cleanTitle = title.trim().take(140)
            val cleanCode = shortCode.trim().uppercase().take(24)
            val cleanDesc = description.trim().take(2000)
            require(cleanTitle.length >= 2) { "Course title must be at least 2 characters." }
            require(cleanCode.length >= 2) { "Course code must be at least 2 characters." }
            require(cleanDesc.length >= 10) { "Description must be at least 10 characters." }
            require(categoryId.isNotBlank()) { "Please select a category." }

            val cleanSyllabus = syllabus.map { it.trim() }.filter { it.isNotEmpty() }.take(30)
            val cleanOutcomes = outcomes.map { it.trim() }.filter { it.isNotEmpty() }.take(20)
            val docRef = db.collection("courses").document(cleanId)

            if (courseId.isNullOrBlank()) {
                docRef.set(
                    mapOf(
                        "categoryId" to categoryId,
                        "categoryName" to categoryName.trim().take(100),
                        "title" to cleanTitle,
                        "shortCode" to cleanCode,
                        "description" to cleanDesc,
                        "duration" to duration.trim().ifBlank { "8 Weeks" }.take(60),
                        "level" to level.name,
                        "language" to language.trim().ifBlank { "English & Hindi" }.take(60),
                        "feeInr" to feeInr.coerceIn(0, 500000),
                        "instructorId" to uid,
                        "instructorName" to instructorName.trim().ifBlank { "AIET Faculty" }.take(120),
                        "thumbnailKey" to categoryId.take(60),
                        "syllabus" to cleanSyllabus,
                        "outcomes" to cleanOutcomes,
                        "featured" to featured,
                        "popular" to popular,
                        "enrolledCount" to 0,
                        "status" to status.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "categoryId" to categoryId,
                        "categoryName" to categoryName.trim().take(100),
                        "title" to cleanTitle,
                        "shortCode" to cleanCode,
                        "description" to cleanDesc,
                        "duration" to duration.trim().ifBlank { "8 Weeks" }.take(60),
                        "level" to level.name,
                        "language" to language.trim().ifBlank { "English & Hindi" }.take(60),
                        "feeInr" to feeInr.coerceIn(0, 500000),
                        "instructorName" to instructorName.trim().ifBlank { "AIET Faculty" }.take(120),
                        "syllabus" to cleanSyllabus,
                        "outcomes" to cleanOutcomes,
                        "featured" to featured,
                        "popular" to popular,
                        "status" to status.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(cleanId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCourse(courseId: String): Result<Unit> {
        val path = "courses/$courseId"
        return try {
            requireUserId()
            db.collection("courses").document(courseId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ==================== LESSONS ====================

    fun observeLessons(includeDrafts: Boolean): Flow<List<Lesson>> =
        observeQuery("lessons") {
            if (includeDrafts) db.collection("lessons")
            else db.collection("lessons").whereEqualTo("status", PublishStatus.PUBLISHED.name)
        }

    suspend fun addLesson(
        courseId: String,
        courseTitle: String,
        title: String,
        summary: String,
        videoUrl: String,
        durationMinutes: Int,
        orderIndex: Int,
        materialTitle: String?,
        materialUrl: String?,
        downloadable: Boolean
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docId = "les_${UUID.randomUUID().toString().take(8)}"
        val path = "lessons/$docId"
        return try {
            require(title.trim().length >= 2) { "Lesson title must be at least 2 characters." }
            require(summary.trim().length >= 2) { "Lesson summary is required." }
            val payload = mapOf(
                "courseId" to courseId,
                "courseTitle" to courseTitle.trim().take(140),
                "title" to title.trim().take(160),
                "summary" to summary.trim().take(3000),
                "videoUrl" to videoUrl.trim().take(600),
                "durationMinutes" to durationMinutes.coerceIn(1, 600),
                "orderIndex" to orderIndex.coerceIn(0, 500),
                "materialTitle" to materialTitle?.trim()?.takeIf { it.isNotEmpty() }?.take(160),
                "materialUrl" to materialUrl?.trim()?.takeIf { it.isNotEmpty() }?.take(600),
                "downloadable" to downloadable,
                "instructorId" to uid,
                "status" to PublishStatus.PUBLISHED.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("lessons").document(docId).set(payload).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // ==================== STUDY MATERIALS ====================

    fun observeMaterials(includeDrafts: Boolean): Flow<List<StudyMaterial>> =
        observeQuery("materials") {
            if (includeDrafts) db.collection("materials")
            else db.collection("materials").whereEqualTo("status", PublishStatus.PUBLISHED.name)
        }

    suspend fun addMaterial(
        courseId: String,
        courseTitle: String,
        title: String,
        materialType: MaterialType,
        description: String,
        fileUrl: String,
        contentPreview: String,
        downloadable: Boolean
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docId = "mat_${UUID.randomUUID().toString().take(8)}"
        val path = "materials/$docId"
        return try {
            require(title.trim().length >= 2) { "Material title must be at least 2 characters." }
            require(description.trim().length >= 2) { "Description is required." }
            db.collection("materials").document(docId).set(
                mapOf(
                    "courseId" to courseId,
                    "courseTitle" to courseTitle.trim().take(140),
                    "title" to title.trim().take(160),
                    "materialType" to materialType.name,
                    "description" to description.trim().take(1000),
                    "fileUrl" to fileUrl.trim().take(600),
                    "contentPreview" to contentPreview.trim().take(8000),
                    "downloadable" to downloadable,
                    "instructorId" to uid,
                    "status" to PublishStatus.PUBLISHED.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // ==================== ASSIGNMENTS & SUBMISSIONS ====================

    fun observeAssignments(includeDrafts: Boolean): Flow<List<Assignment>> =
        observeQuery("assignments") {
            if (includeDrafts) db.collection("assignments")
            else db.collection("assignments").whereEqualTo("status", PublishStatus.PUBLISHED.name)
        }

    suspend fun addAssignment(
        courseId: String,
        courseTitle: String,
        title: String,
        instructions: String,
        dueDateLabel: String,
        maxMarks: Int
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docId = "asgn_${UUID.randomUUID().toString().take(8)}"
        val path = "assignments/$docId"
        return try {
            require(title.trim().length >= 2) { "Assignment title is required." }
            require(instructions.trim().length >= 5) { "Instructions must be at least 5 characters." }
            db.collection("assignments").document(docId).set(
                mapOf(
                    "courseId" to courseId,
                    "courseTitle" to courseTitle.trim().take(140),
                    "title" to title.trim().take(160),
                    "instructions" to instructions.trim().take(4000),
                    "dueDateLabel" to dueDateLabel.trim().ifBlank { "30 Dec 2026" }.take(60),
                    "maxMarks" to maxMarks.coerceIn(1, 1000),
                    "instructorId" to uid,
                    "status" to PublishStatus.PUBLISHED.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeSubmissions(isStaff: Boolean): Flow<List<AssignmentSubmission>> =
        observeQuery("submissions") { uid ->
            if (isStaff) db.collection("submissions")
            else db.collection("submissions").whereEqualTo("userId", uid)
        }

    suspend fun submitAssignment(
        assignment: Assignment,
        studentName: String,
        answerText: String,
        attachmentName: String?,
        attachmentUri: String?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docId = "sub_${uid.take(10)}_${assignment.id.take(16)}"
        val path = "submissions/$docId"
        return try {
            val cleanAnswer = answerText.trim().take(8000)
            require(cleanAnswer.length >= 2) { "Please enter your solution or response." }
            val docRef = db.collection("submissions").document(docId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "answerText" to cleanAnswer,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!attachmentName.isNullOrBlank()) updates["attachmentName"] = attachmentName.trim().take(200)
                if (!attachmentUri.isNullOrBlank()) updates["attachmentUri"] = attachmentUri.trim().take(600)
                docRef.update(updates).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "studentName" to studentName.trim().ifBlank { "Student" }.take(120),
                    "assignmentId" to assignment.id,
                    "assignmentTitle" to assignment.title.take(160),
                    "courseId" to assignment.courseId,
                    "answerText" to cleanAnswer,
                    "attachmentName" to attachmentName?.trim()?.takeIf { it.isNotEmpty() }?.take(200),
                    "attachmentUri" to attachmentUri?.trim()?.takeIf { it.isNotEmpty() }?.take(600),
                    "status" to "SUBMITTED",
                    "score" to 0,
                    "submittedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun gradeSubmission(
        submissionId: String,
        score: Int,
        feedback: String
    ): Result<Unit> {
        val path = "submissions/$submissionId"
        return try {
            requireUserId()
            db.collection("submissions").document(submissionId).update(
                mapOf(
                    "status" to "GRADED",
                    "score" to score.coerceIn(0, 1000),
                    "teacherFeedback" to feedback.trim().take(2000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ==================== EXAM QUESTIONS & RESULTS ====================

    fun observeExamQuestions(includeDrafts: Boolean): Flow<List<ExamQuestion>> =
        observeQuery("exam_questions") {
            if (includeDrafts) db.collection("exam_questions")
            else db.collection("exam_questions").whereEqualTo("status", PublishStatus.PUBLISHED.name)
        }

    suspend fun addExamQuestion(
        courseId: String,
        questionText: String,
        options: List<String>,
        correctIndex: Int,
        explanation: String,
        marks: Int = 1
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docId = "q_${UUID.randomUUID().toString().take(8)}"
        val path = "exam_questions/$docId"
        return try {
            val cleanOpts = options.map { it.trim() }.filter { it.isNotEmpty() }.take(6)
            require(questionText.trim().length >= 5) { "Question text must be at least 5 characters." }
            require(cleanOpts.size >= 2) { "Provide at least 2 answer choices." }
            val safeIdx = correctIndex.coerceIn(0, cleanOpts.lastIndex)
            db.collection("exam_questions").document(docId).set(
                mapOf(
                    "courseId" to courseId,
                    "questionText" to questionText.trim().take(1000),
                    "options" to cleanOpts,
                    "correctIndex" to safeIdx,
                    "explanation" to explanation.trim().ifBlank { "Correct answer verified by AIET faculty." }.take(1500),
                    "marks" to marks.coerceIn(1, 100),
                    "instructorId" to uid,
                    "status" to PublishStatus.PUBLISHED.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeExamResults(isStaff: Boolean): Flow<List<ExamResult>> =
        observeQuery("exam_results") { uid ->
            if (isStaff) db.collection("exam_results")
            else db.collection("exam_results").whereEqualTo("userId", uid)
        }

    suspend fun recordExamResult(
        course: Course,
        studentName: String,
        totalQuestions: Int,
        correctAnswers: Int,
        durationSeconds: Int
    ): Result<ExamResult> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docId = "res_${UUID.randomUUID().toString().take(10)}"
        val path = "exam_results/$docId"
        return try {
            val safeTotal = totalQuestions.coerceAtLeast(1)
            val safeCorrect = correctAnswers.coerceIn(0, safeTotal)
            val percent = ((safeCorrect * 100) / safeTotal).coerceIn(0, 100)
            val passed = percent >= 60
            db.collection("exam_results").document(docId).set(
                mapOf(
                    "userId" to uid,
                    "studentName" to studentName.trim().ifBlank { "Student" }.take(120),
                    "courseId" to course.id,
                    "courseTitle" to course.title.take(140),
                    "totalQuestions" to safeTotal,
                    "correctAnswers" to safeCorrect,
                    "scorePercent" to percent,
                    "passed" to passed,
                    "durationSeconds" to durationSeconds.coerceIn(0, 86400),
                    "takenAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(
                ExamResult(
                    id = docId,
                    userId = uid,
                    studentName = studentName,
                    courseId = course.id,
                    courseTitle = course.title,
                    totalQuestions = safeTotal.toLong(),
                    correctAnswers = safeCorrect.toLong(),
                    scorePercent = percent.toLong(),
                    passed = passed,
                    durationSeconds = durationSeconds.toLong()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // ==================== ENROLLMENTS & PAYMENTS ====================

    fun observeEnrollments(isStaff: Boolean): Flow<List<Enrollment>> =
        observeQuery("enrollments") { uid ->
            if (isStaff) db.collection("enrollments")
            else db.collection("enrollments").whereEqualTo("userId", uid)
        }

    fun observePayments(isAdmin: Boolean): Flow<List<PaymentRecord>> =
        observeQuery("payments") { uid ->
            if (isAdmin) db.collection("payments")
            else db.collection("payments").whereEqualTo("userId", uid)
        }

    suspend fun enrollInCourse(
        course: Course,
        studentName: String,
        totalLessons: Int,
        paymentMethod: String
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val enrollId = "enr_${uid.take(10)}_${course.id.take(18)}"
        val paymentId = "pay_${UUID.randomUUID().toString().take(10)}"
        val paymentRef = "AIET_${paymentMethod.take(4)}_${UUID.randomUUID().toString().take(8).uppercase()}"
        val path = "enrollments/$enrollId"
        return try {
            val safeMethod = when (paymentMethod) {
                "RAZORPAY_TEST", "UPI", "CARD", "FREE_SCHOLARSHIP" -> paymentMethod
                else -> if (course.feeInr == 0L) "FREE_SCHOLARSHIP" else "RAZORPAY_TEST"
            }
            val cleanStudent = studentName.trim().ifBlank { "AIET Student" }.take(120)
            val batch = db.batch()
            batch.set(
                db.collection("enrollments").document(enrollId),
                mapOf(
                    "userId" to uid,
                    "studentName" to cleanStudent,
                    "courseId" to course.id,
                    "courseTitle" to course.title.take(140),
                    "categoryName" to course.categoryName.take(100),
                    "completedLessonIds" to emptyList<String>(),
                    "totalLessons" to totalLessons.coerceIn(0, 500),
                    "progressPercent" to 0,
                    "status" to "ACTIVE",
                    "feePaidInr" to course.feeInr.toInt().coerceIn(0, 500000),
                    "paymentRef" to paymentRef,
                    "enrolledAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("payments").document(paymentId),
                mapOf(
                    "userId" to uid,
                    "studentName" to cleanStudent,
                    "courseId" to course.id,
                    "courseTitle" to course.title.take(140),
                    "amountInr" to course.feeInr.toInt().coerceIn(0, 500000),
                    "method" to safeMethod,
                    "status" to "PAID",
                    "referenceId" to paymentRef,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(paymentRef)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleLessonComplete(
        enrollment: Enrollment,
        lessonId: String,
        totalLessonsInCourse: Int
    ): Result<Unit> {
        val path = "enrollments/${enrollment.id}"
        return try {
            requireUserId()
            val updatedList = if (lessonId in enrollment.completedLessonIds) {
                enrollment.completedLessonIds - lessonId
            } else {
                (enrollment.completedLessonIds + lessonId).distinct().take(200)
            }
            val total = totalLessonsInCourse.coerceAtLeast(updatedList.size).coerceAtLeast(1)
            val percent = ((updatedList.size * 100) / total).coerceIn(0, 100)
            val status = if (percent >= 100) "COMPLETED" else "ACTIVE"
            db.collection("enrollments").document(enrollment.id).update(
                mapOf(
                    "completedLessonIds" to updatedList,
                    "totalLessons" to total,
                    "progressPercent" to percent,
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ==================== CERTIFICATES ====================

    fun observeCertificates(isStaff: Boolean): Flow<List<Certificate>> =
        observeQuery("certificates") { uid ->
            if (isStaff) db.collection("certificates")
            else db.collection("certificates").whereEqualTo("userId", uid)
        }

    suspend fun issueCertificate(
        targetUserId: String,
        studentName: String,
        course: Course,
        grade: String,
        prefix: String
    ): Result<Certificate> {
        requireUserId()
        val safePrefix = prefix.replace(Regex("[^A-Za-z0-9\\-]"), "").ifBlank { "AIET-2026" }.take(20)
        val suffix = UUID.randomUUID().toString().replace("-", "").take(6).uppercase()
        val code = "${safePrefix}-${course.shortCode.replace(Regex("[^A-Za-z0-9]"), "").take(6)}-$suffix"
        val path = "certificates/$code"
        return try {
            db.collection("certificates").document(code).set(
                mapOf(
                    "certificateCode" to code,
                    "userId" to targetUserId,
                    "studentName" to studentName.trim().ifBlank { "AIET Graduate" }.take(120),
                    "courseId" to course.id,
                    "courseTitle" to course.title.take(140),
                    "grade" to grade.trim().ifBlank { "Distinction" }.take(40),
                    "issuedBy" to "AIET Academic Council",
                    "verified" to true,
                    "issuedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(
                Certificate(
                    id = code,
                    certificateCode = code,
                    userId = targetUserId,
                    studentName = studentName,
                    courseId = course.id,
                    courseTitle = course.title,
                    grade = grade,
                    issuedBy = "AIET Academic Council",
                    verified = true
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun verifyCertificateByCode(code: String): Result<Certificate?> {
        val clean = code.trim().uppercase()
        val path = "certificates/$clean"
        return try {
            requireUserId()
            require(clean.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) {
                "Certificate ID may only contain letters, digits, hyphens, and underscores."
            }
            val snap = db.collection("certificates").document(clean).get().await()
            val cert = if (snap.exists()) {
                snap.toObject(Certificate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else {
                null
            }
            Result.success(cert)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    // ==================== ANNOUNCEMENTS & MESSAGES ====================

    fun observeAnnouncements(includeDrafts: Boolean): Flow<List<Announcement>> =
        observeQuery("announcements") {
            if (includeDrafts) db.collection("announcements")
            else db.collection("announcements").whereEqualTo("status", PublishStatus.PUBLISHED.name)
        }

    suspend fun publishAnnouncement(
        title: String,
        body: String,
        category: AnnouncementCategory,
        courseId: String?,
        authorName: String
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docId = "ann_${UUID.randomUUID().toString().take(8)}"
        val path = "announcements/$docId"
        return try {
            require(title.trim().length >= 2) { "Title is required." }
            require(body.trim().length >= 2) { "Message body is required." }
            val payload = mapOf(
                "title" to title.trim().take(160),
                "body" to body.trim().take(2000),
                "category" to category.name,
                "courseId" to courseId?.takeIf { it.isNotBlank() }?.take(128),
                "authorId" to uid,
                "authorName" to authorName.trim().ifBlank { "AIET Administration" }.take(120),
                "status" to PublishStatus.PUBLISHED.name,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("announcements").document(docId).set(payload).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeMessages(isStaff: Boolean): Flow<List<CourseMessage>> =
        observeQuery("messages") { uid ->
            if (isStaff) db.collection("messages")
            else db.collection("messages").whereEqualTo("studentId", uid)
        }

    suspend fun sendCourseMessage(
        course: Course,
        studentId: String,
        senderName: String,
        senderRole: UserRole,
        body: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docId = "msg_${UUID.randomUUID().toString().take(10)}"
        val path = "messages/$docId"
        return try {
            val cleanBody = body.trim().take(2000)
            require(cleanBody.isNotEmpty()) { "Message cannot be empty." }
            db.collection("messages").document(docId).set(
                mapOf(
                    "courseId" to course.id,
                    "courseTitle" to course.title.take(140),
                    "studentId" to studentId,
                    "senderId" to uid,
                    "senderName" to senderName.trim().ifBlank { "AIET Member" }.take(120),
                    "senderRole" to senderRole.name,
                    "body" to cleanBody,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // ==================== INSTITUTE SETTINGS ====================

    suspend fun getInstituteSettings(): InstituteSettings {
        val path = "app_settings/default"
        return try {
            requireUserId()
            val snap = db.collection("app_settings").document("default").get().await()
            snap.toObject(InstituteSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: InstituteSettings()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            InstituteSettings()
        }
    }

    suspend fun saveInstituteSettings(settings: InstituteSettings): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "app_settings/default"
        return try {
            db.collection("app_settings").document("default").set(
                mapOf(
                    "instituteName" to settings.instituteName.trim().take(140),
                    "tagline" to settings.tagline.trim().take(200),
                    "supportEmail" to settings.supportEmail.trim().take(200),
                    "supportPhone" to settings.supportPhone.trim().take(40),
                    "certificatePrefix" to settings.certificatePrefix.trim().take(20),
                    "allowNewEnrollments" to settings.allowNewEnrollments,
                    "status" to "ACTIVE",
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ==================== OFFICIAL CURRICULUM SEEDER (ADMIN ONLY) ====================

    suspend fun seedOfficialCurriculum(adminName: String): Result<Int> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val totalWritten = CurriculumSeeder.seedAll(db, uid, adminName)
            Result.success(totalWritten)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "categories/seed")
            Result.failure(e)
        }
    }
}
