package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firestore.friendlyErrorMessage
import com.example.data.model.Admission
import com.example.data.model.AdmissionStatus
import com.example.data.model.Announcement
import com.example.data.model.AppNotification
import com.example.data.model.Assignment
import com.example.data.model.AssignmentSubmission
import com.example.data.model.Course
import com.example.data.model.CourseEnrollment
import com.example.data.model.Inquiry
import com.example.data.model.Lesson
import com.example.data.model.LessonCompletion
import com.example.data.model.LessonResource
import com.example.data.model.QuestionType
import com.example.data.model.Quiz
import com.example.data.model.QuizAttempt
import com.example.data.model.QuizQuestion
import com.example.data.model.ResourceType
import com.example.data.model.TeacherRecord
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.repository.AcademyRepository
import com.example.data.repository.LearningRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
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

@OptIn(ExperimentalCoroutinesApi::class)
class PortalViewModel(
    private val academyRepo: AcademyRepository,
    private val learningRepo: LearningRepository,
    val currentUserId: String
) : ViewModel() {

    private val _statusMessage = MutableStateFlow<Pair<Boolean, String>?>(null)
    val statusMessage: StateFlow<Pair<Boolean, String>?> = _statusMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    init {
        viewModelScope.launch {
            academyRepo.ensureUserProfile().onFailure { err ->
                showError(friendlyErrorMessage(err, "Unable to initialize user profile."))
            }
        }
    }

    private fun <T> Flow<T>.asUiState(label: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Stream error [$label]", root)
                emit(UiState.Error(friendlyErrorMessage(root, "Unable to load $label.")))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val profileState: StateFlow<UiState<UserProfile?>> =
        academyRepo.observeProfile(currentUserId).asUiState("profile")

    private val roleFlow: Flow<UserRole> = profileState.map { state ->
        when (state) {
            is UiState.Success -> state.data?.parsedRole ?: UserRole.STUDENT
            else -> UserRole.STUDENT
        }
    }

    val coursesState: StateFlow<UiState<List<Course>>> =
        roleFlow.flatMapLatest { role ->
            when (role) {
                UserRole.ADMIN -> academyRepo.observeAllCourses(currentUserId)
                UserRole.TEACHER -> academyRepo.observeTeacherCoursesList(currentUserId)
                UserRole.STUDENT, UserRole.PARENT -> academyRepo.observePublishedCourses(currentUserId)
            }
        }.asUiState("courses")

    val publishedCoursesState: StateFlow<UiState<List<Course>>> =
        academyRepo.observePublishedCourses(currentUserId).asUiState("published courses")

    val enrollmentsState: StateFlow<UiState<List<CourseEnrollment>>> =
        roleFlow.flatMapLatest { role ->
            when (role) {
                UserRole.ADMIN -> academyRepo.observeAllEnrollments(currentUserId)
                UserRole.TEACHER -> academyRepo.observeTeacherEnrollments(currentUserId)
                UserRole.STUDENT -> academyRepo.observeStudentEnrollments(currentUserId)
                UserRole.PARENT -> flowOf(emptyList())
            }
        }.asUiState("enrollments")

    val lessonsState: StateFlow<UiState<List<Lesson>>> =
        roleFlow.flatMapLatest { role ->
            when (role) {
                UserRole.ADMIN -> learningRepo.observeAllLessons(currentUserId)
                UserRole.TEACHER -> learningRepo.observeTeacherLessons(currentUserId)
                UserRole.STUDENT, UserRole.PARENT -> learningRepo.observePublishedLessons(currentUserId)
            }
        }.asUiState("lessons")

    val resourcesState: StateFlow<UiState<List<LessonResource>>> =
        roleFlow.flatMapLatest { role ->
            when (role) {
                UserRole.ADMIN, UserRole.STUDENT, UserRole.PARENT -> learningRepo.observePublishedResources(currentUserId)
                UserRole.TEACHER -> learningRepo.observeTeacherResources(currentUserId)
            }
        }.asUiState("materials")

    val completionsState: StateFlow<UiState<List<LessonCompletion>>> =
        learningRepo.observeStudentCompletions(currentUserId).asUiState("lesson progress")

    val assignmentsState: StateFlow<UiState<List<Assignment>>> =
        roleFlow.flatMapLatest { role ->
            when (role) {
                UserRole.ADMIN -> learningRepo.observeAllAssignments(currentUserId)
                UserRole.TEACHER -> learningRepo.observeTeacherAssignments(currentUserId)
                UserRole.STUDENT, UserRole.PARENT -> learningRepo.observePublishedAssignments(currentUserId)
            }
        }.asUiState("assignments")

    val submissionsState: StateFlow<UiState<List<AssignmentSubmission>>> =
        roleFlow.flatMapLatest { role ->
            when (role) {
                UserRole.ADMIN, UserRole.TEACHER -> learningRepo.observeTeacherSubmissions(currentUserId)
                UserRole.STUDENT -> learningRepo.observeStudentSubmissions(currentUserId)
                UserRole.PARENT -> flowOf(emptyList())
            }
        }.asUiState("submissions")

    val quizzesState: StateFlow<UiState<List<Quiz>>> =
        roleFlow.flatMapLatest { role ->
            when (role) {
                UserRole.ADMIN, UserRole.STUDENT, UserRole.PARENT -> learningRepo.observePublishedQuizzes(currentUserId)
                UserRole.TEACHER -> learningRepo.observeTeacherQuizzes(currentUserId)
            }
        }.asUiState("quizzes")

    val questionsState: StateFlow<UiState<List<QuizQuestion>>> =
        roleFlow.flatMapLatest { role ->
            when (role) {
                UserRole.ADMIN, UserRole.STUDENT, UserRole.PARENT -> learningRepo.observePublishedQuestions(currentUserId)
                UserRole.TEACHER -> learningRepo.observeTeacherQuestions(currentUserId)
            }
        }.asUiState("questions")

    val attemptsState: StateFlow<UiState<List<QuizAttempt>>> =
        roleFlow.flatMapLatest { role ->
            when (role) {
                UserRole.ADMIN, UserRole.TEACHER -> learningRepo.observeTeacherAttempts(currentUserId)
                UserRole.STUDENT -> learningRepo.observeStudentAttempts(currentUserId)
                UserRole.PARENT -> flowOf(emptyList())
            }
        }.asUiState("quiz attempts")

    val announcementsState: StateFlow<UiState<List<Announcement>>> =
        roleFlow.flatMapLatest { role ->
            if (role == UserRole.ADMIN) academyRepo.observeAllAnnouncements(currentUserId)
            else academyRepo.observePublishedAnnouncements(currentUserId)
        }.asUiState("announcements")

    val notificationsState: StateFlow<UiState<List<AppNotification>>> =
        academyRepo.observeNotifications(currentUserId).asUiState("notifications")

    val admissionsState: StateFlow<UiState<List<Admission>>> =
        roleFlow.flatMapLatest { role ->
            if (role == UserRole.ADMIN) academyRepo.observeAllAdmissions(currentUserId)
            else academyRepo.observeOwnAdmissions(currentUserId)
        }.asUiState("admissions")

    val inquiriesState: StateFlow<UiState<List<Inquiry>>> =
        roleFlow.flatMapLatest { role ->
            if (role == UserRole.ADMIN) academyRepo.observeAllInquiries(currentUserId)
            else academyRepo.observeOwnInquiries(currentUserId)
        }.asUiState("inquiries")

    val allProfilesState: StateFlow<UiState<List<UserProfile>>> =
        roleFlow.flatMapLatest { role ->
            if (role == UserRole.ADMIN) academyRepo.observeAllProfiles(currentUserId)
            else flowOf(emptyList())
        }.asUiState("users")

    val allTeachersState: StateFlow<UiState<List<TeacherRecord>>> =
        roleFlow.flatMapLatest { role ->
            if (role == UserRole.ADMIN) academyRepo.observeAllTeachers(currentUserId)
            else flowOf(emptyList())
        }.asUiState("teachers")

    fun clearMessage() {
        _statusMessage.value = null
    }

    private fun showSuccess(msg: String) {
        _statusMessage.value = true to msg
    }

    private fun showError(msg: String) {
        _statusMessage.value = false to msg
    }

    private fun runAction(successMessage: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = block()
            _isBusy.value = false
            res.onSuccess { showSuccess(successMessage) }
                .onFailure { showError(friendlyErrorMessage(it, "Action failed.")) }
        }
    }

    // --- STUDENT ACTIONS ---

    fun toggleLessonComplete(courseId: String, lessonId: String, completed: Boolean) {
        runAction(if (completed) "Lesson marked as completed." else "Lesson marked incomplete.") {
            learningRepo.setLessonCompleted(courseId, lessonId, completed)
        }
    }

    fun submitAssignment(
        assignment: Assignment,
        studentName: String,
        contentText: String,
        attachmentName: String,
        attachmentUrl: String
    ) {
        if (contentText.trim().isEmpty()) {
            showError("Please enter your assignment answer or notes before submitting.")
            return
        }
        runAction("Assignment submitted successfully.") {
            learningRepo.submitAssignment(assignment, studentName, contentText, attachmentName, attachmentUrl)
        }
    }

    fun submitQuiz(
        quiz: Quiz,
        studentName: String,
        questions: List<QuizQuestion>,
        selectedIndices: List<Long>,
        onResult: (QuizAttempt) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = learningRepo.submitQuizAttempt(quiz, studentName, questions, selectedIndices)
            _isBusy.value = false
            res.onSuccess { attempt ->
                showSuccess("Quiz submitted! Score: ${attempt.score}/${attempt.totalPoints} (${attempt.percentage}%).")
                onResult(attempt)
            }.onFailure {
                showError(friendlyErrorMessage(it, "Failed to submit quiz."))
            }
        }
    }

    fun markNotificationRead(id: String) {
        runAction("Notification marked as read.") { academyRepo.markNotificationRead(id) }
    }

    fun updateProfile(
        displayName: String,
        phone: String,
        educationLevel: String,
        guardianContact: String,
        address: String
    ) {
        runAction("Profile updated.") {
            academyRepo.updateOwnProfile(displayName, phone, educationLevel, guardianContact, address)
        }
    }

    // --- PUBLIC FORM SUBMISSIONS ---

    fun submitAdmission(draft: AdmissionFormDraft, onSubmitted: (String) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = academyRepo.submitAdmission(
                studentFullName = draft.studentFullName,
                fatherName = draft.fatherName,
                dateOfBirth = draft.dateOfBirth,
                gender = draft.gender,
                contactNumber = draft.contactNumber,
                guardianContact = draft.guardianContact,
                educationLevel = draft.educationLevel,
                selectedCourseId = draft.selectedCourseId,
                selectedCourseTitle = draft.selectedCourseTitle,
                previousEducation = draft.previousEducation,
                address = draft.address
            )
            _isBusy.value = false
            res.onSuccess { ref ->
                showSuccess("Application submitted! Reference: $ref")
                onSubmitted(ref)
            }.onFailure {
                showError(friendlyErrorMessage(it, "Unable to submit admission."))
            }
        }
    }

    fun submitInquiry(draft: ContactFormDraft, onSubmitted: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = academyRepo.submitInquiry(draft.name, draft.email, draft.phone, draft.subject, draft.message)
            _isBusy.value = false
            res.onSuccess {
                showSuccess("Your inquiry has been saved. Our office will follow up.")
                onSubmitted()
            }.onFailure {
                showError(friendlyErrorMessage(it, "Unable to send inquiry."))
            }
        }
    }

    // --- TEACHER ACTIONS ---

    fun saveLesson(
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
    ) {
        if (title.trim().length < 2 || topic.trim().isEmpty()) {
            showError("Lesson title and topic are required.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = learningRepo.saveLesson(
                lessonId, courseId, teacherId.ifBlank { currentUserId },
                title, topic, description, content, videoUrl, orderIndex, published
            )
            _isBusy.value = false
            res.onSuccess { showSuccess(if (lessonId == null) "Lesson created." else "Lesson updated.") }
                .onFailure { showError(friendlyErrorMessage(it, "Unable to save lesson.")) }
        }
    }

    fun deleteLesson(lessonId: String) {
        runAction("Lesson removed.") { learningRepo.deleteLesson(lessonId) }
    }

    fun addResource(
        lessonId: String,
        courseId: String,
        teacherId: String,
        title: String,
        type: ResourceType,
        url: String,
        notes: String
    ) {
        if (title.trim().length < 2) {
            showError("Resource title is required.")
            return
        }
        runAction("Learning material attached.") {
            learningRepo.addLessonResource(lessonId, courseId, teacherId.ifBlank { currentUserId }, title, type, url, notes)
        }
    }

    fun createAssignment(
        course: Course,
        title: String,
        instructions: String,
        dueDateText: String,
        maxMarks: Long,
        published: Boolean
    ) {
        if (title.trim().length < 2 || instructions.trim().length < 2 || dueDateText.trim().length < 2) {
            showError("Title, instructions, and deadline are required.")
            return
        }
        runAction("Assignment created.") {
            learningRepo.createAssignment(
                course.id, course.title, course.teacherId.ifBlank { currentUserId },
                title, instructions, dueDateText, maxMarks, published
            )
        }
    }

    fun gradeSubmission(submission: AssignmentSubmission, marks: Long, feedback: String) {
        runAction("Marks and feedback saved.") {
            learningRepo.gradeSubmission(submission, marks, feedback)
        }
    }

    fun createQuiz(
        course: Course,
        title: String,
        description: String,
        durationMinutes: Long,
        showExplanations: Boolean,
        published: Boolean
    ) {
        if (title.trim().length < 2) {
            showError("Quiz title is required.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = learningRepo.createQuiz(
                course.id, course.title, course.teacherId.ifBlank { currentUserId },
                title, description, durationMinutes, showExplanations, published
            )
            _isBusy.value = false
            res.onSuccess { showSuccess("Quiz created! Add questions below.") }
                .onFailure { showError(friendlyErrorMessage(it, "Unable to create quiz.")) }
        }
    }

    fun addQuizQuestion(
        quiz: Quiz,
        prompt: String,
        type: QuestionType,
        options: List<String>,
        correctIndex: Long,
        explanation: String,
        points: Long
    ) {
        if (prompt.trim().length < 2) {
            showError("Question prompt is required.")
            return
        }
        runAction("Question added to ${quiz.title}.") {
            learningRepo.addQuizQuestion(quiz, prompt, type, options, correctIndex, explanation, points)
        }
    }

    // --- ADMIN ACTIONS ---

    fun initializeOfficialCourses() {
        runAction("Official 4 Mentor Academy courses initialized.") {
            academyRepo.initializeOfficialCourses()
        }
    }

    fun saveCourse(
        courseId: String?,
        title: String,
        code: String,
        category: String,
        summary: String,
        description: String,
        topicsCsv: String,
        level: String,
        durationLabel: String,
        published: Boolean,
        teacherId: String,
        teacherName: String
    ) {
        if (title.trim().length < 2 || code.trim().length < 2) {
            showError("Course title and code are required.")
            return
        }
        val topics = topicsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        viewModelScope.launch {
            _isBusy.value = true
            val res = academyRepo.saveCourse(
                courseId, title, code, category, summary, description,
                topics, level, durationLabel, published, teacherId, teacherName
            )
            _isBusy.value = false
            res.onSuccess { showSuccess(if (courseId == null) "Course added." else "Course updated.") }
                .onFailure { showError(friendlyErrorMessage(it, "Unable to save course.")) }
        }
    }

    fun deleteCourse(courseId: String) {
        runAction("Course deleted.") { academyRepo.deleteCourse(courseId) }
    }

    fun enrollStudent(student: UserProfile, course: Course) {
        runAction("${student.displayName} enrolled in ${course.title}.") {
            academyRepo.enrollStudent(student, course)
        }
    }

    fun updateUserRoleAndStatus(
        user: UserProfile,
        role: UserRole,
        active: Boolean
    ) {
        runAction("Updated ${user.displayName} to ${role.name} (${if (active) "Active" else "Inactive"}).") {
            academyRepo.adminUpdateUserProfile(user.userId, user.displayName, user.email, role, active)
        }
    }

    fun reviewAdmission(admission: Admission, status: AdmissionStatus, notes: String) {
        runAction("Application ${admission.referenceNumber} marked ${status.name}.") {
            academyRepo.updateAdmissionStatus(admission, status, notes)
        }
    }

    fun publishAnnouncement(title: String, body: String, audience: String, authorName: String) {
        if (title.trim().length < 2 || body.trim().length < 2) {
            showError("Title and message are required.")
            return
        }
        runAction("Announcement published.") {
            academyRepo.createAnnouncement(title, body, audience, authorName)
        }
    }

    fun deleteAnnouncement(id: String) {
        runAction("Announcement removed.") { academyRepo.deleteAnnouncement(id) }
    }

    fun markInquiryReviewed(id: String) {
        runAction("Inquiry marked as reviewed.") { academyRepo.markInquiryReviewed(id) }
    }

    private companion object {
        const val TAG = "PortalVM"
    }
}
