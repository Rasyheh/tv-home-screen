package com.rabuaysheh.tvcozyui.home

import com.rabuaysheh.tvcozyui.prayer.Countdown
import com.rabuaysheh.tvcozyui.prayer.Riyadh
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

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

/**
 * 0.9.0 top bar: the dates under the clock, "٢٤ جمادى الآخرة ١٤٤٨ · Fri 4 Dec 2026". The Hijri date is
 * Umm al-Qura (java.time's built-in HijrahChronology), Arabic month names and Arabic-Indic digits; the
 * Gregorian one is English with Latin digits. Names are spelled out here, so the TV's locale never matters.
 * [riyadhDate] picks the date in Asia/Riyadh, so the line changes at Riyadh midnight.
 */
object DateLine {
    /** Today's date in Riyadh, whatever zone [now] is in. */
    fun riyadhDate(now: ZonedDateTime): LocalDate = now.withZoneSameInstant(Riyadh.ZONE).toLocalDate()

    private val HIJRI_MONTHS = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
        "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة",
    )
    private val DAYS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    private val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

    /** "٢٤ جمادى الآخرة ١٤٤٨", or null outside the Umm al-Qura table's range (then only the Gregorian date shows). */
    fun hijri(date: LocalDate): String? = runCatching {
        val h = HijrahDate.from(date)
        val day = h.get(ChronoField.DAY_OF_MONTH)
        val month = HIJRI_MONTHS[h.get(ChronoField.MONTH_OF_YEAR) - 1]
        val year = h.get(ChronoField.YEAR)
        Countdown.toArabicIndic("$day $month $year")
    }.getOrNull()

    /** "Fri 4 Dec 2026". */
    fun gregorian(date: LocalDate): String =
        "${DAYS[date.dayOfWeek.value - 1]} ${date.dayOfMonth} ${MONTHS[date.monthValue - 1]} ${date.year}"
}
