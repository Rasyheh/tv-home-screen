package com.rabuaysheh.tvcozyui.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.rabuaysheh.tvcozyui.prayer.Look

/**
 * 0.8.1 colour set: Glass Night (v2 hi-fi dark glass) and Glass Day ("Light smoke"), both over the
 * full-screen family photo. Glass = see-through tint over a small pre-blurred copy of the photo (no live
 * blur on Android 11). Without a photo the glowing backdrop shows instead. The alert card keeps 0.7's colours.
 */
@Immutable
data class CozyPalette(
    val look: Look,
    /** Solid colour under the backdrop image (and behind everything until it's drawn). */
    val background: Color,
    /** The backdrop's colour glows: (colour, centre x, centre y, radius x, radius y), fractions of the screen. */
    val glows: List<Glow>,
    val surface: Color,
    val surface2: Color,
    /** Menus, toasts, Settings, Inputs, the prayer card: nearly solid so text stays crisp. */
    val panel: Color,
    val photoBg: Color,
    val line: Color,
    val text: Color,
    val textMuted: Color,
    val textFaint: Color,
    val accentInk: Color,
    val danger: Color,
    val ok: Color,
    val scrim: Color,
    /** Prayer pill, countdown and the photo kicker: gold at night, terracotta by day. */
    val top: Color,
    val tileText: Color,
    val monoBg: Color,
    /** The see-through band behind the prayer strip. */
    val strip: Color,
    /** The glass edge: a 1.5 px ring all round, brighter along the top. */
    val glassEdge: Color,
    val glassEdgeTop: Color,
    /** The soft resting shadow under glass cards (drawn outside the card only). */
    val shadow: Color,
    val tints: List<Color>,
    val tintAlpha: Float,
    val accents: List<Color>,
    val accentNames: List<String>,
) {
    fun tintFor(appName: String): Color = tints[appName.sumOf { it.code } % tints.size].copy(alpha = tintAlpha)
    fun accent(index: Int): Color = accents.getOrElse(index) { accents[0] }
}

@Immutable
data class Glow(val color: Color, val x: Float, val y: Float, val rx: Float, val ry: Float)

object CozyPalettes {
    // Glows: only seen when there's no photo (no USB drive, no photos); CSS order, first one on top.
    private val warmTints = listOf(
        Color(0xFF7A3B2E), Color(0xFF5A2E33), Color(0xFF2F4F5A), Color(0xFF3E4A6B),
        Color(0xFF4A5D3A), Color(0xFF6B4E2E), Color(0xFF5A3D57),
    )
    /** The handoff's accents, the same day and night (Settings slot 0–3). */
    private val handoffAccents = listOf(Color(0xFFF2B66D), Color(0xFFE8957A), Color(0xFF9CC5A1), Color(0xFFA8C4E0))
    private val handoffAccentNames = listOf("Amber", "Coral", "Sage", "Sky")

    /** 0.8.1 night: the v2 hi-fi's dark glass over the photo (DayLooks option A). */
    val Night = CozyPalette(
        look = Look.NIGHT,
        background = Color(0xFF231B16),
        glows = listOf(
            Glow(Color(0xFF4A2A3A), 0.12f, 0.18f, 0.55f, 0.60f),
            Glow(Color(0xFF1F1830), 0.88f, 0.12f, 0.45f, 0.55f),
            Glow(Color(0xFF9A5A3E), 0.72f, 0.95f, 0.55f, 0.55f),
            Glow(Color(0xFF6A3A2E), 0.08f, 0.98f, 0.50f, 0.50f),
        ),
        // rgba(35,27,22,.42)
        surface = Color(0xFF231B16).copy(alpha = 0.42f),
        surface2 = Color(0xFFF6EBDD).copy(alpha = 0.14f),
        panel = Color(0xFF2A201A),
        photoBg = Color(0xFF1B1511),
        line = Color(0xFFF6EBDD).copy(alpha = 0.24f),
        text = Color(0xFFF6EBDD),
        textMuted = Color(0xFFE6D6C2),
        textFaint = Color(0xFFCDBBA5),
        accentInk = Color(0xFF231B16),
        danger = Color(0xFFFFA494),
        ok = Color(0xFFA8D8B0),
        scrim = Color(0x8C140E0A),
        top = Color(0xFFF2B66D),
        tileText = Color(0xFFF6EBDD),
        monoBg = Color.Black.copy(alpha = 0.22f),
        strip = Color(0xFFF6EBDD).copy(alpha = 0.08f),
        // rgba(246,235,221,.16), a little brighter along the top
        glassEdge = Color(0xFFF6EBDD).copy(alpha = 0.16f),
        glassEdgeTop = Color(0xFFF6EBDD).copy(alpha = 0.30f),
        shadow = Color.Black.copy(alpha = 0.30f),
        tints = warmTints,
        tintAlpha = 1f,
        accents = handoffAccents,
        accentNames = handoffAccentNames,
    )

