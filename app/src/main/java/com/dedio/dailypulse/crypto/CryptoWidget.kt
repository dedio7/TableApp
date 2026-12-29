package com.dedio.dailypulse.crypto

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dedio.dailypulse.network.CachePolicy
import com.dedio.dailypulse.settings.AppSettings
import com.dedio.dailypulse.settings.DisplayDensity
import com.dedio.dailypulse.ui.i18n.LocalStrings
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.firstOrNull
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

private const val RATE_LIMIT_MIN_BACKOFF_MS = 5 * 60_000L

@Composable
fun CryptoWidget(
    modifier: Modifier = Modifier,
    textColor: Color = Color.White,
    language: String = "IT",
    powerSaver: Boolean = false,
    redNightMode: Boolean = false,
    density: DisplayDensity = DisplayDensity.COMFORTABLE,
) {
    val context = LocalContext.current
    val appSettings = remember { AppSettings(context) }
    val repository = remember { CryptoRepository() }
    val strings = LocalStrings.current

    val selectedSymbols by appSettings.cryptoCoins.collectAsState(initial = CryptoLogic.DEFAULT_COINS)
    val currencyCode by appSettings.cryptoCurrency.collectAsState(initial = CryptoCurrency.EUR.name)
    val show24h by appSettings.cryptoShow24hChange.collectAsState(initial = true)
    val refreshMinutes by appSettings.cryptoRefreshMinutes.collectAsState(initial = 15)

    val coins = remember(selectedSymbols) { CryptoLogic.normalizeSelectedCoins(selectedSymbols) }
    val currency = remember(currencyCode) { CryptoCurrency.fromCode(currencyCode) }
    val queryKey = remember(coins, currency) { CryptoLogic.buildQueryKey(coins, currency) }

    var quotes by remember { mutableStateOf<List<CryptoQuote>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var isOffline by remember { mutableStateOf(false) }
    var isRateLimited by remember { mutableStateOf(false) }
    var lastUpdatedAt by remember { mutableLongStateOf(0L) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var refreshTrigger by remember { mutableLongStateOf(0L) }
    var failureCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(lastUpdatedAt) {
        while (lastUpdatedAt > 0L) {
            nowMs = System.currentTimeMillis()
            delay(1.minutes)
        }
    }

    LaunchedEffect(queryKey) {
        failureCount = 0
        refreshTrigger = System.currentTimeMillis()
    }

    LaunchedEffect(refreshTrigger, queryKey, refreshMinutes, powerSaver) {
        if (coins.isEmpty()) {
            quotes = emptyList()
            isLoading = false
            isOffline = false
            isRateLimited = false
            return@LaunchedEffect
        }

        isLoading = true
        when (val outcome = repository.fetchPrices(coins, currency)) {
            is CryptoFetchOutcome.Success -> {
                val now = System.currentTimeMillis()
                quotes = outcome.quotes
                lastUpdatedAt = now
                nowMs = now
                isOffline = false
                isRateLimited = false
                failureCount = 0
                appSettings.setCryptoCache(CryptoLogic.encodeCache(outcome.quotes), now, queryKey)
            }
            is CryptoFetchOutcome.RateLimited -> {
                failureCount++
                isRateLimited = true
                isOffline = true
                val cachedKey = appSettings.lastCryptoQueryKey.firstOrNull()
                if (cachedKey == queryKey) {
                    val cached = CryptoLogic.decodeCache(appSettings.lastCryptoJson.firstOrNull())
                    if (cached.isNotEmpty()) {
                        quotes = cached
                        lastUpdatedAt = appSettings.lastCryptoUpdatedAt.firstOrNull() ?: 0L
                        nowMs = System.currentTimeMillis()
                    }
                } else {
                    quotes = emptyList()
                }
            }
            is CryptoFetchOutcome.Error -> {
                failureCount++
                isRateLimited = false
                isOffline = true
                val cachedKey = appSettings.lastCryptoQueryKey.firstOrNull()
                if (cachedKey == queryKey) {
                    val cached = CryptoLogic.decodeCache(appSettings.lastCryptoJson.firstOrNull())
                    if (cached.isNotEmpty()) {
                        quotes = cached
                        lastUpdatedAt = appSettings.lastCryptoUpdatedAt.firstOrNull() ?: 0L
                        nowMs = System.currentTimeMillis()
                    }
                } else {
                    quotes = emptyList()
                }
            }
        }
        isLoading = false

        val nextWaitMs = when {
            isRateLimited -> maxOf(RATE_LIMIT_MIN_BACKOFF_MS, CachePolicy.computeBackoffDelayMs(failureCount))
            isOffline -> CachePolicy.computeBackoffDelayMs(failureCount)
            powerSaver -> (refreshMinutes.coerceAtLeast(5) * 2).minutes.inWholeMilliseconds
            else -> refreshMinutes.coerceAtLeast(5).minutes.inWholeMilliseconds
        }
        delay(nextWaitMs.milliseconds)
        refreshTrigger = System.currentTimeMillis()
    }

    val scale = density.scaleFactor
    val cardBg = Color.Black.copy(alpha = 0.35f)
    val amber = if (redNightMode) textColor else Color(0xFFFFB74D)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(cardBg)
            .border(1.dp, textColor.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
            .clickable {
                failureCount = 0
                refreshTrigger = System.currentTimeMillis()
            }
            .padding(if (density == DisplayDensity.LARGE) 16.dp else 14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "CRYPTO (${currency.name})",
                color = textColor.copy(alpha = 0.7f),
                fontSize = (11 * scale).sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.1.sp,
            )
            if (quotes.isNotEmpty() && lastUpdatedAt > 0L) {
                val badge = if (isOffline) {
                    strings.cachedAgeLabel.format(CachePolicy.formatCacheAge(lastUpdatedAt, nowMs, language))
                } else {
                    strings.updatedAtLabel.format(CachePolicy.formatUpdateTimestamp(lastUpdatedAt, nowMs, language))
                }
                Text(
                    text = badge,
                    color = if (isOffline) amber else textColor.copy(alpha = 0.55f),
                    fontSize = (10 * scale).sp,
                    fontWeight = if (isOffline) FontWeight.Bold else FontWeight.Normal,
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        when {
            coins.isEmpty() -> {
                Text(
                    text = strings.cryptoSelectCoinsHint,
                    color = textColor.copy(alpha = 0.7f),
                    fontSize = (12 * scale).sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            isLoading && quotes.isEmpty() -> {
                Text(
                    text = "...",
                    color = textColor.copy(alpha = 0.6f),
                    fontSize = (14 * scale).sp,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            }
            quotes.isEmpty() -> {
                Text(
                    text = if (isRateLimited) strings.cryptoRateLimited else strings.cryptoOfflineNoCache,
                    color = amber,
                    fontSize = (12 * scale).sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            else -> {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    quotes.forEach { quote ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = quote.symbol,
                                    color = textColor,
                                    fontSize = (14 * scale).sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = quote.name,
                                    color = textColor.copy(alpha = 0.55f),
                                    fontSize = (10 * scale).sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = CryptoLogic.formatPrice(quote.price, currency),
                                color = textColor,
                                fontSize = (15 * scale).sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            if (show24h) {
                                Spacer(modifier = Modifier.width(8.dp))
                                val change = quote.change24hPercent
                                val changeColor = when {
                                    redNightMode -> textColor.copy(alpha = 0.8f)
                                    change == null -> textColor.copy(alpha = 0.5f)
                                    change >= 0.0 -> Color(0xFF4ADE80)
                                    else -> Color(0xFFF87171)
                                }
                                Text(
                                    text = CryptoLogic.formatChange24h(change),
                                    color = changeColor,
                                    fontSize = (11 * scale).sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(changeColor.copy(alpha = 0.14f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
