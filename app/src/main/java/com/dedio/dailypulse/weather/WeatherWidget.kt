package com.dedio.dailypulse.weather

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dedio.dailypulse.network.CachePolicy
import com.dedio.dailypulse.settings.DisplayDensity
import com.dedio.dailypulse.ui.i18n.LocalStrings
import com.dedio.dailypulse.ui.i18n.Strings
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

/**
 * A compact, elegant weather widget that displays current weather conditions.
 * Persists cached weather with an honest last-updated timestamp and uses
 * exponential backoff when offline or failing.
 */
@Composable
fun WeatherWidget(
    modifier: Modifier = Modifier,
    textColor: Color = Color.White,
    latitude: Double = 41.9028,
    longitude: Double = 12.4964,
    cityName: String = "Roma",
    language: String = "IT",
    powerSaver: Boolean = false,
    density: DisplayDensity = DisplayDensity.COMFORTABLE,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val appSettings = remember { com.dedio.dailypulse.settings.AppSettings(context) }
    val repository = remember { WeatherRepository() }
    val strings = LocalStrings.current

    val cityKey = remember(latitude, longitude, cityName) {
        "${"%.2f".format(latitude)}_${"%.2f".format(longitude)}_$cityName"
    }

    var weatherData by remember { mutableStateOf<WeatherData?>(null) }
    var isLoading by remember { mutableStateOf(value = true) }
    var isOffline by remember { mutableStateOf(value = false) }
    var hasError by remember { mutableStateOf(value = false) }
    var lastUpdatedAt by remember { mutableLongStateOf(0L) }
    var failureCount by remember { mutableStateOf(0) }
    var refreshTrigger by remember { mutableLongStateOf(0L) }
    var detailsOpen by remember { mutableStateOf(value = false) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val coroutineScope = rememberCoroutineScope()

    // Keep relative cache-age labels accurate without polling
    LaunchedEffect(isOffline, lastUpdatedAt) {
        while (lastUpdatedAt > 0L) {
            nowMs = System.currentTimeMillis()
            delay(1.minutes)
        }
    }

    // Re-fetch when coordinates OR language changes
    LaunchedEffect(cityKey, language) {
        failureCount = 0
        refreshTrigger = System.currentTimeMillis()
    }

    // Auto-refresh logic with honest cache + exponential backoff
    LaunchedEffect(refreshTrigger, powerSaver) {
        isLoading = true
        hasError = false

        val (result, rawJson) = repository.fetchWeather(latitude, longitude, language)
        if (result != null) {
            val now = System.currentTimeMillis()
            weatherData = result
            hasError = false
            isOffline = false
            failureCount = 0
            lastUpdatedAt = now
            nowMs = now
            rawJson?.let { appSettings.setWeatherCache(it, now, cityKey) }
        } else {
            failureCount += 1
            val cachedJson = appSettings.lastWeatherJson.firstOrNull()
            val cachedCityKey = appSettings.lastWeatherCityKey.firstOrNull()
            val cachedTs = appSettings.lastWeatherUpdatedAt.firstOrNull() ?: 0L
            val cityMatches = cachedCityKey == null || cachedCityKey == cityKey
            val parsedCache = if (cachedJson != null && cityMatches) {
                repository.parseCachedWeather(cachedJson, language)
            } else null

            if (parsedCache != null) {
                weatherData = parsedCache
                lastUpdatedAt = cachedTs
                nowMs = System.currentTimeMillis()
                isOffline = true
                hasError = false
            } else {
                weatherData = null
                isOffline = true
                hasError = true
            }
        }
        isLoading = false

        val nextDelayMs = if (!isOffline) {
            if (powerSaver) 60.minutes.inWholeMilliseconds else 30.minutes.inWholeMilliseconds
        } else {
            CachePolicy.computeBackoffDelayMs(failureCount)
        }
        delay(nextDelayMs.milliseconds)
        refreshTrigger = System.currentTimeMillis()
    }

    val cardBackground = Color.Black.copy(alpha = 0.35f)
    val secondaryTextColor = textColor.copy(alpha = 0.7f)
    val densityScale = density.scaleFactor

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(cardBackground)
            .clickable(enabled = weatherData != null) { detailsOpen = true }
            .padding(if (density == DisplayDensity.LARGE) 16.dp else 12.dp),
    ) {
        when {
            (isLoading && weatherData == null) -> WeatherShimmer(textColor = textColor)
            hasError -> {
                WeatherError(
                    textColor = textColor,
                    strings = strings,
                    onRetry = {
                        coroutineScope.launch {
                            failureCount = 0
                            refreshTrigger = System.currentTimeMillis()
                        }
                    },
                )
            }
            (weatherData != null) -> {
                Box {
                    Column {
                        WeatherContent(
                            data = weatherData!!,
                            cityName = cityName,
                            textColor = textColor,
                            secondaryTextColor = secondaryTextColor,
                            scale = densityScale,
                        )

                        // --- Hourly Graphic Section ---
                        if (weatherData!!.hourly.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            TemperatureChart(
                                hourlyData = weatherData!!.hourly,
                                textColor = textColor,
                                lineColor = textColor.copy(alpha = 0.8f)
                            )
                        }

                        // --- Honest Freshness / Offline Timestamp Footer ---
                        Spacer(modifier = Modifier.height(6.dp))
                        val statusText = if (isOffline) {
                            val age = CachePolicy.formatCacheAge(lastUpdatedAt, nowMs, language)
                            strings.cachedAgeLabel.format(age)
                        } else if (lastUpdatedAt > 0L) {
                            val ts = CachePolicy.formatUpdateTimestamp(lastUpdatedAt, nowMs, language)
                            strings.updatedAtLabel.format(ts)
                        } else ""

                        if (statusText.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = statusText,
                                    color = if (isOffline) Color(0xFFFFB74D) else secondaryTextColor.copy(alpha = 0.7f),
                                    fontSize = (10 * densityScale).sp,
                                    fontWeight = if (isOffline) FontWeight.Bold else FontWeight.Normal,
                                )
                            }
                        }
                    }

                    if (isOffline) {
                        Text(
                            text = "OFFLINE",
                            color = Color(0xFFFFB74D),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.align(Alignment.TopEnd)
                        )
                    }
                }
            }
        }
    }

    // Expansion Panel
    weatherData?.let { data ->
        WeatherDetailsPanel(
            visible = detailsOpen,
            data = data,
            cityName = cityName,
            onDismiss = { detailsOpen = false }
        )
    }
}

