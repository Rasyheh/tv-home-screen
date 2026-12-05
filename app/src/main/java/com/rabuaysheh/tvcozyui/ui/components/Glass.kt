package com.rabuaysheh.tvcozyui.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.rabuaysheh.tvcozyui.ui.theme.CozyPalette
import com.rabuaysheh.tvcozyui.ui.theme.CozyPalettes
import com.rabuaysheh.tvcozyui.ui.theme.LocalLookProgress
import com.rabuaysheh.tvcozyui.ui.theme.LocalDesignScale
import com.rabuaysheh.tvcozyui.ui.theme.LocalPalette
import com.rabuaysheh.tvcozyui.ui.theme.LocalThemeId
import com.rabuaysheh.tvcozyui.ui.theme.px

/**
 * The glowing backdrop behind the whole home screen. Each look's glows are drawn once into a small
 * 480×270 image (~0.5 MB) and stretched to full screen with smooth filtering: the glows are soft, so the
 * low resolution doesn't show, and nothing is drawn per frame but one bitmap. During the ~1 s switch at
 * Maghrib / sunrise the day image fades in over the night one (or back).
 */
@Composable
fun GlassBackdrop(modifier: Modifier = Modifier) {
    val theme = LocalThemeId.current
    val night = remember(theme) { backdropBitmap(CozyPalettes.night(theme)) }
    val day = remember(theme) { backdropBitmap(CozyPalettes.day(theme)) }
    val t = LocalLookProgress.current
    Canvas(modifier.fillMaxSize()) {
        val dst = IntSize(size.width.toInt() + 1, size.height.toInt() + 1)
        if (t < 1f) drawStretched(night, dst, 1f)
        if (t > 0f) drawStretched(day, dst, t)
    }
}

private fun DrawScope.drawStretched(image: ImageBitmap, dst: IntSize, alpha: Float) {
    drawImage(
        image,
        srcOffset = IntOffset.Zero,
        srcSize = IntSize(image.width, image.height),
        dstOffset = IntOffset.Zero,
        dstSize = dst,
        alpha = alpha,
        filterQuality = FilterQuality.Low,
    )
}

private const val BACKDROP_W = 480
private const val BACKDROP_H = 270

/** CSS `radial-gradient(ellipse rx ry at x y, colour 0%, transparent 70%)` layers on a solid colour. */
internal fun backdropBitmap(palette: CozyPalette): ImageBitmap {
    val bitmap = Bitmap.createBitmap(BACKDROP_W, BACKDROP_H, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(palette.background.toArgb())
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)
    // CSS paints the first gradient on top, so draw them last-to-first.
    for (g in palette.glows.asReversed()) {
        val cx = g.x * BACKDROP_W
        val cy = g.y * BACKDROP_H
        val rx = g.rx * BACKDROP_W
        val ry = g.ry * BACKDROP_H
        val solid = g.color.toArgb()
        val clear = g.color.copy(alpha = 0f).toArgb()
        val shader = RadialGradient(cx, cy, rx, intArrayOf(solid, clear), floatArrayOf(0f, 0.7f), Shader.TileMode.CLAMP)
        shader.setLocalMatrix(Matrix().apply { setScale(1f, ry / rx, cx, cy) })
        paint.shader = shader
        canvas.drawRect(0f, 0f, BACKDROP_W.toFloat(), BACKDROP_H.toFloat(), paint)
    }
    return bitmap.asImageBitmap()
}

/**
 * 0.8.1 frosted glass: the current photo's tiny pre-blurred copy (240×135, made once per photo by
 * PhotoDecoder.decode; 0.9.0 also stretches it over the whole screen as the background), and the previous one while the photos crossfade. Each glass card draws
 * the part of it that lies under the card, stretched to screen size: frosted glass with no live blur.
 */
@Stable
class GlassPhoto {
    var current by mutableStateOf<ImageBitmap?>(null)
    var previous by mutableStateOf<ImageBitmap?>(null)
    /** 0 → 1 while [current] fades in (over [previous], or over the glowing backdrop). */
    var fade by mutableFloatStateOf(1f)
}

/** Null = no photo layer (the alert card, previews): glass is a plain tint. */
val LocalGlassPhoto = staticCompositionLocalOf<GlassPhoto?> { null }

/** Where a glass card sits on screen, for lining up its piece of the blurred photo. */
@Stable
private class GlassSpot {
    var offset by mutableStateOf(Offset.Zero)
    var root by mutableStateOf(Size.Zero)
}

/** The blurred photo as a brush in the card's own coordinates: stretched to [root], shifted by [offset]. */
private fun glassBrush(image: ImageBitmap, offset: Offset, root: Size): ShaderBrush {
    val shader = ImageShader(image, TileMode.Clamp, TileMode.Clamp)
    shader.setLocalMatrix(
        Matrix().apply {
            setScale(root.width / image.width, root.height / image.height)
            postTranslate(-offset.x, -offset.y)
        },
    )
    return ShaderBrush(shader)
}

