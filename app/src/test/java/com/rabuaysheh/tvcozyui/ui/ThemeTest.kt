package com.rabuaysheh.tvcozyui.ui

import com.rabuaysheh.tvcozyui.prayer.Look
import com.rabuaysheh.tvcozyui.ui.theme.CozyPalettes
import com.rabuaysheh.tvcozyui.ui.theme.CozyThemeId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ThemeTest {
    @Test fun sixThemesInSettingsOrder() {
        assertEquals(
            listOf("Earthy brown", "Sky blue", "Forest green", "Family pink", "Petra rose", "Amman olive"),
            CozyThemeId.entries.map { it.english },
        )
    }

    @Test fun unknownOrMissingStoredThemeIsEarthyBrown() {
        assertEquals(CozyThemeId.EARTHY, CozyThemeId.fromName(null))
        assertEquals(CozyThemeId.EARTHY, CozyThemeId.fromName("NAVY"))
        assertEquals(CozyThemeId.PETRA, CozyThemeId.fromName("PETRA"))
    }

    @Test fun earthyBrownIsTheOldLookUnchanged() {
        assertEquals(CozyPalettes.Day, CozyPalettes.day(CozyThemeId.EARTHY))
        assertEquals(CozyPalettes.Night, CozyPalettes.night(CozyThemeId.EARTHY))
    }

    @Test fun everyThemeHasADayAndANightLookWithOneRing() {
        for (theme in CozyThemeId.entries) {
            assertEquals(Look.DAY, CozyPalettes.day(theme).look)
            assertEquals(Look.NIGHT, CozyPalettes.night(theme).look)
            assertEquals(1, CozyPalettes.day(theme).accents.size)
            assertEquals(1, CozyPalettes.night(theme).accents.size)
            assertEquals(4, CozyPalettes.night(theme).glows.size)
        }
    }

    @Test fun themesReallyDiffer() {
        val panels = CozyThemeId.entries.map { CozyPalettes.night(it).panel }.toSet()
        assertEquals(CozyThemeId.entries.size, panels.size)
        assertNotEquals(CozyPalettes.night(CozyThemeId.SKY).accent(0), CozyPalettes.night(CozyThemeId.EARTHY).accent(0))
    }

    @Test fun switchEndsAreTheLooksThemselves() {
        assertEquals(CozyPalettes.night(CozyThemeId.FOREST), CozyPalettes.between(0f, CozyThemeId.FOREST))
        assertEquals(CozyPalettes.day(CozyThemeId.FOREST), CozyPalettes.between(1f, CozyThemeId.FOREST))
    }
}
