package com.example.ui.screens.erp.teacher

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Reply
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Assignment
import com.example.data.model.AssignmentSubmission
import com.example.data.model.AttendanceStatus
import com.example.data.model.Course
import com.example.data.model.CourseEnrollment
import com.example.data.model.ErpExam
import com.example.data.model.ErpLibraryResource
import com.example.data.model.ErpParentMessage
import com.example.data.model.ErpStudent
import com.example.data.model.ErpStudentProgress
import com.example.data.model.Lesson
import com.example.data.model.QuestionType
import com.example.data.model.Quiz
import com.example.data.model.QuizAttempt
import com.example.data.model.ResourceType
import com.example.data.model.StudentStatus
import com.example.data.model.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MentorAcademyCrest
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.screens.teacher.TeacherDashboardScreen
import com.example.ui.theme.GoldLight
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.StatusApproved
import com.example.ui.theme.StatusPending
import com.example.ui.theme.TealPrimary
import com.example.util.ErpFormatters
import com.example.viewmodel.ErpViewModel
import kotlin.math.roundToLong

enum class TeacherErpSection(val label: String) {
    ATTENDANCE("Attendance"),
    EXAMS("Exams & Marks"),
    DEVELOPMENT("10-Skill Growth"),
    TIMETABLE("Timetable"),
    LIBRARY("Library"),
    MESSAGES("Parent Inbox"),
    LMS("Lessons & Homework")
}

