package com.rabuaysheh.tvcozyui.home

import com.rabuaysheh.tvcozyui.rows.monogram
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalTime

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
