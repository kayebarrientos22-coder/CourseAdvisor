package com.courseadvisor.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cor_records")
data class CorRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val studentId: String,
    val studentName: String,
    val academicYear: String,
    val semester: String,
    val totalSubjects: Int,
    val totalUnits: Double,
    val datePrinted: String,
    val scannedAt: Long = System.currentTimeMillis(),
    val rawJson: String
)
