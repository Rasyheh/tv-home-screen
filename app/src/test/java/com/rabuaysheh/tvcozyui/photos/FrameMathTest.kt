package com.rabuaysheh.tvcozyui.photos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FrameMathTest {
    @Test fun twoCardsFillTheSafeWidth() {
        assertEquals(567, FrameMath.PRAYER_BOX_W)
        assertEquals(1728, FrameMath.PHOTO_CARD_W + FrameMath.GAP + FrameMath.PRAYER_BOX_W)
    }

    @Test fun photoSitsFivePxInsideTheCard() {
        assertEquals(330, FrameMath.PHOTO_H)
        assertEquals(FrameMath.FRAME_H, FrameMath.PHOTO_H + 2 * FrameMath.PHOTO_INSET)
        assertEquals(23, FrameMath.PHOTO_RADIUS)
    }

    @Test fun photosFitWholeAtFullHeightUpTo760Wide() {
        assertEquals(247 to 330, FrameMath.photoSize(3024, 4032)) // tall 3:4 phone shot
        assertEquals(440 to 330, FrameMath.photoSize(4032, 3024)) // 4:3 landscape
        assertEquals(586 to 330, FrameMath.photoSize(1920, 1080)) // 16:9
        assertEquals(760 to 214, FrameMath.photoSize(4000, 1128)) // panorama hits the cap: bars above and below
        assertEquals(247 to 330, FrameMath.photoSize(300, 400)) // small photos scale up
    }

    @Test fun captionFollowsThePhotoEdge() {
        assertEquals(265, FrameMath.captionLeft(220)) // the mock: 5 + 220 + 40
        assertEquals(631, FrameMath.captionLeft(586))
        assertEquals(805, FrameMath.captionLeft(760))
        assertEquals(805, FrameMath.captionLeft(900)) // never past the cap
    }

    @Test fun captionAlwaysKeepsRoom() {
        assertEquals(288, FrameMath.captionWidth(760))
        assertEquals(803, FrameMath.captionWidth(245))
        assertTrue(FrameMath.captionWidth(FrameMath.PHOTO_MAX_W) >= 280)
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
