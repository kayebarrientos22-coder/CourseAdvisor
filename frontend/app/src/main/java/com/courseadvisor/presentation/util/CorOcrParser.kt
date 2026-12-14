package com.courseadvisor.presentation.util

import com.courseadvisor.core.model.Course
import com.courseadvisor.data.model.CorExtractedSubject
import com.courseadvisor.data.model.CorScanResult
import com.courseadvisor.data.model.CorStudentInfo
import java.util.UUID

object CorOcrParser {

    private val KNOWN_PREFIXES = listOf("FIS", "BIO", "CHM", "GEC", "PED", "NST", "FPE", "HAL")

    /**
     * Parses raw OCR text from a Certificate of Registration (COR) into structured data.
     */
    fun parse(rawText: String, curriculumCourses: List<Course> = emptyList()): CorScanResult {
        if (rawText.isBlank() || rawText.length < 25) {
            return CorScanResult(
                rawText = rawText,
                isSuccess = false,
                errorMessage = "Document appears unreadable or blank. Please capture a clear, well-lit photo of your Certificate of Registration."
            )
        }

        // Check for general COR indicators
        val isCorLikely = rawText.contains("CERTIFICATE", ignoreCase = true) ||
                rawText.contains("REGISTRATION", ignoreCase = true) ||
                rawText.contains("SUBJECT", ignoreCase = true) ||
                rawText.contains("NAAWAN", ignoreCase = true) ||
                rawText.contains("STUDENT", ignoreCase = true)

        if (!isCorLikely) {
            return CorScanResult(
                rawText = rawText,
                isSuccess = false,
                errorMessage = "Unrecognized document format. Please upload or scan an official Certificate of Registration (COR)."
            )
        }

        val warnings = mutableListOf<String>()

        // 1. Extract Student Information
        val studentName = extractRegex(rawText, "(?:NAME\\s*OF\\s*STUDENT|STUDENT\\s*NAME)\\s*[:\\s]+([^\\n\\r]+?)(?=\\s+ID\\s*NUMBER|\\s+ACAD|\\n|$)")
            ?: extractAfterKeyword(rawText, "NAME OF STUDENT")
            ?: ""

        val idNumber = extractRegex(rawText, "ID\\s*(?:NUMBER|NO\\.?)\\s*[:\\s]+([0-9A-Za-z-]+)")
            ?: extractRegex(rawText, "(?:STUDENT\\s*ID|ID\\s*NO)\\s*[:\\s]+([0-9A-Za-z-]+)")
            ?: ""

        val courseDegree = extractRegex(rawText, "COURSE\\s*[:\\s]+([^\\n\\r]+?)(?=\\s+ACAD|\\s+SEMESTER|\\n|$)")
            ?: extractAfterKeyword(rawText, "COURSE")
            ?: "Bachelor of Science in Fisheries"

        val acadYear = extractRegex(rawText, "ACAD(?:\\.|\\s)*YEAR\\s*[:\\s]+([0-9]{4}\\s*-\\s*[0-9]{4})")
            ?: extractRegex(rawText, "A(?:\\.?|CADEMIC)\\s*Y(?:EAR)?\\s*[:\\s]+([0-9]{4}\\s*-\\s*[0-9]{4})")
            ?: "2026-2027"

        val semester = extractRegex(rawText, "SEMESTER\\s*[:\\s]+([^\\n\\r]+?)(?=\\n|$)")
            ?: if (rawText.contains("1st sem", ignoreCase = true)) "1st semester"
            else if (rawText.contains("2nd sem", ignoreCase = true)) "2nd semester"
            else if (rawText.contains("summer", ignoreCase = true)) "Summer"
            else "1st semester"

        val scholarship = extractRegex(rawText, "SCHOLARSHIP\\s*[:\\s]+([^\\n\\r]+?)(?=\\s+SEMESTER|\\n|$)")
            ?: ""

        val totalSubjectsReported = extractRegex(rawText, "Total\\s*Subjects\\s*[:\\s]+([0-9]+)")?.toIntOrNull() ?: 0
        val totalUnitsReported = extractRegex(rawText, "Total\\s*Units\\s*[:\\s]+([0-9.]+)")?.toDoubleOrNull() ?: 0.0
        val datePrinted = extractRegex(rawText, "Date\\s*Printed\\s*[:\\s]+([^\\n\\r]+?)(?=\\s+Printed\\s*By|\\n|$)") ?: ""

        val studentInfo = CorStudentInfo(
            studentName = cleanName(studentName),
            idNumber = idNumber.trim(),
            degreeProgram = cleanDegree(courseDegree),
            academicYear = acadYear.trim(),
            semester = semester.trim(),
            scholarship = scholarship.trim(),
            datePrinted = datePrinted.trim(),
            totalSubjectsReported = totalSubjectsReported,
            totalUnitsReported = totalUnitsReported
        )

        // 2. Extract Enrolled Subjects Table
        val subjects = extractSubjects(rawText, curriculumCourses, warnings)

        if (subjects.isEmpty()) {
            return CorScanResult(
                studentInfo = studentInfo,
                subjects = emptyList(),
                rawText = rawText,
                isSuccess = false,
                errorMessage = "Could not detect enrolled subjects from the document. Please ensure the subject table is clearly visible and retry."
            )
        }

        // Check for total units discrepancy
        val calculatedUnits = subjects.sumOf { it.units }
        if (totalUnitsReported > 0.0 && calculatedUnits.toDouble() != totalUnitsReported) {
            warnings.add("Notice: Detected $calculatedUnits total units from subjects table, but COR printed total units is $totalUnitsReported. Please review subject units below.")
        }

        return CorScanResult(
            studentInfo = studentInfo,
            subjects = subjects,
            rawText = rawText,
            isSuccess = true,
            warnings = warnings
        )
    }

