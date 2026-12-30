package com.example

import com.example.data.model.AttendanceStatus
import com.example.data.model.ErpAttendanceRecord
import com.example.data.model.ErpSettings
import com.example.data.model.ErpStudent
import com.example.data.model.ErpTimetableSlot
import com.example.util.ErpFormatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ErpCoreLogicTest {

    @Test
    fun formatPkr_handlesPositiveNegativeAndZero() {
        assertEquals("Rs. 0", ErpFormatters.formatPkr(0L))
        assertEquals("Rs. 12,500", ErpFormatters.formatPkr(12500L))
        assertEquals("-Rs. 3,200", ErpFormatters.formatPkr(-3200L))
    }

    @Test
    fun displayDateToDateKey_convertsPakistanFormat() {
        assertEquals("2026-12-27", ErpFormatters.displayDateToDateKey("27-12-2026"))
    }

    @Test
    fun gradingAndPercentage_calculateAccurately() {
        val settings = ErpSettings()
        assertEquals(85L, ErpFormatters.calculatePercentage(85L, 100L))
        assertEquals(0L, ErpFormatters.calculatePercentage(10L, 0L))
        assertEquals("A+", ErpFormatters.calculateGrade(92L, settings))
        assertEquals("A", ErpFormatters.calculateGrade(85L, settings))
        assertEquals("B", ErpFormatters.calculateGrade(74L, settings))
        assertEquals("F", ErpFormatters.calculateGrade(35L, settings))
    }

    @Test
    fun attendanceAndRepeatedAbsenceDetection_workCorrectly() {
        val records = listOf(
            ErpAttendanceRecord(studentId = "s1", status = AttendanceStatus.PRESENT.name),
            ErpAttendanceRecord(studentId = "s1", status = AttendanceStatus.LATE.name),
            ErpAttendanceRecord(studentId = "s1", status = AttendanceStatus.ABSENT.name),
            ErpAttendanceRecord(studentId = "s1", status = AttendanceStatus.ABSENT.name),
            ErpAttendanceRecord(studentId = "s1", status = AttendanceStatus.ABSENT.name)
        )
        assertEquals(40, ErpFormatters.calculateAttendancePercentage(records))
        val repeated = ErpFormatters.detectRepeatedAbsences(records, threshold = 3)
        assertEquals(3, repeated["s1"])
    }

    @Test
    fun timetableOverlap_detectsBatchTeacherAndRoomConflicts() {
        val existing = listOf(
            ErpTimetableSlot(
                id = "slot1",
                batchId = "b1",
                batchName = "Class 9",
                subject = "Math",
                teacherId = "t1",
                teacherName = "Sir Ali",
                dayOfWeek = "Monday",
                startTime = "15:00",
                endTime = "16:30",
                startMinutes = 900L,
                endMinutes = 990L,
                room = "Room 1"
            )
        )
        assertNotNull(ErpFormatters.findTimetableConflict(existing, "Monday", 930L, 1020L, "b1", "t2", "Room 2"))
        assertNotNull(ErpFormatters.findTimetableConflict(existing, "Monday", 930L, 1020L, "b2", "t1", "Room 2"))
        assertNotNull(ErpFormatters.findTimetableConflict(existing, "Monday", 930L, 1020L, "b2", "t2", "Room 1"))
        assertNull(ErpFormatters.findTimetableConflict(existing, "Monday", 990L, 1050L, "b1", "t1", "Room 1"))
        assertNull(ErpFormatters.findTimetableConflict(existing, "Tuesday", 930L, 1020L, "b1", "t1", "Room 1"))
    }

    @Test
    fun netOperatingBalance_andStudentNetFee_calculateCorrectly() {
        val student = ErpStudent(monthlyFee = 5000L, scholarshipDiscount = 1500L)
        assertEquals(3500L, student.netMonthlyFee)
        assertEquals(42000L, ErpFormatters.calculateNetOperatingBalance(75000L, 33000L))
        assertTrue(ErpFormatters.calculateNetOperatingBalance(10000L, 15000L) < 0L)
    }
}
