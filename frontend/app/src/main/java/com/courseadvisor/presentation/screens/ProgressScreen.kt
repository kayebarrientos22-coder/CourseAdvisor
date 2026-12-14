package com.courseadvisor.presentation.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.courseadvisor.core.model.Course
import com.courseadvisor.core.model.CourseStatus
import com.courseadvisor.core.model.SemesterTerm
import com.courseadvisor.core.planner.PlanType
import com.courseadvisor.presentation.theme.CharcoalCardBorder
import com.courseadvisor.presentation.theme.CharcoalSurface
import com.courseadvisor.presentation.theme.LocalSeniorMode
import com.courseadvisor.presentation.theme.PurplePrimary
import com.courseadvisor.presentation.theme.StatusCurrentlyTaking
import com.courseadvisor.presentation.theme.StatusPassed
import com.courseadvisor.presentation.theme.StatusPassedBg
import com.courseadvisor.presentation.theme.TealAccent
import com.courseadvisor.presentation.viewmodel.MainUiState

@Composable
fun ProgressScreen(
    state: MainUiState,
    onMarkAllYearPassed: (Int) -> Unit,
    onResetAllProgress: () -> Unit,
    onUpdateTranscript: (courseCode: String, status: CourseStatus, grade: String?, term: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val seniorMode = LocalSeniorMode.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var courseForTranscriptEntry by remember { mutableStateOf<Course?>(null) }
    var showBatchConfirmDialog by remember { mutableStateOf<Int?>(null) }
    var showResetAllConfirmDialog by remember { mutableStateOf(false) }

    val failedCodes = state.transcriptRecords.filter { record ->
        val grade = record.grade?.trim()?.lowercase().orEmpty()
        grade == "5" || grade == "5.0" || grade == "5.00" || grade.contains("fail") || grade == "f"
    }.map { it.courseId }.toSet()
    val completedCourses = state.courses.filter { state.courseStatusMap[it.code] == CourseStatus.COMPLETED && it.code !in failedCodes }
    val inProgressCourses = state.courses.filter { state.courseStatusMap[it.code] == CourseStatus.IN_PROGRESS }
    val completedUnits = completedCourses.sumOf { it.totalUnits }
    val inProgressUnits = inProgressCourses.sumOf { it.totalUnits }
    val totalUnits = state.courses.distinctBy { it.code }.sumOf { it.totalUnits }

    // Calculate GWA from transcript records
    val gradedRecords = state.transcriptRecords.filter {
        val g = it.grade?.toDoubleOrNull()
        g != null && g in 1.0..5.0
    }
    val gwa = if (gradedRecords.isNotEmpty()) {
        val totalGradePoints = gradedRecords.sumOf { rec ->
            val gradeVal = rec.grade!!.toDouble()
            val units = state.courses.firstOrNull { it.code == rec.courseId }?.totalUnits ?: 3
            gradeVal * units
        }
        val totalGradedUnits = gradedRecords.sumOf { rec ->
            state.courses.firstOrNull { it.code == rec.courseId }?.totalUnits ?: 3
        }
        if (totalGradedUnits > 0) totalGradePoints / totalGradedUnits else null
    } else null

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(if (seniorMode) 20.dp else 16.dp)
    ) {
        Text(
            text = "Academic Progress & Transcript",
            style = if (seniorMode) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Track degree completion, record official grades, and mark completed years.",
            style = if (seniorMode) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Progress Overview Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
            border = BorderStroke(1.dp, CharcoalCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(if (seniorMode) 18.dp else 16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "$completedUnits of $totalUnits Units Completed",
                            style = if (seniorMode) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${if (totalUnits > 0) ((completedUnits.toDouble() / totalUnits) * 100).toInt() else 0}% towards graduation",
                            fontSize = if (seniorMode) 14.sp else 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TealAccent
                        )
                    }
                    if (gwa != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = StatusPassedBg,
                            border = BorderStroke(1.dp, StatusPassed.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "GWA: ${"%.2f".format(gwa)}",
                                fontSize = if (seniorMode) 16.sp else 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = StatusPassed,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { if (totalUnits > 0) (completedUnits.toFloat() / totalUnits).coerceIn(0f, 1f) else 0f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (seniorMode) 14.dp else 10.dp),
                    color = StatusPassed,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                )

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Passed: ${completedCourses.size} (${completedUnits}u)",
                        fontSize = if (seniorMode) 13.sp else 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = StatusPassed
                    )
                    Text(
                        text = "In Progress: ${inProgressCourses.size} (${inProgressUnits}u)",
                        fontSize = if (seniorMode) 13.sp else 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = StatusCurrentlyTaking
                    )
                    Text(
                        text = "Remaining: ${(totalUnits - completedUnits - inProgressUnits).coerceAtLeast(0)}u",
                        fontSize = if (seniorMode) 13.sp else 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Tabs: Batch Actions vs Detailed Transcript
        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = CharcoalSurface,
            contentColor = PurplePrimary
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = {
                    Text(
                        "Enter Transcript",
                        fontSize = if (seniorMode) 15.sp else 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                modifier = Modifier.height(if (seniorMode) 52.dp else 48.dp)
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Degree Audit", fontSize = if (seniorMode) 15.sp else 13.sp, fontWeight = FontWeight.Bold) },
                modifier = Modifier.height(if (seniorMode) 52.dp else 48.dp)
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = {
                    Text(
                        "Batch Year Actions",
                        fontSize = if (seniorMode) 15.sp else 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                modifier = Modifier.height(if (seniorMode) 52.dp else 48.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        when (selectedTab) {
            0 -> TranscriptListTab(
                courses = state.courses,
                courseStatusMap = state.courseStatusMap,
                transcriptRecords = state.transcriptRecords,
                onEditRecord = { courseForTranscriptEntry = it }
            )
            1 -> BatchActionsTab(
                onShowBatchConfirm = { showBatchConfirmDialog = it },
                onShowResetAll = { showResetAllConfirmDialog = true }
            )
            2 -> DegreeAuditTab(state = state, failedCodes = failedCodes)
        }
    }

    if (courseForTranscriptEntry != null) {
        val course = courseForTranscriptEntry!!
        val existingRec = state.transcriptRecords.firstOrNull { it.courseId == course.code }
        TranscriptEntryDialog(
            course = course,
            currentStatus = state.courseStatusMap[course.code] ?: CourseStatus.NOT_TAKEN,
            currentGrade = existingRec?.grade,
            currentTerm = existingRec?.completionTerm ?: course.curriculumTerm.displayName,
            onDismiss = { courseForTranscriptEntry = null },
            onSave = { status, grade, term ->
                onUpdateTranscript(course.code, status, grade, term)
                courseForTranscriptEntry = null
            }
        )
    }

    // Batch Confirmation Dialog
    showBatchConfirmDialog?.let { year ->
        val yearLabel = when (year) {
            1 -> "1st Year (1st & 2nd Sem)"
            2 -> "2nd Year (1st & 2nd Sem)"
            else -> "3rd Year (including Summer OJT)"
        }
        AlertDialog(
            onDismissRequest = { showBatchConfirmDialog = null },
            title = {
                Text(
                    "Apply Batch Completion?",
                    fontSize = if (seniorMode) 18.sp else 16.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    "Mark all courses in $yearLabel as Passed?",
                    fontSize = if (seniorMode) 15.sp else 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onMarkAllYearPassed(year)
                        showBatchConfirmDialog = null
                    },
                    modifier = Modifier.height(if (seniorMode) 50.dp else 44.dp)
                ) {
                    Text("Apply", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showBatchConfirmDialog = null },
                    modifier = Modifier.height(if (seniorMode) 50.dp else 44.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    // Reset All Confirmation Dialog
    if (showResetAllConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetAllConfirmDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = Color(0xFFEF5350),
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(
                    "Reset All Academic Progress?",
                    fontSize = if (seniorMode) 18.sp else 16.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    "This will revert all course statuses and grades back to Not Taken.",
                    fontSize = if (seniorMode) 15.sp else 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResetAllProgress()
                        showResetAllConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB91C1C)),
                    modifier = Modifier.height(if (seniorMode) 50.dp else 44.dp)
                ) {
                    Text("Reset All", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showResetAllConfirmDialog = false },
                    modifier = Modifier.height(if (seniorMode) 50.dp else 44.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun DegreeAuditTab(state: MainUiState, failedCodes: Set<String>) {
    val courses = state.courses.distinctBy { it.code }
    val completed = courses.filter { state.courseStatusMap[it.code] == CourseStatus.COMPLETED && it.code !in failedCodes }
    val enrolled = courses.filter { state.courseStatusMap[it.code] == CourseStatus.IN_PROGRESS && it.code !in failedCodes }
    val total = courses.sumOf { it.totalUnits }
    val earned = completed.sumOf { it.totalUnits }
    val inProgressUnits = enrolled.sumOf { it.totalUnits }
    val remainingUnits = (total - earned - inProgressUnits).coerceAtLeast(0)
    val percent = if (total > 0) earned.toFloat() / total else 0f
    var selectedCategory by remember { mutableStateOf("All") }
    val categories = listOf("All", "General Education", "Major", "Elective", "Other Required")
    fun category(course: Course): String = when {
        course.isMandatoryElective -> "Elective"
        course.code.startsWith("GEC", true) -> "General Education"
        listOf("FIS", "FSH", "AQ").any { course.code.startsWith(it, true) } -> "Major"
        else -> "Other Required"
    }
    fun status(course: Course): String = when {
        course.code in failedCodes -> "Failed / retake"
        state.courseStatusMap[course.code] == CourseStatus.COMPLETED -> "Completed"
        state.courseStatusMap[course.code] == CourseStatus.IN_PROGRESS -> "In progress"
        course.prerequisites.any { state.courseStatusMap[it] != CourseStatus.COMPLETED } -> "Blocked by prerequisites"
        else -> "Remaining"
    }
    val shownCourses = courses.filter { selectedCategory == "All" || category(it) == selectedCategory }
    val plan = state.smartPlannerResult?.getPlan(state.selectedPlanType)
    val plannedCourses = plan?.roadmap?.semesters.orEmpty().flatMap { it.courses }
    val tentative = plan != null && (!plan.roadmap.isGoalSatisfiable || plannedCourses.any { !it.offeringConfirmed } || plan.estimatedGraduationDate.contains("tentative", true) || plan.estimatedGraduationDate.contains("not estimable", true))
    val milestones = courses.filter { course ->
        listOf("internship", "on-the-job", "ojt", "thesis", "capstone", "practicum", "final project").any { course.title.contains(it, true) || course.code.contains(it, true) }
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CharcoalSurface), border = BorderStroke(1.dp, CharcoalCardBorder), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Degree completion", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(if (total > 0) "${(percent * 100).toInt()}% of curriculum credits earned" else "Curriculum credits are unavailable", color = TealAccent, fontWeight = FontWeight.SemiBold)
                    LinearProgressIndicator(progress = { percent.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                    Text("Credits: $earned completed · $inProgressUnits in progress · $remainingUnits remaining · $total required", style = MaterialTheme.typography.bodySmall)
                    Text("Subjects: ${completed.size} completed · ${enrolled.size} in progress · ${courses.count { status(it) == "Remaining" }} remaining · ${courses.count { status(it) == "Blocked by prerequisites" }} blocked · ${courses.count { it.code in failedCodes }} retake", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CharcoalSurface), border = BorderStroke(1.dp, CharcoalCardBorder), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("Graduation estimate · ${state.selectedPlanType.title}", fontWeight = FontWeight.Bold)
                    if (plan == null) Text("Generate a Smart Semester Plan to estimate remaining semesters and graduation.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    else {
                        Text("${plan.totalSemesters} semesters remaining · ${plan.estimatedGraduationDate}", color = TealAccent, fontWeight = FontWeight.SemiBold)
                        Text(if (tentative) "Tentative: one or more required offerings or the plan path is unconfirmed." else "Based on the selected plan and confirmed planned offerings.", style = MaterialTheme.typography.bodySmall)
                        Text("Workload: ${plan.workloadClassification.label} · ${"%.0f".format(plan.averageStressScore)}% average stress", style = MaterialTheme.typography.bodySmall)
                    }
                    val activeRoadblocks = state.academicRoadblocks.issues.filter { it.status.name == "ACTIVE" || it.status.name == "REQUIRES_VERIFICATION" }
                    if (activeRoadblocks.isNotEmpty()) {
                        HorizontalDivider()
                        Text("${activeRoadblocks.size} unresolved academic roadblock(s)", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                        activeRoadblocks.take(3).forEach { issue ->
                            Text(issue.title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                            Text(issue.explanation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Suggested next step: ${issue.recommendedSolution}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    state.whatIfAnalysis?.let { analysis ->
                        HorizontalDivider()
                        Text("SIMULATED WHAT-IF · not part of official progress", fontWeight = FontWeight.Bold, color = PurplePrimary)
                        Text("${analysis.scenario.name}: ${analysis.original.activePlan.estimatedGraduationDate} → ${analysis.simulated.activePlan.estimatedGraduationDate} (${analysis.delayLabel})", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CharcoalSurface), border = BorderStroke(1.dp, CharcoalCardBorder), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("Degree requirement checks", fontWeight = FontWeight.Bold)
                    AuditRequirement("Total curriculum credits", if (total <= 0) "Needs verification" else if (earned >= total) "Completed" else if (inProgressUnits > 0 && earned + inProgressUnits >= total) "In progress" else "Not yet completed", "$earned of $total credits earned; in-progress credits are not counted as earned.")
                    val genEd = courses.filter { it.code.startsWith("GEC", true) }
                    AuditRequirement("General Education subjects", if (genEd.isEmpty()) "Needs verification" else if (genEd.all { status(it) == "Completed" }) "Completed · inferred" else "Not yet completed · inferred", "Grouped by GEC subject code; the curriculum file does not define official categories.")
                    val major = courses.filter { category(it) == "Major" }
                    AuditRequirement("Major subjects", if (major.isEmpty()) "Needs verification" else if (major.all { status(it) == "Completed" }) "Completed · inferred" else "Not yet completed · inferred", "Grouped by program subject prefixes; confirm the official category mapping with your advisor.")
                    val elective = courses.filter { it.isMandatoryElective }
                    if (elective.isNotEmpty()) AuditRequirement("Elective subjects", "Needs verification", "${elective.size} curriculum entries are marked elective, but the data does not specify the required elective slots or substitutions.")
                    val prereqBlocked = courses.filter { status(it) == "Blocked by prerequisites" }
                    AuditRequirement("Prerequisites", if (prereqBlocked.isEmpty()) "Completed" else "Blocked", if (prereqBlocked.isEmpty()) "No remaining course currently has an unmet listed prerequisite." else "${prereqBlocked.size} remaining subjects have unmet listed prerequisites.")
                    val specialReq = courses.filter { course -> listOf("internship", "on-the-job", "ojt", "thesis", "capstone", "practicum", "final project").any { course.title.contains(it, true) || course.code.contains(it, true) } }
                    if (specialReq.isEmpty()) AuditRequirement("Internship / thesis / capstone", "Needs verification", "No such milestone is explicitly identifiable in the available curriculum data.")
                    else specialReq.forEach { AuditRequirement("${it.code} · ${it.title}", status(it), "Milestone identified from the curriculum subject title.") }
                    Text("The available curriculum lists subjects and units but lacks a full official graduation-requirements table. This audit does not declare graduation eligibility.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (milestones.isNotEmpty()) item {
            Card(colors = CardDefaults.cardColors(containerColor = CharcoalSurface), border = BorderStroke(1.dp, CharcoalCardBorder), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Curriculum milestones", fontWeight = FontWeight.Bold)
                    milestones.forEach { Text("${it.code} · ${it.title} — ${status(it)}", style = MaterialTheme.typography.bodySmall) }
                }
            }
        }
        item {
            Text("Subject breakdown · categories inferred from available curriculum fields", fontWeight = FontWeight.Bold)
            androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(categories) { label -> FilterChip(selected = selectedCategory == label, onClick = { selectedCategory = label }, label = { Text(label) }) }
            }
        }
        items(shownCourses, key = { it.code }) { course ->
            Card(colors = CardDefaults.cardColors(containerColor = CharcoalSurface), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${course.code} · ${course.title}", fontWeight = FontWeight.SemiBold)
                        Text("${category(course)} · ${course.totalUnits} credits", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(status(course), style = MaterialTheme.typography.labelSmall, color = if (status(course).contains("Blocked") || status(course).contains("Failed")) MaterialTheme.colorScheme.error else TealAccent)
                }
            }
        }
    }
}

@Composable
private fun AuditRequirement(title: String, status: String, detail: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Text(status, style = MaterialTheme.typography.labelMedium, color = if (status.contains("Blocked") || status.contains("verification")) MaterialTheme.colorScheme.error else TealAccent)
        }
        Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun TranscriptListTab(
    courses: List<Course>,
    courseStatusMap: Map<String, CourseStatus>,
    transcriptRecords: List<com.courseadvisor.data.local.entity.StudentCourseStatusEntity>,
    onEditRecord: (Course) -> Unit
) {
    val seniorMode = LocalSeniorMode.current
    var searchQuery by remember { mutableStateOf("") }
    val recordMap = transcriptRecords.associateBy { it.courseId }

    val filtered = courses.filter {
        it.code.contains(searchQuery, ignoreCase = true) || it.title.contains(searchQuery, ignoreCase = true)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = {
                Text(
                    "Search course code or name to record grade...",
                    fontSize = if (seniorMode) 14.sp else 12.sp
                )
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .height(if (seniorMode) 60.dp else 52.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(filtered) { course ->
                val status = courseStatusMap[course.code] ?: CourseStatus.NOT_TAKEN
                val rec = recordMap[course.code]

                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                    border = BorderStroke(1.dp, CharcoalCardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onEditRecord(course) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(if (seniorMode) 16.dp else 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = course.code,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (seniorMode) 16.sp else 14.sp,
                                    color = PurplePrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${course.totalUnits}u",
                                    fontSize = if (seniorMode) 13.sp else 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (rec?.grade != null) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = StatusPassedBg,
                                        border = BorderStroke(1.dp, StatusPassed.copy(alpha = 0.5f))
                                    ) {
                                        Text(
                                            text = "Grade: ${rec.grade}",
                                            fontSize = if (seniorMode) 12.sp else 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = StatusPassed,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = course.title,
                                style = if (seniorMode) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Status: ${status.name.replace('_', ' ')}${
                                    if (rec?.completionTerm != null) " • Term: ${rec.completionTerm}" else ""
                                }",
                                fontSize = if (seniorMode) 13.sp else 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = when (status) {
                                    CourseStatus.COMPLETED -> StatusPassed
                                    CourseStatus.IN_PROGRESS -> StatusCurrentlyTaking
                                    CourseStatus.NOT_TAKEN -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }

                        IconButton(
                            onClick = { onEditRecord(course) },
                            modifier = Modifier.size(if (seniorMode) 52.dp else 44.dp)
                        ) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = "Edit Grade for ${course.code}",
                                tint = TealAccent,
                                modifier = Modifier.size(if (seniorMode) 26.dp else 22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BatchActionsTab(
    onShowBatchConfirm: (Int) -> Unit,
    onShowResetAll: () -> Unit
) {
    val seniorMode = LocalSeniorMode.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Fast Batch Progression",
                style = if (seniorMode) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Quickly set course completion for entire academic years with a single tap.",
                fontSize = if (seniorMode) 14.sp else 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            BatchYearCard(
                yearTitle = "1st Year Courses",
                subtext = "Pass all 1st & 2nd Semester foundation subjects (BIO101, CHM029, etc.)",
                onClick = { onShowBatchConfirm(1) }
            )
        }
        item {
            BatchYearCard(
                yearTitle = "2nd Year Courses",
                subtext = "Pass all 2nd Year intermediate fisheries courses (FIS120, FIS121, FIS125, etc.)",
                onClick = { onShowBatchConfirm(2) }
            )
        }
        item {
            BatchYearCard(
                yearTitle = "3rd Year Courses & Summer OJT",
                subtext = "Pass 3rd year advanced subjects & Summer OJT (FIS130 to FIS197)",
                onClick = { onShowBatchConfirm(3) }
            )
        }

        item {
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = onShowResetAll,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFEF5350)),
                border = BorderStroke(1.5.dp, Color(0xFFEF5350)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (seniorMode) 56.dp else 48.dp)
            ) {
                Text(
                    "Reset All Student Progress",
                    fontSize = if (seniorMode) 15.sp else 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun BatchYearCard(
    yearTitle: String,
    subtext: String,
    onClick: () -> Unit
) {
    val seniorMode = LocalSeniorMode.current

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
        border = BorderStroke(1.dp, CharcoalCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (seniorMode) 16.dp else 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = yearTitle,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (seniorMode) 16.sp else 14.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtext,
                    fontSize = if (seniorMode) 13.sp else 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Button(
                onClick = onClick,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(if (seniorMode) 50.dp else 44.dp)
            ) {
                Text(
                    "Mark Passed",
                    fontSize = if (seniorMode) 13.sp else 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun TranscriptEntryDialog(
    course: Course,
    currentStatus: CourseStatus,
    currentGrade: String?,
    currentTerm: String?,
    onDismiss: () -> Unit,
    onSave: (status: CourseStatus, grade: String?, term: String?) -> Unit
) {
    val seniorMode = LocalSeniorMode.current
    var status by remember { mutableStateOf(currentStatus) }
    var grade by remember { mutableStateOf(currentGrade ?: "") }
    var term by remember { mutableStateOf(currentTerm ?: "") }

    val gradesRow1 = listOf("1.00", "1.25", "1.50", "1.75", "2.00")
    val gradesRow2 = listOf("2.25", "2.50", "2.75", "3.00", "Passed")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Transcript: ${course.code}",
                fontSize = if (seniorMode) 18.sp else 16.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = course.title,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (seniorMode) 15.sp else 13.sp
                )

                Text(
                    "Status:",
                    fontSize = if (seniorMode) 14.sp else 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CourseStatus.entries.forEach { st ->
                        val isSelected = status == st
                        val bgColor = when {
                            !isSelected -> CharcoalSurface
                            st == CourseStatus.COMPLETED -> StatusPassedBg
                            st == CourseStatus.IN_PROGRESS -> com.courseadvisor.presentation.theme.StatusCurrentlyTakingBg
                            else -> com.courseadvisor.presentation.theme.StatusNotStartedBg
                        }
                        val borderColor = when {
                            !isSelected -> CharcoalCardBorder
                            st == CourseStatus.COMPLETED -> StatusPassed
                            st == CourseStatus.IN_PROGRESS -> StatusCurrentlyTaking
                            else -> com.courseadvisor.presentation.theme.StatusNotStartedBorder
                        }
                        val textColor = when {
                            !isSelected -> MaterialTheme.colorScheme.onSurface
                            st == CourseStatus.COMPLETED -> StatusPassed
                            st == CourseStatus.IN_PROGRESS -> StatusCurrentlyTaking
                            else -> com.courseadvisor.presentation.theme.StatusNotStarted
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = bgColor,
                            border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
                            modifier = Modifier
                                .weight(if (st == CourseStatus.IN_PROGRESS) 1.12f else 1f)
                                .height(if (seniorMode) 44.dp else 38.dp)
                                .clickable { status = st }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 4.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = st.name.replace('_', ' '),
                                    fontSize = if (seniorMode) 11.5.sp else 10.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = textColor,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = grade,
                    onValueChange = { grade = it },
                    label = {
                        Text(
                            "Grade (e.g. 1.25, 1.50, Passed)",
                            fontSize = if (seniorMode) 14.sp else 12.sp
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (seniorMode) 60.dp else 52.dp)
                )

                Text(
                    "Quick Pick Grade:",
                    fontSize = if (seniorMode) 13.sp else 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Quick grade pills row 1
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    gradesRow1.forEach { g ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = CharcoalSurface,
                            border = BorderStroke(1.dp, CharcoalCardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(if (seniorMode) 42.dp else 36.dp)
                                .clickable { grade = g }
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = g,
                                    fontSize = if (seniorMode) 13.sp else 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Quick grade pills row 2
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    gradesRow2.forEach { g ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = CharcoalSurface,
                            border = BorderStroke(1.dp, CharcoalCardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(if (seniorMode) 42.dp else 36.dp)
                                .clickable { grade = g }
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = g,
                                    fontSize = if (seniorMode) 12.sp else 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = term,
                    onValueChange = { term = it },
                    label = {
                        Text(
                            "Completion Term (e.g. 1st Year, 1st Sem)",
                            fontSize = if (seniorMode) 14.sp else 12.sp
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (seniorMode) 60.dp else 52.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(status, grade.ifBlank { null }, term.ifBlank { null }) },
                modifier = Modifier.height(if (seniorMode) 50.dp else 44.dp)
            ) {
                Text(
                    "Save Record",
                    fontSize = if (seniorMode) 14.sp else 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.height(if (seniorMode) 50.dp else 44.dp)
            ) {
                Text(
                    "Cancel",
                    fontSize = if (seniorMode) 14.sp else 12.sp
                )
            }
        }
    )
}

