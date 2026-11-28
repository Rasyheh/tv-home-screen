package com.rabuaysheh.tvcozyui.prayer

import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime

/**
 * Checks our times against the official Umm al-Qura calendar for Riyadh.
 *
 * Source: KACST, the service behind ummulqura.org.sa/prayer-times, fetched 2026-11-28:
 *   https://umqserv.kacst.gov.sa/api/v1/Prayer/GetPrayerByMonth?yg=2026&mg=<month>&lat=24.7136&lon=46.6753&zone=3&format=24
 * At the site's own "Riyadh" city point (24.67, 46.69) a few times differ by 1 minute; the
 * tolerance covers that. [FullYearTest] checks all 365 days of 2026 the same way.
 */
class OfficialUmmAlQuraTest {
    private val calc = PrayerTimesCalculator()

    private data class OfficialDay(
        val date: String, val hijri: String,
        val fajr: String, val dhuhr: String, val asr: String, val maghrib: String, val isha: String,
    )

    private val official = listOf(
        OfficialDay("2026-01-15", "1447-07-26", "05:18", "12:03", "15:06", "17:26", "18:56"), // winter
        OfficialDay("2026-02-18", "1447-09-01", "05:07", "12:08", "15:24", "17:50", "19:50"), // 1 Ramadan
        OfficialDay("2026-03-10", "1447-09-21", "04:50", "12:04", "15:28", "18:00", "20:00"), // 21 Ramadan
        OfficialDay("2026-03-20", "1447-10-01", "04:39", "12:01", "15:27", "18:05", "19:35"), // 1 Shawwal
        OfficialDay("2026-06-21", "1448-01-06", "03:34", "11:56", "15:17", "18:46", "20:16"), // solstice
        OfficialDay("2026-09-23", "1448-04-12", "04:25", "11:46", "15:12", "17:49", "19:19"), // equinox
        OfficialDay("2026-11-28", "1448-06-18", "04:57", "11:42", "14:44", "17:04", "18:34"), // today
    )

    @Test
    fun sevenDaysMatchOfficialCalendarWithinOneMinute() {
        val failures = mutableListOf<String>()
        for (day in official) {
            val ours = calc.timesFor(LocalDate.parse(day.date))
            val expected = mapOf(
                Prayer.FAJR to day.fajr, Prayer.DHUHR to day.dhuhr, Prayer.ASR to day.asr,
                Prayer.MAGHRIB to day.maghrib, Prayer.ISHA to day.isha,
            )
            for ((prayer, want) in expected) {
                val got = ours[prayer].toLocalTime()
                val diff = Duration.between(LocalTime.parse(want), got).toMinutes()
                if (kotlin.math.abs(diff) > 1) failures += "${day.date} ${prayer.english}: official $want, ours $got"
            }
        }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }

    @Test
    fun hijriDatesMatchOfficialCalendar() {
        for (day in official) {
            val (y, m, d) = day.hijri.split("-").map { it.toInt() }
            val h = java.time.chrono.HijrahDate.from(LocalDate.parse(day.date))
            assertTrue(
                "${day.date}: official ${day.hijri}, JDK $h",
                h.get(java.time.temporal.ChronoField.YEAR) == y &&
                    h.get(java.time.temporal.ChronoField.MONTH_OF_YEAR) == m &&
                    h.get(java.time.temporal.ChronoField.DAY_OF_MONTH) == d,
            )
        }
    }
}
