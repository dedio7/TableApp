package com.dedio.dailypulse.clock

import androidx.compose.ui.graphics.Color

enum class ClockType(val italianName: String, val englishName: String) {
    PULSE("Alba Pulse", "Alba Pulse"),
    FLIP("Flip pulito", "Clean Flip"),
    NIXIE("Nixie caldo", "Warm Nixie"),
    ANALOG("Analogico minimal", "Minimal Analog"),
    DIGITAL("Digitale a segmenti", "Seven segment"),
    PIXEL("Pixel LED", "Pixel LED"),
    BINARY("Binario / BCD", "Binary / BCD"),
    WORD_CLOCK("Orologio a parole", "Word clock");

    fun label(language: String): String = if (language == "EN") englishName else italianName
}

enum class NightClockPalette(
    val id: String,
    val italianName: String,
    val englishName: String,
    val color: Color,
) {
    RED("RED", "Rosso", "Red", Color(0xFFD8433E)),
    AMBER("AMBER", "Ambra calda", "Warm amber", Color(0xFFC28B42)),
    GREEN("GREEN", "Verde tenue", "Soft green", Color(0xFF719477)),
    BLUE("BLUE", "Blu profondo", "Deep blue", Color(0xFF7188BA)),
    WARM_WHITE("WARM_WHITE", "Bianco caldo dim", "Dim warm white", Color(0xFFB7B0A0));

    fun label(language: String): String = if (language == "EN") englishName else italianName

    companion object {
        fun fromId(raw: String?): NightClockPalette = entries.firstOrNull { it.id == raw } ?: RED
        fun effectiveColor(userColor: Color, redNightActive: Boolean, palette: NightClockPalette): Color =
            if (redNightActive) palette.color else userColor
    }
}
