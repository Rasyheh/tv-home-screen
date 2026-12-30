package com.rabuaysheh.tvcozyui.ui.theme

import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.TextUnit
import com.rabuaysheh.tvcozyui.R

/** Nunito (Latin) is one variable font file; each weight the hi-fi uses is a named instance of it (300: the calendar's big day number). */
val Nunito = FontFamily(
    listOf(300, 400, 600, 700, 800, 900).map { w ->
        Font(
            resId = R.font.nunito,
            weight = FontWeight(w),
            variationSettings = FontVariation.Settings(FontVariation.weight(w)),
        )
    },
)

/** Tajawal (Arabic), static weights 400/500/700/800. */
val Tajawal = FontFamily(
    Font(R.font.tajawal_regular, FontWeight.Normal),
    Font(R.font.tajawal_medium, FontWeight.Medium),
    Font(R.font.tajawal_bold, FontWeight.Bold),
    Font(R.font.tajawal_extrabold, FontWeight.ExtraBold),
)

/**
 * Tajawal's dots and marks reach far above its ascent (yMax 1065 vs ascent 643 per 1000), so with the
 * default (no font padding) or a tight line height they were cut off at the top, e.g. the dots of ش in
 * العشاء on the TV. Arabic text keeps the font's full padding and its natural line height.
 */
@Suppress("DEPRECATION")
fun TextStyle.arabicSafe(): TextStyle = copy(
    platformStyle = PlatformTextStyle(includeFontPadding = true),
    lineHeight = TextUnit.Unspecified,
    textDirection = TextDirection.Rtl,
)
