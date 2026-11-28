package com.rabuaysheh.tvcozyui.rows

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeLayoutTest {
    private val all: (String) -> Boolean = { true }
    private fun layout(vararg watch: String, kids: List<String> = emptyList(), house: List<String> = emptyList()) =
        HomeLayout(mapOf(RowId.WATCH to watch.toList(), RowId.KIDS to kids, RowId.HOUSE to house))

    @Test fun startingLayoutIsRasheedsList() {
        val watch = HomeLayout.STARTING.row(RowId.WATCH)
        assertEquals(
            listOf("app:com.Hydraprimeonline", "app:com.google.android.youtube.tv", "app:net.mbc.shahidTV", "input:${HomeLayout.PS5_INPUT_ID}"),
            watch,
        )
        assertTrue(HomeLayout.STARTING.row(RowId.KIDS).isEmpty())
        assertTrue(HomeLayout.STARTING.row(RowId.HOUSE).isEmpty())
        assertEquals("PS5", HomeLayout.STARTING.names["input:${HomeLayout.PS5_INPUT_ID}"])
    }

    @Test fun missingAppsAreSkippedButKept() {
        val l = layout("a", "gone", "b")
        assertEquals(listOf("a", "b"), l.visible(RowId.WATCH) { it != "gone" })
        assertEquals(listOf("a", "gone", "b"), l.row(RowId.WATCH))
    }

    @Test fun moveLeftAndRight() {
        val l = layout("a", "b", "c")
        assertEquals(listOf("b", "a", "c"), l.moveLeft(RowId.WATCH, "b", all).row(RowId.WATCH))
        assertEquals(listOf("a", "c", "b"), l.moveRight(RowId.WATCH, "b", all).row(RowId.WATCH))
    }

    @Test fun movesAtTheEndsDoNothing() {
        val l = layout("a", "b")
        assertSame(l, l.moveLeft(RowId.WATCH, "a", all))
        assertSame(l, l.moveRight(RowId.WATCH, "b", all))
    }

    @Test fun movesJumpOverHiddenTiles() {
        val l = layout("a", "gone", "b")
        val present: (String) -> Boolean = { it != "gone" }
        assertEquals(listOf("b", "gone", "a"), l.moveLeft(RowId.WATCH, "b", present).row(RowId.WATCH))
        assertEquals(listOf("b", "a"), l.moveLeft(RowId.WATCH, "b", present).visible(RowId.WATCH, present))
    }

    @Test fun moveToAnotherRowGoesToItsEnd() {
        val l = layout("a", "b", kids = listOf("k"))
        val moved = l.moveTo(RowId.WATCH, "a", RowId.KIDS)
        assertEquals(listOf("b"), moved.row(RowId.WATCH))
        assertEquals(listOf("k", "a"), moved.row(RowId.KIDS))
    }

    @Test fun removeAndAdd() {
        val l = layout("a", "b")
        assertEquals(listOf("b"), l.remove(RowId.WATCH, "a").row(RowId.WATCH))
        assertEquals(listOf("x"), l.add(RowId.HOUSE, "x").row(RowId.HOUSE))
        assertTrue(l.add(RowId.HOUSE, "x").isOnHome("x"))
        assertFalse(l.isOnHome("x"))
    }

    @Test fun addNeverDuplicates() {
        val l = layout("a")
        assertSame(l, l.add(RowId.KIDS, "a"))
    }

    @Test fun codecRoundTrips() {
        val keys = listOf("app:net.mbc.shahidTV", "input:${HomeLayout.PS5_INPUT_ID}")
        assertEquals(keys, LayoutCodec.decodeRow(LayoutCodec.encodeRow(keys)))
        assertEquals(emptyList<String>(), LayoutCodec.decodeRow(""))
        assertEquals(emptyList<String>(), LayoutCodec.decodeRow(null))
        val names = mapOf("input:x" to "PS5", "input:y" to "Living room box")
        assertEquals(names, LayoutCodec.decodeNames(LayoutCodec.encodeNames(names)))
    }

    @Test fun tileKeys() {
        assertEquals("net.mbc.shahidTV", TileKey.packageOf("app:net.mbc.shahidTV"))
        assertEquals("abc", TileKey.inputIdOf("input:abc"))
        assertTrue(TileKey.isInput("input:abc"))
        assertEquals(null, TileKey.packageOf("input:abc"))
    }
}
