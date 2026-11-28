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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.tv.material3.Text
import com.rabuaysheh.tvcozyui.photos.FrameMath
import com.rabuaysheh.tvcozyui.photos.Photo
import com.rabuaysheh.tvcozyui.photos.PhotoCaption
import com.rabuaysheh.tvcozyui.photos.PhotoSlideshowState
import com.rabuaysheh.tvcozyui.photos.PhotoSource
import com.rabuaysheh.tvcozyui.photos.Slideshow
import com.rabuaysheh.tvcozyui.ui.theme.CozyColors
import com.rabuaysheh.tvcozyui.ui.theme.LocalAccent
import com.rabuaysheh.tvcozyui.ui.theme.Nunito
import com.rabuaysheh.tvcozyui.ui.theme.Tajawal
import com.rabuaysheh.tvcozyui.ui.theme.px
import com.rabuaysheh.tvcozyui.ui.theme.tx
import kotlin.math.max

/** What the frame shows: a decoded photo, or the night scene with a hint. */
private sealed interface FrameContent {
    data class Picture(val photo: Photo) : FrameContent
    data class Scene(val subtitle: String) : FrameContent
}

/**
 * "Family moments": full-width frame, 340 px tall, radius 28, with the hi-fi's still night scene
 * behind everything. Each USB photo sits whole (resized to fit, never cropped) in a 16:9 box with
 * 20 px corners, centred between the caption and the dots, and crossfades over 1 s (no zoom, no drift).
 * With no drive or no photos the box is empty and the caption says what to do.
 * Not focusable, so it never moves the D-pad order or leaves the safe area.
 */
@Composable
fun PhotoFrame(slideshow: PhotoSlideshowState) {
    val shape = RoundedCornerShape(28.px)
    val photo = slideshow.photo
    val content: FrameContent = if (photo != null) {
        FrameContent.Picture(photo)
    } else {
        FrameContent.Scene(placeholderSubtitle(slideshow.source, slideshow.unreadable))
    }
    val (pages, page) = if (photo != null) slideshow.dots else PLACEHOLDER_DOTS
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(FrameMath.FRAME_H.px)
            .clip(shape)
            .background(CozyColors.PhotoBg)
            .nightScene()
            .background(Shade),
    ) {
        Box(
            Modifier
                .offset(x = FrameMath.BOX_LEFT.px)
                .size(FrameMath.BOX_W.px, FrameMath.BOX_H.px)
                .onSizeChanged { slideshow.boxSize = it },
        ) {
            Crossfade(targetState = photo, animationSpec = tween(CROSSFADE_MS), label = "photo") { p ->
                if (p != null) {
                    val bitmap = remember(p) { p.bitmap.asImageBitmap() }
                    Image(
                        bitmap = bitmap,
                        contentDescription = null,
                        contentScale = ContentScale.FillBounds,
                        // The largest size with the photo's shape that fits the box, centred.
                        modifier = Modifier
                            .fillMaxSize()
                            .wrapContentSize()
                            .aspectRatio(bitmap.width.toFloat() / bitmap.height)
                            .clip(RoundedCornerShape(FrameMath.BOX_RADIUS.px)),
                    )
                }
            }
        }
        Crossfade(targetState = content, animationSpec = tween(CROSSFADE_MS), label = "caption") { c ->
            Box(Modifier.fillMaxSize()) {
                when (c) {
                    is FrameContent.Picture -> Caption(
                        title = PhotoCaption.title(c.photo.name),
                        subtitle = PhotoCaption.date(c.photo.taken),
                    )
                    is FrameContent.Scene -> Caption(title = PLACEHOLDER_TITLE, subtitle = c.subtitle)
                }
            }
        }
        PageDots(pages, page, Modifier.align(Alignment.BottomEnd).padding(end = FrameMath.DOTS_RIGHT.px, bottom = 40.px))
    }
}

