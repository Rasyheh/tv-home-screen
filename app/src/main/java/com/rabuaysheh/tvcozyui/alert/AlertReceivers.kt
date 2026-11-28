package com.rabuaysheh.tvcozyui.alert

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import com.rabuaysheh.tvcozyui.prayer.Prayer
import com.rabuaysheh.tvcozyui.prayer.PrayerAlerts
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.Instant

private val receiverScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

/** Runs [block] off the main thread while keeping the broadcast alive until it's done. */
private fun BroadcastReceiver.runAsync(block: suspend () -> Unit) {
    val pending = goAsync()
    receiverScope.launch {
        try {
            block()
        } catch (e: Exception) {
            Log.w(AlertScheduler.TAG, "Alert receiver failed", e)
        } finally {
            pending.finish()
        }
    }
}

/**
 * The prayer alarm (not exported: only our own AlarmManager PendingIntent reaches it).
 * Sets the next alarm first, then shows the card if the screen is on, we may draw over apps,
 * and the alarm isn't stale (no catch-up when the TV slept through the prayer).
 */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = runAsync {
        val prayer = intent.getStringExtra(AlertScheduler.EXTRA_PRAYER)
            ?.let { name -> Prayer.entries.firstOrNull { it.name == name } } ?: return@runAsync
        val time = Instant.ofEpochMilli(intent.getLongExtra(AlertScheduler.EXTRA_TIME, 0))
        val test = intent.getBooleanExtra(AlertScheduler.EXTRA_TEST, false)
        val now = Instant.now()

        if (!test) AlertScheduler.reschedule(context, after = maxOf(now, time).plusSeconds(1))

        val screenOn = context.getSystemService(PowerManager::class.java).isInteractive
        val overlayOk = Settings.canDrawOverlays(context)
        val late = !test && PrayerAlerts.isTooLate(time, now)
        Log.w(AlertScheduler.TAG, "Alarm $prayer test=$test screenOn=$screenOn overlay=$overlayOk late=$late")
        if (screenOn && overlayOk && !late) AlertService.start(context, prayer, time, test)
    }
}

/** Boot, clock / zone change and app update: set the alarm again. Only the system sends these. */
class RescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = runAsync {
        Log.w(AlertScheduler.TAG, "Reschedule on ${intent.action}")
        AlertScheduler.reschedule(context)
    }
}
