package com.rabuaysheh.tvcozyui.home

import android.os.SystemClock
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.Text
import com.rabuaysheh.tvcozyui.photos.PhotoCaption
import com.rabuaysheh.tvcozyui.photos.PhotoDecoder
import com.rabuaysheh.tvcozyui.photos.PhotoSlideshowState
import com.rabuaysheh.tvcozyui.photos.ScreenPhoto
import com.rabuaysheh.tvcozyui.photos.Slideshow
import com.rabuaysheh.tvcozyui.prayer.Countdown
import com.rabuaysheh.tvcozyui.prayer.PrayerBox
import com.rabuaysheh.tvcozyui.ui.components.glass
import com.rabuaysheh.tvcozyui.ui.theme.CozyColors
import com.rabuaysheh.tvcozyui.ui.theme.CozyIcons
import com.rabuaysheh.tvcozyui.ui.theme.LocalAccent
import com.rabuaysheh.tvcozyui.ui.theme.Nunito
import com.rabuaysheh.tvcozyui.ui.theme.SafeArea
import com.rabuaysheh.tvcozyui.ui.theme.Tajawal
import com.rabuaysheh.tvcozyui.ui.theme.arabicSafe
import com.rabuaysheh.tvcozyui.ui.theme.px
import com.rabuaysheh.tvcozyui.ui.theme.tx
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.time.ZonedDateTime

/**
 * 0.9.1 photo mode switch, shared by MainActivity (which sees every key) and the home screen (which
 * runs the timer). [lastKey] = when the remote was last used (uptime ms); [showing] = photo mode is up.
 */
@Stable
class IdleWatch {
    var lastKey by mutableLongStateOf(SystemClock.uptimeMillis())
        private set
    var showing by mutableStateOf(false)

    /** A key press (or coming back to Home): restart the wait. */
    fun touch() {
        lastKey = SystemClock.uptimeMillis()
    }

    /** Leave photo mode and restart the wait. */
    fun wake() {
        showing = false
        touch()
    }

    fun idleMillis(): Long = SystemClock.uptimeMillis() - lastKey
}

/**
 * 0.9.1 photo mode (V2-HANDOFF §4, board PhotoMode, 0.9 colours): the family photo sharp over the whole
 * screen (0.9.2: always whole; a photo that isn't 16:9 sits over a blurred, darker copy of itself), a light
 * shade at the bottom, the "Press any button" hint at the top (fades after ~4 s), the clock + next prayer
 * card bottom-left ([showClock]) and the photo label bottom-right. Everything inside the safe area.
 * The 1920×1080 photo is decoded only while this is on screen; at most two during the 1 s crossfade.
 */
@Composable
fun PhotoModeScreen(
    slideshow: PhotoSlideshowState,
    now: ZonedDateTime,
    box: PrayerBox,
    showClock: Boolean,
    showDate: Boolean,
    modifier: Modifier = Modifier,
) {
    val path = slideshow.photo?.path
    val screen by produceState<ImageBitmap?>(initialValue = null, path) {
        if (path.isNullOrEmpty()) return@produceState
        val decoded = withContext(Dispatchers.IO) { PhotoDecoder.decodeScreen(File(path)) }
        if (decoded != null) value = decoded.asImageBitmap()
    }
    Box(modifier.fillMaxSize()) {
        Crossfade(targetState = screen, animationSpec = tween(CROSSFADE_MS), label = "photo mode") { image ->
            if (image != null) {
                Image(image, contentDescription = null, contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize())
            }
        }
        // The board's light shade at the bottom only, for the two corner cards.
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Brush.verticalGradient(0.7f to SHADE.copy(alpha = 0f), 1f to SHADE.copy(alpha = 0.55f)))
        }
        Box(
            Modifier
                .fillMaxSize()
                .padding(start = SafeArea.SIDES.px, end = SafeArea.SIDES.px, top = SafeArea.TOP.px, bottom = BOTTOM.px),
        ) {
            Hint(Modifier.align(Alignment.TopCenter))
            if (showClock) ClockCard(now, box, Modifier.align(Alignment.BottomStart))
            PhotoModeLabel(slideshow, showDate, Modifier.align(Alignment.BottomEnd))
        }
    }
}

