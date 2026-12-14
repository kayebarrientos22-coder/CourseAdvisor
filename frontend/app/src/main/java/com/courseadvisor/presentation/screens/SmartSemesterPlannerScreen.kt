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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.courseadvisor.core.planner.PlanType
import com.courseadvisor.core.planner.PlannedCourse
import com.courseadvisor.core.planner.PlannedSemester
import com.courseadvisor.core.planner.SmartPlanAlternative
import com.courseadvisor.core.planner.WorkloadClassification
import com.courseadvisor.presentation.theme.CharcoalBackground
import com.courseadvisor.presentation.theme.CharcoalCardBorder
import com.courseadvisor.presentation.theme.CharcoalSurface
import com.courseadvisor.presentation.theme.CharcoalSurfaceContainer
import com.courseadvisor.presentation.theme.LocalSeniorMode
import com.courseadvisor.presentation.theme.MainColorBlue
import com.courseadvisor.presentation.theme.MainColorBlueContainer
import com.courseadvisor.presentation.theme.MainColorOnBlueContainer
import com.courseadvisor.presentation.theme.OnSurfaceText
import com.courseadvisor.presentation.theme.OnSurfaceTextSecondary
import com.courseadvisor.presentation.theme.PurplePrimary
import com.courseadvisor.presentation.theme.StatusCurrentlyTaking
import com.courseadvisor.presentation.theme.StatusCurrentlyTakingBg
import com.courseadvisor.presentation.theme.StatusCurrentlyTakingBorder
import com.courseadvisor.presentation.theme.StatusDanger
import com.courseadvisor.presentation.theme.StatusDangerBg
import com.courseadvisor.presentation.theme.StatusDangerBorder
import com.courseadvisor.presentation.theme.StatusPassed
import com.courseadvisor.presentation.theme.StatusPassedBg
import com.courseadvisor.presentation.theme.StatusPassedBorder
import com.courseadvisor.presentation.theme.TealAccent
import com.courseadvisor.presentation.components.WorkloadAssessmentCard
import com.courseadvisor.presentation.viewmodel.MainUiState
import com.courseadvisor.presentation.viewmodel.MainViewModel

