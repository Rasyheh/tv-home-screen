package com.rabuaysheh.tvcozyui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.em
import androidx.tv.material3.Text
import com.rabuaysheh.tvcozyui.rows.CatalogEntry
import com.rabuaysheh.tvcozyui.rows.RowId
import com.rabuaysheh.tvcozyui.rows.TileImages
import com.rabuaysheh.tvcozyui.ui.components.CozyPanel
import com.rabuaysheh.tvcozyui.ui.components.GlassBackdrop
import com.rabuaysheh.tvcozyui.ui.components.Grow
import com.rabuaysheh.tvcozyui.ui.components.MenuItem
import com.rabuaysheh.tvcozyui.ui.components.PanelPlacement
import com.rabuaysheh.tvcozyui.ui.components.cozyClickable
import com.rabuaysheh.tvcozyui.ui.components.cozyFocus
import com.rabuaysheh.tvcozyui.ui.components.firstFocus
import com.rabuaysheh.tvcozyui.ui.components.glass
import com.rabuaysheh.tvcozyui.ui.components.rememberInteraction
import com.rabuaysheh.tvcozyui.ui.theme.CozyColors
import com.rabuaysheh.tvcozyui.ui.theme.CozyIcons
import com.rabuaysheh.tvcozyui.ui.theme.Focus
import com.rabuaysheh.tvcozyui.ui.theme.LocalPalette
import com.rabuaysheh.tvcozyui.ui.theme.Nunito
import com.rabuaysheh.tvcozyui.ui.theme.SafeArea
import com.rabuaysheh.tvcozyui.ui.theme.Tajawal
import com.rabuaysheh.tvcozyui.ui.theme.px
import com.rabuaysheh.tvcozyui.ui.theme.tx
import kotlinx.coroutines.launch

/** The letter an app files under on the strip: A–Z, else "#" (Arabic names, numbers). Pure. */
fun letterOf(name: String): String {
    val c = name.trim().firstOrNull()?.uppercaseChar() ?: return "#"
    return if (c in 'A'..'Z') c.toString() else "#"
}

/** A to Z (ignoring case), then the "#" apps. Pure. */
fun allAppsOrder(apps: List<CatalogEntry>): List<CatalogEntry> =
    apps.sortedWith(compareBy<CatalogEntry> { letterOf(it.name) == "#" }.thenBy { it.name.lowercase() })

