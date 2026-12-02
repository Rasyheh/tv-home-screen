package com.rabuaysheh.tvcozyui.photos

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.media.ExifInterface
import android.util.Log
import java.io.File
import java.time.LocalDateTime

/** One decoded photo, upright and scaled to fit the photo box (whole, never cropped). */
class Photo(val name: String, val bitmap: Bitmap, val taken: LocalDateTime?)

/**
 * 0.8.0: one photo as the full-screen background. [screen] is 1920×1080 full colour (ARGB_8888, ~8 MB),
 * already cropped (landscape) or blur-filled (portrait). [glass] is a tiny pre-blurred copy (240×135)
 * that the glass cards draw behind themselves; there is no live blur.
 */
class ScreenPhoto(val name: String, val screen: Bitmap, val glass: Bitmap, val taken: LocalDateTime?)

/**
 * Decodes a photo straight to its size in the photo box, so a 12 MP picture costs ~0.3 MB (RGB_565)
 * and not 48 MB: a power-of-two sampled decode, then one filtered draw that rotates it upright
 * (EXIF) and scales it to fit. Uses Android's built-in ExifInterface, no extra library.
 */
object PhotoDecoder {

    fun decode(file: File, boxW: Int, boxH: Int): Photo? = runCatching {
        val exif = runCatching { ExifInterface(file.path) }.getOrNull()
        val degrees = when (exif?.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90, ExifInterface.ORIENTATION_TRANSPOSE -> 90
            ExifInterface.ORIENTATION_ROTATE_180, ExifInterface.ORIENTATION_FLIP_VERTICAL -> 180
            ExifInterface.ORIENTATION_ROTATE_270, ExifInterface.ORIENTATION_TRANSVERSE -> 270
            else -> 0
        }
        // v2: the date the photo was taken (EXIF), else the file's own date, else none.
        val taken = PhotoCaption.parseExifDate(
            exif?.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL) ?: exif?.getAttribute(ExifInterface.TAG_DATETIME),
        ) ?: PhotoCaption.fileDate(file.lastModified())

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

