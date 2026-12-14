package com.courseadvisor.presentation.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.courseadvisor.core.model.Course
import com.courseadvisor.core.model.CourseOffering
import com.courseadvisor.core.model.CourseStatus
import com.courseadvisor.core.model.OfferingStatus
import com.courseadvisor.presentation.viewmodel.MainUiState
import com.courseadvisor.presentation.theme.MainColorBlue
import com.courseadvisor.presentation.theme.StatusDanger
import com.courseadvisor.presentation.theme.StatusPassed
import com.courseadvisor.presentation.theme.StatusCurrentlyTaking

private val offeringTerms = listOf("1st Semester", "2nd Semester", "Summer")
private val academicYears = (2025..2035).map { "$it-${it + 1}" }
private fun defaultAcademicYear(): String {
    val year = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
    return "$year-${year + 1}"
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun AdminCourseOfferingPanel(state: MainUiState, onSave: (String, String, String, OfferingStatus, String) -> Unit) {
    var courseCode by remember { mutableStateOf(state.courses.firstOrNull()?.code.orEmpty()) }
    var year by remember { mutableStateOf(state.courseOfferings.firstOrNull()?.academicYear ?: defaultAcademicYear()) }
    var semester by remember { mutableStateOf(offeringTerms.first()) }
    var status by remember { mutableStateOf(OfferingStatus.UNCONFIRMED) }
    var remarks by remember { mutableStateOf("") }
    var courseMenu by remember { mutableStateOf(false) }
    var yearMenu by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Course Offering Manager", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("Manually record department-confirmed availability. Unconfirmed entries remain tentative in student roadmaps.", style = MaterialTheme.typography.bodySmall)
        ExposedDropdownMenuBox(expanded = courseMenu, onExpandedChange = { courseMenu = it }) {
            OutlinedTextField(value = courseCode, onValueChange = {}, readOnly = true, label = { Text("Subject") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(courseMenu) }, modifier = Modifier.menuAnchor().fillMaxWidth())
            ExposedDropdownMenu(expanded = courseMenu, onDismissRequest = { courseMenu = false }) {
                state.courses.forEach { course -> DropdownMenuItem(text = { Text("${course.code} · ${course.title}") }, onClick = { courseCode = course.code; courseMenu = false }) }
            }
        }
        ExposedDropdownMenuBox(expanded = yearMenu, onExpandedChange = { yearMenu = it }) {
            OutlinedTextField(value = year, onValueChange = { year = it.filter { char -> char.isDigit() || char == '-' }.take(9) }, label = { Text("Academic year (e.g. 2026-2027)") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(yearMenu) }, modifier = Modifier.menuAnchor().fillMaxWidth())
            ExposedDropdownMenu(expanded = yearMenu, onDismissRequest = { yearMenu = false }) {
                academicYears.forEach { option -> DropdownMenuItem(text = { Text(option) }, onClick = { year = option; yearMenu = false }) }
            }
        }
        Text("Semester", fontWeight = FontWeight.SemiBold)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            offeringTerms.forEach { term ->
                FilterChip(
                    selected = semester == term,
                    onClick = { semester = term },
                    label = { Text(term, maxLines = 1, softWrap = false) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Text("Offering status", fontWeight = FontWeight.SemiBold)
        OfferingStatus.entries.forEach { option -> FilterChip(status == option, { status = option }, label = { Text(option.displayName) }) }
        OutlinedTextField(value = remarks, onValueChange = { remarks = it }, label = { Text("Remarks (optional)") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = { onSave(courseCode, year, semester, status, remarks) }, enabled = courseCode.isNotBlank() && year.matches(Regex("20\\d{2}-20\\d{2}")), modifier = Modifier.fillMaxWidth()) { Text("Save offering revision") }
        HorizontalDivider()
        Text("Recorded offerings and history", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        OutlinedTextField(search, { search = it }, label = { Text("Search code, description, year or semester") }, modifier = Modifier.fillMaxWidth())
        val courseMap = state.courses.associateBy { it.id }
        state.courseOfferingHistory.filter { offering ->
            val course = courseMap[offering.courseId]
            listOf(offering.courseCode, course?.title.orEmpty(), offering.academicYear, offering.semester).any { it.contains(search, ignoreCase = true) }
        }.forEach { offering ->
            OfferingRecordCard(offering, courseMap[offering.courseId]) {
                courseCode = offering.courseCode; year = offering.academicYear; semester = offering.semester
                status = offering.status; remarks = offering.remarks
            }
        }
        if (state.courseOfferingHistory.isEmpty()) Text("No official offering records yet. Add one only after checking the department's schedule.")
    }
}

@Composable
fun CourseOfferingCalendarScreen(state: MainUiState) {
    var search by remember { mutableStateOf("") }
    var year by remember { mutableStateOf(state.courseOfferings.firstOrNull()?.academicYear ?: defaultAcademicYear()) }
    var semester by remember { mutableStateOf("1st Semester") }
    var remainingOnly by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Course Offering Calendar", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Eligibility and offering confirmation are shown separately. Missing records are unconfirmed, never assumed available.")
        OutlinedTextField(search, { search = it }, label = { Text("Search subjects") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(year, { year = it.filter { char -> char.isDigit() || char == '-' }.take(9) }, label = { Text("Academic year") }, modifier = Modifier.fillMaxWidth())
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            offeringTerms.forEach { term ->
                FilterChip(
                    selected = semester == term,
                    onClick = { semester = term },
                    label = { Text(term, maxLines = 1, softWrap = false) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Checkbox(remainingOnly, { remainingOnly = it })
            Text("Show remaining subjects only")
        }
        val offerings = state.courseOfferings.filter { it.academicYear == year && it.semester.equals(semester, true) }.associateBy { it.courseId }
        val courses = state.courses.filter { course ->
            val remaining = state.courseStatusMap[course.code] != CourseStatus.COMPLETED
            (!remainingOnly || remaining) && listOf(course.code, course.title, course.description).any { it.contains(search, true) }
        }
        Text("${courses.size} subjects", style = MaterialTheme.typography.labelLarge)
        courses.forEach { course ->
            val offering = offerings[course.id]
            val prerequisitesComplete = course.prerequisites.all { state.courseStatusMap[it] == CourseStatus.COMPLETED }
            OfferingCalendarCard(course, year, semester, offering, prerequisitesComplete)
        }
    }
}

@Composable
private fun OfferingRecordCard(offering: CourseOffering, course: Course?, onEdit: () -> Unit) {
    val tint = offeringColor(offering.status)
    Card(Modifier.fillMaxWidth().clickable(onClick = onEdit), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${offering.courseCode} · ${course?.title.orEmpty()}", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(if (offering.isCurrent) "Current" else "History", color = tint, fontWeight = FontWeight.SemiBold)
            }
            Text("AY ${offering.academicYear} · ${offering.semester} · ${offering.status.displayName}")
            Text("${offering.remarks.ifBlank { "No remarks" }} · ${offering.updatedBy} · ${java.text.DateFormat.getDateTimeInstance().format(java.util.Date(offering.lastUpdated))}", style = MaterialTheme.typography.bodySmall)
            Text("Source: ${offering.dataSource}", style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun OfferingCalendarCard(course: Course, year: String, semester: String, offering: CourseOffering?, prerequisitesComplete: Boolean) {
    val status = offering?.status ?: OfferingStatus.UNCONFIRMED
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    Text("${course.code} · ${course.title}", fontWeight = FontWeight.Bold)
                    Text("${course.totalUnits} credits · AY $year · $semester", style = MaterialTheme.typography.bodySmall)
                }
                Text(status.displayName, color = offeringColor(status), fontWeight = FontWeight.Bold)
            }
            Text(if (prerequisitesComplete) "Prerequisites: Eligible" else "Prerequisites: Not yet complete", color = if (prerequisitesComplete) MainColorBlue else MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium)
            Text(offering?.remarks?.takeIf { it.isNotBlank() } ?: if (offering == null) "No confirmed record for this term. Availability needs verification." else "No additional remarks.", style = MaterialTheme.typography.bodySmall)
            offering?.let { Text("Updated by ${it.updatedBy} · Source ${it.dataSource}", style = MaterialTheme.typography.labelSmall) }
        }
    }
}

@Composable
private fun offeringColor(status: OfferingStatus) = when (status) {
    OfferingStatus.SCHEDULED -> StatusPassed
    OfferingStatus.UNCONFIRMED -> StatusCurrentlyTaking
    OfferingStatus.UNAVAILABLE -> StatusDanger
}
