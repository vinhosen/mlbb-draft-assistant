package com.mlbb.draft

import com.mlbb.draft.data.OverlayPreferencesMath
import org.junit.Assert.assertEquals
import org.junit.Test

class OverlayPreferencesTest {
    @Test
    fun opacityIsClampedWithinTacticalBounds() {
        assertEquals(0.30f, OverlayPreferencesMath.clampOpacity(0.05f), 0.001f)
        assertEquals(1.00f, OverlayPreferencesMath.clampOpacity(1.50f), 0.001f)
        assertEquals(0.75f, OverlayPreferencesMath.clampOpacity(0.75f), 0.001f)
    }

    @Test
    fun overlaySizeEnforcesMinimumAndMaximumBounds() {
        val (minW, minH) = OverlayPreferencesMath.clampSize(100f, 100f, 800f, 500f)
        assertEquals(320f, minW, 0.001f)
        assertEquals(240f, minH, 0.001f)

        val (maxW, maxH) = OverlayPreferencesMath.clampSize(1200f, 900f, 800f, 500f)
        assertEquals(800f, maxW, 0.001f)
        assertEquals(500f, maxH, 0.001f)
    }
}
