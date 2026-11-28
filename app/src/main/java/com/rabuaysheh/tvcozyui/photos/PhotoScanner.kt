package com.rabuaysheh.tvcozyui.photos

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Environment
import android.os.storage.StorageManager
import android.util.Log
import androidx.core.content.ContextCompat
import java.io.File

/** What the USB drive has for us right now. */
sealed interface PhotoSource {
    data object NoPermission : PhotoSource
    data object NoDrive : PhotoSource
    /** A drive is in, but there's no CozyPhotos folder or no pictures in it. */
    data object Empty : PhotoSource
    data class Ready(val folder: File, val names: List<String>) : PhotoSource
}

/**
 * Finds `CozyPhotos` at the root of a mounted removable volume and lists its pictures (top level only).
 * Read-only: nothing is ever written to the drive. Cheap enough to run on every resume and mount event.
 */
class PhotoScanner(private val context: Context) {

    fun scan(): PhotoSource {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            return PhotoSource.NoPermission
        }
        val sm = context.getSystemService(StorageManager::class.java) ?: return PhotoSource.NoDrive
        val roots = sm.storageVolumes
            .filter { it.isRemovable && (it.state == Environment.MEDIA_MOUNTED || it.state == Environment.MEDIA_MOUNTED_READ_ONLY) }
            .mapNotNull { it.directory }
        if (roots.isEmpty()) return PhotoSource.NoDrive
        for (root in roots) {
            val folder = root.listFiles()?.firstOrNull { it.isDirectory && it.name.equals(FOLDER, ignoreCase = true) } ?: continue
            val names = folder.list()?.filter(::isPhoto).orEmpty()
            if (names.isNotEmpty()) return PhotoSource.Ready(folder, names)
        }
        Log.i(TAG, "No pictures in $FOLDER on ${roots.joinToString()}")
        return PhotoSource.Empty
    }

    companion object {
        const val FOLDER = "CozyPhotos"
        private const val TAG = "CozyHome"
        private val EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "heic", "heif")

        /** Pictures only; skips hidden and macOS/Windows junk like `._x.jpg`, `.DS_Store`, `Thumbs.db`. */
        fun isPhoto(name: String): Boolean =
            !name.startsWith(".") && name.substringAfterLast('.', "").lowercase() in EXTENSIONS
    }
}
