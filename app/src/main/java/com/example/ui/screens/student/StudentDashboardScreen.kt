package com.example.ui.screens.student

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.example.data.model.Announcement
import com.example.data.model.AppNotification
import com.example.data.model.Assignment
import com.example.data.model.AssignmentSubmission
import com.example.data.model.Course
import com.example.data.model.CourseEnrollment
import com.example.data.model.Lesson
import com.example.data.model.LessonCompletion
import com.example.data.model.LessonResource
import com.example.data.model.Quiz
import com.example.data.model.QuizAttempt
import com.example.data.model.QuizQuestion
import com.example.data.model.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.MentorAcademyCrest
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.StatusApproved
import com.example.ui.theme.StatusRejected
import kotlinx.coroutines.delay

enum class StudentTab(val label: String) {
    OVERVIEW("Overview"),
    COURSES("Courses"),
    ASSIGNMENTS("Tasks"),
    QUIZZES("Quizzes"),
    UPDATES("Updates")
}

@Composable
fun StudentDashboardScreen(
    profile: UserProfile,
    courses: List<Course>,
    enrollments: List<CourseEnrollment>,
    lessons: List<Lesson>,
    resources: List<LessonResource>,
    completions: List<LessonCompletion>,
    assignments: List<Assignment>,
    submissions: List<AssignmentSubmission>,
    quizzes: List<Quiz>,
    questions: List<QuizQuestion>,
    attempts: List<QuizAttempt>,
    announcements: List<Announcement>,
    notifications: List<AppNotification>,
    onToggleLesson: (courseId: String, lessonId: String, completed: Boolean) -> Unit,
    onSubmitAssignment: (Assignment, String, String, String) -> Unit,
    onSubmitQuiz: (Quiz, List<QuizQuestion>, List<Long>, (QuizAttempt) -> Unit) -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    onEditProfile: (String, String, String, String, String) -> Unit
) {
    val context = LocalContext.current
    var tab by remember { mutableStateOf(StudentTab.OVERVIEW) }
    var activeCourseId by remember { mutableStateOf<String?>(null) }
    var activeQuiz by remember { mutableStateOf<Quiz?>(null) }
    var quizResult by remember { mutableStateOf<Pair<Quiz, QuizAttempt>?>(null) }
    var submittingAssignment by remember { mutableStateOf<Assignment?>(null) }
    var showProfileDialog by remember { mutableStateOf(false) }

    val enrolledCourseIds = remember(enrollments) {
        enrollments.filter { it.status == "ACTIVE" || it.status == "COMPLETED" }.map { it.courseId }.toSet()
    }
    val enrolledCourses = remember(courses, enrolledCourseIds) {
        courses.filter { it.id in enrolledCourseIds }
    }
    val completedLessonIds = remember(completions) {
        completions.filter { it.completed }.map { it.lessonId }.toSet()
    }
    val visibleLessons = remember(lessons, enrolledCourseIds) {
        if (enrolledCourseIds.isEmpty()) emptyList() else lessons.filter { it.courseId in enrolledCourseIds }
    }
    val visibleAssignments = remember(assignments, enrolledCourseIds) {
        if (enrolledCourseIds.isEmpty()) emptyList() else assignments.filter { it.courseId in enrolledCourseIds }
    }
    val visibleQuizzes = remember(quizzes, enrolledCourseIds) {
        if (enrolledCourseIds.isEmpty()) emptyList() else quizzes.filter { it.courseId in enrolledCourseIds }
    }

    val openSafeUrl: (String) -> Unit = { url ->
        if (url.startsWith("http://") || url.startsWith("https://")) {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
            } catch (_: Exception) {
            }
        }
    }

    if (activeQuiz != null) {
        val qs = questions.filter { it.quizId == activeQuiz!!.id }.sortedBy { it.orderIndex }
        QuizRunnerScreen(
            quiz = activeQuiz!!,
            questions = qs,
            onBack = { activeQuiz = null },
            onSubmit = { picked ->
                val target = activeQuiz!!
                onSubmitQuiz(target, qs, picked) { attempt ->
                    activeQuiz = null
                    quizResult = target to attempt
                }
            }
        )
        return
    }

    if (quizResult != null) {
        val (quiz, attempt) = quizResult!!
        val qs = questions.filter { it.quizId == quiz.id }.sortedBy { it.orderIndex }
        QuizResultScreen(
            quiz = quiz,
            questions = qs,
            attempt = attempt,
            onBack = { quizResult = null }
        )
        return
    }

    if (activeCourseId != null) {
        BackHandler { activeCourseId = null }
        val course = enrolledCourses.firstOrNull { it.id == activeCourseId }
        val courseLessons = lessons.filter { it.courseId == activeCourseId }.sortedBy { it.orderIndex }
        LazyColumn(
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { activeCourseId = null }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Text(course?.title ?: "Course Lessons", style = MaterialTheme.typography.headlineMedium, color = NavyPrimary)
                }
            }
            if (courseLessons.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "No lessons published yet",
                        description = "Your educator will publish lessons and study materials here."
                    )
                }
            } else {
                items(courseLessons, key = { it.id }) { lesson ->
                    val done = lesson.id in completedLessonIds
                    val lessonResources = resources.filter { it.lessonId == lesson.id }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onToggleLesson(lesson.courseId, lesson.id, !done) }
                                ) {
                                    Icon(
                                        imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = if (done) "Completed" else "Mark complete",
                                        tint = if (done) StatusApproved else NavyPrimary
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(lesson.topic, style = MaterialTheme.typography.labelSmall, color = GoldDark)
                                    Text(lesson.title, style = MaterialTheme.typography.titleMedium)
                                }
                                StatusPill(if (done) "COMPLETED" else "ACTIVE")
                            }
                            if (lesson.description.isNotBlank()) {
                                Text(lesson.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (lesson.content.isNotBlank()) {
                                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    Text(lesson.content, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                                }
                            }
                            if (lesson.videoUrl.isNotBlank()) {
                                OutlinedButton(onClick = { openSafeUrl(lesson.videoUrl) }) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Watch Lesson Video")
                                }
                            }
                            lessonResources.forEach { res ->
                                Surface(
                                    color = GoldSoft.copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        if (res.url.isNotBlank()) openSafeUrl(res.url)
                                    }
                                ) {
                                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${res.resourceType} · ${res.title}", style = MaterialTheme.typography.labelMedium, color = NavyPrimary)
                                            if (res.notes.isNotBlank()) {
                                                Text(res.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        if (res.url.isNotBlank()) {
                                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "Open material", tint = GoldDark, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = NavyPrimary),
                shape = RoundedCornerShape(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MentorAcademyCrest(size = 52.dp, onDarkSurface = true)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("STUDENT PORTAL", style = MaterialTheme.typography.labelSmall, color = GoldLight)
                        Text("Welcome to Your Learning Journey!", style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Spacer(Modifier.height(2.dp))
                        Text(profile.displayName, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = { showProfileDialog = true },
                        border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.8f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldLight)
                    ) {
                        Text("Profile")
                    }
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(StudentTab.entries) { t ->
                    FilterChip(
                        selected = tab == t,
                        onClick = { tab = t },
                        label = { Text(t.label) },
                        modifier = Modifier.testTag("student_tab_${t.name.lowercase()}")
                    )
                }
            }
        }

        when (tab) {
            StudentTab.OVERVIEW -> {
                val totalLessons = visibleLessons.size
                val doneCount = visibleLessons.count { it.id in completedLessonIds }
                val progressPct = if (totalLessons > 0) (doneCount * 100 / totalLessons) else 0
                val submittedIds = submissions.map { it.assignmentId }.toSet()
                val pendingAssignments = visibleAssignments.count { it.id !in submittedIds }
                val unreadNotifs = notifications.count { !it.read }

                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiMetricCard("Enrolled", "${enrolledCourses.size}", Icons.AutoMirrored.Rounded.MenuBook, Modifier.weight(1f))
                        KpiMetricCard("Done Lessons", "$doneCount/$totalLessons", Icons.Rounded.CheckCircle, Modifier.weight(1f), StatusApproved)
                    }
                }
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiMetricCard("Pending Tasks", "$pendingAssignments", Icons.AutoMirrored.Rounded.Assignment, Modifier.weight(1f), GoldDark)
                        KpiMetricCard("Quiz Attempts", "${attempts.size}", Icons.Rounded.Quiz, Modifier.weight(1f), NavyPrimary)
                    }
                }
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Learning Progress", style = MaterialTheme.typography.titleMedium)
                                Text("$progressPct%", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, color = GoldDark)
                            }
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { progressPct / 100f },
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)),
                                color = GoldAccent,
                                trackColor = NavyPrimary.copy(alpha = 0.12f)
                            )
                            if (attempts.isNotEmpty()) {
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    "Recent Quiz Score: ${attempts.first().quizTitle} — ${attempts.first().percentage}%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                item {
                    SectionHeader(title = "Announcements & Alerts", subtitle = "$unreadNotifs unread notifications")
                }
                if (announcements.isEmpty()) {
                    item {
                        EmptyStateCard("No announcements yet", "Official Mentor Academy updates will appear here.", Icons.Rounded.Campaign)
                    }
                } else {
                    items(announcements.take(3), key = { it.id }) { ann ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(ann.title, style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                                Spacer(Modifier.height(4.dp))
                                Text(ann.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            StudentTab.COURSES -> {
                if (enrolledCourses.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "No courses enrolled yet",
                            description = "Submit an online admission application or contact administration to enroll."
                        )
                    }
                } else {
                    items(enrolledCourses, key = { it.id }) { course ->
                        val cLessons = lessons.filter { it.courseId == course.id }
                        val cDone = cLessons.count { it.id in completedLessonIds }
                        val pct = if (cLessons.isNotEmpty()) (cDone * 100 / cLessons.size) else 0
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable { activeCourseId = course.id },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(course.title, style = MaterialTheme.typography.titleMedium)
                                    Surface(color = GoldSoft, shape = RoundedCornerShape(8.dp)) {
                                        Text("$pct%", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelSmall, color = GoldDark, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text("${course.code} · $cDone/${cLessons.size} lessons completed", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { pct / 100f },
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
                                    color = NavyPrimary,
                                    trackColor = NavyPrimary.copy(alpha = 0.1f)
                                )
                            }
                        }
                    }
                }
            }

            StudentTab.ASSIGNMENTS -> {
                if (visibleAssignments.isEmpty()) {
                    item {
                        EmptyStateCard("No assignments assigned", "Assignments for your enrolled courses will show up here.", Icons.AutoMirrored.Rounded.Assignment)
                    }
                } else {
                    items(visibleAssignments, key = { it.id }) { asg ->
                        val sub = submissions.firstOrNull { it.assignmentId == asg.id }
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(asg.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                    StatusPill(sub?.status ?: "PENDING")
                                }
                                Text("${asg.courseTitle} · Due: ${asg.dueDateText} · Max Marks: ${asg.maxMarks}", style = MaterialTheme.typography.labelSmall, color = GoldDark)
                                Text(asg.instructions, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (sub?.status == "GRADED") {
                                    Surface(color = GoldSoft, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text("Score: ${sub.marks ?: 0} / ${asg.maxMarks}", style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                                            if (sub.feedback.isNotBlank()) {
                                                Text("Feedback: ${sub.feedback}", style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                    }
                                } else {
                                    Button(
                                        onClick = { submittingAssignment = asg },
                                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)
                                    ) {
                                        Text(if (sub == null) "Submit Assignment" else "Update Submission")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            StudentTab.QUIZZES -> {
                if (visibleQuizzes.isEmpty()) {
                    item {
                        EmptyStateCard("No quizzes available", "Published quizzes for your enrolled courses will appear here.", Icons.Rounded.Quiz)
                    }
                } else {
                    items(visibleQuizzes, key = { it.id }) { quiz ->
                        val qAttempts = attempts.filter { it.quizId == quiz.id }
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(quiz.title, style = MaterialTheme.typography.titleMedium)
                                Text("${quiz.courseTitle} · ${quiz.durationMinutes} min · ${quiz.questionCount} questions", style = MaterialTheme.typography.labelSmall, color = GoldDark)
                                if (quiz.description.isNotBlank()) {
                                    Text(quiz.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (qAttempts.isNotEmpty()) {
                                    Text("Best attempt: ${qAttempts.maxOf { it.percentage }}% (${qAttempts.size} attempt(s))", style = MaterialTheme.typography.labelMedium, color = StatusApproved)
                                }
                                Button(
                                    onClick = { activeQuiz = quiz },
                                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = NavyPrimary)
                                ) {
                                    Text("Start Quiz")
                                }
                            }
                        }
                    }
                }
                if (attempts.isNotEmpty()) {
                    item { SectionHeader(title = "Attempt History") }
                    items(attempts, key = { it.id }) { att ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(att.quizTitle, style = MaterialTheme.typography.titleSmall)
                                    Text("${att.score}/${att.totalPoints} points", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                StatusPill("${att.percentage}%")
                            }
                        }
                    }
                }
            }

            StudentTab.UPDATES -> {
                item { SectionHeader(title = "Notifications", subtitle = iconHint()) }
                if (notifications.isEmpty()) {
                    item {
                        EmptyStateCard("All caught up!", "New lessons, tasks, feedback, and admission updates appear here.", Icons.Rounded.Notifications)
                    }
                } else {
                    items(notifications, key = { it.id }) { n ->
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (n.read) MaterialTheme.colorScheme.surface else GoldSoft.copy(alpha = 0.55f)
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(n.category, style = MaterialTheme.typography.labelSmall, color = GoldDark)
                                    Text(n.title, style = MaterialTheme.typography.titleSmall)
                                    Text(n.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (!n.read) {
                                    TextButton(onClick = { onMarkNotificationRead(n.id) }) {
                                        Text("Mark Read")
                                    }
                                }
                            }
                        }
                    }
                }
                if (announcements.isNotEmpty()) {
                    item { SectionHeader(title = "Academy Announcements") }
                    items(announcements, key = { it.id }) { ann ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(ann.title, style = MaterialTheme.typography.titleSmall)
                                Spacer(Modifier.height(4.dp))
                                Text(ann.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }

    if (submittingAssignment != null) {
        val target = submittingAssignment!!
        val existingSub = submissions.firstOrNull { it.assignmentId == target.id }
        var text by remember(target.id) { mutableStateOf(existingSub?.contentText ?: "") }
        var attachName by remember(target.id) { mutableStateOf(existingSub?.attachmentName ?: "") }
        var attachUrl by remember(target.id) { mutableStateOf(existingSub?.attachmentUrl ?: "") }
        AlertDialog(
            onDismissRequest = { submittingAssignment = null },
            title = { Text("Submit: ${target.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Written Response *") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = attachName, onValueChange = { attachName = it }, label = { Text("File / Document Name (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = attachUrl, onValueChange = { attachUrl = it }, label = { Text("PDF / Drive Link (https://...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSubmitAssignment(target, text, attachName, attachUrl)
                    submittingAssignment = null
                }) { Text("Submit") }
            },
            dismissButton = {
                TextButton(onClick = { submittingAssignment = null }) { Text("Cancel") }
            }
        )
    }

    if (showProfileDialog) {
        var name by remember { mutableStateOf(profile.displayName) }
        var phone by remember { mutableStateOf(profile.phone) }
        var level by remember { mutableStateOf(profile.educationLevel) }
        var guardian by remember { mutableStateOf(profile.guardianContact) }
        var address by remember { mutableStateOf(profile.address) }
        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            title = { Text("Student Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Contact Phone") }, singleLine = true)
                    OutlinedTextField(value = level, onValueChange = { level = it }, label = { Text("Education Level") }, singleLine = true)
                    OutlinedTextField(value = guardian, onValueChange = { guardian = it }, label = { Text("Guardian Contact") }, singleLine = true)
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, minLines = 2)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onEditProfile(name, phone, level, guardian, address)
                    showProfileDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showProfileDialog = false }) { Text("Close") } }
        )
    }
}

private fun iconHint(): String = "Academic alerts, feedback, and updates."

@Composable
private fun QuizRunnerScreen(
    quiz: Quiz,
    questions: List<QuizQuestion>,
    onBack: () -> Unit,
    onSubmit: (List<Long>) -> Unit
) {
    BackHandler(onBack = onBack)
    val answers = remember(quiz.id, questions.size) {
        mutableStateListOf<Long>().apply { repeat(questions.size) { add(-1L) } }
    }
    var remainingSec by remember(quiz.id) { mutableIntStateOf((quiz.durationMinutes * 60).toInt()) }

    LaunchedEffect(quiz.id, questions.isNotEmpty()) {
        if (questions.isNotEmpty()) {
            while (remainingSec > 0) {
                delay(1000L)
                remainingSec -= 1
            }
            onSubmit(answers.toList())
        }
    }

    val mins = remainingSec / 60
    val secs = remainingSec % 60

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Exit quiz")
                    }
                    Text(quiz.title, style = MaterialTheme.typography.titleLarge)
                }
                Surface(color = NavyPrimary, shape = RoundedCornerShape(999.dp)) {
                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Timer, contentDescription = "Timer", tint = GoldLight, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("%02d:%02d".format(mins, secs), fontFamily = JetBrainsMonoFamily, color = Color.White, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        if (questions.isEmpty()) {
            item {
                EmptyStateCard("No questions in this quiz yet", "Ask your teacher to add questions before attempting.")
            }
        } else {
            items(questions.size) { index ->
                val q = questions[index]
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Q${index + 1} (${q.points} pt) · ${q.questionType}", style = MaterialTheme.typography.labelSmall, color = GoldDark)
                        Spacer(Modifier.height(4.dp))
                        Text(q.prompt, style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(8.dp))
                        q.options.forEachIndexed { optIdx, optText ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { answers[index] = optIdx.toLong() }.padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = answers[index] == optIdx.toLong(), onClick = { answers[index] = optIdx.toLong() })
                                Spacer(Modifier.width(4.dp))
                                Text(optText, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
            item {
                Button(
                    onClick = { onSubmit(answers.toList()) },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)
                ) {
                    Text("Submit Quiz")
                }
            }
        }
    }
}

@Composable
private fun QuizResultScreen(
    quiz: Quiz,
    questions: List<QuizQuestion>,
    attempt: QuizAttempt,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = NavyPrimary), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.TrendingUp, contentDescription = null, tint = GoldLight, modifier = Modifier.size(36.dp))
                    Spacer(Modifier.height(6.dp))
                    Text("Quiz Result", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Text("${attempt.percentage}%", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.displayLarge, color = GoldAccent)
                    Text("${attempt.score} / ${attempt.totalPoints} points", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
                }
            }
        }
        if (quiz.showExplanations) {
            items(questions.size) { idx ->
                val q = questions[idx]
                val picked = attempt.selectedIndices.getOrNull(idx) ?: -1L
                val isCorrect = picked == q.correctOptionIndex
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, if (isCorrect) StatusApproved.copy(alpha = 0.5f) else StatusRejected.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Q${idx + 1}: ${q.prompt}", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Correct Answer: ${q.options.getOrElse(q.correctOptionIndex.toInt()) { "-" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusApproved
                        )
                        if (q.explanation.isNotBlank()) {
                            Text("Explanation: ${q.explanation}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        item {
            Button(onClick = onBack, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)) {
                Text("Back to Quizzes")
            }
        }
    }
}
