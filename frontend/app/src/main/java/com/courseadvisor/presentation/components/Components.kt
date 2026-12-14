package com.courseadvisor.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.courseadvisor.core.fuzzy.StressCategory
import com.courseadvisor.core.fuzzy.WorkloadClassification
import com.courseadvisor.core.model.Course
import com.courseadvisor.core.model.CourseStatus
import com.courseadvisor.presentation.theme.CharcoalCardBorder
import com.courseadvisor.presentation.theme.CharcoalSurfaceContainer
import com.courseadvisor.presentation.theme.LocalSeniorMode
import com.courseadvisor.presentation.theme.StatusCurrentlyTaking
import com.courseadvisor.presentation.theme.StatusCurrentlyTakingBg
import com.courseadvisor.presentation.theme.StatusCurrentlyTakingBorder
import com.courseadvisor.presentation.theme.StatusNotStarted
import com.courseadvisor.presentation.theme.StatusNotStartedBg
import com.courseadvisor.presentation.theme.StatusNotStartedBorder
import com.courseadvisor.presentation.theme.StatusPassed
import com.courseadvisor.presentation.theme.StatusPassedBg
import com.courseadvisor.presentation.theme.StatusPassedBorder
import com.courseadvisor.presentation.theme.TealAccent

/**
 * Status Badge displaying dual-coded status (icon + label) with high contrast:
 * "Not Started", "Currently Taking", or "Passed"
 */
