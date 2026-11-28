package com.rabuaysheh.tvcozyui.prayer

import org.junit.Assert.assertEquals
import org.junit.Test

class PrayerTimesCalculatorTest {
    @Test
    fun defaultsToRiyadh() {
        val calc = PrayerTimesCalculator()
        assertEquals(24.7136, calc.latitude, 0.0)
        assertEquals(46.6753, calc.longitude, 0.0)
        assertEquals("Asia/Riyadh", calc.zone.id)
    }
}
