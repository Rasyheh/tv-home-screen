package com.rabuaysheh.tvcozyui.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.rabuaysheh.tvcozyui.R

/** Nunito (Latin) is one variable font file; each weight the hi-fi uses is a named instance of it. */
val Nunito = FontFamily(
    listOf(400, 600, 700, 800, 900).map { w ->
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
