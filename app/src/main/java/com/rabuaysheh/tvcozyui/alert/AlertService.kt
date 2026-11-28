package com.rabuaysheh.tvcozyui.alert

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.provider.Settings
import android.util.Log
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.rabuaysheh.tvcozyui.R
import com.rabuaysheh.tvcozyui.data.SettingsStore
import com.rabuaysheh.tvcozyui.prayer.AdhanFiles
import com.rabuaysheh.tvcozyui.prayer.AlertText
import com.rabuaysheh.tvcozyui.prayer.Prayer
import com.rabuaysheh.tvcozyui.prayer.Riyadh
import androidx.compose.runtime.CompositionLocalProvider
import com.rabuaysheh.tvcozyui.prayer.Look
import com.rabuaysheh.tvcozyui.ui.theme.CozyPalettes
import com.rabuaysheh.tvcozyui.ui.theme.LocalAccent
import com.rabuaysheh.tvcozyui.ui.theme.CozyTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.File
import java.time.Instant

/**
 * Lives only while the prayer card (and maybe the Adhan) is on screen, then stops itself.
 * It's a foreground service so Android doesn't kill it mid-Adhan; on the TV its notification is invisible.
 */
class AlertService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var overlay: AlertOverlay? = null
    private var player: AdhanPlayer? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        goForeground()
        val prayer = intent?.getStringExtra(AlertScheduler.EXTRA_PRAYER)
            ?.let { name -> Prayer.entries.firstOrNull { it.name == name } }
        if (prayer == null || !Settings.canDrawOverlays(this)) {
            finish()
            return START_NOT_STICKY
        }
        val time = Instant.ofEpochMilli(intent.getLongExtra(AlertScheduler.EXTRA_TIME, 0)).atZone(Riyadh.ZONE)
        scope.launch {
            val settings = SettingsStore(this@AlertService).current()
            val file = adhanFile(prayer)?.takeIf { settings.adhanButton }
            closeCard()
            val text = AlertText.of(prayer, time)
            val state = PrayerCardState(text.title, text.subtitle, canPlayAdhan = file != null)
            val card = AlertOverlay(this@AlertService, top = CARD_TOP - CARD_MARGIN, end = CARD_END - CARD_MARGIN, onBack = ::finish)
            overlay = card
            card.show {
                // v2: the card always uses the dark glass colours (it sits over video, day or night),
                // with the gold prayer accent from the themes mock.
                CozyTheme(look = Look.NIGHT, accentIndex = settings.accent, animate = false) {
                    CompositionLocalProvider(LocalAccent provides CozyPalettes.Night.top) {
                    PrayerCard(
                        state = state,
                        onPlay = {
                            if (file != null && player == null) {
                                state.playing = true
                                player = AdhanPlayer(this@AlertService, file, onDone = ::finish).also { it.start() }
                            }
                        },
                        onDismiss = ::finish,
                    )
                    }
                }
            }
            Log.w(AlertScheduler.TAG, "Card shown: $prayer at $time, adhan=${file?.name}")
        }
        return START_NOT_STICKY
    }

    /**
     * The Adhan file in `/sdcard/CozyHome/` (copied there with `adb push`, replaceable without a rebuild;
     * reading it needs READ_EXTERNAL_STORAGE), or null to hide the button.
     */
    @Suppress("DEPRECATION")
    private fun adhanFile(prayer: Prayer): File? {
        val dir = File(android.os.Environment.getExternalStorageDirectory(), ADHAN_DIR)
        val fajr = File(dir, AdhanFiles.FAJR)
        val main = File(dir, AdhanFiles.MAIN)
        val name = AdhanFiles.pick(prayer, hasFajr = fajr.isFile, hasMain = main.isFile) ?: return null
        return File(dir, name)
    }

    private fun closeCard() {
        player?.stop()
        player = null
        overlay?.remove()
        overlay = null
    }

    /** Dismiss, Back, the 30 s timer or the Adhan ending: stop the sound, give the show back, close. */
    private fun finish() {
        closeCard()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        closeCard()
        scope.cancel()
        super.onDestroy()
    }

    private fun goForeground() {
        val manager = getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(CHANNEL) == null) {
            manager.createNotificationChannel(NotificationChannel(CHANNEL, "Prayer alert", NotificationManager.IMPORTANCE_LOW))
        }
        val notification = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle("Prayer time")
            .setOngoing(true)
            .build()
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
    }

    companion object {
        private const val CHANNEL = "prayer_alert"
        private const val NOTIFICATION_ID = 6
        private const val ADHAN_DIR = "CozyHome"

        fun start(context: Context, prayer: Prayer, time: Instant, test: Boolean) {
            val intent = Intent(context, AlertService::class.java)
                .putExtra(AlertScheduler.EXTRA_PRAYER, prayer.name)
                .putExtra(AlertScheduler.EXTRA_TIME, time.toEpochMilli())
                .putExtra(AlertScheduler.EXTRA_TEST, test)
            ContextCompat.startForegroundService(context, intent)
        }
    }
}
