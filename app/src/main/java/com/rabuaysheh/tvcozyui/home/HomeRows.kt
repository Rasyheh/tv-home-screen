package com.rabuaysheh.tvcozyui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.rabuaysheh.tvcozyui.rows.monogram
import com.rabuaysheh.tvcozyui.ui.components.Grow
import com.rabuaysheh.tvcozyui.ui.components.cozyClickable
import com.rabuaysheh.tvcozyui.ui.components.cozyFocus
import com.rabuaysheh.tvcozyui.ui.components.rememberInteraction
import com.rabuaysheh.tvcozyui.ui.theme.CozyColors
import com.rabuaysheh.tvcozyui.ui.theme.CozyIcons
import com.rabuaysheh.tvcozyui.ui.theme.Nunito
import com.rabuaysheh.tvcozyui.ui.theme.px
import com.rabuaysheh.tvcozyui.ui.theme.tx

/** The three tile styles from the hi-fi, in hi-fi px. */
enum class TileStyle(val width: Int, val height: Int, val addWidth: Int, val nameSize: Int) {
    BIG(300, 180, 150, 28),
    PILL(310, 120, 120, 25),
    SMALL(200, 120, 120, 22),
}

/**
 * Where each tile of a row sits on screen (centre x in root px), so the D-pad can pick
 * "the tile nearest horizontally" when it jumps between rows. Plain maps: read only during focus search.
 */
class RowFocus(size: Int) {
    val requesters = List(size) { FocusRequester() }
    val centers = FloatArray(size)

    fun nearest(x: Float): FocusRequester {
        if (requesters.isEmpty()) return FocusRequester.Default
        val i = centers.indices.minBy { kotlin.math.abs(centers[it] - x) }
        return requesters[i]
    }
}

/**
 * One labelled row: app tiles then a "+" tile. A LazyRow, so Phase 5 can grow it past the screen edge.
 * If the row is a little too long for its space, every tile shrinks evenly (like the hi-fi's flexbox)
 * so the "+" ends on the safe-area line; below [MIN_SHRINK] it keeps full size and scrolls instead.
 * [startsAtEdge] / [endsAtEdge]: the row's first / last tile sits on a safe-area line, so it grows inward.
 * [down] (if set) overrides where D-pad Down goes from a tile, given that tile's centre x.
 */
@Composable
fun AppRow(
    label: String,
    apps: List<String>,
    style: TileStyle,
    focus: RowFocus,
    onOpen: (String) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
    bleedEnd: Dp = 0.dp,
    startsAtEdge: Boolean = false,
    endsAtEdge: Boolean = false,
    down: ((Float) -> FocusRequester)? = null,
) {
    Column(modifier) {
        Text(
            text = label,
            modifier = Modifier.padding(bottom = 16.px),
            fontFamily = Nunito,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 24.tx,
            letterSpacing = 0.2.tx,
            color = CozyColors.TextMuted,
        )
        val bleedStart = 40.px
        val gap = 28.px
        val tileW = style.width.px
        val addW = style.addWidth.px
        BoxWithConstraints {
            val shrink = rowShrink(maxWidth, apps.size, tileW, addW, gap)
            val contentEnd = minOf(bleedEnd, 24.px)
            LazyRow(
                modifier = Modifier.bleedHorizontally(bleedStart, bleedEnd, contentEnd),
                contentPadding = PaddingValues(start = bleedStart, end = contentEnd),
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                itemsIndexed(apps, key = { _, app -> app }) { i, app ->
                    val grow = if (i == 0 && startsAtEdge) Grow.FROM_START else Grow.CENTER
                    AppTile(app, style, tileW * shrink, grow, Modifier.rowSlot(focus, i, down)) { onOpen(app) }
                }
                item(key = "+") {
                    val grow = when {
                        endsAtEdge -> Grow.FROM_END
                        apps.isEmpty() && startsAtEdge -> Grow.FROM_START
                        else -> Grow.CENTER
                    }
                    AddTile(style, addW * shrink, grow, Modifier.rowSlot(focus, apps.size, down), onAdd)
                }
            }
        }
    }
}

/** Smallest even shrink before a row scrolls instead (Phase 5's long rows). */
private const val MIN_SHRINK = 0.85f

/** 1 when the row fits; else the factor that makes tiles + "+" + gaps exactly fill [available]. */
internal fun rowShrink(available: Dp, apps: Int, tileW: Dp, addW: Dp, gap: Dp): Float {
    val widths = tileW * apps + addW
    val needed = widths + gap * apps
    if (needed <= available) return 1f
    val factor = (available - gap * apps) / widths
    return if (factor >= MIN_SHRINK) factor else 1f
}

