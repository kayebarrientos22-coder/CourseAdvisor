package com.courseadvisor.core.planner

import com.courseadvisor.core.fuzzy.MamdaniFuzzyEngine
import com.courseadvisor.core.fuzzy.StressCategory
import com.courseadvisor.core.graph.PrerequisiteGraphEngine
import com.courseadvisor.core.graph.CycleCheckResult
import com.courseadvisor.core.model.Course
import com.courseadvisor.core.model.CourseStatus
import com.courseadvisor.core.model.CourseOffering
import com.courseadvisor.core.model.OfferingStatus

class SmartSemesterPlannerEngine(
    private val graphEngine: PrerequisiteGraphEngine,
    private val fuzzyEngine: MamdaniFuzzyEngine = MamdaniFuzzyEngine()
) {

    private val allCourses: List<Course> = graphEngine.getAllCourses()
    private val courseMap: Map<String, Course> = allCourses.associateBy { it.code }

    /**
     * Generates all 3 intelligent plan alternatives:
     * 1. Balanced Plan
     * 2. Fastest Graduation Plan
     * 3. Light Workload Plan
     */
    fun generateAllPlans(
        studentStatusMap: Map<String, CourseStatus>,
        studentConfidence: Double = 7.0,
        customDifficultyMap: Map<String, Double> = emptyMap(),
        studentName: String = "Student",
        degreeProgram: String = "BS Fisheries",
        currentAcademicYear: String = "2026-2027",
        currentSemester: String = "1st semester",
        targetGraduationYear: Int = 2028,
        targetCourseCode: String? = null,
        availableStudyHours: Double? = null,
        commitmentHours: Double = 0.0,
        maxAllowedCredits: Int = 24,
        courseOfferings: List<CourseOffering> = emptyList(),
        confirmedOfferingsOnly: Boolean = false
    ): SmartSemesterPlannerResult {
        val completedCodes = studentStatusMap.filterValues { it == CourseStatus.COMPLETED }.keys.toSet()
        val inProgressCodes = studentStatusMap.filterValues { it == CourseStatus.IN_PROGRESS }.keys.toSet()

        val completedCredits = completedCodes.sumOf { courseMap[it]?.totalUnits ?: 0 }
        val enrolledCredits = inProgressCodes.sumOf { courseMap[it]?.totalUnits ?: 0 }
        val totalDegreeCredits = allCourses.sumOf { it.totalUnits }
        val remainingCredits = totalDegreeCredits - (completedCredits + enrolledCredits).coerceAtMost(totalDegreeCredits)
        val progressPercentage = if (totalDegreeCredits > 0) {
            ((completedCredits + enrolledCredits).toFloat() / totalDegreeCredits.toFloat()).coerceIn(0f, 1f)
        } else 0f

        val currentStanding = computeStanding(completedCredits + enrolledCredits, totalDegreeCredits)

        // 1. Generate Balanced Plan
        val balancedAlt = generateAlternative(
            planType = PlanType.BALANCED,
            studentStatusMap = studentStatusMap,
            studentConfidence = studentConfidence,
            customDifficultyMap = customDifficultyMap,
            currentAcademicYear = currentAcademicYear,
            currentSemester = currentSemester,
            targetGraduationYear = targetGraduationYear,
            targetCourseCode = targetCourseCode,
            availableStudyHours = availableStudyHours,
            commitmentHours = commitmentHours,
            maxAllowedCredits = maxAllowedCredits,
            courseOfferings = courseOfferings,
            confirmedOfferingsOnly = confirmedOfferingsOnly
        )

        // 2. Generate Fastest Graduation Plan
        val fastestAlt = generateAlternative(
            planType = PlanType.FASTEST,
            studentStatusMap = studentStatusMap,
            studentConfidence = studentConfidence,
            customDifficultyMap = customDifficultyMap,
            currentAcademicYear = currentAcademicYear,
            currentSemester = currentSemester,
            targetGraduationYear = targetGraduationYear,
            targetCourseCode = targetCourseCode,
            availableStudyHours = availableStudyHours,
            commitmentHours = commitmentHours,
            maxAllowedCredits = maxAllowedCredits,
            courseOfferings = courseOfferings,
            confirmedOfferingsOnly = confirmedOfferingsOnly
        )

        // 3. Generate Light Workload Plan
        val lightAlt = generateAlternative(
            planType = PlanType.LIGHT,
            studentStatusMap = studentStatusMap,
            studentConfidence = studentConfidence,
            customDifficultyMap = customDifficultyMap,
            currentAcademicYear = currentAcademicYear,
            currentSemester = currentSemester,
            targetGraduationYear = targetGraduationYear,
            targetCourseCode = targetCourseCode,
            availableStudyHours = availableStudyHours,
            commitmentHours = commitmentHours,
            maxAllowedCredits = maxAllowedCredits,
            courseOfferings = courseOfferings,
            confirmedOfferingsOnly = confirmedOfferingsOnly
        )

        return SmartSemesterPlannerResult(
            balancedPlan = balancedAlt,
            fastestPlan = fastestAlt,
            lightPlan = lightAlt,
            selectedPlanType = PlanType.BALANCED,
            studentName = studentName,
            degreeProgram = degreeProgram,
            currentYearLevel = deriveYearLevel(completedCredits + enrolledCredits),
            currentSemester = currentSemester.ifBlank { "1st Semester" },
            currentStanding = currentStanding,
            completedCredits = completedCredits,
            enrolledCredits = enrolledCredits,
            remainingCredits = remainingCredits,
            totalDegreeCredits = totalDegreeCredits,
            progressPercentage = progressPercentage,
            targetGraduationYear = targetGraduationYear
        )
    }

    private fun generateAlternative(
        planType: PlanType,
        studentStatusMap: Map<String, CourseStatus>,
        studentConfidence: Double,
        customDifficultyMap: Map<String, Double>,
        currentAcademicYear: String,
        currentSemester: String,
        targetGraduationYear: Int,
        targetCourseCode: String?,
        availableStudyHours: Double?,
        commitmentHours: Double,
        maxAllowedCredits: Int,
        courseOfferings: List<CourseOffering>,
        confirmedOfferingsOnly: Boolean
    ): SmartPlanAlternative {
        val cycleCheck = graphEngine.detectCycle()
        if (cycleCheck is CycleCheckResult.HasCycle) {
            val roadmap = AcademicRoadmap(
                targetCourseCode = targetCourseCode, semesters = emptyList(), totalRemainingCredits = 0,
                totalTerms = 0, isGoalSatisfiable = false,
                statusSummary = "Invalid prerequisite graph: ${cycleCheck.cyclePath.joinToString(" → ")}",
                unmetPrerequisites = cycleCheck.cyclePath
            )
            return SmartPlanAlternative(
                planType = planType, title = planType.title,
                tagline = "Schedule unavailable until prerequisite data is corrected.", roadmap = roadmap,
                totalSemesters = 0, totalCredits = 0, averageCreditsPerTerm = 0.0,
                averageStressScore = 0.0, workloadClassification = WorkloadClassification.OVERLOAD_RISK,
                estimatedGraduationDate = "Unavailable", remainingSubjectsCount = cycleCheck.cyclePath.distinct().size,
                suitabilityDescription = "The curriculum contains a circular prerequisite relationship.",
                keyHighlights = listOf("Correct the prerequisite cycle before generating schedules.")
            )
        }
        val completedCodes = studentStatusMap.filterValues { it == CourseStatus.COMPLETED }.keys.toSet()
        val inProgressCodes = studentStatusMap.filterValues { it == CourseStatus.IN_PROGRESS }.keys.toSet()

        // Required courses to schedule: all degree courses not yet completed and not currently enrolled
        val coursesToSchedule: MutableSet<String> = if (targetCourseCode != null) {
            val res = graphEngine.resolvePrerequisites(targetCourseCode, studentStatusMap)
            (res.requiredCourseCodes + targetCourseCode)
                .filter { it !in completedCodes && it !in inProgressCodes }
                .toMutableSet()
        } else {
            allCourses.map { it.code }
                .filter { it !in completedCodes && it !in inProgressCodes }
                .toMutableSet()
        }

        // Satisfied set begins with COMPLETED courses + IN_PROGRESS courses
        // (because IN_PROGRESS courses finish at the end of the current term, unlocking next term)
        val satisfiedForNextTerm = (completedCodes + inProgressCodes).toMutableSet()
        val plannedSemesters = mutableListOf<PlannedSemester>()

        var termIndex = 1
        val maxLookahead = when (planType) {
            PlanType.FASTEST -> 10
            PlanType.BALANCED -> 12
            PlanType.LIGHT -> 16
        }

        val scheduledCourseTerms = mutableMapOf<String, Int>()

        while (coursesToSchedule.isNotEmpty() && termIndex <= maxLookahead) {
            val (termAcademicYear, termSemester) = termCoordinates(termIndex, currentAcademicYear, currentSemester)
            // Prerequisite eligibility and offering availability are checked independently.
            val prerequisiteEligible = coursesToSchedule.filter { code ->
                val prereqs = graphEngine.getDirectPrerequisites(code)
                prereqs.all { p -> satisfiedForNextTerm.contains(p) }
            }
            val eligible = prerequisiteEligible.filter { code ->
                if (confirmedOfferingsOnly) offeringFor(code, termAcademicYear, termSemester, courseOfferings)?.status == OfferingStatus.SCHEDULED
                else allowsPlanningAt(code, termAcademicYear, termSemester, courseOfferings)
            }

            if (eligible.isEmpty()) {
                if (prerequisiteEligible.isNotEmpty()) {
                    val ordinal = termOrdinal(termAcademicYear, termSemester)
                    val laterConfirmed = prerequisiteEligible.any { code -> courseOfferings.any {
                        it.isCurrent && it.courseCode == code && it.status == OfferingStatus.SCHEDULED && termOrdinal(it.academicYear, it.semester) > ordinal
                    } }
                    if (confirmedOfferingsOnly && !laterConfirmed) break
                    // Keep a real wait term in the timeline when eligible courses are confirmed unavailable.
                    val title = computeTermTitle(termIndex, currentAcademicYear, currentSemester)
                    plannedSemesters += PlannedSemester(
                        semesterIndex = termIndex, title = title, courses = emptyList(), totalCredits = 0,
                        fuzzyStress = fuzzyEngine.evaluateDetailed(studentConfidence, 5.0, 0, 0, 0, 0, availableStudyHours, commitmentHours, maxAllowedCredits),
                        explanation = "No prerequisite-eligible subject has a confirmed offering for $termAcademicYear $termSemester. The roadmap waits for a later offering."
                    )
                    termIndex++
                    continue
                }
                // Deadlock / unmet prerequisites outside curriculum
                break
            }

            // Configure credit cap and difficulty constraints based on plan type and Mamdani engine
            val avgCandidateDiff = eligible.map {
                customDifficultyMap[it] ?: courseMap[it]?.defaultDifficulty ?: 5.0
            }.average().takeIf { !it.isNaN() } ?: 5.0

            val fuzzyRec = fuzzyEngine.evaluate(
                confidence = studentConfidence,
                difficulty = avgCandidateDiff,
                plannedCredits = 15
            )

            val (targetCreditLimit, maxHardCap, maxHeavyCourses) = when (planType) {
                PlanType.BALANCED -> {
                    // Mamdani-derived recommended credits (15-18), allowed up to 21 if curriculum blocks require
                    val cap = fuzzyRec.recommendedCreditHours.coerceIn(16, 19)
                    Triple(cap, 21, 2)
                }
                PlanType.FASTEST -> {
                    // Maximum allowable academic load (21-24 credits)
                    Triple(22, 24, 4)
                }
                PlanType.LIGHT -> {
                    // Reduced credit load (12-15 credits) to minimize pressure
                    Triple(14, 16, 1)
                }
            }

            // Sort eligible courses:
            val sortedEligible = when (planType) {
                PlanType.FASTEST -> {
                    // Prioritize courses that unlock the most downstream courses (critical path)
                    eligible.sortedWith(
                        compareByDescending<String> { graphEngine.getDirectDependents(it).size }
                            .thenBy { courseMap[it]?.curriculumTerm?.orderIndex ?: 99 }
                            .thenBy { it == targetCourseCode }
                    )
                }
                PlanType.BALANCED -> {
                    // Curriculum semester order, then balance difficult & moderate courses
                    eligible.sortedWith(
                        compareBy<String> { it == targetCourseCode }
                            .thenBy { courseMap[it]?.curriculumTerm?.orderIndex ?: 99 }
                            .thenByDescending { graphEngine.getDirectDependents(it).size }
                    )
                }
                PlanType.LIGHT -> {
                    // Prioritize easier/moderate courses first to keep semester difficulty low
                    eligible.sortedWith(
                        compareBy<String> { customDifficultyMap[it] ?: courseMap[it]?.defaultDifficulty ?: 5.0 }
                            .thenBy { courseMap[it]?.curriculumTerm?.orderIndex ?: 99 }
                    )
                }
            }

            val termCourses = mutableListOf<PlannedCourse>()
            var currentTermCredits = 0
            var heavyCourseCount = 0

            for (cCode in sortedEligible) {
                val course = courseMap[cCode] ?: continue
                val diff = customDifficultyMap[cCode] ?: course.defaultDifficulty
                val isHeavy = diff >= 6.5

                if (isHeavy && heavyCourseCount >= maxHeavyCourses && termCourses.isNotEmpty()) {
                    continue // Skip to avoid clustering too many difficult subjects in one semester
                }

                if (currentTermCredits + course.totalUnits <= targetCreditLimit || termCourses.isEmpty()) {
                    val isTarget = (cCode == targetCourseCode)
                    val reason = buildDetailedReason(
                        course = course,
                        termIndex = termIndex,
                        planType = planType,
                        completedInPast = completedCodes,
                        inProgressNow = inProgressCodes,
                        scheduledCourseTerms = scheduledCourseTerms
                    )
                    termCourses.add(
                        PlannedCourse(
                            course = course,
                            recommendationReason = reason,
                            isTargetGoal = isTarget,
                            estimatedDifficulty = diff,
                            offeringStatus = offeringFor(cCode, termAcademicYear, termSemester, courseOfferings)?.status ?: OfferingStatus.UNCONFIRMED,
                            offeringConfirmed = offeringFor(cCode, termAcademicYear, termSemester, courseOfferings)?.status == OfferingStatus.SCHEDULED,
                            offeringNote = offeringNote(cCode, termAcademicYear, termSemester, courseOfferings),
                            offeringAcademicYear = termAcademicYear,
                            offeringSemester = termSemester
                        )
                    )
                    currentTermCredits += course.totalUnits
                    if (isHeavy) heavyCourseCount++
                } else if (currentTermCredits + course.totalUnits <= maxHardCap && termCourses.size < 4 && planType != PlanType.LIGHT) {
                    val isTarget = (cCode == targetCourseCode)
                    val reason = buildDetailedReason(
                        course = course,
                        termIndex = termIndex,
                        planType = planType,
                        completedInPast = completedCodes,
                        inProgressNow = inProgressCodes,
                        scheduledCourseTerms = scheduledCourseTerms
                    )
                    termCourses.add(
                        PlannedCourse(
                            course = course,
                            recommendationReason = reason,
                            isTargetGoal = isTarget,
                            estimatedDifficulty = diff,
                            offeringStatus = offeringFor(cCode, termAcademicYear, termSemester, courseOfferings)?.status ?: OfferingStatus.UNCONFIRMED,
                            offeringConfirmed = offeringFor(cCode, termAcademicYear, termSemester, courseOfferings)?.status == OfferingStatus.SCHEDULED,
                            offeringNote = offeringNote(cCode, termAcademicYear, termSemester, courseOfferings),
                            offeringAcademicYear = termAcademicYear,
                            offeringSemester = termSemester
                        )
                    )
                    currentTermCredits += course.totalUnits
                    if (isHeavy) heavyCourseCount++
                }
            }

            val termDiff = termCourses.map { it.estimatedDifficulty }.average().takeIf { !it.isNaN() } ?: 5.0
            val termFuzzy = fuzzyEngine.evaluateDetailed(
                confidence = studentConfidence,
                difficulty = termDiff,
                plannedCredits = currentTermCredits,
                difficultSubjects = termCourses.count { it.estimatedDifficulty >= 7.0 },
                moderateSubjects = termCourses.count { it.estimatedDifficulty in 4.0..6.99 },
                easySubjects = termCourses.count { it.estimatedDifficulty < 4.0 },
                availableStudyHours = availableStudyHours,
                commitmentHours = commitmentHours,
                maxAllowedCredits = maxAllowedCredits
            )

            val termTitle = computeTermTitle(termIndex, currentAcademicYear, currentSemester)

            val termExplanation = buildString {
                append("$termTitle: $currentTermCredits credit units across ${termCourses.size} subjects. ")
                when (termFuzzy.stressCategory) {
                    StressCategory.LOW -> append("Balanced cognitive load (${termFuzzy.stressScore.toInt()}% stress). ")
                    StressCategory.MODERATE -> append("Moderate workload challenge (${termFuzzy.stressScore.toInt()}% stress). ")
                    StressCategory.HIGH -> append("High-density semester (${termFuzzy.stressScore.toInt()}% stress); workload warning. ")
                }
                when (planType) {
                    PlanType.FASTEST -> append("Accelerated load to unlock prerequisite chains.")
                    PlanType.BALANCED -> append("Harmonized pace with steady progress.")
                    PlanType.LIGHT -> append("Capped credits to maintain manageable stress.")
                }
            }

            plannedSemesters.add(
                PlannedSemester(
                    semesterIndex = termIndex,
                    title = termTitle,
                    courses = termCourses,
                    totalCredits = currentTermCredits,
                    fuzzyStress = termFuzzy,
                    explanation = termExplanation
                )
            )

            // Update satisfied set for next terms
            for (tc in termCourses) {
                satisfiedForNextTerm.add(tc.course.code)
                coursesToSchedule.remove(tc.course.code)
                scheduledCourseTerms[tc.course.code] = termIndex
            }

            termIndex++
        }

        val totalCredits = plannedSemesters.sumOf { it.totalCredits }
        val avgCredits = if (plannedSemesters.isNotEmpty()) totalCredits.toDouble() / plannedSemesters.size else 0.0
        val avgStress = if (plannedSemesters.isNotEmpty()) plannedSemesters.map { it.fuzzyStress.stressScore }.average() else 0.0

        val workloadClassification = when {
            avgStress <= 45.0 -> WorkloadClassification.BALANCED
            avgStress <= 75.0 -> WorkloadClassification.CHALLENGING
            else -> WorkloadClassification.OVERLOAD_RISK
        }

        val computedGraduation = computeGraduationDate(
            termsCount = plannedSemesters.size,
            currentAcademicYear = currentAcademicYear,
            currentSemester = currentSemester
        )
        val hasTentativeOfferings = plannedSemesters.flatMap { it.courses }.any { !it.offeringConfirmed }
        val estGraduation = when {
            coursesToSchedule.isNotEmpty() && confirmedOfferingsOnly -> "Not estimable (required offering not confirmed)"
            hasTentativeOfferings || coursesToSchedule.isNotEmpty() -> "$computedGraduation (tentative: verify course offerings)"
            else -> computedGraduation
        }

        val tagline = when (planType) {
            PlanType.BALANCED -> "Recommended optimal blend of steady graduation pace and balanced cognitive load."
            PlanType.FASTEST -> "Maximizes allowable credit hours to graduate at the earliest valid milestone."
            PlanType.LIGHT -> "Spreads remaining coursework over comfortable terms with minimal academic pressure."
        }

        val suitability = when (planType) {
            PlanType.BALANCED -> "Best for students seeking a standard, predictable academic routine without overload."
            PlanType.FASTEST -> "Best for motivated students with high confidence who want to finish early."
            PlanType.LIGHT -> "Best for working students or those needing a less stressful, manageable schedule."
        }

        val highlights = when (planType) {
            PlanType.BALANCED -> listOf(
                "${plannedSemesters.size} planned semesters ($totalCredits units)",
                "Average ${String.format("%.1f", avgCredits)} units/term (${workloadClassification.label})",
                "Graduation: $estGraduation",
                "Difficulty evenly distributed across terms"
            )
            PlanType.FASTEST -> listOf(
                "Earliest completion in ${plannedSemesters.size} semesters",
                "Average ${String.format("%.1f", avgCredits)} units/term (${workloadClassification.label})",
                "Graduation: $estGraduation",
                "Prioritizes bottleneck prerequisite subjects"
            )
            PlanType.LIGHT -> listOf(
                "Comfortable ${plannedSemesters.size} semesters with lower stress",
                "Average ${String.format("%.1f", avgCredits)} units/term (${workloadClassification.label})",
                "Graduation: $estGraduation",
                "Limits hard subjects to max 1 per term"
            )
        }

        val isSatisfied = coursesToSchedule.isEmpty()
        val roadmap = AcademicRoadmap(
            targetCourseCode = targetCourseCode,
            semesters = plannedSemesters,
            totalRemainingCredits = totalCredits,
            totalTerms = plannedSemesters.size,
            isGoalSatisfiable = isSatisfied,
            statusSummary = if (isSatisfied) {
                "${planType.title} generated: ${plannedSemesters.size} semesters ($totalCredits units)."
            } else {
                "Incomplete schedule: ${coursesToSchedule.size} subjects could not be resolved within horizon."
            },
            unmetPrerequisites = coursesToSchedule.toList()
        )

        return SmartPlanAlternative(
            planType = planType,
            title = planType.title,
            tagline = tagline,
            roadmap = roadmap,
            totalSemesters = plannedSemesters.size,
            totalCredits = totalCredits,
            averageCreditsPerTerm = avgCredits,
            averageStressScore = avgStress,
            workloadClassification = workloadClassification,
            estimatedGraduationDate = estGraduation,
            remainingSubjectsCount = plannedSemesters.sumOf { it.courses.size },
            suitabilityDescription = suitability,
            keyHighlights = highlights
        )
    }

    private fun buildDetailedReason(
        course: Course,
        termIndex: Int,
        planType: PlanType,
        completedInPast: Set<String>,
        inProgressNow: Set<String>,
        scheduledCourseTerms: Map<String, Int>
    ): String {
        val prereqs = graphEngine.getDirectPrerequisites(course.code)
        val dependents = graphEngine.getDirectDependents(course.code)

        if (prereqs.isEmpty()) {
            return if (dependents.isNotEmpty()) {
                "Foundational subject with no prerequisites; unlocks key advanced course(s) [${dependents.take(2).joinToString()}]."
            } else {
                "Recommended for Semester $termIndex because it has no pending prerequisites and maintains steady credit progress."
            }
        }

        // Check which prereqs were in progress or completed
        val inProgressPrereqs = prereqs.filter { it in inProgressNow }
        val priorTermPrereqs = prereqs.filter { scheduledCourseTerms[it] != null }
        val pastPrereqs = prereqs.filter { it in completedInPast }

        return when {
            termIndex == 1 && inProgressPrereqs.isNotEmpty() -> {
                val pName = inProgressPrereqs.map { courseMap[it]?.title ?: it }.joinToString()
                "Recommended for Semester 1 because you are currently completing its prerequisite ($pName) this term."
            }
            priorTermPrereqs.isNotEmpty() -> {
                val latestPrereqTerm = priorTermPrereqs.maxOfOrNull { scheduledCourseTerms[it] ?: 0 } ?: 0
                val pName = priorTermPrereqs.map { courseMap[it]?.title ?: it }.joinToString()
                "Scheduled for Semester $termIndex immediately following prerequisite completion ($pName) in Semester $latestPrereqTerm."
            }
            pastPrereqs.isNotEmpty() -> {
                val pName = pastPrereqs.map { courseMap[it]?.title ?: it }.joinToString()
                "Recommended for Semester $termIndex because you have already completed its required prerequisite, $pName."
            }
            else -> {
                "Prerequisites satisfied; scheduled in Semester $termIndex to optimize ${planType.title.lowercase()} balance."
            }
        }
    }

    private fun computeTermTitle(termIndex: Int, currentAcademicYear: String, currentSemester: String): String {
        // e.g. Current: AY 2026-2027 1st semester
        val (ay, semester) = termCoordinates(termIndex, currentAcademicYear, currentSemester)
        return "Term $termIndex (AY $ay, $semester)"
    }

    private fun termCoordinates(termIndex: Int, currentAcademicYear: String, currentSemester: String): Pair<String, String> {
        val isFirstSem = currentSemester.contains("1st", ignoreCase = true)
        val startYear = currentAcademicYear.take(4).toIntOrNull() ?: 2026
        val termOffset = if (isFirstSem) termIndex else termIndex + 1
        val yearOffset = (termOffset - 1) / 2
        val ayStart = startYear + yearOffset
        val semester = if (termOffset % 2 == 1) "1st Semester" else "2nd Semester"
        return "$ayStart-${ayStart + 1}" to semester
    }

    private fun offeringFor(code: String, academicYear: String, semester: String, offerings: List<CourseOffering>): CourseOffering? =
        offerings.lastOrNull { it.isCurrent && it.courseCode == code && it.academicYear == academicYear && it.semester.equals(semester, ignoreCase = true) }

    private fun allowsPlanningAt(code: String, academicYear: String, semester: String, offerings: List<CourseOffering>): Boolean {
        val current = offeringFor(code, academicYear, semester, offerings)
        if (current?.status == OfferingStatus.UNAVAILABLE) return false
        if (current == null) {
            val currentOrdinal = termOrdinal(academicYear, semester)
            val laterConfirmed = offerings.any {
                it.isCurrent && it.courseCode == code && it.status == OfferingStatus.SCHEDULED &&
                    termOrdinal(it.academicYear, it.semester) > currentOrdinal
            }
            if (laterConfirmed) return false
        }
        return true
    }

    private fun termOrdinal(academicYear: String, semester: String): Int {
        val startYear = academicYear.take(4).toIntOrNull() ?: Int.MAX_VALUE / 4
        val semesterIndex = if (semester.contains("1st", true)) 0 else if (semester.contains("2nd", true)) 1 else 2
        return startYear * 3 + semesterIndex
    }

    private fun offeringNote(code: String, academicYear: String, semester: String, offerings: List<CourseOffering>): String {
        val offering = offeringFor(code, academicYear, semester, offerings)
        return when (offering?.status) {
            OfferingStatus.SCHEDULED -> "Confirmed offering for AY $academicYear, $semester.${offering.remarks.takeIf { it.isNotBlank() }?.let { " $it" }.orEmpty()}"
            OfferingStatus.UNAVAILABLE -> "The university confirmed $code is unavailable for AY $academicYear, $semester."
            OfferingStatus.UNCONFIRMED -> "Offering for AY $academicYear, $semester is unconfirmed.${offering.remarks.takeIf { it.isNotBlank() }?.let { " $it" }.orEmpty()}"
            null -> "No verified offering record for AY $academicYear, $semester; treat this placement as tentative."
        }
    }

    private fun computeGraduationDate(termsCount: Int, currentAcademicYear: String, currentSemester: String): String {
        if (termsCount <= 0) return "Graduation Ready"
        val isFirstSem = currentSemester.contains("1st", ignoreCase = true)
        val startYear = currentAcademicYear.take(4).toIntOrNull() ?: 2026

        val termOffset = if (isFirstSem) termsCount else termsCount + 1
        val isSecondSem = (termOffset % 2 == 0)
        val yearOffset = (termOffset - 1) / 2
        val gradYear = startYear + yearOffset + (if (isSecondSem) 1 else 0)

        val month = if (isSecondSem) "June" else "January"
        val semStr = if (isSecondSem) "2nd Semester" else "1st Semester"
        val ayStr = "AY ${startYear + yearOffset}-${startYear + yearOffset + 1}"

        return "$month $gradYear ($ayStr, $semStr)"
    }

    private fun deriveYearLevel(totalCredits: Int): String {
        return when {
            totalCredits < 45 -> "1st Year"
            totalCredits < 90 -> "2nd Year"
            totalCredits < 135 -> "3rd Year"
            else -> "4th Year / Senior"
        }
    }

    private fun computeStanding(earnedCredits: Int, totalCredits: Int): String {
        val pct = (earnedCredits.toFloat() / totalCredits.coerceAtLeast(1).toFloat()) * 100
        return when {
            pct >= 75 -> "Senior Standing (Near Completion)"
            pct >= 50 -> "Junior Standing (On-Track)"
            pct >= 25 -> "Sophomore Standing (Regular)"
            else -> "Freshman Standing (Regular)"
        }
    }
}