@Composable
fun SmartSemesterPlannerScreen(
    state: MainUiState,
    viewModel: MainViewModel,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val seniorMode = LocalSeniorMode.current
    val result = state.smartPlannerResult
    val selectedType = state.selectedPlanType
    val workloadConfidence = listOf("Math & Statistics", "Biological Sciences", "Fisheries & Technical Subjects")
        .map { state.foundationConfidence[it] ?: state.studentConfidence }.average()

    var showPreferences by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // 1. Top Bar
        Surface(
            color = Color.White,
            shadowElevation = 3.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MainColorBlue
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = MainColorBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Smart Semester Planner",
                                fontSize = if (seniorMode) 19.sp else 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = OnSurfaceText,
                                maxLines = 1
                            )
                        }
                        Text(
                            text = "Intelligent automated schedule generator",
                            fontSize = if (seniorMode) 12.5.sp else 11.5.sp,
                            color = OnSurfaceTextSecondary,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                OutlinedButton(
                    onClick = { showPreferences = !showPreferences },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MainColorBlue.copy(alpha = 0.5f)),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Psychology,
                        contentDescription = null,
                        tint = MainColorBlue,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (showPreferences) "Hide Goals" else "Adjust Goals",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MainColorBlue
                    )
                }
            }
        }

        // Main Scrollable Area
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Preferences Card (Collapsible)
            AnimatedVisibility(visible = showPreferences) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, CharcoalCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Academic Goals & Workload Preferences",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = OnSurfaceText
                            )
                            IconButton(onClick = { viewModel.regenerateSmartPlans() }, modifier = Modifier.size(28.dp)) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Regenerate",
                                    tint = MainColorBlue
                                )
                            }
                        }

                        // Confidence Slider
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Student Confidence Level",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = OnSurfaceTextSecondary
                                )
                                Text(
                                    text = "${String.format("%.1f", state.studentConfidence)} / 10.0 (${getConfidenceLabel(state.studentConfidence)})",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MainColorBlue
                                )
                            }
                            Slider(
                                value = state.studentConfidence.toFloat(),
                                onValueChange = { viewModel.setStudentConfidence(it.toDouble()) },
                                valueRange = 1f..10f,
                                steps = 17,
                                colors = SliderDefaults.colors(
                                    thumbColor = MainColorBlue,
                                    activeTrackColor = MainColorBlue
                                )
                            )
                        }
                        Text("Confidence is self-reported and is not a measure of ability.", style = MaterialTheme.typography.bodySmall, color = OnSurfaceTextSecondary)
                        Text("Confidence in foundational subjects", fontWeight = FontWeight.SemiBold, color = OnSurfaceText)
                        listOf("Math & Statistics", "Biological Sciences", "Fisheries & Technical Subjects").forEach { area ->
                            val rating = state.foundationConfidence[area] ?: state.studentConfidence
                            Column {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(area, fontSize = 12.sp, color = OnSurfaceTextSecondary)
                                    Text("${rating.toInt()}/10", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Slider(value = rating.toFloat(), onValueChange = { viewModel.setFoundationConfidence(area, it.toDouble()) }, valueRange = 1f..10f, steps = 8)
                            }
                        }

                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            androidx.compose.material3.Checkbox(
                                checked = state.availableStudyHours != null,
                                onCheckedChange = { viewModel.setAvailableStudyHours(if (it) 20.0 else null) }
                            )
                            Text("Include my available study hours (optional)")
                        }
                        state.availableStudyHours?.let { hours ->
                            Text("Available: ${hours.toInt()} hours per week")
                            Slider(value = hours.toFloat(), onValueChange = { viewModel.setAvailableStudyHours(it.toDouble()) }, valueRange = 0f..80f)
                        }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            androidx.compose.material3.Checkbox(
                                checked = state.includePersonalCommitments,
                                onCheckedChange = { viewModel.setIncludePersonalCommitments(it) }
                            )
                            Text("Include optional weekly commitments")
                        }
                        if (state.includePersonalCommitments) {
                            Text("Commitment time: ${state.commitmentHours.toInt()} hours per week")
                            Slider(value = state.commitmentHours.toFloat(), onValueChange = { viewModel.setCommitmentHours(it.toDouble()) }, valueRange = 0f..80f)
                            Text("Used only to estimate your remaining study time; not saved to your profile.", style = MaterialTheme.typography.bodySmall, color = OnSurfaceTextSecondary)
                        }
                        val currentTerm = result?.getPlan(selectedType)?.roadmap?.semesters?.firstOrNull()
                        if (currentTerm != null && currentTerm.totalCredits > currentTerm.fuzzyStress.recommendedCreditHours) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                androidx.compose.material3.Checkbox(
                                    checked = state.keepRecommendedWorkloadOverride,
                                    onCheckedChange = { viewModel.setKeepRecommendedWorkloadOverride(it) }
                                )
                                Text("Keep this plan above the recommended workload")
                            }
                            if (state.keepRecommendedWorkloadOverride) Text(
                                "This keeps your proposed schedule and does not waive institutional credit limits or prerequisite rules.",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        // Target Graduation Year
                        Column {
                            Text(
                                text = "Target Graduation Year",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = OnSurfaceTextSecondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(2027, 2028, 2029, 2030).forEach { year ->
                                    val isSelected = state.targetGraduationYear == year
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { viewModel.setTargetGraduationYear(year) },
                                        label = { Text("$year", fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MainColorBlue,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                        }

                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            androidx.compose.material3.Checkbox(
                                checked = state.confirmedOfferingsOnly,
                                onCheckedChange = { viewModel.setConfirmedOfferingsOnly(it) }
                            )
                            Column {
                                Text("Use confirmed offerings only", fontWeight = FontWeight.SemiBold)
                                Text("Unconfirmed subjects stay out of these alternatives.", style = MaterialTheme.typography.bodySmall, color = OnSurfaceTextSecondary)
                            }
                        }

                        Button(
                            onClick = { viewModel.regenerateSmartPlans() },
                            colors = ButtonDefaults.buttonColors(containerColor = MainColorBlue),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                        ) {
                            if (state.isSmartPlannerGenerating) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Recalculating...", fontSize = 13.sp)
                            } else {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Recalculate 3 Plans", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (result == null) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, CharcoalCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = MainColorBlue)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Analyzing curriculum DAG and fuzzy workload rules...",
                            fontSize = 13.5.sp,
                            color = OnSurfaceTextSecondary
                        )
                    }
                }
            } else {
                // 2. Academic Progress Banner
                AcademicStandingBanner(result = result, seniorMode = seniorMode)

                // 3. Three Alternative Plan Selectors
                Text(
                    text = "Generated Schedule Alternatives",
                    fontSize = if (seniorMode) 16.sp else 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = OnSurfaceText
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PlanAlternativeTab(
                        title = "Balanced",
                        subtitle = "${result.balancedPlan.totalSemesters} Terms",
                        classification = result.balancedPlan.workloadClassification,
                        isSelected = selectedType == PlanType.BALANCED,
                        onClick = { viewModel.selectSmartPlanType(PlanType.BALANCED) },
                        modifier = Modifier.weight(1f)
                    )
                    PlanAlternativeTab(
                        title = "Fastest",
                        subtitle = "${result.fastestPlan.totalSemesters} Terms",
                        classification = result.fastestPlan.workloadClassification,
                        isSelected = selectedType == PlanType.FASTEST,
                        onClick = { viewModel.selectSmartPlanType(PlanType.FASTEST) },
                        modifier = Modifier.weight(1f)
                    )
                    PlanAlternativeTab(
                        title = "Light Load",
                        subtitle = "${result.lightPlan.totalSemesters} Terms",
                        classification = result.lightPlan.workloadClassification,
                        isSelected = selectedType == PlanType.LIGHT,
                        onClick = { viewModel.selectSmartPlanType(PlanType.LIGHT) },
                        modifier = Modifier.weight(1f)
                    )
                }

                // 4. Detailed Plan Overview Card
                val currentAlt = result.getPlan(selectedType)
                PlanOverviewCard(
                    plan = currentAlt,
                    targetYear = state.targetGraduationYear,
                    seniorMode = seniorMode
                )

                // 5. Semester-by-Semester Roadmap
                Text(
                    text = "Recommended Semester Schedules",
                    fontSize = if (seniorMode) 16.sp else 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = OnSurfaceText
                )

                currentAlt.roadmap.semesters.forEach { semester ->
                    PlannedSemesterCard(
                        semester = semester,
                        seniorMode = seniorMode,
                        confidence = workloadConfidence
                    )
                }
            }
        }

        // Bottom Action Bar
        Surface(
            color = Color.White,
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CharcoalCardBorder),
                    modifier = Modifier
                        .weight(0.35f)
                        .height(48.dp)
                ) {
                    Text("Close", fontWeight = FontWeight.SemiBold, color = OnSurfaceText)
                }

                Button(
                    onClick = { viewModel.applyAndSaveSelectedPlan() },
                    enabled = !state.isSavingSmartPlan && result != null,
                    colors = ButtonDefaults.buttonColors(containerColor = MainColorBlue),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(0.65f)
                        .height(48.dp)
                ) {
                    if (state.isSavingSmartPlan) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Saving to Database...", color = Color.White, fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Apply & Save Schedule", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun AcademicStandingBanner(
    result: com.courseadvisor.core.planner.SmartSemesterPlannerResult,
    seniorMode: Boolean
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MainColorBlueContainer.copy(alpha = 0.5f)),
        border = BorderStroke(1.dp, MainColorBlue.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${result.studentName} • ${result.degreeProgram}",
                        fontSize = if (seniorMode) 14.5.sp else 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MainColorOnBlueContainer
                    )
                    Text(
                        text = "Current: ${result.currentYearLevel}, ${result.currentSemester} • ${result.currentStanding}",
                        fontSize = if (seniorMode) 12.5.sp else 11.5.sp,
                        color = OnSurfaceTextSecondary
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, MainColorBlue.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = "${(result.progressPercentage * 100).toInt()}% Done",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MainColorBlue,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { result.progressPercentage },
                color = MainColorBlue,
                trackColor = Color.White.copy(alpha = 0.7f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ProgressMiniStat(label = "Completed", value = "${result.completedCredits} u")
                ProgressMiniStat(label = "Enrolled (COR)", value = "${result.enrolledCredits} u", highlight = true)
                ProgressMiniStat(label = "Remaining", value = "${result.remainingCredits} u")
                ProgressMiniStat(label = "Total Degree", value = "${result.totalDegreeCredits} u")
            }
        }
    }
}

