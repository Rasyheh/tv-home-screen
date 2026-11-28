package com.rabuaysheh.tvcozyui.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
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
            // TextMotion.Animated = sub-pixel glyph positions, so small text keeps the browser's widths
            // (at 0.5 dp per hi-fi px, whole-pixel advances made 20 px text ~8% too wide).
            // Line heights are applied whole, centred, like CSS.
            CompositionLocalProvider(
                LocalTextStyle provides LocalTextStyle.current.copy(
                    textMotion = TextMotion.Animated,
                    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
                ),
                content = content,
            )
        }
    }
}
