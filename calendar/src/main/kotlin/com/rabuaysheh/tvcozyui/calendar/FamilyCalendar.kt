package com.rabuaysheh.tvcozyui.calendar

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** The family calendar's fixed rules (Rasheed, 2026-12-28): Riyadh time, weeks start Sunday, Friday + Saturday weekend. */
object FamilyRules {
    val ZONE: ZoneId = ZoneId.of("Asia/Riyadh")
    val WEEK_START: DayOfWeek = DayOfWeek.SUNDAY
    val WEEKEND: Set<DayOfWeek> = setOf(DayOfWeek.FRIDAY, DayOfWeek.SATURDAY)
    const val YEAR_MIN = 1900
    const val YEAR_MAX = 2100

    fun isWeekend(date: LocalDate): Boolean = date.dayOfWeek in WEEKEND
}

/**
 * One person's Google calendar (one calendar per person, each with its own colour). [name] and
 * [color] (0xAARRGGBB) come from Google, so renaming or recolouring it on a phone shows on the TV.
 */
data class FamilyCalendar(val id: String, val name: String, val color: Long)

/**
 * An event as Google sends it, still as text: [startDate]/[endDate] ("2026-12-29") for all-day events,
 * [startDateTime]/[endDateTime] (RFC 3339, "2026-12-29T17:00:00+03:00") for timed ones.
 * Google's all-day [endDate] is the day AFTER the last day.
 */
data class RawEvent(
    val id: String,
    val calendarId: String,
    val title: String,
    val startDate: String? = null,
    val endDate: String? = null,
    val startDateTime: String? = null,
    val endDateTime: String? = null,
    val cancelled: Boolean = false,
)

/** One event as it shows on one day. [time] null = all day (or a later day of a longer event). */
data class DayEvent(
    val id: String,
    val calendarId: String,
    val title: String,
    val date: LocalDate,
    val time: LocalTime?,
)

/** What the TV shows: the last good copy from Google, kept on disk for when the internet is down. */
data class CalendarSnapshot(
    val updated: Instant,
    val calendars: List<FamilyCalendar>,
    val events: List<DayEvent>,
) {
    private val byDate: Map<LocalDate, List<DayEvent>> by lazy {
        events.groupBy { it.date }.mapValues { (_, list) -> list.sortedWith(EVENT_ORDER) }
    }

    fun on(date: LocalDate): List<DayEvent> = byDate[date].orEmpty()

    fun calendar(id: String): FamilyCalendar? = calendars.firstOrNull { it.id == id }

    companion object {
        val EMPTY = CalendarSnapshot(Instant.EPOCH, emptyList(), emptyList())

        /** All-day first, then by time, then by title, so the order never jumps between refreshes. */
        val EVENT_ORDER: Comparator<DayEvent> =
            compareBy<DayEvent> { it.time != null }.thenBy { it.time }.thenBy { it.title.lowercase() }.thenBy { it.id }
    }
}
