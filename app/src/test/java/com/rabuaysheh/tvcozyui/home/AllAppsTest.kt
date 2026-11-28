package com.rabuaysheh.tvcozyui.home

import com.rabuaysheh.tvcozyui.rows.CatalogEntry
import org.junit.Assert.assertEquals
import org.junit.Test

class AllAppsTest {
    private fun app(name: String) = CatalogEntry("app:$name", name, isInput = false)

    @Test fun lettersAreAToZElseHash() {
        assertEquals("Y", letterOf("YouTube"))
        assertEquals("S", letterOf("  shahid"))
        assertEquals("#", letterOf("إذاعة القرآن"))
        assertEquals("#", letterOf("9Now"))
        assertEquals("#", letterOf(""))
    }

    @Test fun orderIsAToZIgnoringCaseThenHash() {
        val ordered = allAppsOrder(listOf(app("YouTube"), app("إذاعة القرآن"), app("anghami"), app("Netflix"), app("9Now"), app("Apple TV")))
        assertEquals(listOf("anghami", "Apple TV", "Netflix", "YouTube", "9Now", "إذاعة القرآن"), ordered.map { it.name })
    }
}
