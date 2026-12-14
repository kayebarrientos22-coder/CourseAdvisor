package com.courseadvisor.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "course_difficulties")
data class CourseDifficultyEntity(
    @PrimaryKey
    val courseId: String,
    val difficultyRating: Double,
    val ratingSource: String = "USER"
)
