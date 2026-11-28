package com.rabuaysheh.tvcozyui.home

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class RowShrinkTest {
    // In hi-fi px (the factor doesn't care about units).
    @Test fun fourBigTilesFit() = assertEquals(1f, rowShrink(1728.dp, 4, 300.dp, 150.dp, 28.dp))

    @Test fun fiveBigTilesShrinkEvenlyToTheLine() {
        val f = rowShrink(1728.dp, 5, 300.dp, 150.dp, 28.dp)
        assertEquals(0.9624f, f, 0.0005f) // 289 px tiles, like the hi-fi
        assertEquals(1728f, 5 * 300 * f + 150 * f + 5 * 28, 0.01f)
    }

    @Test fun tooLongKeepsFullSizeAndScrolls() = assertEquals(1f, rowShrink(1728.dp, 8, 300.dp, 150.dp, 28.dp))
}