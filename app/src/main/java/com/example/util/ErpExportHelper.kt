package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.model.ErpExamMark
import com.example.data.model.ErpFeeInvoice
import com.example.data.model.ErpPayment
import com.example.data.model.ErpSettings
import com.example.data.model.ErpStudent
import java.io.File
import java.io.FileOutputStream

object ErpExportHelper {

    private fun exportDir(context: Context): File {
        val dir = File(context.cacheDir, "exports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, file.nameWithoutExtension)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    fun shareCsvReport(
        context: Context,
        fileBaseName: String,
        headers: List<String>,
        rows: List<List<String>>
    ) {
        val safeName = fileBaseName.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val file = File(exportDir(context), "${safeName}.csv")
        val sb = StringBuilder()
        sb.append(headers.joinToString(",") { ErpFormatters.csvEscape(it) }).append("\n")
        rows.forEach { row ->
            sb.append(row.joinToString(",") { ErpFormatters.csvEscape(it) }).append("\n")
        }
        file.writeText(sb.toString(), Charsets.UTF_8)
        shareFile(context, file, "text/csv", "Export Excel-Compatible CSV")
    }

    fun shareBrandedPdf(
        context: Context,
        fileBaseName: String,
        documentTitle: String,
        subtitle: String,
        sections: List<Pair<String, List<String>>>,
        settings: ErpSettings = ErpSettings()
    ) {
        val safeName = fileBaseName.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val file = File(exportDir(context), "${safeName}.pdf")
        val doc = PdfDocument()
        val pageWidth = 595 // A4 pt
        val pageHeight = 842
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas

        val navy = Color.rgb(20, 43, 74)
        val teal = Color.rgb(14, 124, 123)
        val gold = Color.rgb(214, 166, 58)
        val ink = Color.rgb(16, 32, 51)
        val muted = Color.rgb(90, 104, 122)

        val headerBg = Paint().apply { color = navy }
        val accentPaint = Paint().apply { color = gold }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val mottoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(234, 200, 107)
            textSize = 9.5f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = teal
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val docTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navy
            textSize = 15f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            textSize = 10.5f
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            textSize = 9f
        }
        val linePaint = Paint().apply {
            color = Color.rgb(221, 227, 236)
            strokeWidth = 1f
        }

        fun drawHeader(c: Canvas) {
            c.drawRect(0f, 0f, pageWidth.toFloat(), 96f, headerBg)
            c.drawRect(0f, 96f, pageWidth.toFloat(), 100f, accentPaint)
            try {
                val logoRaw = BitmapFactory.decodeResource(context.resources, R.drawable.mentor_academy_logo)
                if (logoRaw != null) {
                    val logoBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(241, 240, 238) }
                    c.drawCircle(52f, 48f, 30f, logoBg)
                    val dest = Rect(26, 22, 78, 74)
                    val scaled: Bitmap = logoRaw
                    c.drawBitmap(scaled, null, dest, Paint(Paint.FILTER_BITMAP_FLAG))
                }
            } catch (_: Exception) {
                // Keep header clean even if bitmap decode fails in tests
            }
            c.drawText(settings.academyName, 96f, 42f, titlePaint)
            c.drawText(settings.motto, 96f, 60f, mottoPaint)
            c.drawText("${settings.address}  |  ${settings.contactPhone}", 96f, 77f, mottoPaint)
        }

        fun drawFooter(c: Canvas, pNo: Int) {
            c.drawLine(36f, pageHeight - 40f, (pageWidth - 36).toFloat(), pageHeight - 40f, linePaint)
            c.drawText(
                "Generated on ${ErpFormatters.formatDisplayDate()} (PKT)  •  ${settings.academyName} ERP",
                36f,
                pageHeight - 24f,
                mutedPaint
            )
            c.drawText("Page $pNo", pageWidth - 76f, pageHeight - 24f, mutedPaint)
        }

        drawHeader(canvas)
        var y = 128f
        canvas.drawText(documentTitle, 36f, y, docTitlePaint)
        y += 18f
        canvas.drawText(subtitle, 36f, y, mutedPaint)
        y += 14f
        canvas.drawLine(36f, y, (pageWidth - 36).toFloat(), y, linePaint)
        y += 22f

        for ((heading, lines) in sections) {
            if (y > pageHeight - 90f) {
                drawFooter(canvas, pageNum)
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                drawHeader(canvas)
                y = 126f
            }
            canvas.drawText(heading.uppercase(), 36f, y, sectionPaint)
            y += 16f
            for (line in lines) {
                if (y > pageHeight - 64f) {
                    drawFooter(canvas, pageNum)
                    doc.finishPage(page)
                    pageNum++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                    canvas = page.canvas
                    drawHeader(canvas)
                    y = 126f
                }
                canvas.drawText(line.take(92), 42f, y, bodyPaint)
                y += 16f
            }
            y += 12f
        }

