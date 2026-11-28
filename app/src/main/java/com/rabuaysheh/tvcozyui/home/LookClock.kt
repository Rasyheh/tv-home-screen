package com.rabuaysheh.tvcozyui.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.rabuaysheh.tvcozyui.prayer.DayLook
import com.rabuaysheh.tvcozyui.prayer.HouseMood
import com.rabuaysheh.tvcozyui.prayer.Look
import com.rabuaysheh.tvcozyui.prayer.LookSetting
import com.rabuaysheh.tvcozyui.prayer.PrayerTimesCalculator
import java.time.ZonedDateTime

/**
 * "Preview the day" (Settings): while it runs, the look and the house card follow this pretend time
 * instead of the clock. The prayer strip, clock and alerts keep the real time. Null = not previewing.
 */
object DayPreview {
    var fakeNow by mutableStateOf<ZonedDateTime?>(null)
}

private val sharedCalculator = PrayerTimesCalculator()

/** The moment the look and house mood follow: the preview's pretend time, else Riyadh now (per minute). */
@Composable
fun rememberLookNow(): ZonedDateTime {
    val real by rememberRiyadhNow()
    return DayPreview.fakeNow ?: real
}

fun lookAt(now: ZonedDateTime, setting: LookSetting): Look =
    // During a preview the Settings choice is ignored, so the switch can be seen.
    DayLook.lookAt(sharedCalculator, now, if (DayPreview.fakeNow != null) LookSetting.AUTO else setting)

fun moodAt(now: ZonedDateTime): HouseMood = DayLook.moodAt(sharedCalculator, now)
