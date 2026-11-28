package com.rabuaysheh.tvcozyui.photos

/** A pixel rectangle; plain ints so the crop math stays testable on the JVM. */
data class PxRect(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val width get() = right - left
    val height get() = bottom - top
}

/**
 * Crop math for the photo frame. Pure, unit-tested.
 * "Upright" means after EXIF rotation; "raw" is the file's pixels as stored.
 */
object CropMath {
    /** How far down a tall photo the crop sits: 0 = top, 0.5 = centre. A bit high keeps heads in. */
    const val VERTICAL_BIAS = 0.35f

    /** The largest crop of an upright [w]×[h] photo with the frame's aspect ratio. */
    fun crop(w: Int, h: Int, frameW: Int, frameH: Int): PxRect {
        val frame = frameW.toFloat() / frameH
        return if (w.toFloat() / h > frame) {
            val cw = (h * frame).toInt().coerceIn(1, w)
            val left = (w - cw) / 2
            PxRect(left, 0, left + cw, h)
        } else {
            val ch = (w / frame).toInt().coerceIn(1, h)
            val top = ((h - ch) * VERTICAL_BIAS).toInt()
            PxRect(0, top, w, top + ch)
        }
    }

    /** Map an upright [r] back to raw pixels of a [rawW]×[rawH] file shown rotated clockwise by [degrees]. */
    fun toRaw(r: PxRect, rawW: Int, rawH: Int, degrees: Int): PxRect = when (degrees) {
        90 -> PxRect(r.top, rawH - r.right, r.bottom, rawH - r.left)
        180 -> PxRect(rawW - r.right, rawH - r.bottom, rawW - r.left, rawH - r.top)
        270 -> PxRect(rawW - r.bottom, r.left, rawW - r.top, r.right)
        else -> r
    }

    /** Biggest power-of-two sample size that still leaves the crop at least the frame's size. */
    fun sampleSize(cropW: Int, cropH: Int, frameW: Int, frameH: Int): Int {
        var s = 1
        while (cropW / (s * 2) >= frameW && cropH / (s * 2) >= frameH) s *= 2
        return s
    }
}
