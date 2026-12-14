package com.courseadvisor.presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.courseadvisor.core.planner.*
import com.courseadvisor.presentation.theme.CharcoalCardBorder
import com.courseadvisor.presentation.theme.CharcoalSurface
import com.courseadvisor.presentation.viewmodel.MainUiState

private val HighRiskRedText = Color(0xFFDC2626)
private val HighRiskRedBg = Color(0xFFFEE2E2)
private val HighRiskRedBorder = Color(0xFFFCA5A5)

private val ModerateYellowText = Color(0xFFA16207)
private val ModerateYellowBg = Color(0xFFFEF08A)
private val ModerateYellowBorder = Color(0xFFEAB308)

private val LowConcernGreenText = Color(0xFF15803D)
private val LowConcernGreenBg = Color(0xFFDCFCE7)
private val LowConcernGreenBorder = Color(0xFF86EFAC)

@Composable
fun AcademicRoadblocksScreen(state: MainUiState, onRecalculate: () -> Unit, onOpenPlanner: () -> Unit) {
    var selectedId by remember { mutableStateOf<String?>(null) }
    val report = state.academicRoadblocks
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Academic Roadblocks", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("We check your prerequisites and current roadmap for issues that may need attention.")
        Card(
            colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
            border = BorderStroke(1.dp, CharcoalCardBorder),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${report.issues.size} detected · ${report.blockedSubjectCount} subjects affected", fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = HighRiskRedBg,
                        border = BorderStroke(1.dp, HighRiskRedBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "${report.criticalCount + report.highRiskCount}",
                                color = HighRiskRedText,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = "High Risk",
                                color = HighRiskRedText,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ModerateYellowBg,
                        border = BorderStroke(1.dp, ModerateYellowBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "${report.moderateCount}",
                                color = ModerateYellowText,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = "Moderate",
                                color = ModerateYellowText,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = LowConcernGreenBg,
                        border = BorderStroke(1.dp, LowConcernGreenBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "${report.informationalCount}",
                                color = LowConcernGreenText,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = "Low Concern",
                                color = LowConcernGreenText,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
        if (report.issues.isEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                border = BorderStroke(1.dp, CharcoalCardBorder),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("No active academic roadblocks were found in the available records.", Modifier.padding(16.dp))
            }
        }
        report.issues.forEach { issue ->
            val expanded = selectedId == issue.id
            val (badgeText, badgeBg, badgeBorder) = when (issue.severity) {
                RoadblockSeverity.CRITICAL, RoadblockSeverity.HIGH -> Triple(HighRiskRedText, HighRiskRedBg, HighRiskRedBorder)
                RoadblockSeverity.MODERATE -> Triple(ModerateYellowText, ModerateYellowBg, ModerateYellowBorder)
                RoadblockSeverity.INFORMATIONAL -> Triple(LowConcernGreenText, LowConcernGreenBg, LowConcernGreenBorder)
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                border = BorderStroke(1.dp, CharcoalCardBorder),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedId = if (expanded) null else issue.id }
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = issue.title,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp),
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = badgeBg,
                            border = BorderStroke(1.dp, badgeBorder)
                        ) {
                            Text(
                                text = issue.severity.label,
                                color = badgeText,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Text("${issue.status.label}${issue.affectedCourseCode?.let { " · $it" }.orEmpty()}", style = MaterialTheme.typography.labelMedium)
                    if (expanded) {
                        Text(issue.explanation)
                        if (issue.relatedPrerequisites.isNotEmpty()) Text("Related prerequisites: ${issue.relatedPrerequisites.joinToString()}")
                        issue.earliestPlannedTerm?.let { Text("Earliest planned term: $it") }
                        Text("Academic impact: ${issue.academicImpact}")
                        Text("Graduation impact: ${issue.graduationImpact}")
                        Text("Suggested solution: ${issue.recommendedSolution}")
                        Text("Next action: ${issue.nextAction}", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        Button(onClick = onRecalculate, modifier = Modifier.fillMaxWidth()) { Text("Recalculate Academic Roadmap") }
        OutlinedButton(onClick = onOpenPlanner, modifier = Modifier.fillMaxWidth()) { Text("View Alternative Semester Plans") }
        Text("Estimates depend on verified course offerings. Missing offering details are treated as items to verify, not confirmed delays.", style = MaterialTheme.typography.bodySmall)
    }
}
