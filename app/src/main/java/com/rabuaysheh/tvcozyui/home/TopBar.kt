package com.rabuaysheh.tvcozyui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.runtime.remember
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.em
import androidx.tv.material3.Text
import com.rabuaysheh.tvcozyui.ui.components.Grow
import com.rabuaysheh.tvcozyui.ui.components.cozyClickable
import com.rabuaysheh.tvcozyui.ui.components.cozyFocus
import com.rabuaysheh.tvcozyui.ui.components.rememberInteraction
import com.rabuaysheh.tvcozyui.ui.theme.CozyColors
import com.rabuaysheh.tvcozyui.ui.theme.LocalPalette
import com.rabuaysheh.tvcozyui.ui.components.glass
import com.rabuaysheh.tvcozyui.prayer.Look
import androidx.compose.ui.graphics.Color
import com.rabuaysheh.tvcozyui.ui.theme.CozyIcons
import com.rabuaysheh.tvcozyui.ui.theme.Focus
import com.rabuaysheh.tvcozyui.ui.theme.LocalAccent
import com.rabuaysheh.tvcozyui.ui.theme.Nunito
import com.rabuaysheh.tvcozyui.ui.theme.Tajawal
import com.rabuaysheh.tvcozyui.ui.theme.px
import com.rabuaysheh.tvcozyui.ui.theme.tx
import java.time.LocalTime

private const val TABULAR = "tnum"

/** Top bar, 96 px tall: greeting · prayer strip · clock + All apps, Inputs and Settings. */
@Composable
fun TopBar(
    time: LocalTime,
    slots: List<PrayerSlot>,
    onInputs: () -> Unit,
    onSettings: () -> Unit,
    settingsRequester: FocusRequester,
    inputsRequester: FocusRequester,
    onAllApps: () -> Unit = {},
    allAppsRequester: FocusRequester = remember { FocusRequester() },
) {
    Row(
        modifier = Modifier.fillMaxWidth().height(96.px),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Greeting(HomeFormat.greeting(time))
        PrayerStripRow(slots)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Clock(time)
            Spacer(Modifier.width((14 + 18).px))
            // v2: All apps, just left of Inputs.
            RoundButton(CozyIcons.AllApps, "All apps", onAllApps, Modifier.focusRequester(allAppsRequester))
            Spacer(Modifier.width(18.px))
            RoundButton(CozyIcons.Tv, "TV inputs", onInputs, Modifier.focusRequester(inputsRequester))
            Spacer(Modifier.width(18.px))
            // Settings sits on the right safe-area line, so it grows leftwards.
            RoundButton(CozyIcons.Settings, "Settings", onSettings, Modifier.focusRequester(settingsRequester), Grow.FROM_END)
        }
    }
}

@Composable
private fun Greeting(greeting: Greeting) {
    Column {
        Text(
            text = greeting.arabic,
            fontFamily = Tajawal,
            fontWeight = FontWeight.Medium,
            fontSize = 26.tx,
            lineHeight = 1.1.em,
            color = CozyColors.TextMuted,
            style = androidx.tv.material3.LocalTextStyle.current.copy(textDirection = TextDirection.Rtl),
        )
        Text(
            text = greeting.english,
            fontFamily = Nunito,
            fontWeight = FontWeight.Black,
            fontSize = 48.tx,
            lineHeight = 1.1.em,
            letterSpacing = (-0.8).tx,
            color = CozyColors.Text,
        )
    }
}

/** Five prayers laid out right to left (الفجر on the right), gap 38, bottoms aligned. */
@Composable
private fun PrayerStripRow(slots: List<PrayerSlot>) {
    // v2: the prayer colour is the look's own (gold at night, terracotta by day), not the focus accent.
    val accent = CozyColors.Top
    val pillFill = if (LocalPalette.current.look == Look.DAY) Color.White.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.16f)
    val stripShape = RoundedCornerShape(30.px)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Row(
            // The next-prayer pill is taller than the 96 px bar and overflows it, as in the hi-fi.
            // v2 glass: the whole strip sits on its own see-through band (themes mock `.glass .prayers`).
            modifier = Modifier
                .wrapContentHeight(unbounded = true)
                .glass(stripShape, fill = LocalPalette.current.strip, shadow = false)
                .padding(horizontal = 26.px, vertical = 8.px),
            horizontalArrangement = Arrangement.spacedBy(38.px),
            verticalAlignment = Alignment.Bottom,
        ) {
            slots.forEach { slot ->
                val next = slot.state == SlotState.NEXT
                val pillShape = RoundedCornerShape(20.px)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.px),
                    modifier = Modifier
                        .graphicsLayer { alpha = if (slot.state == SlotState.PAST) 0.45f else 1f }
                        .then(
                            if (next) {
                                Modifier
                                    .glass(pillShape, fill = pillFill)
                                    .border(3.px, accent, pillShape)
                                    .padding(horizontal = 22.px, vertical = 10.px)
                            } else {
                                Modifier
                            },
                        ),
                ) {
                    Text(
                        text = slot.prayer.arabic,
                        fontFamily = Tajawal,
                        fontWeight = if (next) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 21.tx,
                        lineHeight = (if (next) 31 else 29).tx,
                        color = if (next) accent else CozyColors.TextMuted,
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = slot.time,
                            fontFamily = Tajawal,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 26.tx,
                            lineHeight = 39.tx,
                            color = CozyColors.Text,
                            style = androidx.tv.material3.LocalTextStyle.current.copy(fontFeatureSettings = TABULAR),
                        )
                    }
                    if (slot.countdown != null) {
                        Text(
                            text = slot.countdown,
                            modifier = Modifier.offset(y = (-2).px),
                            fontFamily = Tajawal,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.tx,
                            lineHeight = 25.tx,
                            color = accent,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Clock(time: LocalTime) {
    Row {
        Text(
            text = HomeFormat.clock(time),
            modifier = Modifier.alignByBaseline(),
            fontFamily = Nunito,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 46.tx,
            letterSpacing = (-0.5).tx,
            color = CozyColors.Text,
            style = androidx.tv.material3.LocalTextStyle.current.copy(fontFeatureSettings = TABULAR),
        )
        Text(
            text = HomeFormat.amPm(time),
            modifier = Modifier.alignByBaseline().padding(start = 6.px),
            fontFamily = Nunito,
            fontWeight = FontWeight.Bold,
            fontSize = 24.tx,
            color = CozyColors.TextMuted,
        )
    }
}

/** 76 px round surface button with a 34 px stroke icon; focus scales 1.10. */
@Composable
private fun RoundButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    grow: Grow = Grow.CENTER,
) {
    val interaction = rememberInteraction()
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(76.px)
            .cozyFocus(interaction, CircleShape, scale = Focus.ROUND_BUTTON_SCALE, grow = grow)
            .glass(CircleShape)
            .semantics { contentDescription = label }
            .cozyClickable(interaction, onClick),
    ) {
        Image(icon, contentDescription = null, modifier = Modifier.size(34.px), colorFilter = ColorFilter.tint(CozyColors.Text))
    }
}
