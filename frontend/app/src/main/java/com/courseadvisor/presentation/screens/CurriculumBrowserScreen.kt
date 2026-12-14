package com.courseadvisor.presentation.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.courseadvisor.presentation.components.CourseCard
import com.courseadvisor.presentation.theme.CharcoalCardBorder
import com.courseadvisor.presentation.theme.CharcoalSurfaceContainer
import com.courseadvisor.presentation.theme.StatusPassed
import com.courseadvisor.presentation.theme.TealAccent
import com.courseadvisor.presentation.viewmodel.MainUiState

@Composable
fun CurriculumBrowserScreen(
    state: MainUiState,
    onStatusChange: (String, CourseStatus) -> Unit,
    onCourseClick: (Course) -> Unit,
    onImportCatalog: ((String, String) -> Unit)? = null,
    onOpenSubjectComparison: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedTermFilter by remember { mutableStateOf<SemesterTerm?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showImportDialog by remember { mutableStateOf(false) }

    val terms = SemesterTerm.entries

    // Overall curriculum unit calculations
    val totalCurriculumUnits = 183
    val completedUnits = state.courses
        .filter { state.courseStatusMap[it.code] == CourseStatus.COMPLETED }
        .sumOf { it.totalUnits }
    val progressFraction = if (totalCurriculumUnits > 0) completedUnits.toFloat() / totalCurriculumUnits.toFloat() else 0f

    val filteredCourses = state.courses.filter { course ->
        (selectedTermFilter == null || course.curriculumTerm == selectedTermFilter) &&
                (searchQuery.isBlank() ||
                        course.code.contains(searchQuery, ignoreCase = true) ||
                        course.title.contains(searchQuery, ignoreCase = true))
    }

    val isSenior = com.courseadvisor.presentation.theme.LocalSeniorMode.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Curriculum Browser",
                        fontSize = if (isSenior) 24.sp else 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${state.student?.degreeProgram ?: "BS Fisheries"} (${state.courses.sumOf { it.totalUnits }} Total Units)",
                        fontSize = if (isSenior) 15.sp else 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (onImportCatalog != null) {
                    androidx.compose.material3.OutlinedButton(
                        onClick = { showImportDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(if (isSenior) 48.dp else 42.dp)
                    ) {
                        Text(
                            "Import Catalog",
                            fontSize = if (isSenior) 13.sp else 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Overall Progress Summary Banner
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, CharcoalCardBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Curriculum Progress",
                            fontSize = if (isSenior) 16.sp else 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$completedUnits / $totalCurriculumUnits units (${(progressFraction * 100).toInt()}%)",
                            fontSize = if (isSenior) 15.sp else 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TealAccent
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { progressFraction },
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = CharcoalCardBorder,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isSenior) 10.dp else 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Search Bar with Clear action (Accessible 52dp height)
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        "Search course code or title...",
                        fontSize = if (isSenior) 15.sp else 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(if (isSenior) 24.dp else 20.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear search",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = CharcoalCardBorder,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isSenior) 56.dp else 52.dp),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Horizontally Scrollable Semester Chip Filter (Min 44dp height for easy tapping)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    FilterChip(
                        selected = selectedTermFilter == null,
                        onClick = { selectedTermFilter = null },
                        label = {
                            Text(
                                "All Terms",
                                fontSize = if (isSenior) 14.sp else 12.sp,
                                fontWeight = if (selectedTermFilter == null) FontWeight.ExtraBold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(
                            if (selectedTermFilter == null) 1.5.dp else 1.dp,
                            if (selectedTermFilter == null) MaterialTheme.colorScheme.primary else CharcoalCardBorder
                        ),
                        modifier = Modifier.height(if (isSenior) 44.dp else 38.dp)
                    )
                }
                items(terms) { term ->
                    val isSelected = selectedTermFilter == term
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedTermFilter = if (isSelected) null else term },
                        label = {
                            Text(
                                term.displayName,
                                fontSize = if (isSenior) 14.sp else 12.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(
                            if (isSelected) 1.5.dp else 1.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary else CharcoalCardBorder
                        ),
                        modifier = Modifier.height(if (isSenior) 44.dp else 38.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }

        item {
            OutlinedButton(onClick = onOpenSubjectComparison, modifier = Modifier.fillMaxWidth()) {
                Text("Compare elective subjects")
            }
        }

        // Empty Search / Filter Result State
        if (filteredCourses.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, CharcoalCardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No courses match your filter",
                            fontSize = if (isSenior) 18.sp else 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Try clearing your search query or choosing 'All Terms' above.",
                            fontSize = if (isSenior) 15.sp else 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        OutlinedButton(
                            onClick = {
                                searchQuery = ""
                                selectedTermFilter = null
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(if (isSenior) 48.dp else 42.dp)
                        ) {
                            Text("Reset Search & Filters", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else if (selectedTermFilter != null) {
            // When filtering by a single term, display semester stats header
            val termCourses = state.courses.filter { it.curriculumTerm == selectedTermFilter }
            val termTotalUnits = termCourses.sumOf { it.totalUnits }
            val termCompletedUnits = termCourses
                .filter { state.courseStatusMap[it.code] == CourseStatus.COMPLETED }
                .sumOf { it.totalUnits }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedTermFilter!!.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "$termCompletedUnits / $termTotalUnits units completed",
                        style = MaterialTheme.typography.bodySmall,
                        color = TealAccent,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            items(filteredCourses, key = { it.code }) { course ->
                CourseCard(
                    course = course,
                    status = state.courseStatusMap[course.code] ?: CourseStatus.NOT_TAKEN,
                    onStatusChange = { onStatusChange(course.code, it) },
                    onClick = { onCourseClick(course) }
                )
            }
        } else {
            // Group by Semester Term with headers showing total units
            val grouped = filteredCourses.groupBy { it.curriculumTerm }
            for (term in terms) {
                val coursesInTerm = grouped[term].orEmpty()
                if (coursesInTerm.isNotEmpty()) {
                    val termTotalUnits = state.courses.filter { it.curriculumTerm == term }.sumOf { it.totalUnits }
                    val termCompletedUnits = state.courses
                        .filter { it.curriculumTerm == term && state.courseStatusMap[it.code] == CourseStatus.COMPLETED }
                        .sumOf { it.totalUnits }

                    item {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                            border = BorderStroke(1.dp, CharcoalCardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp, bottom = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = term.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "$termCompletedUnits / $termTotalUnits units ($termTotalUnits u total)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TealAccent,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    items(coursesInTerm, key = { it.code }) { course ->
                        CourseCard(
                            course = course,
                            status = state.courseStatusMap[course.code] ?: CourseStatus.NOT_TAKEN,
                            onStatusChange = { onStatusChange(course.code, it) },
                            onClick = { onCourseClick(course) }
                        )
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showImportDialog && onImportCatalog != null) {
        ImportCatalogDialog(
            onDismiss = { showImportDialog = false },
            onImport = { payload, passphrase ->
                onImportCatalog(payload, passphrase)
                showImportDialog = false
            }
        )
    }
}
