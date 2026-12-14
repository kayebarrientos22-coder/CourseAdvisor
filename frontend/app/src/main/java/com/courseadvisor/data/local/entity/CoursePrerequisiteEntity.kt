package com.courseadvisor.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "course_prerequisites",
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
        Index(value = ["prerequisiteCourseCode"]),
        Index(value = ["courseId", "prerequisiteCourseCode"], unique = true)
    ]
)
data class CoursePrerequisiteEntity(
    @PrimaryKey(autoGenerate = true)
    val prerequisiteId: Long = 0,
    val courseId: String,
    val prerequisiteCourseCode: String
)
