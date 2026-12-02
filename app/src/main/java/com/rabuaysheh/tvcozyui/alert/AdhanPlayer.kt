package com.rabuaysheh.tvcozyui.alert

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.KeyEvent
import java.io.File

/**
 * Plays the Adhan over whatever is on, then gives the show back (HANDOFF §5):
 * 1. Transient audio focus, which pauses most players.
 * 2. If something is *still* playing shortly after, send the Pause key as a backup, and remember that.
 * 3. Play the file in full; [stop] (Dismiss) ends it early.
 * 4. Release audio focus (players resume by themselves) and send Play **only if we sent Pause**,
 *    so a show that was already paused stays paused.
 * [onStarted] gets the file's length in ms once the sound actually starts (for the card's countdown).
 * [onDone] runs once, on the main thread, when the Adhan ends by itself or fails.
 */
class AdhanPlayer(
    context: Context,
    private val file: File,
    private val onStarted: (lengthMs: Long) -> Unit,
    private val onDone: () -> Unit,
) {
    private val audio = context.getSystemService(AudioManager::class.java)
    private val main = Handler(Looper.getMainLooper())
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
        .setAudioAttributes(attributes)
        .setOnAudioFocusChangeListener({ change ->
            // Someone else took the sound for good (e.g. a new show started): stop quietly.
            if (change == AudioManager.AUDIOFOCUS_LOSS) finishOnce()
        }, main)
        .build()

    private var player: MediaPlayer? = null
    private var sentPause = false
    private var stopped = false
    private var doneCalled = false
    private val playLater = Runnable { play() }

    fun start() {
        val granted = audio.requestAudioFocus(focus)
        Log.w(AlertScheduler.TAG, "Adhan: focus=$granted musicActive=${audio.isMusicActive}")
        main.postDelayed(playLater, PAUSE_CHECK_MS)
    }

    private fun play() {
        if (stopped) return
        if (!audio.isMusicActive) {
            startPlayer()
            return
        }
        // Something ignored audio focus: try the Pause key, and count it as ours only if the sound
        // actually stopped. (An app with a silent background track, like the IPTV app here, keeps
        // "music active" whatever we do; then we must never send Play afterwards.)
        sendKey(KeyEvent.KEYCODE_MEDIA_PAUSE)
        main.postDelayed({
            if (stopped) return@postDelayed
            sentPause = !audio.isMusicActive
            Log.w(AlertScheduler.TAG, "Adhan: sent Pause; it worked=$sentPause")
            startPlayer()
        }, PAUSE_CHECK_MS)
    }

    private fun startPlayer() {
        if (stopped) return
        player = runCatching {
            MediaPlayer().apply {
                setAudioAttributes(attributes)
                setDataSource(file.path)
                setOnCompletionListener { finishOnce() }
                setOnErrorListener { _, what, extra ->
                    Log.w(AlertScheduler.TAG, "Adhan: player error $what/$extra")
                    finishOnce()
                    true
                }
                prepare() // a small local file
                start()
            }
        }.onFailure { Log.w(AlertScheduler.TAG, "Adhan: can't play ${file.name}", it) }.getOrNull()
        val started = player
        if (started == null) finishOnce() else onStarted(started.duration.toLong().coerceAtLeast(0))
    }

    /** Stops the Adhan (Dismiss, or the card closing) and gives the show back. Safe to call twice. */
    fun stop() {
        if (stopped) return
        stopped = true
        main.removeCallbacks(playLater)
        player?.runCatching { stop(); release() }
        player = null
        audio.abandonAudioFocusRequest(focus)
        if (sentPause) {
            // Give the player a moment to take focus back before nudging it.
            main.postDelayed({ sendKey(KeyEvent.KEYCODE_MEDIA_PLAY) }, RESUME_DELAY_MS)
            Log.w(AlertScheduler.TAG, "Adhan: sending Play to resume the show")
        }
    }

    private fun finishOnce() {
        if (doneCalled) return
        doneCalled = true
        stop()
        onDone()
    }

    private fun sendKey(code: Int) {
        val t = SystemClock.uptimeMillis()
        audio.dispatchMediaKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_DOWN, code, 0))
        audio.dispatchMediaKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_UP, code, 0))
    }

    private companion object {
        const val PAUSE_CHECK_MS = 600L
        const val RESUME_DELAY_MS = 500L
    }
}
