package com.rabuaysheh.tvcozyui.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.focusGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.tv.material3.Text
import com.rabuaysheh.tvcozyui.ui.theme.CozyColors
import com.rabuaysheh.tvcozyui.ui.theme.CozyEasing
import com.rabuaysheh.tvcozyui.ui.theme.Nunito
import com.rabuaysheh.tvcozyui.ui.theme.px
import com.rabuaysheh.tvcozyui.ui.theme.tx

/**
 * The hi-fi panel: dim scrim over everything, a `panel` card (radius 26, `line` outline) that pops in
 * with a short rise. Back closes it, and focus can't wander out to the home screen behind it.
 * Centred for now; Phase 5's tile menu will add anchoring under a tile.
 */
@Composable
fun BoxScope.CozyPanel(
    visible: Boolean,
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    BackHandler(enabled = visible, onBack = onDismiss)
    val panelShape = RoundedCornerShape(26.px)
    if (visible) {
        Box(Modifier.fillMaxSize().background(CozyColors.Scrim))
    }
    val rise = with(LocalDensity.current) { 10.px.roundToPx() }
    AnimatedVisibility(
        visible = visible,
        modifier = Modifier.align(Alignment.Center),
        enter = fadeIn(tween(220, easing = CozyEasing)) +
            scaleIn(tween(220, easing = CozyEasing), initialScale = 0.98f) +
            slideInVertically(tween(220, easing = CozyEasing)) { rise },
        exit = ExitTransition.None,
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 360.px)
                .shadow(30.px, panelShape, clip = false, ambientColor = Color.Black, spotColor = Color.Black)
                .outsideRing(panelShape, CozyColors.Line, 2.px)
                .background(CozyColors.Panel, panelShape)
                .padding(18.px)
                .focusProperties { onExit = { cancelFocusChange() } }
                .focusGroup(),
        ) {
            Text(
                text = title,
                modifier = Modifier.padding(start = 12.px, end = 12.px, top = 6.px, bottom = 14.px),
                fontFamily = Nunito,
                fontWeight = FontWeight.Black,
                fontSize = 24.tx,
                color = CozyColors.Text,
            )
            content()
        }
    }
}
