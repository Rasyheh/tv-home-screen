package com.rabuaysheh.tvcozyui.prayer

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.util.TimeZone

/** The TV's zone setting must not change anything: we always use Asia/Riyadh. */
class ZoneSafetyTest {
    private val original: TimeZone = TimeZone.getDefault()

    @After fun restore() = TimeZone.setDefault(original)

    private fun snapshot(): List<Any> {
        val calc = PrayerTimesCalculator()
        val dates = listOf("2026-02-18", "2026-06-21", "2026-11-28").map(LocalDate::parse)
        val now = java.time.Instant.parse("2026-11-28T21:30:00Z") // 00:30 on 29 Nov in Riyadh
        return dates.map { calc.timesFor(it) } + calc.nextPrayer(now)
    }

    @Test
    fun defaultZoneDoesNotMatter() {
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Riyadh"))
        val reference = snapshot()
        for (id in listOf("UTC", "America/New_York", "Pacific/Kiritimati")) {
            TimeZone.setDefault(TimeZone.getTimeZone(id))
            assertEquals("default zone $id", reference, snapshot())
        }
    }
}
