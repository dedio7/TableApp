package com.dedio.dailypulse.background

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.PI
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * Defines a generative atmosphere with its core color palette.
 */
enum class Atmosphere(val displayName: String, val colors: List<Color>) {
    COSMIC_FLOW("Cosmic Flow", listOf(Color(0xFF030712), Color(0xFF4285F4), Color(0xFF9B72CB), Color(0xFFD96570), Color(0xFF1AA7EC))),
    PRISMATIC_WAVE("Prismatic Wave", listOf(Color(0xFF0A0A14), Color(0xFF9C27B0), Color(0xFF3F51B5), Color(0xFF00BCD4), Color(0xFF4CAF50), Color(0xFFFFEB3B), Color(0xFFFF9800))),
    DEEP_SPACE("Deep Space", listOf(Color(0xFF020617), Color(0xFF0F172A), Color(0xFF1E1B4B), Color(0xFF1e293b))),
    MIDNIGHT_SILK("Midnight Silk", listOf(Color(0xFF0D0D0D), Color(0xFF1A1A1A), Color(0xFF262626), Color(0xFF333333))),
    VIOLET_DREAM("Violet Dream", listOf(Color(0xFF240046), Color(0xFF5A189A), Color(0xFF9D4EDD), Color(0xFFC77DFF))),
    NEON_PULSE("Neon Pulse", listOf(Color(0xFF001233), Color(0xFF2D0036), Color(0xFF00F5D4), Color(0xFF7000FF))),
    OCEAN_DEPTHS("Ocean Depths", listOf(Color(0xFF082F49), Color(0xFF075985), Color(0xFF0C4A6E), Color(0xFF38BDF8))),
    FOREST_MIST("Forest Mist", listOf(Color(0xFF0B120B), Color(0xFF1B3022), Color(0xFF4A7C59), Color(0xFF2D6A4F))),
    SOLAR_FLARE("Solar Flare", listOf(Color(0xFF2B0000), Color(0xFF5E1914), Color(0xFFD4A017), Color(0xFFFF5400))),
    GOLDEN_HOUR("Golden Hour", listOf(Color(0xFF450A0A), Color(0xFF78350F), Color(0xFF92400E), Color(0xFFB45309))),
    NORDIC_AURORA("Nordic Aurora", listOf(Color(0xFF064E3B), Color(0xFF0F172A), Color(0xFF4C1D95), Color(0xFF10b981))),
    FROZEN_TUNDRA("Frozen Tundra", listOf(Color(0xFF0A1931), Color(0xFF185ADB), Color(0xFFEFEFEF), Color(0xFF93C5FD))),
    AURORA("Aurora", listOf(
        Color(0xFF030713),
        Color(0xFF4169E1),
        Color(0xFF7753B8),
        Color(0xFFC25A83),
        Color(0xFF2488B8),
        Color(0xFF32A69A),
    ));

    companion object {
        fun fromId(id: String?): Atmosphere = when (id) {
            "GEMINI_ANIMATED" -> AURORA
            else -> entries.firstOrNull { it.name == id } ?: DEEP_SPACE
        }
    }
}

enum class AuroraMotion(val id: String, val frameDelayMillis: Long, val phaseStep: Float) {
    CALM("CALM", 66L, 0.006f),
    NORMAL("NORMAL", 42L, 0.012f),
    OFF("OFF", Long.MAX_VALUE, 0f);

    fun shouldAnimate(
        isVisible: Boolean,
        reducedAnimations: Boolean,
        redNightMode: Boolean,
        photoBackgroundActive: Boolean,
    ): Boolean = this != OFF && isVisible && !reducedAnimations && !redNightMode && !photoBackgroundActive

    companion object {
        fun fromId(id: String?): AuroraMotion = entries.firstOrNull { it.id == id } ?: NORMAL
    }
}

data class BackgroundConfig(
    val atmosphere: Atmosphere = Atmosphere.DEEP_SPACE,
    val isMusicPlaying: Boolean = false,
    val reducedAnimations: Boolean = false,
    val redNightMode: Boolean = false,
    val photoBackgroundActive: Boolean = false,
    val auroraMotion: AuroraMotion = AuroraMotion.NORMAL,
    val dimMode: Boolean = false,
)

