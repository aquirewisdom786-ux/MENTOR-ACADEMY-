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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Reply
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
import com.example.data.model.AttendanceStatus
import com.example.data.model.ErpAttendanceRecord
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
import com.example.data.model.ErpStockMovement
import com.example.data.model.ErpStudent
import com.example.data.model.ExpenseCategory
import com.example.data.model.InventoryCategory
import com.example.data.model.InvoiceStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.ResourceType
import com.example.data.model.StudentStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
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
fun AdminFinanceSection(
    students: List<ErpStudent>,
    staff: List<ErpStaff>,
    invoices: List<ErpFeeInvoice>,
    payments: List<ErpPayment>,
    expenses: List<ErpExpense>,
    salaries: List<ErpSalary>,
    settings: ErpSettings,
    onGenerateBatchInvoices: (List<ErpStudent>, String) -> Unit,
    onRecordPayment: (ErpFeeInvoice, Long, PaymentMethod, String) -> Unit,
    onAdjustFee: (ErpFeeInvoice, Long, String) -> Unit,
    onAddExpense: (String, ExpenseCategory, Long, String, String) -> Unit,
    onRecordSalary: (ErpStaff, String, Long, Long, PaymentMethod) -> Unit
) {
    val context = LocalContext.current
    val currentMonth = remember { ErpFormatters.formatBillingMonth() }
    var monthInput by remember { mutableStateOf(currentMonth) }
    var payingInvoice by remember { mutableStateOf<ErpFeeInvoice?>(null) }
    var adjustingInvoice by remember { mutableStateOf<ErpFeeInvoice?>(null) }
    var showExpenseDialog by remember { mutableStateOf(false) }
    var showSalaryDialog by remember { mutableStateOf(false) }

    val totalIncome = payments.sumOf { it.amount }
    val totalExpenses = expenses.sumOf { it.amount }
    val netBalance = ErpFormatters.calculateNetOperatingBalance(totalIncome, totalExpenses)
    val totalDue = invoices.sumOf { it.balanceDue }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(
            eyebrow = "PKR Accounting • Manual Entry",
            title = "Fees & Financial Ledger",
            subtitle = "Cash, Bank Transfer, Easypaisa, and JazzCash are recorded manually with unique receipts. No live payment gateway is claimed."
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KpiMetricCard("Total Income", ErpFormatters.formatPkr(totalIncome), Icons.Rounded.Payments, Modifier.weight(1f), StatusApproved)
            KpiMetricCard("Expenses", ErpFormatters.formatPkr(totalExpenses), Icons.Rounded.ReceiptLong, Modifier.weight(1f), StatusRejected)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KpiMetricCard("Net Balance", ErpFormatters.formatPkr(netBalance), Icons.Rounded.CheckCircle, Modifier.weight(1f), if (netBalance >= 0) TealPrimary else StatusRejected)
            KpiMetricCard("Pending Dues", ErpFormatters.formatPkr(totalDue), Icons.Rounded.Warning, Modifier.weight(1f), StatusPending)
        }

        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Generate Monthly Fee Invoices", fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(monthInput, { monthInput = it }, label = { Text("Month (YYYY-MM)") }, modifier = Modifier.weight(1f), singleLine = true)
                    Button(
                        onClick = { onGenerateBatchInvoices(students, monthInput.trim()) },
                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)
                    ) { Text("Generate All") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showExpenseDialog = true }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(4.dp)); Text("Expense")
                    }
                    OutlinedButton(onClick = { showSalaryDialog = true }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Payments, null); Spacer(Modifier.width(4.dp)); Text("Pay Salary")
                    }
                }
            }
        }

        SectionHeader(eyebrow = "Invoices (${invoices.size})", title = "Student Fee Invoices")
        if (invoices.isEmpty()) EmptyStateCard("No Invoices Generated", "Click Generate All above to create monthly invoices for active students.")
        invoices.forEach { inv ->
            val color = when (inv.parsedStatus) {
                InvoiceStatus.PAID -> StatusApproved
                InvoiceStatus.PARTIAL -> GoldDark
                else -> StatusRejected
            }
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(Modifier.padding(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text(inv.studentName, fontWeight = FontWeight.Bold)
                            Text("${inv.invoiceNumber} • ${ErpFormatters.formatBillingMonthLabel(inv.billingMonth)} • Due ${inv.dueDate}", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelSmall, color = TealPrimary)
                        }
                        StatusPill(inv.parsedStatus.label, color)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("Total: ${ErpFormatters.formatPkr(inv.totalPayable)}  |  Paid: ${ErpFormatters.formatPkr(inv.paidAmount)}  |  Balance: ${ErpFormatters.formatPkr(inv.balanceDue)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    if (inv.adjustmentReason.isNotBlank()) {
                        Text("Adjustment (${ErpFormatters.formatPkr(inv.adjustmentAmount)}): ${inv.adjustmentReason}", style = MaterialTheme.typography.labelSmall, color = GoldDark)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (inv.balanceDue > 0L) {
                            Button(onClick = { payingInvoice = inv }, colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)) {
                                Text("Collect Fee")
                            }
                        }
                        OutlinedButton(onClick = { adjustingInvoice = inv }) { Text("Adjust") }
                    }
                }
            }
        }

        SectionHeader(eyebrow = "Immutable Audit Trail", title = "Payment Receipts (${payments.size})")
        payments.take(20).forEach { pay ->
            val inv = invoices.firstOrNull { it.id == pay.invoiceId }
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${pay.receiptNumber} • ${pay.studentName}", fontWeight = FontWeight.Bold)
                        Text("${ErpFormatters.formatPkr(pay.amount)} via ${pay.parsedMethod.label} • ${pay.paymentDate}", style = MaterialTheme.typography.bodySmall, color = StatusApproved)
                    }
                    OutlinedButton(onClick = { ErpExportHelper.shareFeeReceiptPdf(context, pay, inv, settings) }) {
                        Icon(Icons.Rounded.PictureAsPdf, null); Spacer(Modifier.width(4.dp)); Text("Receipt")
                    }
                }
            }
        }

        SectionHeader(eyebrow = "Operations", title = "Expenses (${expenses.size}) & Salaries (${salaries.size})")
        expenses.take(15).forEach { ex ->
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text(ex.title, fontWeight = FontWeight.SemiBold)
                        Text("${ex.parsedCategory.label} • ${ex.expenseDate} • ${ex.vendor}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(ErpFormatters.formatPkr(ex.amount), fontWeight = FontWeight.Bold, color = StatusRejected)
                }
            }
        }
    }

    payingInvoice?.let { inv ->
        var amt by remember { mutableStateOf(inv.balanceDue.toString()) }
        var method by remember { mutableStateOf(PaymentMethod.CASH) }
        var ref by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { payingInvoice = null },
            title = { Text("Record Payment: ${inv.studentName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Balance Due: ${ErpFormatters.formatPkr(inv.balanceDue)}", fontWeight = FontWeight.Bold, color = TealPrimary)
                    OutlinedTextField(amt, { amt = it }, label = { Text("Amount (PKR) — Partial or Full") }, modifier = Modifier.fillMaxWidth())
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(PaymentMethod.entries) { m ->
                            FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m.label) })
                        }
                    }
                    OutlinedTextField(ref, { ref = it }, label = { Text("Transaction Ref / Receipt Note") }, modifier = Modifier.fillMaxWidth())
                    Text("Manual transaction recording only (no live gateway connected).", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val v = amt.toLongOrNull() ?: 0L
                    if (v > 0L) onRecordPayment(inv, v, method, ref)
                    payingInvoice = null
                }, colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)) { Text("Save Receipt") }
            },
            dismissButton = { TextButton(onClick = { payingInvoice = null }) { Text("Cancel") } }
        )
    }

    adjustingInvoice?.let { inv ->
        var adj by remember { mutableStateOf("-500") }
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { adjustingInvoice = null },
            title = { Text("Adjust Fee: ${inv.invoiceNumber}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(adj, { adj = it }, label = { Text("Adjustment (+/- PKR)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(reason, { reason = it }, label = { Text("Reason *") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAdjustFee(inv, adj.toLongOrNull() ?: 0L, reason)
                    adjustingInvoice = null
                }) { Text("Apply Adjustment") }
            },
            dismissButton = { TextButton(onClick = { adjustingInvoice = null }) { Text("Cancel") } }
        )
    }

    if (showExpenseDialog) {
        var title by remember { mutableStateOf("") }
        var cat by remember { mutableStateOf(ExpenseCategory.RENT) }
        var amt by remember { mutableStateOf("") }
        var vendor by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showExpenseDialog = false },
            title = { Text("Record Academy Expense") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text("Description *") }, modifier = Modifier.fillMaxWidth())
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(ExpenseCategory.entries) { c -> FilterChip(selected = cat == c, onClick = { cat = c }, label = { Text(c.label) }) }
                    }
                    OutlinedTextField(amt, { amt = it }, label = { Text("Amount (PKR) *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(vendor, { vendor = it }, label = { Text("Vendor / Payee") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    val v = amt.toLongOrNull() ?: 0L
                    if (v > 0L) onAddExpense(title, cat, v, vendor, "")
                    showExpenseDialog = false
                }) { Text("Record Expense") }
            },
            dismissButton = { TextButton(onClick = { showExpenseDialog = false }) { Text("Cancel") } }
        )
    }

    if (showSalaryDialog) {
        var selectedStaff by remember { mutableStateOf(staff.firstOrNull()) }
        var bonus by remember { mutableStateOf("0") }
        var deduction by remember { mutableStateOf("0") }
        var method by remember { mutableStateOf(PaymentMethod.BANK_TRANSFER) }
        AlertDialog(
            onDismissRequest = { showSalaryDialog = false },
            title = { Text("Disburse Teacher Salary") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (staff.isEmpty()) Text("Add teachers/staff first.")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(staff) { s -> FilterChip(selected = selectedStaff?.id == s.id, onClick = { selectedStaff = s }, label = { Text(s.fullName.take(14)) }) }
                    }
                    Text("Base: ${ErpFormatters.formatPkr(selectedStaff?.monthlySalary ?: 0L)}", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(bonus, { bonus = it }, label = { Text("Bonus PKR") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(deduction, { deduction = it }, label = { Text("Deduction") }, modifier = Modifier.weight(1f))
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(PaymentMethod.entries) { m -> FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m.label) }) }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val s = selectedStaff ?: return@Button
                    onRecordSalary(s, monthInput, bonus.toLongOrNull() ?: 0L, deduction.toLongOrNull() ?: 0L, method)
                    showSalaryDialog = false
                }) { Text("Record Salary") }
            },
            dismissButton = { TextButton(onClick = { showSalaryDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AdminOpsSection(
    students: List<ErpStudent>,
    batches: List<ErpBatch>,
    attendance: List<ErpAttendanceRecord>,
    exams: List<ErpExam>,
    marks: List<ErpExamMark>,
    library: List<ErpLibraryResource>,
    parentMessages: List<ErpParentMessage>,
    inventory: List<ErpInventoryItem>,
    stockMovements: List<ErpStockMovement>,
    settings: ErpSettings,
    actorName: String,
    actorRole: String,
    onMarkAttendance: (ErpStudent, ErpBatch, AttendanceStatus, String, String, String) -> Unit,
    onMarkAllPresent: (ErpBatch, List<ErpStudent>, String, String) -> Unit,
    onCreateExam: (ErpExam) -> Unit,
    onSaveMark: (ErpExam, ErpStudent, Long, String) -> Unit,
    onAddLibrary: (ErpLibraryResource) -> Unit,
    onReplyMessage: (String, String) -> Unit,
    onSaveInventory: (ErpInventoryItem) -> Unit,
    onAdjustStock: (ErpInventoryItem, String, Long, String) -> Unit
) {
    val context = LocalContext.current
    var selectedBatch by remember(batches) { mutableStateOf(batches.firstOrNull()) }
    val todayKey = remember { ErpFormatters.formatDateKey() }
    val todayDisplay = remember { ErpFormatters.formatDisplayDate() }
    var showExamDialog by remember { mutableStateOf(false) }
    var marksExam by remember { mutableStateOf<ErpExam?>(null) }
    var showLibDialog by remember { mutableStateOf(false) }
    var replyingMsg by remember { mutableStateOf<ErpParentMessage?>(null) }
    var showInvDialog by remember { mutableStateOf(false) }
    var adjustingItem by remember { mutableStateOf<ErpInventoryItem?>(null) }

    val repeatedAbsences = remember(attendance) { ErpFormatters.detectRepeatedAbsences(attendance, 3) }
    val batchStudents = students.filter { it.batchId == selectedBatch?.id && it.parsedStatus == StudentStatus.ACTIVE }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // ATTENDANCE
        SectionHeader(eyebrow = "Daily Roll • $todayDisplay", title = "Attendance Management")
        if (batches.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(batches) { b -> FilterChip(selected = selectedBatch?.id == b.id, onClick = { selectedBatch = b }, label = { Text(b.batchName) }) }
            }
            val b = selectedBatch
            if (b != null) {
                Button(onClick = { onMarkAllPresent(b, batchStudents, todayKey, todayDisplay) }, colors = ButtonDefaults.buttonColors(containerColor = StatusApproved)) {
                    Icon(Icons.Rounded.DoneAll, null); Spacer(Modifier.width(6.dp)); Text("Mark All Present (${batchStudents.size})")
                }
                if (batchStudents.isEmpty()) EmptyStateCard("No Active Students in Batch", "Assign students to ${b.batchName} first.")
                batchStudents.forEach { st ->
                    val existing = attendance.firstOrNull { it.batchId == b.id && it.dateKey == todayKey && it.studentId == st.id }
                    val absCount = repeatedAbsences[st.id]
                    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                        Column(Modifier.padding(10.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(st.fullName, fontWeight = FontWeight.SemiBold)
                                if (absCount != null) StatusPill("$absCount abs", StatusRejected)
                                else if (existing != null) StatusPill(existing.parsedStatus.label, TealPrimary)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                AttendanceStatus.entries.forEach { status ->
                                    FilterChip(
                                        selected = existing?.parsedStatus == status,
                                        onClick = { onMarkAttendance(st, b, status, if (status == AttendanceStatus.ABSENT) "Absent" else "", todayKey, todayDisplay) },
                                        label = { Text(status.label) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            EmptyStateCard("Create a Batch First", "Go to Staff & Batches to set up classes.")
        }

        // EXAMS
        SectionHeader(eyebrow = "Assessments", title = "Examinations & Result Cards (${exams.size})")
        Button(onClick = { showExamDialog = true }, colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)) {
            Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(4.dp)); Text("Create Exam")
        }
        exams.forEach { ex ->
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(ex.title, fontWeight = FontWeight.Bold)
                        Text("${ex.subject} • ${ex.batchName} • ${ex.examDate} • /${ex.totalMarks}", style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedButton(onClick = { marksExam = ex }) { Text("Marks") }
                }
            }
        }

        // LIBRARY
        SectionHeader(eyebrow = "Digital Resources", title = "Library & Study Materials (${library.size})")
        Button(onClick = { showLibDialog = true }, colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)) {
            Icon(Icons.Rounded.Add, null); Spacer(Modifier.width(4.dp)); Text("Add Resource")
        }
        library.take(10).forEach { r ->
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(Modifier.padding(10.dp)) {
                    Text("${r.title} (${r.parsedType.name})", fontWeight = FontWeight.SemiBold)
                    Text("${r.subject} • ${r.className} • ${r.topic}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // PARENT MESSAGES
        SectionHeader(eyebrow = "Private Family Inbox", title = "Parent Messages (${parentMessages.size})")
        if (parentMessages.isEmpty()) EmptyStateCard("Inbox Clear", "Private parent messages appear here isolated from other families.")
        parentMessages.forEach { msg ->
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(Modifier.padding(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${msg.parentName} (re: ${msg.studentName})", fontWeight = FontWeight.Bold)
                        StatusPill(msg.status, if (msg.status == "REPLIED") StatusApproved else StatusPending)
                    }
                    Text(msg.subject, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                    Text(msg.message, style = MaterialTheme.typography.bodySmall)
                    if (msg.replyText.isNotBlank()) {
                        Text("Reply: ${msg.replyText}", style = MaterialTheme.typography.bodySmall, color = TealPrimary)
                    } else {
                        TextButton(onClick = { replyingMsg = msg }) { Icon(Icons.Rounded.Reply, null); Spacer(Modifier.width(4.dp)); Text("Reply Privately") }
                    }
                }
            }
        }

        // INVENTORY
        SectionHeader(eyebrow = "Assets & Stock", title = "Inventory Management (${inventory.size})")
        Button(onClick = { showInvDialog = true }, colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)) {
            Icon(Icons.Rounded.Inventory2, null); Spacer(Modifier.width(4.dp)); Text("Add Asset / Stock Item")
        }
        inventory.forEach { item ->
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(item.itemName, fontWeight = FontWeight.Bold)
                        Text("${item.parsedCategory.label} • Qty: ${item.quantity} (Min ${item.lowStockThreshold}) • ${ErpFormatters.formatPkr(item.purchaseCost)}", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (item.isLowStock) StatusPill("LOW", StatusRejected)
                        OutlinedButton(onClick = { adjustingItem = item }) { Text("± Stock") }
                    }
                }
            }
        }
        if (stockMovements.isNotEmpty()) {
            Text("Latest Stock Movements: " + stockMovements.take(3).joinToString(" | ") { "${it.itemName} ${it.movementType} ${it.delta}" }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    if (showExamDialog) {
        var title by remember { mutableStateOf("Monthly Assessment") }
        var subj by remember { mutableStateOf("Mathematics") }
        var date by remember { mutableStateOf(todayDisplay) }
        var total by remember { mutableStateOf("100") }
        var batch by remember { mutableStateOf(batches.firstOrNull()) }
        AlertDialog(
            onDismissRequest = { showExamDialog = false },
            title = { Text("Create Examination") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text("Exam Title *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(subj, { subj = it }, label = { Text("Subject *") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(date, { date = it }, label = { Text("DD-MM-YYYY") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(total, { total = it }, label = { Text("Total Marks") }, modifier = Modifier.weight(1f))
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(batches) { b -> FilterChip(selected = batch?.id == b.id, onClick = { batch = b }, label = { Text(b.batchName) }) }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCreateExam(ErpExam(title = title, className = batch?.className ?: "", batchId = batch?.id ?: "", batchName = batch?.batchName ?: "", subject = subj, teacherId = batch?.teacherId ?: "", teacherName = batch?.teacherName ?: actorName, examDate = date, totalMarks = total.toLongOrNull() ?: 100L))
                    showExamDialog = false
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showExamDialog = false }) { Text("Cancel") } }
        )
    }

    marksExam?.let { ex ->
        val candidates = students.filter { ex.batchId.isBlank() || it.batchId == ex.batchId }
        AlertDialog(
            onDismissRequest = { marksExam = null },
            title = { Text("Enter Marks: ${ex.title}") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    candidates.forEach { st ->
                        val prev = marks.firstOrNull { it.examId == ex.id && it.studentId == st.id }
                        var score by remember { mutableStateOf((prev?.obtainedMarks ?: 0L).toString()) }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text(st.fullName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                Text(prev?.let { "${it.percentage}% (${it.grade})" } ?: "Not graded", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedTextField(score, { score = it }, modifier = Modifier.width(74.dp), singleLine = true)
                            Button(onClick = { onSaveMark(ex, st, score.toLongOrNull() ?: 0L, "") }) { Text("Save") }
                        }
                    }
                    candidates.firstOrNull()?.let { st ->
                        val stMarks = marks.filter { it.studentId == st.id }
                        if (stMarks.isNotEmpty()) {
                            OutlinedButton(onClick = { ErpExportHelper.shareResultCardPdf(context, st.fullName, st.studentCode, stMarks, settings) }, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Rounded.PictureAsPdf, null); Spacer(Modifier.width(4.dp)); Text("Sample Result Card PDF")
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { marksExam = null }) { Text("Done") } }
        )
    }

    if (showLibDialog) {
        var title by remember { mutableStateOf("") }
        var type by remember { mutableStateOf(ResourceType.PDF) }
        var subj by remember { mutableStateOf("English") }
        var cls by remember { mutableStateOf("Class 9") }
        var url by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showLibDialog = false },
            title = { Text("Add Digital Library Resource") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text("Title *") }, modifier = Modifier.fillMaxWidth())
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(ResourceType.entries) { t -> FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.name) }) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(subj, { subj = it }, label = { Text("Subject") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(cls, { cls = it }, label = { Text("Class") }, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(url, { url = it }, label = { Text("Resource URL (https://...)") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = { onAddLibrary(ErpLibraryResource(title = title, resourceType = type.name, subject = subj, className = cls, url = url)); showLibDialog = false }) { Text("Publish") }
            },
            dismissButton = { TextButton(onClick = { showLibDialog = false }) { Text("Cancel") } }
        )
    }

    replyingMsg?.let { msg ->
        var reply by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { replyingMsg = null },
            title = { Text("Reply to ${msg.parentName}") },
            text = { OutlinedTextField(reply, { reply = it }, label = { Text("Private Reply") }, modifier = Modifier.fillMaxWidth(), minLines = 3) },
            confirmButton = { Button(onClick = { onReplyMessage(msg.id, reply); replyingMsg = null }) { Text("Send") } },
            dismissButton = { TextButton(onClick = { replyingMsg = null }) { Text("Cancel") } }
        )
    }

    if (showInvDialog) {
        var name by remember { mutableStateOf("") }
        var cat by remember { mutableStateOf(InventoryCategory.STATIONERY) }
        var qty by remember { mutableStateOf("10") }
        var min by remember { mutableStateOf("5") }
        var cost by remember { mutableStateOf("1500") }
        var supplier by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showInvDialog = false },
            title = { Text("Add Inventory Item") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Item Name *") }, modifier = Modifier.fillMaxWidth())
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(InventoryCategory.entries) { c -> FilterChip(selected = cat == c, onClick = { cat = c }, label = { Text(c.label) }) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(qty, { qty = it }, label = { Text("Qty") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(min, { min = it }, label = { Text("Low Alert") }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(cost, { cost = it }, label = { Text("Cost PKR") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(supplier, { supplier = it }, label = { Text("Supplier") }, modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveInventory(ErpInventoryItem(itemName = name, category = cat.name, quantity = qty.toLongOrNull() ?: 0L, lowStockThreshold = min.toLongOrNull() ?: 5L, purchaseCost = cost.toLongOrNull() ?: 0L, supplier = supplier))
                    showInvDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showInvDialog = false }) { Text("Cancel") } }
        )
    }

    adjustingItem?.let { item ->
        var delta by remember { mutableStateOf("1") }
        var reason by remember { mutableStateOf("Restock / Issued") }
        AlertDialog(
            onDismissRequest = { adjustingItem = null },
            title = { Text("Stock Movement: ${item.itemName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Current Stock: ${item.quantity}")
                    OutlinedTextField(delta, { delta = it }, label = { Text("Quantity Change") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(reason, { reason = it }, label = { Text("Reason") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onAdjustStock(item, "IN", delta.toLongOrNull() ?: 1L, reason); adjustingItem = null }, colors = ButtonDefaults.buttonColors(containerColor = StatusApproved)) { Text("+ IN") }
                    Button(onClick = { onAdjustStock(item, "OUT", delta.toLongOrNull() ?: 1L, reason); adjustingItem = null }, colors = ButtonDefaults.buttonColors(containerColor = StatusRejected)) { Text("− OUT") }
                }
            },
            dismissButton = { TextButton(onClick = { adjustingItem = null }) { Text("Cancel") } }
        )
    }
}
