package com.dedio.dailypulse.photos

import org.junit.Assert.*
import org.junit.Test

class PhotoSlideshowLogicTest {

    @Test
    fun testClampIntervalSeconds() {
        assertEquals(5, PhotoSlideshowLogic.clampIntervalSeconds(2))
        assertEquals(30, PhotoSlideshowLogic.clampIntervalSeconds(30))
        assertEquals(300, PhotoSlideshowLogic.clampIntervalSeconds(500))
    }

    @Test
    fun testResolveEffectiveConfig() {
        val configNormal = PhotoSlideshowLogic.resolveEffectiveConfig(
            enabled = true,
            availableUris = listOf("content://media/1"),
            redNightMode = false,
            powerSaver = false,
            kenBurnsEnabled = true,
            intervalSeconds = 15
        )
        assertTrue(configNormal.isActive)
        assertTrue(configNormal.kenBurnsActive)
        assertEquals(15, configNormal.intervalSeconds)

        val configPowerSaver = PhotoSlideshowLogic.resolveEffectiveConfig(
            enabled = true,
            availableUris = listOf("content://media/1"),
            redNightMode = false,
            powerSaver = true,
            kenBurnsEnabled = true,
            intervalSeconds = 15
        )
        assertTrue(configPowerSaver.isActive)
        assertFalse(configPowerSaver.kenBurnsActive)

        val configRedNight = PhotoSlideshowLogic.resolveEffectiveConfig(
            enabled = true,
            availableUris = listOf("content://media/1"),
            redNightMode = true,
            powerSaver = false,
            kenBurnsEnabled = true,
            intervalSeconds = 15
        )
        assertFalse(configRedNight.isActive)
    }

    @Test
    fun testSanitizeLocalUris() {
        val raw = listOf("content://media/1", "https://evil.com/img.jpg", "file:///sdcard/pic.png", "   ")
        val sanitized = PhotoSlideshowLogic.sanitizeLocalUris(raw)
        assertEquals(2, sanitized.size)
        assertTrue(sanitized.contains("content://media/1"))
        assertTrue(sanitized.contains("file:///sdcard/pic.png"))
    }
}