/**
 * v2 All apps page (`docs/design/cozy-home-all-apps.html`): every TV app as a Watch together big
 * tile, 5 per row, centred (58 px spare each side, so focused edge tiles stay inside the safe lines).
 * The letter strip jumps to the first app with that letter. OK opens; hold OK adds to (or moves
 * between) the home rows. Back returns to Home with focus on the All apps button.
 * Its banners use their own cache, which goes away when the page closes.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BoxScope.AllAppsPage(
    visible: Boolean,
    apps: List<CatalogEntry>,
    images: TileImages,
    rowOf: (String) -> RowId?,
    onOpen: (CatalogEntry) -> Unit,
    onAddTo: (CatalogEntry, RowId) -> Unit,
    onMoveTo: (CatalogEntry, RowId, RowId) -> Unit,
    onClose: () -> Unit,
) {
    if (!visible) return
    val ordered = remember(apps) { allAppsOrder(apps) }
    val letters = remember(ordered) { ordered.map { letterOf(it.name) }.distinct() }
    val tileRequesters = remember { mutableStateMapOf<String, FocusRequester>() }
    fun tileRequester(key: String) = tileRequesters.getOrPut(key) { FocusRequester() }
    val letterRequesters = remember(letters) { letters.associateWith { FocusRequester() } }
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    var lastTile by remember { mutableStateOf(ordered.firstOrNull()?.key) }
    var inLetters by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf<Pair<CatalogEntry, Rect>?>(null) }
    val menuFirst = remember { FocusRequester() }
    val currentLetter = ordered.firstOrNull { it.key == lastTile }?.let { letterOf(it.name) }

    // Back: from the strip, back into the grid; from the grid, close the page.
    BackHandler(enabled = menu == null) {
        if (inLetters) {
            lastTile?.let { runCatching { tileRequester(it).requestFocus() } }
        } else {
            onClose()
        }
    }
    var tileFocused by remember { mutableStateOf(false) }
    // Start on the first app. The grid's tiles only exist after its first layout, so keep trying for a
    // few frames (on the TV the first try landed on the letter strip instead).
    LaunchedEffect(ordered.isNotEmpty()) {
        val first = ordered.firstOrNull() ?: return@LaunchedEffect
        repeat(20) {
            withFrameNanos { }
            if (tileFocused) return@LaunchedEffect
            runCatching { tileRequester(first.key).requestFocus() }
        }
    }

    fun jumpTo(letter: String) {
        val index = ordered.indexOfFirst { letterOf(it.name) == letter }.takeIf { it >= 0 } ?: return
        scope.launch {
            gridState.scrollToItem(index - index % COLUMNS)
            withFrameNanos { }
            runCatching { tileRequester(ordered[index].key).requestFocus() }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(CozyColors.Background)
            .focusProperties { onExit = { cancelFocusChange() } }
            .focusGroup(),
    ) {
        GlassBackdrop()
        Column(
            Modifier.padding(start = SafeArea.SIDES.px, end = SafeArea.SIDES.px, top = SafeArea.TOP.px, bottom = SafeArea.BOTTOM.px),
        ) {
            // Header: the same 96 px band as the home top bar.
            Row(
                Modifier.fillMaxWidth().height(96.px),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        "كل التطبيقات",
                        fontFamily = Tajawal,
                        fontWeight = FontWeight.Medium,
                        fontSize = 26.tx,
                        lineHeight = 1.1.em,
                        color = CozyColors.TextMuted,
                        style = androidx.tv.material3.LocalTextStyle.current.copy(textDirection = TextDirection.Rtl),
                    )
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(18.px)) {
                        Text("All apps", fontFamily = Nunito, fontWeight = FontWeight.Black, fontSize = 48.tx, lineHeight = 1.1.em, letterSpacing = (-0.8).tx, color = CozyColors.Text)
                        Text(
                            "${ordered.size} apps",
                            modifier = Modifier.padding(bottom = 8.px),
                            fontFamily = Nunito,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.tx,
                            color = CozyColors.TextMuted,
                        )
                    }
                }
                Row(
                    Modifier
                        .glass(RoundedCornerShape(40.px), fill = LocalPalette.current.strip, shadow = false)
                        .padding(horizontal = 14.px, vertical = 8.px),
                    horizontalArrangement = Arrangement.spacedBy(10.px),
                ) {
                    letters.forEachIndexed { i, letter ->
                        LetterButton(
                            letter = letter,
                            current = letter == currentLetter,
                            grow = if (i == letters.lastIndex) Grow.FROM_END else Grow.CENTER,
                            modifier = Modifier
                                .focusRequester(letterRequesters.getValue(letter))
                                .onFocusChanged { if (it.isFocused) inLetters = true }
                                .focusProperties {
                                    up = FocusRequester.Cancel
                                    down = lastTile?.let { tileRequester(it) } ?: FocusRequester.Default
                                },
                            onClick = { jumpTo(letter) },
                        )
                    }
                }
            }
            // Grid: 5 × 300 + 4 × 28 = 1612, centred in the 1728 safe width.
            val density = LocalDensity.current
            val room = 18.px
            val bringSpec = remember(density) { with(density) { SafeLineBringIntoView(room.toPx(), room.toPx()) } }
            Box(Modifier.fillMaxWidth().padding(top = 12.px).clipToBounds(), contentAlignment = Alignment.TopCenter) {
                CompositionLocalProvider(LocalBringIntoViewSpec provides bringSpec) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(COLUMNS),
                        state = gridState,
                        modifier = Modifier.width((COLUMNS * 300 + (COLUMNS - 1) * 28).px).fillMaxSize(),
                        contentPadding = PaddingValues(top = room, bottom = room),
                        horizontalArrangement = Arrangement.spacedBy(28.px),
                        verticalArrangement = Arrangement.spacedBy(28.px),
                    ) {
                        itemsIndexed(ordered, key = { _, e -> e.key }) { index, entry ->
                            var bounds by remember { mutableStateOf(Rect.Zero) }
                            val onHome = rowOf(entry.key) != null
                            AppTile(
                                tile = entry,
                                style = TileStyle.BIG,
                                width = 300.px,
                                grow = Grow.CENTER,
                                images = images,
                                tag = if (onHome) "On Home" else null,
                                modifier = Modifier
                                    .onGloballyPositioned { bounds = it.boundsInRoot() }
                                    .focusRequester(tileRequester(entry.key))
                                    .onFocusChanged {
                                        if (it.isFocused) {
                                            lastTile = entry.key
                                            inLetters = false
                                            tileFocused = true
                                        }
                                    }
                                    .focusProperties {
                                        if (index < COLUMNS) up = letterRequesters[letterOf(entry.name)] ?: FocusRequester.Default
                                    },
                                onClick = { onOpen(entry) },
                                onHold = { menu = entry to bounds },
                            )
                        }
                    }
                }
            }
        }

        val target = menu
        CozyPanel(
            visible = target != null,
            title = target?.first?.name.orEmpty(),
            onDismiss = {
                val key = target?.first?.key
                menu = null
                key?.let { runCatching { tileRequester(it).requestFocus() } }
            },
            placement = target?.let { PanelPlacement.Under(it.second) } ?: PanelPlacement.Center,
            firstFocus = menuFirst,
        ) {
            val entry = target?.first ?: return@CozyPanel
            val from = rowOf(entry.key)
            RowId.entries.filter { it != from }.forEachIndexed { n, row ->
                MenuItem(
                    icon = if (from == null) CozyIcons.Plus else CozyIcons.Rows,
                    label = if (from == null) "Add to ${row.label}" else "Move to ${row.label}",
                    onClick = {
                        menu = null
                        if (from == null) onAddTo(entry, row) else onMoveTo(entry, from, row)
                        runCatching { tileRequester(entry.key).requestFocus() }
                    },
                    modifier = Modifier.firstFocus(if (n == 0) menuFirst else null),
                )
            }
        }
    }
}

private const val COLUMNS = 5

/** A 56 px round letter on the strip; the current app's letter is filled, focus = ring + 1.10. */
@Composable
private fun LetterButton(letter: String, current: Boolean, grow: Grow, modifier: Modifier, onClick: () -> Unit) {
    val interaction = rememberInteraction()
    val focused by interaction.collectIsFocusedAsState()
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(56.px)
            .cozyFocus(interaction, CircleShape, scale = Focus.ROUND_BUTTON_SCALE, grow = grow)
            .then(if (current || focused) Modifier.background(CozyColors.Surface2, CircleShape) else Modifier)
            .semantics { contentDescription = "Jump to $letter" }
            .cozyClickable(interaction, onClick),
    ) {
        Text(
            letter,
            fontFamily = Nunito,
            fontWeight = FontWeight.Black,
            fontSize = (if (letter == "#") 26 else 24).tx,
            color = if (current || focused) CozyColors.Text else CozyColors.TextMuted,
        )
    }
}
