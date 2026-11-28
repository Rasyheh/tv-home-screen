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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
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
import com.rabuaysheh.tvcozyui.ui.theme.LocalPalette
import com.rabuaysheh.tvcozyui.ui.theme.px

/**
 * The glowing backdrop behind the whole home screen. Each look's glows are drawn once into a small
 * 480×270 image (~0.5 MB) and stretched to full screen with smooth filtering: the glows are soft, so the
 * low resolution doesn't show, and nothing is drawn per frame but one bitmap. During the ~1 s switch at
 * Maghrib / sunrise the day image fades in over the night one (or back).
 */
@Composable
fun GlassBackdrop(modifier: Modifier = Modifier) {
    val night = remember { backdropBitmap(CozyPalettes.Night) }
    val day = remember { backdropBitmap(CozyPalettes.Day) }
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
 * A raised glass card: see-through [fill] (default: the look's surface), a 1.5 px light edge that's
 * brighter along the top, and an optional soft shadow drawn *outside* the card only, so it never darkens
 * the see-through fill. Put it after the size and clip, like `background`.
 */
@Composable
fun Modifier.glass(shape: Shape, fill: Color? = null, shadow: Boolean = true): Modifier {
    val p = LocalPalette.current
    val color = fill ?: p.surface
    val edge = p.glassEdge
    val edgeTop = p.glassEdgeTop
    // A 1.5 px edge inside the card: the stroke is twice that, and the outer half is clipped away.
    val edgeStroke = 3.px
    val shadowColor = p.shadow
    val blur = 30.px
    val drop = 14.px
    return this
        .then(if (shadow) Modifier.softShadow(shape, shadowColor, blur, drop) else Modifier)
        .drawWithCache {
            val path = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawWithCache)) }
            val stroke = Stroke(width = edgeStroke.toPx())
            val brush = Brush.verticalGradient(0f to edgeTop, 0.18f to edge, 1f to edge)
            onDrawBehind {
                drawPath(path, color)
                clipPath(path) { drawPath(path, brush, style = stroke) }
            }
        }
}

/**
 * A cheap soft shadow (no blur): a few growing, fading copies of [shape] shifted down by [drop],
 * drawn only outside the shape. Stands in for CSS `0 drop blur color`.
 */
fun Modifier.softShadow(shape: Shape, color: Color, blur: Dp, drop: Dp, layers: Int = 5): Modifier = drawWithCache {
    val outline = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawWithCache)) }
    val blurPx = blur.toPx()
    val dropPx = drop.toPx()
    val rings = (1..layers).map { i ->
        val grow = blurPx * i / layers * 0.6f
        val s = Size(size.width + grow * 2, size.height + grow * 2)
        Triple(grow, Path().apply { addOutline(shape.createOutline(s, layoutDirection, this@drawWithCache)) }, i)
    }
    val layerColor = color.copy(alpha = color.alpha / layers * 1.6f)
    onDrawBehind {
        clipPath(outline, ClipOp.Difference) {
            for ((grow, path, _) in rings) {
                translate(-grow, -grow + dropPx * 0.7f) { drawPath(path, layerColor) }
            }
        }
    }
}
