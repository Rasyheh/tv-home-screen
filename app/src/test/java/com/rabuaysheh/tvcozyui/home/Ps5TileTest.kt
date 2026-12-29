package com.rabuaysheh.tvcozyui.home

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Ps5TileTest {
    @Test fun ps5NamesGetTheBanner() {
        listOf("PS5", "ps5", "PS 5", "PlayStation", "PlayStation 5", "PlayStation5", "My PS5").forEach {
            assertTrue(it, isPs5(it))
        }
    }

    @Test fun otherInputsKeepTheirTile() {
        listOf("HDMI 2", "Xbox", "Switch", "PS4", "Live TV", "PS55", "Apps5").forEach {
            assertFalse(it, isPs5(it))
        }
    }
}

class Ps5WordmarkPathTest {
    /** Every arc in the PS5 path has its two flags as separate, space-split numbers (packed flags drew a wedge on the TV). */
    @org.junit.Test fun arcFlagsAreSpaced() {
        val path = com.rabuaysheh.tvcozyui.ui.theme.CozyIcons.PS5_WORDMARK_PATH
        val arcs = Regex("""[aA]([^a-zA-Z]*)""").findAll(path).map { it.groupValues[1].trim() }.toList()
        org.junit.Assert.assertTrue(arcs.isNotEmpty())
        arcs.forEach { args ->
            val parts = args.split(' ')
            org.junit.Assert.assertEquals(args, 0, parts.size % 7)
            parts.chunked(7).forEach { arc ->
                org.junit.Assert.assertTrue(args, arc[3] in setOf("0", "1") && arc[4] in setOf("0", "1"))
            }
        }
    }

    /** Only absolute M in the PS5 path: Android draws a relative m after z from the wrong point (the TV wedge). */
    @org.junit.Test fun subpathsStartAbsolute() {
        val path = com.rabuaysheh.tvcozyui.ui.theme.CozyIcons.PS5_WORDMARK_PATH
        org.junit.Assert.assertFalse(path.contains('m'))
        org.junit.Assert.assertEquals(3, path.count { it == 'M' })
    }

    /** Same rule for the PlayStation symbol: no relative m (the original had "zm", which Android draws from the wrong point). */
    @org.junit.Test fun symbolSubpathsStartAbsolute() {
        val path = com.rabuaysheh.tvcozyui.ui.theme.CozyIcons.PLAYSTATION_SYMBOL_PATH
        org.junit.Assert.assertFalse(path.contains('m'))
        org.junit.Assert.assertEquals(3, path.count { it == 'M' })
    }
}
