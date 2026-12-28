package com.rabuaysheh.tvcozyui.calendar

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * 0.10.0: soft-calendar's click, made in code like the HTML's Web Audio one (no sound files): a short
 * band of noise for the crisp part and a falling low tone for the soft "thock". Two clicks: [press]
 * for OK, a lighter [move] for the arrows. Played as a "sonification" sound, which doesn't take audio
 * focus, so it can't pause YouTube or Haydra playing behind. About 8 KB of memory in all.
 */
class ClickSound {
    private val pressTrack = track(pcm(down = true))
    private val moveTrack = track(pcm(down = false))

    fun press() = play(pressTrack)

    fun move() = play(moveTrack)

    fun release() {
        runCatching { pressTrack?.release() }
        runCatching { moveTrack?.release() }
    }

    private fun play(t: AudioTrack?) {
        if (t == null) return
        runCatching {
            t.stop()
            t.reloadStaticData()
            t.play()
        }
    }

    private companion object {
        const val RATE = 22_050

        /** 60 ms of 16-bit mono: the HTML's band-passed noise burst plus its pitch-dropping sine. */
        fun pcm(down: Boolean): ShortArray {
            val n = RATE * 60 / 1000
            val out = ShortArray(n)
            val rnd = Random(7)
            val f0 = if (down) 210.0 else 330.0
            val f1 = if (down) 95.0 else 190.0
            val noiseLevel = if (down) 0.28 else 0.12
            val toneLevel = if (down) 0.30 else 0.08
            var phase = 0.0
            // A cheap band-pass for the noise: the difference of two one-pole low-passes.
            var lowA = 0.0
            var lowB = 0.0
            val a = if (down) 0.45 else 0.6
            val b = if (down) 0.12 else 0.2
            for (i in 0 until n) {
                val t = i.toDouble() / RATE
                val white = rnd.nextDouble() * 2 - 1
                lowA += a * (white - lowA)
                lowB += b * (white - lowB)
                val noise = (lowA - lowB) * noiseLevel * exp(-t / 0.006)
                val f = f0 * Math.pow(f1 / f0, (t / 0.04).coerceAtMost(1.0))
                phase += 2 * PI * f / RATE
                val tone = sin(phase) * toneLevel * exp(-t / 0.012)
                out[i] = ((noise + tone).coerceIn(-1.0, 1.0) * Short.MAX_VALUE * 0.8).toInt().toShort()
            }
            return out
        }

        fun track(data: ShortArray): AudioTrack? = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(data.size * 2)
                .build()
                .also { it.write(data, 0, data.size) }
        }.getOrNull()
    }
}
