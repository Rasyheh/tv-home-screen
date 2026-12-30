package com.rabuaysheh.tvcozyui.calendar

import java.time.LocalDate
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneId

/**
 * Turns Google's events into the days they show on. Google already expands repeats
 * (`singleEvents=true`), so a birthday arrives as one event per year; this only places each one.
 */
object EventDays {
    /** Longer events stop here, so a bad end date can't fill years of days. */
    const val MAX_DAYS = 62

    fun expand(raw: RawEvent, zone: ZoneId = FamilyRules.ZONE): List<DayEvent> {
        if (raw.cancelled) return emptyList()
        val title = raw.title.trim().ifEmpty { "(No title)" }
        return runCatching {
            if (raw.startDate != null) {
                // All day: Google's end date is the day after the last day.
                val start = LocalDate.parse(raw.startDate)
                val endExclusive = raw.endDate?.let(LocalDate::parse)?.takeIf { it.isAfter(start) } ?: start.plusDays(1)
                days(start, endExclusive.minusDays(1)).map { DayEvent(raw.id, raw.calendarId, title, it, null) }
            } else {
                val start = OffsetDateTime.parse(raw.startDateTime).atZoneSameInstant(zone)
                val end = raw.endDateTime?.let { OffsetDateTime.parse(it).atZoneSameInstant(zone) } ?: start
                // An event that ends exactly at midnight doesn't show on the next day.
                val lastDay = if (end.isAfter(start) && end.toLocalTime() == LocalTime.MIDNIGHT) {
                    end.toLocalDate().minusDays(1)
                } else {
                    end.toLocalDate()
                }
                days(start.toLocalDate(), lastDay).mapIndexed { i, day ->
                    DayEvent(raw.id, raw.calendarId, title, day, if (i == 0) start.toLocalTime().withSecond(0).withNano(0) else null)
                }
            }
        }.getOrDefault(emptyList())
    }

    fun expandAll(raws: List<RawEvent>, zone: ZoneId = FamilyRules.ZONE): List<DayEvent> =
        raws.flatMap { expand(it, zone) }.distinctBy { Triple(it.id, it.calendarId, it.date) }

    private fun days(first: LocalDate, last: LocalDate): List<LocalDate> {
        if (last.isBefore(first)) return listOf(first)
        return generateSequence(first) { it.plusDays(1) }.takeWhile { !it.isAfter(last) }.take(MAX_DAYS).toList()
    }
}
