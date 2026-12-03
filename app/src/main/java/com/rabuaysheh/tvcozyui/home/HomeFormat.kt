package com.rabuaysheh.tvcozyui.home

import java.time.LocalTime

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
