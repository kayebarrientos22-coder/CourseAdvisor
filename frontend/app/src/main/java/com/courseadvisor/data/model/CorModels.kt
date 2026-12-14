package com.courseadvisor.data.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class CorStudentInfo(
    val studentName: String = "",
    val idNumber: String = "",
    val degreeProgram: String = "Bachelor of Science in Fisheries",
    val academicYear: String = "2026-2027",
    val semester: String = "1st Semester",
    val scholarship: String = "",
    val datePrinted: String = "",
    val totalSubjectsReported: Int = 0,
    val totalUnitsReported: Double = 0.0
)

@Serializable
data class CorExtractedSubject(
    val id: String = UUID.randomUUID().toString(),
    val code: String,
    val section: String = "",
    val units: Int = 3,
    val description: String = "",
    val schedule: String = "",
    val room: String = "",
    val isMatchedInCurriculum: Boolean = false,
    val matchedCourseTitle: String? = null,
    val isLowConfidence: Boolean = false
)

@Serializable
data class CorScanResult(
    val studentInfo: CorStudentInfo = CorStudentInfo(),
    val subjects: List<CorExtractedSubject> = emptyList(),
    val rawText: String = "",
    val isSuccess: Boolean = false,
    val errorMessage: String? = null,
    val warnings: List<String> = emptyList()
)
