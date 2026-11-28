package com.rabuaysheh.tvcozyui.prayer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.abs

/** Every day of 2026 against the official Umm al-Qura calendar (see the CSV header for the source). */
class FullYearTest {
    private val calc = PrayerTimesCalculator()

    private val rows: List<List<String>> =
        javaClass.getResourceAsStream("/umm-al-qura-riyadh-2026.csv")!!.bufferedReader(Charsets.UTF_8)
            .readLines().filter { it.isNotBlank() && !it.startsWith("#") }.map { it.split(",") }

    @Test
    fun everyDayWithinOneMinuteAndMostlyExact() {
        assertEquals(365, rows.size)
        val exact = IntArray(Prayer.entries.size)
        val failures = mutableListOf<String>()
        for (row in rows) {
            val date = LocalDate.parse(row[0])
            val ours = calc.timesFor(date)
            assertEquals("Ramadan flag on $date", row[1] == "9", ours.isRamadan)
            Prayer.entries.forEachIndexed { i, prayer ->
                val diff = Duration.between(LocalTime.parse(row[2 + i]), ours[prayer].toLocalTime()).toMinutes()
                if (diff == 0L) exact[i]++
                if (abs(diff) > 1) failures += "$date ${prayer.english}: official ${row[2 + i]}, ours ${ours[prayer].toLocalTime()}"
            }
        }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
        // Dhuhr, Maghrib and Isha follow the sun's transit/setting directly; they should be exact almost always.
        for (prayer in listOf(Prayer.DHUHR, Prayer.MAGHRIB, Prayer.ISHA)) {
            val share = exact[prayer.ordinal] / rows.size.toDouble()
            assertTrue("${prayer.english} exact on only ${(share * 100).toInt()}% of days", share >= 0.9)
        }
    }
}
