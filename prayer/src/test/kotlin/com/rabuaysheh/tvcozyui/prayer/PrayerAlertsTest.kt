package com.rabuaysheh.tvcozyui.prayer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime

class PrayerAlertsTest {
    private val calc = PrayerTimesCalculator()
    private val all = Prayer.entries.toSet()

    private fun riyadh(text: String): Instant = LocalDateTime.parse(text).atZone(Riyadh.ZONE).toInstant()

    // Sat 28 Nov 2026: Fajr 04:57, Dhuhr 11:42, Asr 14:44, Maghrib 17:04, Isha 18:34.

    @Test
    fun nextAlertIsNextPrayerWhenAllOn() {
        val next = PrayerAlerts.nextAlert(calc, riyadh("2026-11-28T13:00:00"), all)!!
        assertEquals(Prayer.ASR, next.prayer)
        assertEquals(calc.timesFor(LocalDate.parse("2026-11-28"))[Prayer.ASR], next.time)
    }

    @Test
    fun skipsDisabledPrayers() {
        val next = PrayerAlerts.nextAlert(calc, riyadh("2026-11-28T13:00:00"), setOf(Prayer.ISHA))!!
        assertEquals(Prayer.ISHA, next.prayer)
        assertEquals(LocalDate.parse("2026-11-28"), next.time.toLocalDate())
    }

    @Test
    fun afterIshaGoesToTomorrowsFajr() {
        val next = PrayerAlerts.nextAlert(calc, riyadh("2026-11-28T20:00:00"), all)!!
        assertEquals(Prayer.FAJR, next.prayer)
        assertEquals(LocalDate.parse("2026-11-29"), next.time.toLocalDate())
    }

    @Test
    fun onlyFajrOnAfterFajrIsTomorrow() {
        val next = PrayerAlerts.nextAlert(calc, riyadh("2026-11-28T06:00:00"), setOf(Prayer.FAJR))!!
        assertEquals(LocalDate.parse("2026-11-29"), next.time.toLocalDate())
    }

    @Test
    fun exactlyAtPrayerTimeCountsAsPassed() {
        val asr = calc.timesFor(LocalDate.parse("2026-11-28"))[Prayer.ASR].toInstant()
        assertEquals(Prayer.MAGHRIB, PrayerAlerts.nextAlert(calc, asr, all)!!.prayer)
    }

    @Test
    fun nothingEnabledMeansNoAlarm() {
        assertNull(PrayerAlerts.nextAlert(calc, riyadh("2026-11-28T13:00:00"), emptySet()))
    }

    @Test
    fun ramadanIshaIsTwoHoursAfterMaghrib() {
        // 1 Mar 2026 is in Ramadan 1447.
        val next = PrayerAlerts.nextAlert(calc, riyadh("2026-03-01T13:00:00"), setOf(Prayer.ISHA))!!
        val maghrib = calc.timesFor(LocalDate.parse("2026-03-01"))[Prayer.MAGHRIB]
        assertEquals(maghrib.plusMinutes(120), next.time)
    }

    @Test
    fun latestPrayerForTestAlert() {
        assertEquals(Prayer.DHUHR, PrayerAlerts.latest(calc, riyadh("2026-11-28T13:00:00")).prayer)
        val beforeFajr = PrayerAlerts.latest(calc, riyadh("2026-11-28T03:00:00"))
        assertEquals(Prayer.ISHA, beforeFajr.prayer)
        assertEquals(LocalDate.parse("2026-11-27"), beforeFajr.time.toLocalDate())
    }

    @Test
    fun lateAlarmsAreDropped() {
        val t = riyadh("2026-11-28T18:34:00")
        assertFalse(PrayerAlerts.isTooLate(t, t.plusSeconds(30)))
        assertFalse(PrayerAlerts.isTooLate(t, t.plusSeconds(600)))
        assertTrue(PrayerAlerts.isTooLate(t, t.plusSeconds(601)))
    }

    @Test
    fun cardText() {
        val isha = calc.timesFor(LocalDate.parse("2026-11-28"))[Prayer.ISHA]
        val text = AlertText.of(Prayer.ISHA, isha)
        assertEquals("حان الآن وقت صلاة العشاء", text.title)
        assertEquals("It's time for Isha · 6:34 PM · Riyadh", text.subtitle)
    }

