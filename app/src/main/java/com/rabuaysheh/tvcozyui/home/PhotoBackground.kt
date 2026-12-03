package com.rabuaysheh.tvcozyui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.rabuaysheh.tvcozyui.ui.theme.arabicSafe
import com.rabuaysheh.tvcozyui.ui.theme.Tajawal
import androidx.tv.material3.LocalTextStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.tv.material3.Text
import com.rabuaysheh.tvcozyui.photos.PhotoCaption
import com.rabuaysheh.tvcozyui.photos.PhotoSlideshowState
import com.rabuaysheh.tvcozyui.photos.PhotoSource
import com.rabuaysheh.tvcozyui.photos.ScreenPhoto
import com.rabuaysheh.tvcozyui.ui.components.GlassBackdrop
import com.rabuaysheh.tvcozyui.ui.components.GlassPhoto
import com.rabuaysheh.tvcozyui.ui.components.glass
import com.rabuaysheh.tvcozyui.ui.theme.CozyColors
import com.rabuaysheh.tvcozyui.ui.theme.CozyIcons
import com.rabuaysheh.tvcozyui.ui.theme.LocalLookProgress
import com.rabuaysheh.tvcozyui.ui.theme.Nunito
import com.rabuaysheh.tvcozyui.ui.theme.px
import com.rabuaysheh.tvcozyui.ui.theme.tx
import kotlin.math.roundToInt

/** One photo ready to draw: the 1920×1080 screen and its blurred 240×135 glass copy. */
internal class Shown(val name: String, val screen: ImageBitmap, val glass: ImageBitmap)

/**
 * The full-screen photo and the one before it (only during the 1 s crossfade), plus the glass
 * cards' blurred copies. At most two screen photos are held at a time.
 */
@Stable
class PhotoLayers internal constructor() {
    internal var current by mutableStateOf<Shown?>(null)
    internal var previous by mutableStateOf<Shown?>(null)
    internal var fading by mutableStateOf(false)
    val glass = GlassPhoto()
}

@Composable
fun rememberPhotoLayers(photo: ScreenPhoto?): PhotoLayers {
    val layers = remember { PhotoLayers() }
    LaunchedEffect(photo) {
        if (photo?.name == layers.current?.name) return@LaunchedEffect
        val next = photo?.let { Shown(it.name, it.screen.asImageBitmap(), it.glass.asImageBitmap()) }
        // A newer photo interrupting a crossfade: the half-shown one becomes the one fading out.
        layers.previous = layers.current
        layers.current = next
        layers.glass.previous = layers.glass.current
        layers.glass.current = next?.glass
        layers.glass.fade = 0f
        layers.fading = true
        val fade = Animatable(0f)
        fade.animateTo(1f, tween(CROSSFADE_MS)) { layers.glass.fade = value }
        layers.previous = null
        layers.glass.previous = null
        layers.fading = false
    }
    return layers
}

/**
 * v2 home background: the family photo over the whole screen (crossfading to the next one), or the
 * glowing backdrop when there's no photo; then the dark fades top and bottom that keep text readable.
 */