    private fun extractSubjects(
        rawText: String,
        curriculumCourses: List<Course>,
        warnings: MutableList<String>
    ): List<CorExtractedSubject> {
        val courseMap = curriculumCourses.associateBy { it.code.uppercase().replace(" ", "") }
        val lines = rawText.lines()
        val extractedSubjects = mutableListOf<CorExtractedSubject>()
        val seenCodes = mutableSetOf<String>()

        // Course code pattern: e.g. FIS130, FIS134, BIO101, BIO101.2, GEC101, PED011
        // Also captures potential OCR typos like F1S130
        val codeRegex = Regex("\\b([A-Z0-9]{3,4}\\s*\\d{2,3}(?:\\.\\d)?)\\b", RegexOption.IGNORE_CASE)

        for (line in lines) {
            val trimmedLine = line.trim()
            if (trimmedLine.isBlank()) continue

            // Skip document headers & footers
            if (trimmedLine.contains("MINDANAO STATE", ignoreCase = true) ||
                trimmedLine.contains("CERTIFICATE OF", ignoreCase = true) ||
                trimmedLine.contains("SUBJECT SECTION UNITS", ignoreCase = true) ||
                trimmedLine.contains("Total Subjects", ignoreCase = true) ||
                trimmedLine.contains("STUDENT'S COPY", ignoreCase = true) ||
                trimmedLine.contains("REGISTRAR", ignoreCase = true) ||
                trimmedLine.contains("Printed By", ignoreCase = true)
            ) {
                continue
            }

            val match = codeRegex.find(trimmedLine) ?: continue
            val rawCode = match.value.uppercase().replace(" ", "")
            val normalizedCode = normalizeCourseCode(rawCode)

            // Avoid duplicate rows
            if (seenCodes.contains(normalizedCode)) continue

            // Check if this looks like an enrolled course row
            val matchedCourse = courseMap[normalizedCode]
            val isKnownPrefix = KNOWN_PREFIXES.any { normalizedCode.startsWith(it) }

            if (matchedCourse == null && !isKnownPrefix) {
                // Not a recognized course pattern
                continue
            }

            seenCodes.add(normalizedCode)

            // Extract remaining tokens after the code
            val afterCode = trimmedLine.substring(match.range.last + 1).trim()
            val parsedSubject = parseSubjectLine(
                code = normalizedCode,
                remainder = afterCode,
                matchedCourse = matchedCourse
            )

            extractedSubjects.add(parsedSubject)
        }

        if (extractedSubjects.isEmpty()) {
            warnings.add("No course codes were automatically recognized. You can add subjects manually in the review screen.")
        }

        return extractedSubjects
    }

