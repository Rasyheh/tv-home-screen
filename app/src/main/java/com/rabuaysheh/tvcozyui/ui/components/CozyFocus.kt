package com.rabuaysheh.tvcozyui.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.zIndex
import com.rabuaysheh.tvcozyui.ui.theme.CozyEasing
import com.rabuaysheh.tvcozyui.ui.theme.Focus
import com.rabuaysheh.tvcozyui.ui.theme.LocalAccent
import com.rabuaysheh.tvcozyui.ui.theme.px

/**
 * The hi-fi focus look, as one modifier: grows to [scale], draws a [ringWidth] ring *outside* [shape]
 * (like CSS `box-shadow: 0 0 0 5px`), and a soft shadow, only while focused.
 * Put it after the size and before the background. Pass the same [interactionSource] to [clickable].
 */
@Composable
fun Modifier.cozyFocus(
    interactionSource: MutableInteractionSource,
    shape: Shape,
    scale: Float = Focus.SCALE,
    ringColor: Color = LocalAccent.current,
    ringWidth: Dp = Focus.RING_PX.px,
    shadow: Boolean = true,
): Modifier {
    val focused by interactionSource.collectIsFocusedAsState()
    val current by animateFloatAsState(
        targetValue = if (focused) scale else 1f,
        animationSpec = tween(Focus.DURATION_MS, easing = CozyEasing),
        label = "focusScale",
    )
    val shadowPx = Focus.SHADOW_PX.px
    return this
        .zIndex(if (focused) 1f else 0f)
        .graphicsLayer {
            scaleX = current
            scaleY = current
        }
        .then(
            if (focused && shadow) {
                Modifier.shadow(shadowPx, shape, clip = false, ambientColor = Color.Black, spotColor = Color.Black)
            } else {
                Modifier
            },
        )
        .then(if (focused) Modifier.outsideRing(shape, ringColor, ringWidth) else Modifier)
}

/** A ring drawn just outside [shape]: stroke twice the width on the edge, with the inside clipped away. */
fun Modifier.outsideRing(shape: Shape, color: Color, width: Dp): Modifier = drawWithCache {
    val path = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawWithCache)) }
    val stroke = Stroke(width = width.toPx() * 2)
    onDrawBehind {
        clipPath(path, ClipOp.Difference) { drawPath(path, color, style = stroke) }
    }
}

/** A clickable that only reacts to OK/Enter (and touch), with no ripple: the focus look is the feedback. */
fun Modifier.cozyClickable(interactionSource: MutableInteractionSource, onClick: () -> Unit): Modifier =
    clickable(interactionSource = interactionSource, indication = null, onClick = onClick)

@Composable
fun rememberInteraction(): MutableInteractionSource = remember { MutableInteractionSource() }
