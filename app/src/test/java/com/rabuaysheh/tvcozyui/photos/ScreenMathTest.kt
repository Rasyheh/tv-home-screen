package com.rabuaysheh.tvcozyui.photos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenMathTest {
    @Test fun exact16by9IsNotCut() {
        assertEquals(ScreenMath.Crop(0, 0, 3840, 2160), ScreenMath.cover(3840, 2160))
    }

    @Test fun fourByThreeLosesAThirdAtTheTopAndTwoThirdsAtTheBottom() {
        // 4000×3000 → 4000×2250 shown; 750 px extra: 250 off the top, 500 off the bottom.
        val c = ScreenMath.cover(4000, 3000)
        assertEquals(ScreenMath.Crop(0, 250, 4000, 2250), c)
        assertEquals(500, 3000 - c.top - c.height)
    }

    @Test fun panoramaIsTrimmedEvenlyAtTheSides() {
        // 4000×1000 is wider than 16:9: keep full height, 1777 wide, centred.
        val c = ScreenMath.cover(4000, 1000)
        assertEquals(1000, c.height)
        assertEquals(1777, c.width)
        assertEquals((4000 - 1777) / 2, c.left)
    }

    // 0.9.2: photo mode never crops. Rasheed's test photos (4:3, 3:2, 16:9, 21:9, 1:1, 3:4).

    @Test fun sixteenByNineFillsTheScreenWithNoFill() {
        assertFalse(ScreenMath.needsFill(3840, 2160))
        assertFalse(ScreenMath.needsFill(1920, 1080))
        assertEquals(ScreenMath.Slot(0, 0, 1920, 1080), ScreenMath.fitSlot(3840, 2160))
    }

    @Test fun almostSixteenByNineCountsAsSixteenByNine() {
        // 1920×1088 (some phones' video stills) is 0.7% off: no thin blurred bars.
        assertFalse(ScreenMath.needsFill(1920, 1088))
    }

    @Test fun fourByThreeIsWholeWithFillAtTheSides() {
        assertTrue(ScreenMath.needsFill(4000, 3000))
        // 1080 high → 1440 wide, centred: (1920 − 1440) / 2 = 240.
        assertEquals(ScreenMath.Slot(240, 0, 1440, 1080), ScreenMath.fitSlot(4000, 3000))
    }

    @Test fun threeByTwoIsWhole() {
        assertTrue(ScreenMath.needsFill(1800, 1200))
        assertEquals(ScreenMath.Slot(150, 0, 1620, 1080), ScreenMath.fitSlot(1800, 1200))
    }

    @Test fun squareIsWhole() {
        assertTrue(ScreenMath.needsFill(3000, 3000))
        assertEquals(ScreenMath.Slot(420, 0, 1080, 1080), ScreenMath.fitSlot(3000, 3000))
    }

    @Test fun panoramaIsWholeWithFillAboveAndBelow() {
        assertTrue(ScreenMath.needsFill(4000, 1000))
        // Full width, 480 high, centred: (1080 − 480) / 2 = 300.
        assertEquals(ScreenMath.Slot(0, 300, 1920, 480), ScreenMath.fitSlot(4000, 1000))
    }

    @Test fun portraitSitsWholeInTheMiddle() {
        assertTrue(ScreenMath.needsFill(3000, 4000))
        // 3:4 at 1080 high = 810 wide, centred: (1920 − 810) / 2 = 555.
        assertEquals(ScreenMath.Slot(555, 0, 810, 1080), ScreenMath.fitSlot(3000, 4000))
        // 9:16 phone photo: 607 wide.
        assertEquals(ScreenMath.Slot(656, 0, 607, 1080), ScreenMath.fitSlot(1080, 1920))
    }

    @Test fun sampleSizeKeepsAtLeastScreenSize() {
        // 12 MP 4:3: shown 1440×1080 → /2 = 2000×1500 still ≥, /4 = 1000×750 too small.
        assertEquals(2, ScreenMath.sampleSize(4000, 3000))
        // 12 MP portrait: shown 810×1080 → /2 = 1500×2000 still ≥, /4 = 750×1000 too small.
        assertEquals(2, ScreenMath.sampleSize(3000, 4000))
        // 16:9 4K: /2 = 1920×1080 exactly.
        assertEquals(2, ScreenMath.sampleSize(3840, 2160))
        // Already small: no sampling.
        assertEquals(1, ScreenMath.sampleSize(1600, 1200))
    }
}

class BoxBlurTest {
    private fun gray(v: Int) = (0xFF shl 24) or (v shl 16) or (v shl 8) or v

    @Test fun flatImageStaysFlat() {
        val px = IntArray(10 * 6) { gray(120) }
        BoxBlur.blur(px, 10, 6, radius = 3)
        assertTrue(px.all { it == gray(120) })
    }

    @Test fun aSharpEdgeIsSoftened() {
        // Left half black, right half white.
        val w = 20
        val h = 4
        val px = IntArray(w * h) { i -> if (i % w < w / 2) gray(0) else gray(255) }
        BoxBlur.blur(px, w, h, radius = 2, passes = 1)
        val mid = px[w / 2] and 0xFF
        assertTrue("edge pixel should be grey, was $mid", mid in 60..200)
        assertEquals(0, px[0] and 0xFF)
        assertEquals(255, px[w - 1] and 0xFF)
        // Alpha untouched.
        assertTrue(px.all { it ushr 24 == 0xFF })
    }

    @Test fun darkenKeepsAlpha() {
        val px = intArrayOf(gray(200))
        BoxBlur.darken(px, 0.5f)
        assertEquals(gray(100), px[0])
    }
}