@Composable
fun AmbientBackground(
    config: BackgroundConfig,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val auroraCanAnimate = config.auroraMotion.shouldAnimate(
        isVisible = true,
        reducedAnimations = config.reducedAnimations,
        redNightMode = config.redNightMode,
        photoBackgroundActive = config.photoBackgroundActive,
    )

    // When local photos are visible, PhotoSlideshowBackground renders behind this wrapper
    // with its own legible scrim; skip the opaque atmosphere layers so photos show through.
    if (config.photoBackgroundActive) {
        Box(modifier = modifier.fillMaxSize()) {
            content()
        }
        return
    }

    if (config.redNightMode) {
        Box(modifier = modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(Color.Black)
                drawCircle(
                    brush = Brush.radialGradient(
                        0.0f to Color(0xFF4A0000).copy(alpha = 0.22f),
                        1.0f to Color.Transparent,
                        center = Offset(size.width * 0.5f, size.height * 0.35f),
                        radius = size.maxDimension * 0.65f,
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.35f),
                    radius = size.maxDimension * 0.65f,
                )
            }
            content()
        }
        return
    }

    if (config.reducedAnimations) {
        StaticAmbientBackground(config = config, modifier = modifier, content = content)
        return
    }

    if (config.atmosphere == Atmosphere.AURORA) {
        if (auroraCanAnimate) {
            AuroraAmbientBackground(config = config, modifier = modifier, content = content)
        } else {
            StaticAmbientBackground(config = config, modifier = modifier, content = content)
        }
    } else {
        AnimatedAmbientBackground(config = config, modifier = modifier, content = content)
    }
}

@Composable
private fun StaticAmbientBackground(
    config: BackgroundConfig,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val staticPhases = remember {
        listOf(30f, 95f, 160f, 225f, 290f, 340f).map { mutableFloatStateOf(it) }
    }
    val atmosphere = config.atmosphere
    val colors = atmosphere.colors
    val baseColor = colors[0]
    val blobColors = colors.drop(1)

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            renderAtmosphereLayers(
                w = size.width,
                h = size.height,
                atmosphere = atmosphere,
                baseColor = baseColor,
                blobColors = blobColors,
                timePhases = staticPhases,
                pulse = if (config.dimMode) 0.58f else 1f,
            )
        }
        content()
    }
}

@Composable
private fun AuroraAmbientBackground(
    config: BackgroundConfig,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val phase = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(lifecycle, config.auroraMotion) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (isActive) {
                delay(config.auroraMotion.frameDelayMillis)
                phase.floatValue = (phase.floatValue + config.auroraMotion.phaseStep) % (2f * PI.toFloat())
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            renderAuroraStyle(
                w = size.width,
                h = size.height,
                timePhases = listOf(phase),
                colors = config.atmosphere.colors.drop(1),
                pulse = if (config.dimMode) 0.62f else 1f,
            )
        }
        content()
    }
}

@Composable
private fun AnimatedAmbientBackground(
    config: BackgroundConfig,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "ambientFlow")

    val pulse by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (config.isMusicPlaying) 1.12f else 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (config.isMusicPlaying) 1500 else 4000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val durations = listOf(35000, 42000, 55000, 48000, 62000, 39000)
    val timePhases = durations.mapIndexed { index, duration ->
        infiniteTransition.animateFloat(
            initialValue = 0f, targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(duration, easing = LinearEasing), RepeatMode.Restart),
            label = "t$index"
        )
    }

    val atmosphere = config.atmosphere
    val colors = atmosphere.colors
    val baseColor = colors[0]
    val blobColors = colors.drop(1)

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            renderAtmosphereLayers(
                w = size.width,
                h = size.height,
                atmosphere = atmosphere,
                baseColor = baseColor,
                blobColors = blobColors,
                timePhases = timePhases,
                pulse = pulse * if (config.dimMode) 0.58f else 1f,
            )
        }

        // Music Visualizer Overlay — infinite loops run ONLY when music is actually playing
        if (config.isMusicPlaying) {
            MusicVisualizerOverlay()
        }

        content()
    }
}

