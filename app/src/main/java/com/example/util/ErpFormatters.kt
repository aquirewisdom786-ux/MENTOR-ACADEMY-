package com.example.util

import com.example.data.model.AttendanceStatus
import com.example.data.model.ErpAttendanceRecord
import com.example.data.model.ErpSettings
import com.example.data.model.ErpTimetableSlot
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToLong

object ErpFormatters {
    val KARACHI_TZ: TimeZone = TimeZone.getTimeZone("Asia/Karachi")
    val DAYS_OF_WEEK = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")

    fun formatPkr(amount: Long): String {
        val formatter = NumberFormat.getIntegerInstance(Locale.US)
        val sign = if (amount < 0) "-" else ""
        return "${sign}Rs. ${formatter.format(kotlin.math.abs(amount))}"
    }

    fun formatDisplayDate(date: Date = Date()): String {
        val sdf = SimpleDateFormat("dd-MM-yyyy", Locale.US)
        sdf.timeZone = KARACHI_TZ
        return sdf.format(date)
    }

    fun formatDateKey(date: Date = Date()): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = KARACHI_TZ
        return sdf.format(date)
    }

    fun formatBillingMonth(date: Date = Date()): String {
        val sdf = SimpleDateFormat("yyyy-MM", Locale.US)
        sdf.timeZone = KARACHI_TZ
        return sdf.format(date)
    }

    fun formatBillingMonthLabel(billingMonth: String): String {
        val parts = billingMonth.split("-")
        if (parts.size != 2) return billingMonth
        val year = parts[0]
        val monthIdx = parts[1].toIntOrNull() ?: return billingMonth
        val names = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        val name = names.getOrNull(monthIdx - 1) ?: return billingMonth
        return "$name $year"
    }

    fun defaultDueDate(daysAhead: Int = 10): String {
        val cal = Calendar.getInstance(KARACHI_TZ)
        cal.add(Calendar.DAY_OF_MONTH, daysAhead)
        return formatDisplayDate(cal.time)
    }

    fun todayDayName(): String {
        val sdf = SimpleDateFormat("EEEE", Locale.US)
        sdf.timeZone = KARACHI_TZ
        return sdf.format(Date())
    }

    fun displayDateToDateKey(displayDate: String): String {
        val parts = displayDate.trim().split("-")
        return if (parts.size == 3 && parts[0].length == 2 && parts[2].length == 4) {
            "${parts[2]}-${parts[1]}-${parts[0]}"
        } else {
            formatDateKey()
        }
    }

    fun calculatePercentage(obtained: Long, total: Long): Long {
        if (total <= 0L) return 0L
        return ((obtained.toDouble() / total.toDouble()) * 100.0).roundToLong().coerceIn(0L, 100L)
    }

    fun calculateGrade(percentage: Long, settings: ErpSettings = ErpSettings()): String = when {
        percentage >= settings.gradeAPlus -> "A+"
        percentage >= settings.gradeA -> "A"
        percentage >= settings.gradeB -> "B"
        percentage >= settings.gradeC -> "C"
        percentage >= settings.gradeD -> "D"
        else -> "F"
    }

    fun calculateAttendancePercentage(records: List<ErpAttendanceRecord>): Int {
        if (records.isEmpty()) return 0
        val effectivePresent = records.count {
            it.parsedStatus == AttendanceStatus.PRESENT || it.parsedStatus == AttendanceStatus.LATE
        }
        return ((effectivePresent.toDouble() / records.size.toDouble()) * 100.0).roundToLong().toInt()
    }

    fun detectRepeatedAbsences(
        records: List<ErpAttendanceRecord>,
        threshold: Int = 3
    ): Map<String, Int> {
        return records
            .filter { it.parsedStatus == AttendanceStatus.ABSENT }
            .groupingBy { it.studentId }
            .eachCount()
            .filterValues { it >= threshold }
    }

    fun calculateNetOperatingBalance(totalIncome: Long, totalExpenses: Long): Long =
        totalIncome - totalExpenses

    fun parseTimeToMinutes(hhMm: String): Long? {
        val clean = hhMm.trim()
        val parts = clean.split(":")
        if (parts.size != 2) return null
        val h = parts[0].toLongOrNull() ?: return null
        val m = parts[1].toLongOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60L + m
    }

    /**
     * Prevents accidental overlapping timetable assignments for the same batch,
     * same teacher, or same classroom on the same day of week.
     */
    fun findTimetableConflict(
        existingSlots: List<ErpTimetableSlot>,
        dayOfWeek: String,
        startMinutes: Long,
        endMinutes: Long,
        batchId: String,
        teacherId: String,
        room: String,
        excludeSlotId: String? = null
    ): String? {
        if (endMinutes <= startMinutes) {
            return "End time must be after start time."
        }
        val conflict = existingSlots.firstOrNull { slot ->
            slot.id != excludeSlotId &&
                slot.dayOfWeek.equals(dayOfWeek, ignoreCase = true) &&
                startMinutes < slot.endMinutes &&
                endMinutes > slot.startMinutes &&
                (
                    (batchId.isNotBlank() && slot.batchId == batchId) ||
                    (teacherId.isNotBlank() && slot.teacherId == teacherId) ||
                    (room.isNotBlank() && slot.room.equals(room, ignoreCase = true))
                )
        } ?: return null

        val reason = when {
            batchId.isNotBlank() && conflict.batchId == batchId -> "Batch ${conflict.batchName}"
            teacherId.isNotBlank() && conflict.teacherId == teacherId -> "Teacher ${conflict.teacherName}"
            else -> "Room ${conflict.room}"
        }
        return "Schedule conflict: $reason already has ${conflict.subject} (${conflict.startTime}–${conflict.endTime}) on $dayOfWeek."
    }

    fun csvEscape(raw: String): String {
        val s = raw.replace("\"", "\"\"")
        return if (s.contains(",") || s.contains("\"") || s.contains("\n")) "\"$s\"" else s
    }
}
