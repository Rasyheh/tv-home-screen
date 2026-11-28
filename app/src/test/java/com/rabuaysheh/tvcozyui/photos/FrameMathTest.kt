package com.rabuaysheh.tvcozyui.photos

import org.junit.Assert.assertEquals
import org.junit.Test

class FrameMathTest {
    @Test fun boxIsCentredBetweenCaptionAndDots() {
        val captionEnd = FrameMath.CAPTION_LEFT + FrameMath.CAPTION_MAX_W
        val dotsStart = FrameMath.FRAME_W - FrameMath.DOTS_RIGHT - FrameMath.DOTS_MAX_W
        val left = FrameMath.BOX_LEFT
        val right = left + FrameMath.BOX_W
        assertEquals(left - captionEnd, dotsStart - right)
        assertEquals(798, left)
        assertEquals(1402, right)
    }

    @Test fun fitKeepsTheWholePhoto() {
        assertEquals(255 to 340, FrameMath.fit(3024, 4032, 604, 340)) // portrait phone shot
        assertEquals(453 to 340, FrameMath.fit(4032, 3024, 604, 340)) // 4:3 landscape
        assertEquals(604 to 278, FrameMath.fit(1600, 738, 604, 340)) // wider than 16:9
        assertEquals(604 to 339, FrameMath.fit(1920, 1080, 604, 340)) // 16:9 fills it
        assertEquals(255 to 340, FrameMath.fit(300, 400, 604, 340)) // small photos scale up
    }

    @Test fun sampleSizeNeverGoesBelowTheTarget() {
        assertEquals(8, FrameMath.sampleSize(3024, 4032, 255, 340))
        assertEquals(2, FrameMath.sampleSize(1600, 738, 604, 278))
        assertEquals(1, FrameMath.sampleSize(700, 400, 604, 340))
    }
}
