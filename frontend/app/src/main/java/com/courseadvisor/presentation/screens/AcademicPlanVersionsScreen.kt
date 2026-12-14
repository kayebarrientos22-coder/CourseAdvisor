package com.courseadvisor.presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.content.Context
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.courseadvisor.core.model.CourseStatus
import com.courseadvisor.core.model.SemesterTerm
import com.courseadvisor.data.model.StoredAcademicPlan
import com.courseadvisor.presentation.theme.CharcoalCardBorder
import com.courseadvisor.presentation.theme.CharcoalSurface
import com.courseadvisor.presentation.theme.TealAccent
import com.courseadvisor.presentation.util.AcademicPlanPdf
import com.courseadvisor.presentation.viewmodel.MainUiState
import com.courseadvisor.presentation.viewmodel.MainViewModel
import java.text.DateFormat

@Composable
fun AcademicPlanVersionsScreen(
    state: MainUiState,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenRoadmap: () -> Unit,
    modifier: Modifier = Modifier
) {
    var dialogMode by remember { mutableStateOf<String?>(null) }
    var dialogPlanId by remember { mutableStateOf<Long?>(null) }
    var planName by remember { mutableStateOf("") }
    var planDescription by remember { mutableStateOf("") }
    var makeActive by remember { mutableStateOf(false) }
    var confirmDeleteId by remember { mutableStateOf<Long?>(null) }
    var expandedPlanId by remember { mutableStateOf<Long?>(null) }
    var exportPlanId by remember { mutableStateOf<Long?>(null) }
    var pendingPdf by remember { mutableStateOf<ByteArray?>(null) }
    val compareIds = remember { mutableStateListOf<Long>() }
    val context = LocalContext.current
    val createPdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val bytes = pendingPdf
        if (uri != null && bytes != null) runCatching { context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) } }
        pendingPdf = null
    }
    val plans = state.savedAcademicPlans
    val failedCodes = state.transcriptRecords.filter { rec ->
        val grade = rec.grade?.trim()?.lowercase().orEmpty()
        grade == "5" || grade == "5.0" || grade == "5.00" || grade == "f" || grade.contains("fail")
    }.map { it.courseId }.toSet()
    val selectedPlans = compareIds.mapNotNull { id -> plans.firstOrNull { it.plan.planId == id } }

    fun openDialog(mode: String, plan: StoredAcademicPlan? = null) {
        dialogMode = mode
        dialogPlanId = plan?.plan?.planId
        planName = when (mode) {
            "duplicate" -> plan?.let { "${it.plan.planName} (Copy)" }.orEmpty()
            "rename" -> plan?.plan?.planName.orEmpty()
            else -> ""
        }
        planDescription = if (mode == "rename") plan?.plan?.description.orEmpty() else ""
        makeActive = if (mode == "create") plans.none { it.plan.isActive } else false
    }

    LazyColumn(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            TextButton(onClick = onBack) { Text("← Back to Roadmap") }
            Text("Academic Plan Versions", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Save independent alternatives, review their differences, and choose an active plan. Your academic records stay unchanged.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = { openDialog("create") }, modifier = Modifier.weight(1f)) { Text("Create New Version") }
                OutlinedButton(onClick = { viewModel.refreshAcademicPlanVersions() }, modifier = Modifier.weight(1f)) { Text("Refresh") }
            }
            Text("New versions use the current proposed roadmap. To start from a baseline, select or generate a Smart Semester Plan first.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (plans.isEmpty()) item {
            Card(colors = CardDefaults.cardColors(containerColor = CharcoalSurface), shape = RoundedCornerShape(14.dp)) {
                Text("No saved versions yet. Create one from the current roadmap or save a plan from Smart Semester Planner.", Modifier.padding(16.dp))
            }
        }
        items(plans, key = { it.plan.planId }) { stored ->
            val plan = stored.plan
            val termCredits = stored.courses.groupBy { it.semesterNumber }.toSortedMap().mapValues { (_, details) -> details.distinctBy { it.courseId }.sumOf { it.unitsSnapshot } }
            val missingCodes = stored.courses.map { it.courseId }.distinct().filter { code -> state.courses.none { it.code == code } }
            Card(colors = CardDefaults.cardColors(containerColor = CharcoalSurface), shape = RoundedCornerShape(16.dp), border = BorderStroke(if (plan.isActive) 2.dp else 1.dp, if (plan.isActive) TealAccent else CharcoalCardBorder)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text(plan.planName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                            Text("${if (plan.isActive) "Active" else plan.planStatus.lowercase().replaceFirstChar { it.uppercase() }} · ${plan.planType} · ${stored.courses.map { it.courseId }.distinct().size} subjects", style = MaterialTheme.typography.labelSmall, color = if (plan.isActive) TealAccent else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        FilterChip(selected = plan.planId in compareIds, onClick = { if (plan.planId in compareIds) compareIds.remove(plan.planId) else compareIds.add(plan.planId) }, label = { Text(if (plan.planId in compareIds) "Comparing" else "Compare") })
                    }
                    if (plan.description.isNotBlank()) Text(plan.description, style = MaterialTheme.typography.bodySmall)
                    Text("Created ${DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(plan.creationDate)} · Modified ${DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(plan.lastModified)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Projection: ${plan.estimatedGraduationDate.ifBlank { "Not estimated" }}", style = MaterialTheme.typography.bodySmall)
                    Text("${termCredits.size} semesters · ${termCredits.entries.joinToString { "T${it.key}: ${it.value}u" }}", style = MaterialTheme.typography.bodySmall)
                    val failedInPlan = stored.courses.map { it.courseId }.distinct().count { it in failedCodes }
                    val completedInPlan = stored.courses.map { it.courseId }.distinct().count { code -> state.courseStatusMap[code] == CourseStatus.COMPLETED && code !in failedCodes }
                    Text("Completed: $completedInPlan · Planned / remaining: ${(stored.courses.map { it.courseId }.distinct().size - completedInPlan - failedInPlan).coerceAtLeast(0)} · Needs retake: $failedInPlan", style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = { expandedPlanId = if (expandedPlanId == plan.planId) null else plan.planId }) { Text(if (expandedPlanId == plan.planId) "Hide semester details" else "View semester details") }
                    if (expandedPlanId == plan.planId) {
                        stored.courses.groupBy { it.semesterNumber }.toSortedMap().forEach { (termIndex, rows) ->
                            HorizontalDivider()
                            Text("${rows.firstOrNull()?.termTitle?.ifBlank { "Term $termIndex" } ?: "Term $termIndex"} · ${rows.sumOf { it.unitsSnapshot }} units", fontWeight = FontWeight.SemiBold)
                            rows.distinctBy { it.courseId }.forEach { row ->
                                val status = when {
                                    row.courseId in failedCodes -> "Needs retake"
                                    state.courseStatusMap[row.courseId] == CourseStatus.COMPLETED -> "Completed"
                                    state.courseStatusMap[row.courseId] == CourseStatus.IN_PROGRESS -> "In progress"
                                    else -> "Planned"
                                }
                                Text("${row.courseId} · ${row.courseTitleSnapshot} · ${row.unitsSnapshot}u · $status", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    if (missingCodes.isNotEmpty()) Text("Catalog warning: ${missingCodes.joinToString()} no longer exist in the current curriculum.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { if (viewModel.loadAcademicPlanVersion(plan.planId)) onOpenRoadmap() }) { Text("Open / edit") }
                        TextButton(onClick = { openDialog("duplicate", stored) }) { Text("Duplicate") }
                        TextButton(onClick = { openDialog("rename", stored) }) { Text("Rename") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (!plan.isActive) TextButton(onClick = { viewModel.activateAcademicPlanVersion(plan.planId) }) { Text(if (plan.planStatus == "ARCHIVED") "Restore & activate" else "Set active") }
                        if (!plan.isActive && plan.planStatus != "ARCHIVED") TextButton(onClick = { viewModel.archiveAcademicPlanVersion(plan.planId) }) { Text("Archive") }
                        TextButton(onClick = { exportPlanId = plan.planId }) { Text("Export Academic Plan") }
                        TextButton(onClick = { confirmDeleteId = plan.planId }) { Text("Delete") }
                    }
                }
            }
        }
        if (selectedPlans.size >= 2) {
            item {
                PlanComparisonCard(state, selectedPlans)
            }
        } else item {
            Text("Select at least two saved versions to compare timeline, semester loads, prerequisites, summer terms, and curriculum coverage.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    dialogMode?.let { mode ->
        val targetPlan = plans.firstOrNull { it.plan.planId == dialogPlanId }
        AlertDialog(
            onDismissRequest = { dialogMode = null },
            title = { Text(when (mode) { "create" -> "Save a new plan version"; "duplicate" -> "Duplicate plan version"; else -> "Edit plan details" }) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(planName, { planName = it }, label = { Text("Plan name") }, singleLine = true)
                    OutlinedTextField(planDescription, { planDescription = it }, label = { Text("Description or reason") }, minLines = 2)
                    if (mode != "rename") FilterChip(selected = makeActive, onClick = { makeActive = !makeActive }, label = { Text(if (makeActive) "Set as active" else "Save as alternative") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    when (mode) {
                        "create" -> viewModel.saveCurrentPlanVersion(planName, planDescription, makeActive)
                        "duplicate" -> dialogPlanId?.let { viewModel.duplicateAcademicPlanVersion(it, planName, planDescription, makeActive) }
                        else -> dialogPlanId?.let { viewModel.renameAcademicPlanVersion(it, planName, planDescription) }
                    }
                    dialogMode = null
                }, enabled = planName.isNotBlank() && (mode != "create" || state.currentRoadmap != null || state.smartPlannerResult != null)) { Text(if (mode == "rename") "Save" else "Create version") }
            },
            dismissButton = { TextButton(onClick = { dialogMode = null }) { Text("Cancel") } }
        )
    }
    confirmDeleteId?.let { id ->
        val name = plans.firstOrNull { it.plan.planId == id }?.plan?.planName ?: "this plan"
        AlertDialog(
            onDismissRequest = { confirmDeleteId = null },
            title = { Text("Delete plan version?") },
            text = { Text("Delete '$name' and its saved subject arrangement? Official academic records will not be changed.") },
            confirmButton = { Button(onClick = { viewModel.deleteAcademicPlanVersion(id); confirmDeleteId = null }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { confirmDeleteId = null }) { Text("Cancel") } }
        )
    }
    exportPlanId?.let { id ->
        val selected = plans.firstOrNull { it.plan.planId == id }
        if (selected != null) {
            val pdf = remember(selected, state) { runCatching { AcademicPlanPdf.create(state, selected) }.getOrNull() }
            AlertDialog(
                onDismissRequest = { exportPlanId = null },
                title = { Text("Preview academic plan") },
                text = {
                    Column(Modifier.fillMaxWidth().height(420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(selected.plan.planName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Student: ${state.student?.studentName ?: "Information not available"} · ${state.student?.studentId ?: "Information not available"}")
                        Text("Program: ${state.student?.degreeProgram ?: "Information not available"} · Curriculum: ${state.student?.curriculumVersion ?: "Information not available"}")
                        Text("Completed subjects: ${state.courses.count { state.courseStatusMap[it.code] == CourseStatus.COMPLETED }} · Planned subjects: ${selected.courses.map { it.courseId }.distinct().size}")
                        selected.courses.groupBy { it.semesterNumber }.toSortedMap().forEach { (term, rows) ->
                            Text("${rows.firstOrNull()?.termTitle?.ifBlank { "Term $term" } ?: "Term $term"} · ${rows.sumOf { it.unitsSnapshot }} units", fontWeight = FontWeight.SemiBold)
                            rows.distinctBy { it.courseId }.forEach { row -> Text("${row.courseId} · ${row.courseTitleSnapshot} · ${row.unitsSnapshot}u", style = MaterialTheme.typography.bodySmall) }
                        }
                        HorizontalDivider()
                        Text("The PDF also includes prerequisite and offering warnings, workload information, potential delay factors, and an adviser review template.", style = MaterialTheme.typography.bodySmall)
                        Text(AcademicPlanPdf.DISCLAIMER, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                        Text("Adviser review is manual; this app has no adviser submission portal.", style = MaterialTheme.typography.bodySmall)
                    }
                },
                confirmButton = {
                    Column {
                        Button(onClick = {
                            if (pdf != null) {
                                pendingPdf = pdf
                                createPdfLauncher.launch("academic_plan_${selected.plan.planId}.pdf")
                            }
                            exportPlanId = null
                        }, enabled = pdf != null) { Text("Save PDF") }
                        TextButton(onClick = {
                            if (pdf != null) printAcademicPlan(context, selected.plan.planName, pdf)
                            exportPlanId = null
                        }, enabled = pdf != null) { Text("Print Preview") }
                    }
                },
                dismissButton = { TextButton(onClick = { exportPlanId = null }) { Text("Close") } }
            )
        }
    }
}

private fun printAcademicPlan(context: Context, title: String, pdfBytes: ByteArray) {
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
    printManager.print("Academic plan - $title", object : PrintDocumentAdapter() {
        override fun onLayout(oldAttributes: PrintAttributes?, newAttributes: PrintAttributes?, cancellationSignal: CancellationSignal?, callback: LayoutResultCallback, extras: Bundle?) {
            if (cancellationSignal?.isCanceled == true) { callback.onLayoutCancelled(); return }
            callback.onLayoutFinished(PrintDocumentInfo.Builder("academic_plan.pdf").setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT).setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN).build(), true)
        }
        override fun onWrite(pages: Array<out PageRange>?, destination: ParcelFileDescriptor, cancellationSignal: CancellationSignal?, callback: WriteResultCallback) {
            try {
                if (cancellationSignal?.isCanceled == true) { callback.onWriteCancelled(); return }
                java.io.FileOutputStream(destination.fileDescriptor).use { it.write(pdfBytes) }
                callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            } catch (error: Exception) { callback.onWriteFailed(error.message) }
        }
    }, PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).setColorMode(PrintAttributes.COLOR_MODE_COLOR).build())
}

@Composable
private fun PlanComparisonCard(state: MainUiState, plans: List<StoredAcademicPlan>) {
    val failedCodes = state.transcriptRecords.filter { record ->
        val grade = record.grade?.trim()?.lowercase().orEmpty()
        grade == "5" || grade == "5.0" || grade == "5.00" || grade == "f" || grade.contains("fail")
    }.map { it.courseId }.toSet()
    fun details(plan: StoredAcademicPlan) = plan.courses.distinctBy { it.courseId }
    fun termMap(plan: StoredAcademicPlan) = details(plan).associate { it.courseId to it.semesterNumber }
    fun prerequisiteGaps(plan: StoredAcademicPlan): List<String> {
        val termMap = termMap(plan)
        return details(plan).flatMap { detail ->
            val course = state.courses.firstOrNull { it.code == detail.courseId } ?: return@flatMap emptyList()
            course.prerequisites.filter { prerequisite ->
                state.courseStatusMap[prerequisite] != CourseStatus.COMPLETED || prerequisite in failedCodes
            }.filter { prerequisite -> (termMap[prerequisite] ?: Int.MAX_VALUE) >= detail.semesterNumber }
                .map { "$it → ${course.code}" }
        }.distinct()
    }
    fun missingRequired(plan: StoredAcademicPlan): List<String> {
        val inPlan = details(plan).map { it.courseId }.toSet()
        return state.courses.filter { course ->
            val isOptionalElective = course.isMandatoryElective || course.electiveNotes?.contains("elective", true) == true
            !isOptionalElective && course.code !in inPlan &&
                state.courseStatusMap[course.code] != CourseStatus.IN_PROGRESS &&
                (state.courseStatusMap[course.code] != CourseStatus.COMPLETED || course.code in failedCodes)
        }.map { it.code }
    }
    fun termCredits(plan: StoredAcademicPlan) = details(plan).groupBy { it.semesterNumber }.toSortedMap().mapValues { (_, rows) -> rows.sumOf { it.unitsSnapshot } }
    fun maxCredits(plan: StoredAcademicPlan) = termCredits(plan).values.maxOrNull() ?: 0
    val baselineTerms = plans.minOf { it.courses.maxOfOrNull { row -> row.semesterNumber } ?: 0 }
    val earliestEstimate = plans.mapNotNull { plan -> Regex("20\\d{2}").find(plan.plan.estimatedGraduationDate)?.value?.toIntOrNull()?.let { it to plan.plan.planName } }.minByOrNull { it.first }
    val lowestPeak = plans.minByOrNull { maxCredits(it) }

    Card(colors = CardDefaults.cardColors(containerColor = CharcoalSurface), shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, CharcoalCardBorder)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Plan comparison", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            val highlights = buildList {
                earliestEstimate?.let { add("Earliest dated projection: ${it.second} (${it.first}); estimates are not guaranteed.") }
                lowestPeak?.let { add("Lowest peak unit load: ${it.plan.planName} (${maxCredits(it)} units in its busiest term).") }
            }
            highlights.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = TealAccent) }
            Text("Differences are descriptive; CourseAdvisor does not rank plans or choose one for you.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Column(Modifier.horizontalScroll(rememberScrollState())) {
                Row {
                    Text("Criteria", Modifier.width(170.dp), fontWeight = FontWeight.Bold)
                    plans.forEach { Text(it.plan.planName, Modifier.width(220.dp), fontWeight = FontWeight.Bold) }
                }
                HorizontalDivider(Modifier.padding(vertical = 7.dp))
                val rows = listOf(
                    "Estimated graduation" to { plan: StoredAcademicPlan -> plan.plan.estimatedGraduationDate.ifBlank { "Information not available" } },
                    "Credits per semester" to { plan: StoredAcademicPlan -> termCredits(plan).entries.joinToString { "T${it.key}: ${it.value}u" }.ifBlank { "No subjects saved" } },
                    "Prerequisite constraints" to { plan: StoredAcademicPlan -> prerequisiteGaps(plan).takeIf { it.isNotEmpty() }?.joinToString() ?: "No listed prerequisite gaps" },
                    "Predicted workload" to { plan: StoredAcademicPlan ->
                        val savedStress = details(plan).groupBy { it.semesterNumber }.mapValues { (_, rows) -> rows.maxOfOrNull { it.termStressScore } ?: 0 }.filterValues { it > 0 }
                        if (savedStress.isNotEmpty()) "Peak ${savedStress.values.maxOrNull()}% stress" else "Peak ${maxCredits(plan)} units; stress estimate unavailable"
                    },
                    "Additional semesters" to { plan: StoredAcademicPlan -> "${((plan.courses.maxOfOrNull { it.semesterNumber } ?: 0) - baselineTerms).coerceAtLeast(0)} vs shortest selected plan" },
                    "Summer classes" to { plan: StoredAcademicPlan -> if (details(plan).any { row -> row.offeringSemester?.contains("summer", true) == true || state.courses.firstOrNull { it.code == row.courseId }?.curriculumTerm == SemesterTerm.YEAR3_SUMMER }) "Included" else "Not listed" },
                    "Remaining subjects" to { plan: StoredAcademicPlan -> "${details(plan).count { row -> state.courseStatusMap[row.courseId] != CourseStatus.COMPLETED || row.courseId in failedCodes }} planned" },
                    "Curriculum compliance" to { plan: StoredAcademicPlan ->
                        val gaps = missingRequired(plan)
                        val prereqs = prerequisiteGaps(plan)
                        val overLimit = termCredits(plan).filterValues { it > 24 }
                        val unavailable = details(plan).filter { it.offeringStatus == "UNAVAILABLE" }.map { it.courseId }.distinct()
                        val unconfirmed = details(plan).filter { !it.offeringConfirmed && it.offeringStatus != "SCHEDULED" }.map { it.courseId }
                        when {
                            gaps.isNotEmpty() -> "Missing: ${gaps.take(5).joinToString()}${if (gaps.size > 5) "…" else ""}"
                            prereqs.isNotEmpty() -> "Prerequisite gaps: ${prereqs.take(4).joinToString()}"
                            overLimit.isNotEmpty() -> "Term load exceeds 24 units: ${overLimit.entries.joinToString { "T${it.key} ${it.value}u" }}"
                            unavailable.isNotEmpty() -> "Confirmed unavailable for planned term: ${unavailable.joinToString()}"
                            unconfirmed.isNotEmpty() -> "Subject offerings need verification (${unconfirmed.distinct().size})"
                            else -> "No listed required-course or prerequisite gaps detected; verify elective rules with adviser"
                        }
                    }
                )
                rows.forEach { (label, value) ->
                    Row(Modifier.padding(vertical = 7.dp)) {
                        Text(label, Modifier.width(170.dp), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                        plans.forEach { Text(value(it), Modifier.width(220.dp).padding(end = 10.dp), style = MaterialTheme.typography.bodySmall) }
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}
