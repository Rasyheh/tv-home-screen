package com.rabuaysheh.tvcozyui.prayer

import java.time.DayOfWeek
import java.time.Duration
import java.time.ZonedDateTime

/** Where a prayer stands on the home screen's prayer row. */
enum class RowState {
    /** Already prayed today (before the current one): faded. */
    DONE,
    /** The current prayer: the big hero card. */
    NOW,
    /** The next prayer: tagged "Next", with the countdown. */
    NEXT,
    /** Later today, after the next one. */
    LATER,
}

/**
 * One card of the prayer row. [time] is the time the card shows: the next prayer's real time (tomorrow's
 * Fajr after Isha), and before Fajr the current Isha is last night's. [remaining] is set on NEXT only.
 */
data class RowPrayer(
    val prayer: Prayer,
    val time: ZonedDateTime,
    val state: RowState,
    val remaining: Duration? = null,
) {
    /** Friday's Dhuhr is the Jumu'ah prayer, as on the alert card. */
    val isJumuah: Boolean get() = prayer == Prayer.DHUHR && time.dayOfWeek == DayOfWeek.FRIDAY
    val arabic: String get() = if (isJumuah) "الجمعة" else prayer.arabic
    val english: String get() = if (isJumuah) "Jumu'ah" else prayer.english
}

/**
 * The 0.8.1 prayer row (v2 hi-fi): five cards in prayer order (the UI lays them out right to left).
 * The current prayer is the latest one whose time has come, so Fajr stays current from sunrise until
 * Dhuhr, and Isha stays current after midnight until Fajr. Pure: the UI never works out times itself.
 */
object PrayerRow {
    /** 0.9.0 prayer box: the same five rows, plus the current and next prayer picked out. */
    fun box(calculator: PrayerTimesCalculator, now: ZonedDateTime): PrayerBox = PrayerBox(build(calculator, now))

    fun build(calculator: PrayerTimesCalculator, now: ZonedDateTime): List<RowPrayer> {
        val local = now.withZoneSameInstant(calculator.zone)
        val t = local.toInstant()
        val today = calculator.timesFor(local.toLocalDate())
        val arrived = today.times.lastOrNull { !it.time.toInstant().isAfter(t) }
        // Before today's Fajr the current prayer is last night's Isha.
        val current = arrived ?: calculator.timesFor(local.toLocalDate().minusDays(1)).times.last()
        val next = calculator.nextPrayer(t)
        return today.times.map { pt ->
            when {
                pt.prayer == next.prayer -> RowPrayer(pt.prayer, next.time, RowState.NEXT, next.remaining)
                pt.prayer == current.prayer -> RowPrayer(pt.prayer, current.time, RowState.NOW)
                arrived != null && pt.prayer.ordinal < current.prayer.ordinal -> RowPrayer(pt.prayer, pt.time, RowState.DONE)
                else -> RowPrayer(pt.prayer, pt.time, RowState.LATER)
            }
        }
    }
}

/**
 * 0.9.0 prayer box (mock Option B): the five slim rows Fajr → Isha, and on the left the current prayer
 * ([now], small) over the next one ([next], large, with its Arabic-Indic [countdown]).
 */
data class PrayerBox(val rows: List<RowPrayer>) {
    val now: RowPrayer = rows.single { it.state == RowState.NOW }
    val next: RowPrayer = rows.single { it.state == RowState.NEXT }
    /** `بعد ٢١ د`, from :prayer's [Countdown] (rounded up, never 0). */
    val countdown: String = Countdown.format(next.remaining ?: java.time.Duration.ZERO)
}
