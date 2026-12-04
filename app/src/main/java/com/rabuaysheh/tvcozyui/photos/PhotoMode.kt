package com.rabuaysheh.tvcozyui.photos

/**
 * 0.9.1 photo mode (V2-HANDOFF §4): after this many minutes with no remote press, the home screen fades
 * and the family photo fills the screen. 0 = Off. Pure, unit-tested.
 */
object PhotoMode {
    /** "Photo mode after" choices in Settings order; 0 = Off. */
    val AFTER_CHOICES = listOf(0, 1, 2, 5, 10, 30)

    /** Rasheed, 2026-12-04: 5 minutes by default. */
    const val DEFAULT_AFTER = 5

    /** A stored value, or the default if it isn't one of the choices. */
    fun sanitize(minutes: Int?): Int = minutes?.takeIf { it in AFTER_CHOICES } ?: DEFAULT_AFTER

    /** The choice [d] steps left (-1) or right (+1) of [current], wrapping around. */
    fun step(current: Int, d: Int): Int {
        val i = AFTER_CHOICES.indexOf(sanitize(current))
        return AFTER_CHOICES[Math.floorMod(i + d, AFTER_CHOICES.size)]
    }

    /** "Off" or "5 min". */
    fun label(minutes: Int): String = if (minutes == 0) "Off" else "$minutes min"

    /** "Off / 1 / 2 / 5 / 10 / 30". */
    val CHOICES_TEXT: String = AFTER_CHOICES.joinToString(" / ") { if (it == 0) "Off" else "$it" }

    /** Milliseconds of no key press before photo mode starts, or null when it's off. */
    fun idleMillis(minutes: Int): Long? = sanitize(minutes).takeIf { it > 0 }?.let { it * 60_000L }

    /**
     * Should photo mode show now? Only when it's on, there is a photo to show, nothing is open over
     * Home (Settings, a panel, a menu), Home is in front, and the remote has been idle long enough.
     */
    fun shouldStart(minutes: Int, idleMs: Long, hasPhoto: Boolean, homeIdle: Boolean): Boolean {
        val wait = idleMillis(minutes) ?: return false
        return hasPhoto && homeIdle && idleMs >= wait
    }
}
