package com.example.ui.screens.erp.student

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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Grade
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Announcement
import com.example.data.model.AppNotification
import com.example.data.model.Assignment
import com.example.data.model.AssignmentSubmission
import com.example.data.model.Course
import com.example.data.model.CourseEnrollment
import com.example.data.model.InvoiceStatus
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
import com.example.ui.screens.student.StudentDashboardScreen
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldLight
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.StatusApproved
import com.example.ui.theme.StatusRejected
import com.example.ui.theme.TealPrimary
import com.example.util.ErpExportHelper
import com.example.util.ErpFormatters
import com.example.viewmodel.ErpViewModel

enum class StudentErpSection(val label: String) {
    OVERVIEW("Dashboard"),
    ATTENDANCE("Attendance"),
    RESULTS("Results"),
    GROWTH("My Growth"),
    FEES("Fee Status"),
    LIBRARY("Library"),
    LMS("Lessons & Homework")
}

@Composable
fun StudentErpPortalScreen(
    profile: UserProfile,
    erpVm: ErpViewModel,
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
    onToggleLesson: (String, String, Boolean) -> Unit,
    onSubmitAssignment: (Assignment, String, String, String) -> Unit,
    onSubmitQuiz: (Quiz, List<QuizQuestion>, List<Long>, (QuizAttempt) -> Unit) -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    onEditProfile: (String, String, String, String, String) -> Unit
) {
    val context = LocalContext.current
    var section by remember { mutableStateOf(StudentErpSection.OVERVIEW) }

    val studentDocs by erpVm.students.collectAsStateWithLifecycle()
    val attendance by erpVm.attendance.collectAsStateWithLifecycle()
    val timetables by erpVm.timetables.collectAsStateWithLifecycle()
    val marks by erpVm.examMarks.collectAsStateWithLifecycle()
    val progress by erpVm.studentProgress.collectAsStateWithLifecycle()
    val invoices by erpVm.invoices.collectAsStateWithLifecycle()
    val payments by erpVm.payments.collectAsStateWithLifecycle()
    val library by erpVm.library.collectAsStateWithLifecycle()
    val settings by erpVm.settings.collectAsStateWithLifecycle()

    val student = studentDocs.firstOrNull()
    val attPct = ErpFormatters.calculateAttendancePercentage(attendance)
    val totalDue = invoices.sumOf { it.balanceDue }
    val avgPct = if (marks.isEmpty()) 0 else marks.map { it.percentage }.average().toInt()

    if (section == StudentErpSection.LMS) {
        Column(Modifier.fillMaxSize()) {
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(StudentErpSection.entries) { item ->
                    FilterChip(
                        selected = section == item, onClick = { section = item }, label = { Text(item.label) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = TealPrimary, selectedLabelColor = Color.White)
                    )
                }
            }
            StudentDashboardScreen(
                profile = profile, courses = courses, enrollments = enrollments,
                lessons = lessons, resources = resources, completions = completions,
                assignments = assignments, submissions = submissions, quizzes = quizzes,
                questions = questions, attempts = attempts, announcements = announcements,
                notifications = notifications, onToggleLesson = onToggleLesson,
                onSubmitAssignment = onSubmitAssignment, onSubmitQuiz = onSubmitQuiz,
                onMarkNotificationRead = onMarkNotificationRead, onEditProfile = onEditProfile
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
                        Text("STUDENT PORTAL", style = MaterialTheme.typography.labelSmall, color = GoldLight)
                        Text(student?.fullName ?: profile.displayName, style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Text(
                            if (student != null) "${student.studentCode} • ${student.className} • ${student.batchName}" else profile.email,
                            style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(StudentErpSection.entries) { item ->
                    FilterChip(
                        selected = section == item, onClick = { section = item }, label = { Text(item.label) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = TealPrimary, selectedLabelColor = Color.White)
                    )
                }
            }
        }
        item {
            when (section) {
                StudentErpSection.OVERVIEW -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KpiMetricCard("Attendance", "$attPct%", Icons.Rounded.EventAvailable, Modifier.weight(1f), TealPrimary)
                            KpiMetricCard("Avg Result", "$avgPct%", Icons.Rounded.Grade, Modifier.weight(1f), NavyPrimary)
                        }
                        KpiMetricCard("Pending Fee Balance", ErpFormatters.formatPkr(totalDue), Icons.Rounded.AccountBalanceWallet, Modifier.fillMaxWidth(), if (totalDue > 0L) GoldDark else StatusApproved)
                        SectionHeader(eyebrow = "Today & Upcoming", title = "My Weekly Timetable")
                        val mySlots = timetables.filter { student == null || student.batchId.isBlank() || it.batchId == student.batchId }
                        if (mySlots.isEmpty()) EmptyStateCard("Timetable Pending", "Your class timings will appear here once published.")
                        mySlots.forEach { slot ->
                            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                                Column(Modifier.padding(12.dp)) {
                                    Text("${slot.dayOfWeek} • ${slot.startTime}–${slot.endTime} (${slot.room})", style = MaterialTheme.typography.labelSmall, color = TealPrimary, fontWeight = FontWeight.Bold)
                                    Text("${slot.subject} — ${slot.teacherName}", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
                StudentErpSection.ATTENDANCE -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeader(eyebrow = "Overall: $attPct%", title = "Attendance History")
                        if (attendance.isEmpty()) EmptyStateCard("No Attendance Yet", "Daily roll marks will sync here automatically.")
                        attendance.forEach { rec ->
                            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column { Text(rec.displayDate, fontWeight = FontWeight.Bold); Text(rec.batchName, style = MaterialTheme.typography.bodySmall) }
                                    StatusPill(rec.parsedStatus.label, TealPrimary)
                                }
                            }
                        }
                    }
                }
                StudentErpSection.RESULTS -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(eyebrow = "Examinations", title = "My Result Cards")
                        if (marks.isNotEmpty()) {
                            Button(onClick = { ErpExportHelper.shareResultCardPdf(context, student?.fullName ?: profile.displayName, student?.studentCode ?: "STD", marks, settings) }, colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)) {
                                Icon(Icons.Rounded.PictureAsPdf, null); Spacer(Modifier.width(4.dp)); Text("Download Result Card PDF")
                            }
                        } else EmptyStateCard("No Results Published", "Exam marks will appear here after teacher evaluation.")
                        marks.forEach { m ->
                            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column { Text("${m.examTitle} (${m.subject})", fontWeight = FontWeight.Bold); Text("${m.obtainedMarks}/${m.totalMarks} • ${m.percentage}%", style = MaterialTheme.typography.bodySmall) }
                                    StatusPill("Grade ${m.grade}", TealPrimary)
                                }
                            }
                        }
                    }
                }
                StudentErpSection.GROWTH -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(eyebrow = "Independent Thinking", title = "10-Skill Learning Profile")
                        val latest = progress.firstOrNull()
                        if (latest == null) EmptyStateCard("No Progress Review Yet", "Your mentor will evaluate conceptual clarity and study habits here.")
                        else {
                            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Recorded ${latest.recordedDate} by ${latest.teacherName}", style = MaterialTheme.typography.labelSmall, color = TealPrimary)
                                    latest.skillScores.forEach { (skill, score) ->
                                        Column {
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text(skill, style = MaterialTheme.typography.bodySmall)
                                                Text("$score/5", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                            }
                                            LinearProgressIndicator(progress = { (score / 5f).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(6.dp), color = TealPrimary)
                                        }
                                    }
                                    if (latest.strengths.isNotBlank()) Text("Strengths: ${latest.strengths}", style = MaterialTheme.typography.bodySmall)
                                    if (latest.improvementAreas.isNotBlank()) Text("Focus Areas: ${latest.improvementAreas}", style = MaterialTheme.typography.bodySmall)
                                    if (latest.goals.isNotBlank()) Text("Next Goal: ${latest.goals}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = NavyPrimary)
                                }
                            }
                        }
                    }
                }
                StudentErpSection.FEES -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(eyebrow = "Read-Only Statement • PKR", title = "My Fee Status", subtitle = "View invoices and payment receipts (contact academy office for payments).")
                        if (invoices.isEmpty()) EmptyStateCard("No Fee Invoices", "Monthly invoices issued by administration appear here.")
                        invoices.forEach { inv ->
                            val c = if (inv.parsedStatus == InvoiceStatus.PAID) StatusApproved else if (inv.parsedStatus == InvoiceStatus.PARTIAL) GoldDark else StatusRejected
                            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                                Column(Modifier.padding(12.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(ErpFormatters.formatBillingMonthLabel(inv.billingMonth), fontWeight = FontWeight.Bold)
                                        StatusPill(inv.parsedStatus.label, c)
                                    }
                                    Text("Payable: ${ErpFormatters.formatPkr(inv.totalPayable)}  |  Paid: ${ErpFormatters.formatPkr(inv.paidAmount)}  |  Due: ${ErpFormatters.formatPkr(inv.balanceDue)}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                        payments.forEach { pay ->
                            val inv = invoices.firstOrNull { it.id == pay.invoiceId }
                            OutlinedButton(onClick = { ErpExportHelper.shareFeeReceiptPdf(context, pay, inv, settings) }, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Rounded.PictureAsPdf, null); Spacer(Modifier.width(4.dp)); Text("Receipt ${pay.receiptNumber} (${ErpFormatters.formatPkr(pay.amount)})")
                            }
                        }
                    }
                }
                StudentErpSection.LIBRARY -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeader(eyebrow = "Study Resources", title = "Digital Library")
                        if (library.isEmpty()) EmptyStateCard("No Library Items", "PDF notes and worksheets shared by teachers will appear here.")
                        library.forEach { r ->
                            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                                Column(Modifier.padding(12.dp)) {
                                    Text("${r.title} (${r.parsedType.name})", fontWeight = FontWeight.Bold)
                                    Text("${r.subject} • ${r.className} • ${r.topic}", style = MaterialTheme.typography.bodySmall, color = TealPrimary)
                                }
                            }
                        }
                    }
                }
                StudentErpSection.LMS -> Unit
            }
        }
    }
}
