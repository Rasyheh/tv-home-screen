package com.rabuaysheh.tvcozyui.prayer

import java.time.Duration

/**
 * The next-prayer pill's countdown line: `بعد ٤٢ د` or `بعد ١ س ٢٠ د`, Arabic-Indic digits.
 * Rounds up to the next whole minute, so it never reads 0 before the time arrives.
 */
object Countdown {
    fun format(remaining: Duration): String {
        val (hours, minutes) = split(remaining)
        val text = when {
            hours == 0L -> "بعد $minutes د"
            minutes == 0L -> "بعد $hours س"
            else -> "بعد $hours س $minutes د"
        }
        return toArabicIndic(text)
    }

    /**
     * 0.9.0 prayer row, the "Next" card's big line: "42 min", "1 h 20", "1 h" (Latin digits).
     * Same rounding as [format], so both lines always agree.
     */
    fun english(remaining: Duration): String {
        val (hours, minutes) = split(remaining)
        return when {
            hours == 0L -> "$minutes min"
            minutes == 0L -> "$hours h"
            else -> "$hours h $minutes"
        }
    }

    private fun split(remaining: Duration): Pair<Long, Long> {
        val seconds = remaining.seconds.coerceAtLeast(0)
        val totalMinutes = ((seconds + 59) / 60).coerceAtLeast(1)
        return totalMinutes / 60 to totalMinutes % 60
    }

    /** Swaps Latin digits 0-9 for Arabic-Indic ٠-٩. */
    fun toArabicIndic(text: String): String = buildString(text.length) {
        for (c in text) append(if (c in '0'..'9') '٠' + (c - '0') else c)
    }
}