@Composable
private fun BoxScope.Caption(title: String?, subtitle: String?) {
    Column(
        modifier = Modifier
            .align(Alignment.BottomStart)
            .padding(start = FrameMath.CAPTION_LEFT.px, bottom = 36.px)
            .widthIn(max = FrameMath.CAPTION_MAX_W.px),
        verticalArrangement = Arrangement.spacedBy(6.px),
    ) {
        Text(
            text = "FAMILY MOMENTS",
            fontFamily = Nunito,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 18.tx,
            letterSpacing = 2.5.tx,
            color = LocalAccent.current,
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
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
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
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (subtitle != null) {
            Text(
                text = subtitle,
                fontFamily = Nunito,
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.tx,
                color = CozyColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private const val CROSSFADE_MS = 1000
private const val PLACEHOLDER_TITLE = "Your family photos go here"
private val PLACEHOLDER_DOTS = 4 to 0

/** The hint under the night scene: what to do to get photos on screen. */
private fun placeholderSubtitle(source: PhotoSource?, unreadable: Boolean): String = when {
    unreadable -> "Couldn't open the photos in CozyPhotos"
    source is PhotoSource.NoDrive -> "Plug in the photos USB"
    source is PhotoSource.Empty -> "Add photos to CozyPhotos"
    source is PhotoSource.NoPermission -> "Photo access is off for Cozy Home"
    else -> "Slideshow from the photos folder · changes every ${Slideshow.INTERVAL_MINUTES} minutes"
}

@Composable
private fun PageDots(count: Int, active: Int, modifier: Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(10.px)) {
        repeat(count) { i ->
            val on = i == active
            Box(
                Modifier
                    .size(width = if (on) 28.px else 10.px, height = 10.px)
                    .background(if (on) CozyColors.Text else CozyColors.Text.copy(alpha = 0.35f), RoundedCornerShape(50)),
            )
        }
    }
}

/** Left-to-right dark gradient so the caption reads on any picture. */
private val Shade = Brush.horizontalGradient(
    0f to Color(20, 14, 10).copy(alpha = 0.78f),
    0.45f to Color(20, 14, 10).copy(alpha = 0.25f),
    0.70f to Color.Transparent,
)

// ---- Night-scene placeholder, drawn from the hi-fi's SVG (viewBox 1600×360, "slice" fit). ----

private const val VB_W = 1600f
private const val VB_H = 360f

/** The hi-fi's scene box is 6% bigger on every side and starts at scale 1.02; we keep that framing, still. */
private const val SCENE_SCALE = 1.12f * 1.02f

private val hill1 = PathParser().parsePathString(
    "M0 250 C 260 190 480 230 720 205 C 980 178 1220 240 1600 200 L1600 360 L0 360Z",
).toPath()
private val hill2 = PathParser().parsePathString(
    "M0 300 C 300 255 560 300 860 270 C 1120 244 1380 300 1600 275 L1600 360 L0 360Z",
).toPath()
private val roof = PathParser().parsePathString("M-14 44 L85 -6 L184 44Z").toPath()

private val stars = listOf(
    Triple(980f, 60f, 2f), Triple(1080f, 120f, 1.6f), Triple(1400f, 50f, 2.2f),
    Triple(1480f, 140f, 1.6f), Triple(860f, 110f, 1.4f), Triple(1150f, 30f, 1.6f),
)

private fun Modifier.nightScene(): Modifier = drawWithCache {
    val boxW = size.width * SCENE_SCALE
    val boxH = size.height * SCENE_SCALE
    val s = max(boxW / VB_W, boxH / VB_H)
    val dx = (size.width - VB_W * s) / 2f
    val dy = (size.height - VB_H * s) / 2f
    onDrawBehind {
        withTransform({
            translate(dx, dy)
            scale(s, s, pivot = Offset.Zero)
        }) { drawScene() }
    }
}

private fun DrawScope.drawScene() {
    drawRect(Color(0xFF2A1E2A), size = Size(VB_W, VB_H))
    drawRect(Color(0xFF3B2630), topLeft = Offset(0f, 150f), size = Size(VB_W, 210f))
    drawCircle(Color(0xFFF6DDB4), radius = 40f, center = Offset(1240f, 112f))
    drawCircle(Color(0xFF2A1E2A), radius = 38f, center = Offset(1259f, 101f))
    stars.forEach { (x, y, r) -> drawCircle(Color(0xFFF6EBDD), radius = r, center = Offset(x, y), alpha = 0.7f) }
    drawPath(hill1, Color(0xFF5A3328))
    drawPath(hill2, Color(0xFF7A4432))
    translate(1010f, 168f) {
        drawRect(Color(0xFF3A241E), topLeft = Offset(0f, 40f), size = Size(170f, 92f))
        drawPath(roof, Color(0xFF2E1C17))
        val window = Color(0xFFF2B66D)
        drawRoundRect(window, Offset(24f, 66f), Size(34f, 34f), CornerRadius(3f))
        drawRoundRect(window, Offset(108f, 66f), Size(34f, 34f), CornerRadius(3f), alpha = 0.85f)
        drawRoundRect(Color(0xFF24160F), Offset(70f, 86f), Size(28f, 46f), CornerRadius(2f))
    }
}
