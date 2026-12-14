package com.courseadvisor.presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.courseadvisor.core.graph.PrerequisiteResolution
import com.courseadvisor.core.model.Course
import com.courseadvisor.core.model.CourseStatus
import com.courseadvisor.presentation.components.StatusBadge
import com.courseadvisor.presentation.theme.CharcoalCardBorder
import com.courseadvisor.presentation.theme.LocalSeniorMode
import com.courseadvisor.presentation.theme.PurplePrimary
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

@Composable
fun CourseDetailsScreen(
    course: Course,
    resolution: PrerequisiteResolution?,
    currentStatus: CourseStatus,
    userDifficulty: Double?,
    onStatusChange: (CourseStatus) -> Unit,
    onDifficultyChange: (Double) -> Unit,
    onSetAsTarget: (String) -> Unit,
    onNavigateBack: () -> Unit,
    onInspectCourse: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isSenior = LocalSeniorMode.current

    var difficultySlider by remember(course.code, userDifficulty) {
        mutableStateOf((userDifficulty ?: course.defaultDifficulty).toFloat())
    }

    val courseType = when {
        course.lectureUnits > 0 && course.labUnits > 0 -> "Lecture + Lab"
        course.labUnits > 0 && course.lectureUnits == 0 -> "Lab Only"
        else -> "Lecture"
    }

    val difficultyLabel = when {
        difficultySlider <= 3f -> "Easy / Introductory"
        difficultySlider <= 6f -> "Moderate / Standard Effort"
        difficultySlider <= 8f -> "Challenging / Extra Study Needed"
        else -> "Very Difficult / Intensive Study"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Back Button & Header (Accessible 48dp touch target)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onNavigateBack,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CharcoalCardBorder),
                modifier = Modifier.height(if (isSenior) 52.dp else 46.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(if (isSenior) 22.dp else 18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    "Back to Courses",
                    fontSize = if (isSenior) 15.sp else 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            StatusBadge(status = currentStatus)
        }

        // Title Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, CharcoalCardBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = course.code,
                        fontSize = if (isSenior) 26.sp else 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, CharcoalCardBorder)
                    ) {
                        Text(
                            text = courseType,
                            color = TealAccent,
                            fontSize = if (isSenior) 13.sp else 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = course.title,
                    fontSize = if (isSenior) 19.sp else 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = if (isSenior) 24.sp else 22.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, PurplePrimary.copy(alpha = 0.3f))
                ) {
                    Text(
                        text = "${course.curriculumTerm.displayName} • ${course.totalUnits} Units (${course.lectureUnits} Lec, ${course.labUnits} Lab)",
                        fontSize = if (isSenior) 14.sp else 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = PurplePrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                if (course.isMandatoryElective) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "★ Mandatory Elective",
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.secondary,
                        fontSize = if (isSenior) 14.sp else 13.sp
                    )
                }
                if (course.electiveNotes != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Note: ${course.electiveNotes}",
                        fontSize = if (isSenior) 14.sp else 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Eligibility Card
        val isEligible = resolution?.isEligibleNow ?: false
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (isEligible) StatusPassedBg else StatusNotStartedBg
            ),
            border = BorderStroke(
                1.5.dp,
                if (isEligible) StatusPassedBorder else StatusNotStartedBorder
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = if (isEligible) "✓ Eligible for Enrollment" else "⚠ Locked / Prerequisites Incomplete",
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isEligible) StatusPassed else com.courseadvisor.presentation.theme.StatusDanger,
                    fontSize = if (isSenior) 17.sp else 15.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                if (isEligible) {
                    Text(
                        text = "All foundational prerequisites for ${course.code} are completed. You are cleared to take this course.",
                        fontSize = if (isSenior) 14.sp else 13.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                } else {
                    resolution?.blockingReasons?.forEach { reason ->
                        Text(
                            text = "• $reason",
                            fontSize = if (isSenior) 14.sp else 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Target Course Action Button (Min 50dp height)
        Button(
            onClick = { onSetAsTarget(course.code) },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isSenior) 54.dp else 48.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Flag,
                    contentDescription = null,
                    modifier = Modifier.size(if (isSenior) 20.dp else 18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Set as Target Goal / Capstone Milestone",
                    fontSize = if (isSenior) 15.sp else 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Quick Status Toggle Buttons (Accessible 48dp+ height)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = {
                    val newS = if (currentStatus == CourseStatus.IN_PROGRESS) CourseStatus.NOT_TAKEN else CourseStatus.IN_PROGRESS
                    onStatusChange(newS)
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (currentStatus == CourseStatus.IN_PROGRESS) StatusCurrentlyTakingBg else Color.Transparent,
                    contentColor = if (currentStatus == CourseStatus.IN_PROGRESS) StatusCurrentlyTaking else MaterialTheme.colorScheme.onSurface
                ),
                border = BorderStroke(
                    if (currentStatus == CourseStatus.IN_PROGRESS) 1.5.dp else 1.dp,
                    if (currentStatus == CourseStatus.IN_PROGRESS) StatusCurrentlyTakingBorder else CharcoalCardBorder
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(if (isSenior) 52.dp else 48.dp)
            ) {
                Icon(
                    imageVector = if (currentStatus == CourseStatus.IN_PROGRESS) Icons.Default.Check else Icons.Outlined.HourglassEmpty,
                    contentDescription = null,
                    modifier = Modifier.size(if (isSenior) 18.dp else 16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (currentStatus == CourseStatus.IN_PROGRESS) "Taking" else "Taking",
                    fontSize = if (isSenior) 14.sp else 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedButton(
                onClick = {
                    val newS = if (currentStatus == CourseStatus.COMPLETED) CourseStatus.NOT_TAKEN else CourseStatus.COMPLETED
                    onStatusChange(newS)
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (currentStatus == CourseStatus.COMPLETED) StatusPassedBg else Color.Transparent,
                    contentColor = if (currentStatus == CourseStatus.COMPLETED) StatusPassed else MaterialTheme.colorScheme.onSurface
                ),
                border = BorderStroke(
                    if (currentStatus == CourseStatus.COMPLETED) 1.5.dp else 1.dp,
                    if (currentStatus == CourseStatus.COMPLETED) StatusPassedBorder else CharcoalCardBorder
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(if (isSenior) 52.dp else 48.dp)
            ) {
                Icon(
                    imageVector = if (currentStatus == CourseStatus.COMPLETED) Icons.Default.Check else Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(if (isSenior) 18.dp else 16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (currentStatus == CourseStatus.COMPLETED) "Passed ✓" else "Mark Passed",
                    fontSize = if (isSenior) 14.sp else 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Course Difficulty Slider with Step Buttons for Senior Citizens
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, CharcoalCardBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Subject Difficulty Rating",
                        fontSize = if (isSenior) 18.sp else 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, PurplePrimary.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "${difficultySlider.toInt()} / 10",
                            fontSize = if (isSenior) 16.sp else 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Rating: $difficultyLabel",
                    fontSize = if (isSenior) 14.sp else 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TealAccent
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Slider with Step Buttons for easy adjustment
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedIconButton(
                        onClick = {
                            val next = (difficultySlider - 1f).coerceAtLeast(1f)
                            difficultySlider = next
                            onDifficultyChange(next.toDouble())
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CharcoalCardBorder),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = "Decrease difficulty",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Slider(
                        value = difficultySlider,
                        onValueChange = {
                            difficultySlider = it
                            onDifficultyChange(it.toDouble())
                        },
                        valueRange = 1f..10f,
                        steps = 8,
                        colors = SliderDefaults.colors(
                            thumbColor = PurplePrimary,
                            activeTrackColor = PurplePrimary,
                            inactiveTrackColor = CharcoalCardBorder
                        ),
                        modifier = Modifier.weight(1f)
                    )

                    OutlinedIconButton(
                        onClick = {
                            val next = (difficultySlider + 1f).coerceAtMost(10f)
                            difficultySlider = next
                            onDifficultyChange(next.toDouble())
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CharcoalCardBorder),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Increase difficulty",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Direct Prerequisites Section
        Text(
            text = "Required Direct Prerequisites",
            fontSize = if (isSenior) 19.sp else 17.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface
        )

        if (course.prerequisites.isEmpty()) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, CharcoalCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "None. This is an introductory course that can be enrolled with no prior prerequisites.",
                    fontSize = if (isSenior) 15.sp else 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            course.prerequisites.forEach { pCode ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, CharcoalCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = pCode,
                                fontSize = if (isSenior) 17.sp else 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            val isSatisfied = resolution?.satisfiedCourseCodes?.contains(pCode) == true
                            val isInProgress = resolution?.inProgressCourseCodes?.contains(pCode) == true
                            val statusLabel = when {
                                isSatisfied -> "Passed ✓"
                                isInProgress -> "Currently Taking (Pending Grade)"
                                else -> "Not Started"
                            }
                            Text(
                                text = statusLabel,
                                fontSize = if (isSenior) 14.sp else 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isSatisfied) StatusPassed else if (isInProgress) StatusCurrentlyTaking else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = { onInspectCourse(pCode) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CharcoalCardBorder),
                            modifier = Modifier.height(if (isSenior) 46.dp else 40.dp)
                        ) {
                            Text(
                                "Inspect",
                                fontSize = if (isSenior) 14.sp else 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Backward Chaining Dependency Tree
        resolution?.let { res ->
            if (res.requiredCourseCodes.isNotEmpty()) {
                Text(
                    text = "Full Prerequisite Chain (Topological Order)",
                    fontSize = if (isSenior) 19.sp else 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Backward chaining determined ${res.requiredCourseCodes.size} total foundational subjects:",
                    fontSize = if (isSenior) 14.sp else 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                res.requiredCourseCodes.forEachIndexed { index, reqCode ->
                    val isDone = res.satisfiedCourseCodes.contains(reqCode)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isDone) StatusPassedBg else StatusNotStartedBg,
                            border = BorderStroke(1.dp, if (isDone) StatusPassedBorder else StatusNotStartedBorder)
                        ) {
                            Text(
                                text = "${index + 1}. $reqCode ${if (isDone) "✓ (Passed)" else "⏳ (Pending)"}",
                                fontWeight = FontWeight.Bold,
                                color = if (isDone) StatusPassed else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                fontSize = if (isSenior) 14.sp else 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

