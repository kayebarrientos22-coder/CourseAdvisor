package com.courseadvisor.core.planner

import com.courseadvisor.core.fuzzy.FuzzyEvaluationResult
import com.courseadvisor.core.fuzzy.MamdaniFuzzyEngine
import com.courseadvisor.core.graph.PrerequisiteGraphEngine
import com.courseadvisor.core.model.Course
import com.courseadvisor.core.model.CourseStatus
import com.courseadvisor.core.model.OfferingStatus

data class PlannedCourse(
    val course: Course,
    val recommendationReason: String,
    val isTargetGoal: Boolean = false,
    val estimatedDifficulty: Double = 5.0,
    val offeringStatus: OfferingStatus? = null,
    val offeringConfirmed: Boolean = false,
    val offeringNote: String? = null,
    val offeringAcademicYear: String? = null,
    val offeringSemester: String? = null
)

data class PlannedSemester(
    val semesterIndex: Int,          // 1, 2, 3...
    val title: String,               // e.g. "Planned Term 1"
    val courses: List<PlannedCourse>,
    val totalCredits: Int,
    val fuzzyStress: FuzzyEvaluationResult,
    val explanation: String
)

data class AcademicRoadmap(
    val targetCourseCode: String?,
    val semesters: List<PlannedSemester>,
    val totalRemainingCredits: Int,
    val totalTerms: Int,
    val isGoalSatisfiable: Boolean,
    val statusSummary: String,
    val unmetPrerequisites: List<String> = emptyList()
)

data class PlannerConfig(
    val studentConfidence: Double = 7.0, // 1.0 to 10.0
    val maxCreditsPerSemester: Int? = null, // If null, Mamdani dynamic limit is used
    val customDifficultyMap: Map<String, Double> = emptyMap(),
    val maxSemestersLookahead: Int = 12
)

