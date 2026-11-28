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
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.tv.material3.Text
import com.rabuaysheh.tvcozyui.photos.FrameMath
import com.rabuaysheh.tvcozyui.photos.Photo
import com.rabuaysheh.tvcozyui.photos.PhotoCaption
import com.rabuaysheh.tvcozyui.photos.PhotoSlideshowState
import com.rabuaysheh.tvcozyui.photos.PhotoSource
import com.rabuaysheh.tvcozyui.photos.Slideshow
import com.rabuaysheh.tvcozyui.prayer.HouseMood
import com.rabuaysheh.tvcozyui.ui.components.glass
import com.rabuaysheh.tvcozyui.ui.theme.CozyColors
import com.rabuaysheh.tvcozyui.ui.theme.CozyIcons
import com.rabuaysheh.tvcozyui.ui.theme.Nunito
import com.rabuaysheh.tvcozyui.ui.theme.Tajawal
import com.rabuaysheh.tvcozyui.ui.theme.px
import com.rabuaysheh.tvcozyui.ui.theme.tx
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/** What the photo card shows: a decoded photo, or the empty slot with a hint. */
private sealed interface FrameContent {
    data class Picture(val photo: Photo) : FrameContent
    data class Empty(val subtitle: String) : FrameContent
}

/**
 * v2 "Family moments": two glass cards, 28 px apart. Left (1133): the photo hugs the card's left
 * edge, whole (never cropped), at most 760 wide, with the caption 40 px after its right edge.
 * Right (567): the little house, whose scene follows the prayer time, with the prayer name tag.
 * Neither is focusable, so the D-pad order and the safe area are untouched.
 */
@Composable
fun PhotoFrame(slideshow: PhotoSlideshowState, mood: HouseMood, tag: String) {
    Row(
        modifier = Modifier.fillMaxWidth().height(FrameMath.FRAME_H.px),
        horizontalArrangement = Arrangement.spacedBy(FrameMath.GAP.px),
    ) {
        PhotoCard(slideshow, Modifier.width(FrameMath.PHOTO_CARD_W.px).fillMaxHeight())
        HouseCard(mood, tag, Modifier.width(FrameMath.HOUSE_CARD_W.px).fillMaxHeight())
    }
}

