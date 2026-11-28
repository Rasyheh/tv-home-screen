package com.rabuaysheh.tvcozyui.prayer

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.LocalDate

/** Isha = Maghrib + 120 in Ramadan, + 90 otherwise (Ramadan 1447 = 18 Feb – 19 Mar 2026). */
class RamadanIshaTest {
    private val calc = PrayerTimesCalculator()

    private fun ishaGap(date: String): Long {
        val day = calc.timesFor(LocalDate.parse(date))
        return Duration.between(day[Prayer.MAGHRIB], day[Prayer.ISHA]).toMinutes()
    }

    @Test fun lastDayOfShabanIs90() = assertEquals(90, ishaGap("2026-02-17"))
    @Test fun firstDayOfRamadanIs120() = assertEquals(120, ishaGap("2026-02-18"))
    @Test fun midRamadanIs120() = assertEquals(120, ishaGap("2026-03-10"))
    @Test fun lastDayOfRamadanIs120() = assertEquals(120, ishaGap("2026-03-19"))
    @Test fun firstDayOfShawwalIs90() = assertEquals(90, ishaGap("2026-03-20"))
    @Test fun ramadan1448Is120() = assertEquals(120, ishaGap("2027-02-20"))

    @Test
    fun ramadanFlag() {
        assertEquals(false, calc.timesFor(LocalDate.parse("2026-02-17")).isRamadan)
        assertEquals(true, calc.timesFor(LocalDate.parse("2026-02-18")).isRamadan)
        assertEquals(true, calc.timesFor(LocalDate.parse("2026-03-19")).isRamadan)
        assertEquals(false, calc.timesFor(LocalDate.parse("2026-03-20")).isRamadan)
    }
}
