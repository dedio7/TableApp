package com.dedio.dailypulse.news

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dedio.dailypulse.network.CachePolicy
import com.dedio.dailypulse.settings.AppSettings
import com.dedio.dailypulse.ui.i18n.LocalStrings
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.isActive
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

@Composable
fun NewsTicker(
    modifier: Modifier = Modifier,
    textColor: Color = Color.White,
    refreshTrigger: Int = 0,
    refreshIntervalMs: Long = 30L * 60L * 1000L,
    enabledSources: Set<String> = emptySet(),
    language: String = "IT",
    powerSaver: Boolean = false,
    redNightMode: Boolean = false,
    tickerSpeed: TickerSpeed = TickerSpeed.NORMAL,
) {
    val context = LocalContext.current
    val appSettings = remember { AppSettings(context) }

    val accentColor = Color(0xFF4FC3F7)
    val separatorColor = Color(0xAAFFFFFF)
    val backgroundColor = Color(0xFF000000)
    val refreshBtnBg = Color(0xFF1A2240)
    val strings = LocalStrings.current

    var newsItems by remember { mutableStateOf<List<NewsItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var hasError by remember { mutableStateOf(false) }
    var isOffline by remember { mutableStateOf(false) }
    var lastUpdatedAt by remember { mutableLongStateOf(0L) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var failureCount by remember { mutableIntStateOf(0) }
    var fetchKey by remember { mutableIntStateOf(0) }
    var readerOpen by remember { mutableStateOf(false) }

    val repository = remember { NewsRepository() }

    LaunchedEffect(refreshTrigger) {
        if (refreshTrigger > 0) {
            failureCount = 0
            fetchKey++
        }
    }

    // Seed from persistent cache immediately so cold-start offline displays honest cached age
    LaunchedEffect(Unit) {
        val cachedJson = appSettings.lastNewsJson.firstOrNull()
        val cachedTs = appSettings.lastNewsUpdatedAt.firstOrNull() ?: 0L
        val decoded = NewsCacheCodec.decode(cachedJson)
        if (decoded.isNotEmpty()) {
            newsItems = decoded
            lastUpdatedAt = cachedTs
            nowMs = System.currentTimeMillis()
            isOffline = true
        }
    }

    LaunchedEffect(lastUpdatedAt) {
        while (lastUpdatedAt > 0L) {
            nowMs = System.currentTimeMillis()
            delay(1.minutes)
        }
    }

    LaunchedEffect(fetchKey, enabledSources, language, powerSaver) {
        isLoading = true
        var success: Boolean
        try {
            val filteredSources = if (enabledSources.isEmpty()) {
                DEFAULT_RSS_SOURCES.filter { it.language == language }
            } else {
                DEFAULT_RSS_SOURCES.filter { it.name in enabledSources }
                    .ifEmpty { DEFAULT_RSS_SOURCES.filter { it.language == language } }
            }
            val items = repository.fetchNews(filteredSources)
            if (items.isNotEmpty()) {
                val now = System.currentTimeMillis()
                newsItems = items
                lastUpdatedAt = now
                nowMs = now
                hasError = false
                isOffline = false
                failureCount = 0
                success = true
                appSettings.setNewsCache(NewsCacheCodec.encode(items), now)
            } else {
                failureCount++
                isOffline = true
                hasError = newsItems.isEmpty()
                success = false
            }
        } catch (_: Exception) {
            failureCount++
            isOffline = true
            hasError = newsItems.isEmpty()
            success = false
        }
        isLoading = false

        if (isActive) {
            val effectiveRefreshMs = if (powerSaver) refreshIntervalMs * 2L else refreshIntervalMs
            val wait = if (success) effectiveRefreshMs else CachePolicy.computeBackoffDelayMs(failureCount)
            delay(wait.milliseconds)
            fetchKey++
        }
    }

    val statusBadgeText = remember(isOffline, lastUpdatedAt, nowMs, language, newsItems.isEmpty()) {
        when {
            newsItems.isEmpty() -> ""
            isOffline && lastUpdatedAt > 0L -> strings.cachedAgeLabel.format(CachePolicy.formatCacheAge(lastUpdatedAt, nowMs, language))
            isOffline -> "OFFLINE"
            lastUpdatedAt > 0L -> CachePolicy.formatUpdateTimestamp(lastUpdatedAt, nowMs, language)
            else -> ""
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .background(backgroundColor)
            .clickable(enabled = newsItems.isNotEmpty()) { readerOpen = true },
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .padding(start = 10.dp, end = 56.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (statusBadgeText.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (isOffline) Color(0xFFFFB74D).copy(alpha = 0.18f)
                            else Color.White.copy(alpha = 0.08f)
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = statusBadgeText,
                        color = if (isOffline) Color(0xFFFFB74D) else textColor.copy(alpha = 0.7f),
                        fontSize = 11.sp,
                        fontWeight = if (isOffline) FontWeight.Bold else FontWeight.Medium,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .clipToBounds(),
                contentAlignment = Alignment.CenterStart,
            ) {
                when {
                    isLoading && newsItems.isEmpty() -> {
                        Text(
                            text = "...",
                            color = textColor.copy(alpha = 0.7f),
                            fontSize = 18.sp,
                        )
                    }

                    hasError && newsItems.isEmpty() -> {
                        val msg = if (enabledSources.isEmpty()) {
                            strings.offlineNoCacheNews
                        } else {
                            strings.offlineNoCacheNews
                        }
                        Text(
                            text = msg,
                            color = Color(0xFFFFB74D).copy(alpha = 0.85f),
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    powerSaver || redNightMode -> {
                        CalmPagedHeadline(
                            newsItems = newsItems,
                            accentColor = accentColor,
                            textColor = textColor,
                        )
                    }

                    else -> {
                        ScrollingNewsCanvas(
                            newsItems = newsItems,
                            accentColor = accentColor,
                            textColor = textColor,
                            separatorColor = separatorColor,
                            tickerSpeed = tickerSpeed,
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 8.dp)
                .size(40.dp)
                .clip(CircleShape)
                .background(refreshBtnBg)
                .clickable {
                    failureCount = 0
                    fetchKey++
                },
            contentAlignment = Alignment.Center
        ) {
            if (isLoading) {
                SpinningRefreshGlyph(accentColor = accentColor)
            } else {
                Text(
                    text = "↻",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }

    NewsReaderPanel(
        visible = readerOpen,
        newsItems = newsItems,
        lastUpdatedAt = lastUpdatedAt,
        isOffline = isOffline,
        language = language,
        onDismiss = { readerOpen = false }
    )
}

@Composable
private fun CalmPagedHeadline(
    newsItems: List<NewsItem>,
    accentColor: Color,
    textColor: Color,
) {
    var index by remember(newsItems) { mutableIntStateOf(0) }
    LaunchedEffect(newsItems) {
        if (newsItems.size > 1) {
            while (true) {
                delay(8000L)
                index = (index + 1) % newsItems.size
            }
        }
    }
    val item = newsItems.getOrNull(index) ?: return
    Crossfade(targetState = item, label = "calmNews") { current ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = current.source,
                color = accentColor,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = " | ",
                color = textColor.copy(alpha = 0.5f),
                fontSize = 16.sp,
            )
            Text(
                text = current.title,
                color = textColor,
                fontSize = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ScrollingNewsCanvas(
    newsItems: List<NewsItem>,
    accentColor: Color,
    textColor: Color,
    separatorColor: Color,
    tickerSpeed: TickerSpeed = TickerSpeed.NORMAL,
) {
    val tickerText: AnnotatedString = remember(newsItems, textColor) {
        if (newsItems.isEmpty()) AnnotatedString("") else buildTickerText(newsItems, accentColor, textColor, separatorColor)
    }

    val textStyle = TextStyle(fontSize = 20.sp, letterSpacing = 0.5.sp)
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current

    val textLayoutResult = remember(tickerText, textStyle) {
        if (tickerText.text.isNotEmpty()) textMeasurer.measure(tickerText, textStyle) else null
    }

    val textWidthPx = textLayoutResult?.size?.width?.toFloat() ?: 0f
    val gapPx = with(density) { 120.dp.toPx() }
    val cycleDistance = remember(textWidthPx, gapPx) {
        if (textWidthPx > 0f) textWidthPx + gapPx else 2000f
    }
    val durationMs = remember(cycleDistance, tickerSpeed) {
        tickerSpeed.durationMs(cycleDistance)
    }

    // Re-key the transition so speed changes restart the current cycle immediately.
    val offsetX: State<Float> = key(durationMs) {
        rememberInfiniteTransition(label = "newsTicker-$durationMs").animateFloat(
            initialValue = 0f,
            targetValue = -1f,
            animationSpec = infiniteRepeatable(animation = tween(durationMillis = durationMs, easing = LinearEasing), repeatMode = RepeatMode.Restart),
            label = "tickerScroll"
        )
    }

    if (textLayoutResult != null) {
        Canvas(modifier = Modifier.fillMaxWidth().height(50.dp)) {
            val canvasWidth = size.width
            val yCenter = size.height / 2f
            val textHeight = textLayoutResult.size.height.toFloat()
            val scrollX = canvasWidth + offsetX.value * cycleDistance
            drawText(textLayoutResult = textLayoutResult, topLeft = Offset(scrollX, yCenter - textHeight / 2f))
            val secondX = scrollX + cycleDistance
            if (secondX < canvasWidth + textWidthPx) {
                drawText(textLayoutResult = textLayoutResult, topLeft = Offset(secondX, yCenter - textHeight / 2f))
            }
        }
    }
}

@Composable
private fun SpinningRefreshGlyph(accentColor: Color) {
    val infiniteTransition = rememberInfiniteTransition(label = "refreshSpin")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(animation = tween(durationMillis = 1200, easing = LinearEasing), repeatMode = RepeatMode.Restart),
        label = "spin"
    )
    Text(
        text = "↻",
        color = accentColor,
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.rotate(spinAngle),
    )
}

private fun buildTickerText(items: List<NewsItem>, accentColor: Color, textColor: Color, separatorColor: Color): AnnotatedString {
    return buildAnnotatedString {
        items.forEachIndexed { index, item ->
            withStyle(SpanStyle(color = accentColor, fontWeight = FontWeight.Bold, fontSize = 20.sp)) { append(item.source) }
            withStyle(SpanStyle(color = separatorColor, fontSize = 20.sp)) { append(" | ") }
            withStyle(SpanStyle(color = textColor, fontSize = 20.sp)) { append(item.title) }
            if (index < items.size - 1) {
                withStyle(SpanStyle(color = separatorColor, fontSize = 20.sp)) { append("  •  ") }
            }
        }
    }
}
