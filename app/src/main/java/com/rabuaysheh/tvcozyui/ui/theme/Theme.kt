package com.rabuaysheh.tvcozyui.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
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

/** Current accent (amber by default; Settings will let the family pick coral, sage or sky). */
val LocalAccent = compositionLocalOf { CozyColors.AccentAmber }

@Composable
fun CozyTheme(accent: Color = CozyColors.AccentAmber, content: @Composable () -> Unit) {
    val scale = LocalConfiguration.current.screenWidthDp / DESIGN_WIDTH_PX
    CompositionLocalProvider(
        LocalDesignScale provides scale,
        LocalAccent provides accent,
        // Overall layout is LTR (English UI); Arabic pieces set RTL in their own composables.
        LocalLayoutDirection provides LayoutDirection.Ltr,
    ) {
        MaterialTheme(
            colorScheme = darkColorScheme(
                primary = accent,
                onPrimary = CozyColors.AccentInk,
                background = CozyColors.Background,
                onBackground = CozyColors.Text,
                surface = CozyColors.Surface,
                onSurface = CozyColors.Text,
                border = accent,
            ),
        ) {
            // A clean base text style instead of Material's bodyLarge, whose 0.5 sp letter-spacing and
            // 24 sp line height made our text wider and taller than the hi-fi. With no line height set,
            // text takes the font's own metrics, like CSS "line-height: normal". Where we do set one,
            // it's applied whole and centred, like CSS. Sub-pixel glyph positions keep widths exact.
            CompositionLocalProvider(
                LocalTextStyle provides TextStyle(
                    textMotion = TextMotion.Animated,
                    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
                ),
                content = content,
            )
        }
    }
}
