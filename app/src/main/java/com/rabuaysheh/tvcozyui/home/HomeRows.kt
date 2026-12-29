package com.rabuaysheh.tvcozyui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import com.rabuaysheh.tvcozyui.ui.theme.Focus
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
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
import com.rabuaysheh.tvcozyui.rows.CatalogEntry
import com.rabuaysheh.tvcozyui.rows.TileImages
import com.rabuaysheh.tvcozyui.rows.TileKey
import com.rabuaysheh.tvcozyui.rows.monogram
import com.rabuaysheh.tvcozyui.ui.components.Grow
import com.rabuaysheh.tvcozyui.ui.components.glass
import com.rabuaysheh.tvcozyui.ui.components.cozyClickable
import com.rabuaysheh.tvcozyui.ui.components.cozyFocus
import com.rabuaysheh.tvcozyui.ui.components.cozyHoldable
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

/** Key of the "+" tile that ends every row. */
const val ADD_KEY = "+"

/**
 * Focus bookkeeping for one row, by tile key (so it survives tiles moving around):
 * a FocusRequester per tile and where each sits on screen (root px). The D-pad uses the centres
 * to pick "the tile nearest horizontally" between rows; the tile menu opens under the bounds.
 */
class RowFocus {
    /** The row's keys in order, "+" last. Set by [AppRow] each composition. */
    var keys: List<String> = listOf(ADD_KEY)
    private val requesters = HashMap<String, FocusRequester>()
    val bounds = HashMap<String, Rect>()

    fun requester(key: String): FocusRequester = requesters.getOrPut(key) { FocusRequester() }

    fun first(): FocusRequester = requester(keys.first())

    fun nearest(x: Float): FocusRequester {
        val placed = keys.filter { it in bounds }
        if (placed.isEmpty()) return first()
        return requester(placed.minBy { kotlin.math.abs(bounds.getValue(it).center.x - x) })
    }
}

/**
 * One labelled row: tiles then a "+" tile. A LazyRow, so a long row scrolls sideways.
 * If the row is a little too long for its space, every tile shrinks evenly (like the hi-fi's flexbox)
 * so the "+" ends on the safe-area line; below [MIN_SHRINK] it keeps full size and scrolls instead.
 * 0.9.0: every tile (first, last and "+" too) grows from its centre; a focused first/last tile may
 * cross the 96 px line (Rasheed's call). A scrolled row moves in whole tile steps, so the first tile
 * shown starts exactly on the left safe line. [endsAtEdge]: the row ends on the right safe line
 * (Watch together), so it gets no extra end room for that alignment.
 * [down] (if set) overrides where D-pad Down goes from a tile, given that tile's centre x.
 * [focusKey]: a tile that should take focus now (after a move, add or menu close); [onFocused] clears it.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppRow(
    label: String,
    tiles: List<CatalogEntry>,
    style: TileStyle,
    focus: RowFocus,
    images: TileImages,
    onOpen: (CatalogEntry) -> Unit,
    onHold: (CatalogEntry) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
    bleedEnd: Dp = 0.dp,
    endsAtEdge: Boolean = false,
    down: ((Float) -> FocusRequester)? = null,
    focusKey: String? = null,
    onFocused: () -> Unit = {},
) {
    focus.keys = tiles.map { it.key } + ADD_KEY
    val listState = rememberLazyListState()
    LaunchedEffect(focusKey, tiles) {
        val key = focusKey ?: return@LaunchedEffect
        val index = focus.keys.indexOf(key).takeIf { it >= 0 } ?: (focus.keys.size - 1)
        if (listState.layoutInfo.visibleItemsInfo.none { it.index == index }) listState.scrollToItem(index)
        withFrameNanos { }
        runCatching { focus.requester(focus.keys[index]).requestFocus() }
        onFocused()
    }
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
            val shrink = rowShrink(maxWidth, tiles.size, tileW, addW, gap)
            val contentEnd = minOf(bleedEnd, 24.px)
            // v2 Kids corner fix: once a row has scrolled, tiles slid into the 40 px bleed strip would show
            // past the left safe line. So a scrolled row is clipped at that line, and a newly focused tile
            // is scrolled to land with its whole ring and 1.08 growth inside it.
            val scrolled by remember(listState) {
                derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0 }
            }
            val growRoom = tileW * ((Focus.SCALE - 1f) / 2f) + Focus.RING_PX.px + 4.px
            val density = LocalDensity.current
            // 0.9.0 (Known issue 1): scrolling goes in whole steps of one tile + gap, so a scrolled row's
            // first visible tile starts on the safe line and none is left half past it.
            val pitch = tileW * shrink + gap
            val bringSpec = remember(density, bleedStart, contentEnd, growRoom, pitch) {
                with(density) { SafeLineBringIntoView((bleedStart + growRoom).toPx(), (contentEnd + growRoom).toPx(), bleedStart.toPx(), pitch.toPx()) }
            }
            // So the very end of a long row is a whole step too, a row in the middle (Kids corner) gets
            // a little extra room after its "+".
            val alignPad = if (endsAtEdge) 0.dp else with(density) {
                val content = bleedStart + (tileW * shrink + gap) * tiles.size + addW * shrink + contentEnd
                val viewport = maxWidth + bleedStart + bleedEnd
                alignEndPad(content.toPx(), viewport.toPx(), pitch.toPx()).toDp()
            }
            CompositionLocalProvider(LocalBringIntoViewSpec provides bringSpec) {
            LazyRow(
                state = listState,
                modifier = Modifier
                    .bleedHorizontally(bleedStart, bleedEnd, contentEnd)
                    .drawWithContent {
                        if (scrolled) {
                            clipRect(left = bleedStart.toPx(), top = -size.height, right = size.width * 3f, bottom = size.height * 2f) {
                                this@drawWithContent.drawContent()
                            }
                        } else {
                            drawContent()
                        }
                    },
                contentPadding = PaddingValues(start = bleedStart, end = contentEnd + alignPad),
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items(tiles, key = { it.key }) { tile ->
                    AppTile(
                        tile = tile,
                        style = style,
                        width = tileW * shrink,
                        grow = Grow.CENTER,
                        images = images,
                        modifier = Modifier.animateItem().rowSlot(focus, tile.key, down),
                        onClick = { onOpen(tile) },
                        onHold = { onHold(tile) },
                    )
                }
                item(key = ADD_KEY) {
                    AddTile(style, addW * shrink, Grow.CENTER, Modifier.rowSlot(focus, ADD_KEY, down), onAdd)
                }
            }
            }
        }
    }
}

/**
 * Scrolls a focused tile so it sits at least [lead] px from the row's start (the bleed strip plus room
 * for the ring and growth) and [trail] px from its end, instead of just barely inside the row.
 * 0.9.0: with a [pitch] (tile + gap), it scrolls in whole steps, so tiles keep starting at [origin]
 * (the left safe line) plus whole steps: see [alignedScroll].
 */