@Composable
private fun MusicVisualizerOverlay() {
    val vizTransition = rememberInfiniteTransition(label = "musicViz")
    val vizPhase1 by vizTransition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(800, easing = LinearEasing), RepeatMode.Restart),
        label = "viz1"
    )
    val vizPhase2 by vizTransition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
        label = "viz2"
    )
    val vizPhase3 by vizTransition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(650, easing = LinearEasing), RepeatMode.Restart),
        label = "viz3"
    )
    val vizPulse by vizTransition.animateFloat(
        initialValue = 0.5f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "vizPulse"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val vizColor = Color.White

        val barCount = 32
        val barWidth = (w / (barCount * 2f))
        val maxBarHeight = h * 0.25f
        val baseY = h - 4.dp.toPx()

        for (i in 0 until barCount) {
            val t1 = Math.toRadians((vizPhase1 + i * 11.25))
            val t2 = Math.toRadians((vizPhase2 + i * 7.5))
            val t3 = Math.toRadians((vizPhase3 + i * 13.5))

            val rawHeight = (
                sin(t1) * 0.5 +
                sin(t2) * 0.3 +
                sin(t3) * 0.2
            ).toFloat()
            val barHeight = maxBarHeight * ((rawHeight + 1f) / 2f * 0.8f + 0.2f) * vizPulse

            val xCenter = w * (i + 0.5f) / barCount
            val alpha = 0.12f + 0.18f * vizPulse

            drawRoundRect(
                color = vizColor.copy(alpha = alpha),
                topLeft = Offset(
                    x = xCenter - barWidth / 2f,
                    y = baseY - barHeight
                ),
                size = androidx.compose.ui.geometry.Size(
                    width = barWidth,
                    height = barHeight
                ),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(barWidth / 2f)
            )

            val topBarHeight = barHeight * 0.4f
            drawRoundRect(
                color = vizColor.copy(alpha = alpha * 0.5f),
                topLeft = Offset(
                    x = xCenter - barWidth / 2f,
                    y = 4.dp.toPx()
                ),
                size = androidx.compose.ui.geometry.Size(
                    width = barWidth,
                    height = topBarHeight
                ),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(barWidth / 2f)
            )
        }

        val ringPhaseRad = Math.toRadians(vizPhase1.toDouble()).toFloat()
        val ringRadius = (w * 0.15f) + (w * 0.05f * sin(ringPhaseRad))
        drawCircle(
            color = vizColor.copy(alpha = 0.06f * vizPulse),
            radius = ringRadius,
            center = Offset(w / 2f, h / 2f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
        )
        drawCircle(
            color = vizColor.copy(alpha = 0.03f * vizPulse),
            radius = ringRadius * 1.6f,
            center = Offset(w / 2f, h / 2f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.renderAtmosphereLayers(
    w: Float,
    h: Float,
    atmosphere: Atmosphere,
    baseColor: Color,
    blobColors: List<Color>,
    timePhases: List<State<Float>>,
    pulse: Float,
) {
    drawRect(baseColor)

    when (atmosphere) {
        Atmosphere.AURORA -> {
            renderAuroraStyle(w, h, timePhases, blobColors, pulse)
        }
        Atmosphere.NORDIC_AURORA -> {
            renderAuroraStyle(w, h, timePhases, blobColors, pulse)
        }
        Atmosphere.OCEAN_DEPTHS -> {
            renderOceanStyle(w, h, timePhases, blobColors, pulse)
        }
        else -> {
            blobColors.forEachIndexed { index, color ->
                if (index < timePhases.size) {
                    val phase = timePhases[index].value

                    val centerX = when (index % 4) {
                        0 -> 0.3f; 1 -> 0.7f; 2 -> 0.4f; else -> 0.6f
                    }
                    val centerY = when (index % 3) {
                        0 -> 0.4f; 1 -> 0.6f; else -> 0.5f
                    }
                    val orbitRadius = 0.2f + (index * 0.05f)
                    val blobRadiusScale = 0.8f + (index * 0.1f)

                    val alphaScale = if (index > 2) 0.35f else 0.5f
                    val finalColor = color.copy(alpha = alphaScale * pulse)

                    drawMovingBlob(
                        w, h,
                        phase,
                        centerX, centerY,
                        orbitRadius,
                        finalColor,
                        blobRadiusScale,
                        index
                    )
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.renderAuroraStyle(
    w: Float,
    h: Float,
    timePhases: List<State<Float>>,
    colors: List<Color>,
    pulse: Float,
) {
    val phase = timePhases.firstOrNull()?.value ?: 0f
    val driftX = sin(phase.toDouble()).toFloat() * w * 0.035f
    val driftY = sin(phase.toDouble() * 0.67).toFloat() * h * 0.025f

    drawRect(Color(0xFF030713))
    val glowRadius = size.maxDimension * 0.72f
    listOf(
        Triple(Offset(-w * 0.03f + driftX, h * 0.12f + driftY), colors.getOrElse(0) { Color(0xFF4169E1) }, 0.34f),
        Triple(Offset(w * 0.98f - driftX, h * 0.22f - driftY), colors.getOrElse(1) { Color(0xFF7753B8) }, 0.30f),
        Triple(Offset(w * 0.86f + driftX, h * 0.95f - driftY), colors.getOrElse(2) { Color(0xFFC25A83) }, 0.22f),
        Triple(Offset(w * 0.14f - driftX, h * 0.88f + driftY), colors.getOrElse(3) { Color(0xFF32A69A) }, 0.24f),
    ).forEach { (center, color, alpha) ->
        drawCircle(
            brush = Brush.radialGradient(
                0f to color.copy(alpha = alpha * pulse),
                0.42f to color.copy(alpha = alpha * 0.46f * pulse),
                1f to Color.Transparent,
                center = center,
                radius = glowRadius,
            ),
            center = center,
            radius = glowRadius,
        )
    }

    // Soft, wide ribbons stay near the upper and lower thirds to keep the clock legible.
    val ribbonColors = listOf(
        Color.Transparent,
        colors.getOrElse(0) { Color(0xFF4169E1) }.copy(alpha = 0.12f * pulse),
        colors.getOrElse(1) { Color(0xFF7753B8) }.copy(alpha = 0.16f * pulse),
        colors.getOrElse(2) { Color(0xFFC25A83) }.copy(alpha = 0.10f * pulse),
        Color.Transparent,
    )
    val ribbon = androidx.compose.ui.graphics.Path().apply {
        moveTo(-w * 0.08f, h * (0.28f + sin(phase.toDouble()).toFloat() * 0.035f))
        cubicTo(w * 0.28f, h * 0.06f, w * 0.66f, h * 0.47f, w * 1.08f, h * 0.18f)
    }
    drawPath(
        path = ribbon,
        brush = Brush.linearGradient(ribbonColors, start = Offset(0f, 0f), end = Offset(w, h * 0.42f)),
        style = androidx.compose.ui.graphics.drawscope.Stroke(
            width = h * 0.15f,
            cap = androidx.compose.ui.graphics.StrokeCap.Round,
        ),
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.renderOceanStyle(
    w: Float, h: Float, 
    timePhases: List<State<Float>>, 
    colors: List<Color>,
    pulse: Float
) {
    // Ocean depths uses slow, horizontal swaying waves
    colors.forEachIndexed { index, color ->
        val phase = timePhases[index % timePhases.size].value
        val angle = Math.toRadians(phase.toDouble())
        
        val yPos = (0.4f + (index * 0.2f) + (cos(angle * 0.3) * 0.1f)).toFloat()
        val center = Offset(w * 0.5f, h * yPos)
        
        val radius = w * 1.5f
        
        drawCircle(
            brush = Brush.radialGradient(
                0.0f to color.copy(alpha = 0.3f * pulse),
                0.8f to Color.Transparent,
                center = center,
                radius = radius
            ),
            center = center,
            radius = radius
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawMovingBlob(
    w: Float, h: Float, 
    phase: Float, 
    centerX: Float, centerY: Float, 
    orbitRadius: Float,
    color: Color,
    blobRadiusScale: Float,
    index: Int
) {
    val angle = Math.toRadians(phase.toDouble())
    
    // Create organic movement using a mix of frequencies
    val xOffset = cos(angle).toFloat()
    val yOffset = sin(angle * (0.7 + (index * 0.1))).toFloat()

    val offset = Offset(
        x = (w * centerX) + (w * orbitRadius * xOffset),
        y = (h * centerY) + (h * orbitRadius * yOffset)
    )

    drawCircle(
        brush = Brush.radialGradient(
            0.0f to color,
            1.0f to Color.Transparent,
            center = offset,
            radius = w * blobRadiusScale
        ),
        center = offset,
        radius = w * blobRadiusScale
    )
}
