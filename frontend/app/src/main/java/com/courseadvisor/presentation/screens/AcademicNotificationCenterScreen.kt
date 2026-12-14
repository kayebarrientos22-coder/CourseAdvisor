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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.courseadvisor.data.local.entity.AcademicNotificationEntity
import com.courseadvisor.presentation.theme.CharcoalCardBorder
import com.courseadvisor.presentation.theme.CharcoalSurface
import com.courseadvisor.presentation.theme.TealAccent
import com.courseadvisor.presentation.viewmodel.MainUiState
import java.text.DateFormat
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat

private val notificationCategories = listOf(
    "All", "PREREQUISITE_UPDATE", "WORKLOAD_WARNING", "SUBJECT_OFFERING_CHANGE",
    "SUBJECT_UNAVAILABILITY", "REGISTRATION_REMINDER", "CURRICULUM_UPDATE",
    "ACADEMIC_PLAN_UPDATE", "OFFICIAL_ANNOUNCEMENT"
)

@Composable
fun AcademicNotificationCenterScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onDelete: (String) -> Unit,
    onOpenRelated: (AcademicNotificationEntity) -> Unit,
    onPublishOfficial: (String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var category by remember { mutableStateOf("All") }
    var unreadOnly by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var officialCategory by remember { mutableStateOf("OFFICIAL_ANNOUNCEMENT") }
    val context = LocalContext.current
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val filtered = state.academicNotifications.filter { (category == "All" || it.category == category) && (!unreadOnly || !it.isRead) }

    LazyColumn(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            TextButton(onClick = onBack) { Text("← Back") }
            Text("Academic Notifications", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Updates are based on saved academic records and verified local curriculum/offering data.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CharcoalSurface), shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, CharcoalCardBorder)) {
                Text("Verified registration dates are not connected to CourseAdvisor yet. Automatic registration reminders are off; check with your registrar unless an administrator publishes a verified notice.", Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) item {
            Card(colors = CardDefaults.cardColors(containerColor = CharcoalSurface), shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, CharcoalCardBorder)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Device alerts are off", fontWeight = FontWeight.SemiBold)
                    Text("Notifications remain in this center. Allow device alerts to receive new academic updates outside the app.", style = MaterialTheme.typography.bodySmall)
                    Button(onClick = { notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS) }) { Text("Enable device alerts") }
                }
            }
        }
        if (state.currentRole.name == "ADMIN") item {
            Card(colors = CardDefaults.cardColors(containerColor = CharcoalSurface), shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, CharcoalCardBorder)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Publish verified university notice", fontWeight = FontWeight.Bold)
                    Text("Only publish dates or academic information after verifying the official source. Notices are sent to student profiles stored on this device.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = officialCategory == "OFFICIAL_ANNOUNCEMENT", onClick = { officialCategory = "OFFICIAL_ANNOUNCEMENT" }, label = { Text("Announcement") })
                        FilterChip(selected = officialCategory == "REGISTRATION_REMINDER", onClick = { officialCategory = "REGISTRATION_REMINDER" }, label = { Text("Registration") })
                    }
                    OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("Notice title") }, singleLine = true)
                    OutlinedTextField(message, { message = it }, Modifier.fillMaxWidth(), label = { Text("Verified notice details") }, minLines = 3)
                    Button(onClick = {
                        if (title.isNotBlank() && message.isNotBlank()) {
                            onPublishOfficial(officialCategory, title.trim(), message.trim())
                            title = ""; message = ""
                        }
                    }, enabled = title.isNotBlank() && message.isNotBlank()) { Text("Publish to student profiles") }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${state.academicNotifications.count { !it.isRead }} unread · ${state.academicNotifications.size} total", fontWeight = FontWeight.SemiBold)
                TextButton(onClick = onMarkAllRead, enabled = state.academicNotifications.any { !it.isRead }) { Text("Mark all read") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = !unreadOnly, onClick = { unreadOnly = false }, label = { Text("All status") })
                FilterChip(selected = unreadOnly, onClick = { unreadOnly = true }, label = { Text("Unread") })
            }
        }
        item {
            androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(notificationCategories) { option ->
                    FilterChip(selected = category == option, onClick = { category = option }, label = { Text(if (option == "All") "All types" else option.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }) })
                }
            }
        }
        if (filtered.isEmpty()) item {
            Card(colors = CardDefaults.cardColors(containerColor = CharcoalSurface), shape = RoundedCornerShape(14.dp)) {
                Text("No notifications match this filter.", Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        items(filtered, key = { it.notificationId }) { notification ->
            Card(colors = CardDefaults.cardColors(containerColor = CharcoalSurface), shape = RoundedCornerShape(14.dp), border = BorderStroke(if (notification.isRead) 1.dp else 1.5.dp, if (notification.isRead) CharcoalCardBorder else TealAccent)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(notification.category.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelMedium, color = if (notification.source == "OFFICIAL") TealAccent else MaterialTheme.colorScheme.secondary)
                        Text(if (notification.isRead) "Read" else "Unread", style = MaterialTheme.typography.labelSmall)
                    }
                    Text(notification.title, fontWeight = FontWeight.Bold)
                    Text(notification.message, style = MaterialTheme.typography.bodyMedium)
                    if (notification.relatedCourseCode != null) Text("Related subject: ${notification.relatedCourseCode}", style = MaterialTheme.typography.bodySmall)
                    Text("${if (notification.source == "OFFICIAL") "Official update" else "Academic alert"} · ${DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(notification.createdAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    HorizontalDivider()
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { if (!notification.isRead) onMarkRead(notification.notificationId); onOpenRelated(notification) }) { Text("Review") }
                        if (!notification.isRead) TextButton(onClick = { onMarkRead(notification.notificationId) }) { Text("Mark read") }
                        TextButton(onClick = { onDelete(notification.notificationId) }) { Text("Delete") }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(10.dp)) }
    }
}
