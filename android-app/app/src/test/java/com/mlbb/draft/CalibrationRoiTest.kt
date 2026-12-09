package com.mlbb.draft

import com.mlbb.draft.capture.CalibrationRoiDefaults
import com.mlbb.draft.capture.RoiBox
import com.mlbb.draft.data.TeamSide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalibrationRoiTest {
    @Test
    fun defaultBoxesCoverTenPicksAndTenBansWithinNormalizedBounds() {
        val defaults = CalibrationRoiDefaults.defaultBoxes()
        assertEquals(20, defaults.size)
        assertEquals(5, defaults.count { it.team == TeamSide.Ally })
        assertEquals(5, defaults.count { it.team == TeamSide.Enemy })
        assertEquals(10, defaults.count { it.team == TeamSide.Ban })

        defaults.forEach { box ->
            assertTrue(box.left in 0.0f..1.0f)
            assertTrue(box.top in 0.0f..1.0f)
            assertTrue(box.right > box.left && box.right <= 1.0f)
            assertTrue(box.bottom > box.top && box.bottom <= 1.0f)
        }
    }

    @Test
    fun clampedRoiPreventsOutOfBoundsAndZeroArea() {
        val raw = RoiBox("TEST", TeamSide.Ally, 0, -0.5f, 1.2f, -0.4f, 1.3f).clamped()
        assertTrue(raw.left >= 0.0f)
        assertTrue(raw.right > raw.left && raw.right <= 1.0f)
        assertTrue(raw.bottom > raw.top && raw.bottom <= 1.0f)
    }
}
