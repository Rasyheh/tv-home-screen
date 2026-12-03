package com.rabuaysheh.tvcozyui.photos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class PhotoCaptionTest {
    @Test fun titleFromFileName() {
        assertEquals("Trip Awesome Jordan", PhotoCaption.title("trip-awesome-jordan.jpeg"))
        assertEquals("Eid At Grandma's", PhotoCaption.title("eid_at_grandma's.JPG"))
        assertEquals("Beach Day", PhotoCaption.title("  beach -- __ day .png"))
        assertEquals("Photo With Grandma", PhotoCaption.title("photo with grandma.webp"))
    }

    @Test fun keepsTheRestOfEachWordAsTyped() {
        assertEquals("Trip To USA", PhotoCaption.title("trip-to-USA.jpg"))
        assertEquals("McDonald's Run", PhotoCaption.title("McDonald's-run.jpg"))
    }

    @Test fun onlyTheLastDotIsTheExtension() {
        assertEquals("Riyadh Season 2025.2", PhotoCaption.title("riyadh-season-2025.2.jpg"))
    }

    @Test fun cameraNamesGetNoTitle() {
        listOf(
            "IMG_2034.jpg", "img2034.JPG", "DSC0012.jpg", "DSCN1234.jpg", "PXL_20250314_101112345.jpg",
            "MVIMG_20240101_120000.jpg", "IMG-20250314-WA0001.jpg", "WhatsApp Image 2025-03-14 at 10.22.11.jpeg",
            "Screenshot_20250314-102211.png", "Screenshot 2025-03-14.png", "20250314_102211.jpg",
            "2025-03-14 10.22.11.jpg", "0001.png", "PHOTO-2025-03-14.jpg",
        ).forEach { assertNull(it, PhotoCaption.title(it)) }
    }

    @Test fun arabicNamesStayAsTheyAre() {
        val t = PhotoCaption.title("عيد-الفطر.jpg")
        assertEquals("عيد الفطر", t)
        assertTrue(PhotoCaption.isArabic(t!!))
        assertFalse(PhotoCaption.isArabic("Trip Awesome Jordan"))
    }

    @Test fun exifDate() {
        val d = PhotoCaption.parseExifDate("2025:03:14 10:22:11")
        assertEquals(LocalDateTime.of(2025, 3, 14, 10, 22, 11), d)
        assertEquals("14 March 2025", PhotoCaption.date(d))
        assertNull(PhotoCaption.parseExifDate("0000:00:00 00:00:00"))
        assertNull(PhotoCaption.parseExifDate("garbage"))
        assertNull(PhotoCaption.parseExifDate(null))
        assertNull(PhotoCaption.date(null))
    }

    @Test fun onlyPicturesAndNoJunk() {
        assertTrue(PhotoScanner.isPhoto("a.JPG"))
        assertTrue(PhotoScanner.isPhoto("b.heic"))
        assertTrue(PhotoScanner.isPhoto("c.webp"))
        assertFalse(PhotoScanner.isPhoto("._a.jpg"))
        assertFalse(PhotoScanner.isPhoto(".DS_Store"))
        assertFalse(PhotoScanner.isPhoto("Thumbs.db"))
        assertFalse(PhotoScanner.isPhoto("clip.mp4"))
        assertFalse(PhotoScanner.isPhoto("jpg"))
    }

    @Test fun fileDateFallback() {
        val now = 1_795_000_000_000L // late 2026
        // 2025-03-12 10:00 Riyadh = 07:00 UTC
        assertEquals("12 March 2025", PhotoCaption.date(PhotoCaption.fileDate(1_741_762_800_000L, now)))
        assertEquals(null, PhotoCaption.fileDate(0L, now)) // unknown
        assertEquals(null, PhotoCaption.fileDate(315_532_800_000L, now)) // 1980: a drive with a reset clock
        assertEquals(null, PhotoCaption.fileDate(now + 3 * 86_400_000L, now)) // in the future
    }

    @Test fun labelShowsTheTitleElseFamilyMoments() {
        assertEquals("Trip Awesome Jordan", PhotoCaption.labelTitle("trip-awesome-jordan.jpeg"))
        assertEquals("عيد الفطر", PhotoCaption.labelTitle("عيد_الفطر.jpg"))
        assertEquals("Family moments", PhotoCaption.labelTitle("IMG_20250314_102211.jpg"))
        assertEquals("Family moments", PhotoCaption.labelTitle("DSC0042.JPG"))
        assertEquals("Family moments", PhotoCaption.labelTitle("20250314.jpg"))
    }
}
