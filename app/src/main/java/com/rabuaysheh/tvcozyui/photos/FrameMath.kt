package com.rabuaysheh.tvcozyui.photos

/**
 * Where the photo goes in the 1728×340 family frame, and how big it's decoded. Pure, unit-tested.
 * All layout numbers are hi-fi px, measured from the frame's left edge.
 */
object FrameMath {
    const val FRAME_W = 1728
    const val FRAME_H = 340

    /** The caption starts 44 px in and may use up to 576 px (longer titles end in "…"). */
    const val CAPTION_LEFT = 44
    const val CAPTION_MAX_W = 576

    /** Five dots at most: 28 + 4×10 wide, 10 px gaps, 40 px from the right. */
    const val DOTS_RIGHT = 40
    const val DOTS_MAX_W = 28 + 4 * 10 + 4 * 10

    /** The photo box: 16:9 at full frame height, centred between the caption and the dots. */
    const val BOX_H = FRAME_H
    const val BOX_W = 604 // 340 × 16/9, rounded
    const val BOX_RADIUS = 20

    val BOX_LEFT: Int get() {
        val captionEnd = CAPTION_LEFT + CAPTION_MAX_W
        val dotsStart = FRAME_W - DOTS_RIGHT - DOTS_MAX_W
        return (captionEnd + dotsStart) / 2 - BOX_W / 2
    }

    /** The size an upright [w]×[h] photo takes inside a [boxW]×[boxH] box, whole and never cropped. */
    fun fit(w: Int, h: Int, boxW: Int, boxH: Int): Pair<Int, Int> {
        // Integer math, so a 3:4 photo is exactly 255 px wide and not 254.99.
        return if (w.toLong() * boxH > h.toLong() * boxW) {
            boxW to (h.toLong() * boxW / w).toInt().coerceIn(1, boxH)
        } else {
            (w.toLong() * boxH / h).toInt().coerceIn(1, boxW) to boxH
        }
    }

    /** Biggest power-of-two sample size that still leaves the photo at least [outW]×[outH]. */
    fun sampleSize(w: Int, h: Int, outW: Int, outH: Int): Int {
        var s = 1
        while (w / (s * 2) >= outW && h / (s * 2) >= outH) s *= 2
        return s
    }
}