class AcademicRoadmapPlanner(
    private val graphEngine: PrerequisiteGraphEngine,
    private val fuzzyEngine: MamdaniFuzzyEngine = MamdaniFuzzyEngine()
) {

    /**
     * Generate personalized semester-by-semester academic roadmap.
     * If targetCourseCode is null, the goal is Complete Degree (all remaining courses).
     */
    fun generateRoadmap(
        targetCourseCode: String? = null,
        studentStatusMap: Map<String, CourseStatus>,
        config: PlannerConfig = PlannerConfig()
    ): AcademicRoadmap {
        val allCourses = graphEngine.getAllCourses()
        val completedSet = studentStatusMap.filter { it.value == CourseStatus.COMPLETED }.keys.toMutableSet()

        // 1. Determine the set of required courses to schedule
        val requiredCourseCodes: MutableSet<String>
        if (targetCourseCode != null) {
            val resolution = graphEngine.resolvePrerequisites(targetCourseCode, studentStatusMap)
            if (resolution.blockingReasons.any { it.contains("Circular", ignoreCase = true) }) {
                return AcademicRoadmap(
                    targetCourseCode = targetCourseCode,
                    semesters = emptyList(),
                    totalRemainingCredits = 0,
                    totalTerms = 0,
                    isGoalSatisfiable = false,
                    statusSummary = resolution.blockingReasons.first(),
                    unmetPrerequisites = resolution.missingCourseCodes
                )
            }
            requiredCourseCodes = (resolution.requiredCourseCodes + targetCourseCode)
                .filter { !completedSet.contains(it) }
                .toMutableSet()
        } else {
            // Whole graduation goal
            requiredCourseCodes = allCourses
                .map { it.code }
                .filter { !completedSet.contains(it) }
                .toMutableSet()
        }

        if (requiredCourseCodes.isEmpty()) {
            return AcademicRoadmap(
                targetCourseCode = targetCourseCode,
                semesters = emptyList(),
                totalRemainingCredits = 0,
                totalTerms = 0,
                isGoalSatisfiable = true,
                statusSummary = "Congratulations! All courses for this goal have already been completed."
            )
        }

        // 2. Iterative semester packing respecting:
        //    - Prerequisite fulfillment (a course can only be taken if all its prerequisites are in completedSet)
        //    - Official curriculum term ordering preference (tie-breaker to keep sensible sequencing)
        //    - Mamdani fuzzy credit load bounds
        val plannedSemesters = mutableListOf<PlannedSemester>()
        var termCounter = 1

        val courseLookup = allCourses.associateBy { it.code }

        while (requiredCourseCodes.isNotEmpty() && termCounter <= config.maxSemestersLookahead) {
            // Identify courses eligible to take right now:
            val eligible = requiredCourseCodes.filter { code ->
                val prereqs = graphEngine.getDirectPrerequisites(code)
                prereqs.all { p -> completedSet.contains(p) }
            }

            if (eligible.isEmpty()) {
                // Deadlock / unmet prerequisites outside curriculum
                val missingDeps = requiredCourseCodes.flatMap { code ->
                    graphEngine.getDirectPrerequisites(code).filter { !completedSet.contains(it) }
                }.distinct()

                return AcademicRoadmap(
                    targetCourseCode = targetCourseCode,
                    semesters = plannedSemesters,
                    totalRemainingCredits = requiredCourseCodes.sumOf { courseLookup[it]?.totalUnits ?: 0 },
                    totalTerms = plannedSemesters.size,
                    isGoalSatisfiable = false,
                    statusSummary = "Unsatisfiable schedule: missing prerequisites [${missingDeps.joinToString()}] cannot be satisfied.",
                    unmetPrerequisites = missingDeps
                )
            }

            // Sort eligible courses:
            // 1) Target course comes last if multiple are available
            // 2) Original prospectus semester order first
            // 3) Then courses that unlock the most dependents
            val sortedEligible = eligible.sortedWith(
                compareBy<String> { it == targetCourseCode }
                    .thenBy { courseLookup[it]?.curriculumTerm?.orderIndex ?: 99 }
                    .thenByDescending { graphEngine.getDirectDependents(it).size }
            )

            // Compute fuzzy credit limit based on student confidence and average difficulty
            val avgCandidateDiff = sortedEligible.map {
                config.customDifficultyMap[it] ?: courseLookup[it]?.defaultDifficulty ?: 5.0
            }.average().takeIf { !it.isNaN() } ?: 5.0

            val fuzzyRecommendation = fuzzyEngine.evaluate(
                confidence = config.studentConfidence,
                difficulty = avgCandidateDiff,
                plannedCredits = 15
            )

            // Target credit cap:
            // If the user specifies maxCreditsPerSemester, we respect it; otherwise Mamdani recommended limit
            // Note: Official prospectus has semesters of 20-25 units, so if all eligible can fit within
            // a reasonable load (e.g. up to 24 if necessary for prerequisite correctness), we adapt.
            val targetCreditLimit = config.maxCreditsPerSemester ?: fuzzyRecommendation.recommendedCreditHours
            val maxHardLimit = maxOf(targetCreditLimit, 24)

            val semesterCourses = mutableListOf<PlannedCourse>()
            var currentCredits = 0

            for (cCode in sortedEligible) {
                val course = courseLookup[cCode] ?: continue
                val diff = config.customDifficultyMap[cCode] ?: course.defaultDifficulty

                // If adding this course is within the soft limit, OR if no courses scheduled yet (must make progress)
                if (currentCredits + course.totalUnits <= targetCreditLimit || semesterCourses.isEmpty()) {
                    val isTarget = (cCode == targetCourseCode)
                    val reason = buildReason(cCode, isTarget, targetCourseCode)
                    semesterCourses.add(
                        PlannedCourse(
                            course = course,
                            recommendationReason = reason,
                            isTargetGoal = isTarget,
                            estimatedDifficulty = diff
                        )
                    )
                    currentCredits += course.totalUnits
                } else if (currentCredits + course.totalUnits <= maxHardLimit && semesterCourses.size < 4) {
                    // Pack closely related core courses if small unit count
                    val isTarget = (cCode == targetCourseCode)
                    val reason = buildReason(cCode, isTarget, targetCourseCode)
                    semesterCourses.add(
                        PlannedCourse(
                            course = course,
                            recommendationReason = reason,
                            isTargetGoal = isTarget,
                            estimatedDifficulty = diff
                        )
                    )
                    currentCredits += course.totalUnits
                }
            }

            // Recalculate actual term stress with actual planned credits and average course difficulty
            val termDiff = semesterCourses.map { it.estimatedDifficulty }.average().takeIf { !it.isNaN() } ?: 5.0
            val termFuzzy = fuzzyEngine.evaluate(
                confidence = config.studentConfidence,
                difficulty = termDiff,
                plannedCredits = currentCredits
            )

            val explanation = buildString {
                append("Planned $currentCredits credit units across ${semesterCourses.size} subjects. ")
                append("Stress Level: ${termFuzzy.stressCategory} (${termFuzzy.stressScore.toInt()}%). ")
                if (currentCredits > 18) {
                    append("Curriculum requirement exceeds standard 18-credit cap to preserve prerequisite graduation flow.")
                } else {
                    append("Optimized within balanced workload boundary.")
                }
            }

            plannedSemesters.add(
                PlannedSemester(
                    semesterIndex = termCounter,
                    title = "Recommended Term $termCounter",
                    courses = semesterCourses,
                    totalCredits = currentCredits,
                    fuzzyStress = termFuzzy,
                    explanation = explanation
                )
            )

            // Mark scheduled courses as completed for subsequent term calculations
            for (sc in semesterCourses) {
                completedSet.add(sc.course.code)
                requiredCourseCodes.remove(sc.course.code)
            }

            termCounter++
        }

        val totalRemaining = plannedSemesters.sumOf { it.totalCredits }
        val isSatisfied = requiredCourseCodes.isEmpty()

        val summary = if (isSatisfied) {
            "Personalized academic roadmap generated successfully: ${plannedSemesters.size} semesters ($totalRemaining total credit units)."
        } else {
            "Plan requires more terms than the maximum horizon of ${config.maxSemestersLookahead} terms. Extended terms required."
        }

        return AcademicRoadmap(
            targetCourseCode = targetCourseCode,
            semesters = plannedSemesters,
            totalRemainingCredits = totalRemaining,
            totalTerms = plannedSemesters.size,
            isGoalSatisfiable = isSatisfied,
            statusSummary = summary,
            unmetPrerequisites = requiredCourseCodes.toList()
        )
    }

    private fun buildReason(code: String, isTarget: Boolean, overallTarget: String?): String {
        if (isTarget) return "Target goal selected for graduation milestone."
        val directPrereqs = graphEngine.getDirectPrerequisites(code)
        val dependents = graphEngine.getDirectDependents(code)

        return when {
            overallTarget != null && dependents.contains(overallTarget) ->
                "Direct prerequisite required to unlock target course $overallTarget."
            directPrereqs.isEmpty() ->
                "Recommended because it has no pending prerequisites and fits curriculum progression."
            dependents.isNotEmpty() ->
                "Prerequisites completed; unlocks key advanced course(s) [${dependents.take(2).joinToString()}]."
            else ->
                "All listed prerequisites satisfied; scheduled to balance semester credit load."
        }
    }
}
