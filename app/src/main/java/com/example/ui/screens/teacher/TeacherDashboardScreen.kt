package com.example.ui.screens.teacher

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.Assignment
import com.example.data.model.AssignmentSubmission
import com.example.data.model.Course
import com.example.data.model.CourseEnrollment
import com.example.data.model.Lesson
import com.example.data.model.QuestionType
import com.example.data.model.Quiz
import com.example.data.model.QuizAttempt
import com.example.data.model.ResourceType
import com.example.data.model.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.MentorAcademyCrest
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldLight
import com.example.ui.theme.NavyPrimary

enum class TeacherTab(val label: String) {
    OVERVIEW("Overview"),
    LESSONS("Lessons"),
    TASKS("Tasks"),
    QUIZZES("Quizzes"),
    STUDENTS("Students")
}

@Composable
fun TeacherDashboardScreen(
    profile: UserProfile,
    courses: List<Course>,
    enrollments: List<CourseEnrollment>,
    lessons: List<Lesson>,
    assignments: List<Assignment>,
    submissions: List<AssignmentSubmission>,
    quizzes: List<Quiz>,
    attempts: List<QuizAttempt>,
    onSaveLesson: (String?, String, String, String, String, String, String, String, Long, Boolean) -> Unit,
    onDeleteLesson: (String) -> Unit,
    onAddResource: (String, String, String, String, ResourceType, String, String) -> Unit,
    onCreateAssignment: (Course, String, String, String, Long, Boolean) -> Unit,
    onGradeSubmission: (AssignmentSubmission, Long, String) -> Unit,
    onCreateQuiz: (Course, String, String, Long, Boolean, Boolean) -> Unit,
    onAddQuestion: (Quiz, String, QuestionType, List<String>, Long, String, Long) -> Unit
) {
    var tab by remember { mutableStateOf(TeacherTab.OVERVIEW) }
    var showLessonDialog by remember { mutableStateOf(false) }
    var resourceLesson by remember { mutableStateOf<Lesson?>(null) }
    var showAssignmentDialog by remember { mutableStateOf(false) }
    var gradingSubmission by remember { mutableStateOf<AssignmentSubmission?>(null) }
    var showQuizDialog by remember { mutableStateOf(false) }
    var questionQuiz by remember { mutableStateOf<Quiz?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = NavyPrimary), shape = RoundedCornerShape(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MentorAcademyCrest(size = 52.dp, onDarkSurface = true)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("TEACHER PORTAL", style = MaterialTheme.typography.labelSmall, color = GoldLight)
                        Text("Educator Workspace", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                        Text(profile.displayName, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                    }
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(TeacherTab.entries) { t ->
                    FilterChip(selected = tab == t, onClick = { tab = t }, label = { Text(t.label) })
                }
            }
        }

        when (tab) {
            TeacherTab.OVERVIEW -> {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiMetricCard("Assigned Courses", "${courses.size}", Icons.AutoMirrored.Rounded.MenuBook, Modifier.weight(1f))
                        KpiMetricCard("Students", "${enrollments.size}", Icons.Rounded.Group, Modifier.weight(1f), GoldDark)
                    }
                }
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiMetricCard("Lessons", "${lessons.size}", Icons.AutoMirrored.Rounded.Assignment, Modifier.weight(1f))
                        KpiMetricCard("Quiz Attempts", "${attempts.size}", Icons.Rounded.Quiz, Modifier.weight(1f), NavyPrimary)
                    }
                }
                item { SectionHeader(title = "My Assigned Courses") }
                if (courses.isEmpty()) {
                    item {
                        EmptyStateCard("No courses assigned yet", "An administrator will assign courses to your faculty account.")
                    }
                } else {
                    items(courses, key = { it.id }) { c ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("${c.code} · ${c.title}", style = MaterialTheme.typography.titleMedium)
                                Text(c.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            TeacherTab.LESSONS -> {
                item {
                    Button(
                        onClick = { showLessonDialog = true },
                        enabled = courses.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Create Lesson")
                    }
                }
                if (lessons.isEmpty()) {
                    item { EmptyStateCard("No lessons created", "Create structured lessons and attach PDFs or video links.") }
                } else {
                    items(lessons, key = { it.id }) { l ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(l.topic, style = MaterialTheme.typography.labelSmall, color = GoldDark)
                                        Text(l.title, style = MaterialTheme.typography.titleSmall)
                                    }
                                    StatusPill(if (l.published) "PUBLISHED" else "DRAFT")
                                    IconButton(onClick = { onDeleteLesson(l.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete lesson", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                                Text(l.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                OutlinedButton(onClick = { resourceLesson = l }) {
                                    Icon(Icons.Rounded.AttachFile, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Attach Resource / PDF Link")
                                }
                            }
                        }
                    }
                }
            }

            TeacherTab.TASKS -> {
                item {
                    Button(
                        onClick = { showAssignmentDialog = true },
                        enabled = courses.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Create Assignment")
                    }
                }
                if (assignments.isNotEmpty()) {
                    item { SectionHeader(title = "Published Assignments") }
                    items(assignments, key = { it.id }) { a ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(a.title, style = MaterialTheme.typography.titleSmall)
                                Text("${a.courseTitle} · Due ${a.dueDateText} · ${a.maxMarks} marks", style = MaterialTheme.typography.bodySmall, color = GoldDark)
                            }
                        }
                    }
                }
                item { SectionHeader(title = "Student Submissions") }
                if (submissions.isEmpty()) {
                    item { EmptyStateCard("No submissions yet", "Student submissions will appear here for grading.") }
                } else {
                    items(submissions, key = { it.id }) { sub ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(sub.studentName, style = MaterialTheme.typography.titleSmall)
                                    StatusPill(sub.status)
                                }
                                Text(sub.contentText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (sub.status == "GRADED") {
                                    Text("Marks: ${sub.marks ?: 0} · ${sub.feedback}", style = MaterialTheme.typography.labelMedium, color = NavyPrimary)
                                }
                                OutlinedButton(onClick = { gradingSubmission = sub }) {
                                    Text(if (sub.status == "GRADED") "Update Grade" else "Grade Submission")
                                }
                            }
                        }
                    }
                }
            }

            TeacherTab.QUIZZES -> {
                item {
                    Button(
                        onClick = { showQuizDialog = true },
                        enabled = courses.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = NavyPrimary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Create Quiz")
                    }
                }
                if (quizzes.isEmpty()) {
                    item { EmptyStateCard("No quizzes yet", "Create MCQ or True/False quizzes to evaluate student mastery.") }
                } else {
                    items(quizzes, key = { it.id }) { q ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(q.title, style = MaterialTheme.typography.titleSmall)
                                    Text("${q.questionCount} Qs · ${q.durationMinutes}m", style = MaterialTheme.typography.labelSmall, color = GoldDark)
                                }
                                Text(q.courseTitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                OutlinedButton(onClick = { questionQuiz = q }) {
                                    Text("Add Question")
                                }
                            }
                        }
                    }
                }
                if (attempts.isNotEmpty()) {
                    item { SectionHeader(title = "Recent Quiz Results") }
                    items(attempts, key = { it.id }) { att ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text("${att.studentName} · ${att.quizTitle}", style = MaterialTheme.typography.titleSmall)
                                    Text("${att.score}/${att.totalPoints} points", style = MaterialTheme.typography.bodySmall)
                                }
                                StatusPill("${att.percentage}%")
                            }
                        }
                    }
                }
            }

            TeacherTab.STUDENTS -> {
                if (enrollments.isEmpty()) {
                    item { EmptyStateCard("No enrolled students", "Students enrolled in your assigned courses appear here.", Icons.Rounded.Group) }
                } else {
                    items(enrollments, key = { it.id }) { enr ->
                        val studentAttempts = attempts.filter { it.studentId == enr.studentId }
                        val avgPct = if (studentAttempts.isNotEmpty()) studentAttempts.map { it.percentage }.average().toInt() else null
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(enr.studentName, style = MaterialTheme.typography.titleSmall)
                                    Text("${enr.courseTitle} · ${enr.studentEmail}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                StatusPill(if (avgPct != null) "AVG $avgPct%" else enr.status)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLessonDialog && courses.isNotEmpty()) {
        var courseIdx by remember { mutableIntStateOf(0) }
        var title by remember { mutableStateOf("") }
        var topic by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var content by remember { mutableStateOf("") }
        var video by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showLessonDialog = false },
            title = { Text("Create Lesson") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(courses.size) { i ->
                            FilterChip(selected = courseIdx == i, onClick = { courseIdx = i }, label = { Text(courses[i].code) })
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Lesson Title *") }, singleLine = true)
                    OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("Topic *") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Summary") }, singleLine = true)
                    OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Lesson Content") }, minLines = 2)
                    OutlinedTextField(value = video, onValueChange = { video = it }, label = { Text("Video Link (https://...)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val c = courses[courseIdx]
                    onSaveLesson(null, c.id, c.teacherId.ifBlank { profile.userId }, title, topic, desc, content, video, lessons.size.toLong() + 1L, true)
                    showLessonDialog = false
                }) { Text("Publish") }
            },
            dismissButton = { TextButton(onClick = { showLessonDialog = false }) { Text("Cancel") } }
        )
    }

    if (resourceLesson != null) {
        val target = resourceLesson!!
        var title by remember { mutableStateOf("") }
        var url by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        var type by remember { mutableStateOf(ResourceType.PDF) }
        AlertDialog(
            onDismissRequest = { resourceLesson = null },
            title = { Text("Attach Material") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ResourceType.entries) { rt ->
                            FilterChip(selected = type == rt, onClick = { type = rt }, label = { Text(rt.name) })
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title *") }, singleLine = true)
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("Material URL (https://...)") }, singleLine = true)
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes / Instructions") }, minLines = 2)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAddResource(target.id, target.courseId, target.teacherId, title, type, url, notes)
                    resourceLesson = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { resourceLesson = null }) { Text("Cancel") } }
        )
    }

    if (showAssignmentDialog && courses.isNotEmpty()) {
        var courseIdx by remember { mutableIntStateOf(0) }
        var title by remember { mutableStateOf("") }
        var instructions by remember { mutableStateOf("") }
        var due by remember { mutableStateOf("") }
        var maxMarks by remember { mutableStateOf("100") }
        AlertDialog(
            onDismissRequest = { showAssignmentDialog = false },
            title = { Text("New Assignment") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(courses.size) { i ->
                            FilterChip(selected = courseIdx == i, onClick = { courseIdx = i }, label = { Text(courses[i].code) })
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title *") }, singleLine = true)
                    OutlinedTextField(value = instructions, onValueChange = { instructions = it }, label = { Text("Instructions *") }, minLines = 2)
                    OutlinedTextField(value = due, onValueChange = { due = it }, label = { Text("Deadline (e.g. 2027-01-15) *") }, singleLine = true)
                    OutlinedTextField(value = maxMarks, onValueChange = { maxMarks = it }, label = { Text("Max Marks") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCreateAssignment(courses[courseIdx], title, instructions, due, maxMarks.toLongOrNull() ?: 100L, true)
                    showAssignmentDialog = false
                }) { Text("Publish") }
            },
            dismissButton = { TextButton(onClick = { showAssignmentDialog = false }) { Text("Cancel") } }
        )
    }

    if (gradingSubmission != null) {
        val target = gradingSubmission!!
        var marks by remember { mutableStateOf((target.marks ?: 0L).toString()) }
        var feedback by remember { mutableStateOf(target.feedback) }
        AlertDialog(
            onDismissRequest = { gradingSubmission = null },
            title = { Text("Grade: ${target.studentName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = marks, onValueChange = { marks = it }, label = { Text("Marks") }, singleLine = true)
                    OutlinedTextField(value = feedback, onValueChange = { feedback = it }, label = { Text("Teacher Feedback") }, minLines = 2)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onGradeSubmission(target, marks.toLongOrNull() ?: 0L, feedback)
                    gradingSubmission = null
                }) { Text("Save Grade") }
            },
            dismissButton = { TextButton(onClick = { gradingSubmission = null }) { Text("Cancel") } }
        )
    }

    if (showQuizDialog && courses.isNotEmpty()) {
        var courseIdx by remember { mutableIntStateOf(0) }
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var mins by remember { mutableStateOf("15") }
        var explain by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { showQuizDialog = false },
            title = { Text("Create Quiz") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(courses.size) { i ->
                            FilterChip(selected = courseIdx == i, onClick = { courseIdx = i }, label = { Text(courses[i].code) })
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Quiz Title *") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, singleLine = true)
                    OutlinedTextField(value = mins, onValueChange = { mins = it }, label = { Text("Duration (Minutes)") }, singleLine = true)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = explain, onCheckedChange = { explain = it })
                        Text("Show explanations after submit", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCreateQuiz(courses[courseIdx], title, desc, mins.toLongOrNull() ?: 15L, explain, true)
                    showQuizDialog = false
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showQuizDialog = false }) { Text("Cancel") } }
        )
    }

    if (questionQuiz != null) {
        val target = questionQuiz!!
        var qType by remember { mutableStateOf(QuestionType.MCQ) }
        var prompt by remember { mutableStateOf("") }
        var optA by remember { mutableStateOf("") }
        var optB by remember { mutableStateOf("") }
        var optC by remember { mutableStateOf("") }
        var optD by remember { mutableStateOf("") }
        var correctIdx by remember { mutableIntStateOf(0) }
        var explanation by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { questionQuiz = null },
            title = { Text("Add Question") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = qType == QuestionType.MCQ, onClick = { qType = QuestionType.MCQ; correctIdx = 0 }, label = { Text("MCQ") })
                        FilterChip(selected = qType == QuestionType.TRUE_FALSE, onClick = { qType = QuestionType.TRUE_FALSE; correctIdx = 0 }, label = { Text("True/False") })
                    }
                    OutlinedTextField(value = prompt, onValueChange = { prompt = it }, label = { Text("Question Prompt *") }, minLines = 2)
                    if (qType == QuestionType.MCQ) {
                        OutlinedTextField(value = optA, onValueChange = { optA = it }, label = { Text("Option 1") }, singleLine = true)
                        OutlinedTextField(value = optB, onValueChange = { optB = it }, label = { Text("Option 2") }, singleLine = true)
                        OutlinedTextField(value = optC, onValueChange = { optC = it }, label = { Text("Option 3 (optional)") }, singleLine = true)
                        OutlinedTextField(value = optD, onValueChange = { optD = it }, label = { Text("Option 4 (optional)") }, singleLine = true)
                    }
                    Text("Correct Option Index: ${correctIdx + 1}", style = MaterialTheme.typography.labelSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val maxOpts = if (qType == QuestionType.TRUE_FALSE) 2 else 4
                        repeat(maxOpts) { idx ->
                            FilterChip(selected = correctIdx == idx, onClick = { correctIdx = idx }, label = { Text("${idx + 1}") })
                        }
                    }
                    OutlinedTextField(value = explanation, onValueChange = { explanation = it }, label = { Text("Explanation") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val opts = if (qType == QuestionType.TRUE_FALSE) listOf("True", "False") else listOf(optA, optB, optC, optD)
                    onAddQuestion(target, prompt, qType, opts, correctIdx.toLong(), explanation, 1L)
                    questionQuiz = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { questionQuiz = null }) { Text("Cancel") } }
        )
    }
}
