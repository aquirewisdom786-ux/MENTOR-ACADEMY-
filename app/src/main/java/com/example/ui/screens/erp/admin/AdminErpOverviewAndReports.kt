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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import com.example.data.model.Admission
import com.example.data.model.AdmissionStatus
import com.example.data.model.AttendanceStatus
import com.example.data.model.ErpAttendanceRecord
import com.example.data.model.ErpAuditLog
import com.example.data.model.ErpBatch
import com.example.data.model.ErpExam
import com.example.data.model.ErpExamMark
import com.example.data.model.ErpExpense
import com.example.data.model.ErpFeeInvoice
import com.example.data.model.ErpInventoryItem
import com.example.data.model.ErpParentMessage
import com.example.data.model.ErpPayment
import com.example.data.model.ErpSettings
import com.example.data.model.ErpStaff
import com.example.data.model.ErpStaffAttendance
import com.example.data.model.ErpStudent
import com.example.data.model.ErpStudentProgress
import com.example.data.model.ParentRecord
import com.example.data.model.StudentParentLink
import com.example.data.model.StudentStatus
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.ui.components.BarChartCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.IncomeExpenseChartCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TrendLineChartCard
import com.example.ui.theme.GoldDark
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.StatusApproved
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusRejected
import com.example.ui.theme.TealPrimary
import com.example.util.ErpExportHelper
import com.example.util.ErpFormatters

