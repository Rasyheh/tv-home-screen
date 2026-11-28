package com.rabuaysheh.tvcozyui.ui.theme

import androidx.compose.ui.graphics.Color

/** Colour tokens, exactly as HANDOFF §4 / the hi-fi. */
object CozyColors {
    val Background = Color(0xFF231B16)
    val Surface = Color(0xFF33281F)
    val Surface2 = Color(0xFF3A2D24)
    val Panel = Color(0xFF2B211B)
    val PhotoBg = Color(0xFF2A1F18)
    val Line = Color(0xFF4A3A2E)
    val Text = Color(0xFFF6EBDD)
    val TextMuted = Color(0xFFC9B8A3)
    val TextFaint = Color(0xFFA08C78)
    val AccentInk = Color(0xFF231B16)
    val Danger = Color(0xFFF0A08C)
    /** `--ok` in the settings mock: the "connected" dot. */
    val Ok = Color(0xFF9CC5A1)

    /** Scrim behind menus: rgba(10,7,5,.55). */
    val Scrim = Color(0x8C0A0705)

    val AccentAmber = Color(0xFFF2B66D)
    val AccentCoral = Color(0xFFE8957A)
    val AccentSage = Color(0xFF9CC5A1)
    val AccentSky = Color(0xFFA8C4E0)
    val AccentOptions = listOf(AccentAmber, AccentCoral, AccentSage, AccentSky)

    /** Tile tints for apps without a banner, picked by (sum of the name's char codes) mod 7. */
    val TileTints = listOf(
        Color(0xFF7A3B2E), Color(0xFF5A2E33), Color(0xFF2F4F5A), Color(0xFF3E4A6B),
        Color(0xFF4A5D3A), Color(0xFF6B4E2E), Color(0xFF5A3D57),
    )

    fun tintFor(appName: String): Color = TileTints[appName.sumOf { it.code } % TileTints.size]
}
