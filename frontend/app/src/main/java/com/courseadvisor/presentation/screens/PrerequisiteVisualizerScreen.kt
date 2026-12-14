package com.courseadvisor.presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.courseadvisor.core.graph.PrerequisiteResolution
import com.courseadvisor.core.model.Course
import com.courseadvisor.core.model.CourseStatus
import com.courseadvisor.presentation.theme.CharcoalCardBorder
import com.courseadvisor.presentation.theme.LocalSeniorMode
import com.courseadvisor.presentation.theme.PurplePrimary
import com.courseadvisor.presentation.theme.StatusCompleted
import com.courseadvisor.presentation.theme.StatusCompletedBg
import com.courseadvisor.presentation.theme.StatusInProgress
import com.courseadvisor.presentation.theme.StatusInProgressBg
import com.courseadvisor.presentation.theme.StatusNotTaken
import com.courseadvisor.presentation.theme.StatusNotTakenBg
import com.courseadvisor.presentation.viewmodel.MainUiState

@Composable
fun PrerequisiteVisualizerScreen(
    state: MainUiState,
    onCourseSelect: (Course) -> Unit,
    modifier: Modifier = Modifier
) {
    val seniorMode = LocalSeniorMode.current
    var selectedTargetCode by remember { mutableStateOf(state.selectedTargetCourseCode ?: "FIS199") }
    val targetCourse = state.courses.firstOrNull { it.code == selectedTargetCode }

    val graphEngine = remember(state.courses) {
        com.courseadvisor.core.graph.PrerequisiteGraphEngine(state.courses)
    }

    val resolution: PrerequisiteResolution? = remember(selectedTargetCode, state.courseStatusMap) {
        graphEngine.resolvePrerequisites(selectedTargetCode, state.courseStatusMap)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(if (seniorMode) 20.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Prerequisite Visualizer",
                style = if (seniorMode) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Inspect prerequisite DAG relationships backward from your target goal.",
                style = if (seniorMode) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))

            // Course Selector
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, CharcoalCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(if (seniorMode) 16.dp else 12.dp)) {
                    Text(
                        text = "Target Milestone Course:",
                        style = if (seniorMode) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("FIS199", "FIS198", "FIS197", "FIS141", "FIS125").forEach { quickCode ->
                            val isSelected = selectedTargetCode == quickCode
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) PurplePrimary else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, if (isSelected) PurplePrimary else CharcoalCardBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = if (seniorMode) 48.dp else 40.dp)
                                    .clickable { selectedTargetCode = quickCode }
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = quickCode,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = if (seniorMode) 14.sp else 12.sp,
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Target Summary Card
        item {
            targetCourse?.let { target ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    border = BorderStroke(1.dp, CharcoalCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Target Node: ${target.code} — ${target.title}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Curriculum: ${target.curriculumTerm.displayName} • ${target.totalUnits} Units",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        val targetStatus = state.courseStatusMap[target.code] ?: CourseStatus.NOT_TAKEN
                        val isEligible = resolution?.isEligibleNow ?: false
                        val targetLabel = when {
                            targetStatus == CourseStatus.COMPLETED -> "Completed"
                            targetStatus == CourseStatus.IN_PROGRESS -> "Currently enrolled"
                            isEligible -> "Available to take"
                            else -> "Locked · prerequisites incomplete"
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isEligible || targetStatus == CourseStatus.COMPLETED) StatusCompletedBg else StatusNotTakenBg
                        ) {
                            Text(
                                text = targetLabel,
                                color = if (isEligible || targetStatus == CourseStatus.COMPLETED) StatusCompleted else Color(0xFFC62828),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        if (!isEligible && targetStatus == CourseStatus.NOT_TAKEN) {
                            val missing = target.prerequisites.filter { state.courseStatusMap[it] != CourseStatus.COMPLETED }
                            if (missing.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Complete first: ${missing.joinToString()}",
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        val targetIssue = state.academicRoadblocks.issues.firstOrNull { it.affectedCourseCode == target.code }
                        targetIssue?.let {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Roadblock: ${it.title}. ${it.recommendedSolution}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }

        // Prerequisite Graph Pipeline
        resolution?.let { res ->
            item {
                Text(
                    text = "Prerequisite Dependency Layers (Backward Chaining Stack)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Directed arrows indicate requirements flowing towards $selectedTargetCode.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (res.requiredCourseCodes.isEmpty()) {
                item {
                    Text(
                        text = "This course does not require any prerequisites.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                items(res.requiredCourseCodes) { code ->
                    val course = state.courses.firstOrNull { it.code == code }
                    val status = state.courseStatusMap[code] ?: CourseStatus.NOT_TAKEN
                    val (statusColor, statusBg, statusText) = when (status) {
                        CourseStatus.COMPLETED -> Triple(StatusCompleted, StatusCompletedBg, "Completed ✓")
                        CourseStatus.IN_PROGRESS -> Triple(StatusInProgress, StatusInProgressBg, "Enrolled ⏳")
                        CourseStatus.NOT_TAKEN -> Triple(StatusNotTaken, StatusNotTakenBg, "Incomplete ❌")
                    }

                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, CharcoalCardBorder),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { course?.let { onCourseSelect(it) } }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .background(statusColor, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = code,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = course?.title ?: "",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = statusBg
                            ) {
                                Text(
                                    text = statusText,
                                    color = statusColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
