package com.courseadvisor.presentation.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.courseadvisor.core.model.CourseStatus
import com.courseadvisor.core.platform.CalendarIcsExporter
import com.courseadvisor.core.platform.CrossPlatformCalendarEvent
import com.courseadvisor.data.model.PersonalAcademicActivity
import com.courseadvisor.data.model.PersonalStudyGoal
import com.courseadvisor.data.model.PersonalStudyPlan
import com.courseadvisor.data.model.PersonalStudySession
import com.courseadvisor.presentation.theme.CharcoalCardBorder
import com.courseadvisor.presentation.theme.CharcoalSurface
import com.courseadvisor.presentation.theme.MainColorBlue
import com.courseadvisor.presentation.theme.MainColorBlueContainer
import com.courseadvisor.presentation.theme.TealAccent
import com.courseadvisor.presentation.util.ShareHelper
import com.courseadvisor.presentation.viewmodel.MainUiState
import com.courseadvisor.presentation.util.LocalAcademicReminder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import kotlinx.serialization.json.Json
import java.util.UUID

private val plannerJson = Json { ignoreUnknownKeys = true }
private val dayNames = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

@Composable
fun StudyPlannerScreen(state: MainUiState, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val studentId = state.student?.studentId ?: state.loggedInStudentId ?: "student_default"
    val prefs = remember { context.getSharedPreferences("courseadvisor_personal_study_plans", 0) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val saved = runCatching { plannerJson.decodeFromString<PersonalStudyPlan>(prefs.getString(studentId, null) ?: "") }.getOrDefault(PersonalStudyPlan())
            saved.activities.filterNot { it.completed }.forEach { LocalAcademicReminder.schedule(context, it) }
        }
    }
    var plan by remember(studentId) {
        mutableStateOf(runCatching { plannerJson.decodeFromString<PersonalStudyPlan>(prefs.getString(studentId, null) ?: "") }.getOrDefault(PersonalStudyPlan()))
    }
    var selectedDay by remember { mutableIntStateOf(0) }
    var hoursText by remember(plan.availableHours) { mutableStateOf(plan.availableHours.toString()) }
    var sessionLengthText by remember(plan.sessionMinutes) { mutableStateOf(plan.sessionMinutes.toString()) }
    var goalCode by remember { mutableStateOf("") }
    var goalTitle by remember { mutableStateOf("") }
    var goalDate by remember { mutableStateOf("") }
    var activityTitle by remember { mutableStateOf("") }
    var activityCode by remember { mutableStateOf("") }
    var activityNotes by remember { mutableStateOf("") }
    var activityDate by remember { mutableStateOf("") }
    var activityType by remember { mutableStateOf("Assignment") }
    var monthDeadlineView by remember { mutableStateOf(false) }
    var customSessionTitle by remember { mutableStateOf("") }
    var customSessionCode by remember { mutableStateOf("") }
    var reminderMinutes by remember { mutableIntStateOf(1440) }
    var weekView by remember { mutableStateOf(false) }

    fun save(next: PersonalStudyPlan) {
        plan = next
        prefs.edit().putString(studentId, plannerJson.encodeToString(PersonalStudyPlan.serializer(), next)).apply()
    }
    LaunchedEffect(plan.activities) {
        plan.activities.forEach { activity ->
            if (activity.completed) LocalAcademicReminder.cancel(context, activity.id) else LocalAcademicReminder.schedule(context, activity)
        }
    }
    val chosenPlan = state.smartPlannerResult?.getPlan(state.selectedPlanType)
    val enrolled = state.courses.filter { state.courseStatusMap[it.code] == CourseStatus.IN_PROGRESS }
    val currentCourses = (enrolled + chosenPlan?.roadmap?.semesters?.firstOrNull()?.courses.orEmpty().map { it.course })
        .distinctBy { it.code }
    val difficultyOrder = currentCourses.sortedByDescending { course ->
        (state.difficultyMap[course.code] ?: course.defaultDifficulty) * (11.0 - (state.foundationConfidence[course.code] ?: state.studentConfidence))
    }
    val doneSessions = plan.sessions.count { it.completed }
    val upcoming = plan.activities.filterNot { it.completed }.sortedBy { it.dueDateTime }
    val allClassRecords = state.enrolledCorSchedule
    val dayClassRecords = allClassRecords.filter { matchesDay(it.schedule, selectedDay + 1) }
    val selectedDaySessions = plan.sessions.filter { weekView || it.dayOfWeek == selectedDay + 1 }.sortedWith(compareBy<PersonalStudySession> { it.dayOfWeek }.thenBy { it.startMinute })

    LazyColumn(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Personal Study Planner", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Optional weekly organizer · personal activities stay separate from grades and enrollment records.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CharcoalSurface), shape = RoundedCornerShape(16.dp), border = androidx.compose.foundation.BorderStroke(1.dp, CharcoalCardBorder)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Study plan progress", fontWeight = FontWeight.Bold)
                    Text("${plan.sessions.size} study sessions · $doneSessions completed · ${plan.sessions.size - doneSessions} pending")
                    Text("${plan.goals.count { it.completed }} of ${plan.goals.size} goals completed · ${upcoming.size} upcoming deadline(s)", style = MaterialTheme.typography.bodySmall)
                    if (chosenPlan != null) Text("Suggested from ${state.selectedPlanType.title} · ${chosenPlan.workloadClassification.label}", color = TealAccent, style = MaterialTheme.typography.bodySmall)
                    if (plan.sourcePlan.isNotBlank() && plan.sourcePlan != state.selectedPlanType.name) Text("Your selected semester plan changed. Review or regenerate suggestions; personal goals and deadlines are preserved.", color = MaterialTheme.colorScheme.tertiary, style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(
                        onClick = {
                            val sessionEvents = plan.sessions.filterNot { it.completed }.map { s ->
                                CrossPlatformCalendarEvent(
                                    uid = "session-${s.id}",
                                    title = "${s.subjectCode}: ${s.title}",
                                    description = "CourseAdvisor Study Session (${s.durationMinutes} min)",
                                    dayOfWeek = s.dayOfWeek,
                                    startMinuteOfDay = s.startMinute,
                                    durationMinutes = s.durationMinutes,
                                    reminderMinutesBefore = 30
                                )
                            }
                            val deadlineEvents = plan.activities.filterNot { it.completed }.map { a ->
                                CrossPlatformCalendarEvent(
                                    uid = "deadline-${a.id}",
                                    title = "${a.type}: ${a.title} (${a.subjectCode})",
                                    description = a.description.ifBlank { "CourseAdvisor Academic Deadline" },
                                    dueDateIso = a.dueDateTime,
                                    reminderMinutesBefore = a.reminderMinutes
                                )
                            }
                            val ics = CalendarIcsExporter.generateIcsCalendar(
                                studentName = state.student?.studentName ?: "Student",
                                degreeProgram = state.student?.degreeProgram ?: "BS Fisheries",
                                events = sessionEvents + deadlineEvents
                            )
                            ShareHelper.shareCalendarIcs(
                                context = context,
                                title = "CourseAdvisor Study & Deadline Calendar (.ics)",
                                icsContent = ics
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Export to Apple / Google Calendar (.ics)")
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CharcoalSurface), shape = RoundedCornerShape(16.dp), border = androidx.compose.foundation.BorderStroke(1.dp, CharcoalCardBorder)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Class timetable", fontWeight = FontWeight.Bold)
                    Text("Imported from your latest Certificate of Registration. Offering records do not include meeting times.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    DaySelectorRow(
                        selectedIndices = setOf(selectedDay),
                        onDayClick = { selectedDay = it }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = !weekView, onClick = { weekView = false }, label = { Text("Day view") })
                        FilterChip(selected = weekView, onClick = { weekView = true }, label = { Text("Week view") })
                    }
                    if (allClassRecords.isEmpty()) Text("No class meeting details are saved yet. Import a COR to view your enrolled class schedule.", style = MaterialTheme.typography.bodySmall)
                    else if (dayClassRecords.isEmpty()) Text("No imported class is listed for ${dayNames[selectedDay]}. Check the full weekly listing below if the COR uses a different day format.", style = MaterialTheme.typography.bodySmall)
                    else dayClassRecords.forEach { subject ->
                        Text("${subject.code} · ${subject.description.ifBlank { subject.matchedCourseTitle.orEmpty() }}", fontWeight = FontWeight.SemiBold)
                        Text("${subject.schedule.ifBlank { "Time not provided" }} · ${subject.room.ifBlank { "Room not provided" }}", style = MaterialTheme.typography.bodySmall)
                    }
                    Text("All imported classes (${allClassRecords.size})", fontWeight = FontWeight.SemiBold)
                    allClassRecords.forEach { subject -> Text("${subject.code}: ${subject.schedule.ifBlank { "Schedule TBA" }} · ${subject.room.ifBlank { "Location TBA" }}", style = MaterialTheme.typography.bodySmall) }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CharcoalSurface), shape = RoundedCornerShape(16.dp), border = androidx.compose.foundation.BorderStroke(1.dp, CharcoalCardBorder)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Suggested study sessions", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(hoursText, { hoursText = it.filter(Char::isDigit).take(2) }, Modifier.weight(1f), label = { Text("Hours / week") }, singleLine = true)
                        OutlinedTextField(sessionLengthText, { sessionLengthText = it.filter(Char::isDigit).take(3) }, Modifier.weight(1f), label = { Text("Minutes / session") }, singleLine = true)
                    }
                    DaySelectorRow(
                        selectedIndices = plan.preferredDays.map { it - 1 }.toSet(),
                        onDayClick = { index ->
                            val days = plan.preferredDays.toMutableSet().apply { if (index + 1 in this) remove(index + 1) else add(index + 1) }.sorted()
                            save(plan.copy(preferredDays = days))
                        }
                    )
                    Text("Selected subjects: ${currentCourses.joinToString { it.code }.ifBlank { "Choose a Smart Semester Plan or import enrolled courses" }}", style = MaterialTheme.typography.bodySmall)
                    Button(onClick = {
                        val hours = hoursText.toIntOrNull()?.coerceIn(1, 80) ?: 10
                        val length = sessionLengthText.toIntOrNull()?.coerceIn(15, 180) ?: 60
                        val days = plan.preferredDays.ifEmpty { listOf(1, 2, 3, 4, 5) }
                        val cap = (hours * 60 / length).coerceAtLeast(1)
                        val generated = mutableListOf<PersonalStudySession>()
                        difficultyOrder.take(cap).forEach { course ->
                            val placement = days.asSequence().flatMap { day -> (16 * 60..21 * 60 step 30).asSequence().map { day to it } }
                                .firstOrNull { (day, start) ->
                                    val end = start + length
                                    generated.none { it.dayOfWeek == day && start < it.startMinute + it.durationMinutes && end > it.startMinute } &&
                                        allClassRecords.none { record -> matchesDay(record.schedule, day) && classTimeOverlaps(record.schedule, start, end) }
                                }
                            if (placement != null) generated += PersonalStudySession(UUID.randomUUID().toString(), course.code, "Review ${course.title}", placement.first, placement.second, length)
                        }
                        save(plan.copy(sessions = plan.sessions.filter { it.isPersonal || it.completed } + generated, availableHours = hours, sessionMinutes = length, sourcePlan = state.selectedPlanType.name))
                    }, enabled = currentCourses.isNotEmpty()) { Text("Generate / refresh suggestions") }
                    Text("Suggestions use the chosen plan, course difficulty, and confidence. They are spread across your preferred days; confirm class-time conflicts against your imported timetable.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Add personal study activity", fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(customSessionCode, { customSessionCode = it }, Modifier.fillMaxWidth(), label = { Text("Subject code (optional)") }, singleLine = true)
                    OutlinedTextField(customSessionTitle, { customSessionTitle = it }, Modifier.fillMaxWidth(), label = { Text("Activity") }, singleLine = true)
                    Button(onClick = {
                        if (customSessionTitle.isNotBlank()) {
                            save(plan.copy(sessions = plan.sessions + PersonalStudySession(UUID.randomUUID().toString(), customSessionCode.trim().uppercase(), customSessionTitle.trim(), selectedDay + 1, 18 * 60, plan.sessionMinutes, isPersonal = true)))
                            customSessionTitle = ""; customSessionCode = ""
                        }
                    }) { Text("Add on ${dayNames[selectedDay]} at 6:00 PM") }
                    selectedDaySessions.forEach { session ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text("${session.subjectCode} · ${session.title}", fontWeight = FontWeight.SemiBold)
                                Text("${dayNames[(session.dayOfWeek - 1).coerceIn(0, 6)]} · ${timeLabel(session.startMinute)} · ${session.durationMinutes} min${if (session.isPersonal) " · Personal" else " · Suggested"}", style = MaterialTheme.typography.bodySmall)
                            }
                            TextButton(onClick = { save(plan.copy(sessions = plan.sessions.map { if (it.id == session.id) it.copy(completed = !it.completed) else it })) }) { Text(if (session.completed) "Undo" else "Done") }
                            TextButton(onClick = { save(plan.copy(sessions = plan.sessions.filterNot { it.id == session.id })) }) { Text("Remove") }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { save(plan.copy(sessions = plan.sessions.map { if (it.id == session.id) it.copy(dayOfWeek = if (it.dayOfWeek >= 7) 1 else it.dayOfWeek + 1) else it })) }) { Text("Move to next day") }
                            TextButton(onClick = { save(plan.copy(sessions = plan.sessions.map { if (it.id == session.id) it.copy(startMinute = (it.startMinute + 30).coerceAtMost(21 * 60)) else it })) }) { Text("Move +30 min") }
                        }
                    }
                    if (plan.sessions.isNotEmpty()) TextButton(onClick = { save(plan.copy(sessions = emptyList())) }) { Text("Clear suggested sessions") }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CharcoalSurface), shape = RoundedCornerShape(16.dp), border = androidx.compose.foundation.BorderStroke(1.dp, CharcoalCardBorder)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Subject study goals", fontWeight = FontWeight.Bold)
                    OutlinedTextField(goalCode, { goalCode = it }, Modifier.fillMaxWidth(), label = { Text("Subject code") }, singleLine = true)
                    OutlinedTextField(goalTitle, { goalTitle = it }, Modifier.fillMaxWidth(), label = { Text("Study goal") }, singleLine = true)
                    OutlinedTextField(goalDate, { goalDate = it }, Modifier.fillMaxWidth(), label = { Text("Target date (YYYY-MM-DD, optional)") }, singleLine = true)
                    Button(onClick = {
                        if (goalCode.isNotBlank() && goalTitle.isNotBlank()) {
                            save(plan.copy(goals = plan.goals + PersonalStudyGoal(UUID.randomUUID().toString(), goalCode.trim().uppercase(), goalTitle.trim(), goalDate.trim())))
                            goalCode = ""; goalTitle = ""; goalDate = ""
                        }
                    }) { Text("Add goal") }
                    plan.goals.forEach { goal ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${goal.subjectCode} · ${goal.title}${if (goal.targetDate.isNotBlank()) " · due ${goal.targetDate}" else ""}", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                            TextButton(onClick = { save(plan.copy(goals = plan.goals.map { if (it.id == goal.id) it.copy(completed = !it.completed) else it })) }) { Text(if (goal.completed) "Completed" else "Mark done") }
                            TextButton(onClick = { save(plan.copy(goals = plan.goals.filterNot { it.id == goal.id })) }) { Text("Delete") }
                        }
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CharcoalSurface), shape = RoundedCornerShape(16.dp), border = androidx.compose.foundation.BorderStroke(1.dp, CharcoalCardBorder)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Assignments, exams & reminders", fontWeight = FontWeight.Bold)
                    OutlinedTextField(activityTitle, { activityTitle = it }, Modifier.fillMaxWidth(), label = { Text("Activity title") }, singleLine = true)
                    OutlinedTextField(activityCode, { activityCode = it }, Modifier.fillMaxWidth(), label = { Text("Subject code (optional)") }, singleLine = true)
                    OutlinedTextField(activityType, { activityType = it }, Modifier.fillMaxWidth(), label = { Text("Type: Assignment, Quiz, Exam…") }, singleLine = true)
                    OutlinedTextField(activityNotes, { activityNotes = it }, Modifier.fillMaxWidth(), label = { Text("Notes (optional)") }, minLines = 2)
                    OutlinedTextField(activityDate, { activityDate = it }, Modifier.fillMaxWidth(), label = { Text("Due date/time (YYYY-MM-DD HH:MM)") }, singleLine = true)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            listOf(1440 to "1 day before", 180 to "3 hours before"),
                            listOf(60 to "1 hour before", 0 to "At due time")
                        ).forEach { pairRow ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                pairRow.forEach { (minutes, label) ->
                                    val isSel = reminderMinutes == minutes
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isSel) MainColorBlueContainer else CharcoalSurface,
                                        border = BorderStroke(if (isSel) 1.5.dp else 1.dp, if (isSel) MainColorBlue else CharcoalCardBorder),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(36.dp)
                                            .clickable { reminderMinutes = minutes }
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                            Text(
                                                text = label,
                                                fontSize = 12.sp,
                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSel) MainColorBlue else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Button(onClick = {
                        if (activityTitle.isNotBlank() && LocalAcademicReminder.parseDate(activityDate) != null) {
                            save(plan.copy(activities = plan.activities + PersonalAcademicActivity(UUID.randomUUID().toString(), activityTitle.trim(), activityCode.trim().uppercase(), activityNotes.trim(), dueDateTime = activityDate.trim(), type = activityType.trim().ifBlank { "Academic activity" }, reminderMinutes = reminderMinutes)))
                            if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            activityTitle = ""; activityCode = ""; activityNotes = ""; activityDate = ""
                        }
                    }) { Text("Add deadline · ${listOf(1440 to "1 day before", 180 to "3 hours before", 60 to "1 hour before", 0 to "at due time").first { it.first == reminderMinutes }.second}") }
                    if (activityDate.isNotBlank() && LocalAcademicReminder.parseDate(activityDate) == null) Text("Enter a valid date as YYYY-MM-DD or YYYY-MM-DD HH:MM.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = !monthDeadlineView, onClick = { monthDeadlineView = false }, label = { Text("Upcoming") })
                        FilterChip(selected = monthDeadlineView, onClick = { monthDeadlineView = true }, label = { Text("This month") })
                    }
                    val visibleDeadlines = if (monthDeadlineView) upcoming.filter { LocalAcademicReminder.parseDate(it.dueDateTime)?.toLocalDate()?.let { date -> java.time.YearMonth.from(date) == java.time.YearMonth.now() } == true } else upcoming
                    if (visibleDeadlines.isEmpty()) Text("No ${if (monthDeadlineView) "deadlines this month" else "upcoming personal deadlines"}.", style = MaterialTheme.typography.bodySmall)
                    visibleDeadlines.forEach { activity ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            val due = LocalAcademicReminder.parseDate(activity.dueDateTime)
                            val overdue = due != null && due.isBefore(java.time.LocalDateTime.now())
                            Column(Modifier.weight(1f)) {
                                Text("${activity.type}: ${activity.title}", fontWeight = FontWeight.SemiBold)
                                Text("${activity.subjectCode} · due ${activity.dueDateTime} · ${if (activity.description.isNotBlank()) activity.description + " · " else ""}${if (overdue) "Overdue" else "Upcoming"}", style = MaterialTheme.typography.bodySmall, color = if (overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Reminder: ${when (activity.reminderMinutes) { 1440 -> "1 day before"; 180 -> "3 hours before"; 60 -> "1 hour before"; 0 -> "at due time"; else -> "${activity.reminderMinutes} minutes before" }}", style = MaterialTheme.typography.labelSmall)
                            }
                            TextButton(onClick = { save(plan.copy(activities = plan.activities.map { if (it.id == activity.id) it.copy(completed = true) else it })) }) { Text("Done") }
                        }
                        TextButton(onClick = { LocalAcademicReminder.cancel(context, activity.id); save(plan.copy(activities = plan.activities.filterNot { it.id == activity.id })) }) { Text("Delete") }
                    }
                    val completedActivities = plan.activities.filter { it.completed }
                    completedActivities.forEach { activity -> Text("Completed: ${activity.title} · ${activity.dueDateTime}", style = MaterialTheme.typography.bodySmall, color = TealAccent) }
                    Text("Android will request notification permission the first time you add a deadline. Reminders use your selected lead time.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun DaySelectorRow(
    selectedIndices: Set<Int>,
    onDayClick: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        dayNames.forEachIndexed { index, day ->
            val isSelected = index in selectedIndices
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isSelected) MainColorBlueContainer else CharcoalSurface,
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) MainColorBlue else CharcoalCardBorder
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clickable { onDayClick(index) }
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Text(
                        text = day,
                        fontSize = 11.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) MainColorBlue else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

private fun matchesDay(schedule: String, day: Int): Boolean {
    val text = schedule.uppercase()
    if (text.isBlank() || text.contains("TBA")) return false
    val keys = when (day) {
        1 -> listOf("MON", "MWF", "M-W", "M/")
        2 -> listOf("TUE", "TUES", "TTH", "TH", "T-TH", "M-W-F")
        3 -> listOf("WED", "MWF", "M-W", "W-F", "M-W-F")
        4 -> listOf("THU", "THUR", "TTH", "TH", "T-TH")
        5 -> listOf("FRI", "MWF", "M-W-F", "W-F")
        6 -> listOf("SAT")
        else -> listOf("SUN")
    }
    return keys.any { text.contains(it) }
}

private fun classTimeOverlaps(schedule: String, start: Int, end: Int): Boolean {
    val match = Regex("(?i)(\\d{1,2})(?::(\\d{2}))?\\s*(AM|PM)?\\s*[-–]\\s*(\\d{1,2})(?::(\\d{2}))?\\s*(AM|PM)?").find(schedule) ?: return false
    fun minute(hourText: String?, minuteText: String?, suffixText: String?, inheritSuffix: String?): Int? {
        val hour = hourText?.toIntOrNull() ?: return null
        val minute = minuteText?.toIntOrNull() ?: 0
        val suffix = suffixText ?: inheritSuffix
        val normalized = when {
            suffix.equals("PM", true) && hour < 12 -> hour + 12
            suffix.equals("AM", true) && hour == 12 -> 0
            else -> hour
        }
        return normalized * 60 + minute
    }
    val v = match.groupValues
    val ampm = v[3].ifBlank { v[6] }
    val classStart = minute(v[1], v[2], v[3].ifBlank { null }, ampm) ?: return false
    val classEnd = minute(v[4], v[5], v[6].ifBlank { null }, ampm) ?: return false
    return start < classEnd && end > classStart
}

private fun timeLabel(minutes: Int): String {
    val hour = (minutes / 60) % 24
    val suffix = if (hour < 12) "AM" else "PM"
    val shownHour = when (hour % 12) { 0 -> 12; else -> hour % 12 }
    return "%d:%02d %s".format(shownHour, minutes % 60, suffix)
}
