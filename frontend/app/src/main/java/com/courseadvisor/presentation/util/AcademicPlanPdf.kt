package com.courseadvisor.presentation.util

import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.courseadvisor.core.model.CourseStatus
import com.courseadvisor.data.model.StoredAcademicPlan
import com.courseadvisor.presentation.viewmodel.MainUiState
import java.io.ByteArrayOutputStream
import java.text.DateFormat
import java.util.Date

/** Builds a self-contained, multi-page advising copy of one saved plan version. */
object AcademicPlanPdf {
    const val DISCLAIMER = "THIS IS A PROPOSED ACADEMIC PLAN FOR ADVISING PURPOSES ONLY. IT IS NOT AN OFFICIAL ENROLLMENT OR APPROVED ACADEMIC SCHEDULE. Final subject selection and enrollment are subject to university academic policies and approval by authorized university personnel."

    private fun isFailed(grade: String?): Boolean {
        val value = grade?.trim()?.lowercase().orEmpty()
        return value == "5" || value == "5.0" || value == "5.00" || value == "f" || value.contains("fail")
    }

    fun create(state: MainUiState, stored: StoredAcademicPlan): ByteArray {
        val plan = stored.plan
        val rows = stored.courses.distinctBy { it.courseId }.sortedWith(compareBy({ it.semesterNumber }, { it.courseId }))
        val failed = state.transcriptRecords.filter { isFailed(it.grade) }.map { it.courseId }.toSet()
        val completed = state.courses.filter { state.courseStatusMap[it.code] == CourseStatus.COMPLETED && it.code !in failed }
        val completedCodes = completed.map { it.code }.toSet()
        val planned = rows.map { it.courseId }.toSet()
        val remaining = state.courses.filter { course ->
            course.code !in completedCodes && (course.code in planned || state.courseStatusMap[course.code] != CourseStatus.COMPLETED || course.code in failed)
        }.distinctBy { it.code }

        val document = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val left = 42f
        val right = 553f
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 18f; typeface = Typeface.create("sans-serif", Typeface.BOLD); color = 0xff123b45.toInt() }
        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 12f; typeface = Typeface.create("sans-serif", Typeface.BOLD); color = 0xff123b45.toInt() }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 9.5f; color = 0xff202a30.toInt() }
        val smallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 7.5f; color = 0xff45545c.toInt() }
        var pageNumber = 0
        var page: PdfDocument.Page? = null
        var canvas: android.graphics.Canvas? = null
        var y = 0f

        fun startPage() {
            pageNumber++
            page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            canvas = page!!.canvas
            y = 46f
            canvas!!.drawColor(0xffffffff.toInt())
            canvas!!.drawText("COURSEADVISOR  ·  ACADEMIC PLAN FOR ADVISING", left, 28f, smallPaint)
            canvas!!.drawLine(left, 36f, right, 36f, smallPaint)
        }
        fun finishPage() {
            val c = canvas ?: return
            c.drawLine(left, 790f, right, 790f, smallPaint)
            c.drawText("PROPOSED PLAN · NOT OFFICIAL ENROLLMENT", left, 808f, smallPaint)
            c.drawText("Page $pageNumber", right - 38f, 808f, smallPaint)
            document.finishPage(page!!)
            page = null; canvas = null
        }
        fun ensure(height: Float) {
            if (page == null) startPage()
            if (y + height > 778f) { finishPage(); startPage() }
        }
        fun line(text: String, paint: Paint = bodyPaint, indent: Float = 0f, gap: Float = 13f) {
            val maxWidth = right - left - indent
            val words = text.split(Regex("\\s+"))
            var part = StringBuilder()
            val fragments = mutableListOf<String>()
            words.forEach { word ->
                val candidate = if (part.isEmpty()) word else "$part $word"
                if (paint.measureText(candidate) > maxWidth && part.isNotEmpty()) { fragments += part.toString(); part = StringBuilder(word) }
                else { if (part.isNotEmpty()) part.append(' '); part.append(word) }
            }
            if (part.isNotEmpty()) fragments += part.toString()
            fragments.forEach { fragment -> ensure(gap); canvas!!.drawText(fragment, left + indent, y, paint); y += gap }
        }
        fun heading(text: String) { ensure(25f); y += 5f; line(text, headingPaint, gap = 16f); canvas!!.drawLine(left, y - 3, right, y - 3, smallPaint) }
        startPage()
        line("Academic Plan & Adviser Review", titlePaint, gap = 27f)
        line("${plan.planName} · ${plan.planType} · Exported ${DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date())}", smallPaint, gap = 17f)
        heading("Student information")
        val student = state.student
        line("Student: ${student?.studentName ?: "Information not available"}    ID: ${student?.studentId ?: "Information not available"}")
        line("Degree program: ${student?.degreeProgram ?: "Information not available"}")
        val academicYears = rows.mapNotNull { it.offeringAcademicYear }.distinct()
        line("Curriculum: ${student?.curriculumVersion ?: "Information not available"}    Academic year: ${academicYears.takeIf { it.size == 1 }?.firstOrNull() ?: "Information not available"}")
        line("Current year / term: ${student?.currentYearLevel?.let { "Year $it" } ?: "Information not available"} · ${student?.currentSemester ?: "Information not available"}")
        heading("Academic progress · completed subjects")
        if (completed.isEmpty()) line("No completed subjects are recorded.") else completed.forEach { course ->
            val record = state.transcriptRecords.firstOrNull { it.courseId == course.code && !isFailed(it.grade) }
            line("${course.code} · ${course.title} · ${course.totalUnits} units · Grade: ${record?.grade ?: "Not recorded"} · Completed")
        }
        heading("Academic progress · remaining subjects")
        if (remaining.isEmpty()) line("No remaining subjects identified from the current curriculum records.") else remaining.forEach { course ->
            val planRow = rows.firstOrNull { it.courseId == course.code }
            val req = course.prerequisites
            val missing = req.filter { state.courseStatusMap[it] != CourseStatus.COMPLETED || it in failed }
            line("${course.code} · ${course.title} · ${course.totalUnits} units · Planned: ${planRow?.termTitle?.ifBlank { "Term ${planRow.semesterNumber}" } ?: "Not scheduled"}")
            line("Prerequisites: ${req.takeIf { it.isNotEmpty() }?.joinToString() ?: "None listed"}; ${if (missing.isEmpty()) "Completed / eligible based on recorded data" else "Missing: ${missing.joinToString()}"}", smallPaint, indent = 12f)
        }
        heading("Proposed semester schedule")
        if (rows.isEmpty()) line("No subjects are saved in this plan version.")
        rows.groupBy { it.semesterNumber }.toSortedMap().forEach { (term, termRows) ->
            val title = termRows.firstOrNull()?.termTitle?.ifBlank { "Term $term" } ?: "Term $term"
            val units = termRows.sumOf { it.unitsSnapshot }
            val stress = termRows.maxOfOrNull { it.termStressScore } ?: 0
            line("$title · $units total units", headingPaint)
            line("Workload: preferred ${state.preferredWorkload.name.lowercase().replace('_', ' ')}; official limit: Information not available${if (stress > 0) "; saved workload estimate $stress%" else "; workload estimate unavailable"}", smallPaint, indent = 10f)
            termRows.forEach { row ->
                val course = state.courses.firstOrNull { it.code == row.courseId }
                val prereqs = course?.prerequisites.orEmpty()
                val missing = prereqs.filter { state.courseStatusMap[it] != CourseStatus.COMPLETED || it in failed }
                val prereqText = when { prereqs.isEmpty() -> "No prerequisite"; missing.isEmpty() -> "Completed"; else -> "Missing ${missing.joinToString()}" }
                val offering = when {
                    row.offeringStatus == "SCHEDULED" || row.offeringConfirmed -> "Confirmed offering"
                    row.offeringStatus == "UNAVAILABLE" -> "Not offered (recorded)"
                    row.offeringStatus == "UNCONFIRMED" -> "Unconfirmed offering"
                    else -> "Information unavailable"
                }
                line("${row.courseId} · ${row.courseTitleSnapshot} · ${row.unitsSnapshot}u · Prerequisites: $prereqText · $offering")
            }
        }
        heading("Potential graduation delays")
        val gaps = rows.flatMap { row ->
            val c = state.courses.firstOrNull { it.code == row.courseId } ?: return@flatMap emptyList()
            c.prerequisites.filter { p -> (state.courseStatusMap[p] != CourseStatus.COMPLETED || p in failed) && rows.firstOrNull { it.courseId == p }?.semesterNumber?.let { it >= row.semesterNumber } != false }.map { "$it is incomplete before ${row.courseId}" }
        }.distinct()
        val unavailable = rows.filter { it.offeringStatus == "UNAVAILABLE" }.map { it.courseId }.distinct()
        val unconfirmed = rows.filter { !it.offeringConfirmed && it.offeringStatus != "SCHEDULED" }.map { it.courseId }.distinct()
        val delayItems = buildList {
            if (gaps.isNotEmpty()) add("Prerequisite sequencing needs review: ${gaps.joinToString()}")
            if (unavailable.isNotEmpty()) add("Recorded unavailable offering(s): ${unavailable.joinToString()}")
            if (unconfirmed.isNotEmpty()) add("Offering(s) need confirmation: ${unconfirmed.joinToString()}")
            if (failed.isNotEmpty()) add("Failed subjects may require retakes: ${failed.joinToString()}")
            if (!plan.roadmapSatisfiable) add("The saved plan was marked as not fully satisfiable.")
            if (isEmpty()) add("No specific delay factor was identified in the available records; verify subject offerings and requirements with an adviser.")
        }
        delayItems.forEach { line("• $it") }
        line("Projected graduation: ${plan.estimatedGraduationDate.ifBlank { "Information not available" }} · Projection only; not guaranteed.", headingPaint)
        heading("Adviser review · complete during advising")
        line("Adviser name: __________________________________________________________________")
        line("Review status:  □ Pending Review   □ Reviewed   □ Changes Recommended   □ Further Consultation")
        listOf("Comments and observations:", "Recommended subject adjustments:", "Suggested semester changes:", "Prerequisite concerns:", "Other academic recommendations:").forEach { label ->
            line(label, headingPaint)
            line("________________________________________________________________________________")
            line("________________________________________________________________________________")
        }
        line("Adviser signature: ________________________________________    Date reviewed: __________________")
        heading("Status and approval notice")
        line(DISCLAIMER)
        line("Adviser review, comments, or recommendations do not approve enrollment. This app does not submit plans to an adviser portal; use the exported copy for manual review.", smallPaint)

        finishPage()
        val out = ByteArrayOutputStream()
        document.writeTo(out)
        document.close()
        return out.toByteArray()
    }
}
