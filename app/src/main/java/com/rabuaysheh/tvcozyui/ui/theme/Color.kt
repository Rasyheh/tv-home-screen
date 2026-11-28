package com.rabuaysheh.tvcozyui.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.rabuaysheh.tvcozyui.prayer.Look

/**
 * v2 colour set: Glass Day (Morning Linen colours) and Glass Night, from the themes mock
 * (design/themes/cozy-home-themes.html). Glass = see-through fills over the glowing backdrop; there is no
 * real blur on Android 11, and none is needed because the backdrop itself has no detail.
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
    // Both looks list their glows in CSS order (first one on top), as in the themes mock.
    val Night = CozyPalette(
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
        panel = Color(0xF21E1640),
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

    val Day = CozyPalette(
        look = Look.DAY,
        background = Color(0xFFFBF7F0),
        glows = listOf(
            Glow(Color(0xFFFFD3BA), 0.12f, 0.18f, 0.55f, 0.60f),
            Glow(Color(0xFFDCCBFF), 0.88f, 0.12f, 0.45f, 0.55f),
            Glow(Color(0xFFFFE6A0), 0.72f, 0.95f, 0.55f, 0.55f),
            Glow(Color(0xFFBFEBDD), 0.08f, 0.98f, 0.50f, 0.50f),
        ),
        surface = Color.White.copy(alpha = 0.55f),
        surface2 = Color.White.copy(alpha = 0.78f),
        panel = Color(0xF7FFFDF9),
        photoBg = Color(0xFFE8DED0),
        line = Color(0x3D785A3C),
        text = Color(0xFF2A211B),
        textMuted = Color(0xFF5E5044),
        textFaint = Color(0xFF85776A),
        accentInk = Color.White,
        danger = Color(0xFFB23A2A),
        ok = Color(0xFF2E7D4F),
        scrim = Color(0x403C2814),
        top = Color(0xFFC8502A),
        tileText = Color(0xFF2A211B),
        monoBg = Color.White.copy(alpha = 0.70f),
        strip = Color.White.copy(alpha = 0.50f),
        glassEdge = Color.White.copy(alpha = 0.85f),
        glassEdgeTop = Color.White,
        shadow = Color(0xFF5A3C1E).copy(alpha = 0.16f),
        tints = listOf(
            Color(0xFFF9CDB8), Color(0xFFF6BFD0), Color(0xFFCBD9F6), Color(0xFFCDEBD5),
            Color(0xFFF8E1A1), Color(0xFFDDCDF4), Color(0xFFC2E6E8),
        ),
        tintAlpha = 0.72f,
        accents = listOf(Color(0xFFC8502A), Color(0xFF1F7A8C), Color(0xFF7A4FC4), Color(0xFFB0326A)),
        accentNames = listOf("Terracotta", "Teal", "Plum", "Berry"),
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
