package com.rabuaysheh.tvcozyui.ui.components

import android.view.KeyEvent as AndroidKeyEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Hold OK this long for the tile menu (hi-fi: 600 ms). */
const val HOLD_MS = 600L

/** OK on the remote, Enter on a keyboard. */
fun KeyEvent.isOk(): Boolean = when (nativeKeyEvent.keyCode) {
    AndroidKeyEvent.KEYCODE_DPAD_CENTER, AndroidKeyEvent.KEYCODE_ENTER, AndroidKeyEvent.KEYCODE_NUMPAD_ENTER -> true
    else -> false
}

private class HoldState {
    var job: Job? = null
    var down = false
    var held = false
}

/**
 * Press OK → [onClick] on release; hold OK ~0.6 s (or press the remote's Menu key) → [onHold] instead.
 * Put it before [cozyClickable] (which still makes the tile focusable and handles touch).
 * Only a press that started here counts, so releasing OK after the menu opens clicks nothing.
 */
@Composable
fun Modifier.cozyHoldable(onClick: () -> Unit, onHold: () -> Unit): Modifier {
    val scope = rememberCoroutineScope()
    val state = remember { HoldState() }
    val click by rememberUpdatedState(onClick)
    val hold by rememberUpdatedState(onHold)
    return onPreviewKeyEvent { e ->
        if (e.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_MENU) {
            if (e.type == KeyEventType.KeyDown && e.nativeKeyEvent.repeatCount == 0) hold()
            return@onPreviewKeyEvent true
        }
        if (!e.isOk()) return@onPreviewKeyEvent false
        when (e.type) {
            KeyEventType.KeyDown -> if (e.nativeKeyEvent.repeatCount == 0) {
                state.down = true
                state.held = false
                state.job?.cancel()
                state.job = scope.launch {
                    delay(HOLD_MS)
                    state.held = true
                    hold()
                }
            }
            KeyEventType.KeyUp -> {
                state.job?.cancel()
                state.job = null
                if (state.down && !state.held) click()
                state.down = false
            }
        }
        true
    }
}

/**
 * For panels opened by a hold: ignores OK key-repeats and a release whose press started elsewhere,
 * so the finger still on OK doesn't pick the first menu item.
 */
@Composable
fun Modifier.ignoreStrayOk(): Modifier {
    val pressed = remember { booleanArrayOf(false) }
    return onPreviewKeyEvent { e ->
        if (!e.isOk()) return@onPreviewKeyEvent false
        when (e.type) {
            KeyEventType.KeyDown -> {
                if (e.nativeKeyEvent.repeatCount > 0) return@onPreviewKeyEvent !pressed[0]
                pressed[0] = true
                false
            }
            KeyEventType.KeyUp -> {
                val stray = !pressed[0]
                pressed[0] = false
                stray
            }
            else -> false
        }
    }
}
