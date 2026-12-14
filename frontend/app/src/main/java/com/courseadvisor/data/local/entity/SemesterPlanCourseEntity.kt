package com.courseadvisor.data.local.entity

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "semester_plan_courses",
    foreignKeys = [
        ForeignKey(
            entity = SemesterPlanEntity::class,
            parentColumns = ["planId"],
            childColumns = ["planId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["planId"]),
        Index(value = ["courseId"]),
        Index(value = ["planId", "courseId"], unique = true)
    ]
)
data class SemesterPlanCourseEntity(
    @PrimaryKey(autoGenerate = true)
    val planCourseId: Long = 0,
    val planId: Long,
    val semesterNumber: Int,
    val courseId: String,
    val recommendationReason: String,
    @ColumnInfo(defaultValue = "''") val termTitle: String = "",
    @ColumnInfo(defaultValue = "''") val courseTitleSnapshot: String = "",
    @ColumnInfo(defaultValue = "0") val unitsSnapshot: Int = 0,
    @ColumnInfo(defaultValue = "5.0") val estimatedDifficulty: Double = 5.0,
    val offeringStatus: String? = null,
    @ColumnInfo(defaultValue = "0") val offeringConfirmed: Boolean = false,
    val offeringAcademicYear: String? = null,
    val offeringSemester: String? = null,
    @ColumnInfo(defaultValue = "0") val termStressScore: Int = 0
)