@Composable
fun ProgressMiniStat(label: String, value: String, highlight: Boolean = false) {
    Column {
        Text(text = label, fontSize = 10.5.sp, color = OnSurfaceTextSecondary)
        Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (highlight) StatusCurrentlyTaking else OnSurfaceText
        )
    }
}

@Composable
fun PlanAlternativeTab(
    title: String,
    subtitle: String,
    classification: WorkloadClassification,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = if (isSelected) MainColorBlue else CharcoalCardBorder
    val containerColor = if (isSelected) MainColorBlue.copy(alpha = 0.08f) else Color.White

    val (badgeBg, badgeColor, badgeLabel) = when (classification) {
        WorkloadClassification.BALANCED -> Triple(StatusPassedBg, StatusPassed, "Balanced")
        WorkloadClassification.CHALLENGING -> Triple(StatusCurrentlyTakingBg, StatusCurrentlyTaking, "Challenging")
        WorkloadClassification.OVERLOAD_RISK -> Triple(StatusDangerBg, StatusDanger, "Overload Risk")
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
        modifier = modifier.clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold,
                color = if (isSelected) MainColorBlue else OnSurfaceText,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 11.5.sp,
                color = OnSurfaceTextSecondary,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = badgeBg
            ) {
                Text(
                    text = badgeLabel,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = badgeColor,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
fun PlanOverviewCard(
    plan: SmartPlanAlternative,
    targetYear: Int,
    seniorMode: Boolean
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, CharcoalCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = plan.title,
                        fontSize = if (seniorMode) 17.sp else 15.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = OnSurfaceText
                    )
                    Text(
                        text = plan.tagline,
                        fontSize = 12.sp,
                        color = OnSurfaceTextSecondary
                    )
                }

                val (badgeBg, badgeColor) = when (plan.workloadClassification) {
                    WorkloadClassification.BALANCED -> Pair(StatusPassedBg, StatusPassed)
                    WorkloadClassification.CHALLENGING -> Pair(StatusCurrentlyTakingBg, StatusCurrentlyTaking)
                    WorkloadClassification.OVERLOAD_RISK -> Pair(StatusDangerBg, StatusDanger)
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeBg,
                    modifier = Modifier.padding(start = 8.dp)
                ) {
                    Text(
                        text = plan.workloadClassification.label,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            HorizontalDivider(color = CharcoalCardBorder)

            // Metrics Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricColumn(title = "Estimated Graduation", value = plan.estimatedGraduationDate.substringBefore("(").trim())
                MetricColumn(title = "Total Terms", value = "${plan.totalSemesters} Semesters")
                MetricColumn(title = "Avg Load", value = "${String.format("%.1f", plan.averageCreditsPerTerm)} u/term")
                MetricColumn(title = "Stress Rating", value = "${plan.averageStressScore.toInt()}%")
            }

            val hardCount = plan.roadmap.semesters.sumOf { term -> term.courses.count { it.estimatedDifficulty >= 7.0 } }
            val averageStudyHours = plan.roadmap.semesters.map { it.fuzzyStress.estimatedWeeklyStudyHours }.average().takeIf { !it.isNaN() } ?: 0.0
            Text("${plan.roadmap.semesters.sumOf { it.totalCredits }} planned credits · $hardCount demanding subject placements · about ${averageStudyHours.toInt()} study hours/week per planned term", style = MaterialTheme.typography.bodySmall)

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFFF1F5F9),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = MainColorBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = plan.suitabilityDescription,
                        fontSize = 12.sp,
                        color = OnSurfaceText
                    )
                }
            }
        }
    }
}

