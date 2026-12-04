package com.rabuaysheh.tvcozyui.home

import com.rabuaysheh.tvcozyui.rows.monogram
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.ZonedDateTime

class HomeFormatTest {
    @Test fun greetingSwitchesAtNoon() {
        assertEquals("Good morning, family", HomeFormat.greeting(LocalTime.of(11, 59)).english)
        assertEquals("صباح الخير", HomeFormat.greeting(LocalTime.of(0, 0)).arabic)
        assertEquals("Good evening, family", HomeFormat.greeting(LocalTime.of(12, 0)).english)
        assertEquals("مساء الخير", HomeFormat.greeting(LocalTime.of(23, 30)).arabic)
    }

    @Test fun twelveHourClock() {
        assertEquals("12:07", HomeFormat.clock(LocalTime.of(0, 7)))
        assertEquals("5:52", HomeFormat.clock(LocalTime.of(17, 52)))
        assertEquals("12:00", HomeFormat.clock(LocalTime.of(12, 0)))
        assertEquals("9:05", HomeFormat.clock(LocalTime.of(9, 5)))
        assertEquals("AM", HomeFormat.amPm(LocalTime.of(11, 59)))
        assertEquals("PM", HomeFormat.amPm(LocalTime.of(12, 0)))
    }

    @Test fun monogramIsFirstLatinLetterOrDigit() {
        assertEquals("O", monogram("OSN+"))
        assertEquals("Y", monogram("youtube"))
        assertEquals("H", monogram("HDMI 1"))
        assertEquals("ش", monogram("شاهد"))
    }
}

class DateLineTest {
    @Test fun fourthOfDecember2026() {
        val d = LocalDate.of(2026, 12, 4)
        assertEquals("٢٤ جمادى الآخرة ١٤٤٨", DateLine.hijri(d))
        assertEquals("Fri 4 Dec 2026", DateLine.gregorian(d))
    }

    @Test fun firstOfRamadan1447() {
        assertEquals("١ رمضان ١٤٤٧", DateLine.hijri(LocalDate.of(2026, 2, 18)))
        assertEquals("Wed 18 Feb 2026", DateLine.gregorian(LocalDate.of(2026, 2, 18)))
    }

    @Test fun monthNamesAndDigits() {
        assertEquals("Sun 1 Mar 2026", DateLine.gregorian(LocalDate.of(2026, 3, 1)))
        assertEquals("Thu 31 Dec 2026", DateLine.gregorian(LocalDate.of(2026, 12, 31)))
        val h = DateLine.hijri(LocalDate.of(2026, 12, 4))!!
        assert(h.none { it in '0'..'9' }) { "Hijri date must use Arabic-Indic digits: $h" }
    }

    @Test fun dateFollowsRiyadhMidnight() {
        // 21:30 UTC on 4 Dec is 00:30 on 5 Dec in Riyadh (UTC+3).
        val late = ZonedDateTime.of(2026, 12, 4, 21, 30, 0, 0, ZoneOffset.UTC)
        assertEquals(LocalDate.of(2026, 12, 5), DateLine.riyadhDate(late))
        val before = ZonedDateTime.of(2026, 12, 4, 20, 59, 0, 0, ZoneOffset.UTC)
        assertEquals(LocalDate.of(2026, 12, 4), DateLine.riyadhDate(before))
    }

    @Test fun outsideTheUmmAlQuraTableIsNull() {
        assertEquals(null, DateLine.hijri(LocalDate.of(1800, 1, 1)))
    }
}
