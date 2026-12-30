package com.example.ui.screens.admin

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
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.School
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
import com.example.data.model.Admission
import com.example.data.model.AdmissionStatus
import com.example.data.model.Announcement
import com.example.data.model.Assignment
import com.example.data.model.Course
import com.example.data.model.CourseEnrollment
import com.example.data.model.Inquiry
import com.example.data.model.TeacherRecord
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.MentorAcademyCrest
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldLight
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.StatusApproved
import com.example.ui.theme.StatusRejected

enum class AdminTab(val label: String) {
    OVERVIEW("Overview"),
    ADMISSIONS("Admissions"),
    COURSES("Courses"),
    USERS("Users"),
    CONTENT("Content")
}

@Composable
fun AdminDashboardScreen(
    adminProfile: UserProfile,
    users: List<UserProfile>,
    teachers: List<TeacherRecord>,
    courses: List<Course>,
    enrollments: List<CourseEnrollment>,
    assignments: List<Assignment>,
    admissions: List<Admission>,
    announcements: List<Announcement>,
    inquiries: List<Inquiry>,
    onInitializeOfficialCourses: () -> Unit,
    onSaveCourse: (String?, String, String, String, String, String, String, String, String, Boolean, String, String) -> Unit,
    onDeleteCourse: (String) -> Unit,
    onEnrollStudent: (UserProfile, Course) -> Unit,
    onUpdateUserRole: (UserProfile, UserRole, Boolean) -> Unit,
    onReviewAdmission: (Admission, AdmissionStatus, String) -> Unit,
    onPublishAnnouncement: (String, String, String) -> Unit,
    onDeleteAnnouncement: (String) -> Unit,
    onMarkInquiryReviewed: (String) -> Unit
) {
    var tab by remember { mutableStateOf(AdminTab.OVERVIEW) }
    var showCourseDialog by remember { mutableStateOf(false) }
    var editingCourse by remember { mutableStateOf<Course?>(null) }
    var enrollingUser by remember { mutableStateOf<UserProfile?>(null) }
    var reviewingAdmission by remember { mutableStateOf<Admission?>(null) }
    var showAnnDialog by remember { mutableStateOf(false) }

    val studentCount = users.count { it.parsedRole == UserRole.STUDENT }
    val pendingAdmissions = admissions.count { it.parsedStatus == AdmissionStatus.PENDING }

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
                        Text("ADMINISTRATOR PANEL", style = MaterialTheme.typography.labelSmall, color = GoldLight)
                        Text("Mentor Academy Control Center", style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Text(adminProfile.email, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                    }
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AdminTab.entries) { t ->
                    FilterChip(selected = tab == t, onClick = { tab = t }, label = { Text(t.label) })
                }
            }
        }

        when (tab) {
            AdminTab.OVERVIEW -> {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiMetricCard("Students", "$studentCount", Icons.Rounded.School, Modifier.weight(1f))
                        KpiMetricCard("Teachers", "${teachers.size}", Icons.Rounded.Group, Modifier.weight(1f), GoldDark)
                    }
                }
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiMetricCard("Courses", "${courses.size}", Icons.AutoMirrored.Rounded.MenuBook, Modifier.weight(1f))
                        KpiMetricCard("Pending Admits", "$pendingAdmissions", Icons.Rounded.HowToReg, Modifier.weight(1f), StatusRejected)
                    }
                }
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiMetricCard("Enrollments", "${enrollments.size}", Icons.Rounded.PersonAdd, Modifier.weight(1f), StatusApproved)
                        KpiMetricCard("Assignments", "${assignments.size}", Icons.AutoMirrored.Rounded.Assignment, Modifier.weight(1f), NavyPrimary)
                    }
                }
                item {
                    SectionHeader(title = "Academy Reports Snapshot")
                }
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Approved Admissions: ${admissions.count { it.parsedStatus == AdmissionStatus.APPROVED }}", style = MaterialTheme.typography.bodyMedium)
                            Text("Rejected Admissions: ${admissions.count { it.parsedStatus == AdmissionStatus.REJECTED }}", style = MaterialTheme.typography.bodyMedium)
                            Text("Published Courses: ${courses.count { it.published }}", style = MaterialTheme.typography.bodyMedium)
                            Text("Active Inquiries: ${inquiries.count { it.status == "NEW" }}", style = MaterialTheme.typography.bodyMedium)
                            Text("Recent Registered Users: ${users.size}", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                if (courses.isEmpty()) {
                    item {
                        Button(
                            onClick = onInitializeOfficialCourses,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = NavyPrimary)
                        ) {
                            Icon(Icons.Rounded.AutoFixHigh, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Initialize Official 4 Courses in Database")
                        }
                    }
                }
            }

            AdminTab.ADMISSIONS -> {
                if (admissions.isEmpty()) {
                    item { EmptyStateCard("No admission applications", "Online applications submitted by students will appear here.") }
                } else {
                    items(admissions, key = { it.id }) { adm ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(adm.referenceNumber, fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelMedium, color = NavyPrimary)
                                    StatusPill(adm.status)
                                }
                                Text("${adm.studentFullName} (Father: ${adm.fatherName})", style = MaterialTheme.typography.titleSmall)
                                Text("${adm.selectedCourseTitle} · ${adm.educationLevel} · ${adm.contactNumber}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Address: ${adm.address}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                OutlinedButton(onClick = { reviewingAdmission = adm }) {
                                    Text("Review / Update Status")
                                }
                            }
                        }
                    }
                }
            }

            AdminTab.COURSES -> {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { editingCourse = null; showCourseDialog = true },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Add Course")
                        }
                        OutlinedButton(onClick = onInitializeOfficialCourses) {
                            Text("Seed 4 Core")
                        }
                    }
                }
                if (courses.isEmpty()) {
                    item { EmptyStateCard("No courses in database", "Tap 'Seed 4 Core' to add English, Mathematics, Chemistry, and Computer Education.") }
                } else {
                    items(courses, key = { it.id }) { c ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${c.code} · ${c.category}", style = MaterialTheme.typography.labelSmall, color = GoldDark)
                                        Text(c.title, style = MaterialTheme.typography.titleSmall)
                                    }
                                    StatusPill(if (c.published) "PUBLISHED" else "DRAFT")
                                    IconButton(onClick = { onDeleteCourse(c.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete course", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                                Text("Faculty: ${c.teacherName.ifBlank { "Unassigned" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                OutlinedButton(onClick = { editingCourse = c; showCourseDialog = true }) {
                                    Text("Edit / Assign Teacher")
                                }
                            }
                        }
                    }
                }
            }

            AdminTab.USERS -> {
                if (users.isEmpty()) {
                    item { EmptyStateCard("No registered users", "Users appear here automatically after signing in with Google.") }
                } else {
                    items(users, key = { it.id }) { u ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(u.displayName, style = MaterialTheme.typography.titleSmall)
                                        Text(u.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    StatusPill(if (u.active) u.role else "INACTIVE")
                                }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    item {
                                        FilterChip(
                                            selected = u.parsedRole == UserRole.STUDENT,
                                            onClick = { onUpdateUserRole(u, UserRole.STUDENT, u.active) },
                                            label = { Text("Student") }
                                        )
                                    }
                                    item {
                                        FilterChip(
                                            selected = u.parsedRole == UserRole.TEACHER,
                                            onClick = { onUpdateUserRole(u, UserRole.TEACHER, u.active) },
                                            label = { Text("Teacher") }
                                        )
                                    }
                                    item {
                                        FilterChip(
                                            selected = u.parsedRole == UserRole.ADMIN,
                                            onClick = { onUpdateUserRole(u, UserRole.ADMIN, u.active) },
                                            label = { Text("Admin") }
                                        )
                                    }
                                    item {
                                        OutlinedButton(onClick = { onUpdateUserRole(u, u.parsedRole, !u.active) }) {
                                            Text(if (u.active) "Deactivate" else "Activate")
                                        }
                                    }
                                    if (courses.isNotEmpty() && u.parsedRole == UserRole.STUDENT) {
                                        item {
                                            OutlinedButton(onClick = { enrollingUser = u }) {
                                                Text("Enroll")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AdminTab.CONTENT -> {
                item {
                    Button(
                        onClick = { showAnnDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)
                    ) {
                        Icon(Icons.Rounded.Campaign, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Publish Announcement")
                    }
                }
                items(announcements, key = { it.id }) { ann ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${ann.audience} · ${ann.title}", style = MaterialTheme.typography.titleSmall)
                                Text(ann.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onDeleteAnnouncement(ann.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
                item { SectionHeader(title = "Contact Inquiries") }
                if (inquiries.isEmpty()) {
                    item { EmptyStateCard("No inquiries", "Contact messages submitted from the Contact page appear here.") }
                } else {
                    items(inquiries, key = { it.id }) { inq ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(inq.subject, style = MaterialTheme.typography.titleSmall)
                                    StatusPill(inq.status)
                                }
                                Text("${inq.name} · ${inq.email}", style = MaterialTheme.typography.bodySmall, color = GoldDark)
                                Text(inq.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (inq.status == "NEW") {
                                    TextButton(onClick = { onMarkInquiryReviewed(inq.id) }) {
                                        Text("Mark Reviewed")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCourseDialog) {
        val existing = editingCourse
        var title by remember { mutableStateOf(existing?.title ?: "") }
        var code by remember { mutableStateOf(existing?.code ?: "") }
        var category by remember { mutableStateOf(existing?.category ?: "Sciences") }
        var summary by remember { mutableStateOf(existing?.summary ?: "") }
        var desc by remember { mutableStateOf(existing?.description ?: "") }
        var topics by remember { mutableStateOf(existing?.topics?.joinToString(", ") ?: "") }
        var level by remember { mutableStateOf(existing?.level ?: "Foundation") }
        var duration by remember { mutableStateOf(existing?.durationLabel ?: "12 Weeks") }
        var published by remember { mutableStateOf(existing?.published ?: true) }
        var teacherIdx by remember {
            mutableIntStateOf(
                teachers.indexOfFirst { it.userId == existing?.teacherId }.coerceAtLeast(-1)
            )
        }
        AlertDialog(
            onDismissRequest = { showCourseDialog = false },
            title = { Text(if (existing == null) "Add Course" else "Edit Course") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Course Title *") }, singleLine = true)
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Code (e.g. PHY-101) *") }, singleLine = true)
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true)
                    OutlinedTextField(value = summary, onValueChange = { summary = it }, label = { Text("Short Summary *") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Full Description") }, minLines = 2)
                    OutlinedTextField(value = topics, onValueChange = { topics = it }, label = { Text("Topics (comma separated)") }, singleLine = true)
                    OutlinedTextField(value = duration, onValueChange = { duration = it }, label = { Text("Duration") }, singleLine = true)
                    if (teachers.isNotEmpty()) {
                        Text("Assign Teacher:", style = MaterialTheme.typography.labelSmall)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(teachers.size) { i ->
                                FilterChip(selected = teacherIdx == i, onClick = { teacherIdx = i }, label = { Text(teachers[i].displayName) })
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = published, onCheckedChange = { published = it })
                        Text("Published", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val t = teachers.getOrNull(teacherIdx)
                    onSaveCourse(
                        existing?.id, title, code, category,
                        summary.ifBlank { title }, desc.ifBlank { summary.ifBlank { title } },
                        topics, level, duration, published,
                        t?.userId ?: existing?.teacherId.orEmpty(),
                        t?.displayName ?: existing?.teacherName.orEmpty().ifBlank { "To Be Assigned" }
                    )
                    showCourseDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showCourseDialog = false }) { Text("Cancel") } }
        )
    }

    if (enrollingUser != null) {
        val student = enrollingUser!!
        var courseIdx by remember { mutableIntStateOf(0) }
        AlertDialog(
            onDismissRequest = { enrollingUser = null },
            title = { Text("Enroll ${student.displayName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    courses.forEachIndexed { idx, c ->
                        FilterChip(
                            selected = courseIdx == idx,
                            onClick = { courseIdx = idx },
                            label = { Text("${c.code} · ${c.title}") }
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onEnrollStudent(student, courses[courseIdx])
                    enrollingUser = null
                }) { Text("Enroll") }
            },
            dismissButton = { TextButton(onClick = { enrollingUser = null }) { Text("Cancel") } }
        )
    }

    if (reviewingAdmission != null) {
        val adm = reviewingAdmission!!
        var notes by remember { mutableStateOf(adm.adminNotes) }
        var status by remember { mutableStateOf(adm.parsedStatus) }
        AlertDialog(
            onDismissRequest = { reviewingAdmission = null },
            title = { Text("Review ${adm.referenceNumber}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${adm.studentFullName} — ${adm.selectedCourseTitle}", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AdmissionStatus.entries.forEach { st ->
                            FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st.name) })
                        }
                    }
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Admin Notes") }, minLines = 2)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onReviewAdmission(adm, status, notes)
                    reviewingAdmission = null
                }) { Text("Save Status") }
            },
            dismissButton = { TextButton(onClick = { reviewingAdmission = null }) { Text("Cancel") } }
        )
    }

    if (showAnnDialog) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var audience by remember { mutableStateOf("ALL") }
        AlertDialog(
            onDismissRequest = { showAnnDialog = false },
            title = { Text("Publish Announcement") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("ALL", "STUDENTS", "TEACHERS").forEach { aud ->
                            FilterChip(selected = audience == aud, onClick = { audience = aud }, label = { Text(aud) })
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title *") }, singleLine = true)
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Message *") }, minLines = 3)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onPublishAnnouncement(title, body, audience)
                    showAnnDialog = false
                }) { Text("Publish") }
            },
            dismissButton = { TextButton(onClick = { showAnnDialog = false }) { Text("Cancel") } }
        )
    }
}
