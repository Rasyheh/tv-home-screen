package com.rabuaysheh.tvcozyui.photos

/**
 * Full-screen photo maths (photo mode). Pure, unit-tested.
 * - 0.9.2 (Rasheed's test): every photo is shown **whole**, never cropped. A photo that isn't the
 *   screen's 16:9 shape (4:3, 3:2, square, panorama, portrait) sits centred, as big as fits, over a
 *   blurred, darker copy of itself that fills the rest of the screen.
 * - [cover] is still used, but only to make the small blurred copies (the fill and the home glass).
 */
object ScreenMath {
    const val SCREEN_W = 1920
    const val SCREEN_H = 1080

    /** The tiny pre-blurred copy behind the glass cards (V2-3): 1/8 of the screen, ~130 KB. */
    const val GLASS_W = 240
    const val GLASS_H = 135

    /** The fill around a photo that isn't 16:9 is blurred at 1/16 of the screen, then stretched back up. */
    const val FILL_W = 120
    const val FILL_H = 68

    /** How much of the blurred fill's brightness is kept (it sits behind the real photo). */
    const val FILL_BRIGHTNESS = 0.55f

    /** A crop rectangle inside the upright photo, in its pixels. */
    data class Crop(val left: Int, val top: Int, val width: Int, val height: Int)

    /** Shapes within 1% of the screen's count as 16:9: shown edge to edge, no fill needed. */
    private const val SAME_SHAPE_TOLERANCE = 0.01

    /** A place on the screen, in screen px. */
    data class Slot(val left: Int, val top: Int, val width: Int, val height: Int)

    /** True when the photo isn't (close to) the screen's shape, so the blurred fill shows around it. */
    fun needsFill(w: Int, h: Int, screenW: Int = SCREEN_W, screenH: Int = SCREEN_H): Boolean {
        require(w > 0 && h > 0)
        val photo = w.toDouble() / h
        val screen = screenW.toDouble() / screenH
        return kotlin.math.abs(photo / screen - 1.0) > SAME_SHAPE_TOLERANCE
    }

    /**
     * Where the whole photo sits: as big as fits, centred both ways. A 16:9 photo fills the screen;
     * 4:3 gets fill at the sides; a panorama gets fill above and below.
     */
    fun fitSlot(w: Int, h: Int, screenW: Int = SCREEN_W, screenH: Int = SCREEN_H): Slot {
        if (!needsFill(w, h, screenW, screenH)) return Slot(0, 0, screenW, screenH)
        val (fw, fh) = FrameMath.fit(w, h, screenW, screenH)
        return Slot((screenW - fw) / 2, (screenH - fh) / 2, fw, fh)
    }

    /**
     * The part of a [w]×[h] upright photo that covers a [screenW]×[screenH] screen: the screen's
     * shape, as big as fits. Extra height: ⅓ cut at the top, ⅔ at the bottom. Extra width: centred.
     */
    fun cover(w: Int, h: Int, screenW: Int = SCREEN_W, screenH: Int = SCREEN_H): Crop {
        require(w > 0 && h > 0)
        return if (w.toLong() * screenH > h.toLong() * screenW) {
            // Wider than the screen: full height, trim the sides evenly.
            val cw = (h.toLong() * screenW / screenH).toInt().coerceIn(1, w)
            Crop((w - cw) / 2, 0, cw, h)
        } else {
            // Taller than the screen (or exact): full width, trim top ⅓ / bottom ⅔ of the extra.
            val ch = (w.toLong() * screenH / screenW).toInt().coerceIn(1, h)
            Crop(0, (h - ch) / 3, w, ch)
        }
    }

    /**
     * Power-of-two sample size for decoding: the biggest that still leaves the part we show at least
     * as big as it will be drawn (so nothing is upscaled from a smaller decode than needed).
     */
    fun sampleSize(w: Int, h: Int, screenW: Int = SCREEN_W, screenH: Int = SCREEN_H): Int {
        val slot = fitSlot(w, h, screenW, screenH)
        return FrameMath.sampleSize(w, h, slot.width, slot.height)
    }
}

/**
 * A plain box blur on ARGB pixels (three passes look close to a Gaussian). Runs on tiny bitmaps only
 * (240×135, 120×68), so it costs a few ms once per photo. No RenderScript, no library. Pure, unit-tested.
 */
object BoxBlur {
    fun blur(pixels: IntArray, w: Int, h: Int, radius: Int, passes: Int = 3) {
        require(pixels.size == w * h)
        if (radius <= 0 || w == 0 || h == 0) return
        val tmp = IntArray(pixels.size)
        repeat(passes) {
            pass(pixels, tmp, w, h, radius, horizontal = true)
            pass(tmp, pixels, w, h, radius, horizontal = false)
        }
    }

    /** Multiplies each colour channel by [factor] (0..1), keeping alpha. */
    fun darken(pixels: IntArray, factor: Float) {
        for (i in pixels.indices) {
            val c = pixels[i]
            val r = ((c shr 16 and 0xFF) * factor).toInt()
            val g = ((c shr 8 and 0xFF) * factor).toInt()
            val b = ((c and 0xFF) * factor).toInt()
            pixels[i] = (c and 0xFF000000.toInt()) or (r shl 16) or (g shl 8) or b
        }
    }

    // One sliding-window pass; edges repeat the border pixel.
    private fun pass(src: IntArray, dst: IntArray, w: Int, h: Int, r: Int, horizontal: Boolean) {
        val lines = if (horizontal) h else w
        val len = if (horizontal) w else h
        val div = 2 * r + 1
        for (line in 0 until lines) {
            fun at(i: Int): Int {
                val k = i.coerceIn(0, len - 1)
                return src[if (horizontal) line * w + k else k * w + line]
            }
            var a = 0; var rr = 0; var g = 0; var b = 0
            for (i in -r..r) {
                val c = at(i)
                a += c ushr 24; rr += c shr 16 and 0xFF; g += c shr 8 and 0xFF; b += c and 0xFF
            }
            for (i in 0 until len) {
                dst[if (horizontal) line * w + i else i * w + line] =
                    ((a / div) shl 24) or ((rr / div) shl 16) or ((g / div) shl 8) or (b / div)
                val out = at(i - r)
                val inn = at(i + r + 1)
                a += (inn ushr 24) - (out ushr 24)
                rr += (inn shr 16 and 0xFF) - (out shr 16 and 0xFF)
                g += (inn shr 8 and 0xFF) - (out shr 8 and 0xFF)
                b += (inn and 0xFF) - (out and 0xFF)
            }
        }
    }
}