        val sideways = degrees == 90 || degrees == 270
        val upW = if (sideways) bounds.outHeight else bounds.outWidth
        val upH = if (sideways) bounds.outWidth else bounds.outHeight
        val (outW, outH) = FrameMath.fit(upW, upH, boxW, boxH)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = FrameMath.sampleSize(upW, upH, outW, outH)
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        val src = BitmapFactory.decodeFile(file.path, opts) ?: return@runCatching null

        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.RGB_565)
        val m = Matrix().apply {
            postRotate(degrees.toFloat())
            // After rotating about the origin, move the picture back into view, then scale to fit.
            when (degrees) {
                90 -> postTranslate(src.height.toFloat(), 0f)
                180 -> postTranslate(src.width.toFloat(), src.height.toFloat())
                270 -> postTranslate(0f, src.width.toFloat())
            }
            val w = if (sideways) src.height else src.width
            val h = if (sideways) src.width else src.height
            postScale(outW.toFloat() / w, outH.toFloat() / h)
        }
        Canvas(out).drawBitmap(src, m, Paint(Paint.FILTER_BITMAP_FLAG))
        src.recycle()
        Photo(file.name, out, taken)
    }.onFailure { Log.w(TAG, "Couldn't decode ${file.name}", it) }.getOrNull()

    /**
     * 0.8.0 full-screen decode (PhotoFit board): landscape covers the screen (cut ⅓ top, ⅔ bottom),
     * portrait sits whole in the centre over a blurred, darker copy. Full colour. A sampled decode keeps
     * the temporary bitmap close to screen size (a 12 MP photo decodes at ~2000×1500, then is freed).
     */
    fun decodeScreen(file: File, screenW: Int = ScreenMath.SCREEN_W, screenH: Int = ScreenMath.SCREEN_H): ScreenPhoto? = runCatching {
        val exif = runCatching { ExifInterface(file.path) }.getOrNull()
        val degrees = rotation(exif)
        val taken = takenDate(exif, file)

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
        val sideways = degrees == 90 || degrees == 270
        val upW = if (sideways) bounds.outHeight else bounds.outWidth
        val upH = if (sideways) bounds.outWidth else bounds.outHeight

        val opts = BitmapFactory.Options().apply {
            inSampleSize = ScreenMath.sampleSize(upW, upH, screenW, screenH)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val raw = BitmapFactory.decodeFile(file.path, opts) ?: return@runCatching null
        // Turn it upright once (a small extra copy only when the photo is rotated).
        val src = if (degrees == 0) raw else {
            Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, Matrix().apply { postRotate(degrees.toFloat()) }, true)
                .also { if (it !== raw) raw.recycle() }
        }

        val out = Bitmap.createBitmap(screenW, screenH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG)
        if (ScreenMath.isPortrait(src.width, src.height)) {
            // Side fill: the same photo covering the screen, shrunk to 120×68, blurred and darkened, stretched back.
            val c = ScreenMath.cover(src.width, src.height, screenW, screenH)
            val fill = Bitmap.createBitmap(ScreenMath.FILL_W, ScreenMath.FILL_H, Bitmap.Config.ARGB_8888)
            Canvas(fill).drawBitmap(
                src, Rect(c.left, c.top, c.left + c.width, c.top + c.height),
                Rect(0, 0, fill.width, fill.height), paint,
            )
            blurInPlace(fill, radius = 4, darken = ScreenMath.FILL_BRIGHTNESS)
            canvas.drawBitmap(fill, null, Rect(0, 0, screenW, screenH), paint)
            fill.recycle()
            val (left, width) = ScreenMath.portraitSlot(src.width, src.height, screenW, screenH)
            canvas.drawBitmap(src, null, Rect(left, 0, left + width, screenH), paint)
        } else {
            val c = ScreenMath.cover(src.width, src.height, screenW, screenH)
            canvas.drawBitmap(src, Rect(c.left, c.top, c.left + c.width, c.top + c.height), Rect(0, 0, screenW, screenH), paint)
        }
        src.recycle()

        // The glass cards' frosted backdrop: the finished screen, shrunk to 240×135 and blurred once.
        val glass = Bitmap.createScaledBitmap(out, ScreenMath.GLASS_W, ScreenMath.GLASS_H, true)
            .let { if (it.isMutable) it else it.copy(Bitmap.Config.ARGB_8888, true).also { _ -> it.recycle() } }
        blurInPlace(glass, radius = 6, darken = 1f)
        ScreenPhoto(file.name, out, glass, taken)
    }.onFailure { Log.w(TAG, "Couldn't decode ${file.name} for the screen", it) }.getOrNull()

    private fun blurInPlace(bitmap: Bitmap, radius: Int, darken: Float) {
        val w = bitmap.width
        val h = bitmap.height
        val px = IntArray(w * h)
        bitmap.getPixels(px, 0, w, 0, 0, w, h)
        BoxBlur.blur(px, w, h, radius)
        if (darken < 1f) BoxBlur.darken(px, darken)
        bitmap.setPixels(px, 0, w, 0, 0, w, h)
    }

    private fun rotation(exif: ExifInterface?): Int =
        when (exif?.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90, ExifInterface.ORIENTATION_TRANSPOSE -> 90
            ExifInterface.ORIENTATION_ROTATE_180, ExifInterface.ORIENTATION_FLIP_VERTICAL -> 180
            ExifInterface.ORIENTATION_ROTATE_270, ExifInterface.ORIENTATION_TRANSVERSE -> 270
            else -> 0
        }

    /** The date the photo was taken (EXIF), else the file's own date. */
    private fun takenDate(exif: ExifInterface?, file: File): LocalDateTime? =
        PhotoCaption.parseExifDate(
            exif?.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL) ?: exif?.getAttribute(ExifInterface.TAG_DATETIME),
        ) ?: PhotoCaption.fileDate(file.lastModified())

    private const val TAG = "CozyHome"
}
