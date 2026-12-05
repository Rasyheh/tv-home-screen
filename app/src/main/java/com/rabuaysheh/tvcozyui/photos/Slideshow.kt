package com.rabuaysheh.tvcozyui.photos

import java.time.LocalDate
import java.time.LocalTime
import kotlin.random.Random

/**
 * Which photo to show, from the clock alone: the day's shuffled order plus the current slot
 * (every 1 / 3 / 5 / 10 / 30 minutes, a setting since 0.8.0, 1 added in 0.9.2; 5 by default).
 * No timer and no saved position, so a launcher restart lands on the same photo. Pure, unit-tested.
 */
object Slideshow {
    const val INTERVAL_MINUTES = 5
    /** "Change photo every" choices in Settings order (Rasheed, 2026-12-03; 1 min added 2026-12-05). */
    val INTERVAL_CHOICES = listOf(1, 3, 5, 10, 30)
    const val MAX_DOTS = 5

    /** File names in today's order: sorted first, so the same folder shuffles the same way all day. */
    fun order(names: List<String>, date: LocalDate): List<String> =
        names.sorted().shuffled(Random(date.toEpochDay()))

    /** 0 at midnight, +1 every [minutes] (an unknown value falls back to [INTERVAL_MINUTES]). */
    fun slot(time: LocalTime, minutes: Int = INTERVAL_MINUTES): Int =
        (time.hour * 60 + time.minute) / valid(minutes)

    /** 0.9.2 countdown: whole seconds until the next photo (the next slot boundary), 1..minutes×60. */
    fun secondsLeft(time: LocalTime, minutes: Int = INTERVAL_MINUTES): Int {
        val interval = valid(minutes) * 60
        return interval - time.toSecondOfDay() % interval
    }

    /** How full the countdown bar is: 1 just after a photo change, near 0 just before the next. */
    fun fractionLeft(time: LocalTime, minutes: Int = INTERVAL_MINUTES): Float =
        fraction(secondsLeft(time, minutes), minutes)

    fun fraction(secondsLeft: Int, minutes: Int): Float =
        (secondsLeft.toFloat() / (valid(minutes) * 60)).coerceIn(0f, 1f)

    /** "0:42", "4:05", "30:00" (Latin digits, like the Adhan card). */
    fun label(seconds: Int): String {
        val s = seconds.coerceAtLeast(0)
        return "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
    }

    private fun valid(minutes: Int): Int = if (minutes in INTERVAL_CHOICES) minutes else INTERVAL_MINUTES

    /** Position in the order for this slot, plus [skip] presses of "next photo". */
    fun index(count: Int, slot: Int, skip: Int): Int = if (count <= 0) 0 else Math.floorMod(slot + skip, count)

    /** (dots, active dot): one per photo up to 5; past that, the active dot shows how far through the set. */
    fun dots(count: Int, index: Int): Pair<Int, Int> = when {
        count <= 0 -> 0 to 0
        count <= MAX_DOTS -> count to index.coerceIn(0, count - 1)
        else -> MAX_DOTS to (index.coerceIn(0, count - 1) * MAX_DOTS / count)
    }
}
