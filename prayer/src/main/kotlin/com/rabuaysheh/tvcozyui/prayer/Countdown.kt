package com.rabuaysheh.tvcozyui.prayer

import java.time.Duration

/**
 * The next-prayer pill's countdown line: `بعد ٤٢ د` or `بعد ١ س ٢٠ د`, Arabic-Indic digits.
 * Rounds up to the next whole minute, so it never reads 0 before the time arrives.
 */
object Countdown {
    fun format(remaining: Duration): String {
        val seconds = remaining.seconds.coerceAtLeast(0)
        val totalMinutes = ((seconds + 59) / 60).coerceAtLeast(1)
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        val text = when {
            hours == 0L -> "بعد $minutes د"
            minutes == 0L -> "بعد $hours س"
            else -> "بعد $hours س $minutes د"
        }
        return toArabicIndic(text)
    }

    /** Swaps Latin digits 0-9 for Arabic-Indic ٠-٩. */
    fun toArabicIndic(text: String): String = buildString(text.length) {
        for (c in text) append(if (c in '0'..'9') '٠' + (c - '0') else c)
    }
}
