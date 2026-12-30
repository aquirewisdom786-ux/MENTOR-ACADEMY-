package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

// --- ERP ENUMS ---

enum class StudentStatus(val label: String) {
    ACTIVE("Active"),
    INACTIVE("Inactive"),
    ARCHIVED("Archived"),
    GRADUATED("Graduated");

    companion object {
        fun safeValueOf(raw: String?): StudentStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ACTIVE
    }
}

enum class AttendanceStatus(val label: String, val short: String) {
    PRESENT("Present", "P"),
    ABSENT("Absent", "A"),
    LATE("Late", "L"),
    LEAVE("Leave", "LV");

    companion object {
        fun safeValueOf(raw: String?): AttendanceStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PRESENT
    }
}

enum class PaymentMethod(val label: String) {
    CASH("Cash"),
    BANK_TRANSFER("Bank Transfer"),
    EASYPAISA("Easypaisa"),
    JAZZCASH("JazzCash"),
    OTHER("Other");

    companion object {
        fun safeValueOf(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CASH
    }
}

enum class InvoiceStatus(val label: String) {
    UNPAID("Unpaid"),
    PARTIAL("Partial"),
    PAID("Paid"),
    OVERDUE("Overdue");

    companion object {
        fun safeValueOf(raw: String?): InvoiceStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: UNPAID
    }
}

enum class ExpenseCategory(val label: String) {
    RENT("Rent"),
    ELECTRICITY("Electricity"),
    INTERNET("Internet"),
    STATIONERY("Stationery"),
    SALARY("Teacher Salary"),
    OPERATIONAL("Operational"),
    OTHER("Other");

    companion object {
        fun safeValueOf(raw: String?): ExpenseCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OTHER
    }
}

enum class InventoryCategory(val label: String) {
    STATIONERY("Stationery"),
    BOOKS("Books"),
    EQUIPMENT("Learning Equipment"),
    FURNITURE("Furniture"),
    COMPUTER("Computer Equipment"),
    OTHER("Other Assets");

