package com.rabuaysheh.tvcozyui.prayer

import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.data.DateComponents
import com.batoulapps.adhan.internal.ShadowLength
import com.batoulapps.adhan.internal.SolarTime
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import kotlin.math.ceil

/** Riyadh, the only place Cozy Home cares about. Zone is explicit; we never trust the TV's setting. */
object Riyadh {
    const val LATITUDE = 24.7136
    const val LONGITUDE = 46.6753
    val ZONE: ZoneId = ZoneId.of("Asia/Riyadh")
}

/**
 * Umm al-Qura prayer times, calculated offline with adhan-java's solar math.
 *
 * Two deliberate differences from adhan's own `PrayerTimes` class:
 * 1. **Rounding up.** The official calendar rounds each time *up* to the minute; adhan rounds to the
 *    nearest minute, which makes about half the days a minute early (and a few Fajrs 2 minutes early).
 *    So we take adhan's raw [SolarTime] values and round up ourselves. Checked against all 365 days of
 *    2026: every prayer within 1 minute, Dhuhr/Maghrib/Isha exact on 95%+ of days.
 *    (It also avoids an adhan quirk that leaks the current clock's milliseconds into every time.)
 * 2. **Ramadan Isha.** Umm al-Qura sets Isha = Maghrib + 90 min, and + 120 min during Ramadan.
 *    adhan's UMM_AL_QURA is fixed at 90 (its Javadoc says to add the Ramadan +30 yourself), so we
 *    switch when the Umm al-Qura Hijri month ([HijrahDate]) is Ramadan.
 *
 * Fajr angle (18.5°) and Isha interval (90) come from adhan's UMM_AL_QURA parameters; Asr uses the
 * standard (single) shadow, as Umm al-Qura does. The UI never calculates times itself; it asks this class.
 */
class PrayerTimesCalculator(
    val latitude: Double = Riyadh.LATITUDE,
    val longitude: Double = Riyadh.LONGITUDE,
    val zone: ZoneId = Riyadh.ZONE,
) {
    private val coordinates = Coordinates(latitude, longitude)
    private val params = CalculationMethod.UMM_AL_QURA.parameters

    /** The five times for [date], a calendar day in [zone]. */
    fun timesFor(date: LocalDate): DayPrayers {
        val solar = SolarTime(DateComponents(date.year, date.monthValue, date.dayOfMonth), coordinates)
        val utcMidnight = date.atStartOfDay(ZoneOffset.UTC).toInstant()

        // adhan's solar values are hours after 00:00 UTC of the date; round up to the whole minute.
        fun at(utcHours: Double): ZonedDateTime {
            require(!utcHours.isNaN()) { "No solar time for $date at $latitude, $longitude" }
            val minutes = ceil(utcHours * 60.0).toLong()
            return utcMidnight.plusSeconds(minutes * 60).atZone(zone)
        }

        val ramadan = isRamadan(date)
        val maghrib = at(solar.sunset)
        val ishaMinutes = if (ramadan) params.ishaInterval + RAMADAN_EXTRA_MINUTES else params.ishaInterval
        return DayPrayers(
            date = date,
            isRamadan = ramadan,
            times = listOf(
                PrayerTime(Prayer.FAJR, at(solar.hourAngle(-params.fajrAngle, false))),
                PrayerTime(Prayer.DHUHR, at(solar.transit)),
                PrayerTime(Prayer.ASR, at(solar.afternoon(ShadowLength.SINGLE))),
                PrayerTime(Prayer.MAGHRIB, maghrib),
                PrayerTime(Prayer.ISHA, maghrib.plusMinutes(ishaMinutes.toLong())),
            ),
            sunrise = at(solar.sunrise),
        )
    }

    /**
     * The first prayer strictly after [now]. A prayer whose minute has arrived counts as passed.
     * After Isha this is tomorrow's Fajr.
     */
    fun nextPrayer(now: Instant): NextPrayer {
        val today = now.atZone(zone).toLocalDate()
        val upcoming = timesFor(today).times.firstOrNull { it.time.toInstant().isAfter(now) }
            ?: timesFor(today.plusDays(1)).times.first()
        return NextPrayer(
            prayer = upcoming.prayer,
            time = upcoming.time,
            remaining = Duration.between(now, upcoming.time.toInstant()),
        )
    }

    /** True when [date] falls in Ramadan on the Umm al-Qura calendar. */
    fun isRamadan(date: LocalDate): Boolean =
        HijrahDate.from(date).get(ChronoField.MONTH_OF_YEAR) == RAMADAN

    private companion object {
        const val RAMADAN = 9
        const val RAMADAN_EXTRA_MINUTES = 30
    }
}
