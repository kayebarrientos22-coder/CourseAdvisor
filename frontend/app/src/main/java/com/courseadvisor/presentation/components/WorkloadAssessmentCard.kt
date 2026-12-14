package com.courseadvisor.presentation.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.courseadvisor.core.fuzzy.FuzzyEvaluationResult
import com.courseadvisor.core.fuzzy.WorkloadClassification

@Composable
fun WorkloadAssessmentCard(assessment: FuzzyEvaluationResult, title: String = "Workload assessment") {
    val color = when (assessment.workloadClassification) {
        WorkloadClassification.BALANCED -> MaterialTheme.colorScheme.primary
        WorkloadClassification.CHALLENGING -> MaterialTheme.colorScheme.tertiary
        WorkloadClassification.HIGH, WorkloadClassification.OVERLOAD_RISK -> MaterialTheme.colorScheme.error
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, fontWeight = FontWeight.Bold)
                Text(
                    "${assessment.workloadClassification.name.replace('_', ' ')} · ${assessment.stressScore.toInt()}% estimate",
                    color = color,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
            LinearProgressIndicator(progress = { (assessment.stressScore / 100.0).toFloat().coerceIn(0f, 1f) }, color = color, modifier = Modifier.fillMaxWidth())
            Text("${assessment.plannedCredits} credits · ${assessment.totalSubjects} subjects · ${assessment.difficultSubjects} difficult · ${assessment.moderateSubjects} moderate · ${assessment.easySubjects} easier")
            Text("Estimated study need: ${assessment.estimatedWeeklyStudyHours.toInt()} hrs/week")
            assessment.availableWeeklyStudyHours?.let { available ->
                Text("Your available time: ${available.toInt()} hrs/week · commitments: ${assessment.commitmentWeeklyHours.toInt()} hrs · net: ${assessment.netAvailableStudyHours?.toInt()} hrs")
            } ?: Text("Available study time not provided")
            Text("Recommended credit load: up to ${assessment.recommendedCreditHours} credits (planner guidance)")
            Text(assessment.explanation, style = MaterialTheme.typography.bodySmall)
            assessment.recommendations.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
            Text("This is an estimate for decision support, not a guarantee of academic performance.", style = MaterialTheme.typography.labelSmall)
        }
    }
}
