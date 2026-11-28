package com.rabuaysheh.tvcozyui.prayer

import java.time.DayOfWeek
import java.time.ZonedDateTime

/**
 * The house card's six moods, in the order they start each day. [arabic] is the name tag on the card.
 * MORNING starts at sunrise, so the scene isn't stuck at dawn until Dhuhr.
 */
enum class HouseMood(val arabic: String, val english: String) {
    FAJR("الفجر", "Fajr"),
    MORNING("الشروق", "Morning"),
    DHUHR("الظهر", "Dhuhr"),
    ASR("العصر", "Asr"),
    MAGHRIB("المغرب", "Maghrib"),
    ISHA("العشاء", "Isha"),
    ;

    /** True for the three daylight scenes (Linen colours); the others use the night glass colours. */
    val isDaylight: Boolean get() = this == MORNING || this == DHUHR || this == ASR
}

/** Day or night colours for the whole home screen. */
enum class Look { DAY, NIGHT }

/** What the family picked in Settings: follow Maghrib and sunrise, or keep one look all day. */
enum class LookSetting { AUTO, ALWAYS_DAY, ALWAYS_NIGHT }

/**
 * Picks the house mood and the day/night look for a moment, from the Umm al-Qura times.
 * Pure: the UI asks this once a minute and never works out times itself.
 */
object DayLook {
    /** The mood whose start is the latest one at or before [now]. Before today's Fajr it's still Isha. */
    fun moodAt(calculator: PrayerTimesCalculator, now: ZonedDateTime): HouseMood {
        val local = now.withZoneSameInstant(calculator.zone)
        val day = calculator.timesFor(local.toLocalDate())
        val starts = listOf(
            HouseMood.FAJR to day[Prayer.FAJR],
            HouseMood.MORNING to day.sunrise,
            HouseMood.DHUHR to day[Prayer.DHUHR],
            HouseMood.ASR to day[Prayer.ASR],
            HouseMood.MAGHRIB to day[Prayer.MAGHRIB],
            HouseMood.ISHA to day[Prayer.ISHA],
        )
        val t = local.toInstant()
        return starts.lastOrNull { (_, start) -> !start.toInstant().isAfter(t) }?.first ?: HouseMood.ISHA
    }

    /** The name tag for [mood]: on Fridays Dhuhr is the Jumu'ah prayer, as the prayer card says. */
    fun tag(mood: HouseMood, now: ZonedDateTime): String =
        if (mood == HouseMood.DHUHR && now.dayOfWeek == DayOfWeek.FRIDAY) "الجمعة" else mood.arabic

    /** Night from Maghrib until the next sunrise (so Fajr is Night too); Day from sunrise until Maghrib. */
    fun lookAt(calculator: PrayerTimesCalculator, now: ZonedDateTime, setting: LookSetting = LookSetting.AUTO): Look =
        when (setting) {
            LookSetting.ALWAYS_DAY -> Look.DAY
            LookSetting.ALWAYS_NIGHT -> Look.NIGHT
            LookSetting.AUTO -> {
                val local = now.withZoneSameInstant(calculator.zone)
                val day = calculator.timesFor(local.toLocalDate())
                val t = local.toInstant()
                val afterSunrise = !t.isBefore(day.sunrise.toInstant())
                val beforeMaghrib = t.isBefore(day[Prayer.MAGHRIB].toInstant())
                if (afterSunrise && beforeMaghrib) Look.DAY else Look.NIGHT
            }
        }
}
