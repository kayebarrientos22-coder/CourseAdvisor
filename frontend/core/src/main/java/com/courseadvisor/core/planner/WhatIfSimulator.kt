package com.courseadvisor.core.planner

import com.courseadvisor.core.graph.PrerequisiteGraphEngine
import com.courseadvisor.core.model.CourseStatus
import com.courseadvisor.core.model.CourseOffering
import com.courseadvisor.core.model.OfferingStatus
import kotlinx.serialization.Serializable

@Serializable
enum class ScenarioType(val label: String) {
    FAIL("Fail a subject"), DROP("Drop a subject"), SUMMER("Take summer classes"),
    TARGET_YEAR("Change target graduation year"), EARLY_DIFFICULT("Take a difficult subject earlier"),
    LIMITED_OFFERING("Limited subject offering")
}

@Serializable
data class WhatIfScenario(
    val id: String,
    val name: String,
    val type: ScenarioType,
    val courseCode: String? = null,
    val targetYear: Int? = null,
    val selectedTerm: String? = null,
    val summerCourseCodes: List<String> = emptyList(),
    val offeringTerm: String? = null,
    val originalGraduation: String? = null,
    val simulatedGraduation: String? = null,
    val originalSemesters: Int? = null,
    val simulatedSemesters: Int? = null,
    val originalStress: Int? = null,
    val simulatedStress: Int? = null,
    val isProposedPlan: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

data class WhatIfAnalysis(
    val scenario: WhatIfScenario,
    val original: SmartSemesterPlannerResult,
    val simulated: SmartSemesterPlannerResult,
    val blockedCourses: List<String>,
    val availableCourses: List<String>,
    val movedCourses: List<String>,
    val recommendations: List<String>,
    val delayLabel: String,
    val confidenceNote: String,
    val originalRoadblocks: AcademicRoadblockReport,
    val simulatedRoadblocks: AcademicRoadblockReport
)

/** Runs scenarios against copies of student status; official academic records are never mutated. */
class WhatIfSimulator(private val graph: PrerequisiteGraphEngine) {
    private val planner = SmartSemesterPlannerEngine(graph)

    fun simulate(
        scenario: WhatIfScenario,
        officialStatuses: Map<String, CourseStatus>,
        confidence: Double,
        difficulties: Map<String, Double>,
        targetYear: Int,
        availableStudyHours: Double? = null,
        commitmentHours: Double = 0.0,
        courseOfferings: List<CourseOffering> = emptyList(),
        currentAcademicYear: String = "2026-2027",
        currentSemester: String = "1st semester",
        confirmedOfferingsOnly: Boolean = false
    ): WhatIfAnalysis {
        val original = planner.generateAllPlans(officialStatuses, confidence, difficulties, currentAcademicYear = currentAcademicYear, currentSemester = currentSemester, targetGraduationYear = targetYear, availableStudyHours = availableStudyHours, commitmentHours = commitmentHours, courseOfferings = courseOfferings, confirmedOfferingsOnly = confirmedOfferingsOnly)
        val statuses = officialStatuses.toMutableMap()
        val recommendations = mutableListOf<String>()
        val blocked = mutableSetOf<String>()
        val affectedCode = scenario.courseCode
        when (scenario.type) {
            ScenarioType.FAIL, ScenarioType.DROP -> if (affectedCode != null) {
                statuses[affectedCode] = CourseStatus.NOT_TAKEN
                graph.getAllCourses().filter { affectedCode in it.prerequisites }.forEach { blocked += it.code }
                recommendations += "Retake $affectedCode at its next confirmed opportunity; dependent subjects stay behind it."
            }
            ScenarioType.SUMMER -> {
                scenario.summerCourseCodes.forEach { code ->
                    val result = graph.resolvePrerequisites(code, statuses)
                    val summerOffering = courseOfferings.lastOrNull {
                        it.isCurrent && it.courseCode == code && it.academicYear == currentAcademicYear && it.semester.equals("Summer", ignoreCase = true)
                    }
                    if (!result.isEligibleNow) recommendations += "$code cannot be added to summer until its prerequisites are completed."
                    else if (summerOffering?.status == OfferingStatus.SCHEDULED) statuses[code] = CourseStatus.COMPLETED
                    else if (summerOffering?.status == OfferingStatus.UNAVAILABLE) recommendations += "$code is confirmed unavailable for summer $currentAcademicYear."
                    else recommendations += "$code summer offering is unconfirmed; it was not counted as completed in this simulation."
                }
                recommendations += "Only confirmed summer offerings are counted in the simulated completion timeline."
            }
            ScenarioType.TARGET_YEAR -> recommendations += "The revised target is evaluated against prerequisite order and term capacity."
            ScenarioType.EARLY_DIFFICULT -> if (affectedCode != null) {
                val result = graph.resolvePrerequisites(affectedCode, statuses)
                recommendations += if (!result.isEligibleNow) "$affectedCode cannot move earlier: complete ${result.missingCourseCodes.joinToString()} first."
                    else "$affectedCode prerequisites are complete; the curriculum does not confirm offering in the selected term."
            }
            ScenarioType.LIMITED_OFFERING -> recommendations += if (scenario.offeringTerm.isNullOrBlank())
                "Next offering is unknown; graduation timing depends on course availability."
            else "Planning assumes the stated next offering (${scenario.offeringTerm}); confirm it with your department."
        }
        val simulated = planner.generateAllPlans(statuses, confidence, difficulties, currentAcademicYear = currentAcademicYear, currentSemester = currentSemester, targetGraduationYear = scenario.targetYear ?: targetYear, availableStudyHours = availableStudyHours, commitmentHours = commitmentHours, courseOfferings = courseOfferings, confirmedOfferingsOnly = confirmedOfferingsOnly)
        val future = simulated.balancedPlan.roadmap.semesters.flatMap { it.courses }.map { it.course.code }.toSet()
        val available = future.filter { it !in blocked }.distinct()
        val moved = blocked.filter { it in future }
        val extra = simulated.balancedPlan.totalSemesters - original.balancedPlan.totalSemesters
        val uncertain = scenario.type in setOf(ScenarioType.SUMMER, ScenarioType.LIMITED_OFFERING, ScenarioType.EARLY_DIFFICULT)
        val delay = when {
            extra > 0 && uncertain -> "Possible delay: depends on confirmed course offerings."
            extra > 0 -> "Possible delay of $extra semester(s); confirm course availability."
            else -> "No additional semesters in the current planner estimate."
        }
        val note = if (uncertain) "Offering information is incomplete; graduation estimates are not guaranteed." else "Estimate based on current curriculum and prerequisite data."
        val detector = AcademicRoadblockDetector(graph)
        return WhatIfAnalysis(scenario, original, simulated, blocked.toList(), available, moved,
            (recommendations + "Compare Balanced, Fastest, and Light Workload plans below.").distinct(), delay, note,
            detector.analyze(officialStatuses, original, targetYear, courseOfferings),
            detector.analyze(statuses, simulated, scenario.targetYear ?: targetYear, courseOfferings))
    }
}
