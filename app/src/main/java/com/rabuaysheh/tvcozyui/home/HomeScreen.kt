package com.rabuaysheh.tvcozyui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Text
import com.rabuaysheh.tvcozyui.ui.theme.CozyColors
import com.rabuaysheh.tvcozyui.ui.theme.Focus
import com.rabuaysheh.tvcozyui.ui.theme.LocalAccent
import com.rabuaysheh.tvcozyui.ui.theme.Nunito
import com.rabuaysheh.tvcozyui.ui.theme.SafeArea
import com.rabuaysheh.tvcozyui.ui.theme.Tajawal
import com.rabuaysheh.tvcozyui.ui.theme.px
import com.rabuaysheh.tvcozyui.ui.theme.tx

/** Phase 2 placeholder: proves fonts, colours, the px scale and the focus ring on the real TV. */
@Composable
fun HomeScreen() {
    val accent = LocalAccent.current
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CozyColors.Background)
            .padding(
                start = SafeArea.SIDES.px,
                end = SafeArea.SIDES.px,
                top = SafeArea.TOP.px,
                bottom = SafeArea.BOTTOM.px,
            ),
        verticalArrangement = Arrangement.Center,
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Text(
                text = "أهلاً بالعائلة",
                fontFamily = Tajawal,
                fontWeight = FontWeight.Medium,
                fontSize = 26.tx,
                color = CozyColors.TextMuted,
            )
        }
        Text(
            text = "Hello, family",
            fontFamily = Nunito,
            fontWeight = FontWeight.Black,
            fontSize = 48.tx,
            color = CozyColors.Text,
        )
        Spacer(Modifier.height(40.px))
        Button(
            onClick = {},
            modifier = Modifier.focusRequester(focus),
            shape = ButtonDefaults.shape(RoundedCornerShape(50)),
            scale = ButtonDefaults.scale(focusedScale = Focus.SCALE),
            colors = ButtonDefaults.colors(
                containerColor = CozyColors.Surface,
                contentColor = CozyColors.Text,
                focusedContainerColor = CozyColors.Surface,
                focusedContentColor = CozyColors.Text,
            ),
            border = ButtonDefaults.border(
                focusedBorder = Border(BorderStroke(Focus.RING_PX.px, accent)),
            ),
            contentPadding = PaddingValues(horizontal = 36.px, vertical = 18.px),
        ) {
            Text(
                text = "Cozy Home is on the TV",
                fontFamily = Nunito,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 26.tx,
            )
        }
    }
}
