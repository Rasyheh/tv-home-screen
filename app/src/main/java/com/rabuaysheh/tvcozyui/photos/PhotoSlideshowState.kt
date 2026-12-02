package com.rabuaysheh.tvcozyui.photos

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.time.ZonedDateTime

/**
 * The family-photo slideshow: scans the USB drive, picks the photo for this slot (every 3–30 min), and
 * decodes it to fit the photo box. Holds one photo; during the crossfade the frame keeps the
 * previous one too, so at most two bitmaps live at a time.
 */
@Stable
class PhotoSlideshowState internal constructor() {
    /** Null until the first scan finishes. */
    var source by mutableStateOf<PhotoSource?>(null)
        internal set
    var photo by mutableStateOf<Photo?>(null)
        internal set
    /** True when every picture in the folder failed to decode. */
    var unreadable by mutableStateOf(false)
        internal set
    var dots by mutableStateOf(0 to 0)
        internal set
    /** The photo box's size in real pixels; decoding waits for it. */
    var boxSize by mutableStateOf(IntSize.Zero)
    /** The box size [photo] was decoded for. */
    internal var decodedFor = IntSize.Zero

    internal var rescan by mutableIntStateOf(0)
    internal var lateRescan by mutableIntStateOf(0)
    internal var skip by mutableIntStateOf(0)

    /** Settings › Photos USB: look at the drive again and move on to the next photo. */
    fun rescanAndNext() {
        rescan++
        skip++
    }

    val count: Int get() = (source as? PhotoSource.Ready)?.names?.size ?: 0

    /** "Change photo every" (Settings), for the hint text. */
    var everyMinutes by mutableIntStateOf(Slideshow.INTERVAL_MINUTES)
        internal set
}

@Composable
fun rememberPhotoSlideshow(now: ZonedDateTime, everyMinutes: Int = Slideshow.INTERVAL_MINUTES): PhotoSlideshowState {
    val context = LocalContext.current
    val state = remember { PhotoSlideshowState() }
    val scanner = remember { PhotoScanner(context) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { state.rescan++ }
    UsbChanges { state.rescan++ }
    // Android 11 shows an app only the files the media indexer has seen, and it finishes a second
    // or two after the drive mounts. So look again a little later, and at every slot change.
    LaunchedEffect(state.rescan) {
        if (state.source is PhotoSource.Ready) return@LaunchedEffect
        delay(LATE_RESCAN_MS)
        state.lateRescan++
    }
    state.everyMinutes = everyMinutes
    val slot = Slideshow.slot(now.toLocalTime(), everyMinutes)
    LaunchedEffect(state.rescan, state.lateRescan, slot) {
        val fresh = withContext(Dispatchers.IO) { scanner.scan() }
        if (fresh != state.source) state.source = fresh
    }

    val ready = state.source as? PhotoSource.Ready
    val date = now.toLocalDate()
    val order = remember(ready, date) { ready?.let { Slideshow.order(it.names, date) }.orEmpty() }
    val index = Slideshow.index(order.size, slot, state.skip)
    val size = state.boxSize

    LaunchedEffect(ready?.folder, order, index, size) {
        if (ready == null || order.isEmpty()) {
            state.photo = null
            state.unreadable = false
            state.dots = 0 to 0
            return@LaunchedEffect
        }
        if (size.width <= 0 || size.height <= 0) return@LaunchedEffect
        // Already showing it (e.g. a rescan that found the same folder): keep it, no flicker.
        if (state.photo?.name == order[index] && state.decodedFor == size) return@LaunchedEffect
        // Try this slot's photo; if it won't decode (an odd HEIC, a broken file), the next ones.
        val tries = minOf(order.size, MAX_TRIES)
        val found = withContext(Dispatchers.IO) {
            (0 until tries).firstNotNullOfOrNull { k ->
                val i = (index + k) % order.size
                PhotoDecoder.decode(File(ready.folder, order[i]), size.width, size.height)?.let { i to it }
            }
        }
        state.photo = found?.second
        state.decodedFor = size
        state.unreadable = found == null
        state.dots = Slideshow.dots(order.size, found?.first ?: index)
    }
    return state
}

private const val MAX_TRIES = 5
private const val LATE_RESCAN_MS = 4_000L

/** Rescans when a drive is mounted, ejected or pulled out, while Home is on screen. */
@Composable
private fun UsbChanges(onChange: () -> Unit) {
    val context = LocalContext.current
    val latest by rememberUpdatedState(onChange)
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) = latest()
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_MEDIA_MOUNTED)
            addAction(Intent.ACTION_MEDIA_UNMOUNTED)
            addAction(Intent.ACTION_MEDIA_EJECT)
            addAction(Intent.ACTION_MEDIA_REMOVED)
            addAction(Intent.ACTION_MEDIA_BAD_REMOVAL)
            // The media indexer is done with the drive: new files are now visible to us.
            addAction(Intent.ACTION_MEDIA_SCANNER_FINISHED)
            addDataScheme("file")
        }
        // System broadcasts still arrive with NOT_EXPORTED; it only keeps other apps from faking them.
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { context.unregisterReceiver(receiver) }
    }
}
