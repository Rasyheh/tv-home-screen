package com.rabuaysheh.tvcozyui.prayer

import java.time.DayOfWeek
import java.time.Instant
import java.time.ZonedDateTime

/**
 * Pure logic behind the prayer alert: which prayer to set the alarm for, what the card says,
 * and which Adhan file to play. The app only wires these to AlarmManager, the overlay and MediaPlayer.
 */
object PrayerAlerts {
    /**
     * The first *enabled* prayer strictly after [now] (a prayer whose minute has arrived counts as passed),
     * looking up to a week ahead. Null when every prayer is switched off.
     */
    fun nextAlert(calculator: PrayerTimesCalculator, now: Instant, enabled: Set<Prayer>): PrayerTime? {
        if (enabled.isEmpty()) return null
        val today = now.atZone(calculator.zone).toLocalDate()
        for (offset in 0L..7L) {
            val hit = calculator.timesFor(today.plusDays(offset)).times
                .firstOrNull { it.prayer in enabled && it.time.toInstant().isAfter(now) }
            if (hit != null) return hit
        }
        return null
    }

    /**
     * The prayer whose time has most recently arrived (what a test alert names, like the hi-fi preview).
     * Before today's Fajr that's yesterday's Isha.
     */
    fun latest(calculator: PrayerTimesCalculator, now: Instant): PrayerTime {
        val today = now.atZone(calculator.zone).toLocalDate()
        return calculator.timesFor(today).times.lastOrNull { !it.time.toInstant().isAfter(now) }
            ?: calculator.timesFor(today.minusDays(1)).times.last()
    }

    /** An alarm that fires this late (TV asleep, CPU frozen) is dropped: no catch-up alerts. */
    const val LATE_LIMIT_MINUTES = 10L

    fun isTooLate(prayerTime: Instant, now: Instant): Boolean =
        now.isAfter(prayerTime.plusSeconds(LATE_LIMIT_MINUTES * 60))
}

/** The card's two lines, e.g. `حان الآن وقت صلاة العشاء` and `It's time for Isha · 6:34 PM · Riyadh`. */
data class AlertText(val title: String, val subtitle: String) {
    companion object {
        /** Friday's Dhuhr is Jumu'ah (الجمعة). Times use Latin digits and a 12-hour clock. */
        fun of(prayer: Prayer, time: ZonedDateTime): AlertText {
            val jumuah = prayer == Prayer.DHUHR && time.dayOfWeek == DayOfWeek.FRIDAY
            val arabic = if (jumuah) "الجمعة" else prayer.arabic
            val english = if (jumuah) "Jumu'ah" else prayer.english
            return AlertText(
                title = "حان الآن وقت صلاة $arabic",
                subtitle = "It's time for $english · ${clock12(time)} · Riyadh",
            )
        }

        private fun clock12(time: ZonedDateTime): String {
            val hour = (time.hour % 12).let { if (it == 0) 12 else it }
            val minute = time.minute.toString().padStart(2, '0')
            return "$hour:$minute ${if (time.hour < 12) "AM" else "PM"}"
        }
    }
}

/** The two Adhan files Rasheed copies to the TV. */
object AdhanFiles {
    const val FAJR = "adhan_fajr.mp3"
    const val MAIN = "adhan.mp3"

    /**
     * Fajr plays [FAJR], the others [MAIN]. If only one file exists it plays for all five.
     * Null (no file at all) means the "Play Adhan" button is hidden.
     */
    fun pick(prayer: Prayer, hasFajr: Boolean, hasMain: Boolean): String? = when {
        prayer == Prayer.FAJR && hasFajr -> FAJR
        prayer != Prayer.FAJR && hasMain -> MAIN
        hasFajr -> FAJR
        hasMain -> MAIN
        else -> null
    }
}

/**
 * How the alert card opens (0.8.0): with the Adhan already playing ([autoPlay]), with a "Play Adhan"
 * button, or as a card only when there is no Adhan file at all.
 */
data class AdhanPlan(val file: String?, val autoPlay: Boolean) {
    companion object {
        /** [auto] = the prayers whose "Play Adhan automatically" switch is on. */
        fun of(prayer: Prayer, auto: Set<Prayer>, hasFajr: Boolean, hasMain: Boolean): AdhanPlan {
            val file = AdhanFiles.pick(prayer, hasFajr, hasMain)
            return AdhanPlan(file, autoPlay = file != null && prayer in auto)
        }
    }
}

/** The card's "Adhan ends in 3:12" time: minutes and seconds left, rounded up, never below 0:00. */
object AdhanCountdown {
    fun label(remainingMs: Long): String {
        val s = ((remainingMs.coerceAtLeast(0) + 999) / 1000)
        return "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
    }
}
