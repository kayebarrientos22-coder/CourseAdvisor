package com.courseadvisor.presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.courseadvisor.core.model.Course
import com.courseadvisor.core.model.CourseStatus
import com.courseadvisor.core.model.OfferingStatus
import com.courseadvisor.presentation.theme.CharcoalCardBorder
import com.courseadvisor.presentation.theme.CharcoalSurface
import com.courseadvisor.presentation.theme.TealAccent
import com.courseadvisor.presentation.viewmodel.MainUiState

@Composable
fun SubjectComparisonScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onAddToProposedSchedule: (String) -> Boolean,
    modifier: Modifier = Modifier
) {
    val electiveCourses = state.courses.filter { it.isMandatoryElective || it.electiveNotes?.contains("elective", ignoreCase = true) == true }.distinctBy { it.code }.sortedBy { it.code }
    val selectedCodes = remember { mutableStateListOf<String>() }
    var query by remember { mutableStateOf("") }
    val failedCodes = state.transcriptRecords.filter { rec ->
        val grade = rec.grade?.trim()?.lowercase().orEmpty()
        grade == "5" || grade == "5.0" || grade == "5.00" || grade == "f" || grade.contains("fail")
    }.map { it.courseId }.toSet()
    val selected = selectedCodes.mapNotNull { code -> state.courses.firstOrNull { it.code == code } }
    val eligible: (Course) -> Boolean = { course -> course.prerequisites.all { state.courseStatusMap[it] == CourseStatus.COMPLETED && it !in failedCodes } }
    val missingPrereqs: (Course) -> List<String> = { course -> course.prerequisites.filter { state.courseStatusMap[it] != CourseStatus.COMPLETED || it in failedCodes } }
    val currentPlan = state.currentRoadmap ?: state.smartPlannerResult?.getPlan(state.selectedPlanType)?.roadmap
    val activePlan = state.smartPlannerResult?.getPlan(state.selectedPlanType)

    LazyColumn(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            TextButton(onClick = onBack) { Text("← Back to Courses") }
            Text("Subject Comparison", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Compare curriculum electives before changing your proposed schedule. This tool provides information; it does not rank subjects.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CharcoalSurface), shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, CharcoalCardBorder)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Choose electives", fontWeight = FontWeight.Bold)
                    OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), label = { Text("Search code or subject name") }, singleLine = true)
                    if (electiveCourses.isEmpty()) Text("The curriculum does not identify elective or alternative subjects in its available records.", style = MaterialTheme.typography.bodySmall)
                    else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(electiveCourses.filter { query.isBlank() || it.code.contains(query, true) || it.title.contains(query, true) }) { course ->
                                FilterChip(
                                    selected = course.code in selectedCodes,
                                    onClick = {
                                        if (course.code in selectedCodes) selectedCodes.remove(course.code)
                                        else selectedCodes.add(course.code)
                                    },
                                    label = { Text("${course.code} · ${course.title}") }
                                )
                            }
                        }
                        Text("${selected.size} selected · choose two or more for comparison. Tap a selected subject to remove it.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        if (selected.isEmpty()) item {
            Card(colors = CardDefaults.cardColors(containerColor = CharcoalSurface), shape = RoundedCornerShape(16.dp)) {
                Text("Select at least two electives to build a side-by-side comparison.", Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (selected.size == 1) item {
            Card(colors = CardDefaults.cardColors(containerColor = CharcoalSurface), shape = RoundedCornerShape(16.dp)) {
                Text("Select at least one more subject to see the side-by-side comparison.", Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (selected.size >= 2) item {
            Card(colors = CardDefaults.cardColors(containerColor = CharcoalSurface), shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, CharcoalCardBorder)) {
                Column(Modifier.padding(12.dp)) {
                    Text("Comparison table", fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 10.dp))
                    Column(Modifier.horizontalScroll(rememberScrollState())) {
                        Row {
                            Text("Criteria", Modifier.width(150.dp), fontWeight = FontWeight.Bold)
                            selected.forEach { course ->
                                Column(Modifier.width(230.dp).padding(end = 12.dp)) {
                                    Text(course.code, fontWeight = FontWeight.ExtraBold, color = TealAccent)
                                    Text(course.title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                        HorizontalDivider(Modifier.padding(vertical = 8.dp))
                        val rows = listOf(
                            "Credits / Units" to { course: Course -> "${course.totalUnits} units" },
                            "Prerequisites" to { course: Course -> course.prerequisites.takeIf { it.isNotEmpty() }?.joinToString() ?: "No prerequisite" },
                            "Prerequisite status" to { course: Course -> if (course.prerequisites.isEmpty()) "No prerequisite" else if (eligible(course)) "Completed · eligible" else "Incomplete: ${missingPrereqs(course).joinToString()}" },
                            "Eligibility" to { course: Course -> when {
                                state.courseStatusMap[course.code] == CourseStatus.COMPLETED && course.code !in failedCodes -> "Already completed"
                                course.code in failedCodes -> "Failed · retake needed"
                                state.courseStatusMap[course.code] == CourseStatus.IN_PROGRESS -> "Currently in progress"
                                eligible(course) -> "Eligible based on recorded prerequisites"
                                else -> "Not eligible yet"
                            } },
                            "Difficulty" to { course: Course ->
                                val value = state.difficultyMap[course.code] ?: course.defaultDifficulty.takeIf { it > 0.0 }
                                if (value == null) "Information not available" else "${when { value < 4.0 -> "Easy"; value < 7.0 -> "Moderate"; else -> "Hard" }} · ${"%.1f".format(value)}/10${if (state.difficultyMap[course.code] != null) " · your rating" else " · curriculum estimate"}"
                            },
                            "Learning outcomes" to { course: Course -> course.description.takeIf { it.isNotBlank() } ?: "Information not available" },
                            "Career relevance" to { _: Course -> "Information not available in the curriculum record" },
                            "Offering information" to { course: Course ->
                                val records = state.courseOfferings.filter { it.courseCode == course.code && it.isCurrent }
                                if (records.isEmpty()) "No offering information recorded" else records.joinToString { "${it.academicYear} ${it.semester}: ${it.status.displayName}" }
                            },
                            "Graduation plan impact" to { course: Course ->
                                val planned = currentPlan?.semesters?.firstOrNull { term -> term.courses.any { it.course.code == course.code } }
                                when {
                                    planned != null -> "Included in Term ${planned.semesterIndex} of the current proposed plan${if (planned.courses.first { it.course.code == course.code }.offeringConfirmed) " with confirmed offering" else "; offering is unconfirmed"}."
                                    !eligible(course) -> "Prerequisites remain incomplete. This subject can only be scheduled after ${missingPrereqs(course).joinToString()} and could affect the timeline."
                                    state.courseOfferings.none { it.courseCode == course.code && it.status == OfferingStatus.SCHEDULED && it.isCurrent } -> "No confirmed offering is recorded. A delay is possible if the subject is not offered when needed."
                                    else -> "Not included in the current plan. Confirm term placement and offering with your advisor; timeline impact is not calculated for elective substitutions."
                                }
                            }
                        )
                        rows.forEach { (label, valueFor) ->
                            Row(Modifier.padding(vertical = 7.dp)) {
                                Text(label, Modifier.width(150.dp), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                                selected.forEach { course -> Text(valueFor(course), Modifier.width(230.dp).padding(end = 12.dp), style = MaterialTheme.typography.bodySmall) }
                            }
                            HorizontalDivider()
                        }
                        Spacer(Modifier.height(8.dp))
                        Row {
                            Text("Add to proposed schedule", Modifier.width(150.dp), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                            selected.forEach { course ->
                                val prereqsEligible = eligible(course)
                                val alreadyUsed = (state.courseStatusMap[course.code] == CourseStatus.COMPLETED && course.code !in failedCodes) || state.courseStatusMap[course.code] == CourseStatus.IN_PROGRESS
                                val alreadyPlanned = currentPlan?.semesters?.any { it.courses.any { planned -> planned.course.code == course.code } } == true
                                Column(Modifier.width(230.dp).padding(end = 12.dp)) {
                                    Button(onClick = { onAddToProposedSchedule(course.code) }, enabled = prereqsEligible && !alreadyUsed && !alreadyPlanned && currentPlan != null) {
                                        Text(if (alreadyPlanned) "Already proposed" else if (alreadyUsed) "Already taken" else "Add subject")
                                    }
                                    if (!prereqsEligible) Text("Missing: ${missingPrereqs(course).joinToString()}", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                                    else if (!alreadyPlanned && !alreadyUsed && activePlan == null) Text("Generate a plan before adding.", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
        if (selected.size >= 2) item {
            Text("Graduation impacts are informational. Elective substitutions and official degree requirements must be confirmed with your program adviser.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
