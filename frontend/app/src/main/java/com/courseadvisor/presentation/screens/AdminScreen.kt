package com.courseadvisor.presentation.screens

import android.widget.Toast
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.courseadvisor.core.catalog.CatalogFix
import com.courseadvisor.core.catalog.IssueSeverity
import com.courseadvisor.core.catalog.IssueType
import com.courseadvisor.core.model.Course
import com.courseadvisor.core.model.SemesterTerm
import com.courseadvisor.presentation.theme.CharcoalCardBorder
import com.courseadvisor.presentation.theme.CharcoalSurface
import com.courseadvisor.presentation.theme.CharcoalSurfaceContainer
import com.courseadvisor.presentation.theme.PurplePrimary
import com.courseadvisor.presentation.theme.StatusPassed
import com.courseadvisor.presentation.theme.StatusPassedBg
import com.courseadvisor.presentation.theme.TealAccent
import com.courseadvisor.presentation.util.ShareHelper
import com.courseadvisor.presentation.viewmodel.MainUiState
import com.courseadvisor.presentation.viewmodel.MainViewModel

@Composable
fun AdminScreen(
    state: MainUiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedAdminTab by remember { mutableIntStateOf(0) }
    var showAddEditDialog by remember { mutableStateOf(false) }
    var courseToEdit by remember { mutableStateOf<Course?>(null) }
    var showPublishDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Admin Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Curriculum Administration",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Prepare curriculum, validate cycles & publish encrypted catalogs.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Diagnostic summary banner
        val report = state.catalogValidationReport
        val hasCycleErrors = report?.cycles?.isNotEmpty() == true
        val errorCount = report?.errors?.size ?: 0
        val warningCount = report?.warnings?.size ?: 0

        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (hasCycleErrors || errorCount > 0) com.courseadvisor.presentation.theme.StatusDangerBg else StatusPassedBg
            ),
            border = BorderStroke(1.dp, if (hasCycleErrors || errorCount > 0) com.courseadvisor.presentation.theme.StatusDanger else StatusPassed),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (hasCycleErrors || errorCount > 0) Icons.Default.Warning else Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = if (hasCycleErrors || errorCount > 0) com.courseadvisor.presentation.theme.StatusDanger else StatusPassed,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (hasCycleErrors) "Circular Prerequisite Errors ($errorCount)"
                        else if (errorCount > 0) "Curriculum Integrity Errors ($errorCount)"
                        else "Catalog Integrity: Verified & Publishable",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (hasCycleErrors) "Cycles detected in prerequisite graph. Fix errors before publishing."
                        else "${state.courses.size} courses • ${state.courses.sumOf { it.totalUnits }} total units • $warningCount warnings",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (hasCycleErrors) {
                    Button(
                        onClick = { selectedAdminTab = 1 },
                        colors = ButtonDefaults.buttonColors(containerColor = com.courseadvisor.presentation.theme.StatusDanger),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Fix Cycles", fontSize = 11.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Tabs
        TabRow(
            selectedTabIndex = selectedAdminTab,
            containerColor = CharcoalSurface,
            contentColor = PurplePrimary
        ) {
            Tab(
                selected = selectedAdminTab == 0,
                onClick = { selectedAdminTab = 0 },
                text = { Text("Catalog (${state.courses.size})") }
            )
            Tab(
                selected = selectedAdminTab == 1,
                onClick = { selectedAdminTab = 1 },
                text = { Text("Cycle Engine") }
            )
            Tab(
                selected = selectedAdminTab == 2,
                onClick = { selectedAdminTab = 2 },
                text = { Text("Publish & Import") }
            )
            Tab(
                selected = selectedAdminTab == 3,
                onClick = { selectedAdminTab = 3 },
                text = { Text("Offerings") }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (selectedAdminTab) {
            0 -> AdminCatalogTab(
                courses = state.courses,
                onAddCourse = {
                    courseToEdit = null
                    showAddEditDialog = true
                },
                onEditCourse = { course ->
                    courseToEdit = course
                    showAddEditDialog = true
                },
                onDeleteCourse = { code ->
                    viewModel.deleteCourse(code)
                }
            )
            1 -> AdminCyclesTab(
                report = state.catalogValidationReport,
                onApplyFix = { fix ->
                    viewModel.applyCatalogFix(fix)
                },
                onRevalidate = {
                    viewModel.validateCurriculum()
                }
            )
            2 -> AdminPublishTab(
                state = state,
                onOpenPublish = { showPublishDialog = true },
                onOpenImport = { showImportDialog = true }
            )
            3 -> AdminCourseOfferingPanel(state = state, onSave = { code, year, semester, status, remarks ->
                viewModel.saveCourseOffering(code, year, semester, status, remarks)
            })
        }
    }

    if (showAddEditDialog) {
        CourseAddEditDialog(
            existingCourse = courseToEdit,
            allCourses = state.courses,
            onDismiss = { showAddEditDialog = false },
            onSave = { course ->
                viewModel.saveEditedCourse(course)
                showAddEditDialog = false
            }
        )
    }

    if (showPublishDialog) {
        PublishCatalogDialog(
            state = state,
            onDismiss = { showPublishDialog = false },
            onPublish = { passphrase, publisher ->
                val result = viewModel.publishCatalog(passphrase, publisher)
                result.onSuccess { sealed ->
                    showPublishDialog = false
                    ShareHelper.shareEncryptedPayload(
                        context = context,
                        title = "CourseAdvisor Curriculum Package",
                        payload = sealed,
                        suggestedFileName = "curriculum_msu_naawan.cacatalog"
                    )
                }.onFailure { err ->
                    Toast.makeText(context, err.message ?: "Publishing failed", Toast.LENGTH_LONG).show()
                }
            }
        )
    }

    if (showImportDialog) {
        ImportCatalogDialog(
            onDismiss = { showImportDialog = false },
            onImport = { payload, passphrase ->
                val result = viewModel.importCatalogPackage(payload, passphrase)
                result.onSuccess {
                    showImportDialog = false
                    Toast.makeText(context, "Catalog updated successfully!", Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    Toast.makeText(context, err.message ?: "Import failed", Toast.LENGTH_LONG).show()
                }
            }
        )
    }
}

@Composable
private fun AdminCatalogTab(
    courses: List<Course>,
    onAddCourse: () -> Unit,
    onEditCourse: (Course) -> Unit,
    onDeleteCourse: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filtered = courses.filter {
        it.code.contains(searchQuery, ignoreCase = true) || it.title.contains(searchQuery, ignoreCase = true)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search catalog...") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = onAddCourse,
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add Course")
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filtered) { course ->
                Card(
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                    border = BorderStroke(1.dp, CharcoalCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = course.code,
                                    fontWeight = FontWeight.Bold,
                                    color = PurplePrimary,
                                    fontSize = 14.sp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${course.totalUnits}u (lec ${course.lectureUnits}, lab ${course.labUnits})",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = course.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "${course.curriculumTerm.displayName} • Prerequisites: ${
                                    if (course.prerequisites.isEmpty()) "None" else course.prerequisites.joinToString()
                                }",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row {
                            IconButton(onClick = { onEditCourse(course) }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit", tint = TealAccent)
                            }
                            IconButton(onClick = { onDeleteCourse(course.code) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFEF5350))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminCyclesTab(
    report: com.courseadvisor.core.catalog.ValidationReport?,
    onApplyFix: (CatalogFix) -> Unit,
    onRevalidate: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Prerequisite Graph Validation",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
                OutlinedButton(
                    onClick = onRevalidate,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Re-validate")
                }
            }
        }

        if (report == null || report.issues.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = StatusPassedBg),
                    border = BorderStroke(1.dp, StatusPassed),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Zero Circular Dependencies",
                            fontWeight = FontWeight.Bold,
                            color = StatusPassed
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tarjan SCC cycle analysis confirmed that the curriculum graph is a strict Directed Acyclic Graph (DAG). All courses can be scheduled topologically.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(report.issues) { issue ->
                val isError = issue.severity == IssueSeverity.ERROR
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isError) com.courseadvisor.presentation.theme.StatusDangerBg else CharcoalSurface
                    ),
                    border = BorderStroke(1.dp, if (isError) com.courseadvisor.presentation.theme.StatusDanger else CharcoalCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (isError) Icons.Default.Error else Icons.Default.Warning,
                                contentDescription = null,
                                tint = if (isError) com.courseadvisor.presentation.theme.StatusDanger else com.courseadvisor.presentation.theme.StatusWarning,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = issue.type.name.replace('_', ' '),
                                fontWeight = FontWeight.Bold,
                                color = if (isError) com.courseadvisor.presentation.theme.StatusDanger else com.courseadvisor.presentation.theme.StatusWarning,
                                fontSize = 12.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = issue.message,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        if (issue.cyclePath.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = com.courseadvisor.presentation.theme.StatusWarningBg,
                                border = BorderStroke(1.dp, com.courseadvisor.presentation.theme.StatusWarningBorder)
                            ) {
                                Text(
                                    text = "Cycle Trace: ${issue.cyclePath.joinToString(" → ")}",
                                    fontSize = 11.sp,
                                    color = com.courseadvisor.presentation.theme.StatusWarning,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }

                        if (issue.fixes.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Recommended One-Click Fixes:",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = TealAccent
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            issue.fixes.forEach { fix ->
                                Button(
                                    onClick = { onApplyFix(fix) },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp)
                                ) {
                                    Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(fix.label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminPublishTab(
    state: MainUiState,
    onOpenPublish: () -> Unit,
    onOpenImport: () -> Unit
) {
    val report = state.catalogValidationReport
    val canPublish = report?.isPublishable == true

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                border = BorderStroke(1.dp, CharcoalCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.FileUpload, contentDescription = null, tint = PurplePrimary)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Publish Catalog Data",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Packages the current curriculum into an encrypted CourseAdvisor file (.cacatalog). Protected with AES-256-GCM and PBKDF2 key derivation.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onOpenPublish,
                        enabled = canPublish,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Publish & Share Catalog")
                    }
                    if (!canPublish) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Publishing locked: Please resolve all cycle errors in the Cycle Engine tab first.",
                            fontSize = 11.sp,
                            color = Color(0xFFEF5350)
                        )
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CharcoalSurface),
                border = BorderStroke(1.dp, CharcoalCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.FileDownload, contentDescription = null, tint = TealAccent)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Update / Import Catalog",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Import an updated curriculum package (.cacatalog file or encrypted text). Replaces the active catalog after verifying cycle freedom and cryptographic integrity.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onOpenImport,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Decrypt & Import Catalog")
                    }
                }
            }
        }
    }
}

@Composable
fun CourseAddEditDialog(
    existingCourse: Course?,
    allCourses: List<Course>,
    onDismiss: () -> Unit,
    onSave: (Course) -> Unit
) {
    var code by remember { mutableStateOf(existingCourse?.code ?: "") }
    var title by remember { mutableStateOf(existingCourse?.title ?: "") }
    var lectureUnits by remember { mutableStateOf(existingCourse?.lectureUnits?.toString() ?: "3") }
    var labUnits by remember { mutableStateOf(existingCourse?.labUnits?.toString() ?: "0") }
    var selectedTerm by remember { mutableStateOf(existingCourse?.curriculumTerm ?: SemesterTerm.YEAR1_SEM1) }
    var selectedPrereqs by remember { mutableStateOf(existingCourse?.prerequisites?.toSet() ?: emptySet()) }
    var difficulty by remember { mutableStateOf(existingCourse?.defaultDifficulty?.toString() ?: "5.0") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (existingCourse == null) "Add Curriculum Subject" else "Edit ${existingCourse.code}")
        },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it.uppercase() },
                        label = { Text("Course Code (e.g. FIS125)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Course Title") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = lectureUnits,
                            onValueChange = { lectureUnits = it },
                            label = { Text("Lec Units") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = labUnits,
                            onValueChange = { labUnits = it },
                            label = { Text("Lab Units") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    OutlinedTextField(
                        value = difficulty,
                        onValueChange = { difficulty = it },
                        label = { Text("Baseline Difficulty (1-10)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Text("Curriculum Term Placement:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    SemesterTerm.entries.forEach { term ->
                        FilterChip(
                            selected = selectedTerm == term,
                            onClick = { selectedTerm = term },
                            label = { Text(term.displayName, fontSize = 11.sp) },
                            modifier = Modifier.padding(vertical = 1.dp)
                        )
                    }
                }
                item {
                    Text("Prerequisites (${selectedPrereqs.size} selected):", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    allCourses.filter { it.code != code }.forEach { c ->
                        val isSelected = c.code in selectedPrereqs
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedPrereqs = if (isSelected) selectedPrereqs - c.code else selectedPrereqs + c.code
                            },
                            label = { Text("${c.code} (${c.title})", fontSize = 11.sp) },
                            modifier = Modifier.padding(vertical = 1.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val lec = lectureUnits.toIntOrNull() ?: 3
                    val lab = labUnits.toIntOrNull() ?: 0
                    val diff = difficulty.toDoubleOrNull() ?: 5.0
                    val newCourse = Course(
                        id = existingCourse?.id ?: code,
                        code = code.trim(),
                        title = title.trim(),
                        lectureUnits = lec,
                        labUnits = lab,
                        totalUnits = lec + lab,
                        curriculumTerm = selectedTerm,
                        prerequisites = selectedPrereqs.toList(),
                        defaultDifficulty = diff
                    )
                    onSave(newCourse)
                },
                enabled = code.isNotBlank() && title.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun PublishCatalogDialog(
    state: MainUiState,
    onDismiss: () -> Unit,
    onPublish: (passphrase: String, publisher: String) -> Unit
) {
    var passphrase by remember { mutableStateOf("") }
    var publisher by remember { mutableStateOf("Academic Registrar") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Publish & Encrypt Catalog") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Encrypt curriculum with AES-256-GCM. Students and Advisors will need this passphrase to import the catalog.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = publisher,
                    onValueChange = { publisher = it },
                    label = { Text("Publisher Authority") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    label = { Text("Passphrase (min 6 characters)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onPublish(passphrase, publisher) },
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

@Composable
fun ImportCatalogDialog(
    onDismiss: () -> Unit,
    onImport: (payload: String, passphrase: String) -> Unit
) {
    val context = LocalContext.current
    var payload by remember { mutableStateOf("") }
    var passphrase by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Import Catalog Package") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Paste the encrypted catalog package payload (.cacatalog) and enter the passphrase.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = {
                        val clip = ShareHelper.getFromClipboard(context)
                        if (!clip.isNullOrBlank()) payload = clip
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Paste From Clipboard")
                }
                OutlinedTextField(
                    value = payload,
                    onValueChange = { payload = it },
                    label = { Text("Encrypted Payload") },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    label = { Text("Passphrase") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onImport(payload, passphrase) },
                enabled = payload.isNotBlank() && passphrase.isNotBlank()
            ) {
                Text("Decrypt & Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