@Composable
private fun PhotoCard(slideshow: PhotoSlideshowState, modifier: Modifier) {
    val shape = RoundedCornerShape(FrameMath.RADIUS.px)
    val photo = slideshow.photo
    val content: FrameContent = if (photo != null) {
        FrameContent.Picture(photo)
    } else {
        FrameContent.Empty(placeholderSubtitle(slideshow.source, slideshow.unreadable))
    }
    val (pages, page) = if (photo != null) slideshow.dots else (0 to 0)
    Box(modifier.glass(shape).clip(shape)) {
        // The largest slot a photo can take: photos are decoded to fit it (≤ 760×340, about 1 MB).
        Spacer(Modifier.size(FrameMath.PHOTO_MAX_W.px, FrameMath.PHOTO_H.px).onSizeChanged { slideshow.boxSize = it })
        Crossfade(targetState = content, animationSpec = tween(CROSSFADE_MS), label = "photo") { c ->
            Box(Modifier.fillMaxSize()) {
                when (c) {
                    is FrameContent.Picture -> {
                        val bitmap = remember(c.photo) { c.photo.bitmap.asImageBitmap() }
                        val density = LocalDensity.current
                        val w = with(density) { bitmap.width.toDp() }
                        val h = with(density) { bitmap.height.toDp() }
                        // Full-height slot at the left edge; a panorama gets thin bars above and below.
                        Box(
                            Modifier.width(w).fillMaxHeight().background(CozyColors.PhotoBg),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(bitmap, contentDescription = null, contentScale = ContentScale.FillBounds, modifier = Modifier.size(w, h))
                        }
                        Caption(
                            left = w + FrameMath.CAPTION_GAP.px,
                            title = PhotoCaption.title(c.photo.name),
                            subtitle = PhotoCaption.date(c.photo.taken),
                        )
                    }
                    is FrameContent.Empty -> {
                        EmptySlot()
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

/** The 4:3 slot shown with no photos: a dashed outline and a picture icon. */
@Composable
private fun EmptySlot() {
    val line = CozyColors.Line
    val dash = 3.px
    val inset = 14.px
    val radius = 18.px
    Box(
        Modifier
            .width(FrameMath.EMPTY_W.px)
            .fillMaxHeight()
            .background(CozyColors.Surface)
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

@Composable
private fun BoxScope.Caption(left: Dp, title: String?, subtitle: String?) {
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
            fontSize = 18.tx,
            letterSpacing = 2.5.tx,
            color = CozyColors.Top,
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
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.tx,
                color = CozyColors.TextMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private const val CROSSFADE_MS = 1000
private const val PLACEHOLDER_TITLE = "Your family photos go here"

/** The hint under the title: what to do to get photos on screen. */
private fun placeholderSubtitle(source: PhotoSource?, unreadable: Boolean): String = when {
    unreadable -> "Couldn't open the photos in CozyPhotos"
    source is PhotoSource.NoDrive -> "Plug in the photos USB"
    source is PhotoSource.Empty -> "Add photos to CozyPhotos"
    source is PhotoSource.NoPermission -> "Photo access is off for Cozy Home"
    else -> "Slideshow from the photos folder · changes every ${Slideshow.INTERVAL_MINUTES} minutes"
}

/** Up to 5 dots, 10 px; the current one a 28 px pill. No pill behind them. */
@Composable
private fun PageDots(count: Int, active: Int, modifier: Modifier) {
    val on = CozyColors.Text
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(10.px)) {
        repeat(count) { i ->
            val current = i == active
            Box(
                Modifier
                    .size(width = if (current) 28.px else 10.px, height = 10.px)
                    .background(if (current) on else on.copy(alpha = 0.35f), RoundedCornerShape(50)),
            )
        }
    }
}

// ---- House card ----

/**
 * The house card: one little house under a sky that follows the prayer time (lo-fi "six moods"),
 * drawn as vectors and cached; it redraws only when the mood changes (a 1 s crossfade).
 */
@Composable
private fun HouseCard(mood: HouseMood, tag: String, modifier: Modifier) {
    val shape = RoundedCornerShape(FrameMath.RADIUS.px)
    Box(modifier.glass(shape).clip(shape)) {
        Crossfade(targetState = mood, animationSpec = tween(CROSSFADE_MS), label = "house") { m ->
            // Offscreen layer: the scene's paths are drawn once into a texture and reused every frame.
            Box(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.houseScene(SCENES.getValue(m)))
        }
        HouseTag(tag, SCENES.getValue(mood).night, Modifier.align(Alignment.TopStart).padding(start = 20.px, top = 18.px))
    }
}

/** The prayer name on a small glass pill (Tajawal 24/700). */
@Composable
private fun HouseTag(text: String, night: Boolean, modifier: Modifier) {
    val shape = RoundedCornerShape(50)
    val fill = if (night) Color(0x7314102A) else Color.White.copy(alpha = 0.72f)
    val ink = if (night) Color.White else Color(0xFF2A211B)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(modifier.glass(shape, fill = fill, shadow = false).padding(horizontal = 18.px, vertical = 4.px)) {
            Text(text, fontFamily = Tajawal, fontWeight = FontWeight.Bold, fontSize = 24.tx, color = ink)
        }
    }
}

/** Colours and sun/moon placement for one mood, in the scene's 572×332 drawing space. */
private data class Scene(
    val skyTop: Color,
    val skyBottom: Color,
    val hill: Color,
    val ground: Color,
    val house: Color,
    val roof: Color,
    val window: Color,
    val door: Color,
    val night: Boolean,
    val sun: Offset? = null,
    val sunColor: Color = Color(0xFFFFD27A),
    val rays: Boolean = true,
    val moon: Offset? = null,
    val stars: Float = 0f,
    val glow: Color? = null,
    /** +1 long shadow to the right, -1 to the left, 0 short under the house, null none. */
    val shadow: Int? = null,
)

private val SCENES: Map<HouseMood, Scene> = mapOf(
    HouseMood.FAJR to Scene(
        skyTop = Color(0xFF2A2F5C), skyBottom = Color(0xFF7A7AA8), hill = Color(0xFF3E3A6E), ground = Color(0xFF2E2A58),
        house = Color(0xFF2B2550), roof = Color(0xFF1F1A40), window = Color(0xFFFFD27A), door = Color(0xFF1F1A40),
        night = true, stars = 0.55f, glow = Color(0xFFF2C9A0),
    ),
    HouseMood.MORNING to Scene(
        skyTop = Color(0xFFA9D3EC), skyBottom = Color(0xFFF7E2C0), hill = Color(0xFFE8C59A), ground = Color(0xFFD6A472),
        house = Color(0xFF9A6646), roof = Color(0xFF7A4B31), window = Color(0xFFFFF1CF), door = Color(0xFF7A4B31),
        night = false, sun = Offset(92f, 176f), shadow = 1,
    ),
    HouseMood.DHUHR to Scene(
        skyTop = Color(0xFF8EC8EE), skyBottom = Color(0xFFE9F3F8), hill = Color(0xFFE8C59A), ground = Color(0xFFD6A472),
        house = Color(0xFF9A6646), roof = Color(0xFF7A4B31), window = Color(0xFFFFF1CF), door = Color(0xFF7A4B31),
        night = false, sun = Offset(286f, 62f), shadow = 0,
    ),
    HouseMood.ASR to Scene(
        skyTop = Color(0xFFF3C98B), skyBottom = Color(0xFFF9E8C8), hill = Color(0xFFE2B47E), ground = Color(0xFFCF9A62),
        house = Color(0xFF9A6646), roof = Color(0xFF7A4B31), window = Color(0xFFFFF1CF), door = Color(0xFF7A4B31),
        night = false, sun = Offset(446f, 118f), sunColor = Color(0xFFFFC25A), shadow = -1,
    ),
    HouseMood.MAGHRIB to Scene(
        skyTop = Color(0xFF5B2D6E), skyBottom = Color(0xFFE8913A), hill = Color(0xFF6E3570), ground = Color(0xFF4A2A5E),
        house = Color(0xFF3A1F4A), roof = Color(0xFF24143A), window = Color(0xFFFFD27A), door = Color(0xFF24143A),
        night = true, sun = Offset(470f, 236f), sunColor = Color(0xFFFFB36B), rays = false,
    ),
    HouseMood.ISHA to Scene(
        skyTop = Color(0xFF1E1748), skyBottom = Color(0xFF5B2D6E), hill = Color(0xFF4A2A6E), ground = Color(0xFF34205A),
        house = Color(0xFF24184A), roof = Color(0xFF1A1238), window = Color(0xFFFFD27A), door = Color(0xFF1A1238),
        night = true, moon = Offset(446f, 84f), stars = 0.8f,
    ),
)

private const val SCENE_W = 572f
private const val SCENE_H = 332f

private val hillPath = PathParser().parsePathString("M0 238 Q 150 205 300 232 T 572 222 V332 H0Z").toPath()
private val groundPath = PathParser().parsePathString("M0 296 Q 286 284 572 298 V332 H0Z").toPath()
private val roofPath = PathParser().parsePathString("M196 176 L286 120 L376 176Z").toPath()
private val starSpots = listOf(
    // None in the top-left corner, where the prayer name tag sits.
    Offset(170f, 74f), Offset(250f, 30f), Offset(330f, 60f),
    Offset(520f, 40f), Offset(500f, 140f), Offset(200f, 118f), Offset(96f, 120f),
)

/** Draws [scene] filling the card (CSS "slice": scaled to cover, centred). */
private fun Modifier.houseScene(scene: Scene): Modifier = drawWithCache {
    val s = max(size.width / SCENE_W, size.height / SCENE_H)
    val dx = (size.width - SCENE_W * s) / 2f
    val dy = (size.height - SCENE_H * s) / 2f
    val sky = Brush.verticalGradient(listOf(scene.skyTop, scene.skyBottom), startY = 0f, endY = 250f)
    onDrawBehind {
        withTransform({
            translate(dx, dy)
            scale(s, s, pivot = Offset.Zero)
        }) { drawHouseScene(scene, sky) }
    }
}

private fun DrawScope.drawHouseScene(scene: Scene, sky: Brush) {
    drawRect(sky, size = Size(SCENE_W, SCENE_H))
    scene.glow?.let { glow ->
        withTransform({ scale(1f, 70f / 220f, pivot = Offset(120f, 240f)) }) {
            drawCircle(
                Brush.radialGradient(listOf(glow.copy(alpha = 0.75f), glow.copy(alpha = 0f)), center = Offset(120f, 240f), radius = 220f),
                radius = 220f,
                center = Offset(120f, 240f),
            )
        }
    }
    if (scene.stars > 0f) {
        starSpots.forEach { p ->
            drawLine(Color.White, Offset(p.x - 5f, p.y), Offset(p.x + 5f, p.y), strokeWidth = 2.5f, cap = StrokeCap.Round, alpha = scene.stars)
            drawLine(Color.White, Offset(p.x, p.y - 5f), Offset(p.x, p.y + 5f), strokeWidth = 2.5f, cap = StrokeCap.Round, alpha = scene.stars)
        }
    }
    scene.moon?.let { m ->
        drawCircle(Color(0xFFFFE7B0), radius = 34f, center = m)
        drawCircle(scene.skyTop, radius = 30f, center = Offset(m.x + 18f, m.y - 10f))
    }
    scene.sun?.let { c ->
        if (scene.rays) {
            for (k in 0 until 8) {
                val a = Math.toRadians(k * 45.0)
                val from = Offset(c.x + cos(a).toFloat() * 44f, c.y + sin(a).toFloat() * 44f)
                val to = Offset(c.x + cos(a).toFloat() * 56f, c.y + sin(a).toFloat() * 56f)
                drawLine(scene.sunColor, from, to, strokeWidth = 4f, cap = StrokeCap.Round, alpha = 0.8f)
            }
        }
        drawCircle(scene.sunColor, radius = 32f, center = c)
    }
    // The hill is drawn after the sun, so the Maghrib sun sits half behind it.
    drawPath(hillPath, scene.hill)
    when (scene.shadow) {
        1 -> drawPath(shadowPath(right = true), Color.Black, alpha = 0.16f)
        -1 -> drawPath(shadowPath(right = false), Color.Black, alpha = 0.16f)
        0 -> drawOval(Color.Black, topLeft = Offset(190f, 294f), size = Size(192f, 16f), alpha = 0.14f)
        else -> {}
    }
    drawPath(roofPath, scene.roof)
    drawRect(scene.house, topLeft = Offset(206f, 176f), size = Size(160f, 126f))
    val r = CornerRadius(3f)
    drawRoundRect(scene.window, Offset(226f, 200f), Size(38f, 36f), r)
    drawRoundRect(scene.window, Offset(308f, 200f), Size(38f, 36f), r, alpha = 0.9f)
    drawRoundRect(scene.door, Offset(270f, 246f), Size(32f, 56f), CornerRadius(2f))
    drawPath(groundPath, scene.ground)
}

private fun shadowPath(right: Boolean) = androidx.compose.ui.graphics.Path().apply {
    if (right) {
        moveTo(366f, 290f); lineTo(540f, 300f); lineTo(530f, 314f); lineTo(366f, 304f)
    } else {
        moveTo(206f, 290f); lineTo(32f, 300f); lineTo(42f, 314f); lineTo(206f, 304f)
    }
    close()
}