@Composable
fun StatusBadge(status: CourseStatus, modifier: Modifier = Modifier) {
    val isSenior = LocalSeniorMode.current

    val (label, icon, textColor, bgColor, borderColor) = when (status) {
        CourseStatus.COMPLETED -> Quint(
            "Passed",
            Icons.Outlined.CheckCircle,
            StatusPassed,
            StatusPassedBg,
            StatusPassedBorder
        )
        CourseStatus.IN_PROGRESS -> Quint(
            "Currently Taking",
            Icons.Outlined.HourglassEmpty,
            StatusCurrentlyTaking,
            StatusCurrentlyTakingBg,
            StatusCurrentlyTakingBorder
        )
        CourseStatus.NOT_TAKEN -> Quint(
            "Not Started",
            Icons.Outlined.RadioButtonUnchecked,
            StatusNotStarted,
            StatusNotStartedBg,
            StatusNotStartedBorder
        )
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(1.5.dp, borderColor),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(
                horizontal = if (isSenior) 10.dp else 8.dp,
                vertical = if (isSenior) 6.dp else 4.dp
            )
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(if (isSenior) 16.dp else 14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                color = textColor,
                fontSize = if (isSenior) 13.sp else 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private data class Quint<A, B, C, D, E>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
    val fifth: E
)

/**
 * Student & Senior friendly CourseCard:
 * - High contrast bold typography
 * - Generous 48dp+ touch targets on action buttons
 * - Dual-coded status and type indicators
 * - Safe confirmation dialogs
 * - Tap to inspect full course details
 */
@Composable
fun CourseCard(
    course: Course,
    status: CourseStatus,
    onStatusChange: (CourseStatus) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isSenior = LocalSeniorMode.current
    var showMenu by remember { mutableStateOf(false) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }

    val courseType = when {
        course.lectureUnits > 0 && course.labUnits > 0 -> "Lecture + Lab"
        course.labUnits > 0 && course.lectureUnits == 0 -> "Lab Only"
        else -> "Lecture"
    }

    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            title = {
                Text(
                    text = "Reset Course Status?",
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isSenior) 20.sp else 18.sp
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to reset ${course.code} (${course.title}) back to 'Not Started'? Your recorded status will be cleared.",
                    fontSize = if (isSenior) 16.sp else 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                OutlinedButton(
                    onClick = {
                        onStatusChange(CourseStatus.NOT_TAKEN)
                        showResetConfirmDialog = false
                    },
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = com.courseadvisor.presentation.theme.StatusDangerBg,
                        contentColor = com.courseadvisor.presentation.theme.StatusDanger
                    ),
                    border = BorderStroke(1.5.dp, com.courseadvisor.presentation.theme.StatusDangerBorder),
                    modifier = Modifier.height(if (isSenior) 52.dp else 46.dp)
                ) {
                    Text(
                        "Yes, Reset Status",
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isSenior) 15.sp else 13.sp
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showResetConfirmDialog = false },
                    modifier = Modifier.height(if (isSenior) 52.dp else 46.dp)
                ) {
                    Text(
                        "Cancel",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = if (isSenior) 15.sp else 13.sp
                    )
                }
            }
        )
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, CharcoalCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header Row: Course Code + Type Badge + Status + 48dp Overflow Menu
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Text(
                        text = course.code,
                        fontSize = if (isSenior) 19.sp else 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, CharcoalCardBorder)
                    ) {
                        Text(
                            text = courseType,
                            color = TealAccent,
                            fontSize = if (isSenior) 12.sp else 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusBadge(status = status)
                    Box {
                        IconButton(
                            onClick = { showMenu = true },
                            modifier = Modifier.size(44.dp) // Accessible touch target
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Course Options Menu",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "View Course Details",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = if (isSenior) 15.sp else 13.sp
                                    )
                                },
                                onClick = {
                                    showMenu = false
                                    onClick()
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "Reset to Not Started",
                                        color = com.courseadvisor.presentation.theme.StatusDanger,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = if (isSenior) 15.sp else 13.sp
                                    )
                                },
                                onClick = {
                                    showMenu = false
                                    showResetConfirmDialog = true
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Course Title
            Text(
                text = course.title,
                fontSize = if (isSenior) 17.sp else 15.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                lineHeight = if (isSenior) 22.sp else 20.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Units and Prerequisites Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f))
                ) {
                    Text(
                        text = "${course.totalUnits} Units (${course.lectureUnits} Lec, ${course.labUnits} Lab)",
                        fontSize = if (isSenior) 13.sp else 12.sp,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                if (course.prerequisites.isNotEmpty()) {
                    Text(
                        text = "Prereq: ${course.prerequisites.joinToString(", ")}",
                        fontSize = if (isSenior) 13.sp else 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )
                } else {
                    Text(
                        text = "No Prerequisites",
                        fontSize = if (isSenior) 13.sp else 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        fontWeight = FontWeight.Normal
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Primary Action Buttons: "Currently Taking" and "Mark as Passed"
            // Both buttons have minimum 48dp height (52dp in senior mode) for effortless tapping
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Currently Taking Button
                OutlinedButton(
                    onClick = {
                        val newStatus = if (status == CourseStatus.IN_PROGRESS) CourseStatus.NOT_TAKEN else CourseStatus.IN_PROGRESS
                        onStatusChange(newStatus)
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (status == CourseStatus.IN_PROGRESS) StatusCurrentlyTakingBg else Color.Transparent,
                        contentColor = if (status == CourseStatus.IN_PROGRESS) StatusCurrentlyTaking else MaterialTheme.colorScheme.onSurface
                    ),
                    border = BorderStroke(
                        if (status == CourseStatus.IN_PROGRESS) 1.5.dp else 1.dp,
                        if (status == CourseStatus.IN_PROGRESS) StatusCurrentlyTakingBorder else CharcoalCardBorder
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(if (isSenior) 52.dp else 48.dp)
                ) {
                    Icon(
                        imageVector = if (status == CourseStatus.IN_PROGRESS) Icons.Default.Check else Icons.Outlined.HourglassEmpty,
                        contentDescription = null,
                        modifier = Modifier.size(if (isSenior) 18.dp else 16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (status == CourseStatus.IN_PROGRESS) "Taking" else "Taking",
                        fontSize = if (isSenior) 14.sp else 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Mark as Passed Button
                OutlinedButton(
                    onClick = {
                        val newStatus = if (status == CourseStatus.COMPLETED) CourseStatus.NOT_TAKEN else CourseStatus.COMPLETED
                        onStatusChange(newStatus)
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (status == CourseStatus.COMPLETED) StatusPassedBg else Color.Transparent,
                        contentColor = if (status == CourseStatus.COMPLETED) StatusPassed else MaterialTheme.colorScheme.onSurface
                    ),
                    border = BorderStroke(
                        if (status == CourseStatus.COMPLETED) 1.5.dp else 1.dp,
                        if (status == CourseStatus.COMPLETED) StatusPassedBorder else CharcoalCardBorder
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(if (isSenior) 52.dp else 48.dp)
                ) {
                    Icon(
                        imageVector = if (status == CourseStatus.COMPLETED) Icons.Default.Check else Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(if (isSenior) 18.dp else 16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (status == CourseStatus.COMPLETED) "Passed ✓" else "Mark Passed",
                        fontSize = if (isSenior) 14.sp else 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * High-Contrast Stress Meter Component with plain-language explanation
 */
@Composable
fun StressMeter(
    stressScore: Double,
    category: StressCategory,
    recommendedCredits: Int,
    workloadClassification: WorkloadClassification? = null,
    modifier: Modifier = Modifier
) {
    val isSenior = LocalSeniorMode.current
    val classification = workloadClassification ?: when (category) {
        StressCategory.LOW -> WorkloadClassification.BALANCED
        StressCategory.MODERATE -> WorkloadClassification.CHALLENGING
        StressCategory.HIGH -> WorkloadClassification.OVERLOAD_RISK
    }

    val (meterColor, meterBg, meterLabel, advisoryText) = when (classification) {
        WorkloadClassification.BALANCED -> Quadruple(
            StatusPassed,
            StatusPassedBg,
            "Low / Balanced",
            "The provided data points to a lighter workload estimate. Your experience may differ."
        )
        WorkloadClassification.CHALLENGING -> Quadruple(
            StatusCurrentlyTaking,
            StatusCurrentlyTakingBg,
            "Moderate / Standard",
            "The provided data points to a moderate workload estimate. Consider regular study time."
        )
        WorkloadClassification.HIGH, WorkloadClassification.OVERLOAD_RISK -> Quadruple(
            com.courseadvisor.presentation.theme.StatusDanger,
            com.courseadvisor.presentation.theme.StatusDangerBg,
            "High / Overload Risk",
            "The provided data points to a high workload estimate. Consider spreading eligible difficult subjects."
        )
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, CharcoalCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Semester Stress & Load Meter",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isSenior) 17.sp else 15.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = meterBg,
                    border = BorderStroke(1.dp, meterColor)
                ) {
                    Text(
                        text = meterLabel,
                        color = meterColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isSenior) 12.5.sp else 11.5.sp,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Visual Progress Bar (14-16dp height for easy visibility)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isSenior) 16.dp else 12.dp)
                    .background(CharcoalCardBorder, RoundedCornerShape(8.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction = (stressScore / 100.0).toFloat().coerceIn(0.05f, 1f))
                        .height(if (isSenior) 16.dp else 12.dp)
                        .background(meterColor, RoundedCornerShape(8.dp))
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Estimated Stress: ${stressScore.toInt()}%",
                    fontSize = if (isSenior) 15.sp else 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Fuzzy Cap: ${recommendedCredits} Units",
                    fontSize = if (isSenior) 15.sp else 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = TealAccent
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = advisoryText,
                fontSize = if (isSenior) 14.sp else 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = if (isSenior) 18.sp else 16.sp
            )
        }
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)

