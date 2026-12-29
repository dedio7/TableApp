package com.dedio.dailypulse.radio

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.dedio.dailypulse.settings.AppSettings
import com.dedio.dailypulse.ui.i18n.LocalStrings
import kotlinx.coroutines.launch
import java.util.UUID

@UnstableApi
@Composable
fun RadioWidget(
    modifier: Modifier = Modifier,
    textColor: Color = Color.White,
) {
    val context = LocalContext.current
    val settings = remember(context) { AppSettings(context.applicationContext) }
    val scope = rememberCoroutineScope()
    val strings = LocalStrings.current
    val customStations by settings.radioCustomStations.collectAsStateWithLifecycle(initialValue = emptyList())
    val lastStationId by settings.radioLastStationId.collectAsStateWithLifecycle(initialValue = null)
    val favoriteIds by settings.radioFavoriteStationIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val stations = remember(customStations) { RadioConfig.allStations(customStations) }
    val player = remember(context) {
        val dataSource = DefaultHttpDataSource.Factory().setConnectTimeoutMs(8_000).setReadTimeoutMs(12_000)
            .setAllowCrossProtocolRedirects(false)
        ExoPlayer.Builder(context.applicationContext).setMediaSourceFactory(DefaultMediaSourceFactory(dataSource))
            .build().apply {
                setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(), true)
                setHandleAudioBecomingNoisy(true)
                playWhenReady = false
            }
    }

    var selectedId by remember { mutableStateOf<String?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(false) }
    var playbackError by remember { mutableStateOf<PlaybackException?>(null) }
    var editStation by remember { mutableStateOf<RadioStation?>(null) }
    var addDialogOpen by remember { mutableStateOf(false) }
    var testedStation by remember { mutableStateOf<RadioStation?>(null) }

    LaunchedEffect(lastStationId, stations) {
        if (selectedId == null) selectedId = stations.firstOrNull { it.id == lastStationId }?.id ?: stations.firstOrNull()?.id
    }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsLoadingChanged(isLoading: Boolean) { isBuffering = isLoading }
            override fun onIsPlayingChanged(playing: Boolean) { isPlaying = playing }
            override fun onPlaybackStateChanged(playbackState: Int) { isBuffering = playbackState == Player.STATE_BUFFERING }
            override fun onPlayerError(error: PlaybackException) {
                playbackError = error
                isPlaying = false
                isBuffering = false
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener); player.release() }
    }

    val selectedStation = stations.firstOrNull { it.id == selectedId } ?: testedStation?.takeIf { it.id == selectedId }
    fun selectStation(station: RadioStation) {
        selectedId = station.id
        playbackError = null
        scope.launch { settings.setRadioLastStationId(station.id) }
    }
    fun playStation(station: RadioStation) {
        selectStation(station)
        playbackError = null
        try {
            if (player.currentMediaItem?.localConfiguration?.uri?.toString() == station.streamUrl &&
                player.playbackState != Player.STATE_IDLE
            ) player.play() else {
                player.setMediaItem(MediaItem.fromUri(station.streamUrl))
                player.prepare()
                player.play()
            }
        } catch (error: RuntimeException) {
            playbackError = PlaybackException("Unable to start stream", error, PlaybackException.ERROR_CODE_UNSPECIFIED)
        }
    }
    fun stopPlayback() {
        player.pause()
        player.stop()
        isPlaying = false
        isBuffering = false
        playbackError = null
    }
    fun saveCustomStation(station: RadioStation) {
        scope.launch { settings.setRadioCustomStations(customStations.filterNot { it.id == station.id } + station.copy(isCustom = true)) }
        testedStation = null
        selectStation(station)
    }

    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(20.dp)).background(Color.Black.copy(alpha = 0.28f))
            .border(1.dp, textColor.copy(alpha = 0.24f), RoundedCornerShape(20.dp)).padding(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(strings.radioLabel.uppercase(), color = textColor.copy(alpha = 0.75f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isBuffering) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = textColor)
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = when {
                        isBuffering -> strings.radioBufferingLabel
                        isPlaying -> "LIVE " + (selectedStation?.name.orEmpty())
                        playbackError != null -> radioPlaybackMessage(playbackError, strings)
                        selectedStation != null -> selectedStation.name
                        else -> strings.radioEmptyMessage
                    },
                    color = if (playbackError == null) textColor else Color(0xFFFFB74D),
                    fontSize = 10.sp, fontWeight = FontWeight.Medium, maxLines = 1,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            items(stations, key = RadioStation::id) { station ->
                val selected = selectedId == station.id
                Column(
                    modifier = Modifier.width(88.dp).clip(RoundedCornerShape(12.dp))
                        .background(if (selected) textColor.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.05f))
                        .border(1.dp, if (selected) textColor.copy(alpha = 0.5f) else Color.Transparent, RoundedCornerShape(12.dp))
                        .clickable { selectStation(station) }.padding(vertical = 8.dp, horizontal = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(station.icon, fontSize = 20.sp)
                    Text(station.name, color = textColor, fontSize = 9.sp, maxLines = 1, textAlign = TextAlign.Center)
                    TextButton(
                        onClick = {
                            val next = RadioConfig.toggleFavorite(favoriteIds, station.id)
                            scope.launch { settings.setRadioFavoriteStationIds(next) }
                        },
                        modifier = Modifier.semantics {
                            contentDescription = if (station.id in favoriteIds) strings.radioUnfavoriteLabel else strings.radioFavoriteLabel
                        },
                    ) { Text(if (station.id in favoriteIds) "★" else "☆", fontSize = 12.sp) }
                    if (station.isCustom) {
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            TextButton(onClick = { editStation = station; addDialogOpen = true }) { Text(strings.radioEditLabel, fontSize = 8.sp) }
                            TextButton(onClick = {
                                if (selectedId == station.id) stopPlayback()
                                scope.launch { settings.setRadioCustomStations(customStations.filterNot { it.id == station.id }) }
                                if (selectedId == station.id) selectedId = RadioConfig.presets.firstOrNull()?.id
                            }) { Text(strings.radioDeleteLabel, fontSize = 8.sp) }
                        }
                    }
                }
            }
            item { OutlinedButton(onClick = { editStation = null; addDialogOpen = true }) { Text(strings.radioAddLabel, fontSize = 11.sp) } }
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(enabled = selectedStation != null, onClick = {
                val station = selectedStation ?: return@OutlinedButton
                if (isPlaying) player.pause() else playStation(station)
            }) { Text(if (isPlaying) strings.radioPauseLabel else strings.radioPlayLabel, fontSize = 11.sp) }
            if (playbackError != null && selectedStation != null) {
                TextButton(onClick = { playStation(selectedStation) }) { Text(strings.radioRetryLabel, fontSize = 11.sp) }
            }
            if (selectedStation?.isCustom == true) {
                TextButton(onClick = { editStation = selectedStation; addDialogOpen = true }) { Text(strings.radioEditLabel, fontSize = 11.sp) }
            }
        }
    }
    if (addDialogOpen) {
        RadioStationDialog(
            initial = editStation, strings = strings,
            onDismiss = { addDialogOpen = false; editStation = null },
            onTest = { station -> testedStation = station; playStation(station) },
            onSave = { station -> saveCustomStation(station); addDialogOpen = false; editStation = null },
        )
    }
}