@OptIn(ExperimentalFoundationApi::class)
internal class SafeLineBringIntoView(
    private val lead: Float,
    private val trail: Float,
    private val origin: Float = 0f,
    private val pitch: Float = 0f,
) : BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float =
        alignedScroll(offset, size, containerSize, lead, trail, origin, pitch)
}

/**
 * How far to scroll a row so the item at [offset] (size [size]) in a [container]-wide row is in view:
 * at least [lead] from the start and [trail] from the end. Pure, unit-tested.
 * With [pitch] > 0 the item lands on a step slot, [origin] + n × [pitch]: the slot nearest to where it is
 * now among those that keep it in view. So tiles stay on one grid and the first one shown starts on the
 * line; the answer is the same all through the scroll animation (it's asked again every frame).
 * Falls back to the plain "just enough" distance if no slot fits.
 */
internal fun alignedScroll(offset: Float, size: Float, container: Float, lead: Float, trail: Float, origin: Float, pitch: Float): Float {
    val start = offset - lead
    val end = offset + size - (container - trail)
    val plain = when {
        start < 0f -> start
        end > 0f -> minOf(end, start)
        else -> 0f
    }
    if (pitch <= 0f) return plain
    val nMin = kotlin.math.ceil((lead - origin) / pitch - EPS).toInt()
    val nMax = kotlin.math.floor((container - trail - size - origin) / pitch + EPS).toInt()
    if (nMin > nMax) return plain
    val n = kotlin.math.round((offset - origin) / pitch).toInt().coerceIn(nMin, nMax)
    val d = offset - (origin + n * pitch)
    return if (kotlin.math.abs(d) < 0.5f) 0f else d
}

private const val EPS = 0.001f

/**
 * Extra room after a long row's last item so its furthest scroll is a whole number of [pitch] steps
 * (then even the row's end keeps its first visible tile on the safe line). 0 when it doesn't scroll.
 */
internal fun alignEndPad(content: Float, viewport: Float, pitch: Float): Float {
    if (pitch <= 0f || content <= viewport) return 0f
    val rest = (content - viewport) % pitch
    return if (rest < 0.5f || pitch - rest < 0.5f) 0f else pitch - rest
}

/** Smallest even shrink before a row scrolls instead. */
private const val MIN_SHRINK = 0.85f

