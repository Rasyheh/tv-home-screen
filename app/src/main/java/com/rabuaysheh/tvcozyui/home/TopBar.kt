package com.rabuaysheh.tvcozyui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.runtime.remember
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.tv.material3.Text
import com.rabuaysheh.tvcozyui.ui.components.Grow
import com.rabuaysheh.tvcozyui.ui.components.cozyClickable
import com.rabuaysheh.tvcozyui.ui.components.cozyFocus
import com.rabuaysheh.tvcozyui.ui.components.rememberInteraction
import com.rabuaysheh.tvcozyui.ui.theme.CozyColors
import com.rabuaysheh.tvcozyui.ui.components.glass
import com.rabuaysheh.tvcozyui.ui.theme.CozyIcons
import com.rabuaysheh.tvcozyui.ui.theme.Focus
import com.rabuaysheh.tvcozyui.ui.theme.Nunito
import com.rabuaysheh.tvcozyui.ui.theme.Tajawal
import com.rabuaysheh.tvcozyui.ui.theme.arabicSafe
import com.rabuaysheh.tvcozyui.ui.theme.px
import com.rabuaysheh.tvcozyui.ui.theme.tx
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import java.time.LocalDate
import java.time.LocalTime

private const val TABULAR = "tnum"

/**
 * Top bar, 96 px tall: greeting on the left · clock with both dates under it, then All apps, Inputs and
 * Settings on the right (0.9.0, mock Option B). The centre stays empty.
 */
@Composable
fun TopBar(
    time: LocalTime,
    date: LocalDate,
    onInputs: () -> Unit,
    onSettings: () -> Unit,
    settingsRequester: FocusRequester,
    inputsRequester: FocusRequester,
    onAllApps: () -> Unit = {},
    allAppsRequester: FocusRequester = remember { FocusRequester() },
    /** 0.10.0: the family calendar chip, centred between the greeting and the clock (mock option A). */
    calendarChip: @Composable () -> Unit = {},
) {
    Row(
        modifier = Modifier.fillMaxWidth().height(96.px),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Greeting(HomeFormat.greeting(time))
        // Only the room left between the greeting and the clock, so a long event can never overlap them.
        // 0.10.4: 56 px each side, enough for the focused chip's 8% growth plus its 5 px ring.
        Box(Modifier.weight(1f, fill = false).padding(horizontal = 56.px)) { calendarChip() }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Clock(time, date)
            Spacer(Modifier.width((22 + 18).px))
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
            color = CozyColors.TextMuted,
            style = androidx.tv.material3.LocalTextStyle.current.arabicSafe(),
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

/** 0.9.0: the clock (64 px, tabular) and under it, on one smaller line, the Hijri and Gregorian dates. */
@Composable
private fun Clock(time: LocalTime, date: LocalDate) {
    val hijri = remember(date) { DateLine.hijri(date) }
    val gregorian = remember(date) { DateLine.gregorian(date) }
    // Unbounded: Tajawal's tall font padding may take the two lines a few px past the 96 px bar.
    Column(Modifier.wrapContentHeight(unbounded = true), horizontalAlignment = Alignment.End) {
        Row {
            Text(
                text = HomeFormat.clock(time),
                modifier = Modifier.alignByBaseline(),
                fontFamily = Nunito,
                fontWeight = FontWeight.Black,
                fontSize = 64.tx,
                lineHeight = 64.tx,
                letterSpacing = (-1).tx,
                color = CozyColors.Text,
                style = androidx.tv.material3.LocalTextStyle.current.copy(fontFeatureSettings = TABULAR),
            )
            Text(
                text = HomeFormat.amPm(time),
                modifier = Modifier.alignByBaseline().padding(start = 8.px),
                fontFamily = Nunito,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 28.tx,
                color = CozyColors.Text,
            )
        }
        Row {
            if (hijri != null) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = hijri,
                        modifier = Modifier.alignByBaseline(),
                        fontFamily = Tajawal,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.tx,
                        color = CozyColors.TextMuted,
                        maxLines = 1,
                        style = androidx.tv.material3.LocalTextStyle.current.arabicSafe(),
                    )
                }
                Text(
                    text = "·",
                    modifier = Modifier.alignByBaseline().padding(horizontal = 12.px).graphicsLayer { alpha = 0.6f },
                    fontFamily = Nunito,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.tx,
                    color = CozyColors.TextMuted,
                )
            }
            Text(
                text = gregorian,
                modifier = Modifier.alignByBaseline(),
                fontFamily = Nunito,
                fontWeight = FontWeight.Bold,
                fontSize = 20.tx,
                color = CozyColors.TextMuted,
                maxLines = 1,
            )
        }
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
