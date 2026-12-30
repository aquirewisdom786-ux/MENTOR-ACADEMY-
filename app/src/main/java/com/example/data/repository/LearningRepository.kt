package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firestore.OperationType
import com.example.data.firestore.handleFirestoreError
import com.example.data.model.Assignment
import com.example.data.model.AssignmentSubmission
import com.example.data.model.Lesson
import com.example.data.model.LessonCompletion
import com.example.data.model.LessonResource
import com.example.data.model.NotificationCategory
import com.example.data.model.QuestionType
import com.example.data.model.Quiz
import com.example.data.model.QuizAttempt
import com.example.data.model.QuizQuestion
import com.example.data.model.ResourceType
import com.example.data.model.SubmissionStatus
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class LearningRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before continuing.")

    private fun cleanHttpUrl(raw: String): String {
        val trimmed = raw.trim().take(500)
        return if (trimmed.isEmpty() || trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            ""
        }
    }

    private fun <T> Flow<T>.logAndRethrow(op: OperationType, path: String, uid: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // --- LESSONS & RESOURCES ---

    fun observePublishedLessons(uid: String): Flow<List<Lesson>> =
        db.collection("lessons")
            .whereEqualTo("published", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(Lesson::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.orderIndex }
            }
            .logAndRethrow(OperationType.LIST, "lessons", uid)

    fun observeTeacherLessons(teacherId: String): Flow<List<Lesson>> =
        db.collection("lessons")
            .whereEqualTo("teacherId", teacherId)
            .snapshots()
            .map { snap ->
                snap.toObjects(Lesson::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.orderIndex }
            }
            .logAndRethrow(OperationType.LIST, "lessons", teacherId)

    fun observeAllLessons(adminUid: String): Flow<List<Lesson>> =
        db.collection("lessons")
            .snapshots()
            .map { snap ->
                snap.toObjects(Lesson::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.orderIndex }
            }
            .logAndRethrow(OperationType.LIST, "lessons", adminUid)

    suspend fun saveLesson(
        lessonId: String?,
        courseId: String,
        teacherId: String,
        title: String,
        topic: String,
        description: String,
        content: String,
        videoUrl: String,
        orderIndex: Long,
        published: Boolean
    ): Result<String> {
        var path = "lessons"
        return try {
            requireUserId()
            val ref = if (lessonId.isNullOrBlank()) {
                db.collection("lessons").document()
            } else {
                db.collection("lessons").document(lessonId)
            }
            path = ref.path
            val safeVideo = cleanHttpUrl(videoUrl)
            val exists = !lessonId.isNullOrBlank() && ref.get().await().exists()
            if (!exists) {
                ref.set(
                    mapOf(
                        "courseId" to courseId,
                        "teacherId" to teacherId,
                        "title" to title.trim().take(160),
                        "topic" to topic.trim().take(100),
                        "description" to description.trim().take(600),
                        "content" to content.trim().take(8000),
                        "videoUrl" to safeVideo,
                        "orderIndex" to orderIndex.coerceIn(0L, 500L),
                        "published" to published,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "title" to title.trim().take(160),
                        "topic" to topic.trim().take(100),
                        "description" to description.trim().take(600),
                        "content" to content.trim().take(8000),
                        "videoUrl" to safeVideo,
                        "orderIndex" to orderIndex.coerceIn(0L, 500L),
                        "published" to published,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteLesson(lessonId: String): Result<Unit> =
        runMutation(OperationType.DELETE, "lessons/$lessonId") {
            db.collection("lessons").document(lessonId).delete().await()
        }

    fun observePublishedResources(uid: String): Flow<List<LessonResource>> =
        db.collection("lesson_resources")
            .whereEqualTo("published", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(LessonResource::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "lesson_resources", uid)

    fun observeTeacherResources(teacherId: String): Flow<List<LessonResource>> =
        db.collection("lesson_resources")
            .whereEqualTo("teacherId", teacherId)
            .snapshots()
            .map { snap ->
                snap.toObjects(LessonResource::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "lesson_resources", teacherId)

    suspend fun addLessonResource(
        lessonId: String,
        courseId: String,
        teacherId: String,
        title: String,
        resourceType: ResourceType,
        url: String,
        notes: String
    ): Result<Unit> = runMutation(OperationType.CREATE, "lesson_resources") {
        db.collection("lesson_resources").document().set(
            mapOf(
                "lessonId" to lessonId,
                "courseId" to courseId,
                "teacherId" to teacherId,
                "title" to title.trim().take(160),
                "resourceType" to resourceType.name,
                "url" to cleanHttpUrl(url),
                "notes" to notes.trim().take(1500),
                "published" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    // --- LESSON COMPLETIONS ---

    fun observeStudentCompletions(studentId: String): Flow<List<LessonCompletion>> =
        db.collection("lesson_completions")
            .whereEqualTo("studentId", studentId)
            .snapshots()
            .map { snap ->
                snap.toObjects(LessonCompletion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .logAndRethrow(OperationType.LIST, "lesson_completions", studentId)

    suspend fun setLessonCompleted(
        courseId: String,
        lessonId: String,
        completed: Boolean
    ): Result<Unit> = runMutation(OperationType.WRITE, "lesson_completions") { uid ->
        val docRef = db.collection("lesson_completions").document("${uid}_${lessonId}")
        if (docRef.get().await().exists()) {
            docRef.update(
                mapOf(
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            docRef.set(
                mapOf(
                    "studentId" to uid,
                    "courseId" to courseId,
                    "lessonId" to lessonId,
                    "completed" to completed,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    // --- ASSIGNMENTS & SUBMISSIONS ---

    fun observePublishedAssignments(uid: String): Flow<List<Assignment>> =
        db.collection("assignments")
            .whereEqualTo("published", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(Assignment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "assignments", uid)

    fun observeTeacherAssignments(teacherId: String): Flow<List<Assignment>> =
        db.collection("assignments")
            .whereEqualTo("teacherId", teacherId)
            .snapshots()
            .map { snap ->
                snap.toObjects(Assignment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "assignments", teacherId)

    fun observeAllAssignments(adminUid: String): Flow<List<Assignment>> =
        db.collection("assignments")
            .snapshots()
            .map { snap ->
                snap.toObjects(Assignment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "assignments", adminUid)

    suspend fun createAssignment(
        courseId: String,
        courseTitle: String,
        teacherId: String,
        title: String,
        instructions: String,
        dueDateText: String,
        maxMarks: Long,
        published: Boolean
    ): Result<Unit> = runMutation(OperationType.CREATE, "assignments") {
        db.collection("assignments").document().set(
            mapOf(
                "courseId" to courseId,
                "courseTitle" to courseTitle.take(140),
                "teacherId" to teacherId,
                "title" to title.trim().take(160),
                "instructions" to instructions.trim().take(4000),
                "dueDateText" to dueDateText.trim().take(60),
                "maxMarks" to maxMarks.coerceIn(1L, 1000L),
                "published" to published,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    fun observeStudentSubmissions(studentId: String): Flow<List<AssignmentSubmission>> =
        db.collection("assignment_submissions")
            .whereEqualTo("studentId", studentId)
            .snapshots()
            .map { snap ->
                snap.toObjects(AssignmentSubmission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "assignment_submissions", studentId)

    fun observeTeacherSubmissions(teacherId: String): Flow<List<AssignmentSubmission>> =
        db.collection("assignment_submissions")
            .whereEqualTo("teacherId", teacherId)
            .snapshots()
            .map { snap ->
                snap.toObjects(AssignmentSubmission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "assignment_submissions", teacherId)

    suspend fun submitAssignment(
        assignment: Assignment,
        studentName: String,
        contentText: String,
        attachmentName: String,
        attachmentUrl: String
    ): Result<Unit> = runMutation(OperationType.WRITE, "assignment_submissions") { uid ->
        val docRef = db.collection("assignment_submissions").document("${assignment.id}_${uid}")
        val cleanUrl = cleanHttpUrl(attachmentUrl)
        if (docRef.get().await().exists()) {
            docRef.update(
                mapOf(
                    "contentText" to contentText.trim().take(5000),
                    "attachmentName" to attachmentName.trim().take(200),
                    "attachmentUrl" to cleanUrl,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            docRef.set(
                mapOf(
                    "assignmentId" to assignment.id,
                    "courseId" to assignment.courseId,
                    "studentId" to uid,
                    "studentName" to studentName.ifBlank { "Student" }.take(120),
                    "teacherId" to assignment.teacherId,
                    "contentText" to contentText.trim().take(5000),
                    "attachmentName" to attachmentName.trim().take(200),
                    "attachmentUrl" to cleanUrl,
                    "status" to SubmissionStatus.SUBMITTED.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun gradeSubmission(
        submission: AssignmentSubmission,
        marks: Long,
        feedback: String
    ): Result<Unit> = runMutation(OperationType.UPDATE, "assignment_submissions/${submission.id}") {
        db.collection("assignment_submissions").document(submission.id).update(
            mapOf(
                "marks" to marks.coerceIn(0L, 1000L),
                "feedback" to feedback.trim().take(2000),
                "status" to SubmissionStatus.GRADED.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        db.collection("notifications").document().set(
            mapOf(
                "recipientId" to submission.studentId,
                "title" to "Assignment Graded",
                "message" to "You received $marks marks. Feedback: ${feedback.trim().take(200)}",
                "category" to NotificationCategory.FEEDBACK.name,
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    // --- QUIZZES, QUESTIONS & ATTEMPTS ---

    fun observePublishedQuizzes(uid: String): Flow<List<Quiz>> =
        db.collection("quizzes")
            .whereEqualTo("published", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(Quiz::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "quizzes", uid)

    fun observeTeacherQuizzes(teacherId: String): Flow<List<Quiz>> =
        db.collection("quizzes")
            .whereEqualTo("teacherId", teacherId)
            .snapshots()
            .map { snap ->
                snap.toObjects(Quiz::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "quizzes", teacherId)

    suspend fun createQuiz(
        courseId: String,
        courseTitle: String,
        teacherId: String,
        title: String,
        description: String,
        durationMinutes: Long,
        showExplanations: Boolean,
        published: Boolean
    ): Result<String> {
        var path = "quizzes"
        return try {
            requireUserId()
            val ref = db.collection("quizzes").document()
            path = ref.path
            ref.set(
                mapOf(
                    "courseId" to courseId,
                    "courseTitle" to courseTitle.take(140),
                    "teacherId" to teacherId,
                    "title" to title.trim().take(160),
                    "description" to description.trim().take(1000),
                    "durationMinutes" to durationMinutes.coerceIn(1L, 300L),
                    "showExplanations" to showExplanations,
                    "published" to published,
                    "questionCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observePublishedQuestions(uid: String): Flow<List<QuizQuestion>> =
        db.collection("quiz_questions")
            .whereEqualTo("published", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(QuizQuestion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.orderIndex }
            }
            .logAndRethrow(OperationType.LIST, "quiz_questions", uid)

    fun observeTeacherQuestions(teacherId: String): Flow<List<QuizQuestion>> =
        db.collection("quiz_questions")
            .whereEqualTo("teacherId", teacherId)
            .snapshots()
            .map { snap ->
                snap.toObjects(QuizQuestion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.orderIndex }
            }
            .logAndRethrow(OperationType.LIST, "quiz_questions", teacherId)

    suspend fun addQuizQuestion(
        quiz: Quiz,
        prompt: String,
        questionType: QuestionType,
        options: List<String>,
        correctOptionIndex: Long,
        explanation: String,
        points: Long
    ): Result<Unit> = runMutation(OperationType.CREATE, "quiz_questions") {
        val cleanOptions = if (questionType == QuestionType.TRUE_FALSE) {
            listOf("True", "False")
        } else {
            options.map { it.trim() }.filter { it.isNotEmpty() }.take(6)
        }
        require(cleanOptions.size >= 2) { "Provide at least 2 options." }
        val safeCorrect = correctOptionIndex.coerceIn(0L, (cleanOptions.size - 1).toLong())
        db.collection("quiz_questions").document().set(
            mapOf(
                "quizId" to quiz.id,
                "courseId" to quiz.courseId,
                "teacherId" to quiz.teacherId,
                "prompt" to prompt.trim().take(1000),
                "questionType" to questionType.name,
                "options" to cleanOptions,
                "correctOptionIndex" to safeCorrect,
                "explanation" to explanation.trim().take(1000),
                "points" to points.coerceIn(1L, 100L),
                "orderIndex" to quiz.questionCount,
                "published" to quiz.published,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        db.collection("quizzes").document(quiz.id).update(
            mapOf(
                "questionCount" to FieldValue.increment(1L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    fun observeStudentAttempts(studentId: String): Flow<List<QuizAttempt>> =
        db.collection("quiz_attempts")
            .whereEqualTo("studentId", studentId)
            .snapshots()
            .map { snap ->
                snap.toObjects(QuizAttempt::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "quiz_attempts", studentId)

    fun observeTeacherAttempts(teacherId: String): Flow<List<QuizAttempt>> =
        db.collection("quiz_attempts")
            .whereEqualTo("teacherId", teacherId)
            .snapshots()
            .map { snap ->
                snap.toObjects(QuizAttempt::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "quiz_attempts", teacherId)

    suspend fun submitQuizAttempt(
        quiz: Quiz,
        studentName: String,
        questions: List<QuizQuestion>,
        selectedIndices: List<Long>
    ): Result<QuizAttempt> {
        var path = "quiz_attempts"
        return try {
            val uid = requireUserId()
            var earned = 0L
            var total = 0L
            questions.forEachIndexed { idx, q ->
                total += q.points
                val picked = selectedIndices.getOrNull(idx) ?: -1L
                if (picked == q.correctOptionIndex) {
                    earned += q.points
                }
            }
            val pct = if (total > 0L) ((earned * 100L) / total) else 0L
            val docRef = db.collection("quiz_attempts").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "quizId" to quiz.id,
                    "quizTitle" to quiz.title.take(160),
                    "courseId" to quiz.courseId,
                    "studentId" to uid,
                    "studentName" to studentName.ifBlank { "Student" }.take(120),
                    "teacherId" to quiz.teacherId,
                    "selectedIndices" to selectedIndices.take(100),
                    "score" to earned,
                    "totalPoints" to total,
                    "percentage" to pct,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(
                QuizAttempt(
                    id = docRef.id,
                    quizId = quiz.id,
                    quizTitle = quiz.title,
                    courseId = quiz.courseId,
                    studentId = uid,
                    studentName = studentName,
                    teacherId = quiz.teacherId,
                    selectedIndices = selectedIndices,
                    score = earned,
                    totalPoints = total,
                    percentage = pct
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private suspend fun runMutation(
        op: OperationType,
        path: String,
        block: suspend (uid: String) -> Unit
    ): Result<Unit> = try {
        val uid = requireUserId()
        block(uid)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }
}
