package com.example.ui.screens.public

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.Admission
import com.example.data.model.Course
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldDark
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.StatusApproved
import com.example.ui.theme.StatusApprovedBg
import com.example.viewmodel.AdmissionFormDraft
import com.example.viewmodel.ContactFormDraft

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdmissionScreen(
    courses: List<Course>,
    draft: AdmissionFormDraft,
    lastSubmittedRef: String?,
    myAdmissions: List<Admission>,
    isSignedIn: Boolean,
    isBusy: Boolean,
    onDraftChange: ((AdmissionFormDraft) -> AdmissionFormDraft) -> Unit,
    onRequestSignIn: () -> Unit,
    onSubmit: () -> Unit,
    onStartAnother: () -> Unit
) {
    var validationError by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                eyebrow = "Join Mentor Academy",
                title = "Online Admission",
                subtitle = "Submit your application to receive a unique tracking reference number."
            )
        }

        if (lastSubmittedRef != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = StatusApprovedBg),
                    border = BorderStroke(1.dp, StatusApproved.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Submitted", tint = StatusApproved, modifier = Modifier.size(40.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("Application Submitted!", style = MaterialTheme.typography.titleLarge, color = StatusApproved)
                        Spacer(Modifier.height(6.dp))
                        Text("Your unique reference number:", style = MaterialTheme.typography.bodySmall, color = StatusApproved)
                        Spacer(Modifier.height(4.dp))
                        Surface(color = Color.White, shape = RoundedCornerShape(10.dp)) {
                            Text(
                                lastSubmittedRef,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleLarge,
                                color = NavyPrimary,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(onClick = onStartAnother) {
                            Text("Submit Another Application")
                        }
                    }
                }
            }
        } else {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (!isSignedIn) {
                            Surface(
                                color = NavyPrimary.copy(alpha = 0.06f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "You can fill out the form now. Sign in with Google when submitting so your application is linked securely to your account.",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = draft.studentFullName,
                            onValueChange = { v -> onDraftChange { it.copy(studentFullName = v) } },
                            label = { Text("Student Full Name *") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("admission_name_input")
                        )
                        OutlinedTextField(
                            value = draft.fatherName,
                            onValueChange = { v -> onDraftChange { it.copy(fatherName = v) } },
                            label = { Text("Father's Name *") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = draft.dateOfBirth,
                            onValueChange = { v -> onDraftChange { it.copy(dateOfBirth = v) } },
                            label = { Text("Date of Birth (YYYY-MM-DD) *") },
                            placeholder = { Text("e.g. 2009-05-14") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("Gender *", style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Male", "Female", "Other").forEach { g ->
                                FilterChip(
                                    selected = draft.gender == g,
                                    onClick = { onDraftChange { it.copy(gender = g) } },
                                    label = { Text(g) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = draft.contactNumber,
                            onValueChange = { v -> onDraftChange { it.copy(contactNumber = v) } },
                            label = { Text("Student Contact Number *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = draft.guardianContact,
                            onValueChange = { v -> onDraftChange { it.copy(guardianContact = v) } },
                            label = { Text("Parent / Guardian Contact *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = draft.educationLevel,
                            onValueChange = { v -> onDraftChange { it.copy(educationLevel = v) } },
                            label = { Text("Current Class / Educational Level *") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("Selected Course *", style = MaterialTheme.typography.labelMedium)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            courses.forEach { course ->
                                FilterChip(
                                    selected = draft.selectedCourseId == course.id,
                                    onClick = {
                                        onDraftChange {
                                            it.copy(
                                                selectedCourseId = course.id,
                                                selectedCourseTitle = course.title
                                            )
                                        }
                                    },
                                    label = { Text(course.title) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = draft.previousEducation,
                            onValueChange = { v -> onDraftChange { it.copy(previousEducation = v) } },
                            label = { Text("Previous Education *") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = draft.address,
                            onValueChange = { v -> onDraftChange { it.copy(address = v) } },
                            label = { Text("Residential Address *") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (validationError != null) {
                            Text(
                                validationError!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        Button(
                            onClick = {
                                val err = when {
                                    draft.studentFullName.trim().length < 2 -> "Please enter the student's full name."
                                    draft.fatherName.trim().length < 2 -> "Please enter the father's name."
                                    draft.dateOfBirth.trim().length < 4 -> "Please enter a valid date of birth."
                                    draft.contactNumber.trim().length < 6 -> "Please enter a valid contact number."
                                    draft.guardianContact.trim().length < 6 -> "Please enter a valid guardian contact number."
                                    draft.educationLevel.trim().length < 2 -> "Please enter current class or educational level."
                                    draft.previousEducation.trim().isEmpty() -> "Please enter previous education."
                                    draft.address.trim().length < 3 -> "Please enter residential address."
                                    else -> null
                                }
                                validationError = err
                                if (err == null) {
                                    if (!isSignedIn) onRequestSignIn() else onSubmit()
                                }
                            },
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("submit_admission_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NavyPrimary,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(color = GoldAccent, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.HowToReg, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(if (isSignedIn) "Submit Admission Application" else "Sign In & Submit Application")
                            }
                        }
                    }
                }
            }
        }

        if (myAdmissions.isNotEmpty()) {
            item {
                SectionHeader(eyebrow = "Tracking", title = "My Submitted Applications")
            }
            items(myAdmissions, key = { it.id }) { adm ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                adm.referenceNumber,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = NavyPrimary
                            )
                            StatusPill(adm.status)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("${adm.studentFullName} · ${adm.selectedCourseTitle}", style = MaterialTheme.typography.bodyMedium)
                        if (adm.adminNotes.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Admin note: ${adm.adminNotes}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ContactScreen(
    draft: ContactFormDraft,
    isSignedIn: Boolean,
    isBusy: Boolean,
    onDraftChange: ((ContactFormDraft) -> ContactFormDraft) -> Unit,
    onRequestSignIn: () -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var validationError by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                SectionHeader(
                    eyebrow = "Get in Touch",
                    title = "Contact Mentor Academy",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Official Contact Placeholders", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                    Text(
                        "Update these official details when publishing your campus profile.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ContactPlaceholderRow(Icons.Rounded.LocationOn, "Academy Address", "[Campus Address Placeholder]")
                    ContactPlaceholderRow(Icons.Rounded.Phone, "Phone Number", "[Phone Number Placeholder]")
                    ContactPlaceholderRow(Icons.Rounded.Chat, "WhatsApp Link", "[WhatsApp Number / Link Placeholder]")
                    ContactPlaceholderRow(Icons.Rounded.Email, "Email Address", "[Official Email Placeholder]")
                    ContactPlaceholderRow(Icons.Rounded.Map, "Location Map", "[Google Maps Location Placeholder]")
                    Surface(
                        color = NavyPrimary.copy(alpha = 0.05f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Social Channels: Facebook · Instagram (Placeholder links)",
                            style = MaterialTheme.typography.labelSmall,
                            color = NavyPrimary,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Send an Inquiry", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = draft.name,
                        onValueChange = { v -> onDraftChange { it.copy(name = v) } },
                        label = { Text("Your Name *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draft.email,
                        onValueChange = { v -> onDraftChange { it.copy(email = v) } },
                        label = { Text("Email Address *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draft.phone,
                        onValueChange = { v -> onDraftChange { it.copy(phone = v) } },
                        label = { Text("Phone (Optional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draft.subject,
                        onValueChange = { v -> onDraftChange { it.copy(subject = v) } },
                        label = { Text("Subject *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draft.message,
                        onValueChange = { v -> onDraftChange { it.copy(message = v) } },
                        label = { Text("Message *") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (validationError != null) {
                        Text(validationError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                    Button(
                        onClick = {
                            val err = when {
                                draft.name.trim().length < 2 -> "Please enter your name."
                                !draft.email.contains("@") -> "Please enter a valid email address."
                                draft.subject.trim().length < 2 -> "Please enter a subject."
                                draft.message.trim().length < 5 -> "Please enter a brief message."
                                else -> null
                            }
                            validationError = err
                            if (err == null) {
                                if (!isSignedIn) onRequestSignIn() else onSubmit()
                            }
                        },
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("submit_inquiry_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(color = GoldAccent, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (isSignedIn) "Send Inquiry" else "Sign In & Send Inquiry")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactPlaceholderRow(icon: ImageVector, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = label, tint = GoldDark, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        }
    }
}
