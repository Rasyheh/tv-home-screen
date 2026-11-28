package com.rabuaysheh.tvcozyui.home

import com.rabuaysheh.tvcozyui.prayer.Countdown
import com.rabuaysheh.tvcozyui.prayer.DayPrayers
import com.rabuaysheh.tvcozyui.prayer.NextPrayer
import com.rabuaysheh.tvcozyui.prayer.Prayer
import java.time.LocalTime
import java.time.ZonedDateTime

// Pure Kotlin (no Android) so it's unit-tested on the JVM. It only formats; :prayer does the maths.

data class Greeting(val arabic: String, val english: String)

object HomeFormat {
    /** Before 12:00 → morning, from 12:00 → evening (hi-fi rule). */
    fun greeting(time: LocalTime): Greeting =
        if (time.hour < 12) Greeting("صباح الخير", "Good morning, family")
        else Greeting("مساء الخير", "Good evening, family")

    /** 12-hour clock without AM/PM, Latin digits whatever the TV's locale: "5:52", "12:07". */
    fun clock(time: LocalTime): String {
        val hour = (time.hour % 12).let { if (it == 0) 12 else it }
        return "$hour:${time.minute.toString().padStart(2, '0')}"
    }

    fun amPm(time: LocalTime): String = if (time.hour < 12) "AM" else "PM"
}

enum class SlotState { PAST, NEXT, UPCOMING }

data class PrayerSlot(
    val prayer: Prayer,
    val time: String,
    val state: SlotState,
    /** Only on the next prayer: `بعد ١ س ٢٠ د`. */
    val countdown: String? = null,
)

object PrayerStrip {
    /**
     * The five slots of the top bar, in prayer order (the UI lays them out right to left).
     * A prayer whose time has arrived is past (45%). After Isha the next prayer is tomorrow's Fajr:
     * its slot shows tomorrow's time and nothing is dimmed, as in the hi-fi.
     */
    fun build(today: DayPrayers, next: NextPrayer, now: ZonedDateTime): List<PrayerSlot> {
        val nextIsToday = next.time.toLocalDate() == today.date
        return today.times.map { pt ->
            val isNext = pt.prayer == next.prayer
            when {
                isNext -> PrayerSlot(
                    prayer = pt.prayer,
                    time = HomeFormat.clock(next.time.toLocalTime()),
                    state = SlotState.NEXT,
                    countdown = Countdown.format(next.remaining),
                )
                nextIsToday && !pt.time.isAfter(now) ->
                    PrayerSlot(pt.prayer, HomeFormat.clock(pt.time.toLocalTime()), SlotState.PAST)
                else -> PrayerSlot(pt.prayer, HomeFormat.clock(pt.time.toLocalTime()), SlotState.UPCOMING)
            }
        }
    }
}
