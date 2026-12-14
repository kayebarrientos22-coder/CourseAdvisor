package com.courseadvisor.presentation.util

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.courseadvisor.data.model.PersonalAcademicActivity
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object LocalAcademicReminder {
    private const val CHANNEL_ID = "academic_deadlines"
    private const val ACADEMIC_CHANNEL_ID = "academic_updates"

    fun schedule(context: Context, activity: PersonalAcademicActivity) {
        val due = parseDate(activity.dueDateTime) ?: return
        val triggerAt = due.minusMinutes(activity.reminderMinutes.toLong())
            .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        if (triggerAt <= System.currentTimeMillis() || activity.completed) {
            cancel(context, activity.id)
            return
        }
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AcademicReminderReceiver::class.java).apply {
            putExtra("activity_id", activity.id)
            putExtra("title", activity.title)
            putExtra("type", activity.type)
            putExtra("subject", activity.subjectCode)
        }
        val pending = PendingIntent.getBroadcast(context, activity.id.hashCode(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
    }

    fun cancel(context: Context, id: String) {
        val intent = Intent(context, AcademicReminderReceiver::class.java)
        val pending = PendingIntent.getBroadcast(context, id.hashCode(), intent, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
        if (pending != null) (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending)
        pending?.cancel()
        NotificationManagerCompat.from(context).cancel(id.hashCode())
    }

    fun parseDate(value: String): LocalDateTime? = runCatching {
        LocalDateTime.parse(value, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
    }.recoverCatching {
        java.time.LocalDate.parse(value.take(10)).atTime(23, 59)
    }.getOrNull()

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(NotificationChannel(CHANNEL_ID, "Academic reminders", NotificationManager.IMPORTANCE_DEFAULT).apply { description = "Personal assignment and exam deadline reminders" })
        }
    }

    fun showAcademicUpdate(context: Context, id: String, title: String, message: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(NotificationChannel(ACADEMIC_CHANNEL_ID, "Academic plan updates", NotificationManager.IMPORTANCE_DEFAULT).apply { description = "Prerequisite, workload, curriculum, and offering changes" })
        }
        if (Build.VERSION.SDK_INT >= 33 && androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) return
        val notification = NotificationCompat.Builder(context, ACADEMIC_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(id.hashCode(), notification) }
    }

    fun channelId() = CHANNEL_ID
}

class AcademicReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        LocalAcademicReminder.ensureChannel(context)
        val id = intent.getStringExtra("activity_id") ?: return
        val subject = intent.getStringExtra("subject").orEmpty()
        val title = intent.getStringExtra("title") ?: "Academic activity"
        val type = intent.getStringExtra("type").orEmpty()
        val notification = NotificationCompat.Builder(context, LocalAcademicReminder.channelId())
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("$type reminder: $title")
            .setContentText(subject.ifBlank { "Your academic activity is coming up." })
            .setStyle(NotificationCompat.BigTextStyle().bigText(listOf(subject, "Review your personal study planner.").filter { it.isNotBlank() }.joinToString(" · ")))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(id.hashCode(), notification) }
    }
}
