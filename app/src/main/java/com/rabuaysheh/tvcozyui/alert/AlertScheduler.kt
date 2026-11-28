package com.rabuaysheh.tvcozyui.alert

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import com.rabuaysheh.tvcozyui.data.SettingsStore
import com.rabuaysheh.tvcozyui.prayer.Prayer
import com.rabuaysheh.tvcozyui.prayer.PrayerAlerts
import com.rabuaysheh.tvcozyui.prayer.PrayerTimesCalculator
import java.time.Instant

/**
 * Keeps exactly one alarm set: the next enabled prayer (times from `:prayer`, zone Asia/Riyadh).
 * Called after each alert, on boot / clock change / app update, whenever Home opens, and when a
 * Settings switch changes. Setting it again simply replaces the old one.
 */
object AlertScheduler {
    const val EXTRA_PRAYER = "prayer"
    const val EXTRA_TIME = "time"
    const val EXTRA_TEST = "test"

    private const val REQUEST_PRAYER = 1
    private const val REQUEST_TEST = 2
    private const val TEST_DELAY_SECONDS = 10L

    private val calculator = PrayerTimesCalculator()

    suspend fun reschedule(context: Context, after: Instant = Instant.now()) {
        schedule(context, SettingsStore(context).current().alerts, after)
    }

    fun schedule(context: Context, enabled: Set<Prayer>, after: Instant = Instant.now()) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val next = PrayerAlerts.nextAlert(calculator, after, enabled)
        if (next == null) {
            alarms.cancel(pending(context, REQUEST_PRAYER, Intent(context, AlarmReceiver::class.java)))
            Log.w(TAG, "No prayer alerts enabled; alarm cleared")
            return
        }
        val intent = Intent(context, AlarmReceiver::class.java)
            .putExtra(EXTRA_PRAYER, next.prayer.name)
            .putExtra(EXTRA_TIME, next.time.toInstant().toEpochMilli())
        setExact(alarms, next.time.toInstant().toEpochMilli(), pending(context, REQUEST_PRAYER, intent))
        Log.w(TAG, "Next prayer alert: ${next.prayer} at ${next.time}")
    }

    /** Settings → Test: the real alarm path, 10 s from now, so there's time to open a show first. */
    fun scheduleTest(context: Context) {
        val latest = PrayerAlerts.latest(calculator, Instant.now())
        val intent = Intent(context, AlarmReceiver::class.java)
            .putExtra(EXTRA_PRAYER, latest.prayer.name)
            .putExtra(EXTRA_TIME, latest.time.toInstant().toEpochMilli())
            .putExtra(EXTRA_TEST, true)
        val at = System.currentTimeMillis() + TEST_DELAY_SECONDS * 1000
        setExact(context.getSystemService(AlarmManager::class.java), at, pending(context, REQUEST_TEST, intent))
    }

    // The TV runs Android 11 (API 30), where exact alarms need no permission. The lint check is
    // about Android 12+, which this launcher never runs on.
    @SuppressLint("ScheduleExactAlarm", "MissingPermission")
    private fun setExact(alarms: AlarmManager, atMillis: Long, intent: PendingIntent) {
        alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, intent)
    }

    private fun pending(context: Context, request: Int, intent: Intent): PendingIntent =
        PendingIntent.getBroadcast(context, request, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    const val TAG = "CozyAlert"
}
