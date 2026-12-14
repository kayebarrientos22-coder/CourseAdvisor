package com.courseadvisor.presentation.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import com.courseadvisor.core.platform.DeviceOrientation
import com.courseadvisor.core.platform.ResponsiveClassifier
import com.courseadvisor.core.platform.ResponsiveLayoutMetrics
import com.courseadvisor.core.platform.ScreenSizeClass
import com.courseadvisor.presentation.theme.LocalSeniorMode

val LocalResponsiveMetrics = compositionLocalOf {
    ResponsiveLayoutMetrics(
        widthDp = 390,
        heightDp = 844,
        sizeClass = ScreenSizeClass.MEDIUM,
        orientation = DeviceOrientation.PORTRAIT,
        horizontalPaddingDp = 16,
        cardSpacingDp = 14,
        minTouchTargetDp = 48,
        maxContentWidthDp = 390
    )
}

@Composable
fun rememberResponsiveLayoutMetrics(): ResponsiveLayoutMetrics {
    val configuration = LocalConfiguration.current
    val isSeniorMode = LocalSeniorMode.current
    return remember(configuration.screenWidthDp, configuration.screenHeightDp, isSeniorMode) {
        ResponsiveClassifier.computeMetrics(
            widthDp = configuration.screenWidthDp,
            heightDp = configuration.screenHeightDp,
            isSeniorMode = isSeniorMode
        )
    }
}

