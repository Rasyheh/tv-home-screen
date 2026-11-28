package com.rabuaysheh.tvcozyui.rows

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.media.tv.TvContract
import android.media.tv.TvInputInfo
import android.media.tv.TvInputManager
import android.util.Log
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap

/** What a tile or picker line shows. [subtitle] and [state] are only used by inputs. */
data class CatalogEntry(
    val key: String,
    val name: String,
    val isInput: Boolean,
    val inputKind: InputKind = InputKind.NONE,
    val subtitle: String = "",
    val connected: Boolean = true,
)

enum class InputKind { NONE, HDMI, OTHER, TUNER }

/** One read of the TV: launchable TV apps and TV inputs, keyed by [TileKey]. */
data class CatalogSnapshot(val apps: List<CatalogEntry>, val inputs: List<CatalogEntry>) {
    val byKey: Map<String, CatalogEntry> = (apps + inputs).associateBy { it.key }
    fun has(key: String) = key in byKey
}

/**
 * Reads the TV's apps (the LEANBACK_LAUNCHER list Google TV shows) and inputs (TvInputManager).
 * No permissions: the manifest's `<queries>` block makes the TV apps visible to us.
 * Call [load] and the image functions off the main thread.
 */
class Catalog(context: Context) {
    private val app = context.applicationContext
    private val pm = app.packageManager
    private val tvInputs = app.getSystemService(Context.TV_INPUT_SERVICE) as TvInputManager?

    fun load(names: Map<String, String>): CatalogSnapshot = CatalogSnapshot(loadApps(), loadInputs(names))

    private fun loadApps(): List<CatalogEntry> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        return pm.queryIntentActivities(intent, 0)
            .map { it.activityInfo }
            .filter { it.packageName != app.packageName }
            .distinctBy { it.packageName }
            .map { CatalogEntry(TileKey.app(it.packageName), it.loadLabel(pm).toString().trim(), isInput = false) }
            .sortedBy { it.name.lowercase() }
    }

    /**
     * HDMI / AV passthrough inputs plus the TV's own tuner as "Live TV". App-made inputs
     * (Google TV previews, TCL Channel+) are left out. Name: the label set on the TV, else ours
     * (e.g. "PS5"), else the system label ("HDMI 2").
     */
    private fun loadInputs(names: Map<String, String>): List<CatalogEntry> {
        val manager = tvInputs ?: return emptyList()
        return runCatching { manager.tvInputList }.getOrElse {
            Log.w(TAG, "TV inputs not readable", it)
            emptyList()
        }.filter { !it.isHidden(app) && (it.isPassthroughInput || isTuner(it)) }
            .map { info ->
                val key = TileKey.input(info.id)
                val systemLabel = info.loadLabel(app).toString().trim()
                val custom = info.loadCustomLabel(app)?.toString()?.trim().orEmpty()
                val tuner = !info.isPassthroughInput
                val kind = when {
                    tuner -> InputKind.TUNER
                    info.type == TvInputInfo.TYPE_HDMI -> InputKind.HDMI
                    else -> InputKind.OTHER
                }
                val name = when {
                    tuner -> "Live TV"
                    custom.isNotEmpty() && custom != systemLabel -> custom
                    else -> names[key] ?: systemLabel
                }
                val connected = tuner || manager.getInputState(info.id) != TvInputManager.INPUT_STATE_DISCONNECTED
                val subtitle = when {
                    tuner -> "Antenna"
                    !connected -> "Nothing connected"
                    name != systemLabel -> "$systemLabel · connected"
                    else -> "Connected"
                }
                Log.w(TAG, "input ${info.id} type=${info.type} label=$systemLabel custom=$custom state=${manager.getInputState(info.id)}")
                CatalogEntry(key, name, isInput = true, inputKind = kind, subtitle = subtitle, connected = connected)
            }
            .sortedWith(compareBy<CatalogEntry> { it.inputKind.ordinal }.thenBy { TileKey.inputIdOf(it.key) })
    }

    /** The TV's own hardware tuner (its id ends in /HW<n>); app-provided channel inputs aren't. */
    private fun isTuner(info: TvInputInfo) = info.type == TvInputInfo.TYPE_TUNER && info.id.contains("/HW")

    /** Opens an app or switches to an input. Returns false if the TV had nothing to open it with. */
    fun open(context: Context, key: String): Boolean {
        val intent = TileKey.packageOf(key)?.let { pkg ->
            pm.getLeanbackLaunchIntentForPackage(pkg) ?: pm.getLaunchIntentForPackage(pkg)
        } ?: TileKey.inputIdOf(key)?.let { id ->
            val uri = if (byKeyIsTuner(key)) TvContract.buildChannelsUriForInput(id) else TvContract.buildChannelUriForPassthroughInput(id)
            Intent(Intent.ACTION_VIEW, uri)
        } ?: return false
        return try {
            context.startActivity(intent)
            true
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "Nothing opens $key", e)
            false
        } catch (e: SecurityException) {
            Log.w(TAG, "Not allowed to open $key", e)
            false
        }
    }

    private fun byKeyIsTuner(key: String): Boolean {
        val id = TileKey.inputIdOf(key) ?: return false
        val info = runCatching { tvInputs?.getTvInputInfo(id) }.getOrNull() ?: return false
        return !info.isPassthroughInput
    }

    /** The app's TV banner (16:9), drawn at [width]×[height] px; null if the app has none. */
    fun banner(packageName: String, width: Int, height: Int): ImageBitmap? = launcherActivity(packageName)?.let { info ->
        val hasBanner = info.bannerResource != 0
        if (!hasBanner) null else info.loadBanner(pm)?.render(width, height)
    }

    /** The app's icon at [size] px; null if it only has the system's default icon. */
    fun icon(packageName: String, size: Int): ImageBitmap? = launcherActivity(packageName)?.let { info ->
        if (info.iconResource == 0) null else info.loadIcon(pm)?.render(size, size)
    }

    private fun launcherActivity(packageName: String): ActivityInfo? {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER).setPackage(packageName)
        return runCatching { pm.queryIntentActivities(intent, 0).firstOrNull()?.activityInfo }.getOrNull()
    }

    private fun Drawable.render(width: Int, height: Int): ImageBitmap? = runCatching {
        toBitmap(width, height, Bitmap.Config.ARGB_8888).asImageBitmap()
    }.getOrNull()

    private companion object {
        const val TAG = "CozyHome"
    }
}
