package com.example.ui.screens.public

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AcademyCatalog
import com.example.data.model.Course
import com.example.ui.components.ConstellationOverlay
import com.example.ui.components.MentorAcademyCrest
import com.example.ui.components.SectionHeader
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.WarmIvory

@Composable
fun HomeScreen(
    courses: List<Course>,
    isSignedIn: Boolean,
    userRoleLabel: String?,
    onExploreCourses: () -> Unit,
    onOpenLoginOrPortal: () -> Unit,
    onOpenAdmission: () -> Unit,
    onOpenMethodology: () -> Unit,
    onOpenContact: () -> Unit,
    onOpenCourse: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // HERO SECTION
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(NavyDeep, NavyPrimary, Color(0xFF1D3A61))
                        )
                    )
            ) {
                ConstellationOverlay(
                    modifier = Modifier.matchParentSize(),
                    nodeColor = GoldAccent.copy(alpha = 0.25f),
                    lineColor = GoldAccent.copy(alpha = 0.14f)
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 26.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MentorAcademyCrest(size = 84.dp, onDarkSurface = true)
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "MENTOR",
                                fontFamily = PlayfairDisplayFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 26.sp,
                                lineHeight = 28.sp,
                                letterSpacing = 1.6.sp,
                                color = Color.White
                            )
                            Text(
                                text = "ACADEMY",
                                fontFamily = PlayfairDisplayFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 18.sp,
                                letterSpacing = 2.2.sp,
                                color = GoldLight
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = AcademyCatalog.SECONDARY_STATEMENT,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.82f)
                            )
                        }
                    }

                    Spacer(Modifier.height(22.dp))

                    Surface(
                        color = GoldAccent.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = AcademyCatalog.OFFICIAL_SLOGAN,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = GoldLight,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    Text(
                        text = AcademyCatalog.HERO_HEADING,
                        fontFamily = PlayfairDisplayFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 30.sp,
                        lineHeight = 36.sp,
                        color = Color.White
                    )

                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = AcademyCatalog.HERO_DESCRIPTION,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.88f)
                    )

                    Spacer(Modifier.height(20.dp))

                    Button(
                        onClick = onExploreCourses,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("hero_explore_courses_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldAccent,
                            contentColor = NavyDeep
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Explore Courses", style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenLoginOrPortal,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("hero_login_button"),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (isSignedIn) (userRoleLabel ?: "My Portal") else "Student Login",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenAdmission,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("hero_admission_button"),
                            border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.8f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldLight),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.HowToReg, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Admission", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // ACADEMY HIGHLIGHTS
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                SectionHeader(
                    eyebrow = "Welcome to Mentor Academy",
                    title = "Academy Highlights"
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HighlightChipCard(
                        title = "4 Core\nDisciplines",
                        subtitle = "English, Math, Chem, CS",
                        icon = Icons.AutoMirrored.Rounded.MenuBook,
                        modifier = Modifier.weight(1f)
                    )
                    HighlightChipCard(
                        title = "6-Stage\nModel",
                        subtitle = "Think to Improve",
                        icon = Icons.Rounded.Psychology,
                        modifier = Modifier.weight(1f)
                    )
                    HighlightChipCard(
                        title = "Role-Based\nLMS",
                        subtitle = "Student, Teacher, Admin",
                        icon = Icons.Rounded.Verified,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // FEATURED COURSES
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeader(
                        eyebrow = "Curriculum",
                        title = "Featured Courses",
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onExploreCourses) {
                        Text("View All", color = GoldDark, fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(Modifier.height(8.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(courses.take(4), key = { it.id }) { course ->
                        FeaturedCourseCard(
                            course = course,
                            onClick = { onOpenCourse(course.id) }
                        )
                    }
                }
            }
        }

        // 6-STAGE METHODOLOGY TEASER
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                colors = CardDefaults.cardColors(containerColor = WarmIvory),
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeader(
                            eyebrow = "How We Teach",
                            title = "Six-Stage Learning Model",
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = GoldDark)
                    }
                    Spacer(Modifier.height(14.dp))
                    val rowPairs = AcademyCatalog.METHODOLOGY_STAGES.chunked(3)
                    rowPairs.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            row.forEach { stage ->
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(NavyPrimary),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                "${stage.number}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = GoldLight
                                            )
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            stage.title,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = NavyPrimary
                                        )
                                        Text(
                                            stage.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    OutlinedButton(
                        onClick = onOpenMethodology,
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, NavyPrimary)
                    ) {
                        Text("Explore Full Methodology", color = NavyPrimary)
                    }
                }
            }
        }

        // WHY CHOOSE MENTOR ACADEMY
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                SectionHeader(
                    eyebrow = "Our Promise",
                    title = "Why Choose Mentor Academy?"
                )
                Spacer(Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AcademyCatalog.WHY_CHOOSE_ITEMS.forEachIndexed { idx, item ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(GoldSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "0${idx + 1}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = GoldDark
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.titleSmall)
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        item.description,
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

        // CONTACT & FOOTER
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                color = NavyDeep,
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MentorAcademyCrest(size = 48.dp, onDarkSurface = true)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                "MENTOR ACADEMY",
                                fontFamily = PlayfairDisplayFamily,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                fontSize = 18.sp
                            )
                            Text(
                                AcademyCatalog.SECONDARY_STATEMENT,
                                style = MaterialTheme.typography.bodySmall,
                                color = GoldLight
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                    Spacer(Modifier.height(12.dp))
                    FooterInfoRow(Icons.Rounded.LocationOn, "Campus Address: [Update via Contact Configuration]")
                    FooterInfoRow(Icons.Rounded.Phone, "Phone / WhatsApp: [To be provided by Academy]")
                    FooterInfoRow(Icons.Rounded.Email, "Email: [Official email placeholder]")
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onOpenContact,
                        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = NavyDeep),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Open Contact Page & Inquiry Form")
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Facebook · Instagram (Official links configured by administration)",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.6f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HighlightChipCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Icon(icon, contentDescription = title, tint = GoldDark, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(8.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, lineHeight = 17.sp)
            Spacer(Modifier.height(2.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun FeaturedCourseCard(
    course: Course,
    onClick: () -> Unit
) {
    val icon = courseIconFor(course.code, course.category)
    Card(
        modifier = Modifier
            .width(238.dp)
            .clickable(onClick = onClick)
            .testTag("featured_course_${course.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(NavyPrimary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = course.title, tint = GoldLight, modifier = Modifier.size(22.dp))
                }
                Surface(color = GoldSoft, shape = RoundedCornerShape(999.dp)) {
                    Text(
                        course.code,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = GoldDark,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(course.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
            Spacer(Modifier.height(4.dp))
            Text(
                course.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${course.topics.size} Topics · ${course.durationLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = NavyPrimary
                )
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Open course",
                    tint = GoldDark,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun FooterInfoRow(icon: ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 3.dp)
    ) {
        Icon(icon, contentDescription = null, tint = GoldLight, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
    }
}

fun courseIconFor(code: String, category: String): ImageVector = when {
    code.contains("ENG", ignoreCase = true) || category.contains("Lang", ignoreCase = true) ->
        Icons.AutoMirrored.Rounded.MenuBook
    code.contains("MATH", ignoreCase = true) || category.contains("Quant", ignoreCase = true) ->
        Icons.Rounded.Calculate
    code.contains("CHEM", ignoreCase = true) || category.contains("Sci", ignoreCase = true) ->
        Icons.Rounded.Science
    else -> Icons.Rounded.Computer
}
