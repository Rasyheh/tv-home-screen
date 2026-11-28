package com.rabuaysheh.tvcozyui.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.tv.material3.Text
import com.rabuaysheh.tvcozyui.ui.theme.CozyColors
import com.rabuaysheh.tvcozyui.ui.theme.CozyEasing
import com.rabuaysheh.tvcozyui.ui.theme.DESIGN_WIDTH_PX
import com.rabuaysheh.tvcozyui.ui.theme.LocalAccent
import com.rabuaysheh.tvcozyui.ui.theme.Nunito
import com.rabuaysheh.tvcozyui.ui.theme.px
import com.rabuaysheh.tvcozyui.ui.theme.tx

/** Where a panel sits. Hi-fi px for [TopEnd]; real screen px (bounds in root) for [Under]. */
sealed interface PanelPlacement {
    data object Center : PanelPlacement

    /** Under [anchor] (20 px gap), or above it if there's no room below, kept 40 px from the edges. */
    data class Under(val anchor: Rect) : PanelPlacement

    /** Pinned [top] px from the top and [end] px from the right, like the hi-fi's Inputs popover. */
    data class TopEnd(val top: Int, val end: Int) : PanelPlacement
}

/**
 * The hi-fi panel: dim scrim over everything, a `panel` card (radius 26, `line` outline) that pops in
 * with a short rise. Back closes it, and focus can't wander out to the home screen behind it.
 * [firstFocus] gets focus when it opens. [pointerFromEnd]: draw the popover's little arrow on top,
 * that many hi-fi px from the right edge (Inputs). [maxHeight]: scroll beyond it (the app picker).
 */
@Composable
fun BoxScope.CozyPanel(
    visible: Boolean,
    title: String,
    onDismiss: () -> Unit,
    placement: PanelPlacement = PanelPlacement.Center,
    firstFocus: FocusRequester? = null,
    width: Dp? = null,
    maxHeight: Dp? = null,
    pointerFromEnd: Int? = null,
    header: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    BackHandler(enabled = visible, onBack = onDismiss)
    if (!visible) return
    Box(Modifier.fillMaxSize().background(CozyColors.Scrim))

    val panelShape = RoundedCornerShape(26.px)
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(220, easing = CozyEasing)) }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        firstFocus?.let { runCatching { it.requestFocus() } }
    }
    val rise = with(LocalDensity.current) { 10.px.toPx() }
    val pointerSize = 22.px
    val pointerInset = pointerFromEnd?.px
    val line2 = 2.px

    Layout(
        modifier = Modifier.fillMaxSize(),
        content = {
            Column(
                modifier = Modifier
                    .graphicsLayer {
                        alpha = progress.value
                        val s = 0.98f + 0.02f * progress.value
                        scaleX = s
                        scaleY = s
                        translationY = (1f - progress.value) * rise
                    }
                    // Without a fixed width the panel is as wide as its widest line (hi-fi: min 360), not the screen.
                    .then(if (width != null) Modifier.width(width) else Modifier.widthIn(min = 360.px).width(IntrinsicSize.Max))
                    .shadow(30.px, panelShape, clip = false, ambientColor = Color.Black, spotColor = Color.Black)
                    .outsideRing(panelShape, CozyColors.Line, 2.px)
                    .then(
                        if (pointerInset != null) {
                            val pointerLine = CozyColors.Line
                            val pointerFill = CozyColors.Panel
                            Modifier.drawBehind {
                                val side = pointerSize.toPx()
                                val cx = size.width - pointerInset.toPx() - side / 2
                                rotate(45f, pivot = Offset(cx, 0f)) {
                                    val topLeft = Offset(cx - side / 2, -side / 2)
                                    drawRect(pointerLine, topLeft - Offset(line2.toPx(), line2.toPx()), Size(side, side))
                                    drawRect(pointerFill, topLeft, Size(side, side))
                                }
                            }
                        } else {
                            Modifier
                        },
                    )
                    .background(CozyColors.Panel, panelShape)
                    .padding(18.px)
                    .ignoreStrayOk()
                    .focusProperties { onExit = { cancelFocusChange() } }
                    .focusGroup(),
            ) {
                if (header != null) {
                    header()
                } else {
                    Text(
                        text = title,
                        modifier = Modifier.padding(start = 12.px, end = 12.px, top = 6.px, bottom = 14.px),
                        fontFamily = Nunito,
                        fontWeight = FontWeight.Black,
                        fontSize = 24.tx,
                        color = CozyColors.Text,
                    )
                }
                if (maxHeight != null) {
                    Column(Modifier.heightIn(max = maxHeight).verticalScroll(rememberScrollState())) { content() }
                } else {
                    content()
                }
            }
        },
    ) { measurables, constraints ->
        val panel = measurables.first().measure(constraints.copy(minWidth = 0, minHeight = 0))
        val screenW = constraints.maxWidth
        val screenH = constraints.maxHeight
        val u = screenW / DESIGN_WIDTH_PX // real px per hi-fi px
        layout(screenW, screenH) {
            val (x, y) = when (placement) {
                PanelPlacement.Center -> (screenW - panel.width) / 2 to (screenH - panel.height) / 2
                is PanelPlacement.TopEnd -> (screenW - (placement.end * u).toInt() - panel.width) to (placement.top * u).toInt()
                is PanelPlacement.Under -> {
                    val a = placement.anchor
                    var top = a.bottom + 20 * u
                    if (top + panel.height > 1040 * u) top = a.top - panel.height - 20 * u
                    val left = a.left.coerceIn(40 * u, maxOf(40 * u, 1880 * u - panel.width))
                    left.toInt() to maxOf(40 * u, top).toInt()
                }
            }
            panel.place(x, y)
        }
    }
}

/**
 * A menu line from the hi-fi (`.mi`): stroke icon (26, muted) + label (24, bold), radius 16;
 * focused = surface-2 fill with a 3 px accent ring inside. [danger] = "Remove from home".
 */
@Composable
fun MenuItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    danger: Boolean = false,
) {
    val interaction = rememberInteraction()
    val focused by interaction.collectIsFocusedAsState()
    val shape = RoundedCornerShape(16.px)
    val color = if (danger) CozyColors.Danger else CozyColors.Text
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (focused) Modifier.background(CozyColors.Surface2, shape).border(3.px, LocalAccent.current, shape) else Modifier)
            .semantics { contentDescription = label }
            .cozyClickable(interaction, onClick)
            .padding(horizontal = 18.px, vertical = 16.px),
        horizontalArrangement = Arrangement.spacedBy(16.px),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(icon, contentDescription = null, modifier = Modifier.size(26.px), colorFilter = ColorFilter.tint(CozyColors.TextMuted))
        Text(
            text = label,
            fontFamily = Nunito,
            fontWeight = FontWeight.Bold,
            fontSize = 24.tx,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** A small caps group label inside a panel (settings mock `.group`: 18, 800, 2.5 letter-spacing, faint). */
@Composable
fun PanelGroupLabel(text: String) {
    Text(
        text = text.uppercase(),
        modifier = Modifier.padding(start = 16.px, end = 16.px, top = 26.px, bottom = 8.px),
        fontFamily = Nunito,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 18.tx,
        letterSpacing = 2.5.tx,
        color = CozyColors.TextFaint,
    )
}

/** Attach to the first item so [CozyPanel] can focus it. */
fun Modifier.firstFocus(requester: FocusRequester?): Modifier =
    if (requester != null) focusRequester(requester) else this
