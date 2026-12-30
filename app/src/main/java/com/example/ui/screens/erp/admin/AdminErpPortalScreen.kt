package com.example.ui.screens.erp.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.example.ui.components.MentorAcademyCrest
import com.example.ui.screens.admin.AdminDashboardScreen
import com.example.ui.theme.GoldLight
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.TealPrimary
import com.example.viewmodel.ErpViewModel

enum class AdminErpSection(val label: String) {
    OVERVIEW("Dashboard"),
    STUDENTS("Students"),
    STAFF_BATCH("Staff & Batches"),
    FINANCE("Fees & Accounts"),
    OPERATIONS("Attend / Exams / Inv"),
    REPORTS("Reports"),
    SETTINGS("Users & Settings"),
    LMS("LMS & Admissions")
}

@Composable
fun AdminErpPortalScreen(
    adminProfile: UserProfile,
    erpVm: ErpViewModel,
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
    var section by remember { mutableStateOf(AdminErpSection.OVERVIEW) }

    val students by erpVm.students.collectAsStateWithLifecycle()
    val parents by erpVm.parents.collectAsStateWithLifecycle()
    val parentLinks by erpVm.parentLinks.collectAsStateWithLifecycle()
    val staff by erpVm.staff.collectAsStateWithLifecycle()
    val staffAttendance by erpVm.staffAttendance.collectAsStateWithLifecycle()
    val batches by erpVm.batches.collectAsStateWithLifecycle()
    val timetables by erpVm.timetables.collectAsStateWithLifecycle()
    val attendance by erpVm.attendance.collectAsStateWithLifecycle()
    val invoices by erpVm.invoices.collectAsStateWithLifecycle()
    val payments by erpVm.payments.collectAsStateWithLifecycle()
    val expenses by erpVm.expenses.collectAsStateWithLifecycle()
    val salaries by erpVm.salaries.collectAsStateWithLifecycle()
    val exams by erpVm.exams.collectAsStateWithLifecycle()
    val marks by erpVm.examMarks.collectAsStateWithLifecycle()
    val progress by erpVm.studentProgress.collectAsStateWithLifecycle()
    val library by erpVm.library.collectAsStateWithLifecycle()
    val parentMessages by erpVm.parentMessages.collectAsStateWithLifecycle()
    val inventory by erpVm.inventory.collectAsStateWithLifecycle()
    val stockMovements by erpVm.stockMovements.collectAsStateWithLifecycle()
    val settings by erpVm.settings.collectAsStateWithLifecycle()
    val auditLogs by erpVm.auditLogs.collectAsStateWithLifecycle()

    if (section == AdminErpSection.LMS) {
        Column(modifier = Modifier.fillMaxSize()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(AdminErpSection.entries) { item ->
                    FilterChip(
                        selected = section == item,
                        onClick = { section = item },
                        label = { Text(item.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TealPrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
            AdminDashboardScreen(
                adminProfile = adminProfile,
                users = users, teachers = teachers, courses = courses,
                enrollments = enrollments, assignments = assignments,
                admissions = admissions, announcements = announcements, inquiries = inquiries,
                onInitializeOfficialCourses = onInitializeOfficialCourses,
                onSaveCourse = onSaveCourse, onDeleteCourse = onDeleteCourse,
                onEnrollStudent = onEnrollStudent, onUpdateUserRole = onUpdateUserRole,
                onReviewAdmission = onReviewAdmission, onPublishAnnouncement = onPublishAnnouncement,
                onDeleteAnnouncement = onDeleteAnnouncement, onMarkInquiryReviewed = onMarkInquiryReviewed
            )
        }
        return
    }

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
                    MentorAcademyCrest(size = 54.dp, onDarkSurface = true)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("ADMINISTRATION ERP", style = MaterialTheme.typography.labelSmall, color = GoldLight)
                        Text(settings.academyName, style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Text("Session ${settings.academicSession} • PKR • Asia/Karachi", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f))
                    }
                }
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AdminErpSection.entries) { item ->
                    FilterChip(
                        selected = section == item,
                        onClick = { section = item },
                        label = { Text(item.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TealPrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }
        item {
            when (section) {
                AdminErpSection.OVERVIEW -> AdminOverviewSection(
                    students, staff, batches, attendance, invoices, payments,
                    expenses, exams, admissions, parentMessages, inventory, auditLogs
                )
                AdminErpSection.STUDENTS -> AdminStudentsSection(
                    students = students, batches = batches, users = users, settings = settings,
                    onSaveStudent = { ex, draft -> erpVm.saveStudent(ex, draft, adminProfile.displayName) },
                    onArchiveStudent = { erpVm.archiveStudent(it, adminProfile.displayName) },
                    onTransferBatch = { st, b -> erpVm.transferBatch(st, b, adminProfile.displayName) }
                )
                AdminErpSection.STAFF_BATCH -> AdminStaffAndAcademicSection(
                    staff = staff, batches = batches, timetables = timetables, users = users,
                    onSaveStaff = { id, s -> erpVm.saveStaff(id, s, adminProfile.displayName) },
                    onMarkStaffAttendance = { s, st, n -> erpVm.markStaffAttendance(s, st, n) },
                    onSaveBatch = { id, b -> erpVm.saveBatch(id, b, adminProfile.displayName) },
                    onSaveTimetableSlot = { erpVm.saveTimetableSlot(it, adminProfile.displayName) },
                    onDeleteTimetableSlot = { erpVm.deleteTimetableSlot(it) }
                )
                AdminErpSection.FINANCE -> AdminFinanceSection(
                    students = students, staff = staff, invoices = invoices, payments = payments,
                    expenses = expenses, salaries = salaries, settings = settings,
                    onGenerateBatchInvoices = { list, m -> erpVm.generateBatchInvoices(list, m, adminProfile.displayName) },
                    onRecordPayment = { inv, amt, m, ref -> erpVm.recordPayment(inv, amt, m, ref, adminProfile.displayName) },
                    onAdjustFee = { inv, amt, reason -> erpVm.adjustFee(inv, amt, reason, adminProfile.displayName) },
                    onAddExpense = { t, c, a, v, n -> erpVm.addExpense(t, c, a, v, n, adminProfile.displayName) },
                    onRecordSalary = { s, m, b, d, method -> erpVm.recordSalary(s, m, b, d, method, adminProfile.displayName) }
                )
                AdminErpSection.OPERATIONS -> AdminOpsSection(
                    students = students, batches = batches, attendance = attendance,
                    exams = exams, marks = marks, library = library,
                    parentMessages = parentMessages, inventory = inventory,
                    stockMovements = stockMovements, settings = settings,
                    actorName = adminProfile.displayName, actorRole = "ADMIN",
                    onMarkAttendance = { st, b, status, r, dk, dd -> erpVm.markAttendance(st, b, status, r, dk, dd, adminProfile.displayName, "ADMIN") },
                    onMarkAllPresent = { b, list, dk, dd -> erpVm.markAllPresent(b, list, dk, dd, adminProfile.displayName, "ADMIN") },
                    onCreateExam = { erpVm.createExam(it, adminProfile.displayName, "ADMIN") },
                    onSaveMark = { ex, st, m, r -> erpVm.saveMark(ex, st, m, r, adminProfile.displayName, "ADMIN") },
                    onAddLibrary = { erpVm.addLibraryResource(it, adminProfile.displayName) },
                    onReplyMessage = { id, rep -> erpVm.replyParentMessage(id, rep, adminProfile.displayName) },
                    onSaveInventory = { erpVm.saveInventoryItem(it, adminProfile.displayName) },
                    onAdjustStock = { i, t, d, r -> erpVm.adjustStock(i, t, d, r, adminProfile.displayName) }
                )
                AdminErpSection.REPORTS -> AdminReportsSection(
                    students, staff, batches, attendance, staffAttendance, invoices,
                    payments, expenses, marks, progress, inventory, settings
                )
                AdminErpSection.SETTINGS -> AdminUsersAndSettingsSection(
                    users = users, students = students, parents = parents, parentLinks = parentLinks,
                    settings = settings, auditLogs = auditLogs,
                    onUpdateUserRole = onUpdateUserRole,
                    onLinkParent = { pid, pname, st, rel -> erpVm.linkParent(pid, pname, st, rel, adminProfile.displayName) },
                    onSaveSettings = { erpVm.saveSettings(it, adminProfile.displayName) }
                )
                AdminErpSection.LMS -> Unit
            }
        }
    }
}
