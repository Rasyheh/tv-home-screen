package com.rabuaysheh.tvcozyui.prayer

import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime

/** The five daily prayers, in order. Arabic names are what the prayer strip shows. */
enum class Prayer(val arabic: String, val english: String) {
    FAJR("الفجر", "Fajr"),
    DHUHR("الظهر", "Dhuhr"),
    ASR("العصر", "Asr"),
    MAGHRIB("المغرب", "Maghrib"),
    ISHA("العشاء", "Isha"),
}

data class PrayerTime(val prayer: Prayer, val time: ZonedDateTime)

/** One day's five prayer times, in prayer order, in the calculator's zone. */
data class DayPrayers(
    val date: LocalDate,
    val isRamadan: Boolean,
    val times: List<PrayerTime>,
    /** Sunrise (الشروق), rounded up to the minute like the official calendar. Not a prayer. */
    val sunrise: ZonedDateTime,
) {
    operator fun get(prayer: Prayer): ZonedDateTime = times.first { it.prayer == prayer }.time
}

/** The next prayer to come, and how long until it. */
data class NextPrayer(
    val prayer: Prayer,
    val time: ZonedDateTime,
    val remaining: Duration,
)
