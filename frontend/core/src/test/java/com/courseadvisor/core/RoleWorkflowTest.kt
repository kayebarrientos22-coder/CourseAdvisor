package com.courseadvisor.core

import com.courseadvisor.core.catalog.CatalogFix
import com.courseadvisor.core.catalog.CatalogValidator
import com.courseadvisor.core.catalog.IssueType
import com.courseadvisor.core.fuzzy.MamdaniFuzzyEngine
import com.courseadvisor.core.graph.PrerequisiteGraphEngine
import com.courseadvisor.core.model.CatalogPackage
import com.courseadvisor.core.model.Course
import com.courseadvisor.core.model.CourseStatus
import com.courseadvisor.core.model.CurriculumData
import com.courseadvisor.core.model.SemesterTerm
import com.courseadvisor.core.model.SharedPlan
import com.courseadvisor.core.model.SharedPlanMapper
import com.courseadvisor.core.planner.AcademicRoadmapPlanner
import com.courseadvisor.core.planner.PlanEditor
import com.courseadvisor.core.planner.PlanStressAnalyzer
import com.courseadvisor.core.planner.PlannerConfig
import com.courseadvisor.core.security.EnvelopeKind
import com.courseadvisor.core.security.SecureEnvelope
import com.courseadvisor.core.security.SecureEnvelopeException
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.io.File

class RoleWorkflowTest {

    private lateinit var curriculum: CurriculumData
    private lateinit var engine: PrerequisiteGraphEngine
    private val fuzzy = MamdaniFuzzyEngine()
    private val json = Json { ignoreUnknownKeys = true }

    @Before
    fun setUp() {
        val f = File("../app/src/main/assets/curriculum_msu_naawan_bs_fisheries.json").takeIf { it.exists() }
            ?: File("app/src/main/assets/curriculum_msu_naawan_bs_fisheries.json")
        curriculum = json.decodeFromString(f.readText())
        engine = PrerequisiteGraphEngine(curriculum.courses)
    }

    private fun course(code: String, term: SemesterTerm, vararg prereqs: String) = Course(
        id = code, code = code, title = "Title $code", lectureUnits = 3, labUnits = 0, totalUnits = 3,
        curriculumTerm = term, prerequisites = prereqs.toList()
    )

    // ---------- Admin: Validate / Fix Cycle Errors ----------

    @Test
    fun officialCurriculum_isPublishable() {
        val report = CatalogValidator.validate(curriculum)
        assertTrue(report.errors.joinToString { it.message }, report.isPublishable)
        assertTrue(report.cycles.isEmpty())
    }

    @Test
    fun validator_findsAllCycles_andFixRemovesThem() {
        val bad = CurriculumData(
            degreeProgram = "Test", institution = "Test", effectiveAY = "X", totalUnits = 18,
            courses = listOf(
                course("A", SemesterTerm.YEAR1_SEM1, "C"),          // A requires C (forward edge = mistake)
                course("B", SemesterTerm.YEAR1_SEM2, "A"),
                course("C", SemesterTerm.YEAR2_SEM1, "B"),
                course("X", SemesterTerm.YEAR2_SEM1, "Y"),
                course("Y", SemesterTerm.YEAR2_SEM2, "X"),
                course("Z", SemesterTerm.YEAR3_SEM1, "Z")
            )
        )
        val report = CatalogValidator.validate(bad)
        assertFalse(report.isPublishable)
        assertEquals(2, report.cycles.size)
        assertTrue(report.issues.any { it.type == IssueType.SELF_PREREQUISITE && it.courseCode == "Z" })

        val abc = report.cycles.first { "A" in it.cyclePath }
        val recommended = abc.fixes.first() as CatalogFix.RemovePrerequisite
        assertEquals("A", recommended.courseCode)
        assertEquals("C", recommended.prerequisiteCode)

        var fixed = bad
        repeat(10) {
            val r = CatalogValidator.validate(fixed)
            val issue = r.errors.firstOrNull() ?: return@repeat
            fixed = CatalogValidator.applyFix(fixed, issue.fixes.first())
        }
        val finalReport = CatalogValidator.validate(fixed)
        assertTrue(finalReport.isPublishable)
        assertTrue(PrerequisiteGraphEngine(fixed.courses).detectCycle() is com.courseadvisor.core.graph.CycleCheckResult.NoCycle)
    }

    @Test
    fun validator_flagsUnknownPrerequisite() {
        val bad = curriculum.copy(courses = curriculum.courses + course("NEW1", SemesterTerm.YEAR4_SEM2, "NOPE"))
        val report = CatalogValidator.validate(bad)
        assertTrue(report.errors.any { it.type == IssueType.UNKNOWN_PREREQUISITE && it.courseCode == "NEW1" })
    }

    // ---------- System: Encrypt Data ----------

