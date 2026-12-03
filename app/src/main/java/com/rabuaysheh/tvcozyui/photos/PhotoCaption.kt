package com.rabuaysheh.tvcozyui.photos

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Photo captions, from the file name and the EXIF date. Pure Kotlin, unit-tested.
 *
 * `trip-awesome-jordan.jpeg` → "Trip Awesome Jordan": drop the extension, `-` and `_` become spaces,
 * repeats collapse, trim, and each word's first letter goes upper case (the rest stays as typed, so
 * `trip-to-USA` → "Trip To USA"). Camera-style names get no title.
 */
object PhotoCaption {

    private val cameraNames = listOf(
        Regex("""^(img|dsc|dscn|dscf|pxl|mvimg|vid|dji|gopr|sam|photo)[ _-]?\d.*""", RegexOption.IGNORE_CASE),
        Regex("""^(screenshot|whatsapp image)(?![a-z]).*""", RegexOption.IGNORE_CASE),
        // Digits only, or a camera date stamp like "2025-03-14 10.22.11".
        Regex("""^[\d\s._-]+$"""),
    )

    /** The title for [fileName], or null for camera-style or empty names. */
    fun title(fileName: String): String? {
        val base = stripExtension(fileName)
        if (base.isBlank() || cameraNames.any { it.matches(base.trim()) }) return null
        val words = base.replace(Regex("[-_]+"), " ").trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return null
        return words.joinToString(" ") { w -> w.replaceFirstChar { it.uppercaseChar() } }
    }

    /** What the photo label shows when a photo has no title of its own. */
    const val LABEL_FALLBACK = "Family moments"

    /** The photo label's text (0.8.2): the photo's title from its file name, else "Family moments". */
    fun labelTitle(fileName: String): String = title(fileName) ?: LABEL_FALLBACK

    /** True when [text] has Arabic letters, so it's shown right-to-left in its own composable. */
    fun isArabic(text: String): Boolean = text.any { it in '؀'..'ۿ' || it in 'ݐ'..'ݿ' }

    /** "14 March 2025", or null when the photo has no date. */
    fun date(taken: LocalDateTime?): String? = taken?.format(DATE)

    /** EXIF "2025:03:14 10:22:11" → a LocalDateTime, or null if missing or malformed. */
    fun parseExifDate(value: String?): LocalDateTime? {
        val v = value?.trim().orEmpty()
        if (v.isEmpty() || v.startsWith("0000")) return null
        return runCatching { LocalDateTime.parse(v, EXIF) }.getOrNull()
    }

    /**
     * A file's last-modified time as a Riyadh date-time, for photos without an EXIF date. Null for 0
     * (unknown) and for dates before 1995 or in the future, which come from drives with a reset clock.
     */
    fun fileDate(lastModifiedMillis: Long, nowMillis: Long = System.currentTimeMillis()): LocalDateTime? {
        if (lastModifiedMillis <= MIN_FILE_DATE || lastModifiedMillis > nowMillis + DAY_MS) return null
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(lastModifiedMillis), ZoneId.of("Asia/Riyadh"))
    }

    private const val MIN_FILE_DATE = 788_918_400_000L // 1995-01-01
    private const val DAY_MS = 86_400_000L

    private fun stripExtension(name: String): String {
        val dot = name.lastIndexOf('.')
        return if (dot > 0) name.substring(0, dot) else name
    }

    private val DATE = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH)
    private val EXIF = DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss", Locale.ROOT)
}
