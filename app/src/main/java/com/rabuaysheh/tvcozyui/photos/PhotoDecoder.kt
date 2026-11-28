package com.rabuaysheh.tvcozyui.photos

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.media.ExifInterface
import android.util.Log
import java.io.File
import java.time.LocalDateTime

/** One decoded photo, already cropped, rotated and scaled to the frame's exact pixel size. */
class Photo(val name: String, val bitmap: Bitmap, val taken: LocalDateTime?)

/**
 * Decodes a photo straight to the frame size, so a 12 MP picture costs ~1.2 MB (RGB_565) and not 48 MB.
 * Only the cropped region is decoded (BitmapRegionDecoder) at a power-of-two sample size, then one
 * filtered draw rotates it upright and scales it to fit. Uses Android's built-in ExifInterface.
 */
object PhotoDecoder {

    fun decode(file: File, frameW: Int, frameH: Int): Photo? = runCatching {
        val exif = runCatching { ExifInterface(file.path) }.getOrNull()
        val degrees = when (exif?.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90, ExifInterface.ORIENTATION_TRANSPOSE -> 90
            ExifInterface.ORIENTATION_ROTATE_180, ExifInterface.ORIENTATION_FLIP_VERTICAL -> 180
            ExifInterface.ORIENTATION_ROTATE_270, ExifInterface.ORIENTATION_TRANSVERSE -> 270
            else -> 0
        }
        val taken = PhotoCaption.parseExifDate(
            exif?.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL) ?: exif?.getAttribute(ExifInterface.TAG_DATETIME),
        )

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        val rawW = bounds.outWidth
        val rawH = bounds.outHeight
        if (rawW <= 0 || rawH <= 0) return@runCatching null

        val sideways = degrees == 90 || degrees == 270
        val upW = if (sideways) rawH else rawW
        val upH = if (sideways) rawW else rawH
        val crop = CropMath.crop(upW, upH, frameW, frameH)
        val raw = CropMath.toRaw(crop, rawW, rawH, degrees)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = CropMath.sampleSize(crop.width, crop.height, frameW, frameH)
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        val part = decodeRegion(file, raw, opts) ?: return@runCatching null

        val out = Bitmap.createBitmap(frameW, frameH, Bitmap.Config.RGB_565)
        val m = Matrix().apply {
            postRotate(degrees.toFloat())
            // After rotating about the origin, move the picture back into view, then scale to the frame.
            when (degrees) {
                90 -> postTranslate(part.height.toFloat(), 0f)
                180 -> postTranslate(part.width.toFloat(), part.height.toFloat())
                270 -> postTranslate(0f, part.width.toFloat())
            }
            val w = if (sideways) part.height else part.width
            val h = if (sideways) part.width else part.height
            postScale(frameW.toFloat() / w, frameH.toFloat() / h)
        }
        Canvas(out).drawBitmap(part, m, Paint(Paint.FILTER_BITMAP_FLAG))
        part.recycle()
        Photo(file.name, out, taken)
    }.onFailure { Log.w(TAG, "Couldn't decode ${file.name}", it) }.getOrNull()

    /** The region decoder (JPEG, PNG, WebP, HEIF); if it refuses a file, a sampled full decode + crop. */
    private fun decodeRegion(file: File, r: PxRect, opts: BitmapFactory.Options): Bitmap? {
        val rect = Rect(r.left, r.top, r.right, r.bottom)
        runCatching {
            @Suppress("DEPRECATION")
            val decoder = BitmapRegionDecoder.newInstance(file.path, false)
            try {
                decoder.decodeRegion(rect, opts)
            } finally {
                decoder.recycle()
            }
        }.getOrNull()?.let { return it }

        val full = BitmapFactory.decodeFile(file.path, opts) ?: return null
        val s = opts.inSampleSize
        val x = (rect.left / s).coerceIn(0, full.width - 1)
        val y = (rect.top / s).coerceIn(0, full.height - 1)
        val w = (rect.width() / s).coerceIn(1, full.width - x)
        val h = (rect.height() / s).coerceIn(1, full.height - y)
        val cut = Bitmap.createBitmap(full, x, y, w, h)
        if (cut !== full) full.recycle()
        return cut
    }

    private const val TAG = "CozyHome"
}
