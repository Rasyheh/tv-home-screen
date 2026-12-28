package com.rabuaysheh.tvcozyui.calendar

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

/** Month and week grids, Sunday first, and the moves the Previous / Next / picker buttons make. */
object CalendarGrid {
    fun startOfWeek(date: LocalDate): LocalDate =
        date.with(TemporalAdjusters.previousOrSame(FamilyRules.WEEK_START))

    /** The 7 days of [date]'s week, Sunday to Saturday. */
    fun week(date: LocalDate): List<LocalDate> {
        val first = startOfWeek(date)
        return List(7) { first.plusDays(it.toLong()) }
    }

    /** Whole weeks covering [month]: 4 to 6 rows of 7, with the neighbours' days at both ends. */
    fun month(month: YearMonth): List<LocalDate> {
        val first = startOfWeek(month.atDay(1))
        val last = startOfWeek(month.atEndOfMonth()).plusDays(6)
        return generateSequence(first) { it.plusDays(1) }.takeWhile { !it.isAfter(last) }.toList()
    }

    fun rows(month: YearMonth): Int = month(month).size / 7

    /** The same day in another month, or that month's last day if it's shorter (31 Jan → 28 Feb). */
    fun sameDayIn(date: LocalDate, month: YearMonth): LocalDate =
        month.atDay(minOf(date.dayOfMonth, month.lengthOfMonth()))

    /** Previous / Next: a week in week view, a month in month view. Stays inside 1900–2100. */
    fun step(date: LocalDate, weekView: Boolean, by: Int): LocalDate {
        val moved = if (weekView) date.plusWeeks(by.toLong()) else sameDayIn(date, YearMonth.from(date).plusMonths(by.toLong()))
        return clamp(moved, date)
    }

    /** The picker: a year ±1 / ±10, keeping the month and (where it exists) the day. */
    fun stepYear(date: LocalDate, by: Int): LocalDate {
        val year = (date.year + by).coerceIn(FamilyRules.YEAR_MIN, FamilyRules.YEAR_MAX)
        return sameDayIn(date, YearMonth.of(year, date.month))
    }

    fun inRange(date: LocalDate): Boolean = date.year in FamilyRules.YEAR_MIN..FamilyRules.YEAR_MAX

    private fun clamp(date: LocalDate, fallback: LocalDate): LocalDate = if (inRange(date)) date else fallback
}

/** The next few events from now, for the Home chip. Today's all-day events count as "now", so they're skipped. */
object Upcoming {
    fun next(snapshot: CalendarSnapshot, now: LocalDateTime, count: Int = 3): List<DayEvent> =
        snapshot.events
            .asSequence()
            .filter { e ->
                when {
                    e.date.isBefore(now.toLocalDate()) -> false
                    e.date == now.toLocalDate() -> e.time != null && e.time.isAfter(now.toLocalTime())
                    else -> true
                }
            }
            .sortedWith(compareBy<DayEvent> { it.date }.then(CalendarSnapshot.EVENT_ORDER))
            .distinctBy { it.id to it.calendarId }
            .take(count)
            .toList()

    /** "Today" ("Tonight" from 5 PM), "Tomorrow", "Wed", or "Wed 7 Jan" when it's more than 6 days away. */
    fun dayLabel(date: LocalDate, today: LocalDate, time: java.time.LocalTime? = null): String {
        val days = java.time.temporal.ChronoUnit.DAYS.between(today, date)
        val weekday = DAY_NAMES[date.dayOfWeek.value - 1]
        return when {
            days == 0L -> if (time != null && time.hour >= 17) "Tonight" else "Today"
            days == 1L -> "Tomorrow"
            days in 2..6 -> weekday
            else -> "$weekday ${date.dayOfMonth} ${MONTH_NAMES[date.monthValue - 1]}"
        }
    }

    private val DAY_NAMES = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    private val MONTH_NAMES = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
}
