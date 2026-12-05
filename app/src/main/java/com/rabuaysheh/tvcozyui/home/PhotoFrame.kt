package com.rabuaysheh.tvcozyui.home

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.Text
import com.rabuaysheh.tvcozyui.photos.FrameMath
import com.rabuaysheh.tvcozyui.photos.PhotoCaption
import com.rabuaysheh.tvcozyui.photos.PhotoSlideshowState
import com.rabuaysheh.tvcozyui.photos.PhotoSource
import com.rabuaysheh.tvcozyui.photos.ScreenPhoto
import com.rabuaysheh.tvcozyui.ui.components.glass
import com.rabuaysheh.tvcozyui.ui.theme.CozyColors
import com.rabuaysheh.tvcozyui.ui.theme.CozyIcons
import com.rabuaysheh.tvcozyui.ui.theme.Nunito
import com.rabuaysheh.tvcozyui.ui.theme.Tajawal
import com.rabuaysheh.tvcozyui.ui.theme.arabicSafe
import com.rabuaysheh.tvcozyui.ui.theme.px
import com.rabuaysheh.tvcozyui.ui.theme.tx

/** What the photo card shows: a decoded photo, or the empty slot with a hint. */
private sealed interface FrameContent {
    data class Picture(val photo: ScreenPhoto) : FrameContent
    data class Empty(val subtitle: String) : FrameContent
}

/**
 * 0.9.0 "Family moments" row (the 0.7 layout, mock Option B): two glass cards, 28 px apart, 340 tall.
 * Left (1133): the photo, whole, 5 px inside the card, with the caption 40 px after its right edge and
 * the slideshow dots top-right. Right (567): [side], the prayer box. Neither is focusable, so the D-pad
 * order and the safe area are untouched.
 */
@Composable
fun PhotoFrame(slideshow: PhotoSlideshowState, showDate: Boolean = true, side: @Composable (Modifier) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().height(FrameMath.FRAME_H.px),
        horizontalArrangement = Arrangement.spacedBy(FrameMath.GAP.px),
    ) {
        PhotoCard(slideshow, showDate, Modifier.width(FrameMath.PHOTO_CARD_W.px).fillMaxHeight())
        side(Modifier.width(FrameMath.PRAYER_BOX_W.px).fillMaxHeight())
    }
}

@Composable
private fun PhotoCard(slideshow: PhotoSlideshowState, showDate: Boolean, modifier: Modifier) {
    val shape = RoundedCornerShape(FrameMath.RADIUS.px)
    val photo = slideshow.photo
    val content: FrameContent = if (photo != null) {
        FrameContent.Picture(photo)
    } else {
        FrameContent.Empty(placeholderSubtitle(slideshow.source, slideshow.unreadable, slideshow.everyMinutes))
    }
    val (pages, page) = if (photo != null) slideshow.dots else (0 to 0)
    // 0.9.2: a bar under the caption drains until the next photo; only when there's a next photo.
    val every = slideshow.everyMinutes
    val secondsLeft = rememberPhotoSecondsLeft(every)
    val countdown = slideshow.count > 1
    Box(modifier.glass(shape)) {
        Crossfade(targetState = content, animationSpec = tween(CROSSFADE_MS), label = "photo") { c ->
            Box(Modifier.fillMaxSize()) {
                when (c) {
                    is FrameContent.Picture -> {
                        val bitmap = remember(c.photo) { c.photo.frame.asImageBitmap() }
                        val (w, h) = FrameMath.photoSize(bitmap.width, bitmap.height)
                        PhotoSlot(w) {
                            // Whole photo, no border; a panorama is centred with the card showing above and below.
                            Image(
                                bitmap,
                                contentDescription = null,
                                contentScale = ContentScale.FillBounds,
                                modifier = Modifier.size(w.px, h.px).clip(RoundedCornerShape(FrameMath.PHOTO_RADIUS.px)),
                            )
                        }
                        Caption(
                            left = FrameMath.captionLeft(w).px,
                            title = PhotoCaption.title(c.photo.name),
                            subtitle = if (showDate) PhotoCaption.date(c.photo.taken) else null,
                            bar = if (countdown) {
                                { PhotoCountdownBar(secondsLeft, every, Modifier.fillMaxWidth().padding(top = BAR_GAP.px)) }
                            } else {
                                null
                            },
                        )
                    }
                    is FrameContent.Empty -> {
                        PhotoSlot(FrameMath.EMPTY_W) { EmptySlot() }
                        Caption(left = FrameMath.captionLeft(FrameMath.EMPTY_W).px, title = PLACEHOLDER_TITLE, subtitle = c.subtitle)
                    }
                }
            }
        }
        if (pages > 1) {
            PageDots(pages, page, Modifier.align(Alignment.TopEnd).padding(top = FrameMath.DOTS_TOP.px, end = FrameMath.DOTS_RIGHT.px))
        }
    }
}

