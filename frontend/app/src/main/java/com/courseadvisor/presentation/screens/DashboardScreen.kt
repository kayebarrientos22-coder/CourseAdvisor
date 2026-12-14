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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.courseadvisor.core.model.CourseStatus
import com.courseadvisor.presentation.components.CourseCard
import com.courseadvisor.presentation.components.StressMeter
import com.courseadvisor.presentation.components.WorkloadAssessmentCard
import com.courseadvisor.presentation.theme.CharcoalCardBorder
import com.courseadvisor.presentation.theme.LocalSeniorMode
import com.courseadvisor.presentation.theme.PurplePrimary
import com.courseadvisor.presentation.theme.StatusCurrentlyTaking
import com.courseadvisor.presentation.theme.StatusPassed
import com.courseadvisor.presentation.theme.TealAccent
import com.courseadvisor.presentation.viewmodel.MainUiState

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.PendingActions
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign
import com.courseadvisor.core.planner.PlanType
import com.courseadvisor.core.planner.WorkloadClassification
import com.courseadvisor.presentation.theme.MainColorBlue
import com.courseadvisor.presentation.theme.MainColorBlueContainer
import com.courseadvisor.presentation.theme.MainColorOnBlueContainer
import com.courseadvisor.presentation.theme.OceanAquaTile
import com.courseadvisor.presentation.theme.OceanBlueMid
import com.courseadvisor.presentation.theme.OceanNavyDark
import com.courseadvisor.presentation.theme.OceanNavyDeep
import com.courseadvisor.presentation.theme.OceanSkyLight
import com.courseadvisor.presentation.theme.OnSurfaceText
import com.courseadvisor.presentation.theme.OnSurfaceTextSecondary

