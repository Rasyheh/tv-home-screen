package com.rabuaysheh.tvcozyui.home

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Ps5TileTest {
    @Test fun ps5NamesGetTheBanner() {
        listOf("PS5", "ps5", "PS 5", "PlayStation", "PlayStation 5", "PlayStation5", "My PS5").forEach {
            assertTrue(it, isPs5(it))
        }
    }

    @Test fun otherInputsKeepTheirTile() {
        listOf("HDMI 2", "Xbox", "Switch", "PS4", "Live TV", "PS55", "Apps5").forEach {
            assertFalse(it, isPs5(it))
        }
    }
}