/** The photo's place: [width] wide, full height less the 5 px insets, at the card's left. */
@Composable
private fun PhotoSlot(width: Int, content: @Composable BoxScope.() -> Unit) {
    Box(
        Modifier
            .padding(FrameMath.PHOTO_INSET.px)
            .width(width.px)
            .fillMaxHeight(),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/** The 4:3 slot shown with no photos: a dashed outline and a picture icon. */
@Composable
private fun EmptySlot() {
    val line = CozyColors.Line
    val dash = 3.px
    val inset = 14.px
    val radius = 18.px
    val shape = RoundedCornerShape(FrameMath.PHOTO_RADIUS.px)
    Box(
        Modifier
            .fillMaxSize()
            .background(CozyColors.Surface, shape)
            .drawBehind {
                val i = inset.toPx()
                drawRoundRect(
                    line,
                    topLeft = Offset(i, i),
                    size = Size(size.width - 2 * i, size.height - 2 * i),
                    cornerRadius = CornerRadius(radius.toPx()),
                    style = Stroke(dash.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))),
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Image(CozyIcons.Photo, null, Modifier.size(64.px), colorFilter = ColorFilter.tint(CozyColors.TextFaint))
    }
}

/** FAMILY MOMENTS · the title from the file name · the date (mock Option B sizes). */
@Composable
private fun BoxScope.Caption(left: Dp, title: String?, subtitle: String?, bar: (@Composable () -> Unit)? = null) {
    val width = (FrameMath.PHOTO_CARD_W - FrameMath.CAPTION_RIGHT).px - left
    Column(
        modifier = Modifier
            .align(Alignment.BottomStart)
            .padding(start = left, bottom = FrameMath.CAPTION_BOTTOM.px)
            .width(width),
        verticalArrangement = Arrangement.spacedBy(6.px),
    ) {
        Text(
            text = "FAMILY MOMENTS",
            fontFamily = Nunito,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 16.tx,
            letterSpacing = 2.tx,
            color = CozyColors.TextMuted,
        )
        if (title != null) {
            if (PhotoCaption.isArabic(title)) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = title,
                        fontFamily = Tajawal,
                        fontWeight = FontWeight.Bold,
                        fontSize = 40.tx,
                        color = CozyColors.Text,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        style = LocalTextStyle.current.arabicSafe(),
                    )
                }
            } else {
                Text(
                    text = title,
                    fontFamily = Nunito,
                    fontWeight = FontWeight.Black,
                    fontSize = 40.tx,
                    letterSpacing = (-0.4).tx,
                    color = CozyColors.Text,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (subtitle != null) {
            Text(
                text = subtitle,
                fontFamily = Nunito,
                fontWeight = FontWeight.Bold,
                fontSize = 20.tx,
                color = CozyColors.TextMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        bar?.invoke()
    }
}

private const val CROSSFADE_MS = 1000
/** Space above the countdown bar, on top of the caption's 6 px line gap (hi-fi px). */
private const val BAR_GAP = 8
private const val PLACEHOLDER_TITLE = "Your family photos go here"

/** The hint under the title: what to do to get photos on screen. */
private fun placeholderSubtitle(source: PhotoSource?, unreadable: Boolean, every: Int): String = when {
    unreadable -> "Couldn't open the photos in CozyPhotos"
    source is PhotoSource.NoDrive -> "Plug in the photos USB"
    source is PhotoSource.Empty -> "Add photos to CozyPhotos"
    source is PhotoSource.NoPermission -> "Photo access is off for Cozy Home"
    else -> "Slideshow from the photos folder · changes every $every minutes"
}

/** Up to 5 dots, 10 px, 10 apart; the current one a 28 px pill, the others at 50%. No pill behind them. */
@Composable
private fun PageDots(count: Int, active: Int, modifier: Modifier) {
    val on = CozyColors.Text
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(10.px)) {
        repeat(count) { i ->
            val current = i == active
            Box(
                Modifier
                    .size(width = if (current) 28.px else 10.px, height = 10.px)
                    .background(if (current) on else on.copy(alpha = 0.5f), RoundedCornerShape(50)),
            )
        }
    }
}