    companion object {
        fun safeValueOf(raw: String?): InventoryCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OTHER
    }
}

// --- ERP ENTITIES ---

@Keep
@IgnoreExtraProperties
data class ParentRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val phone: String = "",
    val assignedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudentParentLink(
    @DocumentId val id: String = "",
    val parentUserId: String = "",
    val parentName: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val relationship: String = "Parent",
    val assignedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ErpStudent(
    @DocumentId val id: String = "",
    val studentCode: String = "",
    val userId: String = "",
    val parentUserIds: List<String> = emptyList(),
    val fullName: String = "",
    val fatherName: String = "",
    val dateOfBirth: String = "",
    val gender: String = "Male",
    val photoUrl: String = "",
    val guardianName: String = "",
    val parentContact: String = "",
    val emergencyContact: String = "",
    val address: String = "",
    val admissionDate: String = "",
    val previousSchool: String = "",
    val className: String = "",
    val batchId: String = "",
    val batchName: String = "",
    val enrolledSubjects: List<String> = emptyList(),
    val monthlyFee: Long = 0L,
    val scholarshipDiscount: Long = 0L,
    val status: String = "ACTIVE",
    val remarks: String = "",
    val transferHistory: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: StudentStatus get() = StudentStatus.safeValueOf(status)
    val netMonthlyFee: Long get() = (monthlyFee - scholarshipDiscount).coerceAtLeast(0L)
}

@Keep
@IgnoreExtraProperties
data class ErpStaff(
    @DocumentId val id: String = "",
    val staffCode: String = "",
    val userId: String = "",
    val fullName: String = "",
    val roleTitle: String = "Teacher",
    val qualification: String = "",
    val contact: String = "",
    val email: String = "",
    val address: String = "",
    val subjects: List<String> = emptyList(),
    val assignedClassNames: List<String> = emptyList(),
    val assignedBatchIds: List<String> = emptyList(),
    val joiningDate: String = "",
    val monthlySalary: Long = 0L,
    val employmentStatus: String = "ACTIVE",
    val responsibilities: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ErpBatch(
    @DocumentId val id: String = "",
    val batchCode: String = "",
    val batchName: String = "",
    val className: String = "",
    val teacherId: String = "",
    val teacherName: String = "",
    val extraTeacherIds: List<String> = emptyList(),
    val subjects: List<String> = emptyList(),
    val weeklyDays: List<String> = emptyList(),
    val startTime: String = "15:00",
    val endTime: String = "16:30",
    val room: String = "Room 1",
    val monthlyFeeDefault: Long = 3000L,
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ErpTimetableSlot(
    @DocumentId val id: String = "",
    val batchId: String = "",
    val batchName: String = "",
    val className: String = "",
    val subject: String = "",
    val teacherId: String = "",
    val teacherName: String = "",
    val dayOfWeek: String = "Monday",
    val startTime: String = "15:00",
    val endTime: String = "16:00",
    val startMinutes: Long = 900L,
    val endMinutes: Long = 960L,
    val room: String = "Room 1",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ErpAttendanceRecord(
    @DocumentId val id: String = "",
    val batchId: String = "",
    val batchName: String = "",
    val className: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val studentUserId: String = "",
    val parentUserIds: List<String> = emptyList(),
    val teacherId: String = "",
    val dateKey: String = "",
    val displayDate: String = "",
    val status: String = "PRESENT",
    val reason: String = "",
    val markedByName: String = "",
    val editHistory: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: AttendanceStatus get() = AttendanceStatus.safeValueOf(status)
}

@Keep
@IgnoreExtraProperties
data class ErpStaffAttendance(
    @DocumentId val id: String = "",
    val staffId: String = "",
    val staffName: String = "",
    val dateKey: String = "",
    val displayDate: String = "",
    val status: String = "PRESENT",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: AttendanceStatus get() = AttendanceStatus.safeValueOf(status)
}

@Keep
@IgnoreExtraProperties
data class ErpFeeInvoice(
    @DocumentId val id: String = "",
    val invoiceNumber: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val studentCode: String = "",
    val studentUserId: String = "",
    val parentUserIds: List<String> = emptyList(),
    val batchId: String = "",
    val className: String = "",
    val billingMonth: String = "",
    val monthlyFee: Long = 0L,
    val admissionFee: Long = 0L,
    val discount: Long = 0L,
    val scholarship: Long = 0L,
    val adjustmentAmount: Long = 0L,
    val adjustmentReason: String = "",
    val totalPayable: Long = 0L,
    val paidAmount: Long = 0L,
    val balanceDue: Long = 0L,
    val dueDate: String = "",
    val status: String = "UNPAID",
    val lastReceiptNo: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: InvoiceStatus get() = InvoiceStatus.safeValueOf(status)
}

@Keep
@IgnoreExtraProperties
data class ErpPayment(
    @DocumentId val id: String = "",
    val receiptNumber: String = "",
    val invoiceId: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val studentUserId: String = "",
    val parentUserIds: List<String> = emptyList(),
    val amount: Long = 0L,
    val method: String = "CASH",
    val referenceNote: String = "",
    val paymentDate: String = "",
    val billingMonth: String = "",
    val recordedBy: String = "",
    val recordedByName: String = "",
    val idempotencyKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedMethod: PaymentMethod get() = PaymentMethod.safeValueOf(method)
}

@Keep
@IgnoreExtraProperties
data class ErpExpense(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = "OPERATIONAL",
    val amount: Long = 0L,
    val expenseDate: String = "",
    val billingMonth: String = "",
    val vendor: String = "",
    val notes: String = "",
    val recordedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedCategory: ExpenseCategory get() = ExpenseCategory.safeValueOf(category)
}

@Keep
@IgnoreExtraProperties
data class ErpSalary(
    @DocumentId val id: String = "",
    val staffId: String = "",
    val staffName: String = "",
    val billingMonth: String = "",
    val baseSalary: Long = 0L,
    val bonus: Long = 0L,
    val deduction: Long = 0L,
    val netPaid: Long = 0L,
    val paidDate: String = "",
    val method: String = "CASH",
    val status: String = "PAID",
    val recordedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ErpExam(
    @DocumentId val id: String = "",
    val title: String = "",
    val className: String = "",
    val batchId: String = "",
    val batchName: String = "",
    val subject: String = "",
    val teacherId: String = "",
    val teacherName: String = "",
    val examDate: String = "",
    val examDateKey: String = "",
    val totalMarks: Long = 100L,
    val passingMarks: Long = 40L,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ErpExamMark(
    @DocumentId val id: String = "",
    val examId: String = "",
    val examTitle: String = "",
    val subject: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val studentUserId: String = "",
    val parentUserIds: List<String> = emptyList(),
    val batchId: String = "",
    val teacherId: String = "",
    val obtainedMarks: Long = 0L,
    val totalMarks: Long = 100L,
    val percentage: Long = 0L,
    val grade: String = "F",
    val remarks: String = "",
    val examDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ErpStudentProgress(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val studentUserId: String = "",
    val parentUserIds: List<String> = emptyList(),
    val batchId: String = "",
    val teacherId: String = "",
    val teacherName: String = "",
    val recordedDate: String = "",
    val conceptualUnderstanding: Long = 3L,
    val criticalThinking: Long = 3L,
    val problemSolving: Long = 3L,
    val communication: Long = 3L,
    val readingSkills: Long = 3L,
    val writingSkills: Long = 3L,
    val practicalApplication: Long = 3L,
    val classParticipation: Long = 3L,
    val homeworkConsistency: Long = 3L,
    val independentLearning: Long = 3L,
    val strengths: String = "",
    val improvementAreas: String = "",
    val goals: String = "",
    val recommendedActivities: String = "",
    val observation: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val skillScores: List<Pair<String, Long>>
        get() = listOf(
            "Conceptual Understanding" to conceptualUnderstanding,
            "Critical Thinking" to criticalThinking,
            "Problem Solving" to problemSolving,
            "Communication" to communication,
            "Reading Skills" to readingSkills,
            "Writing Skills" to writingSkills,
            "Practical Application" to practicalApplication,
            "Class Participation" to classParticipation,
            "Homework Consistency" to homeworkConsistency,
            "Independent Learning" to independentLearning
        )

    val averageScore: Double
        get() = skillScores.map { it.second }.average()
}

@Keep
@IgnoreExtraProperties
data class ErpLibraryResource(
    @DocumentId val id: String = "",
    val title: String = "",
    val resourceType: String = "PDF",
    val subject: String = "",
    val className: String = "",
    val batchId: String = "",
    val teacherId: String = "",
    val teacherName: String = "",
    val topic: String = "",
    val url: String = "",
    val notes: String = "",
    val dateText: String = "",
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedType: ResourceType get() = ResourceType.safeValueOf(resourceType)
}

@Keep
@IgnoreExtraProperties
data class ErpParentMessage(
    @DocumentId val id: String = "",
    val parentUserId: String = "",
    val parentName: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val recipientRole: String = "ADMIN",
    val teacherId: String = "",
    val subject: String = "",
    val message: String = "",
    val replyText: String = "",
    val repliedByName: String = "",
    val status: String = "OPEN",
    val dateText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ErpInventoryItem(
    @DocumentId val id: String = "",
    val itemName: String = "",
    val category: String = "STATIONERY",
    val quantity: Long = 0L,
    val lowStockThreshold: Long = 5L,
    val purchaseDate: String = "",
    val purchaseCost: Long = 0L,
    val supplier: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedCategory: InventoryCategory get() = InventoryCategory.safeValueOf(category)
    val isLowStock: Boolean get() = quantity <= lowStockThreshold
}

@Keep
@IgnoreExtraProperties
data class ErpStockMovement(
    @DocumentId val id: String = "",
    val itemId: String = "",
    val itemName: String = "",
    val movementType: String = "IN",
    val delta: Long = 0L,
    val reason: String = "",
    val dateText: String = "",
    val recordedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ErpSettings(
    @DocumentId val id: String = "main",
    val academyName: String = "MENTOR ACADEMY",
    val motto: String = "WE DON'T JUST TEACH — WE TEACH YOU HOW TO LEARN.",
    val address: String = "Main Campus, Pakistan",
    val contactPhone: String = "+92 300 0000000",
    val contactEmail: String = "info@mentoracademy.pk",
    val academicSession: String = "2026-2027",
    val receiptPrefix: String = "MA-RCP",
    val currency: String = "PKR",
    val timezone: String = "Asia/Karachi",
    val dateFormat: String = "DD-MM-YYYY",
    val language: String = "English",
    val gradeAPlus: Long = 90L,
    val gradeA: Long = 80L,
    val gradeB: Long = 70L,
    val gradeC: Long = 60L,
    val gradeD: Long = 50L,
    val pushNotificationsReady: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ErpAuditLog(
    @DocumentId val id: String = "",
    val actorId: String = "",
    val actorName: String = "",
    val actorRole: String = "ADMIN",
    val action: String = "",
    val module: String = "",
    val targetId: String = "",
    val summary: String = "",
    val dateText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
