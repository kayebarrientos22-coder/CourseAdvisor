package com.courseadvisor

import com.courseadvisor.core.model.Course
import com.courseadvisor.core.model.SemesterTerm
import com.courseadvisor.presentation.util.CorOcrParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CorOcrParserTest {

    private val sampleCurriculum = listOf(
        Course(
            id = "FIS130",
            code = "FIS130",
            title = "Aquaculture 2",
            lectureUnits = 2,
            labUnits = 3,
            totalUnits = 3,
            curriculumTerm = SemesterTerm.YEAR3_SEM1
        ),
        Course(
            id = "FIS134",
            code = "FIS134",
            title = "Fish Genetics and Breeding",
            lectureUnits = 2,
            labUnits = 3,
            totalUnits = 3,
            curriculumTerm = SemesterTerm.YEAR3_SEM1
        ),
        Course(
            id = "FIS150",
            code = "FIS150",
            title = "Fisheries Statistics",
            lectureUnits = 2,
            labUnits = 3,
            totalUnits = 3,
            curriculumTerm = SemesterTerm.YEAR3_SEM2
        )
    )

    private val sampleCorText = """
        MINDANAO STATE UNIVERSITY AT NAAWAN
        9023 Naawan, Misamis Oriental
        CERTIFICATE OF REGISTRATION
        
        NAME OF STUDENT : SIALANA, CRISTY MAE ALCOVER       ID NUMBER : 1021127
        COURSE          : Bachelor of Science in Fisheries, 2023 ACAD. YEAR : 2026-2027
        SCHOLARSHIP     :                                   SEMESTER  : 1st semester
        
        SUBJECT  SECTION  UNITS  DESCRIPTION                     SCHEDULE             ROOM
        FIS130   FIS3 - C   3    Aquaculture 2                   TH 07:00am-09:30am   TBA
        FIS134   FIS3 - C   3    Fish Genetics and Breeding      TH 09:30am-12:00pm   TBA
        FIS150   FIS3-C     3    Fisheries Statistics            TH 01:00pm-02:30pm   TBA
        
        Total Subjects : 3        Total Units : 9.0
        Date Printed : 08/17/26 12:04pm
        Printed By : SABILLA, Jeciela
        STUDENT'S COPY   SC31019060
        ARLEEN B. UY
        REGISTRAR
    """.trimIndent()

    @Test
    fun testCorOcrParserExtractsStudentInfoAccurately() {
        val result = CorOcrParser.parse(sampleCorText, sampleCurriculum)

        assertTrue("Parsing should be successful", result.isSuccess)
        val info = result.studentInfo
        assertEquals("SIALANA, CRISTY MAE ALCOVER", info.studentName)
        assertEquals("1021127", info.idNumber)
        assertTrue(info.degreeProgram.contains("Fisheries"))
        assertEquals("2026-2027", info.academicYear)
        assertEquals("1st semester", info.semester)
        assertEquals(3, info.totalSubjectsReported)
        assertEquals(9.0, info.totalUnitsReported, 0.01)
        assertEquals("08/17/26 12:04pm", info.datePrinted)
    }

    @Test
    fun testCorOcrParserExtractsAllSubjectsAndMatchesCurriculum() {
        val result = CorOcrParser.parse(sampleCorText, sampleCurriculum)

        assertTrue(result.isSuccess)
        assertEquals(3, result.subjects.size)

        val sub1 = result.subjects.firstOrNull { it.code == "FIS130" }
        assertNotNull("FIS130 must be extracted", sub1)
        assertEquals(3, sub1?.units)
        assertEquals("Aquaculture 2", sub1?.description)
        assertTrue(sub1?.isMatchedInCurriculum == true)
        assertEquals("TH 07:00am-09:30am", sub1?.schedule)
        assertEquals("TBA", sub1?.room)

        val sub2 = result.subjects.firstOrNull { it.code == "FIS134" }
        assertNotNull("FIS134 must be extracted", sub2)
        assertEquals(3, sub2?.units)
        assertEquals("Fish Genetics and Breeding", sub2?.description)
        assertTrue(sub2?.isMatchedInCurriculum == true)
        assertEquals("TH 09:30am-12:00pm", sub2?.schedule)

        val sub3 = result.subjects.firstOrNull { it.code == "FIS150" }
        assertNotNull("FIS150 must be extracted", sub3)
        assertEquals(3, sub3?.units)
        assertEquals("Fisheries Statistics", sub3?.description)
        assertTrue(sub3?.isMatchedInCurriculum == true)
    }

    @Test
    fun testCorOcrParserHandlesMinorOcrNoise() {
        val noisyText = """
            CERTIFICATE OF REGISTRATION
            NAME OF STUDENT : CRISTY ALCOVER
            ID NUMBER : 1021127
            ACAD. YEAR : 2026-2027
            SEMESTER : 1st semester
            
            SUBJECT SECTION UNITS DESCRIPTION
            F1S130 SEC-A 3 Aquaculture 2 TH 7:00-9:30 TBA
        """.trimIndent()

        val result = CorOcrParser.parse(noisyText, sampleCurriculum)
        assertTrue(result.isSuccess)
        assertEquals(1, result.subjects.size)
        // Normalized from F1S130 to FIS130
        assertEquals("FIS130", result.subjects[0].code)
        assertTrue(result.subjects[0].isMatchedInCurriculum)
    }
}
