package com.courseadvisor.presentation.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import com.courseadvisor.presentation.theme.CharcoalCardBorder
import com.courseadvisor.presentation.theme.LocalSeniorMode
import com.courseadvisor.presentation.theme.PurplePrimary
import com.courseadvisor.presentation.theme.StatusPassed
import com.courseadvisor.presentation.theme.TealAccent
import com.courseadvisor.presentation.util.rememberResponsiveLayoutMetrics
import com.courseadvisor.presentation.viewmodel.MainUiState

import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material3.ButtonDefaults

@Composable
fun SettingsScreen(
    state: MainUiState,
    onToggleSeniorMode: () -> Unit = {},
    onSignOut: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val seniorMode = LocalSeniorMode.current
    var technicalExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(if (seniorMode) 20.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Settings & Information",
            style = if (seniorMode) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Student record details, accessibility preferences, and system architecture.",
            style = if (seniorMode) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // 0. Senior / Comfort Accessibility Mode Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.5.dp, if (state.isSeniorFriendlyMode) PurplePrimary else CharcoalCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(if (seniorMode) 18.dp else 16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(
                                    if (state.isSeniorFriendlyMode) PurplePrimary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Visibility,
                                contentDescription = null,
                                tint = if (state.isSeniorFriendlyMode) PurplePrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Senior / Comfort Mode",
                                style = if (seniorMode) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (state.isSeniorFriendlyMode) "Enlarged fonts & 52dp touch targets active" else "Standard compact layout",
                                fontSize = if (seniorMode) 13.sp else 11.sp,
                                color = if (state.isSeniorFriendlyMode) TealAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Switch(
                        checked = state.isSeniorFriendlyMode,
                        onCheckedChange = { onToggleSeniorMode() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = PurplePrimary,
                            checkedTrackColor = PurplePrimary.copy(alpha = 0.35f)
                        )
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Specially designed for senior citizens and low-vision students: enlarges all typography, expands buttons and controls to 52dp minimum to eliminate mis-clicks, and reinforces high-contrast borders.",
                    style = if (seniorMode) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = if (seniorMode) 20.sp else 16.sp
                )
            }
        }

        // 1. Redesigned Student Profile Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, CharcoalCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountCircle,
                            contentDescription = "Profile",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = state.student?.studentName ?: "Fisheries Scholar",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = state.student?.degreeProgram ?: "BS Fisheries",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TealAccent,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = CharcoalCardBorder)
                Spacer(modifier = Modifier.height(12.dp))

                ProfileInfoRow(label = "Campus", value = "Mindanao State University at Naawan")
                Spacer(modifier = Modifier.height(6.dp))
                ProfileInfoRow(label = "Curriculum Version", value = state.student?.curriculumVersion ?: "AY 2025–2026")
                Spacer(modifier = Modifier.height(6.dp))
                ProfileInfoRow(label = "Official Authority", value = "BOR Res. No. 128, S. 2023 / CMO No. 33, S. 2021")
                Spacer(modifier = Modifier.height(6.dp))
                ProfileInfoRow(label = "Total Curriculum Load", value = "183 Units (61 Subjects)")
                Spacer(modifier = Modifier.height(6.dp))
                ProfileInfoRow(label = "Student ID", value = state.student?.studentId ?: "student_default")
                Spacer(modifier = Modifier.height(6.dp))
                ProfileInfoRow(label = "Institutional Email", value = state.student?.email ?: "scholar@msunaawan.edu.ph")
            }
        }

        // 2. Simplified Algorithmic Engine Specs (Student-Friendly)
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, CharcoalCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "How CourseAdvisor Works",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(12.dp))

                FeatureExplanationItem(
                    icon = Icons.Outlined.Hub,
                    iconTint = TealAccent,
                    title = "Prerequisite Checking",
                    description = "Traces every course back to its foundational requirements. It verifies you've completed all required subjects before allowing enrollment in advanced courses."
                )

                Spacer(modifier = Modifier.height(12.dp))
                FeatureExplanationItem(
                    icon = Icons.Default.Psychology,
                    iconTint = MaterialTheme.colorScheme.primary,
                    title = "Workload & Stress Recommendations",
                    description = "Estimates your semester stress using your confidence level and course difficulty, recommending a balanced credit load (typically 12–18 units) so terms remain manageable."
                )

                Spacer(modifier = Modifier.height(12.dp))
                FeatureExplanationItem(
                    icon = Icons.Default.Storage,
                    iconTint = StatusPassed,
                    title = "Offline Local Storage",
                    description = "Saves your completed subjects, enrolled courses, and personalized plans directly on your device. Works anytime without an internet connection."
                )

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = CharcoalCardBorder)
                Spacer(modifier = Modifier.height(10.dp))

                // Expandable Technical Information
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { technicalExpanded = !technicalExpanded }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Technical Implementation Details",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Icon(
                        imageVector = if (technicalExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = "Toggle technical details",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                AnimatedVisibility(visible = technicalExpanded) {
                    Column(modifier = Modifier.padding(top = 8.dp)) {
                        Text(
                            text = "• Graph Engine: Backward Chaining DAG Traverser with 3-color Tarjan cycle detection and Kahn topological ordering.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "• Fuzzy Inference: Mamdani Fuzzy System with triangular/trapezoidal membership functions and Center-of-Gravity (Centroid) defuzzification.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "• Database Architecture: SQLite with Room ORM, relational junction tables for multi-prerequisites, foreign keys with CASCADE rules, and indexed course lookups.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 3. Redesigned Privacy & Confidentiality Section
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, CharcoalCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(StatusPassed.copy(alpha = 0.15f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = "Security",
                            tint = StatusPassed,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Privacy & Confidentiality",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Your academic data stays strictly on your device. CourseAdvisor operates completely offline with verified on-device SQLite storage:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))

                PrivacyPoint(text = "No personal academic records are sent to external cloud servers.")
                PrivacyPoint(text = "Grades, statuses, and plans are stored locally on-device via Room.")
                PrivacyPoint(text = "Core academic planning features function with zero internet connection.")
            }
        }

        // 4. Cross-Platform Mobile Compatibility (Android & iOS)
        val layoutMetrics = rememberResponsiveLayoutMetrics()
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, CharcoalCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Cross-Platform Mobile Compatibility",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "CourseAdvisor is designed for consistent, adaptive usability across Android phones/tablets and Apple iOS (iPhone & iPad) devices.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                ProfileInfoRow(label = "Supported Platforms", value = "Android (APK) & iOS (iPhone / PWA)")
                Spacer(modifier = Modifier.height(6.dp))
                ProfileInfoRow(
                    label = "Adaptive Screen Profile",
                    value = "${layoutMetrics.sizeClass.name} (${layoutMetrics.widthDp}x${layoutMetrics.heightDp}dp • ${layoutMetrics.orientation.name})"
                )
                Spacer(modifier = Modifier.height(6.dp))
                ProfileInfoRow(label = "Calendar Integration", value = "Apple Calendar & Google Calendar (.ics)")
                Spacer(modifier = Modifier.height(6.dp))
                ProfileInfoRow(label = "Notifications", value = "Android Channels & iOS Web/Local Alerts")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun ProfileInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .weight(0.42f)
                .padding(end = 8.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.58f)
        )
    }
}

@Composable
private fun FeatureExplanationItem(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    description: String
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(iconTint.copy(alpha = 0.15f), RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
private fun PrivacyPoint(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Outlined.CheckCircle,
            contentDescription = null,
            tint = StatusPassed,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
