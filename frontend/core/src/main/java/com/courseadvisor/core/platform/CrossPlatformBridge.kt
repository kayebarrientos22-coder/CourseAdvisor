package com.courseadvisor.core.platform

/**
 * Cross-platform abstraction layer for Android, iOS, and Web/PWA mobile environments.
 * Centralizes screen size classification, responsive layout tokens, iCalendar (RFC 5545 .ics)
 * generation for Apple Calendar (iOS) and Google Calendar (Android), and unified notification payloads.
 */
enum class MobilePlatform(val displayName: String) {
    ANDROID("Android"),
    IOS("iOS"),
    WEB_MOBILE("Mobile Web / PWA")
}

enum class ScreenSizeClass {
    COMPACT,   // < 360dp (e.g., iPhone SE, compact Android phones)
    MEDIUM,    // 360dp - 599dp (e.g., standard iPhones & Android phones)
    EXPANDED   // >= 600dp (e.g., Plus/Max in landscape, tablets, foldables)
}

enum class DeviceOrientation {
    PORTRAIT,
    LANDSCAPE
}

data class ResponsiveLayoutMetrics(
    val widthDp: Int,
    val heightDp: Int,
    val sizeClass: ScreenSizeClass,
    val orientation: DeviceOrientation,
    val horizontalPaddingDp: Int,
    val cardSpacingDp: Int,
    val minTouchTargetDp: Int,
    val maxContentWidthDp: Int
)

object ResponsiveClassifier {
    fun computeMetrics(widthDp: Int, heightDp: Int, isSeniorMode: Boolean = false): ResponsiveLayoutMetrics {
        val sizeClass = when {
            widthDp < 360 -> ScreenSizeClass.COMPACT
            widthDp < 600 -> ScreenSizeClass.MEDIUM
            else -> ScreenSizeClass.EXPANDED
        }
        val orientation = if (widthDp > heightDp) DeviceOrientation.LANDSCAPE else DeviceOrientation.PORTRAIT
        val horizontalPadding = when (sizeClass) {
            ScreenSizeClass.COMPACT -> 12
            ScreenSizeClass.MEDIUM -> if (isSeniorMode) 18 else 16
            ScreenSizeClass.EXPANDED -> 24
        }
        val cardSpacing = when (sizeClass) {
            ScreenSizeClass.COMPACT -> 10
            ScreenSizeClass.MEDIUM -> 14
            ScreenSizeClass.EXPANDED -> 16
        }
        val minTouchTarget = if (isSeniorMode) 52 else 48
        val maxContentWidth = if (sizeClass == ScreenSizeClass.EXPANDED) 720 else widthDp
        return ResponsiveLayoutMetrics(
            widthDp = widthDp,
            heightDp = heightDp,
            sizeClass = sizeClass,
            orientation = orientation,
            horizontalPaddingDp = horizontalPadding,
            cardSpacingDp = cardSpacing,
            minTouchTargetDp = minTouchTarget,
            maxContentWidthDp = maxContentWidth
        )
    }
}

data class CrossPlatformCalendarEvent(
    val uid: String,
    val title: String,
    val description: String,
    val location: String = "",
    val dayOfWeek: Int? = null, // 1 = Mon .. 7 = Sun for weekly recurring events
    val startMinuteOfDay: Int = 8 * 60,
    val durationMinutes: Int = 60,
    val dueDateIso: String? = null, // Optional YYYY-MM-DD or YYYY-MM-DD HH:MM for one-off deadlines
    val reminderMinutesBefore: Int = 60
)

/**
 * Generates RFC 5545 compliant iCalendar (.ics) content compatible with:
 * - Apple Calendar on iOS / iPadOS / macOS
 * - Google Calendar & Samsung Calendar on Android
 * - Outlook / Desktop Calendar clients
 */
object CalendarIcsExporter {
    private val rruleDayTokens = listOf("MO", "TU", "WE", "TH", "FR", "SA", "SU")