@Composable
fun AdminOverviewSection(
    students: List<ErpStudent>,
    staff: List<ErpStaff>,
    batches: List<ErpBatch>,
    attendance: List<ErpAttendanceRecord>,
    invoices: List<ErpFeeInvoice>,
    payments: List<ErpPayment>,
    expenses: List<ErpExpense>,
    exams: List<ErpExam>,
    admissions: List<Admission>,
    parentMessages: List<ErpParentMessage>,
    inventory: List<ErpInventoryItem>,
    auditLogs: List<ErpAuditLog>
) {
    val todayKey = remember { ErpFormatters.formatDateKey() }
    val monthKey = remember { ErpFormatters.formatBillingMonth() }

    val activeStudents = students.count { it.parsedStatus == StudentStatus.ACTIVE }
    val newAdmissions = admissions.count { it.parsedStatus == AdmissionStatus.PENDING }
    val todayRecords = attendance.filter { it.dateKey == todayKey }
    val todayPct = ErpFormatters.calculateAttendancePercentage(todayRecords)
    val absentToday = todayRecords.count { it.parsedStatus == AttendanceStatus.ABSENT }

    val monthIncome = payments.filter { it.billingMonth == monthKey }.sumOf { it.amount }
    val totalIncome = if (monthIncome > 0L) monthIncome else payments.sumOf { it.amount }
    val outstanding = invoices.sumOf { it.balanceDue }
    val monthExpenses = expenses.filter { it.billingMonth == monthKey }.sumOf { it.amount }
    val totalExpenses = if (monthExpenses > 0L) monthExpenses else expenses.sumOf { it.amount }
    val netIncome = ErpFormatters.calculateNetOperatingBalance(totalIncome, totalExpenses)

    val upcomingExams = exams.count { it.examDateKey >= todayKey }
    val openMessages = parentMessages.count { it.status == "OPEN" }
    val lowStock = inventory.count { it.isLowStock }
    val pendingTasks = newAdmissions + openMessages + lowStock

    val classDist = students
        .filter { it.parsedStatus == StudentStatus.ACTIVE }
        .groupingBy { it.className.ifBlank { "General" } }
        .eachCount()
        .entries.sortedByDescending { it.value }.take(6)
        .map { it.key to it.value.toFloat() }

    val attendanceTrend = attendance
        .groupBy { it.dateKey }
        .entries.sortedBy { it.key }
        .takeLast(6)
        .map { (_, recs) ->
            (recs.firstOrNull()?.displayDate?.take(5) ?: "") to ErpFormatters.calculateAttendancePercentage(recs).toFloat()
        }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(
            eyebrow = "Live Analytics • PKR • PKT",
            title = "ERP Command Center",
            subtitle = "All metrics calculated live from Cloud Firestore records."
        )

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KpiMetricCard("Total Students", students.size.toString(), Icons.Rounded.School, Modifier.weight(1f), NavyPrimary)
            KpiMetricCard("Active", activeStudents.toString(), Icons.Rounded.Groups, Modifier.weight(1f), TealPrimary)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KpiMetricCard("New Admissions", newAdmissions.toString(), Icons.Rounded.PendingActions, Modifier.weight(1f), GoldDark)
            KpiMetricCard("Teachers / Staff", staff.size.toString(), Icons.Rounded.Groups, Modifier.weight(1f), NavyPrimary)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KpiMetricCard("Batches", batches.size.toString(), Icons.Rounded.Assessment, Modifier.weight(1f), TealPrimary)
            KpiMetricCard("Today Attendance", "$todayPct% ($absentToday abs)", Icons.Rounded.EventAvailable, Modifier.weight(1f), if (absentToday > 0) StatusPending else StatusApproved)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KpiMetricCard("Collected", ErpFormatters.formatPkr(totalIncome), Icons.Rounded.AccountBalanceWallet, Modifier.weight(1f), StatusApproved)
            KpiMetricCard("Outstanding", ErpFormatters.formatPkr(outstanding), Icons.Rounded.Warning, Modifier.weight(1f), StatusPending)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KpiMetricCard("Expenses", ErpFormatters.formatPkr(totalExpenses), Icons.Rounded.ReceiptLong, Modifier.weight(1f), StatusRejected)
            KpiMetricCard("Net Balance", ErpFormatters.formatPkr(netIncome), Icons.Rounded.TrendingUp, Modifier.weight(1f), if (netIncome >= 0) TealPrimary else StatusRejected)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KpiMetricCard("Upcoming Exams", upcomingExams.toString(), Icons.Rounded.Assessment, Modifier.weight(1f), NavyPrimary)
            KpiMetricCard("Pending Tasks", pendingTasks.toString(), Icons.Rounded.PendingActions, Modifier.weight(1f), GoldDark)
        }

        IncomeExpenseChartCard(
            income = totalIncome,
            expense = totalExpenses,
            outstanding = outstanding,
            incomeLabel = ErpFormatters.formatPkr(totalIncome),
            expenseLabel = ErpFormatters.formatPkr(totalExpenses),
            outstandingLabel = ErpFormatters.formatPkr(outstanding)
        )

        BarChartCard(
            title = "Class-Wise Student Distribution",
            subtitle = "Active enrolled learners by class or program",
            entries = classDist,
            barColor = TealPrimary
        )

        TrendLineChartCard(
            title = "Attendance Trend",
            subtitle = "Daily academy attendance percentage (recent days)",
            points = attendanceTrend,
            lineColor = NavyPrimary
        )

        SectionHeader(eyebrow = "Finance", title = "Recent Fee Transactions")
        if (payments.isEmpty()) {
            EmptyStateCard("No Payments Yet", "Record manual Cash, Bank, Easypaisa, or JazzCash payments under Fees.")
        } else {
            payments.take(5).forEach { pay ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(pay.studentName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("${pay.receiptNumber} • ${pay.parsedMethod.label} • ${pay.paymentDate}", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(ErpFormatters.formatPkr(pay.amount), fontWeight = FontWeight.Bold, color = StatusApproved)
                    }
                }
            }
        }

        SectionHeader(eyebrow = "Audit Trail", title = "Recent Activities")
        if (auditLogs.isEmpty()) {
            EmptyStateCard("No Activity Logged", "Administrative actions will appear here automatically.")
        } else {
            auditLogs.take(6).forEach { log ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            StatusPill(log.module, NavyPrimary)
                            Text(log.dateText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(log.summary, style = MaterialTheme.typography.bodySmall)
                        Text("By ${log.actorName} (${log.actorRole})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminReportsSection(
    students: List<ErpStudent>,
    staff: List<ErpStaff>,
    batches: List<ErpBatch>,
    attendance: List<ErpAttendanceRecord>,
    staffAttendance: List<ErpStaffAttendance>,
    invoices: List<ErpFeeInvoice>,
    payments: List<ErpPayment>,
    expenses: List<ErpExpense>,
    marks: List<ErpExamMark>,
    progress: List<ErpStudentProgress>,
    inventory: List<ErpInventoryItem>,
    settings: ErpSettings
) {
    val context = LocalContext.current
    var classFilter by remember { mutableStateOf("") }
    val filteredStudents = students.filter {
        classFilter.isBlank() || it.className.contains(classFilter, ignoreCase = true)
    }

    data class ReportItem(val title: String, val desc: String, val onCsv: () -> Unit, val onPdf: () -> Unit)

    val reports = listOf(
        ReportItem(
            "Student Admission Report", "${filteredStudents.size} students",
            onCsv = {
                ErpExportHelper.shareCsvReport(
                    context, "Student_Admissions",
                    listOf("ID", "Name", "Father", "Class", "Batch", "Phone", "MonthlyFee", "Discount", "Status", "AdmissionDate"),
                    filteredStudents.map { listOf(it.studentCode, it.fullName, it.fatherName, it.className, it.batchName, it.parentContact, it.monthlyFee.toString(), it.scholarshipDiscount.toString(), it.status, it.admissionDate) }
                )
            },
            onPdf = {
                ErpExportHelper.shareBrandedPdf(
                    context, "Student_Admissions", "STUDENT ADMISSION REPORT",
                    "Filtered: ${classFilter.ifBlank { "All Classes" }} • ${filteredStudents.size} records",
                    listOf("Students" to filteredStudents.map { "${it.studentCode} | ${it.fullName} | ${it.className} | ${it.parsedStatus.label}" }), settings
                )
            }
        ),
        ReportItem(
            "Student Attendance Report", "${attendance.size} daily entries",
            onCsv = {
                ErpExportHelper.shareCsvReport(
                    context, "Student_Attendance",
                    listOf("Date", "Student", "Class", "Batch", "Status", "Reason"),
                    attendance.map { listOf(it.displayDate, it.studentName, it.className, it.batchName, it.status, it.reason) }
                )
            },
            onPdf = {
                ErpExportHelper.shareBrandedPdf(
                    context, "Student_Attendance", "STUDENT ATTENDANCE REPORT",
                    "Overall: ${ErpFormatters.calculateAttendancePercentage(attendance)}% • ${attendance.size} entries",
                    listOf("Attendance Log" to attendance.take(60).map { "${it.displayDate} | ${it.studentName} | ${it.batchName} | ${it.status}" }), settings
                )
            }
        ),
        ReportItem(
            "Teacher Attendance Report", "${staffAttendance.size} entries",
            onCsv = {
                ErpExportHelper.shareCsvReport(
                    context, "Teacher_Attendance",
                    listOf("Date", "Staff", "Status", "Notes"),
                    staffAttendance.map { listOf(it.displayDate, it.staffName, it.status, it.notes) }
                )
            },
            onPdf = {
                ErpExportHelper.shareBrandedPdf(
                    context, "Teacher_Attendance", "TEACHER ATTENDANCE REPORT",
                    "${staffAttendance.size} entries",
                    listOf("Entries" to staffAttendance.take(60).map { "${it.displayDate} | ${it.staffName} | ${it.status}" }), settings
                )
            }
        ),
        ReportItem(
            "Fee Collection Report", ErpFormatters.formatPkr(payments.sumOf { it.amount }),
            onCsv = {
                ErpExportHelper.shareCsvReport(
                    context, "Fee_Collection",
                    listOf("ReceiptNo", "Date", "Student", "Month", "AmountPKR", "Method", "Reference"),
                    payments.map { listOf(it.receiptNumber, it.paymentDate, it.studentName, it.billingMonth, it.amount.toString(), it.method, it.referenceNote) }
                )
            },
            onPdf = {
                ErpExportHelper.shareBrandedPdf(
                    context, "Fee_Collection", "FEE COLLECTION REPORT",
                    "Total Collected: ${ErpFormatters.formatPkr(payments.sumOf { it.amount })}",
                    listOf("Payments" to payments.map { "${it.receiptNumber} | ${it.studentName} | ${ErpFormatters.formatPkr(it.amount)} | ${it.parsedMethod.label}" }), settings
                )
            }
        ),
        ReportItem(
            "Outstanding Fee Report", ErpFormatters.formatPkr(invoices.sumOf { it.balanceDue }),
            onCsv = {
                val dues = invoices.filter { it.balanceDue > 0L }
                ErpExportHelper.shareCsvReport(
                    context, "Outstanding_Fees",
                    listOf("InvoiceNo", "Student", "Class", "Month", "Total", "Paid", "Balance", "DueDate", "Status"),
                    dues.map { listOf(it.invoiceNumber, it.studentName, it.className, it.billingMonth, it.totalPayable.toString(), it.paidAmount.toString(), it.balanceDue.toString(), it.dueDate, it.status) }
                )
            },
            onPdf = {
                val dues = invoices.filter { it.balanceDue > 0L }
                ErpExportHelper.shareBrandedPdf(
                    context, "Outstanding_Fees", "OUTSTANDING FEE REPORT",
                    "Pending Dues: ${ErpFormatters.formatPkr(dues.sumOf { it.balanceDue })}",
                    listOf("Unpaid / Partial" to dues.map { "${it.studentName} | ${it.billingMonth} | Due: ${ErpFormatters.formatPkr(it.balanceDue)}" }), settings
                )
            }
        ),
        ReportItem(
            "Income & Expense Report", "${expenses.size} expenses",
            onCsv = {
                ErpExportHelper.shareCsvReport(
                    context, "Income_Expense",
                    listOf("Type", "Date", "Description", "Category/Method", "AmountPKR"),
                    payments.map { listOf("INCOME", it.paymentDate, "${it.studentName} (${it.receiptNumber})", it.method, it.amount.toString()) } +
                        expenses.map { listOf("EXPENSE", it.expenseDate, it.title, it.category, it.amount.toString()) }
                )
            },
            onPdf = {
                val inc = payments.sumOf { it.amount }
                val exp = expenses.sumOf { it.amount }
                ErpExportHelper.shareBrandedPdf(
                    context, "Income_Expense", "INCOME & EXPENSE SUMMARY",
                    "Net Balance: ${ErpFormatters.formatPkr(inc - exp)}",
                    listOf(
                        "Summary" to listOf("Total Income: ${ErpFormatters.formatPkr(inc)}", "Total Expenses: ${ErpFormatters.formatPkr(exp)}", "Net Operating Balance: ${ErpFormatters.formatPkr(inc - exp)}"),
                        "Expenses" to expenses.map { "${it.expenseDate} | ${it.title} (${it.parsedCategory.label}) | ${ErpFormatters.formatPkr(it.amount)}" }
                    ), settings
                )
            }
        ),
        ReportItem(
            "Monthly Financial Summary", ErpFormatters.formatBillingMonthLabel(ErpFormatters.formatBillingMonth()),
            onCsv = {
                val m = ErpFormatters.formatBillingMonth()
                val inc = payments.filter { it.billingMonth == m }.sumOf { it.amount }
                val exp = expenses.filter { it.billingMonth == m }.sumOf { it.amount }
                ErpExportHelper.shareCsvReport(
                    context, "Monthly_Summary_$m",
                    listOf("Month", "TotalIncomePKR", "TotalExpensesPKR", "NetBalancePKR", "OutstandingDuesPKR"),
                    listOf(listOf(m, inc.toString(), exp.toString(), (inc - exp).toString(), invoices.sumOf { it.balanceDue }.toString()))
                )
            },
            onPdf = {
                val m = ErpFormatters.formatBillingMonth()
                val inc = payments.filter { it.billingMonth == m }.sumOf { it.amount }
                val exp = expenses.filter { it.billingMonth == m }.sumOf { it.amount }
                ErpExportHelper.shareBrandedPdf(
                    context, "Monthly_Summary_$m", "MONTHLY FINANCIAL SUMMARY",
                    "Billing Month: ${ErpFormatters.formatBillingMonthLabel(m)}",
                    listOf("Totals (PKR)" to listOf("Collected Income: ${ErpFormatters.formatPkr(inc)}", "Operational Expenses: ${ErpFormatters.formatPkr(exp)}", "Net Operating Balance: ${ErpFormatters.formatPkr(inc - exp)}", "Total Outstanding Dues: ${ErpFormatters.formatPkr(invoices.sumOf { it.balanceDue })}")), settings
                )
            }
        ),
        ReportItem(
            "Examination Results Report", "${marks.size} result entries",
            onCsv = {
                ErpExportHelper.shareCsvReport(
                    context, "Exam_Results",
                    listOf("Exam", "Subject", "Student", "Obtained", "Total", "Percent", "Grade", "Date"),
                    marks.map { listOf(it.examTitle, it.subject, it.studentName, it.obtainedMarks.toString(), it.totalMarks.toString(), "${it.percentage}%", it.grade, it.examDate) }
                )
            },
            onPdf = {
                ErpExportHelper.shareBrandedPdf(
                    context, "Exam_Results", "EXAMINATION RESULTS SHEET",
                    "${marks.size} student mark entries",
                    listOf("Results" to marks.map { "${it.studentName} | ${it.examTitle} (${it.subject}): ${it.obtainedMarks}/${it.totalMarks} (${it.percentage}% ${it.grade})" }), settings
                )
            }
        ),
        ReportItem(
            "Class Performance Report", "Subject averages",
            onCsv = {
                val grouped = marks.groupBy { it.subject }
                ErpExportHelper.shareCsvReport(
                    context, "Class_Performance",
                    listOf("Subject", "Entries", "AveragePercent"),
                    grouped.map { (subj, list) -> listOf(subj, list.size.toString(), "${list.map { it.percentage }.average().toInt()}%") }
                )
            },
            onPdf = {
                val grouped = marks.groupBy { it.subject }
                ErpExportHelper.shareBrandedPdf(
                    context, "Class_Performance", "CLASS PERFORMANCE REPORT",
                    "Average performance by subject",
                    listOf("Subjects" to grouped.map { (subj, list) -> "$subj: Avg ${list.map { it.percentage }.average().toInt()}% across ${list.size} student(s)" }), settings
                )
            }
        ),
        ReportItem(
            "Student Progress Report", "${progress.size} development reviews",
            onCsv = {
                ErpExportHelper.shareCsvReport(
                    context, "Student_Progress",
                    listOf("Date", "Student", "AverageScore/5", "Strengths", "ImprovementAreas", "Goals"),
                    progress.map { listOf(it.recordedDate, it.studentName, String.format("%.1f", it.averageScore), it.strengths, it.improvementAreas, it.goals) }
                )
            },
            onPdf = {
                ErpExportHelper.shareBrandedPdf(
                    context, "Student_Progress", "INDEPENDENT LEARNER PROGRESS REPORT",
                    "10-skill development evaluations",
                    listOf("Evaluations" to progress.map { "${it.recordedDate} | ${it.studentName}: ${String.format("%.1f", it.averageScore)}/5 | Goal: ${it.goals}" }), settings
                )
            }
        ),
        ReportItem(
            "Teacher Workload Report", "${staff.size} staff • ${batches.size} batches",
            onCsv = {
                ErpExportHelper.shareCsvReport(
                    context, "Teacher_Workload",
                    listOf("Code", "Teacher", "Qualification", "AssignedBatches", "SalaryPKR", "Status"),
                    staff.map { t ->
                        val count = batches.count { it.teacherId == t.userId || it.teacherName.equals(t.fullName, ignoreCase = true) }
                        listOf(t.staffCode, t.fullName, t.qualification, count.toString(), t.monthlySalary.toString(), t.employmentStatus)
                    }
                )
            },
            onPdf = {
                ErpExportHelper.shareBrandedPdf(
                    context, "Teacher_Workload", "TEACHER WORKLOAD REPORT",
                    "${staff.size} staff members",
                    listOf("Faculty" to staff.map { t ->
                        val count = batches.count { it.teacherId == t.userId || it.teacherName.equals(t.fullName, ignoreCase = true) }
                        "${t.staffCode} | ${t.fullName} | $count batch(es) | ${t.employmentStatus}"
                    }), settings
                )
            }
        ),
        ReportItem(
            "Inventory & Assets Report", "${inventory.size} items (${inventory.count { it.isLowStock }} low stock)",
            onCsv = {
                ErpExportHelper.shareCsvReport(
                    context, "Inventory_Report",
                    listOf("Item", "Category", "Quantity", "MinThreshold", "CostPKR", "Supplier", "PurchaseDate"),
                    inventory.map { listOf(it.itemName, it.category, it.quantity.toString(), it.lowStockThreshold.toString(), it.purchaseCost.toString(), it.supplier, it.purchaseDate) }
                )
            },
            onPdf = {
                ErpExportHelper.shareBrandedPdf(
                    context, "Inventory_Report", "INVENTORY & ASSETS REPORT",
                    "${inventory.size} tracked assets",
                    listOf("Items" to inventory.map { "${it.itemName} (${it.parsedCategory.label}) | Qty: ${it.quantity}${if (it.isLowStock) " [LOW]" else ""} | ${ErpFormatters.formatPkr(it.purchaseCost)}" }), settings
                )
            }
        )
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(eyebrow = "12 Reports", title = "Reports & Analytics", subtitle = "Export Excel-compatible CSV or branded PDF reports via Android share sheet.")
        OutlinedTextField(
            value = classFilter,
            onValueChange = { classFilter = it },
            label = { Text("Filter Student Reports by Class (optional)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        reports.forEach { report ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text(report.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(report.desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = report.onCsv, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Download, null)
                            Spacer(Modifier.width(4.dp))
                            Text("Excel CSV")
                        }
                        Button(onClick = report.onPdf, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)) {
                            Icon(Icons.Rounded.PictureAsPdf, null)
                            Spacer(Modifier.width(4.dp))
                            Text("PDF")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminUsersAndSettingsSection(
    users: List<UserProfile>,
    students: List<ErpStudent>,
    parents: List<ParentRecord>,
    parentLinks: List<StudentParentLink>,
    settings: ErpSettings,
    auditLogs: List<ErpAuditLog>,
    onUpdateUserRole: (UserProfile, UserRole, Boolean) -> Unit,
    onLinkParent: (String, String, ErpStudent, String) -> Unit,
    onSaveSettings: (ErpSettings) -> Unit
) {
    var name by remember(settings) { mutableStateOf(settings.academyName) }
    var motto by remember(settings) { mutableStateOf(settings.motto) }
    var address by remember(settings) { mutableStateOf(settings.address) }
    var phone by remember(settings) { mutableStateOf(settings.contactPhone) }
    var email by remember(settings) { mutableStateOf(settings.contactEmail) }
    var session by remember(settings) { mutableStateOf(settings.academicSession) }
    var prefix by remember(settings) { mutableStateOf(settings.receiptPrefix) }
    var linkingStudent by remember { mutableStateOf<ErpStudent?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(eyebrow = "Security & Roles", title = "User Accounts & Roles")
        users.forEach { user ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(Modifier.padding(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(user.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(user.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill(user.role, if (user.active) TealPrimary else StatusRejected)
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        UserRole.entries.forEach { role ->
                            FilterChip(
                                selected = user.parsedRole == role,
                                onClick = { onUpdateUserRole(user, role, user.active) },
                                label = { Text(role.name.take(3)) }
                            )
                        }
                    }
                }
            }
        }

        SectionHeader(eyebrow = "Family Isolation", title = "Parent–Child Linking", subtitle = "A parent can link multiple children and never sees another family's data.")
        if (students.isEmpty()) {
            EmptyStateCard("No Students Registered", "Add students first to link parent accounts.")
        } else {
            students.forEach { st ->
                val links = parentLinks.filter { it.studentId == st.id }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${st.fullName} (${st.studentCode})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                if (links.isEmpty()) "No parent account linked" else "Linked: ${links.joinToString { "${it.parentName} (${it.relationship})" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(onClick = { linkingStudent = st }) {
                            Icon(Icons.Rounded.Link, null)
                            Spacer(Modifier.width(4.dp))
                            Text("Link")
                        }
                    }
                }
            }
        }

        SectionHeader(eyebrow = "Configuration", title = "Academy Settings", subtitle = "PKR • Asia/Karachi • DD-MM-YYYY • Language: English (Urdu-ready)")
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Academy Name") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(motto, { motto = it }, label = { Text("Motto") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(address, { address = it }, label = { Text("Campus Address") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(phone, { phone = it }, label = { Text("Contact Phone") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(session, { session = it }, label = { Text("Session") }, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(email, { email = it }, label = { Text("Email") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(prefix, { prefix = it }, label = { Text("Receipt Prefix") }, modifier = Modifier.weight(1f))
                }
                Button(
                    onClick = {
                        onSaveSettings(
                            settings.copy(
                                academyName = name, motto = motto, address = address,
                                contactPhone = phone, contactEmail = email,
                                academicSession = session, receiptPrefix = prefix
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)
                ) { Text("Save Academy Settings") }
            }
        }

        SectionHeader(eyebrow = "Immutable Log", title = "Security & Audit Trail (${auditLogs.size})")
        auditLogs.take(15).forEach { log ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(Modifier.padding(10.dp)) {
                    Text("${log.action} • ${log.module} • ${log.dateText}", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelSmall, color = TealPrimary)
                    Text(log.summary, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }

    linkingStudent?.let { st ->
        val parentUsers = users.filter { it.parsedRole == UserRole.PARENT || parents.any { p -> p.userId == it.userId } }
        var rel by remember { mutableStateOf("Father / Guardian") }
        AlertDialog(
            onDismissRequest = { linkingStudent = null },
            title = { Text("Link Parent to ${st.fullName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(rel, { rel = it }, label = { Text("Relationship") }, modifier = Modifier.fillMaxWidth())
                    if (parentUsers.isEmpty()) {
                        Text("No user currently has the PARENT role. Assign a user to PAR role above first.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        parentUsers.forEach { p ->
                            Button(
                                onClick = {
                                    onLinkParent(p.userId, p.displayName, st, rel)
                                    linkingStudent = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                                shape = RoundedCornerShape(10.dp)
                            ) { Text("${p.displayName} (${p.email})") }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { linkingStudent = null }) { Text("Close") } }
        )
    }
}
