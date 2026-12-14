package com.courseadvisor.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class CourseStatus {
    NOT_TAKEN,
    IN_PROGRESS,
    COMPLETED
}

@Serializable
enum class SemesterTerm(val displayName: String, val orderIndex: Int) {
    YEAR1_SEM1("1st Year - 1st Semester", 1),
    YEAR1_SEM2("1st Year - 2nd Semester", 2),
    YEAR2_SEM1("2nd Year - 1st Semester", 3),
    YEAR2_SEM2("2nd Year - 2nd Semester", 4),
    YEAR3_SEM1("3rd Year - 1st Semester", 5),
    YEAR3_SEM2("3rd Year - 2nd Semester", 6),
    YEAR3_SUMMER("3rd Year - Summer", 7),
    YEAR4_SEM1("4th Year - 1st Semester", 8),
    YEAR4_SEM2("4th Year - 2nd Semester", 9);

    companion object {
        fun fromCode(code: String): SemesterTerm {
            return entries.firstOrNull { it.name.equals(code, ignoreCase = true) }
                ?: YEAR1_SEM1
        }
    }
}

@Serializable
data class Course(
    val id: String,
    val code: String,
    val title: String,
    val lectureUnits: Int,
    val labUnits: Int,
    val totalUnits: Int,
    val curriculumTerm: SemesterTerm,
    val prerequisites: List<String> = emptyList(), // prerequisite course codes
    val description: String = "",
    val defaultDifficulty: Double = 5.0, // Baseline difficulty (1-10)
    val isMandatoryElective: Boolean = false,
    val electiveNotes: String? = null
)

@Serializable
enum class OfferingStatus(val displayName: String) {
    SCHEDULED("Scheduled for offering"),
    UNCONFIRMED("Offering unconfirmed"),
    UNAVAILABLE("Confirmed unavailable")
}

@Serializable
data class CourseOffering(
    val offeringId: String,
    val courseId: String,
    val courseCode: String,
    val curriculumId: String,
    val academicYear: String,
    val semester: String,
    val status: OfferingStatus,
    val remarks: String = "",
    val dataSource: String = "MANUAL",
    val lastUpdated: Long = System.currentTimeMillis(),
    val updatedBy: String = "",
    val isCurrent: Boolean = true
)

@Serializable
data class CurriculumData(
    val degreeProgram: String,
    val institution: String,
    val effectiveAY: String,
    val totalUnits: Int,
    val courses: List<Course>
)
