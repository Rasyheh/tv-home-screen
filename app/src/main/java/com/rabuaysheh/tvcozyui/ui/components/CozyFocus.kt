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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.zIndex
import com.rabuaysheh.tvcozyui.ui.theme.CozyEasing
import com.rabuaysheh.tvcozyui.ui.theme.Focus
import com.rabuaysheh.tvcozyui.ui.theme.LocalAccent
import com.rabuaysheh.tvcozyui.ui.theme.LocalPalette
import com.rabuaysheh.tvcozyui.ui.theme.px

/** Which way a focused item grows. Items on a safe-area edge grow away from it, so nothing crosses it. */
enum class Grow { CENTER, FROM_START, FROM_END }

/**
 * The hi-fi focus look, as one modifier: grows to [scale], draws a [ringWidth] ring *outside* [shape]
 * (like CSS `box-shadow: 0 0 0 5px`), and a soft shadow, only while focused.
 * [grow] FROM_START / FROM_END pins the item's left / right side and nudges it in by the ring width,
 * so an item sitting on the safe-area line keeps its ring inside the line.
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
    grow: Grow = Grow.CENTER,
): Modifier {
    val focused by interactionSource.collectIsFocusedAsState()
    val current by animateFloatAsState(
        targetValue = if (focused) scale else 1f,
        animationSpec = tween(Focus.DURATION_MS, easing = CozyEasing),
        label = "focusScale",
    )
    val focusShadow = LocalPalette.current.shadow.let { it.copy(alpha = (it.alpha * 1.2f).coerceAtMost(0.45f)) }
    val pivotX = when (grow) {
        Grow.CENTER -> 0.5f
        Grow.FROM_START -> 0f
        Grow.FROM_END -> 1f
    }
    val nudge = when (grow) {
        Grow.CENTER -> 0f
        Grow.FROM_START -> 1f
        Grow.FROM_END -> -1f
    }
    return this
        .zIndex(if (focused) 1f else 0f)
        .graphicsLayer {
            scaleX = current
            scaleY = current
            transformOrigin = TransformOrigin(pivotX, 0.5f)
            val progress = if (scale == 1f) 0f else (current - 1f) / (scale - 1f)
            translationX = nudge * ringWidth.toPx() * progress
        }
        .then(
            if (focused && shadow && FOCUS_SHADOW) {
                // v2: a soft shadow drawn outside the shape only. A native elevation shadow would show
                // through the see-through glass tiles and muddy them.
                Modifier.softShadow(shape, focusShadow, 50.px, 26.px)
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

/**
 * v2 speed test on the TV: janky frames went 9% → 7% without the focus shadow's path clip, so it is off;
 * the ring and the 1.08 growth carry the focus look.
 */
private const val FOCUS_SHADOW = false
