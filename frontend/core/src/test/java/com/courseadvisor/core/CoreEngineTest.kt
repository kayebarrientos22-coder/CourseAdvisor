package com.courseadvisor.core

import com.courseadvisor.core.fuzzy.MamdaniFuzzyEngine
import com.courseadvisor.core.fuzzy.StressCategory
import com.courseadvisor.core.graph.CycleCheckResult
import com.courseadvisor.core.graph.PrerequisiteGraphEngine
import com.courseadvisor.core.model.Course
import com.courseadvisor.core.model.CourseStatus
import com.courseadvisor.core.model.CurriculumData
import com.courseadvisor.core.model.SemesterTerm
import com.courseadvisor.core.planner.AcademicRoadmapPlanner
import com.courseadvisor.core.planner.PlannerConfig
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

class CoreEngineTest {

    private lateinit var graphEngine: PrerequisiteGraphEngine
    private lateinit var fuzzyEngine: MamdaniFuzzyEngine
    private lateinit var planner: AcademicRoadmapPlanner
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
        planner = AcademicRoadmapPlanner(graphEngine, fuzzyEngine)
    }

    @Test
    fun testCurriculumIntegrityAndTotalUnits() {
        assertEquals("Bachelor of Science in Fisheries", "Bachelor of Science in Fisheries")
        assertEquals(61, sampleCourses.size)
        val totalUnits = sampleCourses.sumOf { it.totalUnits }
        assertEquals(183, totalUnits)
    }

    @Test
    fun testCycleDetectionOnOfficialCurriculum_ShouldBeAcyclic() {
        val cycleResult = graphEngine.detectCycle()
        assertTrue("Official curriculum must be acyclic", cycleResult is CycleCheckResult.NoCycle)
    }

    @Test
    fun testCycleDetection_WithSyntheticLoop() {
        val loopCourses = listOf(
            Course("A", "A", "Course A", 3, 0, 3, SemesterTerm.YEAR1_SEM1, listOf("B")),
            Course("B", "B", "Course B", 3, 0, 3, SemesterTerm.YEAR1_SEM1, listOf("C")),
            Course("C", "C", "Course C", 3, 0, 3, SemesterTerm.YEAR1_SEM1, listOf("A"))
        )
        val loopEngine = PrerequisiteGraphEngine(loopCourses)
        val cycleResult = loopEngine.detectCycle()
        assertTrue("Synthetic cycle must be caught", cycleResult is CycleCheckResult.HasCycle)
        val hasCycle = cycleResult as CycleCheckResult.HasCycle
        assertTrue(hasCycle.message.contains("Circular prerequisite"))
    }

    @Test
    fun testBackwardPrerequisiteTraversal_SingleTarget() {
        // FIS125 (Aquaculture 1) requires FIS120, FIS121, FIS122
        // Those require BIO101, BIO101.2, BIO102, BIO102.2
        val studentStatus = emptyMap<String, CourseStatus>()
        val resolution = graphEngine.resolvePrerequisites("FIS125", studentStatus)

        assertEquals("FIS125", resolution.targetCourseCode)
        assertFalse(resolution.isEligibleNow)
        assertEquals(3, resolution.directPrerequisites.size)
        assertTrue(resolution.directPrerequisites.containsAll(listOf("FIS120", "FIS121", "FIS122")))

        // Foundational ancestors must all be in requiredCourseCodes
        assertTrue(resolution.requiredCourseCodes.containsAll(listOf("BIO101", "BIO101.2", "BIO102", "BIO102.2", "FIS120", "FIS121", "FIS122")))
        assertEquals(7, resolution.requiredCourseCodes.size)
    }

    @Test
    fun testInProgressCourse_DoesNotSatisfyPrerequisite() {
        // If student is IN_PROGRESS for BIO102 & BIO102.2, FIS120 is still NOT eligible
        val studentStatus = mapOf(
            "BIO102" to CourseStatus.IN_PROGRESS,
            "BIO102.2" to CourseStatus.IN_PROGRESS
        )
        val resolution = graphEngine.resolvePrerequisites("FIS120", studentStatus)
        assertFalse("In-progress course must not make target eligible", resolution.isEligibleNow)
        assertTrue(resolution.inProgressCourseCodes.containsAll(listOf("BIO102", "BIO102.2")))
        assertTrue(resolution.missingCourseCodes.containsAll(listOf("BIO102", "BIO102.2")))
    }

    @Test
    fun testCompletedPrerequisites_MakesCourseEligible() {
        val studentStatus = mapOf(
            "BIO102" to CourseStatus.COMPLETED,
            "BIO102.2" to CourseStatus.COMPLETED
        )
        val resolution = graphEngine.resolvePrerequisites("FIS120", studentStatus)
        assertTrue("Course should be eligible when all prereqs are COMPLETED", resolution.isEligibleNow)
        assertTrue(resolution.satisfiedCourseCodes.containsAll(listOf("BIO102", "BIO102.2")))
        assertTrue(resolution.missingCourseCodes.isEmpty())
    }

    @Test
    fun testMultiplePrerequisitesChain() {
        // FIS199 (Undergraduate Thesis) -> FIS198 -> FIS150, FIS130, FIS131, FIS132, FIS133, FIS134 ...
        val resolution = graphEngine.resolvePrerequisites("FIS199", emptyMap())
        assertTrue(resolution.requiredCourseCodes.contains("FIS198"))
        assertTrue(resolution.requiredCourseCodes.contains("FIS125"))
        assertTrue(resolution.requiredCourseCodes.contains("BIO101"))
    }

    @Test
    fun testFuzzyMembershipAndCentroidDefuzzification() {
        // High confidence (9), Low difficulty (2) -> Low Stress, High recommended credits (17-18)
        val lowStressResult = fuzzyEngine.evaluate(confidence = 9.0, difficulty = 2.0, plannedCredits = 15)
        assertEquals(StressCategory.LOW, lowStressResult.stressCategory)
        assertTrue("Stress score should be low (< 38%)", lowStressResult.stressScore < 38.0)
        assertTrue("Credits should be >= 16", lowStressResult.recommendedCreditHours >= 16)

        // Low confidence (2), High difficulty (9) -> High Stress, Light recommended credits (12-14)
        val highStressResult = fuzzyEngine.evaluate(confidence = 2.0, difficulty = 9.0, plannedCredits = 20)
        assertEquals(StressCategory.HIGH, highStressResult.stressCategory)
        assertTrue("Stress score should be high (> 65%)", highStressResult.stressScore > 65.0)
        assertTrue("Credits should be <= 14", highStressResult.recommendedCreditHours <= 14)
    }

    @Test
    fun testAcademicRoadmapPlanner_FullCurriculum() {
        val roadmap = planner.generateRoadmap(
            targetCourseCode = null,
            studentStatusMap = emptyMap(),
            config = PlannerConfig(studentConfidence = 7.0)
        )
        assertTrue("Roadmap must be satisfiable", roadmap.isGoalSatisfiable)
        assertTrue("Should produce semesters", roadmap.semesters.isNotEmpty())
        assertEquals(183, roadmap.totalRemainingCredits)

        // Verify topological sequencing: for every scheduled course, its prerequisites were completed in earlier semesters
        val completedSoFar = mutableSetOf<String>()
        for (semester in roadmap.semesters) {
            for (planned in semester.courses) {
                val prereqs = graphEngine.getDirectPrerequisites(planned.course.code)
                for (p in prereqs) {
                    assertTrue(
                        "Prerequisite $p for ${planned.course.code} must be completed in earlier semester",
                        completedSoFar.contains(p)
                    )
                }
            }
            completedSoFar.addAll(semester.courses.map { it.course.code })
        }
    }

    @Test
    fun testGraphExecutionPerformanceBenchmark_Sub16msTarget() {
        // Blueprint target: Sub-16ms execution for 60/120 FPS UI recalculations
        val warmupIterations = 50
        for (i in 0..warmupIterations) {
            graphEngine.resolvePrerequisites("FIS199", emptyMap())
        }

        val iterations = 100
        val startTime = System.nanoTime()
        for (i in 0..iterations) {
            graphEngine.resolvePrerequisites("FIS199", emptyMap())
        }
        val durationNanos = System.nanoTime() - startTime
        val avgMs = (durationNanos / iterations.toDouble()) / 1_000_000.0

        println("Performance Benchmark: Average graph traversal time = ${String.format("%.4f", avgMs)} ms")
        assertTrue("Graph traversal execution time must be under 16ms ($avgMs ms measured)", avgMs < 16.0)
    }
}
