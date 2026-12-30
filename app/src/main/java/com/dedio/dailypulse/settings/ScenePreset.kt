package com.dedio.dailypulse.settings

import com.dedio.dailypulse.background.Atmosphere
import com.dedio.dailypulse.background.AuroraMotion
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Built-in dashboard scenes tailored for desk, nightstand, and wall-mounted devices.
 */
enum class DashboardScene(val id: String) {
    CUSTOM("CUSTOM"),
    MORNING("MORNING"),
    WORK("WORK"),
    NIGHT("NIGHT"),
    WEEKEND("WEEKEND");

    companion object {
        fun fromId(id: String?): DashboardScene {
            return entries.firstOrNull { it.id == id } ?: CUSTOM
        }
    }
}

/**
 * Controls typography and spacing density for viewing distance.
 */
enum class DisplayDensity(val id: String, val scaleFactor: Float) {
    COMPACT("COMPACT", 0.92f),
    COMFORTABLE("COMFORTABLE", 1.0f),
    LARGE("LARGE", 1.18f);

    companion object {
        fun fromId(id: String?): DisplayDensity {
            return entries.firstOrNull { it.id == id } ?: COMFORTABLE
        }
    }
}

/**
 * Explicit control over FLAG_KEEP_SCREEN_ON.
 */
enum class KeepAwakeMode(val id: String) {
    OFF("OFF"),
    WHILE_CHARGING("WHILE_CHARGING"),
    ALWAYS("ALWAYS");

    companion object {
        fun fromId(id: String?): KeepAwakeMode {
            return entries.firstOrNull { it.id == id } ?: OFF
        }
    }
}

/**
 * Complete definition of a preset scene.
 */
data class ScenePresetSpec(
    val scene: DashboardScene,
    val enabledWidgets: Set<String>,
    val preferredTopOrder: List<String>,
    val newsEnabled: Boolean,
    val density: DisplayDensity,
    val suggestedBrightness: Float,
    val atmosphere: Atmosphere,
    val reducedAnimations: Boolean,
    val redNightMode: Boolean,
    val nightShiftEnabled: Boolean,
    val showSeconds: Boolean,
)

/**
 * Snapshot of the user's custom dashboard configuration so applying a preset
 * never silently destroys personalizations and the user can always return to Custom.
 */
@Serializable
data class CustomDashboardSnapshot(
    val clockType: String = "FLIP",
    val clockColor: Long = 0xFFE8E8E8L,
    val nightPalette: String = "RED",
    val neonModeEnabled: Boolean = false,
    val showSeconds: Boolean = true,
    val atmosphereName: String = Atmosphere.DEEP_SPACE.name,
    val auroraMotion: String = AuroraMotion.NORMAL.id,
    val newsEnabled: Boolean = true,
    val newsTickerSpeed: String = "NORMAL",
    val widgetOrder: List<String> = AppSettings.DEFAULT_WIDGET_ORDER,
    val enabledWidgets: Map<String, Boolean> = emptyMap(),
    val displayDensity: String = DisplayDensity.COMFORTABLE.id,
    val screenBrightness: Float = -1f,
    val nightShiftEnabled: Boolean = false,
    val redNightModeEnabled: Boolean = false,
    val powerSaverEnabled: Boolean = false,
    val keepAwakeMode: String = KeepAwakeMode.OFF.id,
    val photoSlideshowEnabled: Boolean = false,
    val photoUris: List<String> = emptyList(),
    val photoTreeUri: String? = null,
    val photoIntervalSeconds: Int = 30,
    val photoKenBurnsEnabled: Boolean = true,
)

object ScenePresets {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun getSpec(scene: DashboardScene): ScenePresetSpec? = when (scene) {
        DashboardScene.CUSTOM -> null
        DashboardScene.MORNING -> ScenePresetSpec(
            scene = DashboardScene.MORNING,
            enabledWidgets = setOf("WEATHER", "CALENDAR", "INSPIRATION"),
            preferredTopOrder = listOf("WEATHER", "CALENDAR", "INSPIRATION"),
            newsEnabled = true,
            density = DisplayDensity.LARGE,
            suggestedBrightness = 0.85f,
            atmosphere = Atmosphere.GOLDEN_HOUR,
            reducedAnimations = false,
            redNightMode = false,
            nightShiftEnabled = true,
            showSeconds = true,
        )
        DashboardScene.WORK -> ScenePresetSpec(
            scene = DashboardScene.WORK,
            enabledWidgets = setOf("CALENDAR", "TIMER", "WEATHER", "WORLD_CLOCK"),
            preferredTopOrder = listOf("CALENDAR", "TIMER", "WEATHER", "WORLD_CLOCK"),
            newsEnabled = true,
            density = DisplayDensity.COMFORTABLE,
            suggestedBrightness = 0.90f,
            atmosphere = Atmosphere.DEEP_SPACE,
            reducedAnimations = false,
            redNightMode = false,
            nightShiftEnabled = true,
            showSeconds = true,
        )
        DashboardScene.NIGHT -> ScenePresetSpec(
            scene = DashboardScene.NIGHT,
            enabledWidgets = emptySet(),
            preferredTopOrder = listOf("WEATHER", "CALENDAR", "TIMER"),
            newsEnabled = false,
            density = DisplayDensity.LARGE,
            suggestedBrightness = 0.15f,
            atmosphere = Atmosphere.MIDNIGHT_SILK,
            reducedAnimations = true,
            redNightMode = true,
            nightShiftEnabled = true,
            showSeconds = false,
        )
        DashboardScene.WEEKEND -> ScenePresetSpec(
            scene = DashboardScene.WEEKEND,
            enabledWidgets = setOf("WEATHER", "MEDIA", "INSPIRATION", "VISUAL_NEWS"),
            preferredTopOrder = listOf("WEATHER", "MEDIA", "VISUAL_NEWS", "INSPIRATION"),
            newsEnabled = true,
            density = DisplayDensity.COMFORTABLE,
            suggestedBrightness = 0.75f,
            atmosphere = Atmosphere.OCEAN_DEPTHS,
            reducedAnimations = false,
            redNightMode = false,
            nightShiftEnabled = true,
            showSeconds = true,
        )
    }

    /**
     * Merges a preset's preferred top widget order with the full supported widget order
     * so no widget ID is lost when returning to custom or reordering later.
     */
    fun mergePresetOrder(
        preferredTop: List<String>,
        defaults: List<String> = AppSettings.DEFAULT_WIDGET_ORDER,
    ): List<String> {
        val allowed = defaults.toSet()
        val result = LinkedHashSet<String>(defaults.size)
        preferredTop.filter { it in allowed }.forEach { result.add(it) }
        defaults.forEach { result.add(it) }
        return result.toList()
    }

    fun encodeSnapshot(snapshot: CustomDashboardSnapshot): String {
        return json.encodeToString(snapshot)
    }

    fun decodeSnapshot(raw: String?): CustomDashboardSnapshot? {
        if (raw.isNullOrBlank()) return null
        return try {
            json.decodeFromString<CustomDashboardSnapshot>(raw)
        } catch (_: Exception) {
            null
        }
    }
}
