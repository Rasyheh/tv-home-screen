package com.rabuaysheh.tvcozyui

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.rabuaysheh.tvcozyui.home.HomeScreen
import com.rabuaysheh.tvcozyui.prayer.PrayerTimesCalculator
import com.rabuaysheh.tvcozyui.prayer.Riyadh
import com.rabuaysheh.tvcozyui.ui.theme.CozyColors
import com.rabuaysheh.tvcozyui.ui.theme.CozyTheme
import java.time.LocalDate
import java.time.chrono.HijrahDate

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        logHijriCheck()
        setContent {
            // Accent lives in memory for now; Phase 6 saves it with DataStore.
            var accent by rememberSaveable { mutableIntStateOf(0) }
            CozyTheme(accent = CozyColors.AccentOptions[accent]) {
                HomeScreen(accentIndex = accent, onAccentChange = { accent = it })
            }
        }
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
