package com.rabuaysheh.tvcozyui.calendar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth

class EventDaysTest {
    @Test fun allDayEndIsTheDayAfter() {
        val days = EventDays.expand(RawEvent("a", "c", "Trip to AlUla", startDate = "2027-01-07", endDate = "2027-01-10"))
        assertEquals(listOf(LocalDate.of(2027, 1, 7), LocalDate.of(2027, 1, 8), LocalDate.of(2027, 1, 9)), days.map { it.date })
        assertTrue(days.all { it.time == null })
    }

    @Test fun oneDayAllDayEvent() {
        val days = EventDays.expand(RawEvent("b", "c", "Birthday", startDate = "2027-01-02", endDate = "2027-01-03"))
        assertEquals(listOf(LocalDate.of(2027, 1, 2)), days.map { it.date })
    }

    @Test fun timedEventInRiyadhTime() {
        // 14:00 UTC is 17:00 in Riyadh.
        val d = EventDays.expand(RawEvent("c", "c", "Dentist", startDateTime = "2026-12-29T14:00:00Z", endDateTime = "2026-12-29T14:30:00Z")).single()
        assertEquals(LocalDate.of(2026, 12, 29), d.date)
        assertEquals(LocalTime.of(17, 0), d.time)
    }

    @Test fun lateUtcEventMovesToTheNextRiyadhDay() {
        val d = EventDays.expand(RawEvent("d", "c", "Late", startDateTime = "2026-12-29T22:30:00Z", endDateTime = "2026-12-29T23:00:00Z")).first()
        assertEquals(LocalDate.of(2026, 12, 30), d.date)
        assertEquals(LocalTime.of(1, 30), d.time)
    }

    @Test fun overnightEventShowsOnBothDaysTimeOnlyOnTheFirst() {
        val days = EventDays.expand(RawEvent("e", "c", "Camping", startDateTime = "2026-12-31T20:00:00+03:00", endDateTime = "2027-01-01T10:00:00+03:00"))
        assertEquals(2, days.size)
        assertEquals(LocalTime.of(20, 0), days[0].time)
        assertNull(days[1].time)
    }

    @Test fun endingAtMidnightStaysOnOneDay() {
        val days = EventDays.expand(RawEvent("f", "c", "Party", startDateTime = "2026-12-31T21:00:00+03:00", endDateTime = "2027-01-01T00:00:00+03:00"))
        assertEquals(listOf(LocalDate.of(2026, 12, 31)), days.map { it.date })
    }

    @Test fun cancelledAndBrokenEventsAreDropped() {
        assertTrue(EventDays.expand(RawEvent("g", "c", "x", startDate = "2026-12-01", cancelled = true)).isEmpty())
        assertTrue(EventDays.expand(RawEvent("h", "c", "x", startDateTime = "not a date")).isEmpty())
    }

    @Test fun emptyTitleGetsAPlaceholder() {
        assertEquals("(No title)", EventDays.expand(RawEvent("i", "c", "  ", startDate = "2026-12-01")).single().title)
    }

    @Test fun veryLongEventsAreCapped() {
        val days = EventDays.expand(RawEvent("j", "c", "Forever", startDate = "2026-01-01", endDate = "2030-01-01"))
        assertEquals(EventDays.MAX_DAYS, days.size)
    }
}

class CalendarGridTest {
    @Test fun weeksStartOnSunday() {
        val week = CalendarGrid.week(LocalDate.of(2026, 12, 28)) // a Monday
        assertEquals(LocalDate.of(2026, 12, 27), week.first())
        assertEquals(DayOfWeek.SUNDAY, week.first().dayOfWeek)
        assertEquals(DayOfWeek.SATURDAY, week.last().dayOfWeek)
    }

    @Test fun december2026HasFiveRows() {
        val grid = CalendarGrid.month(YearMonth.of(2026, 12))
        assertEquals(35, grid.size)
        assertEquals(LocalDate.of(2026, 11, 29), grid.first())
        assertEquals(LocalDate.of(2027, 1, 2), grid.last())
    }

    @Test fun aMonthCanNeedSixRows() {
        // 1 Aug 2026 is a Saturday, so August spreads over 6 weeks.
        assertEquals(6, CalendarGrid.rows(YearMonth.of(2026, 8)))
    }

    @Test fun weekendIsFridayAndSaturday() {
        assertTrue(FamilyRules.isWeekend(LocalDate.of(2027, 1, 1))) // Friday
        assertTrue(FamilyRules.isWeekend(LocalDate.of(2027, 1, 2))) // Saturday
        assertTrue(!FamilyRules.isWeekend(LocalDate.of(2027, 1, 3))) // Sunday
    }