/** "Press any button to go back home": a glass pill at the top, at 85%, fading out after ~4 s. */
@Composable
private fun Hint(modifier: Modifier) {
    val fade = remember { Animatable(HINT_ALPHA) }
    LaunchedEffect(Unit) {
        delay(HINT_MS)
        fade.animateTo(0f, tween(600))
    }
    val shape = RoundedCornerShape(26.px)
    Row(
        modifier = modifier
            .graphicsLayer { alpha = fade.value }
            .height(52.px)
            .glass(shape)
            .padding(horizontal = 24.px),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.px),
    ) {
        Image(CozyIcons.Remote, null, Modifier.size(22.px), colorFilter = ColorFilter.tint(CozyColors.TextMuted))
        Text("Press any button to go back home", fontFamily = Nunito, fontWeight = FontWeight.Bold, fontSize = 19.tx, color = CozyColors.TextMuted)
    }
}

/** Bottom-left: the clock, a thin divider, the next prayer (Arabic name in the accent, time) and its countdown. */
@Composable
private fun ClockCard(now: ZonedDateTime, box: PrayerBox, modifier: Modifier) {
    val shape = RoundedCornerShape(32.px)
    val time = now.toLocalTime()
    val next = box.next
    val nextTime = next.time.toLocalTime()
    Row(
        modifier = modifier.glass(shape).padding(horizontal = 30.px, vertical = 22.px),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(28.px),
    ) {
        Row {
            Text(
                HomeFormat.clock(time),
                modifier = Modifier.alignByBaseline(),
                fontFamily = Nunito,
                fontWeight = FontWeight.Black,
                fontSize = 64.tx,
                lineHeight = 64.tx,
                letterSpacing = (-1).tx,
                color = CozyColors.Text,
                style = LocalTextStyle.current.copy(fontFeatureSettings = TABULAR),
            )
            Text(
                HomeFormat.amPm(time),
                modifier = Modifier.alignByBaseline().padding(start = 6.px),
                fontFamily = Nunito,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 26.tx,
                color = CozyColors.TextMuted,
            )
        }
        Box(Modifier.width(2.px).height(64.px).background(CozyColors.Line))
        Column {
            Row(horizontalArrangement = Arrangement.spacedBy(12.px)) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        next.arabic,
                        modifier = Modifier.alignByBaseline(),
                        fontFamily = Tajawal,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 34.tx,
                        color = LocalAccent.current,
                        style = LocalTextStyle.current.arabicSafe(),
                    )
                }
                Text(
                    "${HomeFormat.clock(nextTime)} ${HomeFormat.amPm(nextTime)}",
                    modifier = Modifier.alignByBaseline(),
                    fontFamily = Nunito,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 24.tx,
                    color = CozyColors.Text,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = TABULAR),
                )
            }
            val remaining = next.remaining
            Row(horizontalArrangement = Arrangement.spacedBy(8.px)) {
                if (remaining != null) {
                    Text(
                        "${next.english} in ${Countdown.english(remaining)} ·",
                        modifier = Modifier.alignByBaseline(),
                        fontFamily = Nunito,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.tx,
                        color = CozyColors.TextFaint,
                    )
                }
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        box.countdown,
                        modifier = Modifier.alignByBaseline(),
                        fontFamily = Tajawal,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.tx,
                        color = CozyColors.TextFaint,
                        style = LocalTextStyle.current.arabicSafe(),
                    )
                }
            }
        }
    }
}

/**
 * Bottom-right: photo icon · the caption from the file name ("Family moments" when it has none) · the
 * date (bold, if [showDate]) · slideshow dots. One line; a long caption ends in "…".
 */
