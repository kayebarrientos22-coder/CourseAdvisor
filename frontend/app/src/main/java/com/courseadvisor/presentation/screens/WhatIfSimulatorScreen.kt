package com.courseadvisor.presentation.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import com.courseadvisor.core.planner.ScenarioType
import com.courseadvisor.core.model.CourseStatus
import com.courseadvisor.presentation.viewmodel.MainUiState
import com.courseadvisor.presentation.viewmodel.MainViewModel
import com.courseadvisor.presentation.components.WorkloadAssessmentCard

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun WhatIfSimulatorScreen(state: MainUiState, viewModel: MainViewModel) {
    var selectedType by remember { mutableStateOf(ScenarioType.FAIL) }
    var selectedCourse by remember { mutableStateOf(state.courses.firstOrNull()?.code.orEmpty()) }
    var expanded by remember { mutableStateOf(false) }
    var targetYearText by remember { mutableStateOf(state.targetGraduationYear.toString()) }
    val courseOptions = if (selectedType in setOf(ScenarioType.FAIL, ScenarioType.DROP))
        state.courses.filter { state.courseStatusMap[it.code] == CourseStatus.IN_PROGRESS }
    else state.courses
    LaunchedEffect(courseOptions, selectedType) {
        if (courseOptions.none { it.code == selectedCourse }) selectedCourse = courseOptions.firstOrNull()?.code.orEmpty()
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("What-If Simulator", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Explore a change and see how it reshapes your academic roadmap. Simulations never change your official records.", style = MaterialTheme.typography.bodyMedium)
        Text("Choose a scenario", fontWeight = FontWeight.Bold)
        ScenarioType.entries.chunked(2).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { type ->
                    FilterChip(
                        selected = selectedType == type,
                        onClick = { selectedType = type },
                        label = { Text(type.label, maxLines = 1) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        if (selectedType in setOf(ScenarioType.FAIL, ScenarioType.DROP, ScenarioType.EARLY_DIFFICULT, ScenarioType.LIMITED_OFFERING, ScenarioType.SUMMER)) {
            ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                OutlinedTextField(value = selectedCourse, onValueChange = {}, readOnly = true, label = { Text("Subject") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) }, modifier = Modifier.menuAnchor().fillMaxWidth())
                ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    courseOptions.forEach { course -> DropdownMenuItem(text = { Text("${course.code} · ${course.title}") }, onClick = { selectedCourse = course.code; expanded = false }) }
                }
            }
        }
        var offeringTerm by remember { mutableStateOf("") }
    var selectedTerm by remember { mutableStateOf("") }
        if (selectedType == ScenarioType.LIMITED_OFFERING) {
            OutlinedTextField(value = offeringTerm, onValueChange = { offeringTerm = it }, label = { Text("Next confirmed offering (optional)") }, modifier = Modifier.fillMaxWidth())
        }
    if (selectedType == ScenarioType.EARLY_DIFFICULT) {
        OutlinedTextField(value = selectedTerm, onValueChange = { selectedTerm = it }, label = { Text("Try earlier in which term?") }, modifier = Modifier.fillMaxWidth())
    }
        if (selectedType == ScenarioType.TARGET_YEAR) {
            OutlinedTextField(value = targetYearText, onValueChange = { targetYearText = it.filter(Char::isDigit).take(4) }, label = { Text("Target graduation year") }, modifier = Modifier.fillMaxWidth())
        }
        Button(onClick = {
            viewModel.simulateWhatIf(
                selectedType,
                selectedCourse.takeIf { selectedType !in setOf(ScenarioType.TARGET_YEAR, ScenarioType.SUMMER) },
                targetYearText.toIntOrNull().takeIf { selectedType == ScenarioType.TARGET_YEAR },
                summerCodes = listOf(selectedCourse).takeIf { selectedType == ScenarioType.SUMMER }.orEmpty(),
                offeringTerm = offeringTerm.takeIf { selectedType == ScenarioType.LIMITED_OFFERING },
                selectedTerm = selectedTerm.takeIf { selectedType == ScenarioType.EARLY_DIFFICULT }
            )
        }, enabled = !state.isSimulatingWhatIf && (if (selectedType in setOf(ScenarioType.FAIL, ScenarioType.DROP)) courseOptions.isNotEmpty() else state.courses.isNotEmpty()), modifier = Modifier.fillMaxWidth()) {
            if (state.isSimulatingWhatIf) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text("Run simulation")
        }
        state.whatIfAnalysis?.let { analysis ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Before and after", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Original: ${analysis.original.balancedPlan.estimatedGraduationDate} · ${analysis.original.balancedPlan.totalSemesters} semesters")
                    Text("Simulated: ${analysis.simulated.balancedPlan.estimatedGraduationDate} · ${analysis.simulated.balancedPlan.totalSemesters} semesters")
                    if (analysis.scenario.targetYear != null) {
                        val achievable = analysis.simulated.balancedPlan.estimatedGraduationDate.contains(analysis.scenario.targetYear.toString())
                        Text("Target ${analysis.scenario.targetYear}: ${if (achievable) "within the current estimate" else "not met in the current estimate"}")
                    }
                    Text("Balanced plan stress: ${analysis.original.balancedPlan.averageStressScore.toInt()}% → ${analysis.simulated.balancedPlan.averageStressScore.toInt()}%")
                    val originalTerm = analysis.original.balancedPlan.roadmap.semesters.firstOrNull()
                    val simulatedTerm = analysis.simulated.balancedPlan.roadmap.semesters.firstOrNull()
                    Text("Next term: ${originalTerm?.courses?.joinToString { it.course.code }.orEmpty()} (${originalTerm?.totalCredits ?: 0} credits, ${originalTerm?.fuzzyStress?.stressScore?.toInt() ?: 0}% stress)")
                    Text("After simulation: ${simulatedTerm?.courses?.joinToString { it.course.code }.orEmpty()} (${simulatedTerm?.totalCredits ?: 0} credits, ${simulatedTerm?.fuzzyStress?.stressScore?.toInt() ?: 0}% stress)")
                    originalTerm?.let { WorkloadAssessmentCard(it.fuzzyStress, "Original semester workload") }
                    simulatedTerm?.let { WorkloadAssessmentCard(it.fuzzyStress, "Simulated semester workload") }
                    Text(analysis.delayLabel, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                    Text(analysis.confidenceNote, style = MaterialTheme.typography.bodySmall)
                    HorizontalDivider()
                    Text("Blocked or affected subjects", fontWeight = FontWeight.Bold)
                    Text(if (analysis.blockedCourses.isEmpty()) "No direct prerequisite dependents identified." else analysis.blockedCourses.joinToString())
                    Text("Still available (${analysis.availableCourses.size})", fontWeight = FontWeight.Bold)
                    Text(analysis.availableCourses.take(12).joinToString().ifBlank { "No remaining subjects in the current plan." })
                    if (analysis.movedCourses.isNotEmpty()) Text("Moved later: ${analysis.movedCourses.joinToString()}")
                    Text("Recommendations", fontWeight = FontWeight.Bold)
                    analysis.recommendations.forEach { Text("• $it") }
                    HorizontalDivider()
                    Text("Roadblocks before and after", fontWeight = FontWeight.Bold)
                    Text("${analysis.originalRoadblocks.issues.size} before · ${analysis.simulatedRoadblocks.issues.size} after")
                    val originalIds = analysis.originalRoadblocks.issues.map { it.id }.toSet()
                    val newIssues = analysis.simulatedRoadblocks.issues.filter { it.id !in originalIds }
                    val resolvedIssues = analysis.originalRoadblocks.issues.filter { old -> analysis.simulatedRoadblocks.issues.none { it.id == old.id } }
                    val previousIssues = analysis.originalRoadblocks.issues.associateBy { it.id }
                    val changedIssues = analysis.simulatedRoadblocks.issues.filter { current ->
                        val old = previousIssues[current.id]
                        old != null && (old.earliestPlannedTerm != current.earliestPlannedTerm || old.graduationImpact != current.graduationImpact || old.severity != current.severity)
                    }
                    if (newIssues.isEmpty()) Text("No new roadblocks were identified for this scenario.")
                    else newIssues.forEach { Text("${it.severity.label}: ${it.title} — ${it.explanation}") }
                    if (resolvedIssues.isNotEmpty()) Text("No longer active: ${resolvedIssues.joinToString { it.title }}")
                    if (changedIssues.isNotEmpty()) Text("Roadblocks whose impact changed: ${changedIssues.joinToString { it.title }}")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { viewModel.saveWhatIfScenario() }) { Text("Save scenario") }
                        OutlinedButton(onClick = { viewModel.resetWhatIfSimulation() }) { Text("Reset") }
                    }
                    Text("Alternative plans", fontWeight = FontWeight.Bold)
                    listOf(analysis.simulated.balancedPlan, analysis.simulated.fastestPlan, analysis.simulated.lightPlan).forEach { plan ->
                        Text("${plan.title}: ${plan.totalSemesters} semesters · ${plan.averageCreditsPerTerm.toInt()} credits/term · ${plan.averageStressScore.toInt()}% stress")
                    }
                }
            }
        }
        if (state.savedWhatIfScenarios.isNotEmpty()) {
            Text("Saved scenarios", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            state.savedWhatIfScenarios.forEach { scenario ->
                var editing by remember(scenario.id) { mutableStateOf(false) }
                var name by remember(scenario.id, scenario.name) { mutableStateOf(scenario.name) }
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(10.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        if (editing) {
                            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Scenario name") }, modifier = Modifier.weight(1f))
                            TextButton(onClick = { viewModel.renameWhatIfScenario(scenario.id, name); editing = false }) { Text("Save") }
                        } else {
                            TextButton(onClick = { viewModel.openWhatIfScenario(scenario) }) { Text(scenario.name) }
                            TextButton(onClick = { editing = true }) { Text("Rename") }
                            TextButton(onClick = { viewModel.deleteWhatIfScenario(scenario.id) }) { Text("Delete") }
                        }
                    }
                    scenario.simulatedGraduation?.let { Text("${scenario.originalGraduation} → $it · ${scenario.originalSemesters} → ${scenario.simulatedSemesters} semesters") }
                    scenario.simulatedStress?.let { Text("Stress: ${scenario.originalStress}% → $it%") }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { viewModel.saveWhatIfAsProposedPlan(scenario.id) }, enabled = !scenario.isProposedPlan) { Text(if (scenario.isProposedPlan) "Proposed plan" else "Save as proposed plan") }
                    }
                    }
                }
            }
        }
    }
}