    @Test fun nextMonthKeepsTheDayOrTakesTheLast() {
        assertEquals(LocalDate.of(2027, 2, 28), CalendarGrid.step(LocalDate.of(2027, 1, 31), weekView = false, by = 1))
        assertEquals(LocalDate.of(2026, 11, 28), CalendarGrid.step(LocalDate.of(2026, 12, 28), weekView = false, by = -1))
        assertEquals(LocalDate.of(2027, 1, 4), CalendarGrid.step(LocalDate.of(2026, 12, 28), weekView = true, by = 1))
    }

    @Test fun pickerStaysInside1900To2100() {
        assertEquals(1900, CalendarGrid.stepYear(LocalDate.of(1905, 3, 1), -10).year)
        assertEquals(2100, CalendarGrid.stepYear(LocalDate.of(2096, 3, 1), 10).year)
        assertEquals(LocalDate.of(2027, 2, 28), CalendarGrid.stepYear(LocalDate.of(2028, 2, 29), -1))
        assertEquals(LocalDate.of(1900, 1, 3), CalendarGrid.step(LocalDate.of(1900, 1, 3), weekView = true, by = -1))
    }
}

class UpcomingTest {
    private val snapshot = CalendarSnapshot(
        Instant.EPOCH, emptyList(),
        listOf(
            DayEvent("bill", "dad", "Pay internet bill", LocalDate.of(2026, 12, 28), null),
            DayEvent("dinner", "fam", "Family dinner", LocalDate.of(2026, 12, 28), LocalTime.of(20, 0)),
            DayEvent("late", "fam", "Late film", LocalDate.of(2026, 12, 28), LocalTime.of(22, 30)),
            DayEvent("dentist", "kids", "Dentist", LocalDate.of(2026, 12, 29), LocalTime.of(17, 0)),
            DayEvent("trip", "fam", "Trip", LocalDate.of(2027, 1, 7), null),
            DayEvent("trip", "fam", "Trip", LocalDate.of(2027, 1, 8), null),
            DayEvent("old", "fam", "Old", LocalDate.of(2026, 12, 1), LocalTime.of(9, 0)),
        ),
    )

    @Test fun skipsWhatHasStartedAndRepeatsOfLongEvents() {
        val next = Upcoming.next(snapshot, LocalDateTime.of(2026, 12, 28, 21, 45), count = 5)
        assertEquals(listOf("late", "dentist", "trip"), next.map { it.id })
    }

    @Test fun dayLabels() {
        val today = LocalDate.of(2026, 12, 28)
        assertEquals("Tonight", Upcoming.dayLabel(today, today, LocalTime.of(22, 30)))
        assertEquals("Today", Upcoming.dayLabel(today, today, LocalTime.of(9, 0)))
        assertEquals("Tomorrow", Upcoming.dayLabel(today.plusDays(1), today))
        assertEquals("Wed", Upcoming.dayLabel(today.plusDays(2), today))
        assertEquals("Thu 7 Jan", Upcoming.dayLabel(LocalDate.of(2027, 1, 7), today))
    }

    @Test fun eventsOfADayAreAllDayFirstThenByTime() {
        assertEquals(listOf("bill", "dinner", "late"), snapshot.on(LocalDate.of(2026, 12, 28)).map { it.id })
    }
}

class SnapshotCodecTest {
    @Test fun roundTripKeepsEverythingIncludingAwkwardText() {
        val s = CalendarSnapshot(
            Instant.ofEpochMilli(1_798_484_000_000),
            listOf(FamilyCalendar("dad@group.calendar.google.com", "بابا", 0xFF4986E7)),
            listOf(
                DayEvent("1", "dad@group.calendar.google.com", "عيد ميلاد جدتي", LocalDate.of(2027, 1, 2), null),
                DayEvent("2\t", "dad@group.calendar.google.com", "Tab\there, new\nline, back\\slash", LocalDate.of(2026, 12, 29), LocalTime.of(17, 0)),
            ),
        )
        assertEquals(s, SnapshotCodec.decode(SnapshotCodec.encode(s)))
    }

    @Test fun damagedFilesReadAsNull() {
        assertNull(SnapshotCodec.decode(""))
        assertNull(SnapshotCodec.decode("v1\nupdated\tnope\n"))
        assertNull(SnapshotCodec.decode("v9\n"))
    }
}
