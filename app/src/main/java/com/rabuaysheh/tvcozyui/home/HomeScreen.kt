package com.rabuaysheh.tvcozyui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.rabuaysheh.tvcozyui.prayer.PrayerTimesCalculator
import com.rabuaysheh.tvcozyui.rows.SampleRows
import com.rabuaysheh.tvcozyui.ui.components.CozyPanel
import com.rabuaysheh.tvcozyui.ui.components.CozyToast
import com.rabuaysheh.tvcozyui.ui.components.cozyClickable
import com.rabuaysheh.tvcozyui.ui.components.cozyFocus
import com.rabuaysheh.tvcozyui.ui.components.rememberInteraction
import com.rabuaysheh.tvcozyui.ui.components.rememberToastState
import com.rabuaysheh.tvcozyui.ui.theme.CozyColors
import com.rabuaysheh.tvcozyui.ui.theme.SafeArea
import com.rabuaysheh.tvcozyui.ui.theme.px

/** Accent options for the Settings panel, in the hi-fi's order. */
val AccentNames = listOf("Amber", "Coral", "Sage", "Sky")

/** The cozy home screen, laid out on the hi-fi's 1920×1080 grid with its safe area. */
@Composable
fun HomeScreen(accentIndex: Int, onAccentChange: (Int) -> Unit) {
    val calculator = remember { PrayerTimesCalculator() }
    val now by rememberRiyadhNow()
    val date = now.toLocalDate()
    val today = remember(date) { calculator.timesFor(date) }
    val slots = remember(now) { PrayerStrip.build(today, calculator.nextPrayer(now.toInstant()), now) }

    val toast = rememberToastState()
    var accentPanel by remember { mutableStateOf(false) }

    val watch = remember { RowFocus(SampleRows.watchTogether.size + 1) }
    val kids = remember { RowFocus(SampleRows.kidsCorner.size + 1) }
    val house = remember { RowFocus(SampleRows.aroundTheHouse.size + 1) }
    val settingsRequester = remember { FocusRequester() }
    val firstSwatch = remember { FocusRequester() }

    LaunchedEffect(Unit) { watch.requesters.first().requestFocus() }
    LaunchedEffect(accentPanel) {
        if (accentPanel) firstSwatch.requestFocus()
    }

    Box(Modifier.fillMaxSize().background(CozyColors.Background)) {
        Column(
            Modifier.padding(start = SafeArea.SIDES.px, end = SafeArea.SIDES.px, top = SafeArea.TOP.px, bottom = SafeArea.BOTTOM.px),
        ) {
            TopBar(
                time = now.toLocalTime(),
                slots = slots,
                onInputs = { toast.show("Inputs: HDMI 1 · HDMI 2 · Live TV") },
                onSettings = { accentPanel = true },
                settingsRequester = settingsRequester,
            )
            Spacer(Modifier.height(30.px))
            PhotoFrame()
            Spacer(Modifier.height(34.px))
            AppRow(
                label = "Watch together",
                apps = SampleRows.watchTogether,
                style = TileStyle.BIG,
                focus = watch,
                onOpen = { toast.show("Opening $it…") },
                onAdd = { toast.show("Adding apps comes in Phase 5") },
                bleedEnd = SafeArea.SIDES.px,
                startsAtEdge = true,
                endsAtEdge = true,
                // Down from Watch together always lands in Kids corner, on the nearest tile (hi-fi D-pad).
                down = { x -> kids.nearest(x) },
            )
            Spacer(Modifier.height(34.px))
            // Kids corner on the left line, Around the house ending on the right line (at least 64 px apart).
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(64.px, Alignment.End)) {
                AppRow(
                    label = "Kids corner",
                    apps = SampleRows.kidsCorner,
                    style = TileStyle.PILL,
                    focus = kids,
                    onOpen = { toast.show("Opening $it…") },
                    onAdd = { toast.show("Adding apps comes in Phase 5") },
                    bleedEnd = 32.px,
                    modifier = Modifier.weight(1f),
                    startsAtEdge = true,
                )
                AppRow(
                    label = "Around the house",
                    apps = SampleRows.aroundTheHouse,
                    style = TileStyle.SMALL,
                    focus = house,
                    onOpen = { toast.show("Opening $it…") },
                    onAdd = { toast.show("Adding apps comes in Phase 5") },
                    bleedEnd = SafeArea.SIDES.px,
                    endsAtEdge = true,
                )
            }
        }

        CozyPanel(
            visible = accentPanel,
            title = "Accent colour",
            onDismiss = {
                accentPanel = false
                settingsRequester.requestFocus()
            },
        ) {
            Row(
                modifier = Modifier.padding(start = 12.px, end = 12.px, top = 6.px, bottom = 10.px),
                horizontalArrangement = Arrangement.spacedBy(16.px),
            ) {
                CozyColors.AccentOptions.forEachIndexed { i, color ->
                    val interaction = rememberInteraction()
                    Box(
                        Modifier
                            .then(if (i == accentIndex) Modifier.focusRequester(firstSwatch) else Modifier)
                            .size(64.px)
                            .cozyFocus(interaction, CircleShape, scale = 1.12f, ringColor = CozyColors.Text, ringWidth = 4.px, shadow = false)
                            .background(color, CircleShape)
                            .semantics { contentDescription = AccentNames[i] }
                            .cozyClickable(interaction) {
                                onAccentChange(i)
                                accentPanel = false
                                settingsRequester.requestFocus()
                                toast.show("${AccentNames[i]} accent")
                            },
                    )
                }
            }
        }

        CozyToast(toast)
    }
}
