package com.courseadvisor.core.planner

import com.courseadvisor.core.graph.CycleCheckResult
import com.courseadvisor.core.graph.PrerequisiteGraphEngine
import com.courseadvisor.core.model.Course
import com.courseadvisor.core.model.CourseStatus
import com.courseadvisor.core.model.CourseOffering
import com.courseadvisor.core.model.OfferingStatus

enum class RoadblockSeverity(val label: String) { CRITICAL("Critical"), HIGH("High Risk"), MODERATE("Moderate"), INFORMATIONAL("Low Concern") }
enum class RoadblockStatus(val label: String) { ACTIVE("Active"), RESOLVED("Resolved"), REQUIRES_VERIFICATION("Requires verification"), NO_LONGER_APPLICABLE("No longer applicable") }
enum class RoadblockKind { CIRCULAR_PREREQUISITE, MISSING_PREREQUISITE, UNAVAILABLE_SUBJECT, NO_VALID_PATH, GRADUATION_DELAY, TARGET_CONFLICT, OFFERING_UNKNOWN }

data class AcademicRoadblock(
    val id: String,
    val kind: RoadblockKind,
    val title: String,
    val severity: RoadblockSeverity,
    val affectedCourseCode: String? = null,
    val relatedPrerequisites: List<String> = emptyList(),
    val explanation: String,
    val academicImpact: String,
    val graduationImpact: String,
    val recommendedSolution: String,
    val nextAction: String,
    val status: RoadblockStatus = RoadblockStatus.ACTIVE,
    val earliestPlannedTerm: String? = null
)

data class AcademicRoadblockReport(val issues: List<AcademicRoadblock>) {
    val criticalCount get() = issues.count { it.severity == RoadblockSeverity.CRITICAL }
    val highRiskCount get() = issues.count { it.severity == RoadblockSeverity.HIGH }
    val moderateCount get() = issues.count { it.severity == RoadblockSeverity.MODERATE }
    val informationalCount get() = issues.count { it.severity == RoadblockSeverity.INFORMATIONAL }
    val blockedSubjectCount get() = issues.mapNotNull { it.affectedCourseCode }.distinct().size
}

