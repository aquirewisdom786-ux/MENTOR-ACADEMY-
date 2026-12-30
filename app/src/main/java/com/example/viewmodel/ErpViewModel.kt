package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firestore.friendlyErrorMessage
import com.example.data.model.AttendanceStatus
import com.example.data.model.ErpAttendanceRecord
import com.example.data.model.ErpAuditLog
import com.example.data.model.ErpBatch
import com.example.data.model.ErpExam
import com.example.data.model.ErpExamMark
import com.example.data.model.ErpExpense
import com.example.data.model.ErpFeeInvoice
import com.example.data.model.ErpInventoryItem
import com.example.data.model.ErpLibraryResource
import com.example.data.model.ErpParentMessage
import com.example.data.model.ErpPayment
import com.example.data.model.ErpSalary
import com.example.data.model.ErpSettings
import com.example.data.model.ErpStaff
import com.example.data.model.ErpStaffAttendance
import com.example.data.model.ErpStockMovement
import com.example.data.model.ErpStudent
import com.example.data.model.ErpStudentProgress
import com.example.data.model.ErpTimetableSlot
import com.example.data.model.ExpenseCategory
import com.example.data.model.ParentRecord
import com.example.data.model.PaymentMethod
import com.example.data.model.StudentParentLink
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.repository.AcademyRepository
import com.example.data.repository.ErpFinanceAndAcademicRepo
import com.example.data.repository.ErpRepository
import com.example.util.ErpFormatters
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
class ErpViewModel(
    private val academyRepo: AcademyRepository,
    private val erpRepo: ErpRepository,
    private val opsRepo: ErpFinanceAndAcademicRepo,
    val currentUserId: String
) : ViewModel() {

    private val _erpMessage = MutableStateFlow<Pair<Boolean, String>?>(null)
    val erpMessage: StateFlow<Pair<Boolean, String>?> = _erpMessage.asStateFlow()

    private val _isErpBusy = MutableStateFlow(false)
    val isErpBusy: StateFlow<Boolean> = _isErpBusy.asStateFlow()

    private val _lastGeneratedPayment = MutableStateFlow<ErpPayment?>(null)
    val lastGeneratedPayment: StateFlow<ErpPayment?> = _lastGeneratedPayment.asStateFlow()

    private fun <T> Flow<T>.asState(label: String, initial: T): StateFlow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w("ErpVM", "Stream error [$label]", firestoreError ?: error)
            emit(initial)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), initial)

    val profileFlow: Flow<UserProfile?> = academyRepo.observeProfile(currentUserId)
        .catch { error ->
            if (error is CancellationException) throw error
            emit(null)
        }

    private val roleFlow: Flow<UserRole> = profileFlow.map { it?.parsedRole ?: UserRole.STUDENT }

    val settings: StateFlow<ErpSettings> = opsRepo.observeSettings(currentUserId)
        .asState("settings", ErpSettings())

    val students: StateFlow<List<ErpStudent>> = roleFlow.flatMapLatest { role ->
        when (role) {
            UserRole.ADMIN, UserRole.TEACHER -> erpRepo.observeAllStudents(currentUserId)
            UserRole.PARENT -> erpRepo.observeParentStudents(currentUserId)
            UserRole.STUDENT -> erpRepo.observeStudentSelf(currentUserId)
        }
    }.asState("students", emptyList())

    val parents: StateFlow<List<ParentRecord>> = roleFlow.flatMapLatest { role ->
        if (role == UserRole.ADMIN) erpRepo.observeAllParents(currentUserId) else flowOf(emptyList())
    }.asState("parents", emptyList())

    val parentLinks: StateFlow<List<StudentParentLink>> = roleFlow.flatMapLatest { role ->
        when (role) {
            UserRole.ADMIN -> erpRepo.observeAllParentLinks(currentUserId)
            UserRole.PARENT -> erpRepo.observeMyParentLinks(currentUserId)
            else -> flowOf(emptyList())
        }
    }.asState("parent_links", emptyList())

    val staff: StateFlow<List<ErpStaff>> = roleFlow.flatMapLatest { role ->
        if (role == UserRole.ADMIN || role == UserRole.TEACHER) erpRepo.observeAllStaff(currentUserId)
        else flowOf(emptyList())
    }.asState("staff", emptyList())

    val staffAttendance: StateFlow<List<ErpStaffAttendance>> = roleFlow.flatMapLatest { role ->
        if (role == UserRole.ADMIN || role == UserRole.TEACHER) erpRepo.observeStaffAttendance(currentUserId)
        else flowOf(emptyList())
    }.asState("staff_attendance", emptyList())

    val batches: StateFlow<List<ErpBatch>> = erpRepo.observeAllBatches(currentUserId)
        .asState("batches", emptyList())

    val timetables: StateFlow<List<ErpTimetableSlot>> = erpRepo.observeTimetable(currentUserId)
        .asState("timetables", emptyList())

    val attendance: StateFlow<List<ErpAttendanceRecord>> = roleFlow.flatMapLatest { role ->
        when (role) {
            UserRole.ADMIN -> erpRepo.observeAllAttendance(currentUserId)
            UserRole.TEACHER -> erpRepo.observeTeacherAttendance(currentUserId)
            UserRole.PARENT -> erpRepo.observeParentAttendance(currentUserId)
            UserRole.STUDENT -> erpRepo.observeStudentAttendance(currentUserId)
        }
    }.asState("attendance", emptyList())

    val invoices: StateFlow<List<ErpFeeInvoice>> = roleFlow.flatMapLatest { role ->
        when (role) {
            UserRole.ADMIN -> opsRepo.observeAllInvoices(currentUserId)
            UserRole.PARENT -> opsRepo.observeParentInvoices(currentUserId)
            UserRole.STUDENT -> opsRepo.observeStudentInvoices(currentUserId)
            UserRole.TEACHER -> flowOf(emptyList())
        }
    }.asState("invoices", emptyList())

    val payments: StateFlow<List<ErpPayment>> = roleFlow.flatMapLatest { role ->
        when (role) {
            UserRole.ADMIN -> opsRepo.observeAllPayments(currentUserId)
            UserRole.PARENT -> opsRepo.observeParentPayments(currentUserId)
            UserRole.STUDENT -> opsRepo.observeStudentPayments(currentUserId)
            UserRole.TEACHER -> flowOf(emptyList())
        }
    }.asState("payments", emptyList())

    val expenses: StateFlow<List<ErpExpense>> = roleFlow.flatMapLatest { role ->
        if (role == UserRole.ADMIN) opsRepo.observeExpenses(currentUserId) else flowOf(emptyList())
    }.asState("expenses", emptyList())

    val salaries: StateFlow<List<ErpSalary>> = roleFlow.flatMapLatest { role ->
        if (role == UserRole.ADMIN) opsRepo.observeSalaries(currentUserId) else flowOf(emptyList())
    }.asState("salaries", emptyList())

    val exams: StateFlow<List<ErpExam>> = roleFlow.flatMapLatest { role ->
        opsRepo.observeExams(currentUserId, role == UserRole.ADMIN, role == UserRole.TEACHER)
    }.asState("exams", emptyList())

    val examMarks: StateFlow<List<ErpExamMark>> = roleFlow.flatMapLatest { role ->
        opsRepo.observeExamMarks(currentUserId, role.name)
    }.asState("exam_marks", emptyList())

    val studentProgress: StateFlow<List<ErpStudentProgress>> = roleFlow.flatMapLatest { role ->
        opsRepo.observeStudentProgress(currentUserId, role.name)
    }.asState("student_progress", emptyList())

    val library: StateFlow<List<ErpLibraryResource>> = roleFlow.flatMapLatest { role ->
        opsRepo.observeLibrary(currentUserId, role == UserRole.ADMIN, role == UserRole.TEACHER)
    }.asState("library", emptyList())

    val parentMessages: StateFlow<List<ErpParentMessage>> = roleFlow.flatMapLatest { role ->
        opsRepo.observeParentMessages(currentUserId, role.name)
    }.asState("parent_messages", emptyList())

    val inventory: StateFlow<List<ErpInventoryItem>> = roleFlow.flatMapLatest { role ->
        if (role == UserRole.ADMIN) opsRepo.observeInventory(currentUserId) else flowOf(emptyList())
    }.asState("inventory", emptyList())

    val stockMovements: StateFlow<List<ErpStockMovement>> = roleFlow.flatMapLatest { role ->
        if (role == UserRole.ADMIN) opsRepo.observeStockMovements(currentUserId) else flowOf(emptyList())
    }.asState("stock_movements", emptyList())

    val auditLogs: StateFlow<List<ErpAuditLog>> = roleFlow.flatMapLatest { role ->
        if (role == UserRole.ADMIN) erpRepo.observeAuditLogs(currentUserId) else flowOf(emptyList())
    }.asState("audit_logs", emptyList())

    fun clearMessage() { _erpMessage.value = null }
    fun clearLastPayment() { _lastGeneratedPayment.value = null }

    private fun run(ok: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _isErpBusy.value = true
            val res = block()
            _isErpBusy.value = false
            res.onSuccess { _erpMessage.value = true to ok }
                .onFailure { _erpMessage.value = false to friendlyErrorMessage(it, "Operation failed.") }
        }
    }

    // --- STUDENT, PARENT, STAFF, BATCH, TIMETABLE ---

    fun saveStudent(existing: ErpStudent?, draft: ErpStudent, actorName: String) {
        viewModelScope.launch {
            _isErpBusy.value = true
            val res = erpRepo.saveStudent(existing?.id, existing?.studentCode, draft, actorName)
            _isErpBusy.value = false
            res.onSuccess { _erpMessage.value = true to if (existing == null) "Student registered successfully." else "Student updated." }
                .onFailure { _erpMessage.value = false to friendlyErrorMessage(it, "Could not save student.") }
        }
    }

    fun archiveStudent(student: ErpStudent, actorName: String) =
        run("${student.fullName} archived (academic & fee history preserved).") {
            erpRepo.archiveStudent(student, actorName)
        }

    fun transferBatch(student: ErpStudent, batch: ErpBatch, actorName: String) =
        run("Transferred ${student.fullName} to ${batch.batchName}.") {
            erpRepo.transferStudentBatch(student, batch, actorName)
        }

    fun linkParent(parentUserId: String, parentName: String, student: ErpStudent, relationship: String, actorName: String) =
        run("Linked $parentName to ${student.fullName}.") {
            erpRepo.linkParentToStudent(parentUserId, parentName, student, relationship, actorName)
        }

    fun saveStaff(existingId: String?, staff: ErpStaff, actorName: String) =
        run(if (existingId == null) "Teacher/staff record added." else "Staff record updated.") {
            erpRepo.saveStaff(existingId, staff, actorName)
        }

    fun markStaffAttendance(staff: ErpStaff, status: AttendanceStatus, notes: String) =
        run("Marked ${staff.fullName} as ${status.label}.") {
            erpRepo.markStaffAttendance(staff, status, notes)
        }

    fun saveBatch(existingId: String?, batch: ErpBatch, actorName: String) =
        run(if (existingId == null) "Batch created." else "Batch updated.") {
            erpRepo.saveBatch(existingId, batch, actorName)
        }

    fun saveTimetableSlot(slot: ErpTimetableSlot, actorName: String) =
        run("Timetable slot saved.") {
            erpRepo.saveTimetableSlot(slot, timetables.value, actorName)
        }

    fun deleteTimetableSlot(id: String) =
        run("Timetable slot removed.") { erpRepo.deleteTimetableSlot(id) }

    // --- ATTENDANCE ---

    fun markAttendance(
        student: ErpStudent,
        batch: ErpBatch,
        status: AttendanceStatus,
        reason: String,
        dateKey: String,
        displayDate: String,
        actorName: String,
        actorRole: String
    ) = run("${student.fullName}: ${status.label}") {
        erpRepo.markStudentAttendance(student, batch, status, reason, dateKey, displayDate, actorName, actorRole)
    }

    fun markAllPresent(batch: ErpBatch, batchStudents: List<ErpStudent>, dateKey: String, displayDate: String, actorName: String, actorRole: String) =
        run("Marked all active students Present for $displayDate.") {
            erpRepo.markAllBatchPresent(batch, batchStudents, dateKey, displayDate, actorName, actorRole)
        }

    // --- FINANCE ---

    fun generateInvoice(student: ErpStudent, month: String, admissionFee: Long, discount: Long, actorName: String) =
        run("Fee invoice generated for ${student.fullName} ($month).") {
            opsRepo.generateMonthlyInvoice(student, month, admissionFee, discount, ErpFormatters.defaultDueDate(10), actorName)
        }

    fun generateBatchInvoices(batchStudents: List<ErpStudent>, month: String, actorName: String) {
        viewModelScope.launch {
            _isErpBusy.value = true
            var created = 0
            for (st in batchStudents) {
                if (st.status == "ACTIVE") {
                    val res = opsRepo.generateMonthlyInvoice(st, month, 0L, 0L, ErpFormatters.defaultDueDate(10), actorName)
                    if (res.isSuccess) created++
                }
            }
            _isErpBusy.value = false
            _erpMessage.value = true to "Generated $created invoice(s) for $month."
        }
    }

    fun recordPayment(invoice: ErpFeeInvoice, amount: Long, method: PaymentMethod, refNote: String, actorName: String) {
        viewModelScope.launch {
            _isErpBusy.value = true
            val res = opsRepo.recordManualPayment(invoice, amount, method, refNote, settings.value.receiptPrefix, actorName)
            _isErpBusy.value = false
            res.onSuccess { pay ->
                _lastGeneratedPayment.value = pay
                _erpMessage.value = true to "Receipt ${pay.receiptNumber} recorded (${ErpFormatters.formatPkr(amount)})."
            }.onFailure {
                _erpMessage.value = false to friendlyErrorMessage(it, "Payment could not be recorded.")
            }
        }
    }

    fun adjustFee(invoice: ErpFeeInvoice, amount: Long, reason: String, actorName: String) =
        run("Fee adjustment recorded.") { opsRepo.adjustInvoiceFee(invoice, amount, reason, actorName) }

    fun addExpense(title: String, category: ExpenseCategory, amount: Long, vendor: String, notes: String, actorName: String) =
        run("Expense recorded (${ErpFormatters.formatPkr(amount)}).") {
            opsRepo.addExpense(title, category, amount, vendor, notes, actorName)
        }

    fun recordSalary(staff: ErpStaff, month: String, bonus: Long, deduction: Long, method: PaymentMethod, actorName: String) =
        run("Salary recorded for ${staff.fullName}.") {
            opsRepo.recordSalaryPayment(staff, month, bonus, deduction, method, actorName)
        }

    // --- EXAMS, DEVELOPMENT, LIBRARY, MESSAGES, INVENTORY, SETTINGS ---

    fun createExam(exam: ErpExam, actorName: String, actorRole: String) =
        run("Examination created.") { opsRepo.createExam(exam, actorName, actorRole) }

    fun saveMark(exam: ErpExam, student: ErpStudent, obtained: Long, remarks: String, actorName: String, actorRole: String) =
        run("Marks saved for ${student.fullName}.") {
            opsRepo.saveExamMark(exam, student, obtained, remarks, settings.value, actorName, actorRole)
        }

    fun saveProgress(progress: ErpStudentProgress, student: ErpStudent, actorName: String) =
        run("Student development record saved.") { opsRepo.saveStudentProgress(progress, student, actorName) }

    fun addLibraryResource(res: ErpLibraryResource, actorName: String) =
        run("Resource added to digital library.") { opsRepo.addLibraryResource(res, actorName) }

    fun sendParentMessage(parentName: String, student: ErpStudent, recipientRole: String, teacherId: String, subject: String, body: String) =
        run("Message sent privately to authorized staff.") {
            opsRepo.sendParentMessage(parentName, student, recipientRole, teacherId, subject, body)
        }

    fun replyParentMessage(id: String, reply: String, actorName: String) =
        run("Reply sent to parent.") { opsRepo.replyParentMessage(id, reply, actorName) }

    fun saveInventoryItem(item: ErpInventoryItem, actorName: String) =
        run("Inventory item saved.") { opsRepo.saveInventoryItem(item, actorName) }

    fun adjustStock(item: ErpInventoryItem, type: String, delta: Long, reason: String, actorName: String) =
        run("Stock updated ($type $delta).") { opsRepo.adjustInventoryStock(item, type, delta, reason, actorName) }

    fun saveSettings(updated: ErpSettings, actorName: String) =
        run("Academy settings saved.") { opsRepo.saveSettings(updated, actorName) }
}
