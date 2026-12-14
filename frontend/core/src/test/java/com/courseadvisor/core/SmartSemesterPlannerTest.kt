package com.courseadvisor.core

import com.courseadvisor.core.fuzzy.MamdaniFuzzyEngine
import com.courseadvisor.core.graph.PrerequisiteGraphEngine
import com.courseadvisor.core.model.Course
import com.courseadvisor.core.model.CourseStatus
import com.courseadvisor.core.model.CurriculumData
import com.courseadvisor.core.planner.PlanType
import com.courseadvisor.core.planner.SmartSemesterPlannerEngine
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

class SmartSemesterPlannerTest {

    private lateinit var graphEngine: PrerequisiteGraphEngine
    private lateinit var fuzzyEngine: MamdaniFuzzyEngine
    private lateinit var plannerEngine: SmartSemesterPlannerEngine
    private lateinit var sampleCourses: List<Course>

    @Before
    fun setUp() {
        val jsonFile = File("../app/src/main/assets/curriculum_msu_naawan_bs_fisheries.json")
        val jsonText = if (jsonFile.exists()) {
            jsonFile.readText()
        } else {
            File("app/src/main/assets/curriculum_msu_naawan_bs_fisheries.json").readText()
        }

        val curriculum = Json { ignoreUnknownKeys = true }.decodeFromString<CurriculumData>(jsonText)
        sampleCourses = curriculum.courses
        graphEngine = PrerequisiteGraphEngine(sampleCourses)
        fuzzyEngine = MamdaniFuzzyEngine()
        plannerEngine = SmartSemesterPlannerEngine(graphEngine, fuzzyEngine)
    }

    @Test
    fun testGenerateThreeDistinctAlternatives() {
        // Assume student has completed 1st and 2nd year courses (~90 units)
        // and is currently taking FIS130, FIS134, FIS150 (from the MSU Naawan COR)
        val statusMap = mutableMapOf<String, CourseStatus>()
        
        // Mark first 30 courses as completed
        sampleCourses.take(30).forEach { statusMap[it.code] = CourseStatus.COMPLETED }
        // Mark COR courses as IN_PROGRESS
        statusMap["FIS130"] = CourseStatus.IN_PROGRESS
        statusMap["FIS134"] = CourseStatus.IN_PROGRESS
        statusMap["FIS150"] = CourseStatus.IN_PROGRESS

        val result = plannerEngine.generateAllPlans(
            studentStatusMap = statusMap,
            studentConfidence = 7.5,
            studentName = "Cristy Mae Alcover",
            currentAcademicYear = "2026-2027",
            currentSemester = "1st semester",
            targetGraduationYear = 2028
        )

        assertNotNull(result.balancedPlan)
        assertNotNull(result.fastestPlan)
        assertNotNull(result.lightPlan)

        // 1. Fastest plan should have <= total semesters than Light plan
        assertTrue(
            "Fastest plan semesters (${result.fastestPlan.totalSemesters}) must be <= Light plan semesters (${result.lightPlan.totalSemesters})",
            result.fastestPlan.totalSemesters <= result.lightPlan.totalSemesters
        )

        // 2. Light plan should have <= average credits per term than Fastest plan
        assertTrue(
            "Light plan avg credits (${result.lightPlan.averageCreditsPerTerm}) must be <= Fastest plan avg credits (${result.fastestPlan.averageCreditsPerTerm})",
            result.lightPlan.averageCreditsPerTerm <= result.fastestPlan.averageCreditsPerTerm
        )

        // 3. Verify prerequisite integrity for all 3 plans
        listOf(result.balancedPlan, result.fastestPlan, result.lightPlan).forEach { plan ->
            val completedSoFar = statusMap.filterValues { it == CourseStatus.COMPLETED }.keys.toMutableSet()
            // IN_PROGRESS completes before Term 1 starts
            completedSoFar.addAll(statusMap.filterValues { it == CourseStatus.IN_PROGRESS }.keys)

            plan.roadmap.semesters.forEach { term ->
                term.courses.forEach { plannedCourse ->
                    val prereqs = graphEngine.getDirectPrerequisites(plannedCourse.course.code)
                    prereqs.forEach { prereqCode ->
                        assertTrue(
                            "Prerequisite $prereqCode for ${plannedCourse.course.code} in ${plan.title} Term ${term.semesterIndex} must be satisfied prior to this term",
                            completedSoFar.contains(prereqCode)
                        )
                    }
                }
                // Now courses in this term are completed for future terms
                completedSoFar.addAll(term.courses.map { it.course.code })
            }
        }

        // 4. Verify human explanations exist for every course
        result.balancedPlan.roadmap.semesters.flatMap { it.courses }.forEach { plannedCourse ->
            assertTrue(
                "Recommendation reason must not be blank for ${plannedCourse.course.code}",
                plannedCourse.recommendationReason.isNotBlank()
            )
        }
    }
}
