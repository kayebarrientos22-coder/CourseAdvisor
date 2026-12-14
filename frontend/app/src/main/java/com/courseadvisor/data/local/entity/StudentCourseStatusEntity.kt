package com.courseadvisor.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.courseadvisor.core.model.CourseStatus

@Entity(
    tableName = "student_course_statuses",
    foreignKeys = [
        ForeignKey(
            entity = CourseEntity::class,
            parentColumns = ["courseId"],
            childColumns = ["courseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["courseId"]),
        Index(value = ["studentId", "courseId"], unique = true)
    ]
)
data class StudentCourseStatusEntity(
    @PrimaryKey(autoGenerate = true)
    val statusId: Long = 0,
    val studentId: String = "student_default",
    val courseId: String,
    val status: String = CourseStatus.NOT_TAKEN.name,
    val completionTerm: String? = null,
    val grade: String? = null
)
