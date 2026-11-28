package com.rabuaysheh.tvcozyui.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The hi-fi is drawn at 1920×1080 px. These helpers turn "hi-fi px" into dp/sp for the real screen,
 * so code can say `48.px` / `48.tx` and match the design 1:1 (on the TV: 1920 px = 960 dp, so 1 px = 0.5 dp).
 * Text ignores the user's font-scale setting so the layout matches the design exactly.
 */
val LocalDesignScale = compositionLocalOf { 0.5f }

const val DESIGN_WIDTH_PX = 1920f

val Int.px: Dp
    @Composable @ReadOnlyComposable
    get() = (this * LocalDesignScale.current).dp

val Int.tx: TextUnit
    @Composable @ReadOnlyComposable
    get() = (this * LocalDesignScale.current / LocalDensity.current.fontScale).sp

/** Safe area from HANDOFF §4 (≈5% overscan). */
object SafeArea {
    const val TOP = 54
    const val SIDES = 96
    const val BOTTOM = 48
}

/** Focus state from the hi-fi: 5 px accent ring, scale 1.08 (round buttons 1.10). */
object Focus {
    const val RING_PX = 5
    const val SCALE = 1.08f
    const val ROUND_BUTTON_SCALE = 1.10f
}
