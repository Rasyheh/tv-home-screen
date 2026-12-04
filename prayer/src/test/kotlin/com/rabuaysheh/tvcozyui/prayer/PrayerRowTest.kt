package com.rabuaysheh.tvcozyui.prayer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime

class PrayerRowTest {
    private val calc = PrayerTimesCalculator()
    // A Saturday, so no Jumu'ah unless a test asks for it.
    private val date = LocalDate.of(2026, 11, 28)
    private val day = calc.timesFor(date)

    private fun rowAt(time: ZonedDateTime) = PrayerRow.build(calc, time)
    private fun states(time: ZonedDateTime) = rowAt(time).map { it.state }

    @Test fun maghribIsNowAndIshaNextWithCountdown() {
        val t = day[Prayer.MAGHRIB].plusMinutes(10)
        val row = rowAt(t)
        assertEquals(listOf(RowState.DONE, RowState.DONE, RowState.DONE, RowState.NOW, RowState.NEXT), row.map { it.state })
        assertEquals(Duration.between(t, day[Prayer.ISHA]), row[4].remaining)
        assertNull(row[3].remaining)
        assertEquals(day[Prayer.MAGHRIB], row[3].time)
    }

    @Test fun fajrStaysNowFromSunriseUntilDhuhr() {
        val t = day.sunrise.plusMinutes(30)
        assertEquals(listOf(RowState.NOW, RowState.NEXT, RowState.LATER, RowState.LATER, RowState.LATER), states(t))
    }

    @Test fun theMomentAsrArrivesItIsNow() {
        assertEquals(listOf(RowState.DONE, RowState.DONE, RowState.NOW, RowState.NEXT, RowState.LATER), states(day[Prayer.ASR]))
    }

    @Test fun afterIshaTomorrowsFajrIsNext() {
        val t = day[Prayer.ISHA].plusMinutes(60)
        val row = rowAt(t)
        assertEquals(listOf(RowState.NEXT, RowState.DONE, RowState.DONE, RowState.DONE, RowState.NOW), row.map { it.state })
        val tomorrowFajr = calc.timesFor(date.plusDays(1))[Prayer.FAJR]
        assertEquals(tomorrowFajr, row[0].time)
        assertEquals(Duration.between(t, tomorrowFajr), row[0].remaining)
    }

    @Test fun afterMidnightLastNightsIshaIsStillNow() {
        val t = date.atStartOfDay(Riyadh.ZONE).plusMinutes(30)
        val row = rowAt(t)
        assertEquals(listOf(RowState.NEXT, RowState.LATER, RowState.LATER, RowState.LATER, RowState.NOW), row.map { it.state })
        assertEquals(calc.timesFor(date.minusDays(1))[Prayer.ISHA], row[4].time)
        assertEquals(day[Prayer.FAJR], row[0].time)
    }

    @Test fun exactlyOneNowAndOneNext() {
        var t = date.atStartOfDay(Riyadh.ZONE)
        while (t.toLocalDate() == date) {
            val s = states(t)
            assertEquals("at $t", 1, s.count { it == RowState.NOW })
            assertEquals("at $t", 1, s.count { it == RowState.NEXT })
            t = t.plusMinutes(17)
        }
    }

    @Test fun fridayDhuhrIsJumuah() {
        val friday = LocalDate.of(2026, 11, 27)
        val row = rowAt(calc.timesFor(friday)[Prayer.DHUHR].plusMinutes(5))
        assertTrue(row[1].isJumuah)
        assertEquals("الجمعة", row[1].arabic)
        assertEquals("Jumu'ah", row[1].english)
        assertFalse(rowAt(day[Prayer.DHUHR]).get(1).isJumuah)
    }
}

class PrayerBoxTest {
    private val calc = PrayerTimesCalculator()
    private val date = LocalDate.of(2026, 11, 28)
    private val day = calc.timesFor(date)

    @Test fun mockCaseDhuhrNowAsrNextIn21Minutes() {
        val t = day[Prayer.ASR].minusMinutes(21)
        val box = PrayerRow.box(calc, t)
        assertEquals(Prayer.DHUHR, box.now.prayer)
        assertEquals(Prayer.ASR, box.next.prayer)
        assertEquals("بعد ٢١ د", box.countdown)
        assertEquals(5, box.rows.size)
        assertEquals(Prayer.FAJR, box.rows.first().prayer)
        assertEquals(Prayer.ISHA, box.rows.last().prayer)
        assertEquals(RowState.DONE, box.rows[0].state)
    }

    @Test fun fajrIsStillNowAfterSunrise() {
        val box = PrayerRow.box(calc, day.sunrise.plusMinutes(30))
        assertEquals(Prayer.FAJR, box.now.prayer)
        assertEquals(Prayer.DHUHR, box.next.prayer)
    }

    @Test fun afterMidnightIshaIsNowAndFajrNext() {
        val box = PrayerRow.box(calc, date.atTime(1, 0).atZone(Riyadh.ZONE))
        assertEquals(Prayer.ISHA, box.now.prayer)
        assertEquals(Prayer.FAJR, box.next.prayer)
        assertEquals(calc.timesFor(date.minusDays(1))[Prayer.ISHA], box.now.time)
        assertEquals(day[Prayer.FAJR], box.next.time)
    }

    @Test fun afterIshaNextIsTomorrowsFajrWithHoursCountdown() {
        val t = date.atTime(23, 0).atZone(Riyadh.ZONE)
        val box = PrayerRow.box(calc, t)
        assertEquals(Prayer.ISHA, box.now.prayer)
        val fajr = calc.timesFor(date.plusDays(1))[Prayer.FAJR]
        assertEquals(fajr, box.next.time)
        assertEquals(Countdown.format(Duration.between(t, fajr)), box.countdown)
        assertTrue(box.countdown.contains(" س")) // hours away

    }

    @Test fun everyMinuteOfTheDayHasOneNowAndOneNext() {
        var t = date.atStartOfDay(Riyadh.ZONE)
        repeat(24 * 60) {
            val box = PrayerRow.box(calc, t)
            assertFalse(box.now.prayer == box.next.prayer)
            assertFalse(box.countdown.isEmpty())
            t = t.plusMinutes(1)
        }
    }
}