private fun Modifier.rowSlot(focus: RowFocus, index: Int, down: ((Float) -> FocusRequester)?): Modifier =
    this
        .onGloballyPositioned { focus.centers[index] = it.boundsInRoot().center.x }
        .focusRequester(focus.requesters[index])
        .then(if (down != null) Modifier.focusProperties { this.down = down(focus.centers[index]) } else Modifier)

/**
 * Lets a lazy row draw (and so show the focus ring, scale and shadow) a little past its own edges:
 * it is measured wider by [start] + [end] and shifted left by [start], while taking its normal width.
 * Pair it with the same start padding so tiles stay where the design puts them. It reports the tiles'
 * own width (without the paddings), so a short row can be lined up against an edge.
 */
private fun Modifier.bleedHorizontally(start: Dp, end: Dp, contentEnd: Dp): Modifier = layout { measurable, constraints ->
    val s = start.roundToPx()
    val extra = s + end.roundToPx()
    val placeable = measurable.measure(
        constraints.copy(
            minWidth = constraints.minWidth + extra,
            maxWidth = if (constraints.hasBoundedWidth) constraints.maxWidth + extra else constraints.maxWidth,
        ),
    )
    val width = (placeable.width - s - contentEnd.roundToPx()).coerceIn(constraints.minWidth, constraints.maxWidth)
    layout(width, placeable.height) { placeable.place(-s, 0) }
}

@Composable
private fun tileShape(style: TileStyle): Shape =
    if (style == TileStyle.PILL) RoundedCornerShape(50) else RoundedCornerShape(20.px)

/** App tile with no banner: tinted (big/pill) or surface (small), monogram badge + name. */
@Composable
fun AppTile(
    name: String,
    style: TileStyle,
    width: Dp,
    grow: Grow,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val interaction = rememberInteraction()
    val shape = tileShape(style)
    val fill = if (style == TileStyle.SMALL) CozyColors.Surface else CozyColors.tintFor(name)
    val tile = modifier
        .size(width, style.height.px)
        .cozyFocus(interaction, shape, grow = grow)
        .background(fill, shape)
        .semantics { contentDescription = name }
        .cozyClickable(interaction, onClick)

    when (style) {
        TileStyle.BIG -> Column(
            modifier = tile.padding(horizontal = 24.px, vertical = 22.px),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Monogram(name, size = 54.px, radius = RoundedCornerShape(16.px), fill = Color.Black.copy(alpha = 0.22f), textSize = 26)
            TileName(name, style)
        }
        TileStyle.PILL -> Row(
            modifier = tile.padding(horizontal = 28.px),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Monogram(name, size = 54.px, radius = RoundedCornerShape(50), fill = Color.Black.copy(alpha = 0.22f), textSize = 26)
            TileName(name, style)
        }
        TileStyle.SMALL -> Row(
            modifier = tile.padding(horizontal = 22.px),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Monogram(name, size = 46.px, radius = RoundedCornerShape(14.px), fill = CozyColors.Surface2, textSize = 20)
            TileName(name, style)
        }
    }
}

@Composable
private fun Monogram(name: String, size: Dp, radius: Shape, fill: Color, textSize: Int) {
    Box(Modifier.size(size).background(fill, radius), contentAlignment = Alignment.Center) {
        Text(
            text = monogram(name),
            fontFamily = Nunito,
            fontWeight = FontWeight.Black,
            fontSize = textSize.tx,
            color = CozyColors.Text,
        )
    }
}

@Composable
private fun TileName(name: String, style: TileStyle) {
    Text(
        text = name,
        fontFamily = Nunito,
        fontWeight = if (style == TileStyle.SMALL) FontWeight.ExtraBold else FontWeight.Black,
        fontSize = style.nameSize.tx,
        letterSpacing = if (style == TileStyle.SMALL) 0.tx else (-0.2).tx,
        color = CozyColors.Text,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/** The "+" tile ending every row: transparent, 3 px `line` ring inside, faint plus. */
@Composable
fun AddTile(style: TileStyle, width: Dp, grow: Grow, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val interaction = rememberInteraction()
    val focused by interaction.collectIsFocusedAsState()
    val shape = tileShape(style)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(width, style.height.px)
            // No shadow: the tile is see-through, so a shadow under it would show inside it.
            .cozyFocus(interaction, shape, shadow = false, grow = grow)
            // The focus ring replaces the line ring, as in the hi-fi.
            .then(if (focused) Modifier else Modifier.border(3.px, CozyColors.Line, shape))
            .semantics { contentDescription = "Add an app to this row" }
            .cozyClickable(interaction, onClick),
    ) {
        Image(CozyIcons.Plus, contentDescription = null, modifier = Modifier.size(38.px), colorFilter = ColorFilter.tint(CozyColors.TextFaint))
    }
}