/** 1 when the row fits; else the factor that makes tiles + "+" + gaps exactly fill [available]. */
internal fun rowShrink(available: Dp, apps: Int, tileW: Dp, addW: Dp, gap: Dp): Float {
    val widths = tileW * apps + addW
    val needed = widths + gap * apps
    if (needed <= available) return 1f
    val factor = (available - gap * apps) / widths
    return if (factor >= MIN_SHRINK) factor else 1f
}

private fun Modifier.rowSlot(focus: RowFocus, key: String, down: ((Float) -> FocusRequester)?): Modifier =
    this
        .onGloballyPositioned { focus.bounds[key] = it.boundsInRoot() }
        .focusRequester(focus.requester(key))
        .then(
            if (down != null) {
                Modifier.focusProperties { this.down = down(focus.bounds[key]?.center?.x ?: 0f) }
            } else {
                Modifier
            },
        )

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

/** Loads (once) and returns an image from [images]; starts from the cache so a prefetched one shows at once. */
@Composable
private fun rememberTileImage(images: TileImages, id: String?): ImageBitmap? {
    val image by produceState(initialValue = id?.let { images.cached(it) }, id) {
        if (id != null && !images.isLoaded(id)) value = images.load(id)
    }
    return image
}

/**
 * A Home tile. Big tiles show the app's own TV banner; without one (and for pill / small tiles, and
 * inputs) it's the hi-fi tile: tinted (big/pill) or surface (small), a badge and the name. The badge
 * holds the app's real icon, else the monogram letter; inputs get the TV icon (game pad for consoles).
 */
@Composable
fun AppTile(
    tile: CatalogEntry,
    style: TileStyle,
    width: Dp,
    grow: Grow,
    images: TileImages,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onHold: () -> Unit,
    tag: String? = null,
) {
    val interaction = rememberInteraction()
    val shape = tileShape(style)
    val pkg = TileKey.packageOf(tile.key)
    val banner = rememberTileImage(images, if (style == TileStyle.BIG && pkg != null) TileImages.bannerId(pkg) else null)
    // v2: small tiles are frosted glass; big and pill tiles keep their solid tints (hi-fi).
    val fill = if (style == TileStyle.SMALL) null else CozyColors.tintFor(tile.name)
    val base = modifier
        .size(width, style.height.px)
        .cozyFocus(interaction, shape, grow = grow)
    // v2 glass: see-through tint (or surface) with a light edge and a soft resting shadow; banners sit on top.
    val tileModifier = (if (banner != null) base.glass(shape, frosted = false) else base.glass(shape, fill))
        .semantics { contentDescription = tile.name }
        .cozyHoldable(onClick = onClick, onHold = onHold)
        .cozyClickable(interaction, onClick)

    // A PS5 input gets its own banner, like the app banners: blue PlayStation symbol + black PS5 wordmark on white
    // (0.9.3 pick D, symbol added in 0.10.3, pick E).
    if (style == TileStyle.BIG && tile.isInput && isPs5(tile.name)) {
        Box(base.glass(shape, frosted = false).semantics { contentDescription = tile.name }
            .cozyHoldable(onClick = onClick, onHold = onHold)
            .cozyClickable(interaction, onClick)) {
            Box(Modifier.fillMaxSize().clip(shape).background(Ps5Banner.Paper, shape), contentAlignment = Alignment.Center) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Ps5Banner.GAP.px),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        CozyIcons.PlayStationSymbol,
                        contentDescription = null,
                        modifier = Modifier.size(Ps5Banner.SYMBOL_W.px, Ps5Banner.SYMBOL_H.px),
                        colorFilter = ColorFilter.tint(Ps5Banner.Blue),
                    )
                    Image(
                        CozyIcons.Ps5Wordmark,
                        contentDescription = null,
                        modifier = Modifier.size(Ps5Banner.WORD_W.px, Ps5Banner.WORD_H.px),
                        colorFilter = ColorFilter.tint(Ps5Banner.Ink),
                    )
                }
            }
            if (tag != null) TileTag(tag, Modifier.align(Alignment.TopEnd))
        }
        return
    }
    if (banner != null) {
        Box(tileModifier) {
            Image(banner, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().clip(shape))
            if (tag != null) TileTag(tag, Modifier.align(Alignment.TopEnd))
        }
        return
    }
    val badge: @Composable (Dp, Shape, Color, Int) -> Unit = { size, badgeShape, badgeFill, letterSize ->
        Badge(tile, pkg, images, size, badgeShape, badgeFill, letterSize)
    }
    when (style) {
        TileStyle.BIG -> Box(tileModifier) {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 24.px, vertical = 22.px),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                badge(54.px, RoundedCornerShape(16.px), CozyColors.MonoBg, 26)
                TileName(tile.name, style)
            }
            if (tag != null) TileTag(tag, Modifier.align(Alignment.TopEnd))
        }
        TileStyle.PILL -> Row(
            modifier = tileModifier.padding(horizontal = 28.px),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            badge(54.px, RoundedCornerShape(50), CozyColors.MonoBg, 26)
            TileName(tile.name, style, Modifier.weight(1f, fill = false).padding(start = 18.px))
        }
        TileStyle.SMALL -> Row(
            modifier = tileModifier.padding(horizontal = 22.px),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            badge(46.px, RoundedCornerShape(14.px), CozyColors.Surface2, 20)
            TileName(tile.name, style, Modifier.weight(1f, fill = false).padding(start = 14.px))
        }
    }
}

