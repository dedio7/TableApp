package com.dedio.dailypulse.clock

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import com.dedio.dailypulse.clock.enhanced.BinaryClockTheme
import com.dedio.dailypulse.clock.enhanced.ClockConfig
import com.dedio.dailypulse.clock.enhanced.ClockMode
import com.dedio.dailypulse.clock.enhanced.EnhancedBinaryClock

data class ClockViewportSize(val width: Float, val height: Float)

fun clockViewportSize(maxWidth: Float, maxHeight: Float, aspectRatio: Float = 1.72f): ClockViewportSize {
    val safeRatio = aspectRatio.coerceAtLeast(0.5f)
    val safeWidth = maxWidth.takeIf(Float::isFinite)?.coerceAtLeast(0f) ?: 0f
    val safeHeight = maxHeight.takeIf(Float::isFinite)?.coerceAtLeast(0f) ?: 0f
    val width = minOf(safeWidth, safeHeight * safeRatio)
    return ClockViewportSize(width = width, height = width / safeRatio)
}

/**
 * Every face is drawn inside the same responsive viewport. Styles can use different
 * geometry, while the available visual footprint remains fixed across style changes.
 */
@Composable
fun ClockDisplay(
    clockType: ClockType,
    modifier: Modifier = Modifier,
    textColor: Color = Color.White,
    showSeconds: Boolean = true,
    isNeon: Boolean = false,
    binaryMode: String = "BINARY",
    binaryTheme: String = "DEFAULT",
    language: String = "IT",
    isFullScreen: Boolean = false,
    reducedMotion: Boolean = false,
) {
    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        val viewport = clockViewportSize(maxWidth.value, maxHeight.value)
        Box(
            modifier = Modifier.size(width = viewport.width.dpValue(), height = viewport.height.dpValue()),
            contentAlignment = Alignment.Center,
        ) {
            val faceModifier = Modifier.fillMaxSize()
            when (clockType) {
                ClockType.PULSE -> DigitalClock(
                    modifier = faceModifier, textColor = textColor, showSeconds = showSeconds,
                    isPulse = true, isNeon = isNeon, reducedMotion = reducedMotion, isFullScreen = isFullScreen,
                )
                ClockType.FLIP -> FlipClock(modifier = faceModifier, textColor = textColor, isNeon = isNeon, isFullScreen = isFullScreen)
                ClockType.DIGITAL -> DigitalClock(
                    modifier = faceModifier, textColor = textColor, showSeconds = showSeconds,
                    isNeon = isNeon, reducedMotion = reducedMotion, isFullScreen = isFullScreen,
                )
                ClockType.ANALOG -> AnalogClock(modifier = faceModifier, textColor = textColor, showSeconds = showSeconds, isNeon = isNeon, isFullScreen = isFullScreen)
                ClockType.NIXIE -> NixieClock(modifier = faceModifier, textColor = textColor, showSeconds = showSeconds, isNeon = isNeon, isFullScreen = isFullScreen)
                ClockType.PIXEL -> PixelClock(modifier = faceModifier, textColor = textColor, showSeconds = showSeconds, isNeon = isNeon, isFullScreen = isFullScreen)
                ClockType.BINARY -> {
                    val mode = if (binaryMode == "BCD") ClockMode.BCD else ClockMode.BINARY
                    val theme = if (binaryTheme == "ACCENT" || isNeon) {
                        BinaryClockTheme(
                            litColor = textColor,
                            accentColor = textColor,
                            glowAlpha = if (isNeon) 0.22f else 0.12f,
                        )
                    } else BinaryClockTheme(litColor = textColor, accentColor = textColor)
                    EnhancedBinaryClock(
                        modifier = faceModifier,
                        config = ClockConfig(mode = mode, showSeconds = showSeconds, theme = theme),
                        isFullScreen = isFullScreen,
                    )
                }
                ClockType.WORD_CLOCK -> WordClock(
                    modifier = faceModifier, textColor = textColor, language = language,
                    isNeon = isNeon, isFullScreen = isFullScreen,
                )
            }
        }
    }
}

private fun Float.dpValue(): Dp = Dp(this)
