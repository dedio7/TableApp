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

    @Test
    fun testSanitizeLocalUris_removesDuplicatesAndKeepsOrder() {
        val raw = listOf(
            " content://media/2 ",
            "content://media/1",
            "content://media/2",
            "http://example.com/remote.jpg",
        )
        assertEquals(listOf("content://media/2", "content://media/1"), PhotoSlideshowLogic.sanitizeLocalUris(raw))
    }

    @Test
    fun testRemoveUnavailableUris_prunesRevokedWithoutTouchingValid() {
        val selected = listOf("content://media/1", "content://media/2", "content://media/3")
        val pruned = PhotoSlideshowLogic.removeUnavailableUris(
            selectedUris = selected,
            unavailableUris = listOf("content://media/2"),
        )
        assertEquals(listOf("content://media/1", "content://media/3"), pruned)
        assertEquals(
            selected,
            PhotoSlideshowLogic.removeUnavailableUris(selected, listOf("content://media/999")),
        )
    }

    @Test
    fun testEncodeDecodeUris_roundTripAndCorruptFallback() {
        val original = listOf("content://media/1", "file:///sdcard/pic.png", "https://remote.invalid/img.jpg")
        val encoded = PhotoSlideshowLogic.encodeUris(original)
        assertEquals(listOf("content://media/1", "file:///sdcard/pic.png"), PhotoSlideshowLogic.decodeUris(encoded))
        assertEquals(emptyList<String>(), PhotoSlideshowLogic.decodeUris(null))
        assertEquals(emptyList<String>(), PhotoSlideshowLogic.decodeUris("{corrupt"))
    }

    @Test
    fun testLimitSelectedUris_enforcesPhotoPickerCap() {
        val many = (1..80).map { "content://media/$it" } + "https://remote.invalid/img.jpg"
        val limited = PhotoSlideshowLogic.limitSelectedUris(many)
        assertEquals(PhotoSlideshowLogic.MAX_SELECTED_PHOTOS, limited.size)
        assertEquals("content://media/1", limited.first())
        assertEquals("content://media/50", limited.last())
        assertTrue(limited.none { it.startsWith("https://") })

        assertEquals(3, PhotoSlideshowLogic.limitSelectedUris(many, maxCount = 3).size)
    }

    @Test
    fun testMergePhotoUris_preservesPickedFirstAndFillsBudgetWithTree() {
        val picked = listOf("content://media/1", "content://media/2")
        val tree = (1..60).map { "content://tree/$it" }
        val merged = PhotoSlideshowLogic.mergePhotoUris(picked, tree)
        assertEquals(PhotoSlideshowLogic.MAX_SELECTED_PHOTOS, merged.size)
        assertEquals(picked, merged.take(2))
        assertEquals("content://tree/1", merged[2])
        assertEquals("content://tree/48", merged.last())
    }

    @Test
    fun testResolveEffectiveConfig_requiresEnabledAndAvailableUris() {
        val inactiveNoPhotos = PhotoSlideshowLogic.resolveEffectiveConfig(
            enabled = true,
            availableUris = emptyList(),
            redNightMode = false,
            powerSaver = false,
            kenBurnsEnabled = true,
            intervalSeconds = 15,
        )
        assertFalse(inactiveNoPhotos.isActive)
        assertFalse(inactiveNoPhotos.kenBurnsActive)

        val inactiveDisabled = PhotoSlideshowLogic.resolveEffectiveConfig(
            enabled = false,
            availableUris = listOf("content://media/1"),
            redNightMode = false,
            powerSaver = false,
            kenBurnsEnabled = true,
            intervalSeconds = 1,
        )
        assertFalse(inactiveDisabled.isActive)
        assertEquals(5, inactiveDisabled.intervalSeconds)
    }
}
