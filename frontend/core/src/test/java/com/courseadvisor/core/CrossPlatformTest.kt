package com.courseadvisor.core

import com.courseadvisor.core.platform.CalendarIcsExporter
import com.courseadvisor.core.platform.CrossPlatformCalendarEvent
import com.courseadvisor.core.platform.DeviceOrientation
import com.courseadvisor.core.platform.ResponsiveClassifier
import com.courseadvisor.core.platform.ScreenSizeClass
import com.courseadvisor.core.planner.RoadblockSeverity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CrossPlatformTest {

    @Test
    fun responsiveClassifier_adaptsAcrossCompactMediumAndExpandedScreens() {
        val compact = ResponsiveClassifier.computeMetrics(widthDp = 320, heightDp = 568, isSeniorMode = false)
        assertEquals(ScreenSizeClass.COMPACT, compact.sizeClass)
        assertEquals(DeviceOrientation.PORTRAIT, compact.orientation)
        assertEquals(48, compact.minTouchTargetDp)

        val medium = ResponsiveClassifier.computeMetrics(widthDp = 390, heightDp = 844, isSeniorMode = true)
        assertEquals(ScreenSizeClass.MEDIUM, medium.sizeClass)
        assertEquals(DeviceOrientation.PORTRAIT, medium.orientation)
        assertEquals(52, medium.minTouchTargetDp)

        val expandedLandscape = ResponsiveClassifier.computeMetrics(widthDp = 844, heightDp = 390, isSeniorMode = false)
        assertEquals(ScreenSizeClass.EXPANDED, expandedLandscape.sizeClass)
        assertEquals(DeviceOrientation.LANDSCAPE, expandedLandscape.orientation)
        assertEquals(720, expandedLandscape.maxContentWidthDp)
    }

    @Test
    fun calendarIcsExporter_generatesValidAppleAndGoogleCalendarIcs() {
        val events = listOf(
            CrossPlatformCalendarEvent(
                uid = "sess-1",
                title = "BIO101: Review Botany (lec)",
                description = "Weekly study session",
                dayOfWeek = 1,
                startMinuteOfDay = 18 * 60,
                durationMinutes = 60,
                reminderMinutesBefore = 30
            ),
            CrossPlatformCalendarEvent(
                uid = "deadline-1",
                title = "Exam: Midterm Exam (CHM029)",
                description = "Bring scientific calculator",
                dueDateIso = "2026-11-20 09:00",
                reminderMinutesBefore = 1440
            )
        )
        val ics = CalendarIcsExporter.generateIcsCalendar(
            studentName = "Fisheries Scholar",
            degreeProgram = "BS Fisheries",
            events = events
        )
        assertTrue(ics.contains("BEGIN:VCALENDAR"))
        assertTrue(ics.contains("RRULE:FREQ=WEEKLY;BYDAY=MO;COUNT=18"))
        assertTrue(ics.contains("DTSTART:20261120T090000"))
        assertTrue(ics.contains("TRIGGER:-PT30M"))
        assertTrue(ics.contains("END:VCALENDAR"))
    }

    @Test
    fun roadblockSeverity_labelsMatchRedYellowGreenSpec() {
        assertEquals("High Risk", RoadblockSeverity.HIGH.label)
        assertEquals("Moderate", RoadblockSeverity.MODERATE.label)
        assertEquals("Low Concern", RoadblockSeverity.INFORMATIONAL.label)
    }
}

