package com.rabuaysheh.tvcozyui.photos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FrameMathTest {
    @Test fun twoCardsFillTheSafeWidth() {
        assertEquals(567, FrameMath.HOUSE_CARD_W)
        assertEquals(1728, FrameMath.PHOTO_CARD_W + FrameMath.GAP + FrameMath.HOUSE_CARD_W)
    }

    @Test fun photosFitWholeAtFullHeightUpTo760Wide() {
        assertEquals(255 to 340, FrameMath.photoSize(3024, 4032)) // tall 3:4 phone shot
        assertEquals(453 to 340, FrameMath.photoSize(4032, 3024)) // 4:3 landscape
        assertEquals(604 to 340, FrameMath.photoSize(1920, 1080)) // 16:9
        assertEquals(760 to 214, FrameMath.photoSize(4000, 1128)) // panorama hits the cap: bars above and below
        assertEquals(255 to 340, FrameMath.photoSize(300, 400)) // small photos scale up
    }

    @Test fun captionFollowsThePhotoEdge() {
        assertEquals(295, FrameMath.captionLeft(255))
        assertEquals(644, FrameMath.captionLeft(604))
        assertEquals(800, FrameMath.captionLeft(760))
        assertEquals(800, FrameMath.captionLeft(900)) // never past the cap
    }

    @Test fun captionAlwaysKeepsRoom() {
        assertEquals(293, FrameMath.captionWidth(760))
        assertEquals(798, FrameMath.captionWidth(255))
        assertTrue(FrameMath.captionWidth(FrameMath.PHOTO_MAX_W) >= 290)
    }

    @Test fun fitKeepsTheWholePhoto() {
        assertEquals(255 to 340, FrameMath.fit(3024, 4032, 604, 340))
        assertEquals(604 to 278, FrameMath.fit(1600, 738, 604, 340))
        assertEquals(604 to 339, FrameMath.fit(1920, 1080, 604, 340))
    }

    @Test fun sampleSizeNeverGoesBelowTheTarget() {
        assertEquals(8, FrameMath.sampleSize(3024, 4032, 255, 340))
        assertEquals(4, FrameMath.sampleSize(4000, 1128, 760, 214))
        assertEquals(1, FrameMath.sampleSize(700, 400, 604, 340))
    }
}