@Composable
private fun WeatherContent(
    data: WeatherData,
    cityName: String,
    textColor: Color,
    secondaryTextColor: Color,
    scale: Float = 1.0f,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = cityName.uppercase(),
            color = secondaryTextColor,
            fontSize = (12 * scale).sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = data.iconEmoji,
                fontSize = (32 * scale).sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = "${data.temperature.roundToInt()}°",
                color = textColor,
                fontSize = (38 * scale).sp,
                fontWeight = FontWeight.Light
            )
        }

        Text(
            text = data.description,
            color = textColor,
            fontSize = (13 * scale).sp,
            fontWeight = FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("💧", fontSize = 12.sp)
                Spacer(modifier = Modifier.width(2.dp))
                Text(
                    text = "${data.humidity}%",
                    color = secondaryTextColor,
                    fontSize = 11.sp
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("💨", fontSize = 12.sp)
                Spacer(modifier = Modifier.width(2.dp))
                Text(
                    text = "${data.windSpeed.roundToInt()} km/h",
                    color = secondaryTextColor,
                    fontSize = 11.sp
                )
            }
        }

        // --- Compact Forecast Section ---
        if (data.daily.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(textColor.copy(alpha = 0.1f))
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                // Show next 3 days (skipping Today if it's the first element)
                val forecastDays = data.daily.asSequence().drop(1).take(3)
                forecastDays.forEach { day ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = day.date,
                            color = secondaryTextColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = day.iconEmoji,
                            fontSize = 16.sp,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                        Text(
                            text = "${day.maxTemp.roundToInt()}°",
                            color = textColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeatherShimmer(textColor: Color) {
    val infiniteTransition = rememberInfiniteTransition(label = "shimmer")
    val shimmerProgress = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerProgress"
    )

    val shimmerColor = textColor.copy(alpha = 0.1f)
    val shimmerHighlight = textColor.copy(alpha = 0.25f)

    val shimmerBrush = Brush.linearGradient(
        colors = listOf(shimmerColor, shimmerHighlight, shimmerColor),
        start = Offset((shimmerProgress.value * 300f) - 100f, 0f),
        end = Offset((shimmerProgress.value * 300f) + 100f, 0f)
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
    ) {
        Box(modifier = Modifier.width(50.dp).height(12.dp).clip(RoundedCornerShape(4.dp)).background(shimmerBrush))
        Spacer(modifier = Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)).background(shimmerBrush))
            Spacer(modifier = Modifier.width(12.dp))
            Box(modifier = Modifier.width(40.dp).height(32.dp).clip(RoundedCornerShape(4.dp)).background(shimmerBrush))
        }
        Spacer(modifier = Modifier.height(8.dp))
        Box(modifier = Modifier.width(100.dp).height(14.dp).clip(RoundedCornerShape(4.dp)).background(shimmerBrush))
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.width(40.dp).height(11.dp).clip(RoundedCornerShape(4.dp)).background(shimmerBrush))
            Spacer(modifier = Modifier.width(16.dp))
            Box(modifier = Modifier.width(60.dp).height(11.dp).clip(RoundedCornerShape(4.dp)).background(shimmerBrush))
        }
    }
}

@Composable
private fun WeatherError(
    textColor: Color,
    strings: Strings,
    onRetry: () -> Unit,
) {
    val secondaryTextColor = textColor.copy(alpha = 0.7f)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
    ) {
        Text(text = "⚠️", fontSize = 36.sp, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = strings.weatherNotAvailable, color = textColor, fontSize = 15.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = strings.weatherCheckConnection, color = secondaryTextColor, fontSize = 13.sp, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = strings.weatherRetry,
            color = textColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.15f)).clickable { onRetry() }.padding(horizontal = 24.dp, vertical = 10.dp),
        )
    }
}
