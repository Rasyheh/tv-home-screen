package com.rabuaysheh.tvcozyui.prayer

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime

class NextPrayerTest {
    private val calc = PrayerTimesCalculator()

    /** A Riyadh wall-clock time as an instant. */
    private fun riyadh(text: String): Instant = LocalDateTime.parse(text).atZone(Riyadh.ZONE).toInstant()

    // 28 Nov 2026: Fajr 04:57, Dhuhr 11:42, Asr 14:44, Maghrib 17:04, Isha 18:34.

    @Test
    fun betweenPrayers() {
        val next = calc.nextPrayer(riyadh("2026-11-28T13:00:00"))
        assertEquals(Prayer.ASR, next.prayer)
        assertEquals(LocalDate.parse("2026-11-28"), next.time.toLocalDate())
        assertEquals(Duration.ofMinutes(104), next.remaining)
    }

    @Test
    fun exactlyAtPrayerTimeCountsAsPassed() {
        val asr = calc.timesFor(LocalDate.parse("2026-11-28"))[Prayer.ASR].toInstant()
        assertEquals(Prayer.MAGHRIB, calc.nextPrayer(asr).prayer)
        assertEquals(Prayer.ASR, calc.nextPrayer(asr.minusSeconds(1)).prayer)
    }

    @Test
    fun afterIshaRollsToTomorrowsFajr() {
        val next = calc.nextPrayer(riyadh("2026-11-28T20:00:00"))
        assertEquals(Prayer.FAJR, next.prayer)
        assertEquals(LocalDate.parse("2026-11-29"), next.time.toLocalDate())
    }

    @Test
    fun justBeforeMidnightIsTomorrowsFajr() {
        val next = calc.nextPrayer(riyadh("2026-11-28T23:59:59"))
        assertEquals(Prayer.FAJR, next.prayer)
        assertEquals(LocalDate.parse("2026-11-29"), next.time.toLocalDate())
    }

    @Test
    fun justAfterMidnightIsTodaysFajr() {
        val next = calc.nextPrayer(riyadh("2026-11-29T00:01:00"))
        assertEquals(Prayer.FAJR, next.prayer)
        assertEquals(LocalDate.parse("2026-11-29"), next.time.toLocalDate())
        assertEquals(calc.timesFor(LocalDate.parse("2026-11-29"))[Prayer.FAJR], next.time)
    }

    @Test
    fun yearRollover() {
        val next = calc.nextPrayer(riyadh("2026-12-31T22:00:00"))
        assertEquals(Prayer.FAJR, next.prayer)
        assertEquals(LocalDate.parse("2027-01-01"), next.time.toLocalDate())
    }

    @Test
    fun timesAreInRiyadhZone() {
        val day = calc.timesFor(LocalDate.parse("2026-11-28"))
        day.times.forEach {
            assertEquals(Riyadh.ZONE, it.time.zone)
            assertEquals(LocalDate.parse("2026-11-28"), it.time.toLocalDate())
        }
        assertEquals(Prayer.entries, day.times.map { it.prayer })
    }
}
