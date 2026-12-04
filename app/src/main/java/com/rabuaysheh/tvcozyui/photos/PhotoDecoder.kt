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

/**
 * 0.9.0: one family photo. [frame] is the whole photo, upright, scaled to fit the photo card's slot
 * (at most 760×330 hi-fi px, full colour, about 1 MB). [glass] is a tiny pre-blurred copy (240×135,
 * the photo covering the screen's shape) that the whole-screen background and the glass cards stretch
 * behind themselves; there is no live blur.
 */
class ScreenPhoto(val name: String, val frame: Bitmap, val glass: Bitmap, val taken: LocalDateTime?)

/**
 * Decodes family photos: a power-of-two sampled decode, turned upright (EXIF) and scaled to the photo
 * card's slot in one filtered draw, plus the blurred copy. Uses Android's built-in ExifInterface, no extra library.
 */
object PhotoDecoder {

    /**
     * 0.9.0 decode: the whole photo (never cropped) for the photo card, and its blurred 240×135 copy.
     * The sampled decode keeps the temporary bitmap close to the slot's size (a 12 MP photo decodes at
     * ~760×1000 or less, then is freed).
     */
    fun decode(file: File): ScreenPhoto? = runCatching {
        val exif = runCatching { ExifInterface(file.path) }.getOrNull()
        val degrees = rotation(exif)
        val taken = takenDate(exif, file)

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
        val sideways = degrees == 90 || degrees == 270
        val upW = if (sideways) bounds.outHeight else bounds.outWidth
        val upH = if (sideways) bounds.outWidth else bounds.outHeight
        val (outW, outH) = FrameMath.photoSize(upW, upH)

        val opts = BitmapFactory.Options().apply {
            inSampleSize = FrameMath.sampleSize(upW, upH, outW, outH)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val src = BitmapFactory.decodeFile(file.path, opts) ?: return@runCatching null

        // One filtered draw: rotate upright about the origin, move back into view, scale to fit.
        val frame = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val m = Matrix().apply {
            postRotate(degrees.toFloat())
            when (degrees) {
                90 -> postTranslate(src.height.toFloat(), 0f)
                180 -> postTranslate(src.width.toFloat(), src.height.toFloat())
                270 -> postTranslate(0f, src.width.toFloat())
            }
            val w = if (sideways) src.height else src.width
            val h = if (sideways) src.width else src.height
            postScale(outW.toFloat() / w, outH.toFloat() / h)
        }
        val paint = Paint(Paint.FILTER_BITMAP_FLAG)
        Canvas(frame).drawBitmap(src, m, paint)
        src.recycle()

        // The background's blurred copy: the photo covering the screen's shape, shrunk to 240×135, blurred once.
        val glass = Bitmap.createBitmap(ScreenMath.GLASS_W, ScreenMath.GLASS_H, Bitmap.Config.ARGB_8888)
        val c = ScreenMath.cover(frame.width, frame.height, ScreenMath.GLASS_W, ScreenMath.GLASS_H)
        Canvas(glass).drawBitmap(frame, Rect(c.left, c.top, c.left + c.width, c.top + c.height), Rect(0, 0, glass.width, glass.height), paint)
        blurInPlace(glass, radius = 6, darken = 1f)
        ScreenPhoto(file.name, frame, glass, taken)
    }.onFailure { Log.w(TAG, "Couldn't decode ${file.name}", it) }.getOrNull()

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
