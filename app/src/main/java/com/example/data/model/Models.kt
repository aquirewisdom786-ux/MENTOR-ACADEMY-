package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole {
    STUDENT, TEACHER, PARENT, ADMIN;

    companion object {
        fun safeValueOf(raw: String?): UserRole =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: STUDENT
    }
}

enum class AdmissionStatus {
    PENDING, APPROVED, REJECTED;

    companion object {
        fun safeValueOf(raw: String?): AdmissionStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class EnrollmentStatus {
    ACTIVE, COMPLETED, DROPPED;

    companion object {
        fun safeValueOf(raw: String?): EnrollmentStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ACTIVE
    }
}

enum class ResourceType {
    PDF, WORKSHEET, ASSIGNMENT, PRESENTATION, READING, VIDEO, EXERCISE, LINK;

    companion object {
        fun safeValueOf(raw: String?): ResourceType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: LINK
    }
}

enum class SubmissionStatus {
    SUBMITTED, GRADED;

    companion object {
        fun safeValueOf(raw: String?): SubmissionStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SUBMITTED
    }
}

enum class QuestionType {
    MCQ, TRUE_FALSE;

    companion object {
        fun safeValueOf(raw: String?): QuestionType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MCQ
    }
}

enum class NotificationCategory {
    ASSIGNMENT, LESSON, QUIZ, FEEDBACK, ANNOUNCEMENT, ADMISSION,
    ATTENDANCE, FEE, EXAM, HOMEWORK, RESULT, TIMETABLE, GENERAL;

    companion object {
        fun safeValueOf(raw: String?): NotificationCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ANNOUNCEMENT
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val role: String = "STUDENT",
    val active: Boolean = true,
    val phone: String = "",
    val educationLevel: String = "",
    val guardianContact: String = "",
    val address: String = "",
    val photoUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedRole: UserRole get() = UserRole.safeValueOf(role)
}

@Keep
@IgnoreExtraProperties
data class Course(
    @DocumentId val id: String = "",
    val title: String = "",
    val code: String = "",
    val category: String = "",
    val summary: String = "",
    val description: String = "",
    val topics: List<String> = emptyList(),
    val level: String = "",
    val durationLabel: String = "",
    val published: Boolean = true,
    val teacherId: String = "",
    val teacherName: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CourseEnrollment(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val studentEmail: String = "",
    val courseId: String = "",
    val courseTitle: String = "",
    val teacherId: String = "",
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: EnrollmentStatus get() = EnrollmentStatus.safeValueOf(status)
}

@Keep
@IgnoreExtraProperties
data class TeacherRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val assignedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TeacherCourse(
    @DocumentId val id: String = "",
    val teacherId: String = "",
    val teacherName: String = "",
    val courseId: String = "",
    val courseTitle: String = "",
    val assignedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Lesson(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val teacherId: String = "",
    val title: String = "",
    val topic: String = "",
    val description: String = "",
    val content: String = "",
    val videoUrl: String = "",
    val orderIndex: Long = 0L,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LessonResource(
    @DocumentId val id: String = "",
    val lessonId: String = "",
    val courseId: String = "",
    val teacherId: String = "",
    val title: String = "",
    val resourceType: String = "PDF",
    val url: String = "",
    val notes: String = "",
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedType: ResourceType get() = ResourceType.safeValueOf(resourceType)
}

@Keep
@IgnoreExtraProperties
data class LessonCompletion(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val courseId: String = "",
    val lessonId: String = "",
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Assignment(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val courseTitle: String = "",
    val teacherId: String = "",
    val title: String = "",
    val instructions: String = "",
    val dueDateText: String = "",
    val maxMarks: Long = 100L,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AssignmentSubmission(
    @DocumentId val id: String = "",
    val assignmentId: String = "",
    val courseId: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val teacherId: String = "",
    val contentText: String = "",
    val attachmentName: String = "",
    val attachmentUrl: String = "",
    val status: String = "SUBMITTED",
    val marks: Long? = null,
    val feedback: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: SubmissionStatus get() = SubmissionStatus.safeValueOf(status)
}

@Keep
@IgnoreExtraProperties
data class Quiz(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val courseTitle: String = "",
    val teacherId: String = "",
    val title: String = "",
    val description: String = "",
    val durationMinutes: Long = 15L,
    val showExplanations: Boolean = true,
    val published: Boolean = true,
    val questionCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuizQuestion(
    @DocumentId val id: String = "",
    val quizId: String = "",
    val courseId: String = "",
    val teacherId: String = "",
    val prompt: String = "",
    val questionType: String = "MCQ",
    val options: List<String> = emptyList(),
    val correctOptionIndex: Long = 0L,
    val explanation: String = "",
    val points: Long = 1L,
    val orderIndex: Long = 0L,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedType: QuestionType get() = QuestionType.safeValueOf(questionType)
}

@Keep
@IgnoreExtraProperties
data class QuizAttempt(
    @DocumentId val id: String = "",
    val quizId: String = "",
    val quizTitle: String = "",
    val courseId: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val teacherId: String = "",
    val selectedIndices: List<Long> = emptyList(),
    val score: Long = 0L,
    val totalPoints: Long = 0L,
    val percentage: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Admission(
    @DocumentId val id: String = "",
    val referenceNumber: String = "",
    val applicantUserId: String = "",
    val studentFullName: String = "",
    val fatherName: String = "",
    val dateOfBirth: String = "",
    val gender: String = "",
    val contactNumber: String = "",
    val guardianContact: String = "",
    val educationLevel: String = "",
    val selectedCourseId: String = "",
    val selectedCourseTitle: String = "",
    val previousEducation: String = "",
    val address: String = "",
    val status: String = "PENDING",
    val adminNotes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: AdmissionStatus get() = AdmissionStatus.safeValueOf(status)
}

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val audience: String = "ALL",
    val authorId: String = "",
    val authorName: String = "",
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val recipientId: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = "ANNOUNCEMENT",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedCategory: NotificationCategory get() = NotificationCategory.safeValueOf(category)
}

@Keep
@IgnoreExtraProperties
data class Inquiry(
    @DocumentId val id: String = "",
    val senderUserId: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val subject: String = "",
    val message: String = "",
    val status: String = "NEW",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
