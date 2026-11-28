package com.rabuaysheh.tvcozyui.photos

import org.junit.Assert.assertEquals
import org.junit.Test

class CropMathTest {
    // The frame on the TV: 1728×340 real pixels (1920 minus the two 96 px safe lines).
    private val fw = 1728
    private val fh = 340

    @Test fun landscapeCropsHeightWithUpwardBias() {
        val c = CropMath.crop(4000, 3000, fw, fh)
        assertEquals(4000, c.width)
        assertEquals(787, c.height)
        assertEquals(((3000 - 787) * 0.35f).toInt(), c.top)
    }

    @Test fun ultraWideCropsWidthCentred() {
        val c = CropMath.crop(8000, 1000, fw, fh)
        assertEquals(1000, c.height)
        assertEquals(5082, c.width)
        assertEquals((8000 - 5082) / 2, c.left)
    }

    @Test fun rotationMapsBackToRawPixels() {
        // Raw 4000×3000 stored sideways, shown upright as 3000×4000.
        val up = PxRect(0, 100, 3000, 690)
        assertEquals(PxRect(100, 0, 690, 3000), CropMath.toRaw(up, 4000, 3000, 90))
        assertEquals(PxRect(3310, 0, 3900, 3000), CropMath.toRaw(up, 4000, 3000, 270))
        val flat = PxRect(0, 100, 4000, 887)
        assertEquals(PxRect(0, 2113, 4000, 2900), CropMath.toRaw(flat, 4000, 3000, 180))
        assertEquals(flat, CropMath.toRaw(flat, 4000, 3000, 0))
    }

    @Test fun sampleSizeNeverGoesBelowTheFrame() {
        assertEquals(2, CropMath.sampleSize(4000, 787, fw, fh))
        assertEquals(1, CropMath.sampleSize(1800, 360, fw, fh))
        assertEquals(4, CropMath.sampleSize(8000, 1574, fw, fh))
    }
}
