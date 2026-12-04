package com.rabuaysheh.tvcozyui.photos

/**
 * 0.9.0 family frame (0.7 layout, mock Option B): two cards, 1133 (photo) + 28 gap + 567 (prayer box)
 * = the 1728 px safe width, 340 tall. The photo sits 5 px inside the photo card (top, left, bottom),
 * whole and never cropped, at most 760 px wide; the caption starts 40 px after the photo's right edge.
 * Pure, unit-tested. All numbers are hi-fi px.
 */
object FrameMath {
    const val FRAME_W = 1728
    const val FRAME_H = 340
    const val GAP = 28
    const val PHOTO_CARD_W = 1133
    const val PRAYER_BOX_W = FRAME_W - GAP - PHOTO_CARD_W // 567
    const val RADIUS = 28

    /** 0.9.0: the photo sits this far inside the card, with corners that follow the card's. */
    const val PHOTO_INSET = 5
    const val PHOTO_RADIUS = RADIUS - PHOTO_INSET

    /** The photo slot: card height less the insets, at most 760 wide, so the caption keeps ~290 px. */
    const val PHOTO_MAX_W = 760
    const val PHOTO_H = FRAME_H - 2 * PHOTO_INSET // 330

    /** With no photos: a 4:3 empty slot holds the hint. */
    const val EMPTY_W = 453

    const val CAPTION_GAP = 40
    const val CAPTION_RIGHT = 40
    const val CAPTION_BOTTOM = 36

    /** Page dots sit in the top-right corner, so a long title never runs into them. */
    const val DOTS_RIGHT = 36
    const val DOTS_TOP = 30

    /** The photo's size in the slot: fits in 760×330 whole; full height unless it's wider than 760:330. */
    fun photoSize(w: Int, h: Int): Pair<Int, Int> = fit(w, h, PHOTO_MAX_W, PHOTO_H)

    /** Where the caption starts for a photo (or empty slot) [slotW] wide. */
    fun captionLeft(slotW: Int): Int = PHOTO_INSET + slotW.coerceIn(0, PHOTO_MAX_W) + CAPTION_GAP

    /** How wide the caption may be after a [slotW] photo. */
    fun captionWidth(slotW: Int): Int = PHOTO_CARD_W - captionLeft(slotW) - CAPTION_RIGHT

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
