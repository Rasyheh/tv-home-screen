package com.rabuaysheh.tvcozyui.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.tv.material3.Text
import com.rabuaysheh.tvcozyui.ui.theme.CozyColors
import com.rabuaysheh.tvcozyui.ui.theme.CozyEasing
import com.rabuaysheh.tvcozyui.ui.theme.Nunito
import com.rabuaysheh.tvcozyui.ui.theme.px
import com.rabuaysheh.tvcozyui.ui.theme.tx
import kotlinx.coroutines.delay

/** Shows one short message at a time; a new message restarts the 1.8 s timer. */
@Stable
class ToastState {
    var message by mutableStateOf("")
        private set
    internal var serial by mutableIntStateOf(0)
        private set

    fun show(text: String) {
        message = text
        serial++
    }
}

@Composable
fun rememberToastState(): ToastState = remember { ToastState() }

/** The hi-fi toast: small pill at the bottom centre (60 px up), fades and rises in, ~1.8 s. */
@Composable
fun BoxScope.CozyToast(state: ToastState) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(state.serial) {
        if (state.serial == 0) return@LaunchedEffect
        visible = true
        delay(VISIBLE_MS)
        visible = false
    }
    val progress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(300, easing = CozyEasing),
        label = "toast",
    )
    if (progress == 0f) return
    val rise = 20.px
    val shape = RoundedCornerShape(50)
    Box(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = 60.px)
            .graphicsLayer {
                alpha = progress
                translationY = (1f - progress) * rise.toPx()
            }
            .outsideRing(shape, CozyColors.Line, 2.px)
            .background(CozyColors.Panel, shape)
            .padding(horizontal = 28.px, vertical = 16.px),
    ) {
        Text(
            text = state.message,
            fontFamily = Nunito,
            fontWeight = FontWeight.Bold,
            fontSize = 22.tx,
            color = CozyColors.Text,
        )
    }
}

private const val VISIBLE_MS = 1800L
