package com.courseadvisor

import com.courseadvisor.core.graph.PrerequisiteGraphEngine
import com.courseadvisor.core.model.CourseStatus
import com.courseadvisor.core.model.CurriculumData
import com.courseadvisor.data.local.entity.CourseEntity
import com.courseadvisor.data.local.entity.StudentEntity
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AppIntegrationTest {

    @Test
    fun testCurriculumAssetLoadingAndEntityConversion() {
        val jsonFile = File("src/main/assets/curriculum_msu_naawan_bs_fisheries.json")
        val jsonText = jsonFile.readText()
        val curriculum = Json { ignoreUnknownKeys = true }.decodeFromString<CurriculumData>(jsonText)

        assertEquals("Bachelor of Science in Fisheries", curriculum.degreeProgram)
        assertEquals("Mindanao State University at Naawan", curriculum.institution)
        assertEquals(61, curriculum.courses.size)
        assertEquals(183, curriculum.totalUnits)

        // Verify Entity round-trip conversion
        val sampleCourse = curriculum.courses.first { it.code == "FIS125" }
        val entity = CourseEntity.fromDomain(sampleCourse)
        assertEquals("FIS125", entity.code)
        assertEquals("Aquaculture 1", entity.title)
        assertEquals(3, entity.totalUnits)

        val restored = entity.toDomain(sampleCourse.prerequisites)
        assertEquals(sampleCourse.code, restored.code)
        assertEquals(sampleCourse.prerequisites, restored.prerequisites)
    }

    @Test
    fun testStudentEntityDefaults() {
        val student = StudentEntity()
        assertEquals("student_default", student.studentId)
        assertEquals("BS Fisheries", student.degreeProgram)
        assertEquals(7.0, student.confidenceLevel, 0.001)
    }

    @Test
    fun testPrerequisitesChainEndToEnd_FIS143() {
        val jsonFile = File("src/main/assets/curriculum_msu_naawan_bs_fisheries.json")
        val curriculum = Json { ignoreUnknownKeys = true }.decodeFromString<CurriculumData>(jsonFile.readText())
        val engine = PrerequisiteGraphEngine(curriculum.courses)

        // FIS143 (Fisheries Entrepreneurship) -> FIS140 -> FIS130, FIS135, FIS137 ...
        val resolution = engine.resolvePrerequisites("FIS143", emptyMap())
        assertNotNull(resolution)
        assertTrue(resolution.requiredCourseCodes.contains("FIS140"))
        assertTrue(resolution.requiredCourseCodes.contains("FIS130"))
        assertTrue(resolution.requiredCourseCodes.contains("FIS125"))
        assertTrue(resolution.requiredCourseCodes.contains("BIO101"))
    }
}
