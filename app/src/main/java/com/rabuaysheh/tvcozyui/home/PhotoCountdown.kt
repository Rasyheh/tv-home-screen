package com.rabuaysheh.tvcozyui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.rabuaysheh.tvcozyui.photos.Slideshow
import com.rabuaysheh.tvcozyui.prayer.Riyadh
import com.rabuaysheh.tvcozyui.ui.theme.CozyColors
import com.rabuaysheh.tvcozyui.ui.theme.LocalAccent
import com.rabuaysheh.tvcozyui.ui.theme.px
import kotlinx.coroutines.delay
import java.time.LocalTime

/**
 * 0.9.2 photo countdown: seconds until the next photo, updated once a second (just after each whole
 * second), only while the screen is started. Same clock-aligned slots as the slideshow itself.
 */
@Composable
fun rememberPhotoSecondsLeft(minutes: Int): State<Int> {
    val left = remember { mutableIntStateOf(Slideshow.secondsLeft(LocalTime.now(Riyadh.ZONE), minutes)) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner, minutes) {
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val t = LocalTime.now(Riyadh.ZONE)
                left.intValue = Slideshow.secondsLeft(t, minutes)
                delay(1_000L - t.nano / 1_000_000 + 20L)
            }
        }
    }
    return left
}

/**
 * The countdown bar (like the prayer card's): 4 px, rounded ends, a Line-coloured track and a theme-colour
 * fill that drains from full to empty, left-anchored. [secondsLeft] is read only while drawing, so a tick
 * redraws just this bar, not the screen. No tween, no shadow.
 */
@Composable
fun PhotoCountdownBar(secondsLeft: State<Int>, minutes: Int, modifier: Modifier = Modifier) {
    val accent = LocalAccent.current
    val track = CozyColors.Line
    Box(
        modifier
            .height(BAR_H.px)
            .drawBehind {
                val r = CornerRadius(size.height / 2)
                drawRoundRect(track, cornerRadius = r)
                val fill = Slideshow.fraction(secondsLeft.value, minutes)
                drawRoundRect(accent, size = Size(size.width * fill, size.height), cornerRadius = r)
            },
    )
}

private const val BAR_H = 4
