package com.rabuaysheh.tvcozyui.calendar

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import com.rabuaysheh.tvcozyui.ui.theme.LocalDesignScale
import com.rabuaysheh.tvcozyui.ui.theme.LocalLookProgress
import com.rabuaysheh.tvcozyui.ui.theme.LocalPalette

/**
 * 0.10.0: the calendar's soft colours, all made from the Home theme (Rasheed: the calendar follows
 * the Home theme, day and night). Same formulas as the approved mock: surfaces from the theme's panel
 * colour, accent = the theme's ring, weekend headings = the theme's `top` colour.
 */
@Immutable
data class SoftColors(
    val bg1: Color, val bg2: Color,
    val card1: Color, val card2: Color,
    val raised1: Color, val raised2: Color,
    val well1: Color, val well2: Color,
    val hi: Color, val lo: Color, val edge: Color,
    val ink: Color, val muted: Color, val accent: Color, val top: Color,
)

private val White = Color.White
private val Black = Color.Black

@Composable
fun rememberSoftColors(): SoftColors {
    val p = LocalPalette.current
    // 1 = day, 0 = night; in between while the look crossfades at Maghrib / sunrise.
    val day = LocalLookProgress.current
    return remember(p, day) {
        fun f(night: Float, dayV: Float) = night + (dayV - night) * day
        SoftColors(
            bg1 = lerp(p.background, p.panel, f(.55f, .35f)),
            bg2 = lerp(p.background, Black, .15f),
            card1 = lerp(p.panel, White, f(.06f, .10f)),
            card2 = lerp(p.panel, Black, .10f),
            raised1 = lerp(p.panel, White, f(.11f, .16f)),
            raised2 = lerp(p.panel, Black, .04f),
            well1 = lerp(p.panel, Black, f(.40f, .30f)),
            well2 = lerp(p.panel, Black, f(.20f, .12f)),
            hi = White.copy(alpha = f(.06f, .10f)),
            lo = Black.copy(alpha = f(.50f, .35f)),
            edge = White.copy(alpha = .08f),
            ink = p.text,
            muted = p.textMuted,
            accent = p.accent(0),
            top = p.top,
        )
    }
}

/** The screen's background: soft-calendar's 160° gradient. */
fun SoftColors.background(): Brush = Brush.linearGradient(listOf(bg1, bg2), start = Offset.Zero, end = Offset.Infinite)

/**
 * Soft-calendar's raised button, made cheap for the TV: no blur. A light copy up-left and a few fading
 * dark copies down-right, under a 145° gradient, plus a 1 px light edge. All shapes are built once per
 * size (drawWithCache), so a still screen costs nothing. [sunk] draws it pressed into the surface.
 */
@Composable
fun Modifier.raised(shape: Shape, c: SoftColors, sunk: Boolean = false, big: Boolean = false): Modifier =
    softSurface(
        shape, if (big) c.card1 else c.raised1, if (big) c.card2 else c.raised2, c,
        if (sunk) Kind.SUNK else if (big) Kind.CARD else Kind.RAISED, LocalDesignScale.current,
    )

/** Soft-calendar's well (a tray pressed into the surface). */
@Composable
fun Modifier.well(shape: Shape, c: SoftColors): Modifier = softSurface(shape, c.well1, c.well2, c, Kind.WELL, LocalDesignScale.current)

private enum class Kind { RAISED, CARD, WELL, SUNK }

private fun Modifier.softSurface(shape: Shape, from: Color, to: Color, c: SoftColors, kind: Kind, scale: Float): Modifier = drawWithCache {
    val outline = shape.createOutline(size, layoutDirection, this)
    val fill = Brush.linearGradient(listOf(from, to), start = Offset.Zero, end = Offset(size.width, size.height))
    val unit = density * scale // one hi-fi px
    val reach = if (kind == Kind.CARD) 14f else 6f
    // Three fading dark copies, each a little further down-right: a cheap stand-in for a blurred shadow.
    val lows = (1..3).map { i -> Offset(reach * unit * i / 2f, reach * unit * i / 2f) }
    val lowColor = c.lo.copy(alpha = c.lo.alpha / 3f)
    val hiOffset = Offset(-reach * unit * .8f, -reach * unit * .8f)
    val edgeW = unit * 1.5f
    val inner = shape.createOutline(Size(size.width - edgeW, size.height - edgeW), layoutDirection, this)
    // Inner shadow for wells and pressed buttons: a dark rim along the top-left, a light one bottom-right.
    val rimW = unit * (if (kind == Kind.WELL) 5f else 4f)
    val rim = shape.createOutline(Size(size.width - rimW, size.height - rimW), layoutDirection, this)
    onDrawBehind {
        when (kind) {
            Kind.RAISED, Kind.CARD -> {
                translate(hiOffset.x, hiOffset.y) { drawOutline(outline, c.hi) }
                for (o in lows) translate(o.x, o.y) { drawOutline(outline, lowColor) }
                drawOutline(outline, fill)
                translate(edgeW / 2, edgeW / 2) { drawOutline(inner, c.edge, style = Stroke(edgeW)) }
            }
            Kind.WELL, Kind.SUNK -> {
                drawOutline(outline, fill)
                translate(rimW / 2 + rimW * .25f, rimW / 2 + rimW * .25f) { drawOutline(rim, c.hi, style = Stroke(rimW)) }
                translate(rimW / 2 - rimW * .25f, rimW / 2 - rimW * .25f) { drawOutline(rim, c.lo.copy(alpha = c.lo.alpha * .6f), style = Stroke(rimW)) }
            }
        }
    }
}
