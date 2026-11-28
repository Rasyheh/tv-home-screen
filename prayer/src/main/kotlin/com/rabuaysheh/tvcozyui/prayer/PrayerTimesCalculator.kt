package com.rabuaysheh.tvcozyui.prayer

import java.time.ZoneId

/** Riyadh, the only place Cozy Home cares about. Zone is explicit; we never trust the TV's setting. */
object Riyadh {
    const val LATITUDE = 24.7136
    const val LONGITUDE = 46.6753
    val ZONE: ZoneId = ZoneId.of("Asia/Riyadh")
}

/**
 * Placeholder for Phase 3: will compute the five Umm al-Qura times, next prayer and countdown
 * (with the Ramadan Isha rule). The UI never calculates times itself.
 */
class PrayerTimesCalculator(
    val latitude: Double = Riyadh.LATITUDE,
    val longitude: Double = Riyadh.LONGITUDE,
    val zone: ZoneId = Riyadh.ZONE,
)
