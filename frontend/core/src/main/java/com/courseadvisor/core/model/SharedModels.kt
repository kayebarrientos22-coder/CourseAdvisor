package com.courseadvisor.core.model

import com.courseadvisor.core.planner.AcademicRoadmap
import kotlinx.serialization.Serializable

/**
 * Roles supported by the CourseAdviser system (see functional decomposition):
 * Admin (curriculum owner), Student (planner), Advisor (reviewer).
 */
@Serializable
enum class UserRole(val displayName: String) {
    STUDENT("Student"),
    ADMIN("Admin")
}

@Serializable
enum class PlanStatus {
    DRAFT,
    FINALIZED,   // Student finalized and shared the plan
    REVIEWED     // Advisor returned the plan with feedback
}

@Serializable
data class SharedCourse(
    val code: String,
    val title: String,
    val units: Int,
    val difficulty: Double,
    val reason: String,
    val isTarget: Boolean = false
)

@Serializable
data class SharedTerm(
    val index: Int,
    val title: String,
    val courses: List<SharedCourse>,
    val totalCredits: Int,
    val stressScore: Double,
    val stressCategory: String,
    val recommendedCredits: Int,
    val explanation: String
)

@Serializable
data class AdvisorFeedback(
    val id: String,
    val advisorName: String,
    val comment: String,
    val termIndex: Int? = null, // null = general comment on the whole plan
    val createdAt: Long
)

/**
 * Self-contained, portable snapshot of a student's finalized roadmap.
 * Exchanged between Student and Advisor as an encrypted file.
 */
@Serializable
data class SharedPlan(
    val planId: String,
    val studentName: String,
    val degreeProgram: String,
    val curriculumVersion: String,
    val confidence: Double,
    val targetCourseCode: String? = null,
    val createdAt: Long,
    val finalizedAt: Long? = null,
    val status: PlanStatus = PlanStatus.DRAFT,
    val manuallyAdjusted: Boolean = false,
    val completedCourseCodes: List<String> = emptyList(),
    val terms: List<SharedTerm> = emptyList(),
    val feedback: List<AdvisorFeedback> = emptyList()
) {
    val totalCredits: Int get() = terms.sumOf { it.totalCredits }
}

/**
 * Curriculum catalog published by an Admin and imported by Students.
 */
@Serializable
data class CatalogPackage(
    val catalogVersion: Int,
    val publishedAt: Long,
    val publishedBy: String,
    val curriculum: CurriculumData
)

object SharedPlanMapper {
    fun fromRoadmap(
        planId: String,
        roadmap: AcademicRoadmap,
        studentName: String,
        degreeProgram: String,
        curriculumVersion: String,
        confidence: Double,
        completedCourseCodes: List<String>,
        manuallyAdjusted: Boolean,
        now: Long
    ): SharedPlan = SharedPlan(
        planId = planId,
        studentName = studentName,
        degreeProgram = degreeProgram,
        curriculumVersion = curriculumVersion,
        confidence = confidence,
        targetCourseCode = roadmap.targetCourseCode,
        createdAt = now,
        finalizedAt = now,
        status = PlanStatus.FINALIZED,
        manuallyAdjusted = manuallyAdjusted,
        completedCourseCodes = completedCourseCodes.sorted(),
        terms = roadmap.semesters.map { sem ->
            SharedTerm(
                index = sem.semesterIndex,
                title = sem.title,
                courses = sem.courses.map { pc ->
                    SharedCourse(
                        code = pc.course.code,
                        title = pc.course.title,
                        units = pc.course.totalUnits,
                        difficulty = pc.estimatedDifficulty,
                        reason = pc.recommendationReason,
                        isTarget = pc.isTargetGoal
                    )
                },
                totalCredits = sem.totalCredits,
                stressScore = sem.fuzzyStress.stressScore,
                stressCategory = sem.fuzzyStress.stressCategory.name,
                recommendedCredits = sem.fuzzyStress.recommendedCreditHours,
                explanation = sem.explanation
            )
        }
    )
}
