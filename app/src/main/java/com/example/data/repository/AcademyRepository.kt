package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firestore.OperationType
import com.example.data.firestore.handleFirestoreError
import com.example.data.model.AcademyCatalog
import com.example.data.model.Admission
import com.example.data.model.AdmissionStatus
import com.example.data.model.Announcement
import com.example.data.model.AppNotification
import com.example.data.model.Course
import com.example.data.model.CourseEnrollment
import com.example.data.model.Inquiry
import com.example.data.model.NotificationCategory
import com.example.data.model.TeacherCourse
import com.example.data.model.TeacherRecord
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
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

class AcademyRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before continuing.")

    private fun isCurrentBootstrapAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        val email = user.email?.lowercase() ?: return false
        return user.isEmailVerified && email in AcademyCatalog.BOOTSTRAP_ADMIN_EMAILS
    }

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

    // --- PROFILES & ROLES ---

    suspend fun ensureUserProfile(): Result<UserProfile> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val user = auth.currentUser!!
        val docRef = db.collection("profiles").document(uid)
        return try {
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (existing != null) {
                    if (isCurrentBootstrapAdmin() && existing.parsedRole != UserRole.ADMIN) {
                        docRef.update(
                            mapOf(
                                "role" to UserRole.ADMIN.name,
                                "active" to true,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                        return Result.success(existing.copy(role = UserRole.ADMIN.name, active = true))
                    }
                    return Result.success(existing)
                }
            }
            val adminExists = isCurrentBootstrapAdmin() || try {
                db.collection("admins").document(uid).get().await().exists()
            } catch (_: Exception) {
                false
            }
            val teacherExists = !adminExists && try {
                db.collection("teachers").document(uid).get().await().exists()
            } catch (_: Exception) {
                false
            }
            val parentExists = !adminExists && !teacherExists && try {
                db.collection("parents").document(uid).get().await().exists()
            } catch (_: Exception) {
                false
            }
            val assignedRole = when {
                adminExists -> UserRole.ADMIN.name
                teacherExists -> UserRole.TEACHER.name
                parentExists -> UserRole.PARENT.name
                else -> UserRole.STUDENT.name
            }
            val safePhoto = user.photoUrl?.toString()?.takeIf {
                it.startsWith("http://") || it.startsWith("https://")
            }
            val payload = mapOf(
                "userId" to uid,
                "displayName" to (user.displayName?.takeIf { it.isNotBlank() }
                    ?: user.email?.substringBefore("@") ?: "Learner").take(120),
                "email" to (user.email ?: "user@example.com").take(200),
                "role" to assignedRole,
                "active" to true,
                "photoUrl" to safePhoto,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()
            val created = docRef.get().await()
                .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: UserProfile(
                    id = uid,
                    userId = uid,
                    displayName = payload["displayName"] as String,
                    email = payload["email"] as String,
                    role = assignedRole,
                    active = true
                )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeProfile(uid: String): Flow<UserProfile?> =
        db.collection("profiles").document(uid)
            .snapshots()
            .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logAndRethrow(OperationType.GET, "profiles/$uid", uid)

    fun observeAllProfiles(adminUid: String): Flow<List<UserProfile>> =
        db.collection("profiles")
            .snapshots()
            .map { snap ->
                snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "profiles", adminUid)

    fun observeAllTeachers(adminUid: String): Flow<List<TeacherRecord>> =
        db.collection("teachers")
            .snapshots()
            .map { snap ->
                snap.toObjects(TeacherRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.displayName.lowercase() }
            }
            .logAndRethrow(OperationType.LIST, "teachers", adminUid)

    suspend fun updateOwnProfile(
        displayName: String,
        phone: String,
        educationLevel: String,
        guardianContact: String,
        address: String
    ): Result<Unit> = runMutation(OperationType.UPDATE, "profiles") { uid ->
        require(displayName.trim().isNotEmpty()) { "Display name is required." }
        db.collection("profiles").document(uid).update(
            mapOf(
                "displayName" to displayName.trim().take(120),
                "phone" to phone.trim().take(40),
                "educationLevel" to educationLevel.trim().take(100),
                "guardianContact" to guardianContact.trim().take(40),
                "address" to address.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun adminUpdateUserProfile(
        targetUserId: String,
        displayName: String,
        email: String,
        role: UserRole,
        active: Boolean
    ): Result<Unit> = runMutation(OperationType.UPDATE, "profiles/$targetUserId") { adminUid ->
        db.collection("profiles").document(targetUserId).update(
            mapOf(
                "displayName" to displayName.trim().take(120),
                "email" to email.trim().take(200),
                "role" to role.name,
                "active" to active,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        when (role) {
            UserRole.TEACHER -> {
                db.collection("teachers").document(targetUserId).set(
                    mapOf(
                        "userId" to targetUserId,
                        "email" to email.trim().take(200),
                        "displayName" to displayName.trim().take(120),
                        "assignedBy" to adminUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            UserRole.ADMIN -> {
                db.collection("admins").document(targetUserId).set(
                    mapOf(
                        "userId" to targetUserId,
                        "email" to email.trim().take(200),
                        "assignedBy" to adminUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            UserRole.PARENT -> {
                db.collection("parents").document(targetUserId).set(
                    mapOf(
                        "userId" to targetUserId,
                        "email" to email.trim().take(200),
                        "displayName" to displayName.trim().take(120),
                        "assignedBy" to adminUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                db.collection("teachers").document(targetUserId).delete().await()
            }
            UserRole.STUDENT -> {
                // Keep revocations explicit by deleting role markers when demoting to student
                db.collection("teachers").document(targetUserId).delete().await()
                db.collection("parents").document(targetUserId).delete().await()
            }
        }
    }

    // --- COURSES ---

    fun observePublishedCourses(uid: String): Flow<List<Course>> =
        db.collection("courses")
            .whereEqualTo("published", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(Course::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.code }
            }
            .logAndRethrow(OperationType.LIST, "courses", uid)

    fun observeTeacherCoursesList(teacherId: String): Flow<List<Course>> =
        db.collection("courses")
            .whereEqualTo("teacherId", teacherId)
            .snapshots()
            .map { snap ->
                snap.toObjects(Course::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.code }
            }
            .logAndRethrow(OperationType.LIST, "courses", teacherId)

    fun observeAllCourses(adminUid: String): Flow<List<Course>> =
        db.collection("courses")
            .snapshots()
            .map { snap ->
                snap.toObjects(Course::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.code }
            }
            .logAndRethrow(OperationType.LIST, "courses", adminUid)

    suspend fun saveCourse(
        courseId: String?,
        title: String,
        code: String,
        category: String,
        summary: String,
        description: String,
        topics: List<String>,
        level: String,
        durationLabel: String,
        published: Boolean,
        teacherId: String,
        teacherName: String
    ): Result<String> {
        var path = "courses"
        return try {
            val uid = requireUserId()
            val cleanTopics = topics.map { it.trim() }.filter { it.isNotEmpty() }.take(25)
            val targetRef = if (courseId.isNullOrBlank()) {
                db.collection("courses").document()
            } else {
                db.collection("courses").document(courseId)
            }
            path = targetRef.path
            val existing = if (!courseId.isNullOrBlank()) targetRef.get().await().exists() else false
            if (!existing) {
                targetRef.set(
                    mapOf(
                        "title" to title.trim().take(140),
                        "code" to code.trim().take(30),
                        "category" to category.trim().take(60),
                        "summary" to summary.trim().take(400),
                        "description" to description.trim().take(2500),
                        "topics" to cleanTopics,
                        "level" to level.trim().take(60),
                        "durationLabel" to durationLabel.trim().take(60),
                        "published" to published,
                        "teacherId" to teacherId.trim().take(128),
                        "teacherName" to teacherName.trim().take(120),
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                targetRef.update(
                    mapOf(
                        "title" to title.trim().take(140),
                        "code" to code.trim().take(30),
                        "category" to category.trim().take(60),
                        "summary" to summary.trim().take(400),
                        "description" to description.trim().take(2500),
                        "topics" to cleanTopics,
                        "level" to level.trim().take(60),
                        "durationLabel" to durationLabel.trim().take(60),
                        "published" to published,
                        "teacherId" to teacherId.trim().take(128),
                        "teacherName" to teacherName.trim().take(120),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            if (teacherId.isNotBlank()) {
                db.collection("teacher_courses").document("${teacherId}_${targetRef.id}").set(
                    mapOf(
                        "teacherId" to teacherId.trim(),
                        "teacherName" to teacherName.trim().ifBlank { "Assigned Educator" },
                        "courseId" to targetRef.id,
                        "courseTitle" to title.trim().take(140),
                        "assignedBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(targetRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCourse(courseId: String): Result<Unit> =
        runMutation(OperationType.DELETE, "courses/$courseId") {
            db.collection("courses").document(courseId).delete().await()
        }

    suspend fun initializeOfficialCourses(): Result<Unit> =
        runMutation(OperationType.WRITE, "courses") { uid ->
            for (seed in AcademyCatalog.CORE_COURSES) {
                val ref = db.collection("courses").document(seed.id)
                if (!ref.get().await().exists()) {
                    ref.set(
                        mapOf(
                            "title" to seed.title,
                            "code" to seed.code,
                            "category" to seed.category,
                            "summary" to seed.summary,
                            "description" to seed.description,
                            "topics" to seed.topics,
                            "level" to seed.level,
                            "durationLabel" to seed.durationLabel,
                            "published" to true,
                            "teacherId" to "",
                            "teacherName" to "To Be Assigned",
                            "createdBy" to uid,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
        }

    // --- ENROLLMENTS ---

    fun observeStudentEnrollments(studentId: String): Flow<List<CourseEnrollment>> =
        db.collection("course_enrollments")
            .whereEqualTo("studentId", studentId)
            .snapshots()
            .map { snap ->
                snap.toObjects(CourseEnrollment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "course_enrollments", studentId)

    fun observeTeacherEnrollments(teacherId: String): Flow<List<CourseEnrollment>> =
        db.collection("course_enrollments")
            .whereEqualTo("teacherId", teacherId)
            .snapshots()
            .map { snap ->
                snap.toObjects(CourseEnrollment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.studentName.lowercase() }
            }
            .logAndRethrow(OperationType.LIST, "course_enrollments", teacherId)

    fun observeAllEnrollments(adminUid: String): Flow<List<CourseEnrollment>> =
        db.collection("course_enrollments")
            .snapshots()
            .map { snap ->
                snap.toObjects(CourseEnrollment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "course_enrollments", adminUid)

    suspend fun enrollStudent(
        student: UserProfile,
        course: Course
    ): Result<Unit> = runMutation(OperationType.CREATE, "course_enrollments") {
        val docId = "${student.userId}_${course.id}"
        db.collection("course_enrollments").document(docId).set(
            mapOf(
                "studentId" to student.userId,
                "studentName" to student.displayName.ifBlank { "Student" }.take(120),
                "studentEmail" to student.email.ifBlank { "student@example.com" }.take(200),
                "courseId" to course.id,
                "courseTitle" to course.title.take(140),
                "teacherId" to course.teacherId,
                "status" to "ACTIVE",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        sendNotification(
            recipientId = student.userId,
            title = "Enrolled in ${course.title}",
            message = "You now have full access to lessons, materials, assignments, and quizzes.",
            category = NotificationCategory.ANNOUNCEMENT
        )
    }

    fun observeTeacherCourseLinks(teacherId: String): Flow<List<TeacherCourse>> =
        db.collection("teacher_courses")
            .whereEqualTo("teacherId", teacherId)
            .snapshots()
            .map { snap ->
                snap.toObjects(TeacherCourse::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .logAndRethrow(OperationType.LIST, "teacher_courses", teacherId)

    // --- ADMISSIONS ---

    fun observeOwnAdmissions(uid: String): Flow<List<Admission>> =
        db.collection("admissions")
            .whereEqualTo("applicantUserId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(Admission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "admissions", uid)

    fun observeAllAdmissions(adminUid: String): Flow<List<Admission>> =
        db.collection("admissions")
            .snapshots()
            .map { snap ->
                snap.toObjects(Admission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "admissions", adminUid)

    suspend fun submitAdmission(
        studentFullName: String,
        fatherName: String,
        dateOfBirth: String,
        gender: String,
        contactNumber: String,
        guardianContact: String,
        educationLevel: String,
        selectedCourseId: String,
        selectedCourseTitle: String,
        previousEducation: String,
        address: String
    ): Result<String> {
        var path = "admissions"
        return try {
            val uid = requireUserId()
            val refNumber = "MA-2026-" + UUID.randomUUID().toString().replace("-", "").take(6).uppercase()
            val docRef = db.collection("admissions").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "referenceNumber" to refNumber,
                    "applicantUserId" to uid,
                    "studentFullName" to studentFullName.trim().take(120),
                    "fatherName" to fatherName.trim().take(120),
                    "dateOfBirth" to dateOfBirth.trim().take(30),
                    "gender" to gender.trim().take(30),
                    "contactNumber" to contactNumber.trim().take(30),
                    "guardianContact" to guardianContact.trim().take(30),
                    "educationLevel" to educationLevel.trim().take(100),
                    "selectedCourseId" to selectedCourseId.trim().take(128),
                    "selectedCourseTitle" to selectedCourseTitle.trim().take(140),
                    "previousEducation" to previousEducation.trim().take(400),
                    "address" to address.trim().take(400),
                    "status" to AdmissionStatus.PENDING.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(refNumber)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAdmissionStatus(
        admission: Admission,
        newStatus: AdmissionStatus,
        adminNotes: String
    ): Result<Unit> = runMutation(OperationType.UPDATE, "admissions/${admission.id}") {
        db.collection("admissions").document(admission.id).update(
            mapOf(
                "status" to newStatus.name,
                "adminNotes" to adminNotes.trim().take(1000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        sendNotification(
            recipientId = admission.applicantUserId,
            title = "Admission ${newStatus.name.lowercase().replaceFirstChar { it.uppercase() }}",
            message = "Application ${admission.referenceNumber} for ${admission.selectedCourseTitle} is now ${newStatus.name}. ${adminNotes.trim()}",
            category = NotificationCategory.ADMISSION
        )
    }

    // --- ANNOUNCEMENTS, NOTIFICATIONS & INQUIRIES ---

    fun observePublishedAnnouncements(uid: String): Flow<List<Announcement>> =
        db.collection("announcements")
            .whereEqualTo("published", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "announcements", uid)

    fun observeAllAnnouncements(adminUid: String): Flow<List<Announcement>> =
        db.collection("announcements")
            .snapshots()
            .map { snap ->
                snap.toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "announcements", adminUid)

    suspend fun createAnnouncement(
        title: String,
        body: String,
        audience: String,
        authorName: String
    ): Result<Unit> = runMutation(OperationType.CREATE, "announcements") { uid ->
        db.collection("announcements").document().set(
            mapOf(
                "title" to title.trim().take(160),
                "body" to body.trim().take(3000),
                "audience" to audience,
                "authorId" to uid,
                "authorName" to authorName.ifBlank { "Administration" }.take(120),
                "published" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun deleteAnnouncement(id: String): Result<Unit> =
        runMutation(OperationType.DELETE, "announcements/$id") {
            db.collection("announcements").document(id).delete().await()
        }

    fun observeNotifications(uid: String): Flow<List<AppNotification>> =
        db.collection("notifications")
            .whereEqualTo("recipientId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "notifications", uid)

    suspend fun markNotificationRead(notificationId: String): Result<Unit> =
        runMutation(OperationType.UPDATE, "notifications/$notificationId") {
            db.collection("notifications").document(notificationId).update(
                mapOf(
                    "read" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun sendNotification(
        recipientId: String,
        title: String,
        message: String,
        category: NotificationCategory
    ): Result<Unit> = runMutation(OperationType.CREATE, "notifications") {
        db.collection("notifications").document().set(
            mapOf(
                "recipientId" to recipientId,
                "title" to title.trim().take(160),
                "message" to message.trim().take(1000),
                "category" to category.name,
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    fun observeOwnInquiries(uid: String): Flow<List<Inquiry>> =
        db.collection("inquiries")
            .whereEqualTo("senderUserId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(Inquiry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "inquiries", uid)

    fun observeAllInquiries(adminUid: String): Flow<List<Inquiry>> =
        db.collection("inquiries")
            .snapshots()
            .map { snap ->
                snap.toObjects(Inquiry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "inquiries", adminUid)

    suspend fun submitInquiry(
        name: String,
        email: String,
        phone: String,
        subject: String,
        message: String
    ): Result<Unit> = runMutation(OperationType.CREATE, "inquiries") { uid ->
        db.collection("inquiries").document().set(
            mapOf(
                "senderUserId" to uid,
                "name" to name.trim().take(120),
                "email" to email.trim().take(200),
                "phone" to phone.trim().take(40),
                "subject" to subject.trim().take(160),
                "message" to message.trim().take(2000),
                "status" to "NEW",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun markInquiryReviewed(inquiryId: String): Result<Unit> =
        runMutation(OperationType.UPDATE, "inquiries/$inquiryId") {
            db.collection("inquiries").document(inquiryId).update(
                mapOf(
                    "status" to "REVIEWED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    private suspend fun runMutation(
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
}
