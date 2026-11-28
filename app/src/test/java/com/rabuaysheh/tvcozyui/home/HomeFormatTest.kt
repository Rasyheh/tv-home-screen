package com.rabuaysheh.tvcozyui.home

import com.rabuaysheh.tvcozyui.prayer.Prayer
import com.rabuaysheh.tvcozyui.prayer.PrayerTimesCalculator
import com.rabuaysheh.tvcozyui.prayer.Riyadh
import com.rabuaysheh.tvcozyui.rows.monogram
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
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

class PrayerStripTest {
    private val calc = PrayerTimesCalculator()
    private val date = LocalDate.of(2026, 11, 28)
    private val day = calc.timesFor(date)

    private fun stripAt(time: ZonedDateTime) = PrayerStrip.build(day, calc.nextPrayer(time.toInstant()), time)

    @Test fun middayDimsPastAndMarksNext() {
        val asr = day[Prayer.ASR]
        val slots = stripAt(asr.minusMinutes(80))
        assertEquals(SlotState.PAST, slots[0].state) // Fajr
        assertEquals(SlotState.PAST, slots[1].state) // Dhuhr
        assertEquals(SlotState.NEXT, slots[2].state) // Asr
        assertEquals("بعد ١ س ٢٠ د", slots[2].countdown)
        assertEquals(SlotState.UPCOMING, slots[3].state)
        assertNull(slots[3].countdown)
    }

    @Test fun prayerMinuteArrivedMovesThePill() {
        val slots = stripAt(day[Prayer.MAGHRIB])
        assertEquals(SlotState.PAST, slots[3].state)
        assertEquals(SlotState.NEXT, slots[4].state)
    }

    @Test fun afterIshaPillIsTomorrowsFajrAndNothingDimmed() {
        val late = date.atTime(23, 0).atZone(Riyadh.ZONE)
        val slots = stripAt(late)
        val tomorrowFajr = calc.timesFor(date.plusDays(1))[Prayer.FAJR]
        assertEquals(SlotState.NEXT, slots[0].state)
        assertEquals(HomeFormat.clock(tomorrowFajr.toLocalTime()), slots[0].time)
        assertEquals(4, slots.count { it.state == SlotState.UPCOMING })
    }

    @Test fun beforeFajrNothingIsPast() {
        val early = date.atTime(1, 0).atZone(Riyadh.ZONE)
        val slots = stripAt(early)
        assertEquals(SlotState.NEXT, slots[0].state)
        assertEquals(0, slots.count { it.state == SlotState.PAST })
    }
}
