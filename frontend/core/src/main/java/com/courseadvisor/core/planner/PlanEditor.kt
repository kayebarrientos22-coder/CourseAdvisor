package com.courseadvisor.core.planner

import com.courseadvisor.core.fuzzy.MamdaniFuzzyEngine
import com.courseadvisor.core.graph.PrerequisiteGraphEngine
import com.courseadvisor.core.model.CourseStatus

data class MoveCheck(
    val targetSemesterIndex: Int,
    val allowed: Boolean,
    val violations: List<String> = emptyList(), // blocking (prerequisite order)
    val warnings: List<String> = emptyList()    // non-blocking (workload)
)

data class MoveResult(
    val roadmap: AcademicRoadmap,
    val check: MoveCheck
)

/**
 * Student "Reorder Courses": lets the student move a planned course to another term while the
 * system keeps prerequisite order intact and re-scores every affected term's workload/stress.
 */
class PlanEditor(
    private val graphEngine: PrerequisiteGraphEngine,
    private val fuzzyEngine: MamdaniFuzzyEngine = MamdaniFuzzyEngine()
) {
    companion object {
        const val HARD_CREDIT_CAP = 24
    }

    fun checkMove(
        roadmap: AcademicRoadmap,
        courseCode: String,
        toSemesterIndex: Int,
        studentStatusMap: Map<String, CourseStatus>
    ): MoveCheck {
        val termOf = termIndexMap(roadmap)
        val from = termOf[courseCode]
            ?: return MoveCheck(toSemesterIndex, false, listOf("$courseCode is not part of the current plan."))
        if (toSemesterIndex == from) return MoveCheck(toSemesterIndex, false, listOf("Course is already in this term."))
        if (toSemesterIndex < 1 || toSemesterIndex > roadmap.semesters.size + 1) {
            return MoveCheck(toSemesterIndex, false, listOf("Invalid term."))
        }

        val violations = mutableListOf<String>()
        for (p in graphEngine.getDirectPrerequisites(courseCode)) {
            if (studentStatusMap[p] == CourseStatus.COMPLETED) continue
            val pt = termOf[p]
            when {
                pt == null -> violations += "Prerequisite $p is neither completed nor planned."
                pt >= toSemesterIndex -> violations += "Prerequisite $p is planned in Term $pt; $courseCode must come after it."
            }
        }
        for (d in graphEngine.getDirectDependents(courseCode)) {
            val dt = termOf[d] ?: continue
            if (dt <= toSemesterIndex) {
                violations += "$d (Term $dt) requires $courseCode; it must stay before Term $dt."
            }
        }

        val warnings = mutableListOf<String>()
        val units = graphEngine.getCourse(courseCode)?.totalUnits ?: 0
        val destCredits = roadmap.semesters.firstOrNull { it.semesterIndex == toSemesterIndex }?.totalCredits ?: 0
        val newCredits = destCredits + units
        if (newCredits > HARD_CREDIT_CAP) {
            warnings += "Term $toSemesterIndex would carry $newCredits units (above the $HARD_CREDIT_CAP-unit cap)."
        } else if (newCredits > 18) {
            warnings += "Term $toSemesterIndex would carry $newCredits units (above the standard 18-unit load)."
        }

        return MoveCheck(toSemesterIndex, violations.isEmpty(), violations, warnings)
    }

    /** Checks every possible destination (existing terms plus one new trailing term). */
    fun validPlacements(
        roadmap: AcademicRoadmap,
        courseCode: String,
        studentStatusMap: Map<String, CourseStatus>
    ): List<MoveCheck> = (1..roadmap.semesters.size + 1).map {
        checkMove(roadmap, courseCode, it, studentStatusMap)
    }

    fun moveCourse(
        roadmap: AcademicRoadmap,
        courseCode: String,
        toSemesterIndex: Int,
        studentStatusMap: Map<String, CourseStatus>,
        studentConfidence: Double,
        availableStudyHours: Double? = null,
        commitmentHours: Double = 0.0
    ): MoveResult {
        val check = checkMove(roadmap, courseCode, toSemesterIndex, studentStatusMap)
        if (!check.allowed) return MoveResult(roadmap, check)

        val fromIndex = termIndexMap(roadmap)[courseCode]!!
        val moving = roadmap.semesters.first { it.semesterIndex == fromIndex }
            .courses.first { it.course.code == courseCode }
            .let {
                it.copy(recommendationReason = "Moved by student from Term $fromIndex to Term $toSemesterIndex. Prerequisite order verified.")
            }

        val buckets = roadmap.semesters.map { sem ->
            sem.courses.filter { it.course.code != courseCode }.toMutableList()
        }.toMutableList()
        if (toSemesterIndex > buckets.size) buckets.add(mutableListOf())
        buckets[toSemesterIndex - 1].add(moving)

        val rebuilt = buckets.filter { it.isNotEmpty() }.mapIndexed { i, courses ->
            val idx = i + 1
            val credits = courses.sumOf { it.course.totalUnits }
            val diff = courses.map { it.estimatedDifficulty }.average().takeIf { !it.isNaN() } ?: 5.0
            val fuzzy = fuzzyEngine.evaluateDetailed(
                studentConfidence, diff, credits,
                difficultSubjects = courses.count { it.estimatedDifficulty >= 7.0 },
                moderateSubjects = courses.count { it.estimatedDifficulty in 4.0..6.99 },
                easySubjects = courses.count { it.estimatedDifficulty < 4.0 },
                availableStudyHours = availableStudyHours, commitmentHours = commitmentHours
            )
            PlannedSemester(
                semesterIndex = idx,
                title = "Recommended Term $idx",
                courses = courses,
                totalCredits = credits,
                fuzzyStress = fuzzy,
                explanation = buildString {
                    append("Planned $credits credit units across ${courses.size} subjects. ")
                    append("Stress Level: ${fuzzy.stressCategory} (${fuzzy.stressScore.toInt()}%). ")
                    append(
                        if (credits > fuzzy.recommendedCreditHours) "Above the recommended ${fuzzy.recommendedCreditHours}-unit load for your confidence level."
                        else "Within the recommended workload boundary."
                    )
                }
            )
        }

        val total = rebuilt.sumOf { it.totalCredits }
        return MoveResult(
            roadmap = roadmap.copy(
                semesters = rebuilt,
                totalTerms = rebuilt.size,
                totalRemainingCredits = total,
                statusSummary = "Roadmap adjusted manually: ${rebuilt.size} semesters ($total total credit units). Prerequisite order verified."
            ),
            check = check
        )
    }

    private fun termIndexMap(roadmap: AcademicRoadmap): Map<String, Int> =
        roadmap.semesters.flatMap { sem -> sem.courses.map { it.course.code to sem.semesterIndex } }.toMap()
}
