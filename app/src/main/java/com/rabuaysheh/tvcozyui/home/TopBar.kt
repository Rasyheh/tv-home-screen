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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextDirection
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
import com.rabuaysheh.tvcozyui.ui.theme.px
import com.rabuaysheh.tvcozyui.ui.theme.tx
import java.time.LocalTime

private const val TABULAR = "tnum"

/** Top bar, 96 px tall: greeting · clock + All apps, Inputs and Settings (0.9.0: the prayer strip moved to the prayer row). */
@Composable
fun TopBar(
    time: LocalTime,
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
