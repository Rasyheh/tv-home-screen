package com.rabuaysheh.tvcozyui.calendar

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

/**
 * The last good copy on disk, as plain lines (no JSON library on the JVM side):
 * `v1`, `updated<TAB>…`, then `cal<TAB>id<TAB>colour<TAB>name` and `ev<TAB>id<TAB>calendar<TAB>date<TAB>time<TAB>title`.
 * Tabs, newlines and backslashes inside text are escaped. A damaged file reads as null, never a crash.
 */
object SnapshotCodec {
    private const val VERSION = "v1"

    fun encode(s: CalendarSnapshot): String = buildString {
        append(VERSION).append('\n')
        append("updated\t").append(s.updated.toEpochMilli()).append('\n')
        for (c in s.calendars) {
            append("cal\t").append(esc(c.id)).append('\t').append(c.color.toString(16)).append('\t').append(esc(c.name)).append('\n')
        }
        for (e in s.events) {
            append("ev\t").append(esc(e.id)).append('\t').append(esc(e.calendarId)).append('\t').append(e.date)
                .append('\t').append(e.time?.toString() ?: "-").append('\t').append(esc(e.title)).append('\n')
        }
    }

    fun decode(text: String): CalendarSnapshot? = runCatching {
        val lines = text.split('\n').filter { it.isNotEmpty() }
        require(lines.firstOrNull() == VERSION)
        var updated = Instant.EPOCH
        val calendars = mutableListOf<FamilyCalendar>()
        val events = mutableListOf<DayEvent>()
        for (line in lines.drop(1)) {
            val f = line.split('\t')
            when (f[0]) {
                "updated" -> updated = Instant.ofEpochMilli(f[1].toLong())
                "cal" -> calendars += FamilyCalendar(unesc(f[1]), unesc(f[3]), f[2].toLong(16))
                "ev" -> events += DayEvent(
                    id = unesc(f[1]),
                    calendarId = unesc(f[2]),
                    title = unesc(f[5]),
                    date = LocalDate.parse(f[3]),
                    time = f[4].takeIf { it != "-" }?.let(LocalTime::parse),
                )
            }
        }
        CalendarSnapshot(updated, calendars, events)
    }.getOrNull()

    private fun esc(s: String) = s.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n").replace("\r", "")

    private fun unesc(s: String): String {
        val out = StringBuilder(s.length)
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c == '\\' && i + 1 < s.length) {
                out.append(
                    when (s[i + 1]) {
                        't' -> '\t'
                        'n' -> '\n'
                        else -> s[i + 1]
                    },
                )
                i += 2
            } else {
                out.append(c)
                i++
            }
        }
        return out.toString()
    }
}
