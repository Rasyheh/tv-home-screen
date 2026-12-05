package com.rabuaysheh.tvcozyui.photos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoModeTest {
    @Test fun choicesAndDefault() {
        assertEquals(listOf(0, 1, 2, 5, 10, 30), PhotoMode.AFTER_CHOICES)
        assertEquals(5, PhotoMode.DEFAULT_AFTER)
        assertEquals("Off / 1 / 2 / 5 / 10 / 30", PhotoMode.CHOICES_TEXT)
    }

    @Test fun unknownStoredValuesFallBackToFiveMinutes() {
        assertEquals(5, PhotoMode.sanitize(null))
        assertEquals(5, PhotoMode.sanitize(7))
        assertEquals(0, PhotoMode.sanitize(0))
        assertEquals(30, PhotoMode.sanitize(30))
    }

    @Test fun leftRightWrapsThroughTheChoices() {
        assertEquals(10, PhotoMode.step(5, 1))
        assertEquals(2, PhotoMode.step(5, -1))
        assertEquals(0, PhotoMode.step(30, 1))
        assertEquals(30, PhotoMode.step(0, -1))
    }

    @Test fun labels() {
        assertEquals("Off", PhotoMode.label(0))
        assertEquals("5 min", PhotoMode.label(5))
    }

    @Test fun offNeverStarts() {
        assertNull(PhotoMode.idleMillis(0))
        assertFalse(PhotoMode.shouldStart(0, Long.MAX_VALUE, hasPhoto = true, homeIdle = true))
    }

    @Test fun startsOnlyAfterTheWaitWithAPhotoAndNothingOpen() {
        val five = 5 * 60_000L
        assertFalse(PhotoMode.shouldStart(5, five - 1, hasPhoto = true, homeIdle = true))
        assertTrue(PhotoMode.shouldStart(5, five, hasPhoto = true, homeIdle = true))
        assertFalse(PhotoMode.shouldStart(5, five, hasPhoto = false, homeIdle = true)) // no USB photos
        assertFalse(PhotoMode.shouldStart(5, five, hasPhoto = true, homeIdle = false)) // Settings open
        assertTrue(PhotoMode.shouldStart(1, 60_000L, hasPhoto = true, homeIdle = true))
    }

    // 0.9.2 "Photo mode for" and keeping the screen awake.

    @Test fun photoModeForChoicesAndDefault() {
        assertEquals(listOf(60, 120, 240, 0), PhotoMode.FOR_CHOICES)
        assertEquals(60, PhotoMode.DEFAULT_FOR)
        assertEquals("1 h / 2 h / 4 h / Always", PhotoMode.FOR_CHOICES_TEXT)
        assertEquals(60, PhotoMode.sanitizeFor(null))
        assertEquals(60, PhotoMode.sanitizeFor(90))
        assertEquals(0, PhotoMode.sanitizeFor(0))
        assertEquals(120, PhotoMode.stepFor(60, 1))
        assertEquals(0, PhotoMode.stepFor(60, -1))
        assertEquals(60, PhotoMode.stepFor(0, 1))
    }

    @Test fun keepsAwakeThroughTheWaitAndOneHourOfPhotoMode() {
        val min = 60_000L
        // Photo mode after 5 min, for 1 h: awake until 65 min with no key press.
        assertTrue(PhotoMode.keepAwake(5, 60, 0))
        assertTrue(PhotoMode.keepAwake(5, 60, 64 * min))
        assertFalse(PhotoMode.keepAwake(5, 60, 65 * min))
        // Always: never lets go.
        assertTrue(PhotoMode.keepAwake(5, 0, 600 * min))
    }

    @Test fun photoModeOffLeavesTheScreenSaverAlone() {
        assertFalse(PhotoMode.keepAwake(0, 60, 0))
    }
}

