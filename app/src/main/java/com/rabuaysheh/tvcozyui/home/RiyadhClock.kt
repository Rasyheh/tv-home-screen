package com.rabuaysheh.tvcozyui.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.rabuaysheh.tvcozyui.prayer.Riyadh
import kotlinx.coroutines.delay
import java.time.ZonedDateTime

/**
 * "Now" in Riyadh, updated once a minute (just after each minute boundary), never per second.
 * Refreshes straight away whenever the screen comes back (start/resume), and stops while hidden.
 * Midnight needs nothing special: the date changes, so the day's prayers are recalculated.
 */
@Composable
fun rememberRiyadhNow(): State<ZonedDateTime> {
    val now = remember { mutableStateOf(ZonedDateTime.now(Riyadh.ZONE)) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner) {
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val t = ZonedDateTime.now(Riyadh.ZONE)
                now.value = t
                val msIntoMinute = t.second * 1000L + t.nano / 1_000_000
                delay(60_000L - msIntoMinute + 50L)
            }
        }
    }
    return now
}
