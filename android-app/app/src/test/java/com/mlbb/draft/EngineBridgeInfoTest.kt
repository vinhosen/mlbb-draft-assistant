package com.mlbb.draft

import org.junit.Assert.assertEquals
import org.junit.Test

class EngineBridgeInfoTest {
    @Test
    fun formatVersionAndStatusMatchContract() {
        val snapshot = EngineBridgeSnapshot(
            version = "0.1.0-alpha",
            active = false,
            slotsFilled = 0,
            nativeLoaded = true
        )

        assertEquals("Engine Version: 0.1.0-alpha", EngineBridgeInfo.formatVersionLine(snapshot))
        assertEquals("Slots Filled: 0 / Active: false", EngineBridgeInfo.formatStatusLine(snapshot))
    }
}
