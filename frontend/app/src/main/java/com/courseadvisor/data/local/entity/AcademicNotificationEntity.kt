package com.courseadvisor.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "academic_notifications",
    indices = [Index(value = ["studentId", "createdAt"]), Index(value = ["dedupeKey"], unique = true)]
)
data class AcademicNotificationEntity(
    @PrimaryKey val notificationId: String,
    val studentId: String,
    val category: String,
    val title: String,
    val message: String,
    val relatedCourseCode: String? = null,
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val source: String = "AUTOMATIC",
    val dedupeKey: String
)
