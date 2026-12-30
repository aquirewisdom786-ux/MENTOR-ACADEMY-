package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AcademyCatalog
import com.example.ui.components.ConstellationOverlay
import com.example.ui.components.FeedbackBanner
import com.example.ui.components.GoogleSignInActionButton
import com.example.ui.components.MentorAcademyCrest
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldLight
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.PlayfairDisplayFamily

@Composable
fun AuthGateScreen(
    contextHint: String = "Sign in to access your Mentor Academy portal.",
    onBack: (() -> Unit)? = null,
    onAuthSuccess: () -> Unit
) {
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(NavyDeep, NavyPrimary, Color(0xFF1A375D))
                )
            )
    ) {
        ConstellationOverlay(
            modifier = Modifier.matchParentSize(),
            nodeColor = GoldAccent.copy(alpha = 0.24f),
            lineColor = GoldAccent.copy(alpha = 0.14f)
        )

        if (onBack != null) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            MentorAcademyCrest(size = 98.dp, onDarkSurface = true)
            Spacer(Modifier.height(16.dp))
            Text(
                text = "MENTOR ACADEMY",
                fontFamily = PlayfairDisplayFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp,
                letterSpacing = 1.6.sp,
                color = Color.White
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = AcademyCatalog.SECONDARY_STATEMENT,
                style = MaterialTheme.typography.bodySmall,
                color = GoldLight
            )

            Spacer(Modifier.height(28.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(22.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Secure Portal Sign-In",
                        style = MaterialTheme.typography.headlineMedium,
                        color = NavyPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = contextHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(16.dp))

                    if (errorMessage != null) {
                        FeedbackBanner(
                            isSuccess = false,
                            message = errorMessage!!,
                            onDismiss = { errorMessage = null }
                        )
                        Spacer(Modifier.height(12.dp))
                    }

                    GoogleSignInActionButton(
                        text = "Sign in with Google",
                        onAuthSuccess = onAuthSuccess,
                        onAuthError = { errorMessage = it }
                    )

                    Spacer(Modifier.height(16.dp))

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RoleSecurityRow(
                                Icons.Rounded.School,
                                "New accounts start securely as Student"
                            )
                            RoleSecurityRow(
                                Icons.Rounded.AdminPanelSettings,
                                "Teacher & Admin roles are assigned by Administration only"
                            )
                            RoleSecurityRow(
                                Icons.Rounded.Lock,
                                "Protected by Firebase Auth & Firestore security rules"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoleSecurityRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = GoldDark, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = NavyPrimary)
    }
}