    private fun parseSubjectLine(
        code: String,
        remainder: String,
        matchedCourse: Course?
    ): CorExtractedSubject {
        // Example remainder: "FIS3 - C 3 Aquaculture 2 TH 07:00am-09:30am TBA"
        // Section: "FIS3 - C" or "FIS3-C" or "A"
        // Units: "3"
        // Description: "Aquaculture 2"
        // Schedule: "TH 07:00am-09:30am"
        // Room: "TBA"

        var section = ""
        var units = matchedCourse?.totalUnits ?: 3
        var description = matchedCourse?.title ?: ""
        var schedule = ""
        var room = "TBA"

        // Find section pattern: e.g. "FIS3 - C", "FIS3-C", "SEC-A", "A"
        val sectionRegex = Regex("([A-Z0-9]+(?:\\s*-\\s*[A-Z0-9]+)?)", RegexOption.IGNORE_CASE)
        val sectionMatch = sectionRegex.find(remainder)

        var afterSection = remainder
        if (sectionMatch != null && sectionMatch.range.first < 15) {
            section = sectionMatch.value.trim()
            afterSection = remainder.substring(sectionMatch.range.last + 1).trim()
        }

        // Find units (single digit 1-9)
        val unitsRegex = Regex("\\b([1-9](?:\\.0)?)\\b")
        val unitsMatch = unitsRegex.find(afterSection)
        var afterUnits = afterSection
        if (unitsMatch != null && unitsMatch.range.first < 8) {
            val parsedUnits = unitsMatch.groupValues[1].toDoubleOrNull()?.toInt()
            if (parsedUnits != null) {
                units = parsedUnits
            }
            afterUnits = afterSection.substring(unitsMatch.range.last + 1).trim()
        }

        // Check for room at the end (e.g. TBA, RM 101, LAB 2)
        val roomRegex = Regex("\\b(TBA|RM\\s*\\d+|LAB\\s*\\d+|AVR)\\b", RegexOption.IGNORE_CASE)
        val roomMatch = roomRegex.find(afterUnits)
        if (roomMatch != null) {
            room = roomMatch.value.uppercase().trim()
        }

        // Check for schedule: e.g. "TH 07:00am-09:30am", "M-W-F 8:00-9:00", "MWF 1-2PM"
        val schedRegex = Regex("\\b((?:M|T|W|TH|F|S|SAT|SUN|MWF|TTH)(?:\\s*[-/]?\\s*(?:M|T|W|TH|F|S))?\\s*\\d{1,2}:?\\d{0,2}\\s*(?:am|pm)?\\s*-\\s*\\d{1,2}:?\\d{0,2}\\s*(?:am|pm)?)\\b", RegexOption.IGNORE_CASE)
        val schedMatch = schedRegex.find(afterUnits)
        if (schedMatch != null) {
            schedule = schedMatch.value.trim()
            val beforeSched = afterUnits.substring(0, schedMatch.range.first).trim()
            if (description.isBlank() || description == matchedCourse?.title) {
                if (beforeSched.isNotBlank()) {
                    description = beforeSched
                }
            }
        } else {
            // Remainder without room is description or schedule
            if (description.isBlank()) {
                val cleanDesc = afterUnits.replace(Regex("\\bTBA\\b", RegexOption.IGNORE_CASE), "").trim()
                if (cleanDesc.isNotBlank()) {
                    description = cleanDesc
                }
            }
        }

        // If description is still blank, fall back to matched curriculum course title
        if (description.isBlank() && matchedCourse != null) {
            description = matchedCourse.title
        }

        return CorExtractedSubject(
            id = UUID.randomUUID().toString(),
            code = code,
            section = section.ifBlank { "Section A" },
            units = units,
            description = description.ifBlank { "Enrolled Subject" },
            schedule = schedule.ifBlank { "TBA" },
            room = room.ifBlank { "TBA" },
            isMatchedInCurriculum = matchedCourse != null,
            matchedCourseTitle = matchedCourse?.title,
            isLowConfidence = matchedCourse == null
        )
    }

    private fun normalizeCourseCode(code: String): String {
        // Fix common OCR errors: "F1S" -> "FIS", "B1O" -> "BIO"
        var normalized = code.uppercase().trim()
        if (normalized.startsWith("F1S")) {
            normalized = "FIS" + normalized.substring(3)
        } else if (normalized.startsWith("B1O")) {
            normalized = "BIO" + normalized.substring(3)
        } else if (normalized.startsWith("CHM0") && !normalized.contains("CHM029") && !normalized.contains("CHM032") && !normalized.contains("CHM045")) {
            // retain
        }
        return normalized
    }

    private fun extractRegex(text: String, pattern: String): String? {
        val regex = Regex(pattern, RegexOption.IGNORE_CASE)
        val match = regex.find(text)
        return match?.groupValues?.getOrNull(1)?.trim()
    }

    private fun extractAfterKeyword(text: String, keyword: String): String? {
        val idx = text.indexOf(keyword, ignoreCase = true)
        if (idx == -1) return null
        val after = text.substring(idx + keyword.length).trim()
        val colonIdx = if (after.startsWith(":")) 1 else 0
        val line = after.substring(colonIdx).trim().lines().firstOrNull() ?: ""
        return line.trim()
    }

    private fun cleanName(name: String): String {
        return name.replace(Regex("[:#]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun cleanDegree(deg: String): String {
        var clean = deg.replace(Regex("[:#]"), "").trim()
        if (clean.contains("Fisheries", ignoreCase = true) && !clean.contains("Bachelor", ignoreCase = true)) {
            clean = "Bachelor of Science in Fisheries"
        }
        return clean
    }
}
