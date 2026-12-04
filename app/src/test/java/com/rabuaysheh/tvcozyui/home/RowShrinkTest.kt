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
/** 0.9.0 Known issue 1: rows scroll in whole tile steps, so no tile is left half past the safe line. */
class RowScrollTest {
    // Kids corner in hi-fi px: pills 310 + gap 28, bleed 40 (the safe line is at x = 40 in the row),
    // lead = 40 + growth room 39, trail 24 + 39, row viewport 900.
    private val pitch = 338f
    private val origin = 40f
    private val lead = 79f
    private val trail = 63f
    private val container = 900f
    private fun scroll(offset: Float, size: Float = 310f) = alignedScroll(offset, size, container, lead, trail, origin, pitch)

    @Test fun inViewOnTheGridDoesNotMove() {
        assertEquals(0f, scroll(origin + pitch))
    }

    @Test fun firstTileOfAnUnscrolledRowAsksToGoBackAStepAndTheRowClampsIt() {
        // Slot 0 is inside the growth room, so it asks for slot 1 (-338); the list can't scroll below 0.
        assertEquals(-pitch, scroll(origin))
    }

    @Test fun goingRightLandsOnTheFurthestSlotThatFits() {
        // A tile starting at 718 (past the end): the furthest slot that fits is 40 + 338 = 378.
        val d = scroll(718f)
        assertEquals(340f, d)
        val after = 718f - d
        assertEquals(0f, (after - origin) % pitch)
    }

    @Test fun goingLeftLandsOneStepIn() {
        // A tile half past the line (start at -100): it lands on slot 1, a whole tile shown before it.
        assertEquals(-100f - (origin + pitch), scroll(-100f))
    }

    @Test fun sameAnswerAllThroughTheAnimation() {
        // Part way there, it still heads for the same slot (no early stop off the grid).
        assertEquals(718f - 378f - 200f, scroll(718f - 200f))
        assertEquals(-100f + 150f - (origin + pitch), scroll(-100f + 150f))
    }

    @Test fun offGridInViewSnapsToTheNearestSlot() {
        assertEquals(20f, scroll(origin + pitch + 20f))
    }

    @Test fun noSlotFitsFallsBackToPlain() {
        // A viewport too small for any slot past the growth room.
        assertEquals(-79f, alignedScroll(0f, 310f, 400f, 79f, 63f, 40f, 338f))
    }

    @Test fun endPadMakesTheLastScrollAWholeStep() {
        assertEquals(0f, alignEndPad(800f, 900f, pitch)) // doesn't scroll
        assertEquals(238f, alignEndPad(1000f, 900f, pitch)) // 100 over → pad to 338
        assertEquals(0f, alignEndPad(900f + 2 * pitch, 900f, pitch)) // already whole steps
    }
}
