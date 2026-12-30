package com.dedio.dailypulse.radio

import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.net.URI

@Serializable
data class RadioStation(
    val id: String,
    val name: String,
    val streamUrl: String,
    val icon: String = "♫",
    val isCustom: Boolean = false,
)

enum class RadioUrlError { EMPTY, HTTPS_REQUIRED, INVALID_HOST, UNSUPPORTED_FORMAT }

object RadioConfig {
    private val json = Json { ignoreUnknownKeys = true }

    val presets = listOf(
        RadioStation("radio-rock", "Radio Rock", "https://rr.fluid.stream/RadioRockTV/livestream/playlist.m3u8", "🎸"),
        RadioStation("virgin-radio", "Virgin Radio", "https://icecast.unitedradio.it/Virgin.mp3", "🎸"),
        RadioStation("radio-105", "Radio 105", "https://icecast.unitedradio.it/Radio105.mp3", "🎵"),
        RadioStation("rtl-1025", "RTL 102.5", "https://streamingv2.shoutcast.com/rtl-1025", "📻"),
        RadioStation("kexp-64", "KEXP", "https://kexp.streamguys1.com/kexp64.aac", "🌊"),
    )

    fun validateUrl(raw: String): RadioUrlError? {
        val value = raw.trim()
        if (value.isEmpty()) return RadioUrlError.EMPTY
        val uri = runCatching { URI(value) }.getOrNull()
            ?: return RadioUrlError.INVALID_HOST
        if (!uri.scheme.equals("https", ignoreCase = true)) return RadioUrlError.HTTPS_REQUIRED
        if (uri.host.isNullOrBlank()) return RadioUrlError.INVALID_HOST
        val path = uri.path.orEmpty().lowercase()
        val knownAudioOrPlaylist = listOf(".mp3", ".aac", ".m3u8", ".m3u", ".pls", "/stream", "/listen")
            .any(path::contains)
        if (!knownAudioOrPlaylist) return RadioUrlError.UNSUPPORTED_FORMAT
        return null
    }

    fun encode(stations: List<RadioStation>): String =
        json.encodeToString(ListSerializer(RadioStation.serializer()), stations.distinctBy(RadioStation::id))

    fun decode(raw: String?): List<RadioStation> = runCatching {
        if (raw.isNullOrBlank()) emptyList()
        else json.decodeFromString(ListSerializer(RadioStation.serializer()), raw).distinctBy(RadioStation::id)
    }.getOrDefault(emptyList())

    fun allStations(custom: List<RadioStation>): List<RadioStation> =
        (presets + custom.filter(RadioStation::isCustom)).distinctBy(RadioStation::id)

    fun toggleFavorite(current: Set<String>, stationId: String): Set<String> =
        if (stationId in current) current - stationId else current + stationId
}