    /** 0.8.1 day: "Light smoke" (DayLooks option D, Rasheed 2026-12-03): airier dark glass, cream text. */
    val Day = CozyPalette(
        look = Look.DAY,
        background = Color(0xFF4E5A62),
        glows = listOf(
            Glow(Color(0xFF6F93B0), 0.12f, 0.18f, 0.55f, 0.60f),
            Glow(Color(0xFF8FA6B4), 0.88f, 0.12f, 0.45f, 0.55f),
            Glow(Color(0xFFA07E4E), 0.72f, 0.95f, 0.55f, 0.55f),
            Glow(Color(0xFF7E5C38), 0.08f, 0.98f, 0.50f, 0.50f),
        ),
        // rgba(58,46,38,.30)
        surface = Color(0xFF3A2E26).copy(alpha = 0.30f),
        surface2 = Color(0xFFFFF8EE).copy(alpha = 0.16f),
        panel = Color(0xFF3A2E26),
        photoBg = Color(0xFF2E241D),
        line = Color(0xFFFFF8EE).copy(alpha = 0.30f),
        text = Color(0xFFFFF8EE),
        textMuted = Color(0xFFF1E4D2),
        textFaint = Color(0xFFDCCDB9),
        accentInk = Color(0xFF2A211B),
        danger = Color(0xFFFFB0A0),
        ok = Color(0xFFB8E6C0),
        scrim = Color(0x6E1E1610),
        top = Color(0xFFF2B66D),
        tileText = Color(0xFFFFF8EE),
        monoBg = Color.Black.copy(alpha = 0.22f),
        strip = Color(0xFFFFF8EE).copy(alpha = 0.10f),
        // rgba(255,248,238,.28)
        glassEdge = Color(0xFFFFF8EE).copy(alpha = 0.28f),
        glassEdgeTop = Color(0xFFFFF8EE).copy(alpha = 0.45f),
        shadow = Color.Black.copy(alpha = 0.25f),
        tints = warmTints,
        tintAlpha = 1f,
        accents = handoffAccents,
        accentNames = handoffAccentNames,
    )

    /**
     * The prayer alert card's colours: 0.7's Glass Night, kept as it was ("same v1 card"), so the card
     * over YouTube or an HDMI input looks the same as before 0.8.1.
     */
    val AlertCard = CozyPalette(
        look = Look.NIGHT,
        background = Color(0xFF1A1433),
        glows = listOf(
            Glow(Color(0xFF6A3FD1), 0.12f, 0.18f, 0.55f, 0.60f),
            Glow(Color(0xFFD9467A), 0.88f, 0.12f, 0.45f, 0.55f),
            Glow(Color(0xFFE8913A), 0.72f, 0.95f, 0.55f, 0.55f),
            Glow(Color(0xFF1F8FA8), 0.08f, 0.98f, 0.50f, 0.50f),
        ),
        surface = Color.White.copy(alpha = 0.13f),
        surface2 = Color.White.copy(alpha = 0.20f),
        panel = Color(0xFF1E1640),
        photoBg = Color(0xFF231A48),
        line = Color.White.copy(alpha = 0.30f),
        text = Color.White,
        textMuted = Color(0xFFE2DAF7),
        textFaint = Color(0xFFB9AED6),
        accentInk = Color(0xFF1A1433),
        danger = Color(0xFFFF9CA8),
        ok = Color(0xFF7CF2DD),
        scrim = Color(0x8C0A051E),
        top = Color(0xFFFFD27A),
        tileText = Color.White,
        monoBg = Color.White.copy(alpha = 0.18f),
        strip = Color.White.copy(alpha = 0.10f),
        glassEdge = Color.White.copy(alpha = 0.26f),
        glassEdgeTop = Color.White.copy(alpha = 0.45f),
        shadow = Color(0xFF0A051E).copy(alpha = 0.38f),
        tints = listOf(
            Color(0xFFFF6B8B), Color(0xFF7C5CFF), Color(0xFF2EC4B6), Color(0xFFFF9F43),
            Color(0xFF3A86FF), Color(0xFFC04BD6), Color(0xFF22B07D),
        ),
        tintAlpha = 0.55f,
        accents = listOf(Color.White, Color(0xFFFFD27A), Color(0xFF7CF2DD), Color(0xFFFF9CC0)),
        accentNames = listOf("White", "Gold", "Aqua", "Rose"),
    )