    @Test
    fun fridayDhuhrIsJumuah() {
        val friday = calc.timesFor(LocalDate.parse("2026-11-27"))
        val text = AlertText.of(Prayer.DHUHR, friday[Prayer.DHUHR])
        assertEquals("حان الآن وقت صلاة الجمعة", text.title)
        assertTrue(text.subtitle.startsWith("It's time for Jumu'ah · 11:"))
        assertTrue(text.subtitle.endsWith(" AM · Riyadh"))
        // Other Friday prayers keep their names; Saturday's Dhuhr is plain Dhuhr.
        assertEquals("حان الآن وقت صلاة العصر", AlertText.of(Prayer.ASR, friday[Prayer.ASR]).title)
        val saturday = calc.timesFor(LocalDate.parse("2026-11-28"))[Prayer.DHUHR]
        assertEquals("حان الآن وقت صلاة الظهر", AlertText.of(Prayer.DHUHR, saturday).title)
    }

    @Test
    fun noonAndMidnightClock() {
        val noon = LocalDateTime.parse("2026-11-28T12:05:00").atZone(Riyadh.ZONE)
        assertTrue(AlertText.of(Prayer.DHUHR, noon).subtitle.contains("12:05 PM"))
        val fajr = LocalDateTime.parse("2026-11-28T04:57:00").atZone(Riyadh.ZONE)
        assertTrue(AlertText.of(Prayer.FAJR, fajr).subtitle.contains("4:57 AM"))
    }

    @Test
    fun adhanFileChoice() {
        assertEquals(AdhanFiles.FAJR, AdhanFiles.pick(Prayer.FAJR, hasFajr = true, hasMain = true))
        assertEquals(AdhanFiles.MAIN, AdhanFiles.pick(Prayer.ASR, hasFajr = true, hasMain = true))
        // Only one file: it plays for all five.
        assertEquals(AdhanFiles.MAIN, AdhanFiles.pick(Prayer.FAJR, hasFajr = false, hasMain = true))
        assertEquals(AdhanFiles.FAJR, AdhanFiles.pick(Prayer.ISHA, hasFajr = true, hasMain = false))
        // None: button hidden.
        assertNull(AdhanFiles.pick(Prayer.MAGHRIB, hasFajr = false, hasMain = false))
    }

    @Test
    fun adhanPlanAutoPlaysOnlyWhenSwitchedOnAndAFileExists() {
        // All switches on (the default): Fajr plays its own file by itself.
        assertEquals(AdhanPlan(AdhanFiles.FAJR, autoPlay = true), AdhanPlan.of(Prayer.FAJR, all, hasFajr = true, hasMain = true))
        assertEquals(AdhanPlan(AdhanFiles.MAIN, autoPlay = true), AdhanPlan.of(Prayer.ISHA, all, hasFajr = true, hasMain = true))
        // No Fajr file: Fajr falls back to adhan.mp3, still automatic.
        assertEquals(AdhanPlan(AdhanFiles.MAIN, autoPlay = true), AdhanPlan.of(Prayer.FAJR, all, hasFajr = false, hasMain = true))
        // Switched off for Asr: the card opens with the Play Adhan button instead.
        assertEquals(AdhanPlan(AdhanFiles.MAIN, autoPlay = false), AdhanPlan.of(Prayer.ASR, all - Prayer.ASR, hasFajr = true, hasMain = true))
        // No file at all: card only, never auto.
        assertEquals(AdhanPlan(null, autoPlay = false), AdhanPlan.of(Prayer.DHUHR, all, hasFajr = false, hasMain = false))
    }

    @Test
    fun adhanCountdownLabel() {
        assertEquals("3:12", AdhanCountdown.label(191_200))
        assertEquals("3:12", AdhanCountdown.label(192_000))
        assertEquals("0:01", AdhanCountdown.label(1))
        assertEquals("0:00", AdhanCountdown.label(0))
        assertEquals("0:00", AdhanCountdown.label(-500))
        assertEquals("10:05", AdhanCountdown.label(605_000))
    }
}
