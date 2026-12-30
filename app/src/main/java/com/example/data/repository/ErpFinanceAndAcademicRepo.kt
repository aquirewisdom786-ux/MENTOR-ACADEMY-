package com.example.data.repository

import com.example.data.firestore.OperationType
import com.example.data.firestore.handleFirestoreError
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
import com.example.data.model.ErpStockMovement
import com.example.data.model.ErpStudent
import com.example.data.model.ErpStudentProgress
import com.example.data.model.ExpenseCategory
import com.example.data.model.InvoiceStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.ResourceType
import com.example.util.ErpFormatters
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
import java.util.UUID

class ErpFinanceAndAcademicRepo(
    private val erpRepo: ErpRepository,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val db: FirebaseFirestore get() = erpRepo.db

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before continuing.")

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

    // --- FEES & PAYMENTS ---

    fun observeAllInvoices(uid: String): Flow<List<ErpFeeInvoice>> =
        db.collection("erp_fee_invoices")
            .snapshots()
            .map { snap ->
                snap.toObjects(ErpFeeInvoice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.billingMonth }
            }
            .logAndRethrow(OperationType.LIST, "erp_fee_invoices", uid)

    fun observeStudentInvoices(studentUid: String): Flow<List<ErpFeeInvoice>> =
        db.collection("erp_fee_invoices")
            .whereEqualTo("studentUserId", studentUid)
            .snapshots()
            .map { snap ->
                snap.toObjects(ErpFeeInvoice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.billingMonth }
            }
            .logAndRethrow(OperationType.LIST, "erp_fee_invoices", studentUid)

    fun observeParentInvoices(parentUid: String): Flow<List<ErpFeeInvoice>> =
        db.collection("erp_fee_invoices")
            .whereArrayContains("parentUserIds", parentUid)
            .snapshots()
            .map { snap ->
                snap.toObjects(ErpFeeInvoice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.billingMonth }
            }
            .logAndRethrow(OperationType.LIST, "erp_fee_invoices", parentUid)

    fun observeAllPayments(uid: String): Flow<List<ErpPayment>> =
        db.collection("erp_payments")
            .snapshots()
            .map { snap ->
                snap.toObjects(ErpPayment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "erp_payments", uid)

    fun observeStudentPayments(studentUid: String): Flow<List<ErpPayment>> =
        db.collection("erp_payments")
            .whereEqualTo("studentUserId", studentUid)
            .snapshots()
            .map { snap ->
                snap.toObjects(ErpPayment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "erp_payments", studentUid)

    fun observeParentPayments(parentUid: String): Flow<List<ErpPayment>> =
        db.collection("erp_payments")
            .whereArrayContains("parentUserIds", parentUid)
            .snapshots()
            .map { snap ->
                snap.toObjects(ErpPayment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "erp_payments", parentUid)

    suspend fun generateMonthlyInvoice(
        student: ErpStudent,
        billingMonth: String,
        admissionFee: Long = 0L,
        extraDiscount: Long = 0L,
        dueDate: String = ErpFormatters.defaultDueDate(10),
        actorName: String
    ): Result<Unit> = runUnit(OperationType.CREATE, "erp_fee_invoices") {
        val docId = "${student.id}_$billingMonth".replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val ref = db.collection("erp_fee_invoices").document(docId)
        if (ref.get().await().exists()) {
            throw IllegalStateException("Invoice for ${student.fullName} ($billingMonth) already exists.")
        }
        val monthly = student.monthlyFee.coerceAtLeast(0L)
        val scholarship = student.scholarshipDiscount.coerceAtLeast(0L)
        val total = (monthly + admissionFee.coerceAtLeast(0L) - scholarship - extraDiscount.coerceAtLeast(0L))
            .coerceAtLeast(0L)
        val invNo = "MA-INV-${billingMonth.replace("-", "")}-${student.studentCode.takeLast(4).uppercase()}"
        ref.set(
            mapOf(
                "invoiceNumber" to invNo,
                "studentId" to student.id,
                "studentName" to student.fullName,
                "studentCode" to student.studentCode,
                "studentUserId" to student.userId,
                "parentUserIds" to student.parentUserIds,
                "batchId" to student.batchId,
                "className" to student.className,
                "billingMonth" to billingMonth,
                "monthlyFee" to monthly,
                "admissionFee" to admissionFee.coerceAtLeast(0L),
                "discount" to extraDiscount.coerceAtLeast(0L),
                "scholarship" to scholarship,
                "adjustmentAmount" to 0L,
                "adjustmentReason" to "",
                "totalPayable" to total,
                "paidAmount" to 0L,
                "balanceDue" to total,
                "dueDate" to dueDate,
                "status" to if (total == 0L) InvoiceStatus.PAID.name else InvoiceStatus.UNPAID.name,
                "lastReceiptNo" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        erpRepo.appendAuditLog(actorName, "ADMIN", "CREATE_INVOICE", "FEES", docId, "$invNo generated for ${student.fullName}: ${ErpFormatters.formatPkr(total)}")
    }

    suspend fun recordManualPayment(
        invoice: ErpFeeInvoice,
        amount: Long,
        method: PaymentMethod,
        referenceNote: String,
        receiptPrefix: String,
        actorName: String,
        idempotencyKey: String = UUID.randomUUID().toString()
    ): Result<ErpPayment> = runResult(OperationType.CREATE, "erp_payments") { uid ->
        require(amount > 0L) { "Payment amount must be greater than zero." }
        require(amount <= invoice.balanceDue) {
            "Amount exceeds remaining balance (${ErpFormatters.formatPkr(invoice.balanceDue)})."
        }
        val receiptNo = ErpRepository.newReceiptNo(receiptPrefix)
        val payId = "PAY_${idempotencyKey.replace(Regex("[^a-zA-Z0-9_-]"), "").take(28)}"
        val payRef = db.collection("erp_payments").document(payId)
        val invRef = db.collection("erp_fee_invoices").document(invoice.id)
        val today = ErpFormatters.formatDisplayDate()

        db.runTransaction { tx ->
            if (tx.get(payRef).exists()) {
                throw IllegalStateException("Duplicate payment prevented.")
            }
            val invSnap = tx.get(invRef)
            val total = invSnap.getLong("totalPayable") ?: invoice.totalPayable
            val paid = invSnap.getLong("paidAmount") ?: invoice.paidAmount
            val newPaid = paid + amount
            if (newPaid > total) {
                throw IllegalStateException("Payment exceeds total payable amount.")
            }
            val newBalance = total - newPaid
            val newStatus = when {
                newBalance == 0L -> InvoiceStatus.PAID.name
                newPaid > 0L -> InvoiceStatus.PARTIAL.name
                else -> InvoiceStatus.UNPAID.name
            }
            tx.set(
                payRef,
                mapOf(
                    "receiptNumber" to receiptNo,
                    "invoiceId" to invoice.id,
                    "studentId" to invoice.studentId,
                    "studentName" to invoice.studentName,
                    "studentUserId" to invoice.studentUserId,
                    "parentUserIds" to invoice.parentUserIds,
                    "amount" to amount,
                    "method" to method.name,
                    "referenceNote" to referenceNote.trim().take(240),
                    "paymentDate" to today,
                    "billingMonth" to invoice.billingMonth,
                    "recordedBy" to uid,
                    "recordedByName" to actorName.ifBlank { "Admin" },
                    "idempotencyKey" to idempotencyKey,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            tx.update(
                invRef,
                mapOf(
                    "paidAmount" to newPaid,
                    "balanceDue" to newBalance,
                    "status" to newStatus,
                    "lastReceiptNo" to receiptNo,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }.await()

        erpRepo.appendAuditLog(
            actorName, "ADMIN", "RECORD_PAYMENT", "FEES", payId,
            "Receipt $receiptNo: ${ErpFormatters.formatPkr(amount)} via ${method.label} for ${invoice.studentName}"
        )

        ErpPayment(
            id = payId,
            receiptNumber = receiptNo,
            invoiceId = invoice.id,
            studentId = invoice.studentId,
            studentName = invoice.studentName,
            studentUserId = invoice.studentUserId,
            parentUserIds = invoice.parentUserIds,
            amount = amount,
            method = method.name,
            referenceNote = referenceNote,
            paymentDate = today,
            billingMonth = invoice.billingMonth,
            recordedBy = uid,
            recordedByName = actorName
        )
    }

    suspend fun adjustInvoiceFee(
        invoice: ErpFeeInvoice,
        adjustmentAmount: Long,
        reason: String,
        actorName: String
    ): Result<Unit> = runUnit(OperationType.UPDATE, "erp_fee_invoices/${invoice.id}") {
        require(reason.trim().length >= 3) { "Reason is required for fee adjustments." }
        val newTotal = (invoice.totalPayable + adjustmentAmount).coerceAtLeast(invoice.paidAmount)
        val newBalance = (newTotal - invoice.paidAmount).coerceAtLeast(0L)
        val status = if (newBalance == 0L) InvoiceStatus.PAID.name
        else if (invoice.paidAmount > 0L) InvoiceStatus.PARTIAL.name
        else InvoiceStatus.UNPAID.name
        db.collection("erp_fee_invoices").document(invoice.id).update(
            mapOf(
                "adjustmentAmount" to (invoice.adjustmentAmount + adjustmentAmount),
                "adjustmentReason" to reason.trim().take(240),
                "totalPayable" to newTotal,
                "balanceDue" to newBalance,
                "status" to status,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        erpRepo.appendAuditLog(
            actorName, "ADMIN", "ADJUST_FEE", "FEES", invoice.id,
            "Adjusted ${invoice.invoiceNumber} by ${ErpFormatters.formatPkr(adjustmentAmount)}: $reason"
        )
    }

    // --- EXPENSES & SALARIES ---

    fun observeExpenses(uid: String): Flow<List<ErpExpense>> =
        db.collection("erp_expenses")
            .snapshots()
            .map { snap ->
                snap.toObjects(ErpExpense::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "erp_expenses", uid)

    suspend fun addExpense(
        title: String,
        category: ExpenseCategory,
        amount: Long,
        vendor: String,
        notes: String,
        actorName: String
    ): Result<Unit> = runUnit(OperationType.CREATE, "erp_expenses") { uid ->
        require(title.trim().length >= 2 && amount > 0L) { "Valid title and amount required." }
        val ref = db.collection("erp_expenses").document()
        ref.set(
            mapOf(
                "title" to title.trim().take(160),
                "category" to category.name,
                "amount" to amount,
                "expenseDate" to ErpFormatters.formatDisplayDate(),
                "billingMonth" to ErpFormatters.formatBillingMonth(),
                "vendor" to vendor.trim().take(120),
                "notes" to notes.trim().take(300),
                "recordedBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        erpRepo.appendAuditLog(actorName, "ADMIN", "ADD_EXPENSE", "ACCOUNTING", ref.id, "$title (${category.label}): ${ErpFormatters.formatPkr(amount)}")
    }

    fun observeSalaries(uid: String): Flow<List<ErpSalary>> =
        db.collection("erp_salaries")
            .snapshots()
            .map { snap ->
                snap.toObjects(ErpSalary::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "erp_salaries", uid)

    suspend fun recordSalaryPayment(
        staff: ErpStaff,
        billingMonth: String,
        bonus: Long,
        deduction: Long,
        method: PaymentMethod,
        actorName: String
    ): Result<Unit> = runUnit(OperationType.CREATE, "erp_salaries") { uid ->
        val net = (staff.monthlySalary + bonus - deduction).coerceAtLeast(0L)
        val ref = db.collection("erp_salaries").document()
        ref.set(
            mapOf(
                "staffId" to staff.id,
                "staffName" to staff.fullName,
                "billingMonth" to billingMonth,
                "baseSalary" to staff.monthlySalary,
                "bonus" to bonus.coerceAtLeast(0L),
                "deduction" to deduction.coerceAtLeast(0L),
                "netPaid" to net,
                "paidDate" to ErpFormatters.formatDisplayDate(),
                "method" to method.name,
                "status" to "PAID",
                "recordedBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        if (net > 0L) {
            addExpense("Salary: ${staff.fullName} ($billingMonth)", ExpenseCategory.SALARY, net, staff.fullName, "Paid via ${method.label}", actorName)
        }
    }

    // --- EXAMS & MARKS ---

    fun observeExams(uid: String, isAdmin: Boolean, isTeacher: Boolean): Flow<List<ErpExam>> {
        val query = when {
            isAdmin -> db.collection("erp_exams")
            isTeacher -> db.collection("erp_exams").whereEqualTo("teacherId", uid)
            else -> db.collection("erp_exams").whereEqualTo("published", true)
        }
        return query.snapshots()
            .map { snap ->
                snap.toObjects(ErpExam::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.examDateKey }
            }
            .logAndRethrow(OperationType.LIST, "erp_exams", uid)
    }

    suspend fun createExam(exam: ErpExam, actorName: String, actorRole: String): Result<Unit> =
        runUnit(OperationType.CREATE, "erp_exams") { uid ->
            require(exam.title.trim().length >= 2 && exam.totalMarks > 0L) { "Exam title and total marks required." }
            val ref = db.collection("erp_exams").document()
            ref.set(
                mapOf(
                    "title" to exam.title.trim().take(160),
                    "className" to exam.className.trim().take(80),
                    "batchId" to exam.batchId,
                    "batchName" to exam.batchName,
                    "subject" to exam.subject.trim().take(80),
                    "teacherId" to exam.teacherId.ifBlank { uid },
                    "teacherName" to exam.teacherName.ifBlank { actorName },
                    "examDate" to exam.examDate.ifBlank { ErpFormatters.formatDisplayDate() },
                    "examDateKey" to ErpFormatters.displayDateToDateKey(exam.examDate),
                    "totalMarks" to exam.totalMarks,
                    "passingMarks" to exam.passingMarks.coerceIn(0L, exam.totalMarks),
                    "published" to exam.published,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            erpRepo.appendAuditLog(actorName, actorRole, "CREATE_EXAM", "EXAMS", ref.id, "${exam.title} (${exam.subject})")
        }

    fun observeExamMarks(uid: String, role: String): Flow<List<ErpExamMark>> {
        val query = when (role) {
            "ADMIN" -> db.collection("erp_exam_marks")
            "TEACHER" -> db.collection("erp_exam_marks").whereEqualTo("teacherId", uid)
            "PARENT" -> db.collection("erp_exam_marks").whereArrayContains("parentUserIds", uid)
            else -> db.collection("erp_exam_marks").whereEqualTo("studentUserId", uid)
        }
        return query.snapshots()
            .map { it.toObjects(ErpExamMark::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logAndRethrow(OperationType.LIST, "erp_exam_marks", uid)
    }

    suspend fun saveExamMark(
        exam: ErpExam,
        student: ErpStudent,
        obtainedMarks: Long,
        remarks: String,
        settings: ErpSettings,
        actorName: String,
        actorRole: String
    ): Result<Unit> = runUnit(OperationType.WRITE, "erp_exam_marks") { uid ->
        require(obtainedMarks in 0L..exam.totalMarks) { "Marks must be between 0 and ${exam.totalMarks}." }
        val pct = ErpFormatters.calculatePercentage(obtainedMarks, exam.totalMarks)
        val grade = ErpFormatters.calculateGrade(pct, settings)
        val docId = "${exam.id}_${student.id}".replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val ref = db.collection("erp_exam_marks").document(docId)
        val exists = ref.get().await().exists()
        val data = hashMapOf<String, Any>(
            "examId" to exam.id,
            "examTitle" to exam.title,
            "subject" to exam.subject,
            "studentId" to student.id,
            "studentName" to student.fullName,
            "studentUserId" to student.userId,
            "parentUserIds" to student.parentUserIds,
            "batchId" to exam.batchId,
            "teacherId" to exam.teacherId.ifBlank { uid },
            "obtainedMarks" to obtainedMarks,
            "totalMarks" to exam.totalMarks,
            "percentage" to pct,
            "grade" to grade,
            "remarks" to remarks.trim().take(240),
            "examDate" to exam.examDate,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!exists) {
            data["createdAt"] = FieldValue.serverTimestamp()
            ref.set(data).await()
        } else {
            ref.update(data).await()
        }
        erpRepo.appendAuditLog(actorName, actorRole, "SAVE_MARK", "EXAMS", docId, "${student.fullName} - ${exam.title}: $obtainedMarks/${exam.totalMarks} ($grade)")
    }

    // --- 10-SKILL STUDENT DEVELOPMENT ---

    fun observeStudentProgress(uid: String, role: String): Flow<List<ErpStudentProgress>> {
        val query = when (role) {
            "ADMIN" -> db.collection("erp_student_progress")
            "TEACHER" -> db.collection("erp_student_progress").whereEqualTo("teacherId", uid)
            "PARENT" -> db.collection("erp_student_progress").whereArrayContains("parentUserIds", uid)
            else -> db.collection("erp_student_progress").whereEqualTo("studentUserId", uid)
        }
        return query.snapshots()
            .map { snap ->
                snap.toObjects(ErpStudentProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "erp_student_progress", uid)
    }

    suspend fun saveStudentProgress(progress: ErpStudentProgress, student: ErpStudent, actorName: String): Result<Unit> =
        runUnit(OperationType.CREATE, "erp_student_progress") { uid ->
            val ref = db.collection("erp_student_progress").document()
            ref.set(
                mapOf(
                    "studentId" to student.id,
                    "studentName" to student.fullName,
                    "studentUserId" to student.userId,
                    "parentUserIds" to student.parentUserIds,
                    "batchId" to student.batchId,
                    "teacherId" to uid,
                    "teacherName" to actorName.ifBlank { "Mentor" },
                    "recordedDate" to ErpFormatters.formatDisplayDate(),
                    "conceptualUnderstanding" to progress.conceptualUnderstanding.coerceIn(1L, 5L),
                    "criticalThinking" to progress.criticalThinking.coerceIn(1L, 5L),
                    "problemSolving" to progress.problemSolving.coerceIn(1L, 5L),
                    "communication" to progress.communication.coerceIn(1L, 5L),
                    "readingSkills" to progress.readingSkills.coerceIn(1L, 5L),
                    "writingSkills" to progress.writingSkills.coerceIn(1L, 5L),
                    "practicalApplication" to progress.practicalApplication.coerceIn(1L, 5L),
                    "classParticipation" to progress.classParticipation.coerceIn(1L, 5L),
                    "homeworkConsistency" to progress.homeworkConsistency.coerceIn(1L, 5L),
                    "independentLearning" to progress.independentLearning.coerceIn(1L, 5L),
                    "strengths" to progress.strengths.trim().take(500),
                    "improvementAreas" to progress.improvementAreas.trim().take(500),
                    "goals" to progress.goals.trim().take(400),
                    "recommendedActivities" to progress.recommendedActivities.trim().take(400),
                    "observation" to progress.observation.trim().take(600),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    // --- LIBRARY, PARENT MESSAGES, INVENTORY & SETTINGS ---

    fun observeLibrary(uid: String, isAdmin: Boolean, isTeacher: Boolean): Flow<List<ErpLibraryResource>> {
        val query = when {
            isAdmin -> db.collection("erp_library")
            isTeacher -> db.collection("erp_library").whereEqualTo("teacherId", uid)
            else -> db.collection("erp_library").whereEqualTo("published", true)
        }
        return query.snapshots()
            .map { snap ->
                snap.toObjects(ErpLibraryResource::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "erp_library", uid)
    }

    suspend fun addLibraryResource(res: ErpLibraryResource, actorName: String): Result<Unit> =
        runUnit(OperationType.CREATE, "erp_library") { uid ->
            require(res.title.trim().length >= 2) { "Resource title is required." }
            db.collection("erp_library").document().set(
                mapOf(
                    "title" to res.title.trim().take(160),
                    "resourceType" to res.parsedType.name,
                    "subject" to res.subject.trim().take(80),
                    "className" to res.className.trim().take(80),
                    "batchId" to res.batchId,
                    "teacherId" to uid,
                    "teacherName" to actorName.ifBlank { "Faculty" },
                    "topic" to res.topic.trim().take(120),
                    "url" to res.url.trim().take(500),
                    "notes" to res.notes.trim().take(800),
                    "dateText" to ErpFormatters.formatDisplayDate(),
                    "published" to res.published,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    fun observeParentMessages(uid: String, role: String): Flow<List<ErpParentMessage>> {
        val query = when (role) {
            "ADMIN" -> db.collection("erp_parent_messages")
            "TEACHER" -> db.collection("erp_parent_messages").whereEqualTo("teacherId", uid)
            else -> db.collection("erp_parent_messages").whereEqualTo("parentUserId", uid)
        }
        return query.snapshots()
            .map { snap ->
                snap.toObjects(ErpParentMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "erp_parent_messages", uid)
    }

    suspend fun sendParentMessage(
        parentName: String,
        student: ErpStudent,
        recipientRole: String,
        teacherId: String,
        subject: String,
        message: String
    ): Result<Unit> = runUnit(OperationType.CREATE, "erp_parent_messages") { uid ->
        require(subject.trim().length >= 2 && message.trim().length >= 2) { "Subject and message are required." }
        db.collection("erp_parent_messages").document().set(
            mapOf(
                "parentUserId" to uid,
                "parentName" to parentName.ifBlank { "Parent" },
                "studentId" to student.id,
                "studentName" to student.fullName,
                "recipientRole" to recipientRole,
                "teacherId" to teacherId,
                "subject" to subject.trim().take(160),
                "message" to message.trim().take(2000),
                "replyText" to "",
                "repliedByName" to "",
                "status" to "OPEN",
                "dateText" to ErpFormatters.formatDisplayDate(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun replyParentMessage(msgId: String, reply: String, actorName: String): Result<Unit> =
        runUnit(OperationType.UPDATE, "erp_parent_messages/$msgId") {
            db.collection("erp_parent_messages").document(msgId).update(
                mapOf(
                    "replyText" to reply.trim().take(2000),
                    "repliedByName" to actorName.ifBlank { "Staff" },
                    "status" to "REPLIED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    fun observeInventory(adminUid: String): Flow<List<ErpInventoryItem>> =
        db.collection("erp_inventory")
            .snapshots()
            .map { snap ->
                snap.toObjects(ErpInventoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.itemName.lowercase() }
            }
            .logAndRethrow(OperationType.LIST, "erp_inventory", adminUid)

    fun observeStockMovements(adminUid: String): Flow<List<ErpStockMovement>> =
        db.collection("erp_stock_movements")
            .snapshots()
            .map { snap ->
                snap.toObjects(ErpStockMovement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "erp_stock_movements", adminUid)

    suspend fun saveInventoryItem(item: ErpInventoryItem, actorName: String): Result<Unit> =
        runUnit(OperationType.WRITE, "erp_inventory") {
            require(item.itemName.trim().length >= 2) { "Item name is required." }
            val ref = if (item.id.isBlank()) db.collection("erp_inventory").document()
            else db.collection("erp_inventory").document(item.id)
            val isCreate = item.id.isBlank() || !ref.get().await().exists()
            val data = hashMapOf<String, Any>(
                "itemName" to item.itemName.trim().take(140),
                "category" to item.parsedCategory.name,
                "quantity" to item.quantity.coerceAtLeast(0L),
                "lowStockThreshold" to item.lowStockThreshold.coerceAtLeast(0L),
                "purchaseDate" to item.purchaseDate.ifBlank { ErpFormatters.formatDisplayDate() },
                "purchaseCost" to item.purchaseCost.coerceAtLeast(0L),
                "supplier" to item.supplier.trim().take(140),
                "notes" to item.notes.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isCreate) {
                data["createdAt"] = FieldValue.serverTimestamp()
                ref.set(data).await()
                erpRepo.appendAuditLog(actorName, "ADMIN", "ADD_INVENTORY", "INVENTORY", ref.id, "${item.itemName} (qty ${item.quantity})")
            } else {
                ref.update(data).await()
            }
        }

    suspend fun adjustInventoryStock(
        item: ErpInventoryItem,
        type: String,
        delta: Long,
        reason: String,
        actorName: String
    ): Result<Unit> = runUnit(OperationType.UPDATE, "erp_inventory/${item.id}") {
        require(delta > 0L) { "Quantity must be positive." }
        val newQty = if (type == "IN") item.quantity + delta else (item.quantity - delta).coerceAtLeast(0L)
        db.collection("erp_inventory").document(item.id).update(
            mapOf("quantity" to newQty, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        db.collection("erp_stock_movements").document().set(
            mapOf(
                "itemId" to item.id,
                "itemName" to item.itemName,
                "movementType" to type,
                "delta" to delta,
                "reason" to reason.trim().ifBlank { "Stock adjustment" }.take(200),
                "dateText" to ErpFormatters.formatDisplayDate(),
                "recordedByName" to actorName.ifBlank { "Admin" },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    fun observeSettings(uid: String): Flow<ErpSettings> =
        db.collection("erp_settings").document("main")
            .snapshots()
            .map { snap ->
                snap.toObject(ErpSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: ErpSettings()
            }
            .logAndRethrow(OperationType.GET, "erp_settings/main", uid)

    suspend fun saveSettings(settings: ErpSettings, actorName: String): Result<Unit> =
        runUnit(OperationType.WRITE, "erp_settings/main") {
            val ref = db.collection("erp_settings").document("main")
            val exists = ref.get().await().exists()
            val data = hashMapOf<String, Any>(
                "academyName" to settings.academyName.trim().ifBlank { "MENTOR ACADEMY" },
                "motto" to settings.motto.trim(),
                "address" to settings.address.trim(),
                "contactPhone" to settings.contactPhone.trim(),
                "contactEmail" to settings.contactEmail.trim(),
                "academicSession" to settings.academicSession.trim(),
                "receiptPrefix" to settings.receiptPrefix.trim().ifBlank { "MA-RCP" },
                "currency" to "PKR",
                "timezone" to "Asia/Karachi",
                "dateFormat" to "DD-MM-YYYY",
                "language" to settings.language.ifBlank { "English" },
                "gradeAPlus" to settings.gradeAPlus.coerceIn(50L, 100L),
                "gradeA" to settings.gradeA.coerceIn(40L, 99L),
                "gradeB" to settings.gradeB.coerceIn(30L, 98L),
                "gradeC" to settings.gradeC.coerceIn(20L, 97L),
                "gradeD" to settings.gradeD.coerceIn(10L, 96L),
                "pushNotificationsReady" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!exists) {
                data["createdAt"] = FieldValue.serverTimestamp()
                ref.set(data).await()
            } else {
                ref.update(data).await()
            }
            erpRepo.appendAuditLog(actorName, "ADMIN", "UPDATE_SETTINGS", "SETTINGS", "main", "Updated academy configuration")
        }

    // --- INTERNAL ---

    private suspend fun runUnit(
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

    private suspend fun <T> runResult(
        op: OperationType,
        path: String,
        block: suspend (uid: String) -> T
    ): Result<T> = try {
        val uid = requireUserId()
        Result.success(block(uid))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }
}