    fun of(look: Look): CozyPalette = if (look == Look.DAY) Day else Night

    /** In-between colours for the ~1 s switch at Maghrib and sunrise ([t] 0 = night, 1 = day). */
    fun between(t: Float): CozyPalette {
        if (t <= 0f) return Night
        if (t >= 1f) return Day
        val n = Night
        val d = Day
        fun c(a: Color, b: Color) = lerp(a, b, t)
        return n.copy(
            look = if (t < 0.5f) Look.NIGHT else Look.DAY,
            background = c(n.background, d.background),
            surface = c(n.surface, d.surface), surface2 = c(n.surface2, d.surface2), panel = c(n.panel, d.panel),
            photoBg = c(n.photoBg, d.photoBg), line = c(n.line, d.line), text = c(n.text, d.text),
            textMuted = c(n.textMuted, d.textMuted), textFaint = c(n.textFaint, d.textFaint),
            accentInk = c(n.accentInk, d.accentInk), danger = c(n.danger, d.danger), ok = c(n.ok, d.ok),
            scrim = c(n.scrim, d.scrim), top = c(n.top, d.top), tileText = c(n.tileText, d.tileText),
            monoBg = c(n.monoBg, d.monoBg), strip = c(n.strip, d.strip), glassEdge = c(n.glassEdge, d.glassEdge),
            glassEdgeTop = c(n.glassEdgeTop, d.glassEdgeTop), shadow = c(n.shadow, d.shadow),
            tints = n.tints.zip(d.tints) { a, b -> c(a, b) },
            tintAlpha = n.tintAlpha + (d.tintAlpha - n.tintAlpha) * t,
            accents = n.accents.zip(d.accents) { a, b -> c(a, b) },
            accentNames = if (t < 0.5f) n.accentNames else d.accentNames,
        )
    }
}

val LocalPalette = staticCompositionLocalOf { CozyPalettes.Night }

/**
 * The current look's colours under the v1 names, so every screen keeps reading `CozyColors.Text` and
 * follows day/night. Composable getters: inside a draw lambda, read them into a val first.
 */
object CozyColors {
    val Background: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.background
    val Surface: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.surface
    val Surface2: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.surface2
    val Panel: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.panel
    val PhotoBg: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.photoBg
    val Line: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.line
    val Text: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.text
    val TextMuted: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.textMuted
    val TextFaint: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.textFaint
    val AccentInk: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.accentInk
    val Danger: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.danger
    val Ok: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.ok
    val Scrim: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.scrim
    val Top: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.top
    val TileText: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.tileText
    val MonoBg: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.monoBg
    val AccentOptions: List<Color> @Composable @ReadOnlyComposable get() = LocalPalette.current.accents
    val AccentNames: List<String> @Composable @ReadOnlyComposable get() = LocalPalette.current.accentNames

    @Composable @ReadOnlyComposable
    fun tintFor(appName: String): Color = LocalPalette.current.tintFor(appName)
}
