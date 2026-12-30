package com.example.data.repository

import com.example.data.firestore.OperationType
import com.example.data.firestore.handleFirestoreError
import com.example.data.model.AttendanceStatus
import com.example.data.model.ErpAttendanceRecord
import com.example.data.model.ErpAuditLog
import com.example.data.model.ErpBatch
import com.example.data.model.ErpStaff
import com.example.data.model.ErpStaffAttendance
import com.example.data.model.ErpStudent
import com.example.data.model.ErpTimetableSlot
import com.example.data.model.ParentRecord
import com.example.data.model.StudentParentLink
import com.example.data.model.StudentStatus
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

class ErpRepository(
    val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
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

    suspend fun appendAuditLog(
        actorName: String,
        actorRole: String,
        action: String,
        module: String,
        targetId: String,
        summary: String
    ) {
        val uid = auth.currentUser?.uid ?: return
        try {
            db.collection("erp_audit_logs").document().set(
                mapOf(
                    "actorId" to uid,
                    "actorName" to actorName.ifBlank { "User" }.take(120),
                    "actorRole" to actorRole.take(20),
                    "action" to action.take(80),
                    "module" to module.take(60),
                    "targetId" to targetId.take(128),
                    "summary" to summary.take(500),
                    "dateText" to ErpFormatters.formatDisplayDate(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
            // Audit failure should never silently crash completed UI flow, already logged via Firestore rules if denied
        }
    }

    // --- STUDENTS ---

    fun observeAllStudents(uid: String): Flow<List<ErpStudent>> =
        db.collection("erp_students")
            .snapshots()
            .map { snap ->
                snap.toObjects(ErpStudent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.fullName.lowercase() }
            }
            .logAndRethrow(OperationType.LIST, "erp_students", uid)

    fun observeStudentSelf(uid: String): Flow<List<ErpStudent>> =
        db.collection("erp_students")
            .whereEqualTo("studentUserId", uid)
            .snapshots()
            .map { it.toObjects(ErpStudent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logAndRethrow(OperationType.LIST, "erp_students", uid)

    fun observeParentStudents(parentUid: String): Flow<List<ErpStudent>> =
        db.collection("erp_students")
            .whereArrayContains("parentUserIds", parentUid)
            .snapshots()
            .map { snap ->
                snap.toObjects(ErpStudent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.fullName.lowercase() }
            }
            .logAndRethrow(OperationType.LIST, "erp_students", parentUid)

    suspend fun saveStudent(
        existingId: String?,
        existingCode: String?,
        student: ErpStudent,
        actorName: String
    ): Result<String> = runResult(OperationType.WRITE, "erp_students") {
        require(student.fullName.trim().length >= 2) { "Student full name is required." }
        val ref = if (existingId.isNullOrBlank()) {
            db.collection("erp_students").document()
        } else {
            db.collection("erp_students").document(existingId)
        }
        val code = existingCode?.takeIf { it.isNotBlank() }
            ?: "MA-S-${(1000..9999).random()}"
        val isCreate = existingId.isNullOrBlank() || !ref.get().await().exists()
        val base = hashMapOf<String, Any>(
            "studentCode" to code,
            "userId" to student.userId.trim().take(128),
            "studentUserId" to student.userId.trim().take(128),
            "parentUserIds" to student.parentUserIds.distinct().take(10),
            "fullName" to student.fullName.trim().take(120),
            "fatherName" to student.fatherName.trim().take(120),
            "dateOfBirth" to student.dateOfBirth.trim().take(30),
            "gender" to student.gender.trim().ifBlank { "Male" }.take(20),
            "photoUrl" to student.photoUrl.trim().take(500),
            "guardianName" to student.guardianName.trim().take(120),
            "parentContact" to student.parentContact.trim().take(40),
            "emergencyContact" to student.emergencyContact.trim().take(40),
            "address" to student.address.trim().take(400),
            "admissionDate" to student.admissionDate.ifBlank { ErpFormatters.formatDisplayDate() }.take(30),
            "previousSchool" to student.previousSchool.trim().take(200),
            "className" to student.className.trim().take(80),
            "batchId" to student.batchId.trim().take(128),
            "batchName" to student.batchName.trim().take(120),
            "enrolledSubjects" to student.enrolledSubjects.map { it.trim() }.filter { it.isNotEmpty() }.take(30),
            "monthlyFee" to student.monthlyFee.coerceAtLeast(0L),
            "scholarshipDiscount" to student.scholarshipDiscount.coerceAtLeast(0L),
            "status" to student.parsedStatus.name,
            "remarks" to student.remarks.trim().take(600),
            "transferHistory" to student.transferHistory.take(40),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (isCreate) {
            base["createdAt"] = FieldValue.serverTimestamp()
            ref.set(base).await()
            appendAuditLog(actorName, "ADMIN", "CREATE_STUDENT", "STUDENTS", ref.id, "Registered ${student.fullName} ($code)")
        } else {
            ref.update(base).await()
            appendAuditLog(actorName, "ADMIN", "UPDATE_STUDENT", "STUDENTS", ref.id, "Updated ${student.fullName} ($code)")
        }
        ref.id
    }

    suspend fun archiveStudent(student: ErpStudent, actorName: String): Result<Unit> =
        runUnit(OperationType.UPDATE, "erp_students/${student.id}") {
            db.collection("erp_students").document(student.id).update(
                mapOf(
                    "status" to StudentStatus.ARCHIVED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            appendAuditLog(actorName, "ADMIN", "ARCHIVE_STUDENT", "STUDENTS", student.id, "Archived ${student.fullName} (history preserved)")
        }

    suspend fun transferStudentBatch(
        student: ErpStudent,
        newBatch: ErpBatch,
        actorName: String
    ): Result<Unit> = runUnit(OperationType.UPDATE, "erp_students/${student.id}") {
        val entry = "${ErpFormatters.formatDisplayDate()}: ${student.batchName.ifBlank { "Unassigned" }} → ${newBatch.batchName} (${newBatch.className})"
        val updatedHistory = (student.transferHistory + entry).takeLast(40)
        db.collection("erp_students").document(student.id).update(
            mapOf(
                "batchId" to newBatch.id,
                "batchName" to newBatch.batchName,
                "className" to newBatch.className,
                "transferHistory" to updatedHistory,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        appendAuditLog(actorName, "ADMIN", "TRANSFER_BATCH", "STUDENTS", student.id, entry)
    }

    // --- PARENTS & STUDENT-PARENT LINKS ---

    fun observeAllParents(uid: String): Flow<List<ParentRecord>> =
        db.collection("parents")
            .snapshots()
            .map { it.toObjects(ParentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logAndRethrow(OperationType.LIST, "parents", uid)

    fun observeAllParentLinks(uid: String): Flow<List<StudentParentLink>> =
        db.collection("student_parent_links")
            .snapshots()
            .map { it.toObjects(StudentParentLink::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logAndRethrow(OperationType.LIST, "student_parent_links", uid)

    fun observeMyParentLinks(parentUid: String): Flow<List<StudentParentLink>> =
        db.collection("student_parent_links")
            .whereEqualTo("parentUserId", parentUid)
            .snapshots()
            .map { it.toObjects(StudentParentLink::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logAndRethrow(OperationType.LIST, "student_parent_links", parentUid)

    suspend fun linkParentToStudent(
        parentUserId: String,
        parentName: String,
        student: ErpStudent,
        relationship: String,
        actorName: String
    ): Result<Unit> = runUnit(OperationType.WRITE, "student_parent_links") { adminUid ->
        val linkId = "${parentUserId}_${student.id}"
        db.collection("student_parent_links").document(linkId).set(
            mapOf(
                "parentUserId" to parentUserId.trim(),
                "parentName" to parentName.trim().take(120),
                "studentId" to student.id,
                "studentName" to student.fullName.take(120),
                "relationship" to relationship.trim().ifBlank { "Parent" }.take(40),
                "assignedBy" to adminUid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        val updatedParents = (student.parentUserIds + parentUserId.trim()).distinct().take(10)
        db.collection("erp_students").document(student.id).update(
            mapOf(
                "parentUserIds" to updatedParents,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        appendAuditLog(actorName, "ADMIN", "LINK_PARENT", "PARENTS", linkId, "Linked parent $parentName to ${student.fullName}")
    }

    // --- STAFF & TEACHERS ---

    fun observeAllStaff(uid: String): Flow<List<ErpStaff>> =
        db.collection("erp_staff")
            .snapshots()
            .map { snap ->
                snap.toObjects(ErpStaff::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.fullName.lowercase() }
            }
            .logAndRethrow(OperationType.LIST, "erp_staff", uid)

    suspend fun saveStaff(existingId: String?, staff: ErpStaff, actorName: String): Result<Unit> =
        runUnit(OperationType.WRITE, "erp_staff") {
            require(staff.fullName.trim().length >= 2) { "Staff full name is required." }
            val ref = if (existingId.isNullOrBlank()) db.collection("erp_staff").document()
            else db.collection("erp_staff").document(existingId)
            val code = staff.staffCode.ifBlank { "MA-T-${(100..999).random()}" }
            val isCreate = existingId.isNullOrBlank() || !ref.get().await().exists()
            val payload = hashMapOf<String, Any>(
                "staffCode" to code,
                "userId" to staff.userId.trim().take(128),
                "fullName" to staff.fullName.trim().take(120),
                "roleTitle" to staff.roleTitle.trim().ifBlank { "Teacher" }.take(60),
                "qualification" to staff.qualification.trim().take(140),
                "contact" to staff.contact.trim().take(40),
                "email" to staff.email.trim().take(160),
                "address" to staff.address.trim().take(300),
                "subjects" to staff.subjects.map { it.trim() }.filter { it.isNotEmpty() }.take(20),
                "assignedClassNames" to staff.assignedClassNames.take(20),
                "assignedBatchIds" to staff.assignedBatchIds.take(20),
                "joiningDate" to staff.joiningDate.ifBlank { ErpFormatters.formatDisplayDate() }.take(30),
                "monthlySalary" to staff.monthlySalary.coerceAtLeast(0L),
                "employmentStatus" to staff.employmentStatus.ifBlank { "ACTIVE" }.take(30),
                "responsibilities" to staff.responsibilities.trim().take(400),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isCreate) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
                appendAuditLog(actorName, "ADMIN", "CREATE_STAFF", "STAFF", ref.id, "Added ${staff.fullName} ($code)")
            } else {
                ref.update(payload).await()
                appendAuditLog(actorName, "ADMIN", "UPDATE_STAFF", "STAFF", ref.id, "Updated ${staff.fullName}")
            }
        }

    fun observeStaffAttendance(uid: String): Flow<List<ErpStaffAttendance>> =
        db.collection("erp_staff_attendance")
            .snapshots()
            .map { snap ->
                snap.toObjects(ErpStaffAttendance::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.dateKey }
            }
            .logAndRethrow(OperationType.LIST, "erp_staff_attendance", uid)

    suspend fun markStaffAttendance(
        staff: ErpStaff,
        status: AttendanceStatus,
        notes: String,
        dateKey: String = ErpFormatters.formatDateKey(),
        displayDate: String = ErpFormatters.formatDisplayDate()
    ): Result<Unit> = runUnit(OperationType.WRITE, "erp_staff_attendance") {
        val docId = "${staff.id}_$dateKey"
        val ref = db.collection("erp_staff_attendance").document(docId)
        val exists = ref.get().await().exists()
        val data = hashMapOf<String, Any>(
            "staffId" to staff.id,
            "staffName" to staff.fullName,
            "dateKey" to dateKey,
            "displayDate" to displayDate,
            "status" to status.name,
            "notes" to notes.trim().take(300),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!exists) {
            data["createdAt"] = FieldValue.serverTimestamp()
            ref.set(data).await()
        } else {
            ref.update(data).await()
        }
    }

    // --- BATCHES & TIMETABLES ---

    fun observeAllBatches(uid: String): Flow<List<ErpBatch>> =
        db.collection("erp_batches")
            .snapshots()
            .map { snap ->
                snap.toObjects(ErpBatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.batchName.lowercase() }
            }
            .logAndRethrow(OperationType.LIST, "erp_batches", uid)

    suspend fun saveBatch(existingId: String?, batch: ErpBatch, actorName: String): Result<Unit> =
        runUnit(OperationType.WRITE, "erp_batches") {
            require(batch.batchName.trim().length >= 2) { "Batch name is required." }
            val ref = if (existingId.isNullOrBlank()) db.collection("erp_batches").document()
            else db.collection("erp_batches").document(existingId)
            val code = batch.batchCode.ifBlank { "BAT-${(100..999).random()}" }
            val isCreate = existingId.isNullOrBlank() || !ref.get().await().exists()
            val payload = hashMapOf<String, Any>(
                "batchCode" to code,
                "batchName" to batch.batchName.trim().take(120),
                "className" to batch.className.trim().take(80),
                "teacherId" to batch.teacherId.trim().take(128),
                "teacherName" to batch.teacherName.trim().take(120),
                "extraTeacherIds" to batch.extraTeacherIds.take(10),
                "subjects" to batch.subjects.map { it.trim() }.filter { it.isNotEmpty() }.take(30),
                "weeklyDays" to batch.weeklyDays.take(7),
                "startTime" to batch.startTime.trim().take(10),
                "endTime" to batch.endTime.trim().take(10),
                "room" to batch.room.trim().ifBlank { "Room 1" }.take(60),
                "monthlyFeeDefault" to batch.monthlyFeeDefault.coerceAtLeast(0L),
                "status" to batch.status.ifBlank { "ACTIVE" }.take(30),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isCreate) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
                appendAuditLog(actorName, "ADMIN", "CREATE_BATCH", "BATCHES", ref.id, "Created batch ${batch.batchName}")
            } else {
                ref.update(payload).await()
                appendAuditLog(actorName, "ADMIN", "UPDATE_BATCH", "BATCHES", ref.id, "Updated batch ${batch.batchName}")
            }
        }

    fun observeTimetable(uid: String): Flow<List<ErpTimetableSlot>> =
        db.collection("erp_timetables")
            .snapshots()
            .map { snap ->
                snap.toObjects(ErpTimetableSlot::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareBy({ ErpFormatters.DAYS_OF_WEEK.indexOf(it.dayOfWeek) }, { it.startMinutes }))
            }
            .logAndRethrow(OperationType.LIST, "erp_timetables", uid)

    suspend fun saveTimetableSlot(
        slot: ErpTimetableSlot,
        existingSlots: List<ErpTimetableSlot>,
        actorName: String
    ): Result<Unit> = runUnit(OperationType.WRITE, "erp_timetables") {
        val startMin = ErpFormatters.parseTimeToMinutes(slot.startTime)
            ?: throw IllegalArgumentException("Use HH:MM format (e.g. 15:00) for start time.")
        val endMin = ErpFormatters.parseTimeToMinutes(slot.endTime)
            ?: throw IllegalArgumentException("Use HH:MM format (e.g. 16:30) for end time.")
        val conflict = ErpFormatters.findTimetableConflict(
            existingSlots = existingSlots,
            dayOfWeek = slot.dayOfWeek,
            startMinutes = startMin,
            endMinutes = endMin,
            batchId = slot.batchId,
            teacherId = slot.teacherId,
            room = slot.room,
            excludeSlotId = slot.id.takeIf { it.isNotBlank() }
        )
        if (conflict != null) throw IllegalStateException(conflict)

        val ref = if (slot.id.isBlank()) db.collection("erp_timetables").document()
        else db.collection("erp_timetables").document(slot.id)
        val isCreate = slot.id.isBlank() || !ref.get().await().exists()
        val data = hashMapOf<String, Any>(
            "batchId" to slot.batchId,
            "batchName" to slot.batchName,
            "className" to slot.className,
            "subject" to slot.subject.trim().take(80),
            "teacherId" to slot.teacherId,
            "teacherName" to slot.teacherName,
            "dayOfWeek" to slot.dayOfWeek,
            "startTime" to slot.startTime.trim(),
            "endTime" to slot.endTime.trim(),
            "startMinutes" to startMin,
            "endMinutes" to endMin,
            "room" to slot.room.trim().ifBlank { "Room 1" },
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (isCreate) {
            data["createdAt"] = FieldValue.serverTimestamp()
            ref.set(data).await()
            appendAuditLog(actorName, "ADMIN", "ADD_TIMETABLE", "TIMETABLE", ref.id, "${slot.batchName} ${slot.subject} ${slot.dayOfWeek} ${slot.startTime}-${slot.endTime}")
        } else {
            ref.update(data).await()
        }
    }

    suspend fun deleteTimetableSlot(id: String): Result<Unit> =
        runUnit(OperationType.DELETE, "erp_timetables/$id") {
            db.collection("erp_timetables").document(id).delete().await()
        }

    // --- STUDENT ATTENDANCE ---

    fun observeAllAttendance(uid: String): Flow<List<ErpAttendanceRecord>> =
        db.collection("erp_attendance")
            .snapshots()
            .map { snap ->
                snap.toObjects(ErpAttendanceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.dateKey }
            }
            .logAndRethrow(OperationType.LIST, "erp_attendance", uid)

    fun observeTeacherAttendance(teacherUid: String): Flow<List<ErpAttendanceRecord>> =
        db.collection("erp_attendance")
            .whereEqualTo("teacherId", teacherUid)
            .snapshots()
            .map { snap ->
                snap.toObjects(ErpAttendanceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.dateKey }
            }
            .logAndRethrow(OperationType.LIST, "erp_attendance", teacherUid)

    fun observeStudentAttendance(studentUid: String): Flow<List<ErpAttendanceRecord>> =
        db.collection("erp_attendance")
            .whereEqualTo("studentUserId", studentUid)
            .snapshots()
            .map { snap ->
                snap.toObjects(ErpAttendanceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.dateKey }
            }
            .logAndRethrow(OperationType.LIST, "erp_attendance", studentUid)

    fun observeParentAttendance(parentUid: String): Flow<List<ErpAttendanceRecord>> =
        db.collection("erp_attendance")
            .whereArrayContains("parentUserIds", parentUid)
            .snapshots()
            .map { snap ->
                snap.toObjects(ErpAttendanceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.dateKey }
            }
            .logAndRethrow(OperationType.LIST, "erp_attendance", parentUid)

    suspend fun markStudentAttendance(
        student: ErpStudent,
        batch: ErpBatch,
        status: AttendanceStatus,
        reason: String,
        dateKey: String,
        displayDate: String,
        actorName: String,
        actorRole: String
    ): Result<Unit> = runUnit(OperationType.WRITE, "erp_attendance") { uid ->
        val safeDocId = "${batch.id}_${dateKey}_${student.id}".replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val ref = db.collection("erp_attendance").document(safeDocId)
        val snap = ref.get().await()
        val prevHistory = if (snap.exists()) {
            (snap.get("editHistory") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        } else emptyList()
        val prevStatus = if (snap.exists()) snap.getString("status") else null
        val newHistory = if (prevStatus != null && prevStatus != status.name) {
            (prevHistory + "${ErpFormatters.formatDisplayDate()}: $prevStatus→${status.name} by $actorName (${reason.ifBlank { "Correction" }})").takeLast(20)
        } else prevHistory

        val teacherOwner = batch.teacherId.ifBlank { uid }
        val payload = hashMapOf<String, Any>(
            "batchId" to batch.id,
            "batchName" to batch.batchName,
            "className" to batch.className,
            "studentId" to student.id,
            "studentName" to student.fullName,
            "studentUserId" to student.userId,
            "parentUserIds" to student.parentUserIds,
            "teacherId" to teacherOwner,
            "dateKey" to dateKey,
            "displayDate" to displayDate,
            "status" to status.name,
            "reason" to reason.trim().take(240),
            "markedByName" to actorName.ifBlank { "Staff" },
            "editHistory" to newHistory,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!snap.exists()) {
            payload["createdAt"] = FieldValue.serverTimestamp()
            ref.set(payload).await()
        } else {
            ref.update(payload).await()
            if (prevStatus != status.name) {
                appendAuditLog(actorName, actorRole, "EDIT_ATTENDANCE", "ATTENDANCE", safeDocId, "${student.fullName} $displayDate: $prevStatus→${status.name}")
            }
        }
    }

    suspend fun markAllBatchPresent(
        batch: ErpBatch,
        students: List<ErpStudent>,
        dateKey: String,
        displayDate: String,
        actorName: String,
        actorRole: String
    ): Result<Unit> = runUnit(OperationType.WRITE, "erp_attendance") {
        students.filter { it.parsedStatus == StudentStatus.ACTIVE }.forEach { st ->
            markStudentAttendance(st, batch, AttendanceStatus.PRESENT, "", dateKey, displayDate, actorName, actorRole).getOrThrow()
        }
    }

    // --- AUDIT LOGS ---

    fun observeAuditLogs(adminUid: String): Flow<List<ErpAuditLog>> =
        db.collection("erp_audit_logs")
            .snapshots()
            .map { snap ->
                snap.toObjects(ErpAuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                    .take(150)
            }
            .logAndRethrow(OperationType.LIST, "erp_audit_logs", adminUid)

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

    companion object {
        fun newReceiptNo(prefix: String = "MA-RCP"): String =
            "$prefix-${UUID.randomUUID().toString().replace("-", "").take(6).uppercase()}"
    }
}