private fun Throwable.causesAny(predicate: (Throwable) -> Boolean): Boolean {
    var current: Throwable? = this
    while (current != null) {
        if (predicate(current)) return true
        current = current.cause
    }
    return false
}

private fun radioPlaybackMessage(error: PlaybackException?, strings: com.dedio.dailypulse.ui.i18n.Strings): String {
    if (error == null) return ""
    return when (error.errorCode) {
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED -> strings.radioOfflineMessage
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT -> strings.radioTimeoutMessage
        PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ->
            if (error.causesAny { it is HttpDataSource.InvalidResponseCodeException && it.responseCode == 403 }) {
                strings.radioAccessDeniedMessage
            } else strings.radioUnavailableMessage
        PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
        PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED -> strings.radioUnavailableMessage
        else -> strings.radioUnavailableMessage
    }
}

@Composable
private fun RadioStationDialog(
    initial: RadioStation?,
    strings: com.dedio.dailypulse.ui.i18n.Strings,
    onDismiss: () -> Unit,
    onTest: (RadioStation) -> Unit,
    onSave: (RadioStation) -> Unit,
) {
    var name by remember(initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
    var url by remember(initial?.id) { mutableStateOf(initial?.streamUrl.orEmpty()) }
    var error by remember { mutableStateOf<RadioUrlError?>(null) }
    val draftId by remember(initial?.id) { mutableStateOf(initial?.id ?: "custom-" + UUID.randomUUID().toString()) }
    val draft = RadioStation(
        id = draftId,
        name = name.trim(), streamUrl = url.trim(), isCustom = true,
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) strings.radioAddLabel else strings.radioEditLabel) },
        text = {
            Column {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(strings.radioNameLabel) }, singleLine = true)
                OutlinedTextField(value = url, onValueChange = { url = it; error = null }, label = { Text(strings.radioUrlLabel) }, singleLine = true)
                error?.let {
                    Text(
                        text = when (it) {
                            RadioUrlError.EMPTY -> strings.radioInvalidUrlMessage
                            RadioUrlError.HTTPS_REQUIRED -> strings.radioHttpsMessage
                            RadioUrlError.INVALID_HOST -> strings.radioInvalidUrlMessage
                            RadioUrlError.UNSUPPORTED_FORMAT -> strings.radioFormatMessage
                        },
                        color = Color(0xFFFF8A80), fontSize = 11.sp,
                    )
                }
            }
        },
        confirmButton = {
            Row {
                TextButton(onClick = {
                    val validation = RadioConfig.validateUrl(url)
                    if (name.isBlank()) error = RadioUrlError.EMPTY
                    else if (validation != null) error = validation else onTest(draft)
                }) { Text(strings.radioTestLabel) }
                TextButton(onClick = {
                    val validation = RadioConfig.validateUrl(url)
                    if (name.isBlank()) error = RadioUrlError.EMPTY
                    else if (validation != null) error = validation else onSave(draft)
                }) { Text(strings.calendarSave) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.close) } },
    )
}
