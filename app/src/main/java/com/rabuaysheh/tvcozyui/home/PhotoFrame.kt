package com.rabuaysheh.tvcozyui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.font.FontWeight
import androidx.tv.material3.Text
import com.rabuaysheh.tvcozyui.ui.theme.CozyColors
import com.rabuaysheh.tvcozyui.ui.theme.LocalAccent
import com.rabuaysheh.tvcozyui.ui.theme.Nunito
import com.rabuaysheh.tvcozyui.ui.theme.px
import com.rabuaysheh.tvcozyui.ui.theme.tx
import kotlin.math.max

/**
 * "Family moments": full-width frame, 340 px tall, radius 28. Phase 4 shows the hi-fi's night-scene
 * placeholder, still (no Ken Burns). Phase 7 puts the USB photos in the same frame.
 */
@Composable
fun PhotoFrame(
    title: String = "Your family photos go here",
    subtitle: String = "Slideshow from the photos folder · changes every 10 minutes",
    pages: Int = 4,
    page: Int = 0,
) {
    val shape = RoundedCornerShape(28.px)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(340.px)
            .clip(shape)
            .background(CozyColors.PhotoBg)
            .nightScene()
            .background(Shade),
    ) {
        Column(
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 44.px, bottom = 36.px),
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
            Text(
                text = title,
                fontFamily = Nunito,
                fontWeight = FontWeight.Black,
                fontSize = 40.tx,
                letterSpacing = (-0.4).tx,
                color = CozyColors.Text,
            )
            Text(
                text = subtitle,
                fontFamily = Nunito,
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.tx,
                color = CozyColors.TextMuted,
            )
        }
        PageDots(pages, page, Modifier.align(Alignment.BottomEnd).padding(end = 40.px, bottom = 40.px))
    }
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
