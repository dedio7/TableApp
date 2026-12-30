package com.dedio.dailypulse.inspiration

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import coil.compose.AsyncImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun DiscoveryWidget(
    index: Int,
    modifier: Modifier = Modifier,
    textColor: Color = Color.White,
) {
    val context = LocalContext.current
    val repository = remember { DiscoveryRepository() }
    val strings = com.dedio.dailypulse.ui.i18n.LocalStrings.current
    val language = if (strings.settingsTitle == "Settings") "EN" else "IT"
    val typeIndex = index % 3
    val categoryLabel = when (typeIndex) {
        0 -> if (language == "IT") "FILM DEL GIORNO" else "MOVIE OF THE DAY"
        1 -> if (language == "IT") "DISCO DEL GIORNO" else "ALBUM OF THE DAY"
        else -> if (language == "IT") "SERIE TV DEL GIORNO" else "TV SERIES OF THE DAY"
    }

    val isOnline = rememberNetworkOnline(context)
    var result by remember(typeIndex, language) { mutableStateOf<DiscoveryResult?>(null) }
    var isFetching by remember { mutableStateOf(false) }
    var retryGeneration by remember { mutableIntStateOf(0) }
    var cached by remember { mutableStateOf<LoadedDiscovery?>(null) }
    val validCached = cached?.takeIf { it.typeIndex == typeIndex && it.language == language }

    LaunchedEffect(typeIndex, language, isOnline, retryGeneration) {
        if (!isOnline) {
            result = DiscoveryResult.Offline
            isFetching = false
            return@LaunchedEffect
        }

        val retryDelays = listOf(0L, 15_000L, 30_000L, 60_000L)
        for ((attempt, waitMillis) in retryDelays.withIndex()) {
            if (waitMillis > 0) delay(waitMillis)
            isFetching = true
            val loaded = try {
                repository.fetchDailyMedia(typeIndex, language)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                DiscoveryResult.ServiceUnavailable
            } finally {
                isFetching = false
            }
            result = loaded
            if (loaded is DiscoveryResult.Content) {
                cached = LoadedDiscovery(typeIndex, language, loaded.item, System.currentTimeMillis())
                return@LaunchedEffect
            }
            if (loaded is DiscoveryResult.NoContent || attempt == retryDelays.lastIndex) {
                return@LaunchedEffect
            }
        }
    }

    val errorText = when (result) {
        DiscoveryResult.Offline -> strings.discoveryOffline
        DiscoveryResult.Timeout -> strings.discoveryTimeout
        DiscoveryResult.ServiceUnavailable -> strings.discoveryServiceUnavailable
        DiscoveryResult.NoContent -> strings.discoveryNoContent
        is DiscoveryResult.Content, null -> strings.discoveryServiceUnavailable
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(154.dp)
            .clickable {
                val current = result
                if (current is DiscoveryResult.Content) {
                    current.item.wikiUrl?.let { url ->
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
                        } catch (_: Exception) {
                            retryGeneration++
                        }
                    }
                } else if (!isFetching) {
                    retryGeneration++
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        when {
            result is DiscoveryResult.Content -> {
                Crossfade(targetState = (result as DiscoveryResult.Content).item, animationSpec = tween(400), label = "discoveryFade") { item ->
                    DiscoveryContent(item, categoryLabel, typeIndex, textColor)
                }
            }
            validCached != null -> {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    DiscoveryContent(validCached.item, categoryLabel, typeIndex, textColor)
                    Text(
                        text = when (result) {
                            DiscoveryResult.Offline -> strings.discoveryOfflineCached
                            DiscoveryResult.Timeout -> strings.discoveryTimeoutCached
                            DiscoveryResult.ServiceUnavailable -> strings.discoveryServiceUnavailableCached
                            DiscoveryResult.NoContent -> strings.discoveryNoContentCached
                            else -> strings.discoveryCachedAge
                        }.format(formatAge(System.currentTimeMillis() - validCached.loadedAt, language)),
                        color = textColor.copy(alpha = 0.72f),
                        fontSize = 10.sp,
                        maxLines = 1,
                    )
                }
            }
            isFetching || result == null -> {
                CircularProgressIndicator(color = textColor.copy(alpha = 0.62f), modifier = Modifier.size(28.dp), strokeWidth = 2.dp)
            }
            else -> {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text("📡", color = textColor.copy(alpha = 0.82f), fontSize = 20.sp)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = errorText,
                        color = textColor.copy(alpha = 0.78f),
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    TextButton(
                        onClick = { retryGeneration++ },
                        enabled = !isFetching,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(strings.discoveryRetry, color = textColor, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

private data class LoadedDiscovery(
    val typeIndex: Int,
    val language: String,
    val item: MediaItem,
    val loadedAt: Long,
)

private fun formatAge(ageMillis: Long, language: String): String {
    val minutes = (ageMillis / 60_000L).coerceAtLeast(0L)
    return when {
        minutes < 1L -> if (language == "IT") "meno di un minuto" else "less than a minute"
        minutes < 60L -> if (language == "IT") "$minutes min" else "$minutes min"
        else -> if (language == "IT") "${minutes / 60L} h" else "${minutes / 60L} h"
    }
}

@Composable
private fun rememberNetworkOnline(context: Context): Boolean {
    val connectivity = remember(context) {
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    }
    val scope = rememberCoroutineScope()
    var online by remember(connectivity) { mutableStateOf(hasInternet(connectivity)) }

    DisposableEffect(connectivity) {
        fun refreshState() {
            scope.launch { online = hasInternet(connectivity) }
        }

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) = refreshState()
            override fun onLost(network: Network) = refreshState()
            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) = refreshState()
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                connectivity.registerDefaultNetworkCallback(callback)
            } else {
                connectivity.registerNetworkCallback(
                    NetworkRequest.Builder().addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build(),
                    callback,
                )
            }
        } catch (_: RuntimeException) {
            // The one-shot request still provides an honest result if callback registration is unavailable.
        }
        onDispose { runCatching { connectivity.unregisterNetworkCallback(callback) } }
    }
    return online
}

@Suppress("DEPRECATION")
private fun hasInternet(connectivity: ConnectivityManager): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        val network = connectivity.activeNetwork ?: return false
        val capabilities = connectivity.getNetworkCapabilities(network) ?: return false
        capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    } else {
        connectivity.activeNetworkInfo?.isConnected == true
    }
}