/**
 * A raised glass card: see-through [fill] (default: the look's surface) and a light 1.5 px edge,
 * brighter along the top. [frosted] (on by default for the plain surface glass) puts the blurred
 * photo behind the tint. Drawn with outlines only (a rounded rect is a native draw, here with a bitmap
 * shader), never paths or path clips: on the TV, ~20 path-drawn cards made 95% of frames janky.
 * [shadow]: a soft resting shadow; off by default for speed (the TV test chose it).
 * [photoAlpha]: how strongly the blurred photo shows (1 = fully frosted; lower lets the sharp photo
 * behind show through more, as on the prayer cards).
 */
@Composable
fun Modifier.glass(
    shape: Shape,
    fill: Color? = null,
    shadow: Boolean = false,
    frosted: Boolean = fill == null,
    photoAlpha: Float = 1f,
): Modifier {
    val p = LocalPalette.current
    val color = fill ?: p.surface
    val edge = p.glassEdge
    val edgeTop = p.glassEdgeTop
    val edgeStroke = 1.5f
    val shadowColor = p.shadow
    val blur = 30.px
    val drop = 14.px
    val scale = LocalDesignScale.current
    val photo = if (frosted) LocalGlassPhoto.current else null
    val spot = if (photo != null) remember { GlassSpot() } else null
    return this
        .then(if (shadow) Modifier.softShadow(shape, shadowColor, blur, drop) else Modifier)
        .then(
            if (spot != null) {
                Modifier.onGloballyPositioned { c ->
                    spot.offset = c.positionInRoot()
                    val r = c.findRootCoordinates().size
                    spot.root = Size(r.width.toFloat(), r.height.toFloat())
                }
            } else {
                Modifier
            },
        )
        .drawWithCache {
            val outline = shape.createOutline(size, layoutDirection, this@drawWithCache)
            val w = edgeStroke * scale * density
            val inner = shape.createOutline(Size(size.width - w, size.height - w), layoutDirection, this@drawWithCache)
            // One solid edge colour (between the mock's edge and its brighter top): a gradient
            // stroke on every card cost frames on the TV.
            val edgeColor = lerp(edge, edgeTop, 0.35f)
            val stroke = Stroke(width = w)
            // Reading the spot and the photos here rebuilds the brushes only when they change.
            val root = spot?.root ?: Size.Zero
            val at = spot?.offset ?: Offset.Zero
            val ok = root.width > 0f && root.height > 0f
            val now = photo?.current?.takeIf { ok }?.let { glassBrush(it, at, root) }
            val before = photo?.previous?.takeIf { ok }?.let { glassBrush(it, at, root) }
            onDrawBehind {
                if (photo != null) {
                    val f = photo.fade
                    if (before != null && f < 1f) drawOutline(outline, before, alpha = photoAlpha * (if (now == null) 1f - f else 1f))
                    if (now != null) drawOutline(outline, now, alpha = photoAlpha * f)
                }
                drawOutline(outline, color)
                // The edge sits just inside the card: an outline half a stroke smaller, stroked.
                translate(w / 2f, w / 2f) { drawOutline(inner, edgeColor, style = stroke) }
            }
        }
}

/**
 * A cheap soft shadow (no blur): a few growing, fading copies of [shape] shifted down by [drop],
 * drawn outside the shape only. Used for the one focused tile, so its single path clip is affordable.
 */
fun Modifier.softShadow(shape: Shape, color: Color, blur: Dp, drop: Dp, layers: Int = 5): Modifier = drawWithCache {
    val clip = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawWithCache)) }
    val blurPx = blur.toPx()
    val dropPx = drop.toPx()
    val rings = (1..layers).map { i ->
        val grow = blurPx * i / layers * 0.5f
        grow to shape.createOutline(Size(size.width + grow * 2, size.height + grow * 2), layoutDirection, this@drawWithCache)
    }
    // Each copy adds a little; next to the card they add up to about [color]'s alpha, fading outwards.
    val layerColor = color.copy(alpha = color.alpha / layers)
    onDrawBehind {
        clipPath(clip, ClipOp.Difference) {
            for ((grow, outline) in rings) {
                translate(-grow, -grow + dropPx * 0.7f) { drawOutline(outline, layerColor) }
            }
        }
    }
}

/**
 * Rasheed's v2 ask: shadows centred and very subtle. A faint, even halo around [shape] (no drop, no
 * direction) for panels and the prayer card. Static, so its one path clip costs nothing per frame.
 */
@Composable
fun Modifier.subtleShadow(shape: Shape): Modifier =
    softShadow(shape, Color.Black.copy(alpha = 0.16f), blur = 28.px, drop = 0.px, layers = 4)