@Composable
private fun PhotoModeLabel(slideshow: PhotoSlideshowState, showDate: Boolean, modifier: Modifier) {
    val photo = slideshow.photo ?: return
    val shape = RoundedCornerShape(36.px)
    val (pages, page) = slideshow.dots
    val every = slideshow.everyMinutes
    val secondsLeft = rememberPhotoSecondsLeft(every)
    Column(
        modifier = modifier
            .widthIn(max = LABEL_MAX_W.px)
            .width(IntrinsicSize.Max)
            .glass(shape)
            .padding(horizontal = 28.px),
    ) {
        LabelLine(photo, showDate, pages, page)
        // 0.9.2: "Next photo in 0:42" and a bar that drains until the next photo; only when there's a next one.
        if (slideshow.count > 1) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = COUNTDOWN_BOTTOM.px),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.px),
            ) {
                NextPhotoText(secondsLeft)
                PhotoCountdownBar(secondsLeft, every, Modifier.weight(1f))
            }
        }
    }
}

/** "Next photo in m:ss": its own scope, so the once-a-second tick recomposes only this text. */
@Composable
private fun NextPhotoText(secondsLeft: State<Int>) {
    Text(
        "Next photo in ${Slideshow.label(secondsLeft.value)}",
        fontFamily = Nunito,
        fontWeight = FontWeight.Bold,
        fontSize = 18.tx,
        color = CozyColors.TextFaint,
        maxLines = 1,
        softWrap = false,
        style = LocalTextStyle.current.copy(fontFeatureSettings = TABULAR),
    )
}

/** Photo icon · caption · date · dots: the label's 72 px line. */
@Composable
private fun LabelLine(photo: ScreenPhoto, showDate: Boolean, pages: Int, page: Int) {
    Row(
        modifier = Modifier.height(72.px),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.px),
    ) {
        Image(CozyIcons.Photo, null, Modifier.size(27.px), colorFilter = ColorFilter.tint(CozyColors.TextMuted))
        val caption = PhotoCaption.labelTitle(photo.name)
        Box(Modifier.weight(1f, fill = false)) {
            if (PhotoCaption.isArabic(caption)) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        caption,
                        fontFamily = Tajawal,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.tx,
                        color = CozyColors.TextMuted,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        style = LocalTextStyle.current.arabicSafe(),
                    )
                }
            } else {
                Text(
                    caption,
                    fontFamily = Nunito,
                    fontWeight = FontWeight.Bold,
                    fontSize = 23.tx,
                    color = CozyColors.TextMuted,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        val date = if (showDate) PhotoCaption.date(photo.taken) else null
        if (date != null) {
            Text(date, fontFamily = Nunito, fontWeight = FontWeight.Black, fontSize = 28.tx, color = CozyColors.Text, maxLines = 1, softWrap = false)
        }
        if (pages > 1) {
            val on = CozyColors.Text
            Row(horizontalArrangement = Arrangement.spacedBy(7.px), verticalAlignment = Alignment.CenterVertically) {
                repeat(pages) { i ->
                    val current = i == page
                    Box(
                        Modifier
                            .size(width = if (current) 26.px else 9.px, height = 9.px)
                            .background(if (current) on else on.copy(alpha = 0.45f), RoundedCornerShape(50)),
                    )
                }
            }
        }
    }
}

private const val TABULAR = "tnum"
private const val CROSSFADE_MS = 1000
private const val HINT_MS = 4_000L
private const val HINT_ALPHA = 0.85f
/** The board puts the corner cards 54 px from the bottom (inside the 48 px safe line). */
private const val BOTTOM = 54
/** The label never grows past this (hi-fi px); a longer caption ends in "…". */
private const val LABEL_MAX_W = 900
/** Space under the countdown line, inside the label (hi-fi px). */
private const val COUNTDOWN_BOTTOM = 20
private val SHADE = Color(0xFF140E0A)
