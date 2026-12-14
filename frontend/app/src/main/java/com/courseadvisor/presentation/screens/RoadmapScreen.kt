package com.courseadvisor.presentation.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.courseadvisor.core.model.Course
import com.courseadvisor.core.planner.AcademicRoadmap
import com.courseadvisor.core.planner.MoveCheck
import com.courseadvisor.core.planner.PlannedCourse
import com.courseadvisor.core.planner.PlannedSemester
import com.courseadvisor.presentation.components.StressMeter
import com.courseadvisor.presentation.theme.CharcoalCardBorder
import com.courseadvisor.presentation.theme.CharcoalSurface
import com.courseadvisor.presentation.theme.CharcoalSurfaceContainer
import com.courseadvisor.presentation.theme.PurplePrimary
import com.courseadvisor.presentation.theme.StatusPassed
import com.courseadvisor.presentation.theme.StatusPassedBg
import com.courseadvisor.presentation.theme.TealAccent
import com.courseadvisor.presentation.util.ShareHelper
import com.courseadvisor.presentation.viewmodel.MainUiState

@Composable
fun RoadmapScreen(
    state: MainUiState,
    onCourseClick: (Course) -> Unit,
    onRegenerateClick: () -> Unit,
    onClearTargetClick: () -> Unit,
    onMoveCourse: (courseCode: String, targetTerm: Int) -> Boolean,
    getValidPlacements: (courseCode: String) -> List<MoveCheck>,
    onFinalizeAndShare: (passphrase: String) -> Result<String>,
    onSelectPlanType: (com.courseadvisor.core.planner.PlanType) -> Unit = {},
    onOpenAcademicPlans: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val roadmap = state.currentRoadmap
    var courseToMove by remember { mutableStateOf<PlannedCourse?>(null) }
    var showShareDialog by remember { mutableStateOf(false) }

    val isSenior = com.courseadvisor.presentation.theme.LocalSeniorMode.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Academic Roadmap",
                fontSize = if (isSenior) 24.sp else 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (state.selectedTargetCourseCode != null) {
                    "Goal: Complete prerequisites up to ${state.selectedTargetCourseCode}"
                } else {
                    "Goal: Complete Bachelor of Science in Fisheries (183 Units)"
                },
                fontSize = if (isSenior) 15.sp else 13.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val plannerRes = state.smartPlannerResult
            if (plannerRes != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        Triple(com.courseadvisor.core.planner.PlanType.BALANCED, "Balanced", "${plannerRes.balancedPlan.totalSemesters} Sem"),
                        Triple(com.courseadvisor.core.planner.PlanType.FASTEST, "Fastest", "${plannerRes.fastestPlan.totalSemesters} Sem"),
                        Triple(com.courseadvisor.core.planner.PlanType.LIGHT, "Light", "${plannerRes.lightPlan.totalSemesters} Sem")
                    ).forEach { (pType, pLabel, pTerms) ->
                        val isSel = state.selectedPlanType == pType
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSel) PurplePrimary else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (isSel) PurplePrimary else CharcoalCardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSelectPlanType(pType) }
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = pLabel,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.Bold,
                                    color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = pTerms,
                                    fontSize = 10.5.sp,
                                    color = if (isSel) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onRegenerateClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(if (isSenior) 52.dp else 48.dp)
                ) {
                    Text(
                        "Auto-Solve Roadmap",
                        fontSize = if (isSenior) 15.sp else 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (state.selectedTargetCourseCode != null) {
                    OutlinedButton(
                        onClick = onClearTargetClick,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CharcoalCardBorder),
                        modifier = Modifier.height(if (isSenior) 52.dp else 48.dp)
                    ) {
                        Text(
                            "Clear Goal",
                            fontSize = if (isSenior) 15.sp else 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (roadmap != null && roadmap.semesters.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(onClick = onOpenAcademicPlans, modifier = Modifier.fillMaxWidth()) {
                    Text("Manage & Compare Plan Versions (${state.savedAcademicPlans.size})")
                }
                Button(
                    onClick = { showShareDialog = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TealAccent,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isSenior) 52.dp else 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        modifier = Modifier.size(if (isSenior) 20.dp else 18.dp),
                        tint = Color.White
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Finalize & Share Plan with Advisor",
                        color = Color.White,
                        fontSize = if (isSenior) 15.sp else 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (roadmap == null || roadmap.semesters.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, CharcoalCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = roadmap?.statusSummary ?: "No pending courses required.",
                            fontSize = if (isSenior) 16.sp else 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        } else {
            // Summary Card
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    border = BorderStroke(1.dp, CharcoalCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${roadmap.totalTerms} Semesters Planned • ${roadmap.totalRemainingCredits} Remaining Units",
                                fontSize = if (isSenior) 16.sp else 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp)
                            )
                            if (state.isRoadmapManuallyAdjusted) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                                ) {
                                    Text(
                                        text = "Custom Sequence",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = roadmap.statusSummary,
                            fontSize = if (isSenior) 13.sp else 12.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            // Semesters List
            items(roadmap.semesters) { semester ->
                SemesterRoadmapCard(
                    semester = semester,
                    onCourseClick = onCourseClick,
                    onMoveCourse = { courseToMove = it }
                )
            }
        }
    }

    if (courseToMove != null) {
        val course = courseToMove!!
        val options = getValidPlacements(course.course.code)
        ReorderCourseDialog(
            plannedCourse = course,
            options = options,
            onDismiss = { courseToMove = null },
            onSelectTerm = { targetTerm ->
                val success = onMoveCourse(course.course.code, targetTerm)
                if (success) {
                    courseToMove = null
                    Toast.makeText(context, "Moved ${course.course.code} to Term $targetTerm", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    if (showShareDialog) {
        FinalizeAndShareDialog(
            onDismiss = { showShareDialog = false },
            onFinalize = { passphrase ->
                val result = onFinalizeAndShare(passphrase)
                result.onSuccess { sealed ->
                    showShareDialog = false
                    ShareHelper.shareEncryptedPayload(
                        context = context,
                        title = "CourseAdvisor Academic Roadmap",
                        payload = sealed,
                        suggestedFileName = "academic_plan_${state.student?.studentName?.replace(' ', '_') ?: "student"}.caplan"
                    )
                }.onFailure { err ->
                    Toast.makeText(context, err.message ?: "Could not finalize plan", Toast.LENGTH_LONG).show()
                }
            }
        )
    }
}

@Composable
fun SemesterRoadmapCard(
    semester: PlannedSemester,
    onCourseClick: (Course) -> Unit,
    onMoveCourse: (PlannedCourse) -> Unit,
    modifier: Modifier = Modifier
) {
    val isSenior = com.courseadvisor.presentation.theme.LocalSeniorMode.current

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
                    text = semester.title,
                    fontSize = if (isSenior) 18.sp else 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp)
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, PurplePrimary.copy(alpha = 0.3f))
                ) {
                    Text(
                        text = "${semester.totalCredits} Units",
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isSenior) 14.sp else 12.sp,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            // Stress meter for this semester
            StressMeter(
                stressScore = semester.fuzzyStress.stressScore,
                category = semester.fuzzyStress.stressCategory,
                recommendedCredits = semester.fuzzyStress.recommendedCreditHours,
                workloadClassification = semester.fuzzyStress.workloadClassification
            )

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Scheduled Courses (Tap ⇄ to reorder to another semester):",
                fontSize = if (isSenior) 14.sp else 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(6.dp))
            semester.courses.forEach { planned ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    border = BorderStroke(1.dp, CharcoalCardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onCourseClick(planned.course) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = "${planned.course.code} — ${planned.course.title}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (isSenior) 15.sp else 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                )
                                Text(
                                    text = "${planned.course.totalUnits}u",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontSize = if (isSenior) 15.sp else 13.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Reason: ${planned.recommendationReason}",
                                fontSize = if (isSenior) 13.sp else 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val offeringStatus = planned.offeringStatus ?: com.courseadvisor.core.model.OfferingStatus.UNCONFIRMED
                            Text(
                                text = "Prerequisites eligible · ${offeringStatus.displayName}${planned.offeringAcademicYear?.let { " · AY $it ${planned.offeringSemester.orEmpty()}" }.orEmpty()}",
                                fontSize = 10.sp,
                                color = when (offeringStatus) {
                                    com.courseadvisor.core.model.OfferingStatus.SCHEDULED -> MaterialTheme.colorScheme.primary
                                    com.courseadvisor.core.model.OfferingStatus.UNCONFIRMED -> MaterialTheme.colorScheme.tertiary
                                    com.courseadvisor.core.model.OfferingStatus.UNAVAILABLE -> MaterialTheme.colorScheme.error
                                }
                            )
                            Text(planned.offeringNote ?: "Confirm the offering before relying on this tentative placement.", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }

                        Spacer(modifier = Modifier.width(8.dp))
                        // Accessible 44dp hit area
                        IconButton(
                            onClick = { onMoveCourse(planned) },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.OpenWith,
                                contentDescription = "Reorder course to another semester",
                                tint = TealAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ReorderCourseDialog(
    plannedCourse: PlannedCourse,
    options: List<MoveCheck>,
    onDismiss: () -> Unit,
    onSelectTerm: (Int) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Reorder ${plannedCourse.course.code}")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Select a target term. The system validates prerequisite dependencies and re-scores term stress.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(options) { opt ->
                        val isAllowed = opt.allowed
                        Card(
                            shape = RoundedCornerShape(8.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isAllowed) CharcoalSurfaceContainer else Color(0xFF2B1A1A)
                            ),
                            border = BorderStroke(1.dp, if (isAllowed) CharcoalCardBorder else Color(0xFF782828)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = isAllowed) { onSelectTerm(opt.targetSemesterIndex) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Term ${opt.targetSemesterIndex}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = if (isAllowed) MaterialTheme.colorScheme.onSurface else com.courseadvisor.presentation.theme.StatusDanger
                                    )
                                    if (!isAllowed) {
                                        Text(
                                            text = opt.violations.firstOrNull() ?: "Prerequisite conflict",
                                            fontSize = 11.sp,
                                            color = com.courseadvisor.presentation.theme.StatusDanger
                                        )
                                    } else if (opt.warnings.isNotEmpty()) {
                                        Text(
                                            text = opt.warnings.first(),
                                            fontSize = 11.sp,
                                            color = Color(0xFFFFB74D)
                                        )
                                    } else {
                                        Text(
                                            text = "Prerequisites satisfied",
                                            fontSize = 11.sp,
                                            color = StatusPassed
                                        )
                                    }
                                }

                                Icon(
                                    imageVector = if (isAllowed) Icons.Default.Check else Icons.Default.Close,
                                    contentDescription = null,
                                    tint = if (isAllowed) StatusPassed else Color(0xFFEF5350),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun FinalizeAndShareDialog(
    onDismiss: () -> Unit,
    onFinalize: (passphrase: String) -> Unit
) {
    var passphrase by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Finalize & Share Academic Plan") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Encrypts your personalized roadmap with AES-256-GCM. Share the generated .caplan file with your Academic Advisor for review.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    label = { Text("Set Plan Passphrase (min 6 characters)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onFinalize(passphrase) },
                enabled = passphrase.length >= 6
            ) {
                Text("Encrypt & Share")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
