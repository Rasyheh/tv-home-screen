package com.rabuaysheh.tvcozyui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.rabuaysheh.tvcozyui.photos.ScreenPhoto
import com.rabuaysheh.tvcozyui.ui.components.GlassBackdrop
import com.rabuaysheh.tvcozyui.ui.components.GlassPhoto
import com.rabuaysheh.tvcozyui.ui.theme.LocalPalette
import kotlin.math.roundToInt

/** One photo's blurred 240×135 copy, ready to draw (the background and the glass cards share it). */
internal class Shown(val name: String, val glass: ImageBitmap)

/**
 * The background photo and the one before it (only during the 1 s crossfade), plus the glass cards'
 * blurred copies. Only the small blurred copies live here; at most two at a time.
 */
@Stable
class PhotoLayers internal constructor() {
    internal var current by mutableStateOf<Shown?>(null)
    internal var previous by mutableStateOf<Shown?>(null)
    internal var fading by mutableStateOf(false)
    val glass = GlassPhoto()
}

@Composable
fun rememberPhotoLayers(photo: ScreenPhoto?): PhotoLayers {
    val layers = remember { PhotoLayers() }
    LaunchedEffect(photo) {
        if (photo?.name == layers.current?.name) return@LaunchedEffect
        val next = photo?.let { Shown(it.name, it.glass.asImageBitmap()) }
        // A newer photo interrupting a crossfade: the half-shown one becomes the one fading out.
        layers.previous = layers.current
        layers.current = next
        layers.glass.previous = layers.glass.current
        layers.glass.current = next?.glass
        layers.glass.fade = 0f
        layers.fading = true
        val fade = Animatable(0f)
        fade.animateTo(1f, tween(CROSSFADE_MS)) { layers.glass.fade = value }
        layers.previous = null
        layers.glass.previous = null
        layers.fading = false
    }
    return layers
}

/**
 * 0.9.0 home background (mock Option B): a blurred, darker copy of the current photo over the whole
 * screen (the pre-blurred 240×135 copy stretched to fill, under the theme's photo shade; Earthy brown =
 * the mock's rgba(20,14,10,.45)), crossfading with the
 * slideshow; the glowing look backdrop when there's no photo. No live blur, no shadows.
 */
@Composable
fun PhotoBackground(layers: PhotoLayers) {
    val current = layers.current
    val previous = layers.previous
    val shade = LocalPalette.current.photoShade
    Box(Modifier.fillMaxSize()) {
        // The glows only where they can be seen: no photo, or a first photo fading in over them.
        if (current == null || (layers.fading && previous == null)) GlassBackdrop()
        if (current != null || previous != null) {
            Canvas(Modifier.fillMaxSize()) {
                val dst = IntSize(size.width.roundToInt() + 1, size.height.roundToInt() + 1)
                val f = layers.glass.fade
                previous?.let { drawPhoto(it.glass, dst, if (current == null) 1f - f else 1f) }
                current?.let { drawPhoto(it.glass, dst, f) }
                // How much of the screen is photo right now (fades with it, so the glows stay unscrimmed).
                val cover = when {
                    current != null && previous != null -> 1f
                    current != null -> f
                    else -> 1f - f
                }
                drawRect(shade.copy(alpha = 1f), alpha = shade.alpha * cover)
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPhoto(image: ImageBitmap, dst: IntSize, alpha: Float) {
    if (alpha <= 0f) return
    // Low = bilinear: the tiny blurred copy stretches smoothly.
    drawImage(image, IntOffset.Zero, IntSize(image.width, image.height), IntOffset.Zero, dst, alpha = alpha, filterQuality = FilterQuality.Low)
}


private const val CROSSFADE_MS = 1000
