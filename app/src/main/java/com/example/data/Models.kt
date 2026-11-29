package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole {
    STUDENT, TEACHER, ADMIN;

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: STUDENT
    }
}

enum class CourseLevel(val label: String) {
    BEGINNER("Beginner"),
    INTERMEDIATE("Intermediate"),
    ADVANCED("Advanced");

    companion object {
        fun fromRaw(raw: String?): CourseLevel =
            entries.firstOrNull { it.name == raw } ?: BEGINNER
    }
}

enum class PublishStatus {
    PUBLISHED, DRAFT;

    companion object {
        fun fromRaw(raw: String?): PublishStatus =
            entries.firstOrNull { it.name == raw } ?: PUBLISHED
    }
}

enum class MaterialType(val label: String) {
    PDF("PDF Guide"),
    NOTES("Lecture Notes"),
    PRACTICAL("Practical Lab"),
    CHEATSHEET("Cheat Sheet");

    companion object {
        fun fromRaw(raw: String?): MaterialType =
            entries.firstOrNull { it.name == raw } ?: NOTES
    }
}

enum class AnnouncementCategory(val label: String) {
    ANNOUNCEMENT("Announcement"),
    COURSE_UPDATE("Course Update"),
    EXAM("Examination"),
    ASSIGNMENT("Assignment"),
    NEW_LECTURE("New Lecture");

    companion object {
        fun fromRaw(raw: String?): AnnouncementCategory =
            entries.firstOrNull { it.name == raw } ?: ANNOUNCEMENT
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val phone: String? = null,
    val photoUrl: String? = null,
    val role: String = UserRole.STUDENT.name,
    val bio: String? = null,
    val language: String = "en",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun roleEnum(): UserRole = UserRole.fromRaw(role)
}

@Keep
@IgnoreExtraProperties
data class CourseCategory(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val iconKey: String = "computer",
    val sortOrder: Long = 0L,
    val courseCount: Long = 0L,
    val status: String = PublishStatus.PUBLISHED.name,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Course(
    @DocumentId val id: String = "",
    val categoryId: String = "",
    val categoryName: String = "",
    val title: String = "",
    val shortCode: String = "",
    val description: String = "",
    val duration: String = "",
    val level: String = CourseLevel.BEGINNER.name,
    val language: String = "English & Hindi",
    val feeInr: Long = 0L,
    val instructorId: String = "",
    val instructorName: String = "",
    val thumbnailKey: String = "computer",
    val syllabus: List<String> = emptyList(),
    val outcomes: List<String> = emptyList(),
    val featured: Boolean = false,
    val popular: Boolean = false,
    val enrolledCount: Long = 0L,
    val status: String = PublishStatus.PUBLISHED.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun levelEnum(): CourseLevel = CourseLevel.fromRaw(level)
}

@Keep
@IgnoreExtraProperties
data class Lesson(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val courseTitle: String = "",
    val title: String = "",
    val summary: String = "",
    val videoUrl: String = "",
    val durationMinutes: Long = 15L,
    val orderIndex: Long = 1L,
    val materialTitle: String? = null,
    val materialUrl: String? = null,
    val downloadable: Boolean = true,
    val instructorId: String = "",
    val status: String = PublishStatus.PUBLISHED.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyMaterial(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val courseTitle: String = "",
    val title: String = "",
    val materialType: String = MaterialType.PDF.name,
    val description: String = "",
    val fileUrl: String = "",
    val contentPreview: String = "",
    val downloadable: Boolean = true,
    val instructorId: String = "",
    val status: String = PublishStatus.PUBLISHED.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun typeEnum(): MaterialType = MaterialType.fromRaw(materialType)
}

@Keep
@IgnoreExtraProperties
data class Assignment(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val courseTitle: String = "",
    val title: String = "",
    val instructions: String = "",
    val dueDateLabel: String = "",
    val maxMarks: Long = 100L,
    val instructorId: String = "",
    val status: String = PublishStatus.PUBLISHED.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AssignmentSubmission(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentName: String = "",
    val assignmentId: String = "",
    val assignmentTitle: String = "",
    val courseId: String = "",
    val answerText: String = "",
    val attachmentName: String? = null,
    val attachmentUri: String? = null,
    val status: String = "SUBMITTED",
    val score: Long = 0L,
    val teacherFeedback: String? = null,
    @ServerTimestamp val submittedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExamQuestion(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val questionText: String = "",
    val options: List<String> = emptyList(),
    val correctIndex: Long = 0L,
    val explanation: String = "",
    val marks: Long = 1L,
    val instructorId: String = "",
    val status: String = PublishStatus.PUBLISHED.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExamResult(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentName: String = "",
    val courseId: String = "",
    val courseTitle: String = "",
    val totalQuestions: Long = 0L,
    val correctAnswers: Long = 0L,
    val scorePercent: Long = 0L,
    val passed: Boolean = false,
    val durationSeconds: Long = 0L,
    @ServerTimestamp val takenAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Enrollment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentName: String = "",
    val courseId: String = "",
    val courseTitle: String = "",
    val categoryName: String = "",
    val completedLessonIds: List<String> = emptyList(),
    val totalLessons: Long = 0L,
    val progressPercent: Long = 0L,
    val status: String = "ACTIVE",
    val feePaidInr: Long = 0L,
    val paymentRef: String = "",
    @ServerTimestamp val enrolledAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Certificate(
    @DocumentId val id: String = "",
    val certificateCode: String = "",
    val userId: String = "",
    val studentName: String = "",
    val courseId: String = "",
    val courseTitle: String = "",
    val grade: String = "Distinction",
    val issuedBy: String = "AIET Academic Council",
    val verified: Boolean = true,
    @ServerTimestamp val issuedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentName: String = "",
    val courseId: String = "",
    val courseTitle: String = "",
    val amountInr: Long = 0L,
    val method: String = "RAZORPAY_TEST",
    val status: String = "PAID",
    val referenceId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = AnnouncementCategory.ANNOUNCEMENT.name,
    val courseId: String? = null,
    val authorId: String = "",
    val authorName: String = "",
    val status: String = PublishStatus.PUBLISHED.name,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun categoryEnum(): AnnouncementCategory = AnnouncementCategory.fromRaw(category)
}

@Keep
@IgnoreExtraProperties
data class CourseMessage(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val courseTitle: String = "",
    val studentId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderRole: String = UserRole.STUDENT.name,
    val body: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InstituteSettings(
    @DocumentId val id: String = "",
    val instituteName: String = "AIET – Advanced Institute of Education & Technology",
    val tagline: String = "Learn. Practice. Build. Succeed.",
    val supportEmail: String = "support@aiet-institute.edu",
    val supportPhone: String = "+91 98765 43210",
    val certificatePrefix: String = "AIET-2026",
    val allowNewEnrollments: Boolean = true,
    val status: String = "ACTIVE",
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)