@Composable
fun TeacherErpPortalScreen(
    profile: UserProfile,
    erpVm: ErpViewModel,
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
    var section by remember { mutableStateOf(TeacherErpSection.ATTENDANCE) }

    val allBatches by erpVm.batches.collectAsStateWithLifecycle()
    val allStudents by erpVm.students.collectAsStateWithLifecycle()
    val attendance by erpVm.attendance.collectAsStateWithLifecycle()
    val timetables by erpVm.timetables.collectAsStateWithLifecycle()
    val exams by erpVm.exams.collectAsStateWithLifecycle()
    val marks by erpVm.examMarks.collectAsStateWithLifecycle()
    val progressList by erpVm.studentProgress.collectAsStateWithLifecycle()
    val library by erpVm.library.collectAsStateWithLifecycle()
    val messages by erpVm.parentMessages.collectAsStateWithLifecycle()

    val myBatches = remember(allBatches, profile.userId) {
        allBatches.filter { it.teacherId == profile.userId || profile.userId in it.extraTeacherIds || it.teacherId.isBlank() }
    }
    var selectedBatch by remember(myBatches) { mutableStateOf(myBatches.firstOrNull()) }
    val todayKey = remember { ErpFormatters.formatDateKey() }
    val todayDisplay = remember { ErpFormatters.formatDisplayDate() }

    var showExamDialog by remember { mutableStateOf(false) }
    var marksExam by remember { mutableStateOf<ErpExam?>(null) }
    var assessingStudent by remember { mutableStateOf<ErpStudent?>(null) }
    var showLibDialog by remember { mutableStateOf(false) }
    var replyingMsg by remember { mutableStateOf<ErpParentMessage?>(null) }

    if (section == TeacherErpSection.LMS) {
        Column(Modifier.fillMaxSize()) {
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(TeacherErpSection.entries) { item ->
                    FilterChip(
                        selected = section == item,
                        onClick = { section = item },
                        label = { Text(item.label) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = TealPrimary, selectedLabelColor = Color.White)
                    )
                }
            }
            TeacherDashboardScreen(
                profile = profile, courses = courses, enrollments = enrollments,
                lessons = lessons, assignments = assignments, submissions = submissions,
                quizzes = quizzes, attempts = attempts,
                onSaveLesson = onSaveLesson, onDeleteLesson = onDeleteLesson,
                onAddResource = onAddResource, onCreateAssignment = onCreateAssignment,
                onGradeSubmission = onGradeSubmission, onCreateQuiz = onCreateQuiz,
                onAddQuestion = onAddQuestion
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = NavyPrimary), shape = RoundedCornerShape(18.dp)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    MentorAcademyCrest(size = 52.dp, onDarkSurface = true)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("TEACHER PORTAL", style = MaterialTheme.typography.labelSmall, color = GoldLight)
                        Text(profile.displayName, style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Text("${myBatches.size} assigned batch(es) • $todayDisplay", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f))
                    }
                }
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(TeacherErpSection.entries) { item ->
                    FilterChip(
                        selected = section == item,
                        onClick = { section = item },
                        label = { Text(item.label) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = TealPrimary, selectedLabelColor = Color.White)
                    )
                }
            }
        }
        item {
            when (section) {
                TeacherErpSection.ATTENDANCE -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(eyebrow = "Daily Attendance • $todayDisplay", title = "Mark Batch Roll")
                        if (myBatches.isEmpty()) {
                            EmptyStateCard("No Batches Assigned", "Ask administration to assign you to a batch.")
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(myBatches) { b -> FilterChip(selected = selectedBatch?.id == b.id, onClick = { selectedBatch = b }, label = { Text(b.batchName) }) }
                            }
                            selectedBatch?.let { b ->
                                val bStudents = allStudents.filter { it.batchId == b.id && it.parsedStatus == StudentStatus.ACTIVE }
                                Button(onClick = { erpVm.markAllPresent(b, bStudents, todayKey, todayDisplay, profile.displayName, "TEACHER") }, colors = ButtonDefaults.buttonColors(containerColor = StatusApproved)) {
                                    Icon(Icons.Rounded.DoneAll, null); Spacer(Modifier.width(6.dp)); Text("Mark All Present")
                                }
                                bStudents.forEach { st ->
                                    val rec = attendance.firstOrNull { it.batchId == b.id && it.dateKey == todayKey && it.studentId == st.id }
                                    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                                        Column(Modifier.padding(10.dp)) {
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text(st.fullName, fontWeight = FontWeight.SemiBold)
                                                if (rec != null) StatusPill(rec.parsedStatus.label, TealPrimary)
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                AttendanceStatus.entries.forEach { status ->
                                                    FilterChip(
                                                        selected = rec?.parsedStatus == status,
                                                        onClick = { erpVm.markAttendance(st, b, status, "", todayKey, todayDisplay, profile.displayName, "TEACHER") },
                                                        label = { Text(status.label) }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                TeacherErpSection.EXAMS -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(eyebrow = "Assessments", title = "Exams & Marks Entry")
                        Button(onClick = { showExamDialog = true }, colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)) {
                            Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(4.dp)); Text("New Subject Test")
                        }
                        if (exams.isEmpty()) EmptyStateCard("No Tests Yet", "Create a subject test for your assigned batch.")
                        exams.forEach { ex ->
                            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(ex.title, fontWeight = FontWeight.Bold)
                                        Text("${ex.subject} • ${ex.batchName} • ${ex.examDate} • /${ex.totalMarks}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    OutlinedButton(onClick = { marksExam = ex }) { Text("Enter Marks") }
                                }
                            }
                        }
                    }
                }
                TeacherErpSection.DEVELOPMENT -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(
                            eyebrow = "Mentor Academy Philosophy",
                            title = "10-Skill Learner Development",
                            subtitle = "Evaluate independent learning habits objectively (1–5 scale) with goals & feedback."
                        )
                        allStudents.filter { myBatches.any { b -> b.id == it.batchId } || myBatches.isEmpty() }.forEach { st ->
                            val latest = progressList.firstOrNull { it.studentId == st.id }
                            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(st.fullName, fontWeight = FontWeight.Bold)
                                        Text(latest?.let { "Latest: ${String.format("%.1f", it.averageScore)}/5 on ${it.recordedDate}" } ?: "Not evaluated yet", style = MaterialTheme.typography.bodySmall, color = TealPrimary)
                                    }
                                    Button(onClick = { assessingStudent = st }, colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)) {
                                        Icon(Icons.Rounded.Psychology, null); Spacer(Modifier.width(4.dp)); Text("Assess")
                                    }
                                }
                            }
                        }
                    }
                }
                TeacherErpSection.TIMETABLE -> {
                    val mySlots = timetables.filter { it.teacherId == profile.userId || myBatches.any { b -> b.id == it.batchId } }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeader(eyebrow = "Weekly Schedule", title = "My Teaching Timetable")
                        if (mySlots.isEmpty()) EmptyStateCard("No Classes Scheduled", "Administration will assign your timetable slots.")
                        mySlots.forEach { slot ->
                            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                                Column(Modifier.padding(12.dp)) {
                                    Text("${slot.dayOfWeek} • ${slot.startTime}–${slot.endTime} (${slot.room})", style = MaterialTheme.typography.labelSmall, color = TealPrimary, fontWeight = FontWeight.Bold)
                                    Text("${slot.subject} — ${slot.batchName}", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
                TeacherErpSection.LIBRARY -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(eyebrow = "Digital Library", title = "Share Learning Resources")
                        Button(onClick = { showLibDialog = true }, colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)) {
                            Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(4.dp)); Text("Add Notes / Worksheet")
                        }
                        library.forEach { r ->
                            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                                Column(Modifier.padding(12.dp)) {
                                    Text("${r.title} (${r.parsedType.name})", fontWeight = FontWeight.Bold)
                                    Text("${r.subject} • ${r.className} • ${r.dateText}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
                TeacherErpSection.MESSAGES -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(eyebrow = "Private Channel", title = "Parent Messages")
                        if (messages.isEmpty()) EmptyStateCard("No Messages", "Messages from parents of your assigned classes appear here.")
                        messages.forEach { msg ->
                            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                                Column(Modifier.padding(12.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${msg.parentName} (${msg.studentName})", fontWeight = FontWeight.Bold)
                                        StatusPill(msg.status, if (msg.status == "REPLIED") StatusApproved else StatusPending)
                                    }
                                    Text(msg.subject, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                                    Text(msg.message, style = MaterialTheme.typography.bodySmall)
                                    if (msg.replyText.isNotBlank()) Text("Reply: ${msg.replyText}", color = TealPrimary, style = MaterialTheme.typography.bodySmall)
                                    else TextButton(onClick = { replyingMsg = msg }) { Icon(Icons.Rounded.Reply, null); Text("Reply") }
                                }
                            }
                        }
                    }
                }
                TeacherErpSection.LMS -> Unit
            }
        }
    }

    if (showExamDialog) {
        var title by remember { mutableStateOf("Weekly Test") }
        var subj by remember { mutableStateOf("Mathematics") }
        var total by remember { mutableStateOf("50") }
        var b by remember { mutableStateOf(myBatches.firstOrNull()) }
        AlertDialog(
            onDismissRequest = { showExamDialog = false },
            title = { Text("Create Test / Exam") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text("Title *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(subj, { subj = it }, label = { Text("Subject *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(total, { total = it }, label = { Text("Total Marks") }, modifier = Modifier.fillMaxWidth())
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(myBatches) { item -> FilterChip(selected = b?.id == item.id, onClick = { b = item }, label = { Text(item.batchName) }) }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    erpVm.createExam(ErpExam(title = title, className = b?.className ?: "", batchId = b?.id ?: "", batchName = b?.batchName ?: "", subject = subj, teacherId = profile.userId, teacherName = profile.displayName, examDate = todayDisplay, totalMarks = total.toLongOrNull() ?: 50L), profile.displayName, "TEACHER")
                    showExamDialog = false
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showExamDialog = false }) { Text("Cancel") } }
        )
    }

    marksExam?.let { ex ->
        val list = allStudents.filter { ex.batchId.isBlank() || it.batchId == ex.batchId }
        AlertDialog(
            onDismissRequest = { marksExam = null },
            title = { Text("Marks: ${ex.title}") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    list.forEach { st ->
                        val prev = marks.firstOrNull { it.examId == ex.id && it.studentId == st.id }
                        var score by remember { mutableStateOf((prev?.obtainedMarks ?: 0L).toString()) }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(st.fullName, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            OutlinedTextField(score, { score = it }, modifier = Modifier.width(70.dp), singleLine = true)
                            Button(onClick = { erpVm.saveMark(ex, st, score.toLongOrNull() ?: 0L, "", profile.displayName, "TEACHER") }) { Text("Save") }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { marksExam = null }) { Text("Done") } }
        )
    }

    assessingStudent?.let { st ->
        TenSkillAssessmentDialog(
            studentName = st.fullName,
            onDismiss = { assessingStudent = null },
            onSave = { draft -> erpVm.saveProgress(draft, st, profile.displayName); assessingStudent = null }
        )
    }

    if (showLibDialog) {
        var title by remember { mutableStateOf("") }
        var subj by remember { mutableStateOf("English") }
        var url by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showLibDialog = false },
            title = { Text("Add Learning Resource") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text("Title *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(subj, { subj = it }, label = { Text("Subject") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(url, { url = it }, label = { Text("Link / PDF URL") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = { erpVm.addLibraryResource(ErpLibraryResource(title = title, subject = subj, url = url), profile.displayName); showLibDialog = false }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showLibDialog = false }) { Text("Cancel") } }
        )
    }

    replyingMsg?.let { msg ->
        var reply by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { replyingMsg = null },
            title = { Text("Reply to ${msg.parentName}") },
            text = { OutlinedTextField(reply, { reply = it }, label = { Text("Response") }, modifier = Modifier.fillMaxWidth(), minLines = 3) },
            confirmButton = { Button(onClick = { erpVm.replyParentMessage(msg.id, reply, profile.displayName); replyingMsg = null }) { Text("Send") } },
            dismissButton = { TextButton(onClick = { replyingMsg = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun TenSkillAssessmentDialog(
    studentName: String,
    onDismiss: () -> Unit,
    onSave: (ErpStudentProgress) -> Unit
) {
    var conceptual by remember { mutableFloatStateOf(3f) }
    var critical by remember { mutableFloatStateOf(3f) }
    var problem by remember { mutableFloatStateOf(3f) }
    var comm by remember { mutableFloatStateOf(3f) }
    var reading by remember { mutableFloatStateOf(3f) }
    var writing by remember { mutableFloatStateOf(3f) }
    var practical by remember { mutableFloatStateOf(3f) }
    var participation by remember { mutableFloatStateOf(3f) }
    var homework by remember { mutableFloatStateOf(3f) }
    var independent by remember { mutableFloatStateOf(3f) }
    var strengths by remember { mutableStateOf("") }
    var improve by remember { mutableStateOf("") }
    var goals by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("10-Skill Review: $studentName") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SkillSlider("Conceptual Understanding", conceptual) { conceptual = it }
                SkillSlider("Critical Thinking", critical) { critical = it }
                SkillSlider("Problem Solving", problem) { problem = it }
                SkillSlider("Communication", comm) { comm = it }
                SkillSlider("Reading Skills", reading) { reading = it }
                SkillSlider("Writing Skills", writing) { writing = it }
                SkillSlider("Practical Application", practical) { practical = it }
                SkillSlider("Class Participation", participation) { participation = it }
                SkillSlider("Homework Consistency", homework) { homework = it }
                SkillSlider("Independent Learning", independent) { independent = it }
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(strengths, { strengths = it }, label = { Text("Strengths") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(improve, { improve = it }, label = { Text("Areas Needing Improvement") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(goals, { goals = it }, label = { Text("Next Learning Goal") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    ErpStudentProgress(
                        conceptualUnderstanding = conceptual.roundToLong(),
                        criticalThinking = critical.roundToLong(),
                        problemSolving = problem.roundToLong(),
                        communication = comm.roundToLong(),
                        readingSkills = reading.roundToLong(),
                        writingSkills = writing.roundToLong(),
                        practicalApplication = practical.roundToLong(),
                        classParticipation = participation.roundToLong(),
                        homeworkConsistency = homework.roundToLong(),
                        independentLearning = independent.roundToLong(),
                        strengths = strengths, improvementAreas = improve, goals = goals
                    )
                )
            }, colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)) { Text("Save Review") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun SkillSlider(label: String, value: Float, onChange: (Float) -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall)
            Text("${value.roundToLong()}/5", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = TealPrimary)
        }
        Slider(value = value, onValueChange = onChange, valueRange = 1f..5f, steps = 3)
    }
}
