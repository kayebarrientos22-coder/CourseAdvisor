package com.courseadvisor.data.local.entity

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.PrimaryKey

@Entity(tableName = "semester_plans")
data class SemesterPlanEntity(
    @PrimaryKey(autoGenerate = true)
    val planId: Long = 0,
    val studentId: String = "student_default",
    val targetCourseId: String? = null,
    val creationDate: Long = System.currentTimeMillis(),
    val planStatus: String = "ALTERNATIVE",
    @ColumnInfo(defaultValue = "'Original Plan'") val planName: String = "Original Plan",
    @ColumnInfo(defaultValue = "''") val description: String = "",
    @ColumnInfo(defaultValue = "0") val isActive: Boolean = false,
    @ColumnInfo(defaultValue = "0") val lastModified: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "'BALANCED'") val planType: String = "BALANCED",
    @ColumnInfo(defaultValue = "''") val estimatedGraduationDate: String = "",
    @ColumnInfo(defaultValue = "1") val roadmapSatisfiable: Boolean = true
)