@Composable
private fun DiscoveryContent(
    item: MediaItem,
    categoryLabel: String,
    typeIndex: Int,
    textColor: Color
) {
    Row(
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp).fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Copertina più grande per maggiore impatto
        if (item.imageUrl != null) {
            AsyncImage(
                model = item.imageUrl,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.05f))
            )
        } else {
            Box(
                modifier = Modifier.size(80.dp).clip(RoundedCornerShape(12.dp)).background(textColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = when(typeIndex) { 0 -> "🎬"; 1 -> "💿"; else -> "📺" }, fontSize = 40.sp)
            }
        }
        
        Spacer(modifier = Modifier.width(20.dp))
        
        Column(modifier = Modifier.weight(1f)) {
            // Label categoria
            Text(
                text = categoryLabel, 
                color = textColor.copy(alpha = 0.5f), 
                fontSize = 11.sp, 
                fontWeight = FontWeight.Black, 
                letterSpacing = 1.2.sp
            )
            
            Spacer(modifier = Modifier.height(4.dp))
            
            // Titolo (su 2 righe)
            Text(
                text = item.title, 
                color = textColor.copy(alpha = 1f), 
                fontSize = 18.sp, 
                fontWeight = FontWeight.Bold, 
                maxLines = 2,
                lineHeight = 22.sp,
                overflow = TextOverflow.Ellipsis
            )
            
            // Artista / Regista (su 1 riga o 2 se necessario)
            if (item.artist.isNotEmpty()) {
                Text(
                    text = item.artist, 
                    color = textColor.copy(alpha = 0.9f), 
                    fontSize = 15.sp, 
                    fontWeight = FontWeight.SemiBold, 
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Anno / Categoria
            Text(
                text = item.info, 
                color = textColor.copy(alpha = 0.6f), 
                fontSize = 13.sp, 
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
