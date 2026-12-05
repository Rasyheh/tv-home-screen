package com.rabuaysheh.tvcozyui.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextMotion
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme
import com.rabuaysheh.tvcozyui.prayer.Look

/** Current focus-ring accent: the theme's ring colour in the current look. */
val LocalAccent = compositionLocalOf { CozyPalettes.Night.accents[0] }

/** 0.9.2: the chosen theme, for things drawn once per theme (the glowing backdrop). */
val LocalThemeId = compositionLocalOf { CozyThemeId.EARTHY }

/** 0 = night, 1 = day, in between during the switch (the backdrop crossfades with it). */
val LocalLookProgress = compositionLocalOf { 0f }

/** How long the day/night switch at Maghrib and sunrise takes (the mock's .9 s). */
const val LOOK_SWITCH_MS = 900

/**
 * [look] picks Glass Day or Glass Night; a change crossfades every colour over [LOOK_SWITCH_MS].
 * [theme] is the Settings theme (0.9.2); it brings its own day and night colours and ring.
 */
@Composable
fun CozyTheme(
    look: Look = Look.NIGHT,
    theme: CozyThemeId = CozyThemeId.EARTHY,
    animate: Boolean = true,
    content: @Composable () -> Unit,
) {
    val scale = LocalConfiguration.current.screenWidthDp / DESIGN_WIDTH_PX
    val t by animateFloatAsState(
        targetValue = if (look == Look.DAY) 1f else 0f,
        animationSpec = if (animate) tween(LOOK_SWITCH_MS, easing = CozyEasing) else tween(0),
        label = "look",
    )
    val palette = remember(t, theme) { CozyPalettes.between(t, theme) }
    val accent: Color = palette.accent(0)
    CompositionLocalProvider(
        LocalDesignScale provides scale,
        LocalPalette provides palette,
        LocalLookProgress provides t,
        LocalAccent provides accent,
        LocalThemeId provides theme,
        // Overall layout is LTR (English UI); Arabic pieces set RTL in their own composables.
        LocalLayoutDirection provides LayoutDirection.Ltr,
    ) {
        // 0.8.1: both looks are glass over a photo with light text, so both use the dark scheme.
        val scheme = darkColorScheme(
            primary = accent, onPrimary = palette.accentInk, background = palette.background,
            onBackground = palette.text, surface = palette.panel, onSurface = palette.text, border = accent,
        )
        MaterialTheme(colorScheme = scheme) {
            // A clean base text style instead of Material's bodyLarge, whose 0.5 sp letter-spacing and
            // 24 sp line height made our text wider and taller than the hi-fi. With no line height set,
            // text takes the font's own metrics, like CSS "line-height: normal". Where we do set one,
            // it's applied whole and centred, like CSS. Sub-pixel glyph positions keep widths exact.
            CompositionLocalProvider(
                LocalTextStyle provides TextStyle(
                    color = palette.text,
                    textMotion = TextMotion.Animated,
                    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
                ),
                content = content,
            )
        }
    }
}
