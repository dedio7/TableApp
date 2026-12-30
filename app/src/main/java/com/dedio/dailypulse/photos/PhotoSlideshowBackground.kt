package com.dedio.dailypulse.photos

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.core.net.toUri
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

/**
 * Full-screen local photo slideshow background with safe ContentScale.Crop,
 * legible dark scrim overlay, optional gentle Ken Burns motion (disabled in Power Saver / Red Night),
 * and automatic failure reporting for revoked/deleted URIs.
 */
@Composable
fun PhotoSlideshowBackground(
    uris: List<String>,
    intervalSeconds: Int,
    kenBurnsEnabled: Boolean,
    onUriFailed: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (uris.isEmpty()) return

    val context = LocalContext.current
    val safeInterval = PhotoSlideshowLogic.clampIntervalSeconds(intervalSeconds)
    var currentIndex by remember(uris) { mutableIntStateOf(0) }

    LaunchedEffect(uris, safeInterval) {
        if (uris.size > 1) {
            while (true) {
                delay(safeInterval.seconds)
                currentIndex = (currentIndex + 1) % uris.size
            }
        }
    }

    val currentUri = uris[currentIndex.coerceIn(0, uris.lastIndex)]
    val scaleAnim = remember(currentUri, kenBurnsEnabled) { Animatable(1.0f) }
    val panAnim = remember(currentUri, kenBurnsEnabled) { Animatable(0f) }

    LaunchedEffect(currentUri, kenBurnsEnabled, safeInterval) {
        if (kenBurnsEnabled) {
            scaleAnim.snapTo(1.0f)
            panAnim.snapTo(-8f)
            scaleAnim.animateTo(
                targetValue = 1.07f,
                animationSpec = tween(durationMillis = safeInterval * 1000, easing = LinearEasing),
            )
        } else {
            scaleAnim.snapTo(1.0f)
            panAnim.snapTo(0f)
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize().background(Color.Black)) {
        // Target-size sampling keeps old devices from decoding full-resolution originals.
        val density = LocalDensity.current
        val targetWidth = with(density) { maxWidth.toPx().toInt().coerceAtLeast(1) }
        val targetHeight = with(density) { maxHeight.toPx().toInt().coerceAtLeast(1) }

        Crossfade(
            targetState = currentUri,
            animationSpec = tween(durationMillis = 900),
            label = "photoSlideshowCrossfade",
        ) { uriString ->
            val request = remember(uriString, targetWidth, targetHeight) {
                ImageRequest.Builder(context)
                    .data(uriString.toUri())
                    .size(targetWidth, targetHeight)
                    .crossfade(false)
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onError = { onUriFailed(uriString) },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        if (kenBurnsEnabled) {
                            scaleX = scaleAnim.value
                            scaleY = scaleAnim.value
                            translationX = panAnim.value
                        }
                    },
            )
        }

        // Scrim keeps clock and dashboard widgets readable from a distance over any photo
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f)),
        )
    }
}
