package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.unwrapFirestoreError
import com.example.data.AietRepository
import com.example.data.Announcement
import com.example.data.AnnouncementCategory
import com.example.data.Assignment
import com.example.data.AssignmentSubmission
import com.example.data.Certificate
import com.example.data.Course
import com.example.data.CourseCategory
import com.example.data.CourseLevel
import com.example.data.CourseMessage
import com.example.data.Enrollment
import com.example.data.ExamQuestion
import com.example.data.ExamResult
import com.example.data.InstituteSettings
import com.example.data.Lesson
import com.example.data.MaterialType
import com.example.data.PaymentRecord
import com.example.data.PublishStatus
import com.example.data.StudyMaterial
import com.example.data.UserProfile
import com.example.data.UserRole
import com.google.firebase.Timestamp
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface CertVerifyState {
    data object Idle : CertVerifyState
    data object Loading : CertVerifyState
    data class Found(val certificate: Certificate) : CertVerifyState
    data class NotFound(val query: String) : CertVerifyState
    data class Error(val message: String) : CertVerifyState
}

@OptIn(ExperimentalCoroutinesApi::class)
class AietViewModel(
    private val repository: AietRepository,
    val currentUserId: String
) : ViewModel() {

    private companion object {
        const val TAG = "AietVM"
        const val STOP_TIMEOUT_MS = 5000L
    }

    private val _resolvedRole = MutableStateFlow<UserRole?>(null)
    val resolvedRole: StateFlow<UserRole?> = _resolvedRole.asStateFlow()

    private val _activeWorkspace = MutableStateFlow(UserRole.STUDENT)
    val activeWorkspace: StateFlow<UserRole> = _activeWorkspace.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _errorBanner = MutableStateFlow<String?>(null)
    val errorBanner: StateFlow<String?> = _errorBanner.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _instituteSettings = MutableStateFlow(InstituteSettings())
    val instituteSettings: StateFlow<InstituteSettings> = _instituteSettings.asStateFlow()

    private val _certVerifyState = MutableStateFlow<CertVerifyState>(CertVerifyState.Idle)
    val certVerifyState: StateFlow<CertVerifyState> = _certVerifyState.asStateFlow()

    private fun <T> Flow<List<T>>.toSafeStateFlow(
        label: String,
        sortTransform: (List<T>) -> List<T> = { it }
    ): StateFlow<List<T>> = this
        .map { sortTransform(it) }
        .catch { error ->
            val rootError = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing $label", rootError)
            _errorBanner.value = rootError.localizedMessage ?: "Failed to sync $label"
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    val userProfile: StateFlow<UserProfile?> = _resolvedRole
        .flatMapLatest { role ->
            if (role == null) flowOf(null)
            else repository.observeCurrentUserProfile(currentUserId)
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    Log.w(TAG, "Error observing profile", root)
                    emit(null)
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val categories: StateFlow<List<CourseCategory>> = _resolvedRole
        .flatMapLatest { role ->
            if (role == null) flowOf(emptyList())
            else repository.observeCategories(includeDrafts = role != UserRole.STUDENT)
        }
        .toSafeStateFlow("categories") { list -> list.sortedBy { it.sortOrder } }

    val courses: StateFlow<List<Course>> = _resolvedRole
        .flatMapLatest { role ->
            if (role == null) flowOf(emptyList())
            else repository.observeCourses(includeDrafts = role != UserRole.STUDENT)
        }
        .toSafeStateFlow("courses") { list ->
            list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    val lessons: StateFlow<List<Lesson>> = _resolvedRole
        .flatMapLatest { role ->
            if (role == null) flowOf(emptyList())
            else repository.observeLessons(includeDrafts = role != UserRole.STUDENT)
        }
        .toSafeStateFlow("lessons") { list -> list.sortedBy { it.orderIndex } }

    val materials: StateFlow<List<StudyMaterial>> = _resolvedRole
        .flatMapLatest { role ->
            if (role == null) flowOf(emptyList())
            else repository.observeMaterials(includeDrafts = role != UserRole.STUDENT)
        }
        .toSafeStateFlow("materials") { list ->
            list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    val assignments: StateFlow<List<Assignment>> = _resolvedRole
        .flatMapLatest { role ->
            if (role == null) flowOf(emptyList())
            else repository.observeAssignments(includeDrafts = role != UserRole.STUDENT)
        }
        .toSafeStateFlow("assignments") { list ->
            list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    val submissions: StateFlow<List<AssignmentSubmission>> = _resolvedRole
        .flatMapLatest { role ->
            if (role == null) flowOf(emptyList())
            else repository.observeSubmissions(isStaff = role != UserRole.STUDENT)
        }
        .toSafeStateFlow("submissions") { list ->
            list.sortedByDescending { it.submittedAt ?: Timestamp(0, 0) }
        }

    val examQuestions: StateFlow<List<ExamQuestion>> = _resolvedRole
        .flatMapLatest { role ->
            if (role == null) flowOf(emptyList())
            else repository.observeExamQuestions(includeDrafts = role != UserRole.STUDENT)
        }
        .toSafeStateFlow("exam questions")

    val examResults: StateFlow<List<ExamResult>> = _resolvedRole
        .flatMapLatest { role ->
            if (role == null) flowOf(emptyList())
            else repository.observeExamResults(isStaff = role != UserRole.STUDENT)
        }
        .toSafeStateFlow("exam results") { list ->
            list.sortedByDescending { it.takenAt ?: Timestamp(0, 0) }
        }

    val enrollments: StateFlow<List<Enrollment>> = _resolvedRole
        .flatMapLatest { role ->
            if (role == null) flowOf(emptyList())
            else repository.observeEnrollments(isStaff = role != UserRole.STUDENT)
        }
        .toSafeStateFlow("enrollments") { list ->
            list.sortedByDescending { it.updatedAt ?: it.enrolledAt ?: Timestamp(0, 0) }
        }

    val certificates: StateFlow<List<Certificate>> = _resolvedRole
        .flatMapLatest { role ->
            if (role == null) flowOf(emptyList())
            else repository.observeCertificates(isStaff = role != UserRole.STUDENT)
        }
        .toSafeStateFlow("certificates") { list ->
            list.sortedByDescending { it.issuedAt ?: Timestamp(0, 0) }
        }

    val payments: StateFlow<List<PaymentRecord>> = _resolvedRole
        .flatMapLatest { role ->
            if (role == null) flowOf(emptyList())
            else repository.observePayments(isAdmin = role == UserRole.ADMIN)
        }
        .toSafeStateFlow("payments") { list ->
            list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    val announcements: StateFlow<List<Announcement>> = _resolvedRole
        .flatMapLatest { role ->
            if (role == null) flowOf(emptyList())
            else repository.observeAnnouncements(includeDrafts = role != UserRole.STUDENT)
        }
        .toSafeStateFlow("announcements") { list ->
            list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    val messages: StateFlow<List<CourseMessage>> = _resolvedRole
        .flatMapLatest { role ->
            if (role == null) flowOf(emptyList())
            else repository.observeMessages(isStaff = role != UserRole.STUDENT)
        }
        .toSafeStateFlow("messages") { list ->
            list.sortedBy { it.createdAt ?: Timestamp(0, 0) }
        }

    val allUsers: StateFlow<List<UserProfile>> = _resolvedRole
        .flatMapLatest { role ->
            if (role == UserRole.ADMIN) repository.observeAllUsersForAdmin()
            else flowOf(emptyList())
        }
        .toSafeStateFlow("users") { list -> list.sortedBy { it.displayName.lowercase() } }

    init {
        bootstrapSession()
    }

    private fun bootstrapSession() {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.ensureUserProfile()
            result.onSuccess { profile ->
                val role = profile.roleEnum()
                _resolvedRole.value = role
                _activeWorkspace.value = UserRole.STUDENT
                _instituteSettings.value = repository.getInstituteSettings()
            }.onFailure { err ->
                _errorBanner.value = err.localizedMessage ?: "Failed to load user session."
                _resolvedRole.value = UserRole.STUDENT
            }
            _isBusy.value = false
        }
    }

    fun switchWorkspace(target: UserRole) {
        val allowed = _resolvedRole.value ?: UserRole.STUDENT
        val permitted = when (allowed) {
            UserRole.ADMIN -> true
            UserRole.TEACHER -> target != UserRole.ADMIN
            UserRole.STUDENT -> target == UserRole.STUDENT
        }
        if (permitted) {
            _activeWorkspace.value = target
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun clearErrorBanner() {
        _errorBanner.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    private fun currentDisplayName(): String =
        userProfile.value?.displayName?.takeIf { it.isNotBlank() } ?: "AIET Learner"

    // ==================== STUDENT ACTIONS ====================

    fun updateProfile(name: String, phone: String?, bio: String?, language: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateOwnProfile(name, phone, bio, language)
                .onSuccess { _snackbarMessage.value = "Profile saved successfully." }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to update profile." }
            _isBusy.value = false
        }
    }

    fun enrollInCourse(course: Course, paymentMethod: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val lessonCount = lessons.value.count { it.courseId == course.id }
            repository.enrollInCourse(course, currentDisplayName(), lessonCount, paymentMethod)
                .onSuccess { ref ->
                    _snackbarMessage.value = "Enrolled in ${course.shortCode}! Ref: $ref"
                    onSuccess()
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Enrollment failed." }
            _isBusy.value = false
        }
    }

    fun toggleLessonCompletion(enrollment: Enrollment, lessonId: String) {
        viewModelScope.launch {
            val total = lessons.value.count { it.courseId == enrollment.courseId }.coerceAtLeast(1)
            repository.toggleLessonComplete(enrollment, lessonId, total)
                .onSuccess { _snackbarMessage.value = "Learning progress synced." }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Could not update progress." }
        }
    }

    fun submitAssignment(
        assignment: Assignment,
        answerText: String,
        attachmentName: String?,
        attachmentUri: String?,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.submitAssignment(assignment, currentDisplayName(), answerText, attachmentName, attachmentUri)
                .onSuccess {
                    _snackbarMessage.value = "Assignment submitted for review."
                    onDone()
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Submission failed." }
            _isBusy.value = false
        }
    }

    fun recordExamAttempt(
        course: Course,
        totalQuestions: Int,
        correctAnswers: Int,
        durationSeconds: Int,
        onRecorded: (ExamResult) -> Unit
    ) {
        viewModelScope.launch {
            repository.recordExamResult(course, currentDisplayName(), totalQuestions, correctAnswers, durationSeconds)
                .onSuccess { res ->
                    _snackbarMessage.value = if (res.passed) {
                        "Passed ${course.shortCode} with ${res.scorePercent}%!"
                    } else {
                        "Exam recorded (${res.scorePercent}%). Review explanations and retry."
                    }
                    onRecorded(res)
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Could not save exam result." }
        }
    }

    fun claimCertificate(course: Course, grade: String = "Distinction") {
        viewModelScope.launch {
            _isBusy.value = true
            val existing = certificates.value.firstOrNull {
                it.userId == currentUserId && it.courseId == course.id
            }
            if (existing != null) {
                _snackbarMessage.value = "Certificate already issued: ${existing.certificateCode}"
                _isBusy.value = false
                return@launch
            }
            repository.issueCertificate(
                targetUserId = currentUserId,
                studentName = currentDisplayName(),
                course = course,
                grade = grade,
                prefix = _instituteSettings.value.certificatePrefix
            ).onSuccess { cert ->
                _snackbarMessage.value = "Certificate issued: ${cert.certificateCode}"
            }.onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "Could not issue certificate."
            }
            _isBusy.value = false
        }
    }

    fun verifyCertificate(code: String) {
        if (code.isBlank()) {
            _certVerifyState.value = CertVerifyState.Error("Enter a Certificate ID (e.g., AIET-2026-...).")
            return
        }
        viewModelScope.launch {
            _certVerifyState.value = CertVerifyState.Loading
            repository.verifyCertificateByCode(code)
                .onSuccess { cert ->
                    _certVerifyState.value = if (cert != null) {
                        CertVerifyState.Found(cert)
                    } else {
                        CertVerifyState.NotFound(code.trim().uppercase())
                    }
                }
                .onFailure { err ->
                    _certVerifyState.value = CertVerifyState.Error(err.localizedMessage ?: "Verification failed.")
                }
        }
    }

    fun sendMessage(course: Course, studentId: String, body: String, onSent: () -> Unit = {}) {
        viewModelScope.launch {
            val role = _resolvedRole.value ?: UserRole.STUDENT
            repository.sendCourseMessage(course, studentId, currentDisplayName(), role, body)
                .onSuccess { onSent() }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to send message." }
        }
    }

    // ==================== ADMIN & TEACHER ACTIONS ====================

    fun seedOfficialCurriculum() {
        viewModelScope.launch {
            _isBusy.value = true
            repository.seedOfficialCurriculum(currentDisplayName())
                .onSuccess { count ->
                    _snackbarMessage.value = "Initialized official AIET catalog ($count records synced to cloud)."
                    _instituteSettings.value = repository.getInstituteSettings()
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Catalog initialization failed." }
            _isBusy.value = false
        }
    }

    fun saveCategory(
        categoryId: String?,
        name: String,
        description: String,
        iconKey: String,
        sortOrder: Int,
        status: PublishStatus,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.saveCategory(categoryId, name, description, iconKey, sortOrder, status)
                .onSuccess {
                    _snackbarMessage.value = "Category saved."
                    onDone()
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to save category." }
            _isBusy.value = false
        }
    }

    fun deleteCategory(categoryId: String) {
        viewModelScope.launch {
            repository.deleteCategory(categoryId)
                .onSuccess { _snackbarMessage.value = "Category removed." }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to delete category." }
        }
    }

    fun saveCourse(
        courseId: String?,
        category: CourseCategory,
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
        status: PublishStatus,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.saveCourse(
                courseId = courseId,
                categoryId = category.id,
                categoryName = category.name,
                title = title,
                shortCode = shortCode,
                description = description,
                duration = duration,
                level = level,
                language = language,
                feeInr = feeInr,
                instructorName = instructorName,
                syllabus = syllabus,
                outcomes = outcomes,
                featured = featured,
                popular = popular,
                status = status
            ).onSuccess {
                _snackbarMessage.value = "Course saved to catalog."
                onDone()
            }.onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "Failed to save course."
            }
            _isBusy.value = false
        }
    }

    fun deleteCourse(courseId: String) {
        viewModelScope.launch {
            repository.deleteCourse(courseId)
                .onSuccess { _snackbarMessage.value = "Course deleted." }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to delete course." }
        }
    }

    fun addLesson(
        course: Course,
        title: String,
        summary: String,
        videoUrl: String,
        durationMinutes: Int,
        orderIndex: Int,
        materialTitle: String?,
        materialUrl: String?,
        downloadable: Boolean,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.addLesson(
                course.id, course.title, title, summary, videoUrl,
                durationMinutes, orderIndex, materialTitle, materialUrl, downloadable
            ).onSuccess {
                _snackbarMessage.value = "Video lecture added."
                onDone()
            }.onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "Failed to add lesson."
            }
            _isBusy.value = false
        }
    }

    fun addMaterial(
        course: Course,
        title: String,
        type: MaterialType,
        description: String,
        fileUrl: String,
        contentPreview: String,
        downloadable: Boolean,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.addMaterial(
                course.id, course.title, title, type, description, fileUrl, contentPreview, downloadable
            ).onSuccess {
                _snackbarMessage.value = "Study material published."
                onDone()
            }.onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "Failed to publish material."
            }
            _isBusy.value = false
        }
    }

    fun addAssignment(
        course: Course,
        title: String,
        instructions: String,
        dueDateLabel: String,
        maxMarks: Int,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.addAssignment(course.id, course.title, title, instructions, dueDateLabel, maxMarks)
                .onSuccess {
                    _snackbarMessage.value = "Assignment created."
                    onDone()
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to create assignment." }
            _isBusy.value = false
        }
    }

    fun gradeSubmission(submissionId: String, score: Int, feedback: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.gradeSubmission(submissionId, score, feedback)
                .onSuccess {
                    _snackbarMessage.value = "Submission graded & feedback sent."
                    onDone()
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to grade submission." }
            _isBusy.value = false
        }
    }

    fun addExamQuestion(
        courseId: String,
        questionText: String,
        options: List<String>,
        correctIndex: Int,
        explanation: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.addExamQuestion(courseId, questionText, options, correctIndex, explanation)
                .onSuccess {
                    _snackbarMessage.value = "Exam question added."
                    onDone()
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to add question." }
            _isBusy.value = false
        }
    }

    fun publishAnnouncement(
        title: String,
        body: String,
        category: AnnouncementCategory,
        courseId: String?,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.publishAnnouncement(title, body, category, courseId, currentDisplayName())
                .onSuccess {
                    _snackbarMessage.value = "Announcement published."
                    onDone()
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to publish announcement." }
            _isBusy.value = false
        }
    }

    fun assignRole(targetUser: UserProfile, newRole: UserRole) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.assignUserRole(targetUser, newRole)
                .onSuccess { _snackbarMessage.value = "Updated ${targetUser.displayName} to ${newRole.name}." }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Role update failed." }
            _isBusy.value = false
        }
    }

    fun issueCertificateAdmin(targetUserId: String, studentName: String, course: Course, grade: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.issueCertificate(
                targetUserId = targetUserId,
                studentName = studentName,
                course = course,
                grade = grade,
                prefix = _instituteSettings.value.certificatePrefix
            ).onSuccess { cert ->
                _snackbarMessage.value = "Issued certificate ${cert.certificateCode}"
            }.onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "Certificate issuance failed."
            }
            _isBusy.value = false
        }
    }

    fun saveInstituteSettings(settings: InstituteSettings) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.saveInstituteSettings(settings)
                .onSuccess {
                    _instituteSettings.value = settings
                    _snackbarMessage.value = "Institute settings updated."
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to save settings." }
            _isBusy.value = false
        }
    }
}