@Composable
fun PhotoBackground(layers: PhotoLayers) {
    val current = layers.current
    val previous = layers.previous
    Box(Modifier.fillMaxSize()) {
        // The glows only where they can be seen: no photo, or a first photo fading in over them.
        if (current == null || (layers.fading && previous == null)) GlassBackdrop()
        if (current != null || previous != null) {
            Canvas(Modifier.fillMaxSize()) {
                val dst = IntSize(size.width.roundToInt(), size.height.roundToInt())
                val f = layers.glass.fade
                previous?.let { drawPhoto(it.screen, dst, if (current == null) 1f - f else 1f) }
                current?.let { drawPhoto(it.screen, dst, f) }
            }
        }
        LegibilityShade()
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPhoto(image: ImageBitmap, dst: IntSize, alpha: Float) {
    if (alpha <= 0f) return
    drawImage(image, IntOffset.Zero, IntSize(image.width, image.height), IntOffset.Zero, dst, alpha = alpha, filterQuality = FilterQuality.Low)
}

/**
 * The hi-fi's "legibility shades": darker at the top (greeting, clock) and much darker at the bottom
 * (app rows), clear in between. Night uses the Main board's; day the lighter "Light smoke" one.
 */
@Composable
private fun LegibilityShade() {
    val t = LocalLookProgress.current
    Canvas(Modifier.fillMaxSize()) {
        if (t < 1f) drawRect(shade(NIGHT_SHADE, size), alpha = 1f - t)
        if (t > 0f) drawRect(shade(DAY_SHADE, size), alpha = t)
    }
}

private fun shade(stops: List<Pair<Float, Color>>, size: Size): Brush =
    Brush.verticalGradient(*stops.toTypedArray(), startY = 0f, endY = size.height)

private val NIGHT_INK = Color(0xFF140E0A)
private val DAY_INK = Color(0xFF1E1610)

/** linear-gradient(180deg, rgba(20,14,10,.55) 0%, .05 22%, 0 40%, .55 62%, .88 100%) */
private val NIGHT_SHADE = listOf(
    0f to NIGHT_INK.copy(alpha = 0.55f),
    0.22f to NIGHT_INK.copy(alpha = 0.05f),
    0.40f to NIGHT_INK.copy(alpha = 0f),
    0.62f to NIGHT_INK.copy(alpha = 0.55f),
    1f to NIGHT_INK.copy(alpha = 0.88f),
)

/** linear-gradient(180deg, rgba(30,22,16,.40) 0%, 0 30%, .12 55%, .60 100%) */
private val DAY_SHADE = listOf(
    0f to DAY_INK.copy(alpha = 0.40f),
    0.30f to DAY_INK.copy(alpha = 0f),
    0.55f to DAY_INK.copy(alpha = 0.12f),
    1f to DAY_INK.copy(alpha = 0.60f),
)

/**
 * The photo label, bottom-right on the safe-area lines (hi-fi): photo icon · the photo's caption from
 * its file name ("Family moments" when it has none, 0.8.2) · its date (bold) · slideshow dots. One line:
 * the pill grows with the caption up to [LABEL_MAX_W], then the caption ends in "…". With no photo it
 * says what to do instead. Not focusable.
 */
@Composable
fun PhotoLabel(slideshow: PhotoSlideshowState, modifier: Modifier = Modifier) {
    val photo = slideshow.photo
    val shape = RoundedCornerShape(30.px)
    val (pages, page) = if (photo != null) slideshow.dots else (0 to 0)
    Row(
        modifier = modifier
            .widthIn(max = LABEL_MAX_W.px)
            .height(60.px)
            .glass(shape)
            .padding(horizontal = 28.px),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.px),
    ) {
        Image(CozyIcons.Photo, contentDescription = null, modifier = Modifier.size(25.px), colorFilter = ColorFilter.tint(CozyColors.TextMuted))
        val caption = photo?.let { PhotoCaption.labelTitle(it.name) } ?: PhotoCaption.LABEL_FALLBACK
        Box(Modifier.weight(1f, fill = false)) {
            if (PhotoCaption.isArabic(caption)) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = caption,
                        fontFamily = Tajawal,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.tx,
                        color = CozyColors.Text,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        style = LocalTextStyle.current.arabicSafe(),
                    )
                }
            } else {
                Text(
                    text = caption,
                    fontFamily = Nunito,
                    fontWeight = FontWeight.Bold,
                    fontSize = 21.tx,
                    color = if (photo != null) CozyColors.Text else CozyColors.TextMuted,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        val date = photo?.let { PhotoCaption.date(it.taken) }
        val note = date ?: if (photo == null) placeholderHint(slideshow.source, slideshow.unreadable) else null
        if (note != null) {
            Text(
                text = note,
                fontFamily = Nunito,
                fontWeight = if (date != null) FontWeight.Black else FontWeight.Bold,
                fontSize = (if (date != null) 24 else 21).tx,
                color = CozyColors.Text,
                maxLines = 1,
                softWrap = false,
            )
        }
        if (pages > 1) PageDots(pages, page)
    }
}

/** The label never grows past this (hi-fi px); a longer caption ends in "…". */
private const val LABEL_MAX_W = 900

/** What to do to get photos on screen. */
private fun placeholderHint(source: PhotoSource?, unreadable: Boolean): String = when {
    unreadable -> "Couldn't open the photos in CozyPhotos"
    source is PhotoSource.NoDrive -> "Plug in the photos USB"
    source is PhotoSource.Empty -> "Add photos to CozyPhotos"
    source is PhotoSource.NoPermission -> "Photo access is off for Cozy Home"
    else -> "Looking for photos…"
}

/** Hi-fi dots: 9 px, the current one a 26 px pill, 7 px apart; the others at 45%. */
@Composable
private fun PageDots(count: Int, active: Int) {
    val on = CozyColors.Text
    Row(horizontalArrangement = Arrangement.spacedBy(7.px), verticalAlignment = Alignment.CenterVertically) {
        repeat(count) { i ->
            val current = i == active
            Box(
                Modifier
                    .size(width = if (current) 26.px else 9.px, height = 9.px)
                    .background(if (current) on else on.copy(alpha = 0.45f), RoundedCornerShape(50)),
            )
        }
    }
}

private const val CROSSFADE_MS = 1000
