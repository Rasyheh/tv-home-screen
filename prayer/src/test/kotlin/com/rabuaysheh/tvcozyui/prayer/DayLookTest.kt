package com.rabuaysheh.tvcozyui.prayer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.ZonedDateTime

class DayLookTest {
    private val calc = PrayerTimesCalculator()

    /** Official sunrise from the KACST Umm al-Qura service, fetched 2026-11-28 (same days as OfficialUmmAlQuraTest). */
    private val officialSunrise = mapOf(
        "2026-01-15" to "06:39", "2026-02-18" to "06:25", "2026-03-10" to "06:07", "2026-03-20" to "05:57",
        "2026-06-21" to "05:04", "2026-09-23" to "05:42", "2026-11-28" to "06:18",
    )

    private fun at(date: String, time: String): ZonedDateTime =
        ZonedDateTime.of(LocalDate.parse(date), LocalTime.parse(time), Riyadh.ZONE)

    @Test
    fun sunriseMatchesOfficialCalendarWithinOneMinute() {
        val failures = officialSunrise.mapNotNull { (date, want) ->
            val got = calc.timesFor(LocalDate.parse(date)).sunrise.toLocalTime()
            val diff = Duration.between(LocalTime.parse(want), got).toMinutes()
            if (kotlin.math.abs(diff) > 1) "$date: official $want, ours $got" else null
        }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }

    @Test
    fun moodSwitchesOnTheExactMinute() {
        val day = calc.timesFor(LocalDate.parse("2026-11-28"))
        val starts = listOf(
            HouseMood.FAJR to day[Prayer.FAJR], HouseMood.MORNING to day.sunrise, HouseMood.DHUHR to day[Prayer.DHUHR],
            HouseMood.ASR to day[Prayer.ASR], HouseMood.MAGHRIB to day[Prayer.MAGHRIB], HouseMood.ISHA to day[Prayer.ISHA],
        )
        starts.forEachIndexed { i, (mood, start) ->
            assertEquals("at ${mood.english}", mood, DayLook.moodAt(calc, start))
            val before = if (i == 0) HouseMood.ISHA else starts[i - 1].first
            assertEquals("a minute before ${mood.english}", before, DayLook.moodAt(calc, start.minusMinutes(1)))
        }
    }

    @Test
    fun afterMidnightBeforeFajrIsStillIsha() {
        assertEquals(HouseMood.ISHA, DayLook.moodAt(calc, at("2026-11-29", "00:30")))
        assertEquals(HouseMood.ISHA, DayLook.moodAt(calc, at("2026-11-28", "23:59")))
    }

    @Test
    fun lookIsNightFromMaghribUntilSunrise() {
        val day = calc.timesFor(LocalDate.parse("2026-11-28"))
        assertEquals(Look.NIGHT, DayLook.lookAt(calc, day[Prayer.FAJR]))
        assertEquals(Look.NIGHT, DayLook.lookAt(calc, day.sunrise.minusMinutes(1)))
        assertEquals(Look.DAY, DayLook.lookAt(calc, day.sunrise))
        assertEquals(Look.DAY, DayLook.lookAt(calc, day[Prayer.MAGHRIB].minusMinutes(1)))
        assertEquals(Look.NIGHT, DayLook.lookAt(calc, day[Prayer.MAGHRIB]))
        assertEquals(Look.NIGHT, DayLook.lookAt(calc, at("2026-11-29", "01:00")))
    }

    @Test
    fun alwaysSettingsIgnoreTheClock() {
        assertEquals(Look.NIGHT, DayLook.lookAt(calc, at("2026-11-28", "12:00"), LookSetting.ALWAYS_NIGHT))
        assertEquals(Look.DAY, DayLook.lookAt(calc, at("2026-11-28", "22:00"), LookSetting.ALWAYS_DAY))
    }

    @Test
    fun fridayDhuhrTagSaysJumuah() {
        val friday = at("2026-11-27", "12:30")
        assertEquals("الجمعة", DayLook.tag(HouseMood.DHUHR, friday))
        assertEquals("الظهر", DayLook.tag(HouseMood.DHUHR, at("2026-11-28", "12:30")))
        assertEquals("العصر", DayLook.tag(HouseMood.ASR, friday))
    }

    @Test
    fun daylightMoodsAreMorningDhuhrAsr() {
        assertEquals(setOf(HouseMood.MORNING, HouseMood.DHUHR, HouseMood.ASR), HouseMood.entries.filter { it.isDaylight }.toSet())
    }

    @Test
    fun zoneOfTheInputDoesNotMatter() {
        val riyadh = at("2026-11-28", "12:30")
        val utc = riyadh.withZoneSameInstant(ZoneOffset.UTC)
        assertEquals(DayLook.moodAt(calc, riyadh), DayLook.moodAt(calc, utc))
        assertEquals(DayLook.lookAt(calc, riyadh), DayLook.lookAt(calc, utc))
    }
}
