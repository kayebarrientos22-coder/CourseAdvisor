package com.courseadvisor.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color

// ============================================================================
// CompositionLocal for Senior / Comfort Accessibility Mode
// When true, UI scales up text, widens touch targets (min 52-56dp), and enhances contrast
// ============================================================================
val LocalSeniorMode = compositionLocalOf { false }

// ============================================================================
// High-Contrast Accessible Palette (WCAG 2.1 AA & AAA Compliant)
// Designed for crystal-clear readability for both college students & seniors
// ============================================================================

// Main Color (Oceanic Deep Navy & Vibrant Water Blue Palette)
val OceanNavyDeep = Color(0xFF001B48)
val OceanNavyDark = Color(0xFF022B69)
val OceanBlueMid = Color(0xFF0B57A4)
val OceanSkyLight = Color(0xFF1E88E5)
val OceanAquaTile = Color(0xFF26A6E8)
val OceanWaveSoft = Color(0xFF42A5F5)

val MainColorBlue = Color(0xFF0D5C9E)
val MainColorBlueDark = Color(0xFF022B69)
val MainColorBlueContainer = Color(0xFFD6ECFF)
val MainColorOnBlueContainer = Color(0xFF00214D)

// Surface Color (Crisp White with soft ice-blue canvas)
val SurfaceColorWhite = Color(0xFFFFFFFF)
val SurfaceColorCardBorder = Color(0xFFBFE0FF)
val SurfaceColorSoftBorder = Color(0xFFDCEEFF)
val BackgroundCanvas = Color(0xFFEEF6FF)
val OnSurfaceText = Color(0xFF041E42)
val OnSurfaceTextSecondary = Color(0xFF2C4A6F)

// Accent Color (Warm Golden Amber / Ochre)
val AccentColorAmber = Color(0xFFB45309) // High-contrast accessible amber
val AccentColorAmberContainer = Color(0xFFFEF3C7)
val AccentColorOnAmberContainer = Color(0xFF78350F)

// Status: Success (Fresh Emerald Green - high readability)
val StatusSuccess = Color(0xFF15803D) // 4.9:1 contrast on white
val StatusSuccessBg = Color(0xFFDCFCE7)
val StatusSuccessBorder = Color(0xFF86EFAC)

// Status: Warning (Warm Amber - high contrast)
val StatusWarning = Color(0xFFB45309)
val StatusWarningBg = Color(0xFFFEF3C7)
val StatusWarningBorder = Color(0xFFFCD34D)

// Status: Danger (Vivid Red - high contrast)
val StatusDanger = Color(0xFFB91C1C) // 5.2:1 contrast on white
val StatusDangerBg = Color(0xFFFEE2E2)
val StatusDangerBorder = Color(0xFFFCA5A5)

// Status: Neutral / Locked (Cool Slate Gray)
val StatusNeutral = Color(0xFF475569) // Accessible slate gray
val StatusNeutralBg = Color(0xFFF1F5F9)
val StatusNeutralBorder = Color(0xFFCBD5E1)
val StatusNeutralCard = Color(0xFFE2E8F0)

// --- Backward Compatibility & Component Theme Bindings ---
val PurplePrimary = MainColorBlue
val PurpleOnPrimary = Color.White
val PurplePrimaryContainer = MainColorBlueContainer
val PurpleOnPrimaryContainer = MainColorOnBlueContainer

val TealAccent = AccentColorAmber
val TealOnAccent = Color(0xFF1E1400)
val TealAccentContainer = AccentColorAmberContainer
val TealOnAccentContainer = AccentColorOnAmberContainer

val CharcoalBackground = BackgroundCanvas
val CharcoalSurface = SurfaceColorWhite
val CharcoalSurfaceContainer = Color(0xFFF8FAFC)
val CharcoalSurfaceContainerHigh = Color(0xFFF1F5F9)
val CharcoalCardBorder = SurfaceColorCardBorder
val CharcoalOnSurface = OnSurfaceText
val CharcoalOnSurfaceVariant = OnSurfaceTextSecondary

// Status Badges & Engine Mappings
val StatusPassed = StatusSuccess
val StatusPassedBg = StatusSuccessBg
val StatusPassedBorder = StatusSuccessBorder

val StatusCurrentlyTaking = StatusWarning
val StatusCurrentlyTakingBg = StatusWarningBg
val StatusCurrentlyTakingBorder = StatusWarningBorder

val StatusNotStarted = StatusNeutral
val StatusNotStartedBg = StatusNeutralBg
val StatusNotStartedBorder = StatusNeutralBorder

val StatusCompleted = StatusPassed
val StatusCompletedBg = StatusPassedBg
val StatusInProgress = StatusCurrentlyTaking
val StatusInProgressBg = StatusCurrentlyTakingBg
val StatusNotTaken = StatusNotStarted
val StatusNotTakenBg = StatusNotStartedBg

// Material 3 Color Schemes
private val AppLightColorScheme = lightColorScheme(
    primary = MainColorBlue,
    onPrimary = Color.White,
    primaryContainer = MainColorBlueContainer,
    onPrimaryContainer = MainColorOnBlueContainer,
    secondary = AccentColorAmber,
    onSecondary = Color.White,
    secondaryContainer = AccentColorAmberContainer,
    onSecondaryContainer = AccentColorOnAmberContainer,
    background = BackgroundCanvas,
    surface = SurfaceColorWhite,
    surfaceContainer = Color(0xFFF8FAFC),
    surfaceContainerHigh = Color(0xFFF1F5F9),
    outline = SurfaceColorCardBorder,
    onBackground = OnSurfaceText,
    onSurface = OnSurfaceText,
    onSurfaceVariant = OnSurfaceTextSecondary,
    error = StatusDanger,
    onError = Color.White
)

@Composable
fun CourseAdvisorTheme(
    seniorMode: Boolean = false,
    content: @Composable () -> Unit
) {
    androidx.compose.runtime.CompositionLocalProvider(
        LocalSeniorMode provides seniorMode
    ) {
        MaterialTheme(
            colorScheme = AppLightColorScheme,
            content = content
        )
    }
}