/** The small "On Home" tag in a big tile's top-right corner (All apps page). */
@Composable
private fun TileTag(text: String, modifier: Modifier) {
    Box(
        modifier
            .padding(top = 22.px, end = 22.px)
            .background(CozyColors.Panel.copy(alpha = 0.8f), RoundedCornerShape(50))
            .padding(horizontal = 12.px, vertical = 5.px),
    ) {
        Text(text, fontFamily = Nunito, fontWeight = FontWeight.ExtraBold, fontSize = 16.tx, color = CozyColors.Text)
    }
}

/** Icon for an input: game pad for a console, antenna for Live TV, else the TV. */
fun inputIcon(tile: CatalogEntry): ImageVector = when {
    tile.inputKind == com.rabuaysheh.tvcozyui.rows.InputKind.TUNER -> CozyIcons.Antenna
    CONSOLE.containsMatchIn(tile.name) -> CozyIcons.Pad
    else -> CozyIcons.Tv
}

/** True for an input named like a PS5 ("PS5", "PS 5", "PlayStation", "PlayStation 5"); it gets the PS5 banner. */
fun isPs5(name: String): Boolean = PS5.containsMatchIn(name)

private val PS5 = Regex("""\b(PS\s?5|PlayStation(\s?5)?)\b""", RegexOption.IGNORE_CASE)

/** PS5 banner colours and sizes (mock option E, 2026-12-29). Fixed on every theme, like app banners. */
private object Ps5Banner {
    val Paper = Color(0xFFF4F5F7)
    val Ink = Color(0xFF0B0F1A)
    val Blue = Color(0xFF0070D1)
    const val SYMBOL_W = 60
    const val SYMBOL_H = 50
    const val GAP = 14
    const val WORD_W = 150
    const val WORD_H = 33
}

private val CONSOLE = Regex("""\b(PS\s?\d|PlayStation|Xbox|Switch|Nintendo)\b""", RegexOption.IGNORE_CASE)

@Composable
private fun Badge(tile: CatalogEntry, pkg: String?, images: TileImages, size: Dp, shape: Shape, fill: Color, letterSize: Int) {
    val icon = rememberTileImage(images, pkg?.let { TileImages.iconId(it) })
    val ink = if (tile.isInput || fill == CozyColors.Surface2) CozyColors.Text else CozyColors.TileText
    Box(Modifier.size(size).clip(shape).background(fill, shape), contentAlignment = Alignment.Center) {
        when {
            icon != null -> Image(icon, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            tile.isInput -> Image(
                inputIcon(tile),
                contentDescription = null,
                modifier = Modifier.size(size * 0.5f),
                colorFilter = ColorFilter.tint(ink),
            )
            else -> Text(
                text = monogram(tile.name),
                fontFamily = Nunito,
                fontWeight = FontWeight.Black,
                fontSize = letterSize.tx,
                color = ink,
            )
        }
    }
}

@Composable
private fun TileName(name: String, style: TileStyle, modifier: Modifier = Modifier) {
    Text(
        text = name,
        modifier = modifier,
        fontFamily = Nunito,
        fontWeight = if (style == TileStyle.SMALL) FontWeight.ExtraBold else FontWeight.Black,
        fontSize = style.nameSize.tx,
        letterSpacing = if (style == TileStyle.SMALL) 0.tx else (-0.2).tx,
        color = if (style == TileStyle.SMALL) CozyColors.Text else CozyColors.TileText,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/** The "+" tile ending every row: frosted glass with a plus (v2 hi-fi). */
@Composable
fun AddTile(style: TileStyle, width: Dp, grow: Grow, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val interaction = rememberInteraction()
    val shape = tileShape(style)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(width, style.height.px)
            // No shadow: the tile is see-through, so a shadow under it would show inside it.
            .cozyFocus(interaction, shape, shadow = false, grow = grow)
            .glass(shape)
            .semantics { contentDescription = "Add an app to this row" }
            .cozyClickable(interaction, onClick),
    ) {
        Image(CozyIcons.Plus, contentDescription = null, modifier = Modifier.size(38.px), colorFilter = ColorFilter.tint(CozyColors.TextMuted))
    }
}
