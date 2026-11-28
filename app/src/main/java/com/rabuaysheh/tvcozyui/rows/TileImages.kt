package com.rabuaysheh.tvcozyui.rows

import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * App banners and icons, drawn once at tile size and kept in memory (a TV banner at 320×180 is ~230 KB,
 * an icon at 64×64 ~16 KB; a full Home is a few MB). Cleared when apps change.
 */
class TileImages(private val catalog: Catalog) {
    private class Slot(val image: ImageBitmap?)

    private val cache = HashMap<String, Slot>()

    /** Already-loaded image, or null; [isLoaded] tells "no image" from "not loaded yet". */
    fun cached(id: String): ImageBitmap? = synchronized(cache) { cache[id]?.image }
    fun isLoaded(id: String): Boolean = synchronized(cache) { id in cache }

    suspend fun load(id: String): ImageBitmap? {
        synchronized(cache) { cache[id] }?.let { return it.image }
        val image = withContext(Dispatchers.IO) { render(id) }
        synchronized(cache) { cache[id] = Slot(image) }
        return image
    }

    fun clear() = synchronized(cache) { cache.clear() }

    private fun render(id: String): ImageBitmap? {
        val pkg = id.substringAfter(':')
        return when {
            id.startsWith(BANNER) -> catalog.banner(pkg, BANNER_W, BANNER_H)
            id.startsWith(ICON) -> catalog.icon(pkg, ICON_PX)
            else -> null
        }
    }

    companion object {
        private const val BANNER = "banner:"
        private const val ICON = "icon:"
        const val BANNER_W = 320
        const val BANNER_H = 180
        const val ICON_PX = 64

        fun bannerId(pkg: String) = BANNER + pkg
        fun iconId(pkg: String) = ICON + pkg
    }
}
