package com.rabuaysheh.tvcozyui.photos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class SlideshowTest {
    private val names = (1..20).map { "p$it.jpg" }
    private val day = LocalDate.of(2026, 11, 28)

    @Test fun sameOrderAllDayWhateverTheListingOrder() {
        assertEquals(Slideshow.order(names, day), Slideshow.order(names.reversed(), day))
        assertEquals(names.toSet(), Slideshow.order(names, day).toSet())
    }

    @Test fun newOrderTomorrow() {
        assertNotEquals(Slideshow.order(names, day), Slideshow.order(names, day.plusDays(1)))
    }

    @Test fun changesEveryFiveMinutes() {
        assertEquals(0, Slideshow.slot(LocalTime.of(0, 4)))
        assertEquals(1, Slideshow.slot(LocalTime.of(0, 5)))
        assertEquals(287, Slideshow.slot(LocalTime.of(23, 59)))
    }

    @Test fun intervalIsASetting() {
        assertEquals(60, Slideshow.slot(LocalTime.of(1, 0), 1))
        assertEquals(607, Slideshow.slot(LocalTime.of(10, 7), 1))
        assertEquals(20, Slideshow.slot(LocalTime.of(1, 0), 3))
        assertEquals(12, Slideshow.slot(LocalTime.of(1, 0), 5))
        assertEquals(6, Slideshow.slot(LocalTime.of(1, 0), 10))
        assertEquals(2, Slideshow.slot(LocalTime.of(1, 0), 30))
        // Anything else falls back to 5 minutes.
        assertEquals(12, Slideshow.slot(LocalTime.of(1, 0), 7))
    }

    @Test fun countdownToTheNextPhoto() {
        assertEquals(150, Slideshow.secondsLeft(LocalTime.of(10, 7, 30), 5))
        assertEquals(0.5f, Slideshow.fractionLeft(LocalTime.of(10, 7, 30), 5), 0.0001f)
        assertEquals(60, Slideshow.secondsLeft(LocalTime.of(10, 7, 0), 1))
        assertEquals(1f, Slideshow.fractionLeft(LocalTime.of(10, 7, 0), 1), 0.0001f)
        assertEquals(1, Slideshow.secondsLeft(LocalTime.of(23, 59, 59), 30))
        assertEquals(1800, Slideshow.secondsLeft(LocalTime.MIDNIGHT, 30))
        // Anything else falls back to 5 minutes, like slot().
        assertEquals(150, Slideshow.secondsLeft(LocalTime.of(10, 7, 30), 7))
    }

    @Test fun countdownLabel() {
        assertEquals("0:42", Slideshow.label(42))
        assertEquals("4:05", Slideshow.label(245))
        assertEquals("30:00", Slideshow.label(1800))
        assertEquals("0:00", Slideshow.label(-3))
    }

    @Test fun indexWrapsAndSkips() {
        assertEquals(0, Slideshow.index(0, 7, 0))
        assertEquals(2, Slideshow.index(5, 7, 0))
        assertEquals(3, Slideshow.index(5, 7, 1))
        assertEquals(0, Slideshow.index(1, 99, 3))
    }

    @Test fun dots() {
        assertEquals(0 to 0, Slideshow.dots(0, 0))
        assertEquals(3 to 2, Slideshow.dots(3, 2))
        assertEquals(5 to 0, Slideshow.dots(48, 0))
        assertEquals(5 to 2, Slideshow.dots(48, 24))
        assertEquals(5 to 4, Slideshow.dots(48, 47))
    }
}