    fun generateIcsCalendar(
        studentName: String,
        degreeProgram: String,
        events: List<CrossPlatformCalendarEvent>
    ): String {
        val sb = StringBuilder()
        sb.appendLine("BEGIN:VCALENDAR")
        sb.appendLine("VERSION:2.0")
        sb.appendLine("PRODID:-//CourseAdvisor//Academic Pathway Planner (Android & iOS)//EN")
        sb.appendLine("CALSCALE:GREGORIAN")
        sb.appendLine("METHOD:PUBLISH")
        sb.appendLine("X-WR-CALNAME:CourseAdvisor - ${escapeIcs(studentName)}")
        sb.appendLine("X-WR-CALDESC:${escapeIcs(degreeProgram)} Study & Class Schedule")

        events.forEach { ev ->
            sb.appendLine("BEGIN:VEVENT")
            sb.appendLine("UID:${escapeIcs(ev.uid)}@courseadvisor.app")
            sb.appendLine("DTSTAMP:20260901T000000Z")
            val (dtStart, dtEnd, rrule) = computeEventTiming(ev)
            sb.appendLine("DTSTART:$dtStart")
            sb.appendLine("DTEND:$dtEnd")
            if (rrule != null) {
                sb.appendLine("RRULE:$rrule")
            }
            sb.appendLine("SUMMARY:${escapeIcs(ev.title)}")
            sb.appendLine("DESCRIPTION:${escapeIcs(ev.description)}")
            if (ev.location.isNotBlank()) {
                sb.appendLine("LOCATION:${escapeIcs(ev.location)}")
            }
            if (ev.reminderMinutesBefore >= 0) {
                sb.appendLine("BEGIN:VALARM")
                sb.appendLine("TRIGGER:-PT${ev.reminderMinutesBefore.coerceAtLeast(5)}M")
                sb.appendLine("ACTION:DISPLAY")
                sb.appendLine("DESCRIPTION:${escapeIcs(ev.title)}")
                sb.appendLine("END:VALARM")
            }
            sb.appendLine("END:VEVENT")
        }

        sb.appendLine("END:VCALENDAR")
        return sb.toString()
    }

    private fun computeEventTiming(ev: CrossPlatformCalendarEvent): Triple<String, String, String?> {
        val due = ev.dueDateIso?.trim().orEmpty()
        val dateRegex = Regex("^(\\d{4})-(\\d{2})-(\\d{2})(?:\\s+(\\d{1,2}):(\\d{2}))?$")
        val match = dateRegex.find(due)
        if (match != null) {
            val y = match.groupValues[1]
            val m = match.groupValues[2]
            val d = match.groupValues[3]
            val hh = match.groupValues[4].ifBlank { "09" }.padStart(2, '0')
            val mm = match.groupValues[5].ifBlank { "00" }.padStart(2, '0')
            val startHour = hh.toIntOrNull() ?: 9
            val endHour = (startHour + 1).coerceAtMost(23).toString().padStart(2, '0')
            return Triple("${y}${m}${d}T${hh}${mm}00", "${y}${m}${d}T${endHour}${mm}00", null)
        }

        val dayIdx = ((ev.dayOfWeek ?: 1) - 1).coerceIn(0, 6)
        // Reference Monday: 2026-09-07 .. Sunday: 2026-09-13
        val dayOfMonth = (7 + dayIdx).toString().padStart(2, '0')
        val startH = ((ev.startMinuteOfDay / 60) % 24).toString().padStart(2, '0')
        val startM = (ev.startMinuteOfDay % 60).toString().padStart(2, '0')
        val endTotal = (ev.startMinuteOfDay + ev.durationMinutes).coerceAtMost(23 * 60 + 59)
        val endH = ((endTotal / 60) % 24).toString().padStart(2, '0')
        val endM = (endTotal % 60).toString().padStart(2, '0')
        val byDay = rruleDayTokens[dayIdx]
        return Triple(
            "202609${dayOfMonth}T${startH}${startM}00",
            "202609${dayOfMonth}T${endH}${endM}00",
            "FREQ=WEEKLY;BYDAY=$byDay;COUNT=18"
        )
    }

    private fun escapeIcs(text: String): String =
        text.replace("\\", "\\\\")
            .replace(";", "\\;")
            .replace(",", "\\,")
            .replace("\n", "\\n")
}

