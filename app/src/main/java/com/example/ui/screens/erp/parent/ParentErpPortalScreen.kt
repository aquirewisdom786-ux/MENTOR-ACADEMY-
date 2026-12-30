package com.example.ui.screens.erp.parent

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Grade
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Announcement
import com.example.data.model.InvoiceStatus
import com.example.data.model.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.MentorAcademyCrest
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldLight
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.StatusApproved
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusRejected
import com.example.ui.theme.TealPrimary
import com.example.util.ErpExportHelper
import com.example.util.ErpFormatters
import com.example.viewmodel.ErpViewModel

enum class ParentTab(val label: String) {
    OVERVIEW("Overview"),
    ATTENDANCE("Attendance"),
    RESULTS("Results & Growth"),
    FEES("Fees & Dues"),
    MESSAGES("Messages"),
    NOTICES("Notices")
}

@Composable
fun ParentErpPortalScreen(
    profile: UserProfile,
    erpVm: ErpViewModel,
    announcements: List<Announcement>
) {
    val context = LocalContext.current
    var tab by remember { mutableStateOf(ParentTab.OVERVIEW) }
    var showMsgDialog by remember { mutableStateOf(false) }

    val children by erpVm.students.collectAsStateWithLifecycle()
    val attendance by erpVm.attendance.collectAsStateWithLifecycle()
    val marks by erpVm.examMarks.collectAsStateWithLifecycle()
    val progress by erpVm.studentProgress.collectAsStateWithLifecycle()
    val invoices by erpVm.invoices.collectAsStateWithLifecycle()
    val payments by erpVm.payments.collectAsStateWithLifecycle()
    val messages by erpVm.parentMessages.collectAsStateWithLifecycle()
    val settings by erpVm.settings.collectAsStateWithLifecycle()

    var selectedChildId by remember(children) { mutableStateOf(children.firstOrNull()?.id) }
    val selectedChild = children.firstOrNull { it.id == selectedChildId } ?: children.firstOrNull()

    val childAttendance = attendance.filter { selectedChild == null || it.studentId == selectedChild.id }
    val childMarks = marks.filter { selectedChild == null || it.studentId == selectedChild.id }
    val childProgress = progress.filter { selectedChild == null || it.studentId == selectedChild.id }
    val childInvoices = invoices.filter { selectedChild == null || it.studentId == selectedChild.id }
    val childPayments = payments.filter { selectedChild == null || it.studentId == selectedChild.id }

    val attPct = ErpFormatters.calculateAttendancePercentage(childAttendance)
    val outstanding = childInvoices.sumOf { it.balanceDue }
    val avgPct = if (childMarks.isEmpty()) 0 else childMarks.map { it.percentage }.average().toInt()

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = NavyPrimary), shape = RoundedCornerShape(18.dp)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    MentorAcademyCrest(size = 52.dp, onDarkSurface = true)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("PARENT PORTAL • FAMILY ISOLATED", style = MaterialTheme.typography.labelSmall, color = GoldLight)
                        Text(profile.displayName, style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Text("${children.size} linked child(ren) • Strictly private", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f))
                    }
                }
            }
        }

        if (children.size > 1) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(children) { child ->
                        FilterChip(
                            selected = selectedChild?.id == child.id,
                            onClick = { selectedChildId = child.id },
                            label = { Text("${child.fullName} (${child.className})") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NavyPrimary, selectedLabelColor = Color.White)
                        )
                    }
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ParentTab.entries) { item ->
                    FilterChip(
                        selected = tab == item, onClick = { tab = item }, label = { Text(item.label) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = TealPrimary, selectedLabelColor = Color.White)
                    )
                }
            }
        }

        item {
            if (selectedChild == null) {
                EmptyStateCard(
                    title = "No Linked Children Yet",
                    description = "For family privacy, only Mentor Academy Administration can link your parent account to your child(ren)'s profiles."
                )
            } else {
                when (tab) {
                    ParentTab.OVERVIEW -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SectionHeader(eyebrow = selectedChild.studentCode, title = "${selectedChild.fullName} (${selectedChild.className})")
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                KpiMetricCard("Attendance", "$attPct%", Icons.Rounded.EventAvailable, Modifier.weight(1f), TealPrimary)
                                KpiMetricCard("Exam Avg", "$avgPct%", Icons.Rounded.Grade, Modifier.weight(1f), NavyPrimary)
                            }
                            KpiMetricCard("Outstanding Fee Dues", ErpFormatters.formatPkr(outstanding), Icons.Rounded.AccountBalanceWallet, Modifier.fillMaxWidth(), if (outstanding > 0L) StatusRejected else StatusApproved)
                            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                                Column(Modifier.padding(12.dp)) {
                                    Text("Batch: ${selectedChild.batchName.ifBlank { "Unassigned" }}", fontWeight = FontWeight.Bold)
                                    Text("Subjects: ${selectedChild.enrolledSubjects.joinToString().ifBlank { "—" }}", style = MaterialTheme.typography.bodySmall)
                                    Text("Net Monthly Fee: ${ErpFormatters.formatPkr(selectedChild.netMonthlyFee)}", style = MaterialTheme.typography.bodySmall, color = TealPrimary)
                                }
                            }
                        }
                    }
                    ParentTab.ATTENDANCE -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionHeader(eyebrow = "Attendance Rate: $attPct%", title = "${selectedChild.fullName}'s Attendance")
                            if (childAttendance.isEmpty()) EmptyStateCard("No Attendance Recorded", "Daily updates will appear here.")
                            childAttendance.forEach { rec ->
                                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                                    Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column { Text(rec.displayDate, fontWeight = FontWeight.Bold); if (rec.reason.isNotBlank()) Text(rec.reason, style = MaterialTheme.typography.bodySmall) }
                                        StatusPill(rec.parsedStatus.label, TealPrimary)
                                    }
                                }
                            }
                        }
                    }
                    ParentTab.RESULTS -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SectionHeader(eyebrow = "Academic Standing", title = "Results & 10-Skill Growth")
                            if (childMarks.isNotEmpty()) {
                                Button(onClick = { ErpExportHelper.shareResultCardPdf(context, selectedChild.fullName, selectedChild.studentCode, childMarks, settings) }, colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)) {
                                    Icon(Icons.Rounded.PictureAsPdf, null); Spacer(Modifier.width(4.dp)); Text("Download Result Card PDF")
                                }
                            }
                            childMarks.forEach { m ->
                                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                                    Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column { Text("${m.examTitle} (${m.subject})", fontWeight = FontWeight.Bold); Text("${m.obtainedMarks}/${m.totalMarks} • ${m.percentage}%", style = MaterialTheme.typography.bodySmall) }
                                        StatusPill("Grade ${m.grade}", TealPrimary)
                                    }
                                }
                            }
                            childProgress.firstOrNull()?.let { latest ->
                                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("Latest Mentor Evaluation (${latest.recordedDate})", fontWeight = FontWeight.Bold, color = NavyPrimary)
                                        latest.skillScores.forEach { (skill, score) ->
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text(skill, style = MaterialTheme.typography.bodySmall)
                                                Text("$score/5", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = TealPrimary)
                                            }
                                            LinearProgressIndicator(progress = { (score / 5f).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(5.dp), color = TealPrimary)
                                        }
                                        if (latest.goals.isNotBlank()) Text("Focus Goal: ${latest.goals}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                    ParentTab.FEES -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SectionHeader(eyebrow = "PKR Statement", title = "Fee Statements & Receipts")
                            if (childInvoices.isEmpty()) EmptyStateCard("No Invoices Issued", "Monthly statements will appear here.")
                            childInvoices.forEach { inv ->
                                val c = if (inv.parsedStatus == InvoiceStatus.PAID) StatusApproved else if (inv.parsedStatus == InvoiceStatus.PARTIAL) GoldDark else StatusRejected
                                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                                    Column(Modifier.padding(12.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(ErpFormatters.formatBillingMonthLabel(inv.billingMonth), fontWeight = FontWeight.Bold)
                                            StatusPill(inv.parsedStatus.label, c)
                                        }
                                        Text("Total: ${ErpFormatters.formatPkr(inv.totalPayable)}  |  Paid: ${ErpFormatters.formatPkr(inv.paidAmount)}  |  Due: ${ErpFormatters.formatPkr(inv.balanceDue)}", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                            childPayments.forEach { pay ->
                                val inv = childInvoices.firstOrNull { it.id == pay.invoiceId }
                                OutlinedButton(onClick = { ErpExportHelper.shareFeeReceiptPdf(context, pay, inv, settings) }, modifier = Modifier.fillMaxWidth()) {
                                    Icon(Icons.Rounded.PictureAsPdf, null); Spacer(Modifier.width(4.dp)); Text("Receipt ${pay.receiptNumber} (${ErpFormatters.formatPkr(pay.amount)})")
                                }
                            }
                        }
                    }
                    ParentTab.MESSAGES -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SectionHeader(eyebrow = "Private Channel", title = "Message Academy Staff")
                            Button(onClick = { showMsgDialog = true }, colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)) {
                                Icon(Icons.AutoMirrored.Rounded.Send, null); Spacer(Modifier.width(4.dp)); Text("New Private Message")
                            }
                            if (messages.isEmpty()) EmptyStateCard("No Messages", "Send a private question or concern to academy administration.")
                            messages.forEach { msg ->
                                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                                    Column(Modifier.padding(12.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(msg.subject, fontWeight = FontWeight.Bold)
                                            StatusPill(msg.status, if (msg.status == "REPLIED") StatusApproved else StatusPending)
                                        }
                                        Text(msg.message, style = MaterialTheme.typography.bodySmall)
                                        if (msg.replyText.isNotBlank()) Text("Staff Reply (${msg.repliedByName}): ${msg.replyText}", style = MaterialTheme.typography.bodySmall, color = TealPrimary)
                                    }
                                }
                            }
                        }
                    }
                    ParentTab.NOTICES -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionHeader(eyebrow = "Updates", title = "Academy Announcements")
                            if (announcements.isEmpty()) EmptyStateCard("No Announcements", "Academy notices will appear here.")
                            announcements.forEach { a ->
                                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                                    Column(Modifier.padding(12.dp)) {
                                        Text(a.title, fontWeight = FontWeight.Bold)
                                        Text(a.body, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showMsgDialog && selectedChild != null) {
        var subject by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showMsgDialog = false },
            title = { Text("Message About ${selectedChild.fullName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(subject, { subject = it }, label = { Text("Subject *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(body, { body = it }, label = { Text("Message *") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                    Text("Strictly private — never visible to other parents.", style = MaterialTheme.typography.labelSmall, color = TealPrimary)
                }
            },
            confirmButton = {
                Button(onClick = {
                    erpVm.sendParentMessage(profile.displayName, selectedChild, "ADMIN", "", subject, body)
                    showMsgDialog = false
                }) { Text("Send") }
            },
            dismissButton = { TextButton(onClick = { showMsgDialog = false }) { Text("Cancel") } }
        )
    }
}