/** Reads only verified curriculum and transcript data; never edits official records. */
class AcademicRoadblockDetector(private val graph: PrerequisiteGraphEngine) {
    fun analyze(statuses: Map<String, CourseStatus>, plan: SmartSemesterPlannerResult?, targetYear: Int, courseOfferings: List<CourseOffering> = emptyList()): AcademicRoadblockReport {
        val issues = mutableListOf<AcademicRoadblock>()
        val all = graph.getAllCourses()
        val courseByCode = all.associateBy { it.code }
        val balanced = plan?.balancedPlan
        val earliestTerm = balanced?.roadmap?.semesters.orEmpty().flatMap { term -> term.courses.map { it.course.code to term.title } }.toMap()

        balanced?.roadmap?.semesters.orEmpty().forEach { term ->
            term.courses.filter { !it.offeringConfirmed }.forEach { planned ->
                val code = planned.course.code
                val downstreamCount = graph.getDirectDependents(code).size
                issues += AcademicRoadblock(
                    id = "offering:$code:${planned.offeringAcademicYear}:${planned.offeringSemester}",
                    kind = RoadblockKind.OFFERING_UNKNOWN,
                    title = "Offering needs confirmation for $code",
                    severity = when {
                        downstreamCount > 1 -> RoadblockSeverity.HIGH
                        downstreamCount == 1 -> RoadblockSeverity.MODERATE
                        else -> RoadblockSeverity.INFORMATIONAL
                    },
                    affectedCourseCode = code,
                    explanation = "$code is prerequisite-eligible for ${planned.offeringSemester ?: term.title}, but there is no confirmed scheduled offering for AY ${planned.offeringAcademicYear ?: "unknown"}.",
                    academicImpact = planned.offeringNote ?: "Availability must be verified before treating this placement as certain.",
                    graduationImpact = "The estimated graduation timeline is tentative until this offering is confirmed.",
                    recommendedSolution = "Verify the offering with the academic department; the planner will recalculate when confirmed.",
                    nextAction = "Check the official schedule or ask the department.",
                    status = RoadblockStatus.REQUIRES_VERIFICATION,
                    earliestPlannedTerm = term.title
                )
            }
        }

        when (val cycle = graph.detectCycle()) {
            is CycleCheckResult.HasCycle -> issues += AcademicRoadblock(
                id = "cycle:${cycle.cyclePath.joinToString(":")}", kind = RoadblockKind.CIRCULAR_PREREQUISITE,
                title = "Circular prerequisite detected", severity = RoadblockSeverity.CRITICAL,
                relatedPrerequisites = cycle.cyclePath,
                explanation = "These prerequisite relationships form a loop: ${cycle.cyclePath.joinToString(" → ")}. The order cannot be resolved.",
                academicImpact = "A valid academic roadmap cannot be generated until the curriculum links are corrected.",
                graduationImpact = "Graduation timing cannot be estimated reliably with this prerequisite data.",
                recommendedSolution = "Review the imported curriculum relationships and correct the cycle.",
                nextAction = "Ask a curriculum administrator to validate and correct the prerequisite links."
            )
            CycleCheckResult.NoCycle -> Unit
        }

        all.forEach { course ->
            val status = statuses[course.code] ?: CourseStatus.NOT_TAKEN
            if (status == CourseStatus.COMPLETED) return@forEach
            val unknown = course.prerequisites.filter { it !in courseByCode }
            if (unknown.isNotEmpty()) {
                issues += AcademicRoadblock(
                    id = "unknown:${course.code}", kind = RoadblockKind.NO_VALID_PATH, title = "Prerequisite information needs review",
                    severity = RoadblockSeverity.CRITICAL, affectedCourseCode = course.code, relatedPrerequisites = unknown,
                    explanation = "${course.code} refers to prerequisite(s) ${unknown.joinToString()} that are missing from this curriculum.",
                    academicImpact = "Eligibility for ${course.code} cannot be checked from the available catalog.",
                    graduationImpact = "The graduation estimate may change when the missing course data is verified.",
                    recommendedSolution = "Verify the prerequisite list against the official curriculum.",
                    nextAction = "Have a curriculum administrator update the catalog."
                )
            }
            val missing = course.prerequisites.filter { statuses[it] != CourseStatus.COMPLETED && it in courseByCode }
            if (missing.isNotEmpty()) {
                val term = earliestTerm[course.code]
                val downstreamCount = graph.getDirectDependents(course.code).size
                val severity = when {
                    term == null && balanced?.roadmap?.isGoalSatisfiable == false -> RoadblockSeverity.HIGH
                    downstreamCount > 0 -> RoadblockSeverity.MODERATE
                    else -> RoadblockSeverity.INFORMATIONAL
                }
                issues += AcademicRoadblock(
                    id = "prereq:${course.code}", kind = RoadblockKind.MISSING_PREREQUISITE,
                    title = "${course.code} is waiting on prerequisites", severity = severity,
                    affectedCourseCode = course.code, relatedPrerequisites = missing,
                    explanation = "${course.code} requires ${missing.joinToString()}, which ${if (missing.size == 1) "is" else "are"} not yet completed.",
                    academicImpact = if (term != null) "The current roadmap places this subject in $term after the prerequisite sequence." else "The current planner did not place this subject in a valid future term.",
                    graduationImpact = if (term != null) "This prerequisite sequence is included in the current roadmap estimate." else "This may delay graduation until the prerequisite chain can be scheduled.",
                    recommendedSolution = "Complete ${missing.joinToString()} before taking ${course.code}.",
                    nextAction = if (term != null) "Review the planned term for ${missing.first()}." else "Recalculate the roadmap after verifying missing requirements.",
                    status = if (term == null && unknown.isNotEmpty()) RoadblockStatus.REQUIRES_VERIFICATION else RoadblockStatus.ACTIVE,
                    earliestPlannedTerm = term
                )
            }
        }

        balanced?.roadmap?.unmetPrerequisites.orEmpty().distinct().forEach { code ->
            if (code !in courseByCode) return@forEach
            val recordedUnavailable = courseOfferings.filter { it.isCurrent && it.courseCode == code && it.status == OfferingStatus.UNAVAILABLE }
            issues += AcademicRoadblock(
                id = "path:$code", kind = RoadblockKind.NO_VALID_PATH, title = "No valid future term identified for $code",
                severity = RoadblockSeverity.HIGH, affectedCourseCode = code,
                explanation = if (recordedUnavailable.isNotEmpty()) "$code has confirmed unavailable terms and no later confirmed offering within the current planning horizon." else "The planner could not place $code within its current scheduling horizon.",
                academicImpact = "This subject is still required but is not assigned to a valid term in the current roadmap.",
                graduationImpact = "The estimate may extend beyond the current plan; confirm requirements and availability.",
                recommendedSolution = "Check the prerequisite chain and official subject offerings, then recalculate.",
                nextAction = "Review the subject details and verify its next offering with the department.",
                status = RoadblockStatus.REQUIRES_VERIFICATION
            )
        }

        val estimatedYear = balanced?.estimatedGraduationDate?.let { Regex("(20\\d{2})").find(it)?.value?.toIntOrNull() }
        if (estimatedYear != null && estimatedYear > targetYear) {
            issues += AcademicRoadblock(
                id = "target:$targetYear", kind = RoadblockKind.TARGET_CONFLICT,
                title = "Target graduation year may be difficult to meet", severity = RoadblockSeverity.HIGH,
                explanation = "The current balanced plan estimates graduation in $estimatedYear, after your target of $targetYear.",
                academicImpact = "The remaining prerequisite sequence and planned term capacity exceed the target timeline.",
                graduationImpact = "Possible delay; subject offerings and academic calendar information are not fully verified.",
                recommendedSolution = "Review the Fastest Graduation Plan and confirm course offerings before changing your target.",
                nextAction = "Compare the three Smart Semester Planner schedules.",
                status = RoadblockStatus.REQUIRES_VERIFICATION
            )
        }
        return AcademicRoadblockReport(issues.distinctBy { it.id })
    }
}
