package com.rabuaysheh.tvcozyui.rows

/** The three rows on Home, in screen order. [label] is the hi-fi's copy. */
enum class RowId(val label: String, val storeKey: String) {
    WATCH("Watch together", "watch"),
    KIDS("Kids corner", "kids"),
    HOUSE("Around the house", "house"),
}

/** Tile keys: `app:<package>` for an app, `input:<TV input id>` for an HDMI/AV input or Live TV. */
object TileKey {
    private const val APP = "app:"
    private const val INPUT = "input:"

    fun app(packageName: String) = APP + packageName
    fun input(inputId: String) = INPUT + inputId
    fun isInput(key: String) = key.startsWith(INPUT)
    fun packageOf(key: String): String? = if (key.startsWith(APP)) key.removePrefix(APP) else null
    fun inputIdOf(key: String): String? = if (key.startsWith(INPUT)) key.removePrefix(INPUT) else null
}

/**
 * What is on Home: an ordered list of tile keys per row, plus names we give tiles ourselves (e.g. "PS5"
 * for HDMI 2 when the TV doesn't tell apps its own label). Pure Kotlin, so the rules are unit-tested.
 *
 * A key whose app is uninstalled stays in the list but isn't shown (it comes back if reinstalled), so
 * every edit takes [present]: "is this key on the TV right now?". Moves skip over hidden keys.
 */
data class HomeLayout(
    val rows: Map<RowId, List<String>>,
    val names: Map<String, String> = emptyMap(),
) {
    fun row(id: RowId): List<String> = rows[id].orEmpty()

    /** The keys of [id] that are on the TV now, in order: what the row shows. */
    fun visible(id: RowId, present: (String) -> Boolean): List<String> = row(id).filter(present)

    fun isOnHome(key: String): Boolean = rows.values.any { key in it }

    fun moveLeft(id: RowId, key: String, present: (String) -> Boolean): HomeLayout = swapWithNeighbour(id, key, -1, present)

    fun moveRight(id: RowId, key: String, present: (String) -> Boolean): HomeLayout = swapWithNeighbour(id, key, +1, present)

    /** Takes [key] out of [from] and puts it at the end of [to]. */
    fun moveTo(from: RowId, key: String, to: RowId): HomeLayout {
        if (from == to || key !in row(from)) return this
        return copy(rows = rows + (from to row(from) - key) + (to to row(to) + key))
    }

    fun remove(id: RowId, key: String): HomeLayout = copy(rows = rows + (id to row(id) - key))

    /** Adds [key] at the end of [id], unless it is already somewhere on Home. */
    fun add(id: RowId, key: String): HomeLayout =
        if (isOnHome(key)) this else copy(rows = rows + (id to row(id) + key))

    private fun swapWithNeighbour(id: RowId, key: String, step: Int, present: (String) -> Boolean): HomeLayout {
        val list = row(id).toMutableList()
        val i = list.indexOf(key)
        if (i < 0) return this
        var j = i + step
        while (j in list.indices && !present(list[j])) j += step
        if (j !in list.indices) return this
        list[i] = list[j].also { list[j] = list[i] }
        return copy(rows = rows + (id to list))
    }

    companion object {
        /** HDMI 2 on Rasheed's TCL (hardware id from the Phase 1 dump, `tv-logs/tv-inputs.txt`). */
        const val PS5_INPUT_ID = "com.tcl.tvinput/.passthroughinput.TvPassThroughService/HW1413744384"

        /** First run: Watch together = Haydra (IPTV), YouTube, Shahid, PS5 on HDMI 2; the other rows empty. */
        val STARTING = HomeLayout(
            rows = mapOf(
                RowId.WATCH to listOf(
                    TileKey.app("com.Hydraprimeonline"),
                    TileKey.app("com.google.android.youtube.tv"),
                    TileKey.app("net.mbc.shahidTV"),
                    TileKey.input(PS5_INPUT_ID),
                ),
                RowId.KIDS to emptyList(),
                RowId.HOUSE to emptyList(),
            ),
            names = mapOf(TileKey.input(PS5_INPUT_ID) to "PS5"),
        )
    }
}

/** Saves a layout as plain strings (one key per line; names as `key<TAB>name` lines). */
object LayoutCodec {
    fun encodeRow(keys: List<String>): String = keys.joinToString("\n")

    fun decodeRow(text: String?): List<String> =
        text.orEmpty().split('\n').map { it.trim() }.filter { it.isNotEmpty() }.distinct()

    fun encodeNames(names: Map<String, String>): String =
        names.entries.joinToString("\n") { (k, v) -> "$k\t${v.replace('\n', ' ').replace('\t', ' ')}" }

    fun decodeNames(text: String?): Map<String, String> =
        text.orEmpty().split('\n').mapNotNull { line ->
            val tab = line.indexOf('\t')
            if (tab <= 0) null else line.substring(0, tab) to line.substring(tab + 1)
        }.toMap()
}
