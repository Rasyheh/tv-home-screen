package com.rabuaysheh.tvcozyui

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.KeyEvent
import com.rabuaysheh.tvcozyui.home.IdleWatch
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import com.rabuaysheh.tvcozyui.photos.PhotoMode
import kotlinx.coroutines.delay
import androidx.lifecycle.lifecycleScope
import com.rabuaysheh.tvcozyui.alert.AlertScheduler
import com.rabuaysheh.tvcozyui.data.SettingsStore
import kotlinx.coroutines.launch
import com.rabuaysheh.tvcozyui.home.HomeScreen
import com.rabuaysheh.tvcozyui.prayer.PrayerTimesCalculator
import com.rabuaysheh.tvcozyui.prayer.Riyadh
import com.rabuaysheh.tvcozyui.home.lookAt
import com.rabuaysheh.tvcozyui.home.rememberLookNow
import com.rabuaysheh.tvcozyui.ui.theme.CozyPalettes
import com.rabuaysheh.tvcozyui.ui.theme.CozyTheme
import java.time.LocalDate
import java.time.chrono.HijrahDate

class MainActivity : ComponentActivity() {
    /** Counts Home button presses that reach the running Cozy Home; the screen resets on each one. */
    private val homePresses = mutableIntStateOf(0)

    /** 0.9.1 photo mode: every key restarts the wait; while photo mode shows, a key only brings Home back. */
    private val idle = IdleWatch()

    /** The key that woke photo mode: its repeats and its release are swallowed too. */
    private var swallowKey = KeyEvent.KEYCODE_UNKNOWN

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val code = event.keyCode
        // Volume and mute keep working in photo mode and don't count as "using Home".
        if (code == KeyEvent.KEYCODE_VOLUME_UP || code == KeyEvent.KEYCODE_VOLUME_DOWN || code == KeyEvent.KEYCODE_VOLUME_MUTE) {
            return super.dispatchKeyEvent(event)
        }
        if (code == swallowKey && code != KeyEvent.KEYCODE_UNKNOWN) {
            if (event.action == KeyEvent.ACTION_UP) swallowKey = KeyEvent.KEYCODE_UNKNOWN
            return true
        }
        if (event.action == KeyEvent.ACTION_DOWN) {
            if (idle.showing) {
                // Any button brings Home back and does nothing else (no tile opens, Back doesn't go anywhere).
                idle.wake()
                swallowKey = code
                return true
            }
            idle.touch()
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // singleTask: the Home button lands here instead of starting a new Cozy Home.
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            homePresses.intValue++
            idle.wake()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        logHijriCheck()
        val store = SettingsStore(this)
        setContent {
            // Wait for the saved settings (a few ms) so the accent doesn't flash amber first.
            val settings by store.settings.collectAsState(initial = null)
            val current = settings
            val lookNow = rememberLookNow()
            if (current == null) {
                Box(Modifier.fillMaxSize().background(CozyPalettes.Night.background))
            } else {
                // v2: Glass Day from sunrise, Glass Night from Maghrib (or as set in Settings).
                CozyTheme(look = lookAt(lookNow, current.look), accentIndex = current.accent) {
                    KeepAwake(current.photoModeAfter, current.photoModeFor, idle)
                    HomeScreen(settings = current, store = store, homePresses = homePresses.intValue, idle = idle)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        stayOpaque()
        // Coming back to Home (from an app, an input, the alert card) counts as using it.
        idle.wake()
        // Opening Home is a good moment to make sure the next prayer alarm is set.
        lifecycleScope.launch { AlertScheduler.reschedule(this@MainActivity) }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) stayOpaque()
    }

    /**
     * Home-freeze fix: on this TV something flags Cozy Home as translucent at runtime. Android 11
     * always layers Home under other apps, so a translucent Home leaves the paused app (YouTube,
     * Hydra...) drawn on top, frozen. Telling the system we're opaque makes it hide the app behind.
     * A no-op when we're already opaque.
     */
    private fun stayOpaque() {
        setTranslucent(false)
    }

    /** Phase 3 follow-up: confirm the TV's HijrahDate (Umm al-Qura) agrees with the JVM's. Read with logcat. */
    private fun logHijriCheck() {
        val today = LocalDate.now(Riyadh.ZONE)
        val ramadan = PrayerTimesCalculator().isRamadan(today)
        val probe = LocalDate.of(2027, 2, 8) // JDK: 1 Ramadan 1448
        // Warn level on purpose: the TCL build dropped our Info line from logcat.
        Log.w(
            "CozyHome",
            "Hijri check: today=$today hijri=${HijrahDate.from(today)} ramadan=$ramadan " +
                "probe=$probe hijri=${HijrahDate.from(probe)}",
        )
    }
}

/**
 * 0.9.2: the TV's own screen saver started before photo mode. While Cozy Home is in front and photo
 * mode is on, keep the screen awake (the window's keep-screen-on flag, no permission, no TV setting),
 * up to "Photo mode for" after photo mode starts; then let go so the TV's screen saver and sleep timer
 * work again. Checked on every key press and every 30 s. Only matters while our window is visible.
 */
@Composable
private fun KeepAwake(afterMinutes: Int, forMinutes: Int, idle: IdleWatch) {
    val view = LocalView.current
    LaunchedEffect(afterMinutes, forMinutes, idle.lastKey) {
        while (true) {
            val awake = PhotoMode.keepAwake(afterMinutes, forMinutes, idle.idleMillis())
            if (view.keepScreenOn != awake) {
                view.keepScreenOn = awake
                Log.w("CozyHome", "Keep screen awake: $awake")
            }
            if (!awake) break
            delay(KEEP_AWAKE_CHECK_MS)
        }
    }
}

private const val KEEP_AWAKE_CHECK_MS = 30_000L
