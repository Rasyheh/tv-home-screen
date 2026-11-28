package com.rabuaysheh.tvcozyui.alert

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.KeyEvent
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.rabuaysheh.tvcozyui.ui.theme.DESIGN_WIDTH_PX

/**
 * A small window drawn over every app (`TYPE_APPLICATION_OVERLAY`, needs SYSTEM_ALERT_WINDOW).
 * It hosts a ComposeView, so it brings its own lifecycle and saved-state owner (a service has neither).
 * The window is focusable so the remote can press the card's buttons; removing it hands focus
 * back to the app underneath. Back is caught here and becomes [onBack].
 *
 * Placement is in hi-fi px from the top-right corner: [top] and [end] are where the *window* starts,
 * so the content can draw its shadow and slide-in inside the window.
 */
class AlertOverlay(
    private val context: Context,
    private val top: Int,
    private val end: Int,
    private val onBack: () -> Unit,
) : LifecycleOwner, SavedStateRegistryOwner {
    private val registry = LifecycleRegistry(this)
    private val savedState = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = registry
    override val savedStateRegistry: SavedStateRegistry get() = savedState.savedStateRegistry

    private val windows = context.getSystemService(WindowManager::class.java)
    private var root: FrameLayout? = null

    fun show(content: @Composable () -> Unit) {
        if (root != null) return
        savedState.performAttach()
        savedState.performRestore(null)
        registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

        val frame = BackCatcher(context, onBack)
        frame.setViewTreeLifecycleOwner(this)
        frame.setViewTreeSavedStateRegistryOwner(this)
        frame.addView(
            ComposeView(context).apply {
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
                setContent(content)
            },
        )

        val scale = context.resources.displayMetrics.widthPixels / DESIGN_WIDTH_PX
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            // Focusable (no FLAG_NOT_FOCUSABLE) for the remote; touches outside pass through.
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = (end * scale).toInt()
            y = (top * scale).toInt()
            title = "Cozy Home prayer alert"
        }
        windows.addView(frame, params)
        root = frame
    }

    fun remove() {
        val frame = root ?: return
        root = null
        runCatching { windows.removeViewImmediate(frame) }
        registry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
    }

    /** Back (and Escape) close the card instead of reaching the app underneath. */
    @SuppressLint("ViewConstructor")
    private class BackCatcher(context: Context, private val onBack: () -> Unit) : FrameLayout(context) {
        override fun dispatchKeyEvent(event: KeyEvent): Boolean {
            if (event.keyCode == KeyEvent.KEYCODE_BACK || event.keyCode == KeyEvent.KEYCODE_ESCAPE) {
                if (event.action == KeyEvent.ACTION_UP && !event.isCanceled) onBack()
                return true
            }
            return super.dispatchKeyEvent(event)
        }
    }
}
