package com.dedio.dailypulse.clock

import org.junit.Assert.assertEquals
import org.junit.Test

class ClockViewportSizeTest {
    @Test
    fun portraitViewportUsesFullWidthAndCommonAspectRatio() {
        val size = clockViewportSize(maxWidth = 360f, maxHeight = 300f)
        assertEquals(360f, size.width, 0.001f)
        assertEquals(360f / 1.72f, size.height, 0.001f)
    }

    @Test
    fun landscapeViewportFitsHeightWithoutChangingAspectRatio() {
        val size = clockViewportSize(maxWidth = 1_000f, maxHeight = 280f)
        assertEquals(481.6f, size.width, 0.01f)
        assertEquals(280f, size.height, 0.01f)
    }

    @Test
    fun invalidConstraintsProduceFiniteZeroSize() {
        val size = clockViewportSize(maxWidth = -1f, maxHeight = Float.NaN)
        assertEquals(0f, size.width, 0.001f)
        assertEquals(0f, size.height, 0.001f)
    }
}
