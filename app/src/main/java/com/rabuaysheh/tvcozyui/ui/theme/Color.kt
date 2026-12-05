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
 * blur on Android 11). Without a photo the glowing backdrop shows instead. 0.9.2: these two are the
 * Earthy brown theme; the other themes are made from them (see [CozyPalettes.themed]).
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
    /** 0.9.2: the darkening over the blurred photo background (colour and strength), tinted per theme. */
    val photoShade: Color = Color(0xFF140E0A).copy(alpha = 0.45f),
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
    /** 0.9.2: each theme has one ring colour; Earthy brown keeps the handoff's amber. */
    private val handoffAccents = listOf(Color(0xFFF2B66D))
    private val handoffAccentNames = listOf("Amber")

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

    /** 0.9.2 themes (mock https://claude.ai/artifact/6b3MMV1WU8YVejBr6o49eG): each has a day and a night look. */
    private val Themes: Map<CozyThemeId, Pair<CozyPalette, CozyPalette>> = mapOf(
        CozyThemeId.EARTHY to (Day to Night),
        CozyThemeId.SKY to (
            themed(Day, 0xFF4F6B85, listOf(0xFF7FA8CC, 0xFF9DB8CF, 0xFFC9B27A, 0xFF5E7FA0), Color(0xFF284868).copy(alpha = 0.30f),
                panel = 0xFF2C4A66, text = 0xFFF4F9FF, muted = 0xFFD9E8F6, faint = 0xFFC4D6E8, ring = 0xFF9FD3FF, top = 0xFFFFE08A,
                edge = Color(0xFFEBF5FF).copy(alpha = 0.30f), shade = Color(0xFF16283E).copy(alpha = 0.40f), name = "Sky") to
                themed(Night, 0xFF101C2B, listOf(0xFF1F3A5C, 0xFF14233A, 0xFF3D5F86, 0xFF22486A), Color(0xFF101E32).copy(alpha = 0.46f),
                    panel = 0xFF152538, text = 0xFFEEF5FC, muted = 0xFFC9DCEE, faint = 0xFFAFC4DA, ring = 0xFF8EC5F0, top = 0xFFFFD98A,
                    edge = Color(0xFFDCEBFA).copy(alpha = 0.18f), shade = Color(0xFF0A1424).copy(alpha = 0.50f), name = "Sky")
            ),
        CozyThemeId.FOREST to (
            themed(Day, 0xFF4C5E4E, listOf(0xFF7E9F6E, 0xFF9AB08A, 0xFFB59A5E, 0xFF5C7A4A), Color(0xFF2E4634).copy(alpha = 0.30f),
                panel = 0xFF34503C, text = 0xFFF6FBF2, muted = 0xFFDCE9D4, faint = 0xFFC6D8BC, ring = 0xFFB5DA96, top = 0xFFF0CF7A,
                edge = Color(0xFFF0F8EB).copy(alpha = 0.28f), shade = Color(0xFF18261C).copy(alpha = 0.40f), name = "Moss") to
                themed(Night, 0xFF121C16, listOf(0xFF24402C, 0xFF16261C, 0xFF4E6A3A, 0xFF2C4A30), Color(0xFF14221A).copy(alpha = 0.46f),
                    panel = 0xFF1C2B22, text = 0xFFEEF4EA, muted = 0xFFCFDEC6, faint = 0xFFB4C8AA, ring = 0xFFA9D18E, top = 0xFFE8C872,
                    edge = Color(0xFFE6F2E1).copy(alpha = 0.16f), shade = Color(0xFF0A140E).copy(alpha = 0.50f), name = "Moss")
            ),
        CozyThemeId.PINK to (
            themed(Day, 0xFF6E5260, listOf(0xFFC48AA0, 0xFFB89AAE, 0xFFD0A07E, 0xFF8E5E72), Color(0xFF6E3C50).copy(alpha = 0.28f),
                panel = 0xFF6A3E52, text = 0xFFFFF6F8, muted = 0xFFF6DDE5, faint = 0xFFE6C6D2, ring = 0xFFF7B3C8, top = 0xFFFFCBA8,
                edge = Color(0xFFFFF0F5).copy(alpha = 0.30f), shade = Color(0xFF3C202C).copy(alpha = 0.38f), name = "Blush") to
                themed(Night, 0xFF221218, listOf(0xFF4A2234, 0xFF2A1624, 0xFF6E3A4A, 0xFF4A2A3A), Color(0xFF301824).copy(alpha = 0.46f),
                    panel = 0xFF3A2230, text = 0xFFFFF0F4, muted = 0xFFEED3DC, faint = 0xFFD8B8C4, ring = 0xFFF4A6BE, top = 0xFFFFC7A8,
                    edge = Color(0xFFFFE6EE).copy(alpha = 0.16f), shade = Color(0xFF1E0E16).copy(alpha = 0.50f), name = "Blush")
            ),
        CozyThemeId.PETRA to (
            themed(Day, 0xFF7A5048, listOf(0xFFC98A74, 0xFFB88A80, 0xFFD6A878, 0xFF9A5A4E), Color(0xFF965246).copy(alpha = 0.28f),
                panel = 0xFF7A4238, text = 0xFFFFF6F0, muted = 0xFFF4DCD2, faint = 0xFFE2C4B8, ring = 0xFF86D8CC, top = 0xFFF6D9A0,
                edge = Color(0xFFFFF0E8).copy(alpha = 0.30f), shade = Color(0xFF4E2824).copy(alpha = 0.38f), name = "Dead Sea") to
                themed(Night, 0xFF1E0C12, listOf(0xFF4E1E2A, 0xFF2A121C, 0xFF6A3A34, 0xFF1E4A4A), Color(0xFF34161E).copy(alpha = 0.48f),
                    panel = 0xFF3A1C24, text = 0xFFFCEFEA, muted = 0xFFE8CFC8, faint = 0xFFD2B4AC, ring = 0xFF7FD1C7, top = 0xFFF2D49A,
                    edge = Color(0xFFFFE2DA).copy(alpha = 0.16f), shade = Color(0xFF1E0C12).copy(alpha = 0.52f), name = "Dead Sea")
            ),
        CozyThemeId.AMMAN to (
            themed(Day, 0xFF5E6248, listOf(0xFFA8AE84, 0xFFC4C2A6, 0xFFCDBE8C, 0xFF6E7A4A), Color(0xFF5C643E).copy(alpha = 0.28f),
                panel = 0xFF4E5636, text = 0xFFFCFBF4, muted = 0xFFE6E6D2, faint = 0xFFD0D0BA, ring = 0xFFE4DCC0, top = 0xFFB9D98A,
                edge = Color(0xFFFAF8EC).copy(alpha = 0.32f), shade = Color(0xFF303422).copy(alpha = 0.38f), name = "Limestone") to
                themed(Night, 0xFF0C0C0C, listOf(0xFF222222, 0xFF161616, 0xFF3A1A1A, 0xFF14301E), Color(0xFF121212).copy(alpha = 0.52f),
                    panel = 0xFF161616, text = 0xFFF7F7F4, muted = 0xFFD6D6D0, faint = 0xFFBCBCB6, ring = 0xFFE2534F, top = 0xFF6CC28A,
                    edge = Color(0xFFFFFFFF).copy(alpha = 0.16f), shade = Color(0xFF080808).copy(alpha = 0.55f), name = "Flag red")
            ),
    )

    /**
     * A theme's look from the Earthy one ([base], same look), with the colours the mock picked. The rest
     * follows from them: lines and the hover surface from the text colour, ink and scrims from the panel.
     */
    private fun themed(
        base: CozyPalette,
        background: Long,
        glows: List<Long>,
        surface: Color,
        panel: Long,
        text: Long,
        muted: Long,
        faint: Long,
        ring: Long,
        top: Long,
        edge: Color,
        shade: Color,
        name: String,
    ): CozyPalette {
        val day = base.look == Look.DAY
        val txt = Color(text)
        val pan = Color(panel)
        return base.copy(
            background = Color(background),
            glows = base.glows.mapIndexed { i, g -> g.copy(color = Color(glows[i])) },
            surface = surface,
            surface2 = txt.copy(alpha = if (day) 0.16f else 0.14f),
            panel = pan,
            photoBg = lerp(pan, Color.Black, 0.25f),
            line = txt.copy(alpha = if (day) 0.30f else 0.24f),
            text = txt,
            textMuted = Color(muted),
            textFaint = Color(faint),
            accentInk = lerp(pan, Color.Black, 0.45f),
            scrim = lerp(pan, Color.Black, 0.5f).copy(alpha = if (day) 0.43f else 0.55f),
            top = Color(top),
            tileText = txt,
            strip = txt.copy(alpha = if (day) 0.10f else 0.08f),
            glassEdge = edge,
            glassEdgeTop = edge.copy(alpha = (edge.alpha * 1.7f).coerceAtMost(0.5f)),
            accents = listOf(Color(ring)),
            accentNames = listOf(name),
            photoShade = shade,
        )
    }

    fun day(theme: CozyThemeId): CozyPalette = Themes.getValue(theme).first
    fun night(theme: CozyThemeId): CozyPalette = Themes.getValue(theme).second

    fun of(look: Look, theme: CozyThemeId = CozyThemeId.EARTHY): CozyPalette =
        if (look == Look.DAY) day(theme) else night(theme)

    /** In-between colours for the ~1 s switch at Maghrib and sunrise ([t] 0 = night, 1 = day). */
    fun between(t: Float, theme: CozyThemeId = CozyThemeId.EARTHY): CozyPalette {
        val n = night(theme)
        val d = day(theme)
        if (t <= 0f) return n
        if (t >= 1f) return d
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
            photoShade = c(n.photoShade, d.photoShade),
        )
    }
}

/**
 * 0.9.2 app themes (Settings → Theme). Stored by [name]; unknown names fall back to [EARTHY].
 * Only colours change: same layout, same sizes, no shadows.
 */
enum class CozyThemeId(val english: String, val arabic: String) {
    EARTHY("Earthy brown", "بنّي ترابي"),
    SKY("Sky blue", "أزرق سماوي"),
    FOREST("Forest green", "أخضر الغابة"),
    PINK("Family pink", "وردي عائلي"),
    PETRA("Petra rose", "وردة البتراء"),
    AMMAN("Amman olive", "زيتون عمّان");

    companion object {
        fun fromName(name: String?): CozyThemeId = entries.firstOrNull { it.name == name } ?: EARTHY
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

    @Composable @ReadOnlyComposable
    fun tintFor(appName: String): Color = LocalPalette.current.tintFor(appName)
}
