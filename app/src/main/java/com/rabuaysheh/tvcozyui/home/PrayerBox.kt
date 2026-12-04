package com.rabuaysheh.tvcozyui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.em
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.Text
import com.rabuaysheh.tvcozyui.photos.FrameMath
import com.rabuaysheh.tvcozyui.prayer.PrayerBox
import com.rabuaysheh.tvcozyui.prayer.RowPrayer
import com.rabuaysheh.tvcozyui.prayer.RowState
import com.rabuaysheh.tvcozyui.ui.components.glass
import com.rabuaysheh.tvcozyui.ui.theme.CozyColors
import com.rabuaysheh.tvcozyui.ui.theme.LocalAccent
import com.rabuaysheh.tvcozyui.ui.theme.Nunito
import com.rabuaysheh.tvcozyui.ui.theme.Tajawal
import com.rabuaysheh.tvcozyui.ui.theme.arabicSafe
import com.rabuaysheh.tvcozyui.ui.theme.px
import com.rabuaysheh.tvcozyui.ui.theme.tx

private const val TABULAR = "tnum"

/**
 * 0.9.0 prayer box (mock Option B), in the 567×340 slot right of the photo. Glass card, padding 16,
 * gap 14. Left: a 220 px accent-tinted card, centred, split 1/3 : 2/3 — the current prayer on top
 * (NOW · الآن), the next one below, large, with its countdown. Right: five slim rows, Fajr at the top
 * to Isha at the bottom (time left, Arabic name right): the current row outlined, the next one lightly
 * filled, earlier ones at 55%. All times and states come from :prayer's [PrayerBox]. Not focusable.
 */
@Composable
fun PrayerBoxCard(box: PrayerBox, modifier: Modifier = Modifier) {
    val now = box.now
    val next = box.next
    val description = "Now ${now.english} ${HomeFormat.clock(now.time.toLocalTime())}. " +
        "Next ${next.english} ${HomeFormat.clock(next.time.toLocalTime())}, ${box.countdown}"
    Row(
        modifier = modifier
            .glass(RoundedCornerShape(FrameMath.RADIUS.px))
            .padding(16.px)
            .semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(14.px),
    ) {
        NowNextCard(box, Modifier.width(220.px).fillMaxHeight())
        Column(
            modifier = Modifier.weight(1f).fillMaxHeight().padding(vertical = 4.px),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            box.rows.forEach { SlimRow(it) }
        }
    }
}

/** The accent card: accent at 20% with a 2 px accent ring inside, no shadow; everything centred. */
@Composable
private fun NowNextCard(box: PrayerBox, modifier: Modifier) {
    val accent = LocalAccent.current
    val shape = RoundedCornerShape(20.px)
    Column(
        modifier = modifier
            .background(accent.copy(alpha = 0.20f), shape)
            .border(2.px, accent, shape)
            .padding(start = 18.px, end = 18.px, top = 8.px, bottom = 16.px),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Top third: the current prayer.
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(bottom = 6.px),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Label("NOW", "الآن", 14, CozyColors.TextMuted)
            ArabicName(box.now.arabic, 28, FontWeight.ExtraBold, CozyColors.Text)
            Time(box.now, 22, FontWeight.ExtraBold, CozyColors.TextMuted)
        }
        Box(Modifier.fillMaxWidth().height(1.px).background(CozyColors.Line))
        // Bottom two thirds: the next prayer and how long until it.
        Column(
            modifier = Modifier.weight(2f).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Label("NEXT", "التالية", 15, accent)
            ArabicName(box.next.arabic, 48, FontWeight.ExtraBold, CozyColors.Text)
            Time(box.next, 34, FontWeight.Black, CozyColors.Text)
            ArabicName(box.countdown, 24, FontWeight.Bold, accent)
        }
    }
}

/** One of the five rows, 52 tall: time on the left (Latin, tabular), Arabic name on the right. */
@Composable
private fun SlimRow(p: RowPrayer) {
    val accent = LocalAccent.current
    val shape = RoundedCornerShape(14.px)
    val strong = p.state == RowState.NOW || p.state == RowState.NEXT
    val look = when (p.state) {
        RowState.NOW -> Modifier.border(2.px, accent.copy(alpha = 0.7f), shape)
        RowState.NEXT -> Modifier.background(CozyColors.Text.copy(alpha = 0.10f), shape)
        RowState.DONE -> Modifier.graphicsLayer { alpha = DONE_ALPHA }
        RowState.LATER -> Modifier
    }
    Row(
        modifier = Modifier.fillMaxWidth().height(52.px).then(look).padding(horizontal = 14.px),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Time(p, 26, if (strong) FontWeight.Black else FontWeight.ExtraBold, CozyColors.Text)
        ArabicName(p.arabic, 26, if (strong) FontWeight.ExtraBold else FontWeight.Bold, CozyColors.Text)
    }
}

/** "NOW · الآن": the English in Nunito (letter-spaced), the Arabic in Tajawal, one line. */
@Composable
private fun Label(english: String, arabic: String, size: Int, color: Color) {
    val spacing = 1.tx
    val text = buildAnnotatedString {
        withStyle(SpanStyle(letterSpacing = spacing)) { append("$english · ") }
        withStyle(SpanStyle(fontFamily = Tajawal)) { append(arabic) }
    }
    Text(
        text = text,
        fontFamily = Nunito,
        fontWeight = FontWeight.ExtraBold,
        fontSize = size.tx,
        lineHeight = 1.3.em,
        color = color,
        maxLines = 1,
    )
}

/** A prayer's time, 12-hour without AM/PM, Latin digits, tabular. */
@Composable
private fun Time(p: RowPrayer, size: Int, weight: FontWeight, color: Color) {
    Text(
        text = HomeFormat.clock(p.time.toLocalTime()),
        fontFamily = Nunito,
        fontWeight = weight,
        fontSize = size.tx,
        lineHeight = 1.15.em,
        color = color,
        maxLines = 1,
        style = LocalTextStyle.current.copy(fontFeatureSettings = TABULAR),
    )
}

/** Arabic text in its own right-to-left composable (Tajawal, with room for its dots: [arabicSafe]). */
@Composable
private fun ArabicName(text: String, size: Int, weight: FontWeight, color: Color) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Text(
            text = text,
            fontFamily = Tajawal,
            fontWeight = weight,
            fontSize = size.tx,
            color = color,
            maxLines = 1,
            textAlign = TextAlign.Center,
            style = LocalTextStyle.current.arabicSafe(),
        )
    }
}

/** Earlier prayers at 55% (hi-fi). */
private const val DONE_ALPHA = 0.55f