        drawFooter(canvas, pageNum)
        doc.finishPage(page)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        shareFile(context, file, "application/pdf", "Share / Print PDF")
    }

    fun shareFeeReceiptPdf(
        context: Context,
        payment: ErpPayment,
        invoice: ErpFeeInvoice?,
        settings: ErpSettings
    ) {
        val sections = listOf(
            "Receipt Details" to listOf(
                "Receipt No: ${payment.receiptNumber}",
                "Payment Date: ${payment.paymentDate}",
                "Billing Month: ${ErpFormatters.formatBillingMonthLabel(payment.billingMonth)}",
                "Payment Method: ${payment.parsedMethod.label} (Manual Recorded Entry)",
                "Reference Note: ${payment.referenceNote.ifBlank { "—" }}"
            ),
            "Student Information" to listOf(
                "Student Name: ${payment.studentName}",
                "Student ID: ${invoice?.studentCode ?: payment.studentId}",
                "Class / Batch: ${invoice?.className ?: "—"}"
            ),
            "Payment Summary (PKR)" to listOf(
                "Amount Paid Now: ${ErpFormatters.formatPkr(payment.amount)}",
                "Invoice Total: ${ErpFormatters.formatPkr(invoice?.totalPayable ?: payment.amount)}",
                "Total Paid to Date: ${ErpFormatters.formatPkr(invoice?.paidAmount ?: payment.amount)}",
                "Remaining Balance: ${ErpFormatters.formatPkr(invoice?.balanceDue ?: 0L)}",
                "Status: ${invoice?.parsedStatus?.label ?: "Paid"}"
            ),
            "Verification" to listOf(
                "Recorded By: ${payment.recordedByName.ifBlank { "Administration" }}",
                "Note: Computer-generated academy receipt. No signature required."
            )
        )
        shareBrandedPdf(
            context = context,
            fileBaseName = "Receipt_${payment.receiptNumber}",
            documentTitle = "OFFICIAL FEE PAYMENT RECEIPT",
            subtitle = "Receipt #${payment.receiptNumber}  •  Currency: PKR",
            sections = sections,
            settings = settings
        )
    }

    fun shareAdmissionFormPdf(
        context: Context,
        student: ErpStudent,
        settings: ErpSettings
    ) {
        val sections = listOf(
            "Student Profile" to listOf(
                "Student ID: ${student.studentCode}",
                "Full Name: ${student.fullName}",
                "Father's Name: ${student.fatherName}",
                "Date of Birth: ${student.dateOfBirth}  |  Gender: ${student.gender}",
                "Admission Date: ${student.admissionDate}  |  Status: ${student.parsedStatus.label}"
            ),
            "Academic Assignment" to listOf(
                "Class / Level: ${student.className}",
                "Assigned Batch: ${student.batchName.ifBlank { "Unassigned" }}",
                "Subjects: ${student.enrolledSubjects.joinToString(", ").ifBlank { "—" }}",
                "Previous School: ${student.previousSchool.ifBlank { "—" }}"
            ),
            "Guardian & Contact" to listOf(
                "Guardian Name: ${student.guardianName}",
                "Parent Contact: ${student.parentContact}",
                "Emergency Contact: ${student.emergencyContact.ifBlank { "—" }}",
                "Address: ${student.address}"
            ),
            "Fee Agreement (PKR)" to listOf(
                "Standard Monthly Fee: ${ErpFormatters.formatPkr(student.monthlyFee)}",
                "Scholarship / Discount: ${ErpFormatters.formatPkr(student.scholarshipDiscount)}",
                "Net Monthly Payable: ${ErpFormatters.formatPkr(student.netMonthlyFee)}",
                "Remarks: ${student.remarks.ifBlank { "—" }}"
            )
        )
        shareBrandedPdf(
            context = context,
            fileBaseName = "Admission_${student.studentCode}",
            documentTitle = "STUDENT ADMISSION FORM",
            subtitle = "Session ${settings.academicSession}  •  ID: ${student.studentCode}",
            sections = sections,
            settings = settings
        )
    }

    fun shareResultCardPdf(
        context: Context,
        studentName: String,
        studentCode: String,
        marks: List<ErpExamMark>,
        settings: ErpSettings
    ) {
        val totalObt = marks.sumOf { it.obtainedMarks }
        val totalMax = marks.sumOf { it.totalMarks }
        val overallPct = ErpFormatters.calculatePercentage(totalObt, totalMax)
        val overallGrade = ErpFormatters.calculateGrade(overallPct, settings)
        val subjectLines = marks.map {
            "${it.examTitle} (${it.subject}): ${it.obtainedMarks}/${it.totalMarks}  (${it.percentage}%)  Grade: ${it.grade}"
        }.ifEmpty { listOf("No examination marks recorded yet.") }
        val sections = listOf(
            "Student Details" to listOf(
                "Student Name: $studentName",
                "Student ID: $studentCode",
                "Academic Session: ${settings.academicSession}"
            ),
            "Subject-Wise Results" to subjectLines,
            "Overall Standing" to listOf(
                "Total Marks: $totalObt / $totalMax",
                "Overall Percentage: $overallPct%",
                "Overall Grade: $overallGrade"
            )
        )
        shareBrandedPdf(
            context = context,
            fileBaseName = "ResultCard_${studentCode.ifBlank { studentName }}",
            documentTitle = "STUDENT RESULT CARD",
            subtitle = "Session ${settings.academicSession}  •  Issued ${ErpFormatters.formatDisplayDate()}",
            sections = sections,
            settings = settings
        )
    }
}