@Composable
fun MetricColumn(title: String, value: String) {
    Column {
        Text(text = title, fontSize = 10.5.sp, color = OnSurfaceTextSecondary)
        Text(text = value, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = OnSurfaceText)
    }
}

@Composable
fun PlannedSemesterCard(
    semester: PlannedSemester,
    seniorMode: Boolean,
    confidence: Double = 7.0
) {
    var expanded by remember { mutableStateOf(true) }

    val (stressBadgeColor, stressBadgeBg, stressLabel) = when (semester.fuzzyStress.workloadClassification) {
        com.courseadvisor.core.fuzzy.WorkloadClassification.BALANCED -> Triple(StatusPassed, StatusPassedBg, "Balanced")
        com.courseadvisor.core.fuzzy.WorkloadClassification.CHALLENGING -> Triple(StatusCurrentlyTaking, StatusCurrentlyTakingBg, "Challenging")
        com.courseadvisor.core.fuzzy.WorkloadClassification.HIGH -> Triple(StatusDanger, StatusDangerBg, "High Workload")
        com.courseadvisor.core.fuzzy.WorkloadClassification.OVERLOAD_RISK -> Triple(StatusDanger, StatusDangerBg, "Overload Risk")
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, CharcoalCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = semester.title,
                        fontSize = if (seniorMode) 15.sp else 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = OnSurfaceText
                    )
                    Text(
                        text = "${semester.courses.size} subjects • ${semester.totalCredits} credit units",
                        fontSize = 12.sp,
                        color = OnSurfaceTextSecondary
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = stressBadgeBg
                    ) {
                        Text(
                            text = "$stressLabel (${semester.fuzzyStress.stressScore.toInt()}%)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = stressBadgeColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = OnSurfaceTextSecondary
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = CharcoalCardBorder)

                    WorkloadAssessmentCard(semester.fuzzyStress, semester.title)

                    Text(
                        text = semester.explanation,
                        fontSize = 11.5.sp,
                        color = OnSurfaceTextSecondary,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )

                    semester.courses.forEach { plannedCourse ->
                        PlannedSubjectRow(
                            plannedCourse = plannedCourse,
                            seniorMode = seniorMode,
                            confidence = confidence
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PlannedSubjectRow(
    plannedCourse: PlannedCourse,
    seniorMode: Boolean,
    confidence: Double
) {
    val course = plannedCourse.course

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, CharcoalCardBorder.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MainColorBlue.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = course.code,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MainColorBlue,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = course.title,
                        fontSize = if (seniorMode) 13.5.sp else 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = OnSurfaceText,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = "${course.totalUnits} Units",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MainColorBlue,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Transparent explanation why this subject is recommended here
            Text(
                text = "Reason: ${plannedCourse.recommendationReason}",
                fontSize = 11.sp,
                color = Color(0xFF475569),
                lineHeight = 15.sp
            )
            Text(
                text = "Difficulty ${plannedCourse.estimatedDifficulty.toInt()}/10 · about ${course.totalUnits * 2} study hours/week · confidence ${confidence.toInt()}/10",
                fontSize = 10.5.sp,
                color = OnSurfaceTextSecondary
            )
            val offeringStatus = plannedCourse.offeringStatus ?: com.courseadvisor.core.model.OfferingStatus.UNCONFIRMED
            val offeringColor = when (offeringStatus) {
                com.courseadvisor.core.model.OfferingStatus.SCHEDULED -> StatusPassed
                com.courseadvisor.core.model.OfferingStatus.UNCONFIRMED -> StatusCurrentlyTaking
                com.courseadvisor.core.model.OfferingStatus.UNAVAILABLE -> StatusDanger
            }
            Text(
                text = "Prerequisites: eligible · Offering: ${offeringStatus.displayName}${plannedCourse.offeringAcademicYear?.let { " · AY $it ${plannedCourse.offeringSemester.orEmpty()}" }.orEmpty()}",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = offeringColor
            )
            Text(plannedCourse.offeringNote ?: "Offering must be confirmed before treating this placement as scheduled.", fontSize = 10.sp, color = OnSurfaceTextSecondary)

            if (course.prerequisites.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Prereq: ",
                        fontSize = 10.5.sp,
                        color = OnSurfaceTextSecondary,
                        fontWeight = FontWeight.Medium
                    )
                    course.prerequisites.forEach { p ->
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color(0xFFE2E8F0),
                            modifier = Modifier.padding(end = 4.dp)
                        ) {
                            Text(
                                text = p,
                                fontSize = 10.sp,
                                color = Color(0xFF334155),
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun getConfidenceLabel(confidence: Double): String {
    return when {
        confidence < 4.0 -> "Cautious"
        confidence <= 7.0 -> "Moderate"
        else -> "Confident"
    }
}