@Composable
fun DashboardScreen(
    state: MainUiState,
    onConfidenceChange: (Double) -> Unit,
    onStatusChange: (String, CourseStatus) -> Unit,
    onCourseClick: (com.courseadvisor.core.model.Course) -> Unit,
    onGenerateRoadmapClick: () -> Unit,
    onScanCorClick: () -> Unit = {},
    onOpenSmartPlanner: () -> Unit = {},
    onSelectPlanType: (PlanType) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isSenior = LocalSeniorMode.current
    val totalCurriculumUnits = 183
    val completedCourses = state.courses.filter { state.courseStatusMap[it.code] == CourseStatus.COMPLETED }
    val inProgressCourses = state.courses.filter { state.courseStatusMap[it.code] == CourseStatus.IN_PROGRESS }
    val remainingCourses = state.courses.filter {
        val s = state.courseStatusMap[it.code]
        s == null || s == CourseStatus.NOT_TAKEN
    }

    val completedUnits = completedCourses.sumOf { it.totalUnits }
    val inProgressUnits = inProgressCourses.sumOf { it.totalUnits }
    val progressPct = if (totalCurriculumUnits > 0) (completedUnits.toFloat() / totalCurriculumUnits.toFloat()) else 0f

    val confidencePace = when {
        state.studentConfidence <= 3.0 -> "Lighter Pace (recommends 12–15 units/term)"
        state.studentConfidence <= 7.0 -> "Standard Pace (recommends 18–21 units/term)"
        else -> "Accelerated Pace (handles intensive 23–26 units/term)"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Ocean-Blue Hero Card with Circular Progress Gauge & Aqua Breakdown Tiles
        Card(
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                OceanSkyLight,
                                OceanBlueMid,
                                OceanNavyDark,
                                OceanNavyDeep
                            )
                        )
                    )
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Welcome, ${state.student?.studentName ?: "Student"}!",
                    fontSize = if (isSenior) 22.sp else 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${state.student?.degreeProgram ?: "BS Fisheries"} • ${state.student?.curriculumVersion ?: "AY 2025–2026"}",
                    fontSize = if (isSenior) 14.sp else 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Circular Progress Ring (matching Hydrate 40% of 2000 ml circular gauge)
                Box(
                    modifier = Modifier
                        .size(if (isSenior) 156.dp else 144.dp)
                        .background(Color.White.copy(alpha = 0.14f), CircleShape)
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            progress = { progressPct.coerceIn(0.04f, 1f) },
                            color = OceanSkyLight,
                            trackColor = Color(0xFFD6E6FA),
                            strokeWidth = 10.dp,
                            modifier = Modifier.fillMaxSize()
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${(progressPct * 100).toInt()}%",
                                fontSize = if (isSenior) 28.sp else 25.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = OceanNavyDark
                            )
                            Text(
                                text = "of $totalCurriculumUnits units",
                                fontSize = if (isSenior) 12.sp else 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = OnSurfaceTextSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Icon(
                    imageVector = Icons.Outlined.School,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$completedUnits units completed",
                    fontSize = if (isSenior) 14.sp else 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "Curriculum Completion Summary",
                    fontSize = if (isSenior) 13.sp else 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.8f)
                )

                Spacer(modifier = Modifier.height(16.dp))

                // 3 Aqua Stat Tiles (Passed, Taking, Remaining) matching the 3 cyan tiles in reference
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = OceanAquaTile.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Verified,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${completedCourses.size} Passed",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = if (isSenior) 13.5.sp else 12.5.sp,
                                color = Color.White,
                                maxLines = 1
                            )
                            Text(
                                text = "$completedUnits Units",
                                fontSize = if (isSenior) 11.5.sp else 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = OceanAquaTile.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PendingActions,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${inProgressCourses.size} Taking",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = if (isSenior) 13.5.sp else 12.5.sp,
                                color = Color.White,
                                maxLines = 1
                            )
                            Text(
                                text = "$inProgressUnits Units",
                                fontSize = if (isSenior) 11.5.sp else 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = OceanAquaTile.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.HourglassBottom,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${remainingCourses.size} Left",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = if (isSenior) 13.5.sp else 12.5.sp,
                                color = Color.White,
                                maxLines = 1
                            )
                            Text(
                                text = "${totalCurriculumUnits - completedUnits} Units",
                                fontSize = if (isSenior) 11.5.sp else 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
            }
        }

        // Certificate of Registration (COR) Quick-Scan Card
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.2.dp, OceanSkyLight.copy(alpha = 0.45f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onScanCorClick() }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(
                                Brush.linearGradient(listOf(OceanSkyLight, OceanBlueMid)),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Scan Certificate of Registration (COR)",
                            fontSize = if (isSenior) 15.5.sp else 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = OceanNavyDark
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Import enrolled subjects, section, schedule & rooms",
                            fontSize = if (isSenior) 12.5.sp else 11.5.sp,
                            color = OnSurfaceTextSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onScanCorClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = OceanBlueMid),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Text(
                        text = "Scan",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }

        // SMART SEMESTER PLANNER HERO SECTION (Primary Application Feature)
        val plannerResult = state.smartPlannerResult
        if (plannerResult != null) {
            val activePlan = plannerResult.activePlan
            val (workloadBadgeBg, workloadBadgeColor) = when (activePlan.workloadClassification) {
                WorkloadClassification.BALANCED -> Pair(com.courseadvisor.presentation.theme.StatusPassedBg, com.courseadvisor.presentation.theme.StatusPassed)
                WorkloadClassification.CHALLENGING -> Pair(com.courseadvisor.presentation.theme.StatusCurrentlyTakingBg, com.courseadvisor.presentation.theme.StatusCurrentlyTaking)
                WorkloadClassification.OVERLOAD_RISK -> Pair(com.courseadvisor.presentation.theme.StatusDangerBg, com.courseadvisor.presentation.theme.StatusDanger)
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.5.dp, MainColorBlue.copy(alpha = 0.5f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header with Sparkle and Primary Tag
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .background(MainColorBlue.copy(alpha = 0.12f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = MainColorBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Smart Semester Planner",
                                    fontSize = if (isSenior) 17.5.sp else 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Target Grad: ${state.targetGraduationYear} • ${plannerResult.currentStanding}",
                                    fontSize = if (isSenior) 12.5.sp else 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = workloadBadgeBg
                                ) {
                                    Text(
                                        text = activePlan.workloadClassification.label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = workloadBadgeColor,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                    }

                    // 3 Alternative Plan Switcher Tabs
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            Triple(PlanType.BALANCED, "Balanced", "${plannerResult.balancedPlan.totalSemesters} Sem"),
                            Triple(PlanType.FASTEST, "Fastest", "${plannerResult.fastestPlan.totalSemesters} Sem"),
                            Triple(PlanType.LIGHT, "Light Load", "${plannerResult.lightPlan.totalSemesters} Sem")
                        ).forEach { (type, label, terms) ->
                            val isSelected = state.selectedPlanType == type
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) MainColorBlue else MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onSelectPlanType(type) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = terms,
                                        fontSize = 10.5.sp,
                                        color = if (isSelected) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Active Plan Metrics Snapshot
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFF1F5F9),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Estimated Completion",
                                    fontSize = 11.sp,
                                    color = OnSurfaceTextSecondary
                                )
                                Text(
                                    text = activePlan.estimatedGraduationDate.substringBefore("(").trim(),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = OnSurfaceText
                                )
                            }
                            Column {
                                Text(
                                    text = "Average Pace",
                                    fontSize = 11.sp,
                                    color = OnSurfaceTextSecondary
                                )
                                Text(
                                    text = "${String.format("%.1f", activePlan.averageCreditsPerTerm)} Units/term",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = OnSurfaceText
                                )
                            }
                            Column {
                                Text(
                                    text = "Stress Rating",
                                    fontSize = 11.sp,
                                    color = OnSurfaceTextSecondary
                                )
                                Text(
                                    text = "${activePlan.averageStressScore.toInt()}%",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = workloadBadgeColor
                                )
                            }
                        }
                    }

                    // Upcoming Recommended Semester Preview
                    val nextSemester = activePlan.roadmap.semesters.firstOrNull()
                    if (nextSemester != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Recommended Next Semester: ${nextSemester.title} (${nextSemester.totalCredits} Units)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                nextSemester.courses.take(3).forEach { pc ->
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MainColorBlue.copy(alpha = 0.08f),
                                        border = BorderStroke(0.8.dp, MainColorBlue.copy(alpha = 0.25f)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(modifier = Modifier.padding(6.dp)) {
                                            Text(
                                                text = pc.course.code,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MainColorBlue,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = "${pc.course.totalUnits}u • Diff ${pc.estimatedDifficulty.toInt()}",
                                                fontSize = 9.5.sp,
                                                color = OnSurfaceTextSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Main Action Button
                    Button(
                        onClick = onOpenSmartPlanner,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MainColorBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Open Smart Planner & Compare All Plans",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = Color.White
                        )
                    }
                }
            }
        }

        // Student Confidence Assessment Slider (1-10) with Step Buttons for Seniors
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
                        text = "Academic Confidence",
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
                            text = "${state.studentConfidence.toInt()} / 10",
                            fontSize = if (isSenior) 16.sp else 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Controls Mamdani fuzzy inference to adjust recommended semester workloads.",
                    fontSize = if (isSenior) 14.sp else 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(6.dp))

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = "Pace: $confidencePace",
                        fontSize = if (isSenior) 13.sp else 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TealAccent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Slider with Plus and Minus Buttons (Crucial for seniors & fine-motor accessibility)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedIconButton(
                        onClick = {
                            val next = (state.studentConfidence - 1.0).coerceAtLeast(1.0)
                            onConfidenceChange(next)
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CharcoalCardBorder),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = "Decrease confidence",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Slider(
                        value = state.studentConfidence.toFloat(),
                        onValueChange = { onConfidenceChange(it.toDouble()) },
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
                            val next = (state.studentConfidence + 1.0).coerceAtMost(10.0)
                            onConfidenceChange(next)
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CharcoalCardBorder),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Increase confidence",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Stress Meter
        state.globalFuzzyResult?.let { fuzzy ->
            StressMeter(
                stressScore = fuzzy.stressScore,
                category = fuzzy.stressCategory,
                recommendedCredits = fuzzy.recommendedCreditHours,
                workloadClassification = fuzzy.workloadClassification
            )
            WorkloadAssessmentCard(fuzzy, "Next planned semester")
        }

        // Roadmap CTA Button (Accessible 52dp height)
        Button(
            onClick = onGenerateRoadmapClick,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isSenior) 54.dp else 50.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "View Personalized Academic Roadmap",
                    fontSize = if (isSenior) 16.sp else 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Next Recommended Subjects
        Text(
            text = "Next Priority Subjects",
            fontSize = if (isSenior) 19.sp else 17.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface
        )

        val nextSubjects = state.currentRoadmap?.semesters?.firstOrNull()?.courses.orEmpty().take(3)
        if (nextSubjects.isEmpty()) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, CharcoalCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.School,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "All priority subjects up to date or no pending courses for the immediate term.",
                        fontSize = if (isSenior) 15.sp else 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            nextSubjects.forEach { planned ->
                CourseCard(
                    course = planned.course,
                    status = state.courseStatusMap[planned.course.code] ?: CourseStatus.NOT_TAKEN,
                    onStatusChange = { onStatusChange(planned.course.code, it) },
                    onClick = { onCourseClick(planned.course) }
                )
            }
        }
    }
}