    @Test
    fun secureEnvelope_roundTrip_andRejectsWrongPassphrase() {
        val pkg = CatalogPackage(2, 1L, "Registrar", curriculum)
        val plain = json.encodeToString(CatalogPackage.serializer(), pkg)
        val sealed = SecureEnvelope.seal(plain, "s3cret-pass".toCharArray(), EnvelopeKind.CATALOG)

        assertFalse(sealed.contains("Aquaculture"))
        assertEquals(plain, SecureEnvelope.open(sealed, "s3cret-pass".toCharArray(), EnvelopeKind.CATALOG))

        try {
            SecureEnvelope.open(sealed, "wrong-pass".toCharArray(), EnvelopeKind.CATALOG); fail()
        } catch (e: SecureEnvelopeException) { assertTrue(e.message!!.contains("Wrong passphrase")) }

        try {
            SecureEnvelope.open(sealed, "s3cret-pass".toCharArray(), EnvelopeKind.PLAN); fail()
        } catch (e: SecureEnvelopeException) { assertTrue(e.message!!.contains("Wrong file type")) }
    }

    @Test
    fun secureEnvelope_detectsTampering() {
        val sealed = SecureEnvelope.seal("hello plan", "passphrase".toCharArray(), EnvelopeKind.PLAN)
        val env = json.decodeFromString(SecureEnvelope.Envelope.serializer(), sealed)
        val bytes = java.util.Base64.getDecoder().decode(env.ciphertext)
        bytes[0] = (bytes[0].toInt() xor 1).toByte()
        val tampered = json.encodeToString(
            SecureEnvelope.Envelope.serializer(),
            env.copy(ciphertext = java.util.Base64.getEncoder().encodeToString(bytes))
        )
        try {
            SecureEnvelope.open(tampered, "passphrase".toCharArray(), EnvelopeKind.PLAN); fail()
        } catch (e: SecureEnvelopeException) { /* expected */ }
    }

    // ---------- Student: Reorder Courses ----------

    @Test
    fun planEditor_blocksMovesThatBreakPrerequisites_andAllowsValidOnes() {
        val planner = AcademicRoadmapPlanner(engine, fuzzy)
        val roadmap = planner.generateRoadmap(null, emptyMap(), PlannerConfig(studentConfidence = 7.0))
        val editor = PlanEditor(engine, fuzzy)

        // BIO101 is a root prerequisite of many courses; moving it to the last term must be blocked.
        val bioTerm = roadmap.semesters.first { s -> s.courses.any { it.course.code == "BIO101" } }.semesterIndex
        val blocked = editor.checkMove(roadmap, "BIO101", roadmap.semesters.size, emptyMap())
        assertFalse(blocked.allowed)
        assertTrue(blocked.violations.isNotEmpty())

        // Find any course with a legal destination and move it.
        val candidate = roadmap.semesters.flatMap { it.courses }.map { it.course.code }.firstNotNullOf { code ->
            editor.validPlacements(roadmap, code, emptyMap()).firstOrNull { it.allowed }?.let { code to it.targetSemesterIndex }
        }
        val result = editor.moveCourse(roadmap, candidate.first, candidate.second, emptyMap(), 7.0)
        assertTrue(result.check.allowed)
        assertEquals(roadmap.semesters.sumOf { it.totalCredits }, result.roadmap.semesters.sumOf { it.totalCredits })

        // Every course still comes after all its prerequisites.
        val termOf = result.roadmap.semesters.flatMap { s -> s.courses.map { it.course.code to s.semesterIndex } }.toMap()
        for ((code, t) in termOf) {
            for (p in engine.getDirectPrerequisites(code)) {
                assertTrue("$code in $t but $p in ${termOf[p]}", (termOf[p] ?: 0) < t)
            }
        }
        assertNotEquals(0, bioTerm)
    }

    // ---------- Student → Advisor: Share + Check Stress ----------

    @Test
    fun sharedPlan_serializesEncrypts_andStressIsAnalyzed() {
        val planner = AcademicRoadmapPlanner(engine, fuzzy)
        val roadmap = planner.generateRoadmap(null, mapOf("BIO101" to CourseStatus.COMPLETED), PlannerConfig(studentConfidence = 3.0))
        val plan = SharedPlanMapper.fromRoadmap(
            "p1", roadmap, "Juan", "BS Fisheries", "AY 2025-2026", 3.0, listOf("BIO101"), false, 100L
        )
        val sealed = SecureEnvelope.seal(json.encodeToString(SharedPlan.serializer(), plan), "advisor-pin".toCharArray(), EnvelopeKind.PLAN)
        val restored = json.decodeFromString(SharedPlan.serializer(), SecureEnvelope.open(sealed, "advisor-pin".toCharArray(), EnvelopeKind.PLAN))
        assertEquals(plan, restored)
        assertEquals(roadmap.totalRemainingCredits, restored.totalCredits)

        val report = PlanStressAnalyzer.analyze(restored)
        assertTrue(report.peakStress >= report.averageStress)
        assertTrue(report.verdict.isNotBlank())
    }
}
