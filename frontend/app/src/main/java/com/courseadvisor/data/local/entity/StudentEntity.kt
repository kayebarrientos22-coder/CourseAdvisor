package com.courseadvisor.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "students")
data class StudentEntity(
    @PrimaryKey
    val studentId: String = "student_default",
    val email: String = "scholar@msunaawan.edu.ph",
    val passwordHash: String = "",
    val passwordSalt: String = "",
    val studentName: String = "Sample Student",
    val degreeProgram: String = "BS Fisheries",
    val curriculumVersion: String = "AY 2025-2026",
    val currentYearLevel: Int = 1,
    val currentSemester: String = "1st Semester",
    val confidenceLevel: Double = 7.0,
    val role: String = "STUDENT"
)

