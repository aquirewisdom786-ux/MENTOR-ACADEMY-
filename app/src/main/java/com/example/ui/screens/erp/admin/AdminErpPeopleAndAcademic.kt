package com.example.ui.screens.erp.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AttendanceStatus
import com.example.data.model.ErpBatch
import com.example.data.model.ErpSettings
import com.example.data.model.ErpStaff
import com.example.data.model.ErpStudent
import com.example.data.model.ErpTimetableSlot
import com.example.data.model.StudentStatus
import com.example.data.model.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.GoldDark
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.StatusApproved
import com.example.ui.theme.StatusRejected
import com.example.ui.theme.TealPrimary
import com.example.util.ErpExportHelper
import com.example.util.ErpFormatters

@Composable
fun AdminStudentsSection(
    students: List<ErpStudent>,
    batches: List<ErpBatch>,
    users: List<UserProfile>,
    settings: ErpSettings,
    onSaveStudent: (ErpStudent?, ErpStudent) -> Unit,
    onArchiveStudent: (ErpStudent) -> Unit,
    onTransferBatch: (ErpStudent, ErpBatch) -> Unit
) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") }
    var editing by remember { mutableStateOf<ErpStudent?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var transferring by remember { mutableStateOf<ErpStudent?>(null) }

    val filtered = students.filter { st ->
        val matchesText = search.isBlank() ||
            st.fullName.contains(search, true) ||
            st.studentCode.contains(search, true) ||
            st.className.contains(search, true) ||
            st.parentContact.contains(search, true)
        val matchesStatus = statusFilter == "ALL" || st.status == statusFilter
        matchesText && matchesStatus
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(eyebrow = "SIS Module", title = "Students & Records", subtitle = "Search, register, transfer batches, archive without deleting history, print PDF forms & export CSV.")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { editing = null; showForm = true },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)
            ) { Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(4.dp)); Text("Register Student") }
            OutlinedButton(onClick = {
                ErpExportHelper.shareCsvReport(
                    context, "MentorAcademy_Students",
                    listOf("Code", "Name", "Father", "Class", "Batch", "Phone", "MonthlyFee", "Discount", "Status"),
                    filtered.map { listOf(it.studentCode, it.fullName, it.fatherName, it.className, it.batchName, it.parentContact, it.monthlyFee.toString(), it.scholarshipDiscount.toString(), it.status) }
                )
            }) { Icon(Icons.Rounded.Download, null); Spacer(Modifier.width(4.dp)); Text("CSV") }
        }
        OutlinedTextField(search, { search = it }, label = { Text("Search name, ID, class, or phone") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(listOf("ALL", "ACTIVE", "ARCHIVED", "INACTIVE", "GRADUATED")) { s ->
                FilterChip(selected = statusFilter == s, onClick = { statusFilter = s }, label = { Text(s) })
            }
        }
        if (filtered.isEmpty()) {
            EmptyStateCard("No Students Found", "Register your first student to begin tracking attendance, fees, and results.")
        } else {
            filtered.forEach { st ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(st.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("${st.studentCode} • ${st.className} • ${st.batchName.ifBlank { "No batch" }}", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelSmall, color = TealPrimary)
                            }
                            StatusPill(st.parsedStatus.label, if (st.parsedStatus == StudentStatus.ACTIVE) StatusApproved else GoldDark)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("Father: ${st.fatherName} • Contact: ${st.parentContact}", style = MaterialTheme.typography.bodySmall)
                        Text("Monthly Fee: ${ErpFormatters.formatPkr(st.monthlyFee)}  |  Discount: ${ErpFormatters.formatPkr(st.scholarshipDiscount)}  |  Net: ${ErpFormatters.formatPkr(st.netMonthlyFee)}", style = MaterialTheme.typography.bodySmall, color = NavyPrimary, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            IconButton(onClick = { editing = st; showForm = true }) { Icon(Icons.Rounded.Edit, "Edit Student", tint = NavyPrimary) }
                            IconButton(onClick = { transferring = st }) { Icon(Icons.Rounded.SwapHoriz, "Transfer Batch", tint = TealPrimary) }
                            IconButton(onClick = { ErpExportHelper.shareAdmissionFormPdf(context, st, settings) }) { Icon(Icons.Rounded.PictureAsPdf, "Print Admission Form", tint = GoldDark) }
                            if (st.parsedStatus == StudentStatus.ACTIVE) {
                                IconButton(onClick = { onArchiveStudent(st) }) { Icon(Icons.Rounded.Archive, "Archive Student", tint = StatusRejected) }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        StudentFormDialog(
            existing = editing,
            batches = batches,
            users = users,
            onDismiss = { showForm = false },
            onSave = { draft -> onSaveStudent(editing, draft); showForm = false }
        )
    }

    transferring?.let { st ->
        AlertDialog(
            onDismissRequest = { transferring = null },
            title = { Text("Transfer ${st.fullName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (batches.isEmpty()) Text("Create a batch first.")
                    batches.forEach { b ->
                        OutlinedButton(onClick = { onTransferBatch(st, b); transferring = null }, modifier = Modifier.fillMaxWidth()) {
                            Text("${b.batchName} (${b.className})")
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { transferring = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun StudentFormDialog(
    existing: ErpStudent?,
    batches: List<ErpBatch>,
    users: List<UserProfile>,
    onDismiss: () -> Unit,
    onSave: (ErpStudent) -> Unit
) {
    var fullName by remember { mutableStateOf(existing?.fullName ?: "") }
    var fatherName by remember { mutableStateOf(existing?.fatherName ?: "") }
    var dob by remember { mutableStateOf(existing?.dateOfBirth ?: "01-01-2012") }
    var gender by remember { mutableStateOf(existing?.gender ?: "Male") }
    var guardian by remember { mutableStateOf(existing?.guardianName ?: "") }
    var phone by remember { mutableStateOf(existing?.parentContact ?: "") }
    var emergency by remember { mutableStateOf(existing?.emergencyContact ?: "") }
    var address by remember { mutableStateOf(existing?.address ?: "") }
    var prevSchool by remember { mutableStateOf(existing?.previousSchool ?: "") }
    var className by remember { mutableStateOf(existing?.className ?: "Class 9") }
    var selectedBatch by remember { mutableStateOf(batches.firstOrNull { it.id == existing?.batchId } ?: batches.firstOrNull()) }
    var subjects by remember { mutableStateOf(existing?.enrolledSubjects?.joinToString(", ") ?: "English, Mathematics") }
    var fee by remember { mutableStateOf((existing?.monthlyFee ?: 3500L).toString()) }
    var discount by remember { mutableStateOf((existing?.scholarshipDiscount ?: 0L).toString()) }
    var remarks by remember { mutableStateOf(existing?.remarks ?: "") }
    var linkedAuthUid by remember { mutableStateOf(existing?.userId ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New Student Registration" else "Edit ${existing.studentCode}") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(fullName, { fullName = it }, label = { Text("Full Name *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(fatherName, { fatherName = it }, label = { Text("Father's Name *") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(dob, { dob = it }, label = { Text("DOB (DD-MM-YYYY)") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(gender, { gender = it }, label = { Text("Gender") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(guardian, { guardian = it }, label = { Text("Guardian Name") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(phone, { phone = it }, label = { Text("Parent Phone *") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(emergency, { emergency = it }, label = { Text("Emergency") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(address, { address = it }, label = { Text("Home Address") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(prevSchool, { prevSchool = it }, label = { Text("Previous School (optional)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(className, { className = it }, label = { Text("Class / Grade") }, modifier = Modifier.fillMaxWidth())
                if (batches.isNotEmpty()) {
                    Text("Batch", style = MaterialTheme.typography.labelSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(batches) { b ->
                            FilterChip(selected = selectedBatch?.id == b.id, onClick = { selectedBatch = b; className = b.className }, label = { Text(b.batchName) })
                        }
                    }
                }
                OutlinedTextField(subjects, { subjects = it }, label = { Text("Subjects (comma-separated)") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(fee, { fee = it }, label = { Text("Monthly Fee PKR") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(discount, { discount = it }, label = { Text("Discount PKR") }, modifier = Modifier.weight(1f))
                }
                if (users.isNotEmpty()) {
                    Text("Link Student Login Account (optional)", style = MaterialTheme.typography.labelSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(users.take(10)) { u ->
                            FilterChip(selected = linkedAuthUid == u.userId, onClick = { linkedAuthUid = if (linkedAuthUid == u.userId) "" else u.userId }, label = { Text(u.displayName.take(12)) })
                        }
                    }
                }
                OutlinedTextField(remarks, { remarks = it }, label = { Text("Remarks") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        ErpStudent(
                            id = existing?.id ?: "",
                            studentCode = existing?.studentCode ?: "",
                            userId = linkedAuthUid,
                            parentUserIds = existing?.parentUserIds ?: emptyList(),
                            fullName = fullName, fatherName = fatherName, dateOfBirth = dob, gender = gender,
                            guardianName = guardian.ifBlank { fatherName }, parentContact = phone,
                            emergencyContact = emergency, address = address,
                            admissionDate = existing?.admissionDate ?: ErpFormatters.formatDisplayDate(),
                            previousSchool = prevSchool, className = className,
                            batchId = selectedBatch?.id ?: "", batchName = selectedBatch?.batchName ?: "",
                            enrolledSubjects = subjects.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                            monthlyFee = fee.toLongOrNull() ?: 0L, scholarshipDiscount = discount.toLongOrNull() ?: 0L,
                            status = existing?.status ?: "ACTIVE", remarks = remarks,
                            transferHistory = existing?.transferHistory ?: emptyList()
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun AdminStaffAndAcademicSection(
    staff: List<ErpStaff>,
    batches: List<ErpBatch>,
    timetables: List<ErpTimetableSlot>,
    users: List<UserProfile>,
    onSaveStaff: (String?, ErpStaff) -> Unit,
    onMarkStaffAttendance: (ErpStaff, AttendanceStatus, String) -> Unit,
    onSaveBatch: (String?, ErpBatch) -> Unit,
    onSaveTimetableSlot: (ErpTimetableSlot) -> Unit,
    onDeleteTimetableSlot: (String) -> Unit
) {
    var showStaffDialog by remember { mutableStateOf(false) }
    var showBatchDialog by remember { mutableStateOf(false) }
    var showSlotDialog by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(eyebrow = "Faculty", title = "Teachers & Staff (${staff.size})")
        Button(onClick = { showStaffDialog = true }, colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)) {
            Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(4.dp)); Text("Add Teacher / Staff")
        }
        if (staff.isEmpty()) EmptyStateCard("No Staff Added", "Add teachers with qualifications, subjects, and monthly salaries.")
        staff.forEach { t ->
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(Modifier.padding(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text("${t.fullName} (${t.staffCode})", fontWeight = FontWeight.Bold)
                            Text("${t.roleTitle} • ${t.qualification} • ${t.contact}", style = MaterialTheme.typography.bodySmall)
                            Text("Salary: ${ErpFormatters.formatPkr(t.monthlySalary)} • Subjects: ${t.subjects.joinToString()}", style = MaterialTheme.typography.bodySmall, color = TealPrimary)
                        }
                        StatusPill(t.employmentStatus, StatusApproved)
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(AttendanceStatus.PRESENT, AttendanceStatus.ABSENT, AttendanceStatus.LATE, AttendanceStatus.LEAVE).forEach { st ->
                            OutlinedButton(onClick = { onMarkStaffAttendance(t, st, "") }) { Text(st.short) }
                        }
                    }
                }
            }
        }

        SectionHeader(eyebrow = "Unlimited Structure", title = "Classes & Batches (${batches.size})")
        Button(onClick = { showBatchDialog = true }, colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)) {
            Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(4.dp)); Text("Create Class / Batch")
        }
        batches.forEach { b ->
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(Modifier.padding(12.dp)) {
                    Text("${b.batchName} (${b.className})", fontWeight = FontWeight.Bold)
                    Text("${b.batchCode} • ${b.startTime}–${b.endTime} • ${b.room} • Fee: ${ErpFormatters.formatPkr(b.monthlyFeeDefault)}", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelSmall, color = NavyPrimary)
                    Text("Teacher: ${b.teacherName.ifBlank { "Unassigned" }} • Subjects: ${b.subjects.joinToString()}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        SectionHeader(eyebrow = "Conflict-Protected", title = "Timetable & Schedule (${timetables.size})", subtitle = "Prevents overlapping batch, teacher, or room assignments.")
        Button(onClick = { showSlotDialog = true }, colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)) {
            Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(4.dp)); Text("Add Timetable Slot")
        }
        timetables.forEach { slot ->
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${slot.dayOfWeek} • ${slot.startTime}–${slot.endTime}", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelSmall, color = TealPrimary)
                        Text("${slot.subject} — ${slot.batchName} (${slot.room})", fontWeight = FontWeight.SemiBold)
                        Text("Teacher: ${slot.teacherName}", style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { onDeleteTimetableSlot(slot.id) }) { Icon(Icons.Rounded.Delete, "Remove Slot", tint = StatusRejected) }
                }
            }
        }
    }

    if (showStaffDialog) {
        var name by remember { mutableStateOf("") }
        var qual by remember { mutableStateOf("M.Sc / B.S") }
        var contact by remember { mutableStateOf("") }
        var subjects by remember { mutableStateOf("Mathematics, Physics") }
        var salary by remember { mutableStateOf("35000") }
        var linkedUid by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showStaffDialog = false },
            title = { Text("Add Teacher / Staff") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Full Name *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(qual, { qual = it }, label = { Text("Qualification") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(contact, { contact = it }, label = { Text("Phone / Contact") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(subjects, { subjects = it }, label = { Text("Subjects (comma-separated)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(salary, { salary = it }, label = { Text("Monthly Salary (PKR)") }, modifier = Modifier.fillMaxWidth())
                    if (users.isNotEmpty()) {
                        Text("Link Login User", style = MaterialTheme.typography.labelSmall)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(users.take(10)) { u -> FilterChip(selected = linkedUid == u.userId, onClick = { linkedUid = u.userId }, label = { Text(u.displayName.take(12)) }) }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveStaff(null, ErpStaff(userId = linkedUid, fullName = name, qualification = qual, contact = contact, subjects = subjects.split(",").map { it.trim() }.filter { it.isNotEmpty() }, monthlySalary = salary.toLongOrNull() ?: 0L))
                    showStaffDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showStaffDialog = false }) { Text("Cancel") } }
        )
    }

    if (showBatchDialog) {
        var bName by remember { mutableStateOf("Class 9 - Evening") }
        var cName by remember { mutableStateOf("Class 9") }
        var subjects by remember { mutableStateOf("English, Mathematics, Chemistry") }
        var start by remember { mutableStateOf("15:00") }
        var end by remember { mutableStateOf("16:30") }
        var room by remember { mutableStateOf("Room 1") }
        var fee by remember { mutableStateOf("3500") }
        var teacher by remember { mutableStateOf(staff.firstOrNull()) }
        AlertDialog(
            onDismissRequest = { showBatchDialog = false },
            title = { Text("Create Class / Batch") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(listOf("Class 6", "Class 7", "Class 8", "Class 9", "Class 10", "Class 11", "Beginner English", "Computer Skills", "Adult Education")) { preset ->
                            FilterChip(selected = cName == preset, onClick = { cName = preset; bName = "$preset Batch A" }, label = { Text(preset) })
                        }
                    }
                    OutlinedTextField(bName, { bName = it }, label = { Text("Batch Name *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(cName, { cName = it }, label = { Text("Class / Level *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(subjects, { subjects = it }, label = { Text("Subjects") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(start, { start = it }, label = { Text("Start HH:MM") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(end, { end = it }, label = { Text("End HH:MM") }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(room, { room = it }, label = { Text("Room") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(fee, { fee = it }, label = { Text("Default Fee") }, modifier = Modifier.weight(1f))
                    }
                    if (staff.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(staff) { t -> FilterChip(selected = teacher?.id == t.id, onClick = { teacher = t }, label = { Text(t.fullName.take(14)) }) }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveBatch(null, ErpBatch(batchName = bName, className = cName, teacherId = teacher?.userId ?: "", teacherName = teacher?.fullName ?: "", subjects = subjects.split(",").map { it.trim() }.filter { it.isNotEmpty() }, weeklyDays = listOf("Monday", "Wednesday", "Friday"), startTime = start, endTime = end, room = room, monthlyFeeDefault = fee.toLongOrNull() ?: 3000L))
                    showBatchDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showBatchDialog = false }) { Text("Cancel") } }
        )
    }

    if (showSlotDialog) {
        var batch by remember { mutableStateOf(batches.firstOrNull()) }
        var day by remember { mutableStateOf("Monday") }
        var subject by remember { mutableStateOf("Mathematics") }
        var start by remember { mutableStateOf("15:00") }
        var end by remember { mutableStateOf("16:00") }
        var room by remember { mutableStateOf("Room 1") }
        AlertDialog(
            onDismissRequest = { showSlotDialog = false },
            title = { Text("Add Timetable Slot") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(batches) { b -> FilterChip(selected = batch?.id == b.id, onClick = { batch = b; room = b.room }, label = { Text(b.batchName) }) }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(ErpFormatters.DAYS_OF_WEEK) { d -> FilterChip(selected = day == d, onClick = { day = d }, label = { Text(d.take(3)) }) }
                    }
                    OutlinedTextField(subject, { subject = it }, label = { Text("Subject") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(start, { start = it }, label = { Text("Start HH:MM") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(end, { end = it }, label = { Text("End HH:MM") }, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(room, { room = it }, label = { Text("Room") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    val b = batch ?: return@Button
                    onSaveTimetableSlot(ErpTimetableSlot(batchId = b.id, batchName = b.batchName, className = b.className, subject = subject, teacherId = b.teacherId, teacherName = b.teacherName, dayOfWeek = day, startTime = start, endTime = end, room = room))
                    showSlotDialog = false
                }) { Text("Save Slot") }
            },
            dismissButton = { TextButton(onClick = { showSlotDialog = false }) { Text("Cancel") } }
        )
    }
}
