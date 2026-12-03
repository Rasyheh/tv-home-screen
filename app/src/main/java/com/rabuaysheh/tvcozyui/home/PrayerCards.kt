package com.rabuaysheh.tvcozyui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.Text
import com.rabuaysheh.tvcozyui.prayer.Countdown
import com.rabuaysheh.tvcozyui.prayer.Prayer
import com.rabuaysheh.tvcozyui.prayer.RowPrayer
import com.rabuaysheh.tvcozyui.prayer.RowState
import com.rabuaysheh.tvcozyui.ui.components.glass
import com.rabuaysheh.tvcozyui.ui.theme.CozyColors
import com.rabuaysheh.tvcozyui.ui.theme.CozyIcons
import com.rabuaysheh.tvcozyui.ui.theme.LocalAccent
import com.rabuaysheh.tvcozyui.ui.theme.LocalLookProgress
import com.rabuaysheh.tvcozyui.ui.theme.LocalPalette
import com.rabuaysheh.tvcozyui.ui.theme.arabicSafe
import com.rabuaysheh.tvcozyui.ui.theme.Nunito
import com.rabuaysheh.tvcozyui.ui.theme.Tajawal
import com.rabuaysheh.tvcozyui.ui.theme.px
import com.rabuaysheh.tvcozyui.ui.theme.tx

private const val TABULAR = "tnum"
private const val ROW_H = 300
private const val GAP = 20
/** The hero is as wide as its content (Rasheed: no empty right side), but never narrower than this. */
private const val HERO_MIN_W = 360

/**
 * How see-through the prayer cards are (Rasheed, 0.8.2: show the family photo behind them, as on the
 * hi-fi). Tune here: the tint's alpha at night and by day, and how much of the blurred photo copy is
 * drawn under the tint (0 = none, the sharp photo shows; 1 = fully frosted like the other glass).
 */
object PrayerGlass {
    const val NIGHT_TINT = 0.25f
    const val DAY_TINT = 0.18f
    const val BLUR_ALPHA = 0.35f
    /** The hi-fi's `.sh` text shadow (0 2px 14px black 55%), so text stays readable over the photo. */
    const val TEXT_SHADOW_ALPHA = 0.55f
    const val TEXT_SHADOW_BLUR = 14
    const val TEXT_SHADOW_Y = 2
}

/** The prayer cards' tint: the look's glass colour at [PrayerGlass]'s lighter alpha. */
@Composable
private fun prayerTint(): Color {
    val t = LocalLookProgress.current
    val a = PrayerGlass.NIGHT_TINT + (PrayerGlass.DAY_TINT - PrayerGlass.NIGHT_TINT) * t
    return LocalPalette.current.surface.copy(alpha = a)
}

@Composable
private fun Modifier.prayerGlass(shape: Shape): Modifier =
    glass(shape, fill = prayerTint(), frosted = true, photoAlpha = PrayerGlass.BLUR_ALPHA)

/**
 * v2 prayer row (hi-fi "Main"), 300 px tall, right to left Fajr → Isha, 20 px apart. The current
 * prayer is the hero card in its own place, as wide as its content (0.8.2); the next one is tagged "Next" and counts down
 * (Rasheed: the countdown sits on the upcoming prayer); earlier ones are faded. Not focusable.
 * All times come from :prayer's [com.rabuaysheh.tvcozyui.prayer.PrayerRow].
 */
@Composable
fun PrayerCards(row: List<RowPrayer>, alerts: Set<Prayer>, modifier: Modifier = Modifier) {
    val shadow = Shadow(
        color = Color.Black.copy(alpha = PrayerGlass.TEXT_SHADOW_ALPHA),
        offset = Offset(0f, with(LocalDensity.current) { PrayerGlass.TEXT_SHADOW_Y.px.toPx() }),
        blurRadius = with(LocalDensity.current) { PrayerGlass.TEXT_SHADOW_BLUR.px.toPx() },
    )
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalTextStyle provides LocalTextStyle.current.copy(shadow = shadow),
    ) {
        Row(
            modifier = modifier.fillMaxWidth().height(ROW_H.px),
            horizontalArrangement = Arrangement.spacedBy(GAP.px),
        ) {
            row.forEach { p ->
                // Each card lays out left to right inside; only the row runs right to left.
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    if (p.state == RowState.NOW) {
                        HeroCard(
                            p,
                            alertOn = p.prayer in alerts,
                            modifier = Modifier.width(IntrinsicSize.Max).widthIn(min = HERO_MIN_W.px).fillMaxHeight(),
                        )
                    } else {
                        SmallCard(p, Modifier.weight(1f).fillMaxHeight())
                    }
                }
            }
        }
    }
}

/** The current prayer: Now · الآن, the big Arabic name, "Maghrib · 5:04 PM", and the method line. */
@Composable
private fun HeroCard(p: RowPrayer, alertOn: Boolean, modifier: Modifier) {
    val accent = LocalAccent.current
    val shape = RoundedCornerShape(32.px)
    val time = p.time.toLocalTime()
    Column(
        modifier = modifier
            .prayerGlass(shape)
            // The hi-fi's 3 px accent ring, inside the card.
            .border(3.px, accent, shape)
            .padding(horizontal = 34.px, vertical = 28.px)
            .semantics { contentDescription = "Now: ${p.english}, ${HomeFormat.clock(time)} ${HomeFormat.amPm(time)}" },
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "NOW",
                fontFamily = Nunito,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.tx,
                letterSpacing = 2.5.tx,
                color = accent,
            )
            ArabicText("الآن", 22, FontWeight.Bold, accent)
        }
        Column {
            ArabicText(p.arabic, 92, FontWeight.ExtraBold, CozyColors.Text)
            Text(
                text = "${p.english} · ${HomeFormat.clock(time)} ${HomeFormat.amPm(time)}",
                fontFamily = Nunito,
                fontWeight = FontWeight.Bold,
                fontSize = 26.tx,
                color = CozyColors.TextMuted,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(CozyIcons.Crescent, contentDescription = null, modifier = Modifier.size(20.px), colorFilter = ColorFilter.tint(CozyColors.TextFaint))
            Text(
                text = "Umm al-Qura · Riyadh · alert ${if (alertOn) "on" else "off"}",
                modifier = Modifier.padding(start = 10.px),
                fontFamily = Nunito,
                fontWeight = FontWeight.Bold,
                fontSize = 18.tx,
                color = CozyColors.TextFaint,
            )
        }
    }
}

/** Any other prayer: tag, Arabic and English names, time; the next one adds its countdown. */
@Composable
private fun SmallCard(p: RowPrayer, modifier: Modifier) {
    val shape = RoundedCornerShape(28.px)
    val time = p.time.toLocalTime()
    val next = p.state == RowState.NEXT
    Column(
        modifier = modifier
            .graphicsLayer { alpha = if (p.state == RowState.DONE) DONE_ALPHA else 1f }
            .prayerGlass(shape)
            .padding(horizontal = 18.px, vertical = 26.px),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(Modifier.height(30.px), contentAlignment = Alignment.Center) {
            val tag = when (p.state) {
                RowState.NEXT -> "NEXT"
                RowState.DONE -> "DONE"
                else -> null
            }
            if (tag != null) {
                Text(
                    text = tag,
                    fontFamily = Nunito,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.tx,
                    letterSpacing = 1.5.tx,
                    color = if (next) CozyColors.Text else DONE_TAG,
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            ArabicText(p.arabic, 40, FontWeight.Bold, CozyColors.Text)
            Text(
                text = p.english,
                modifier = Modifier.padding(top = 4.px),
                fontFamily = Nunito,
                fontWeight = FontWeight.Bold,
                fontSize = 20.tx,
                color = CozyColors.TextFaint,
            )
        }
        Row {
            Text(
                text = HomeFormat.clock(time),
                modifier = Modifier.alignByBaseline(),
                fontFamily = Nunito,
                fontWeight = FontWeight.Black,
                fontSize = 44.tx,
                letterSpacing = (-0.5).tx,
                color = CozyColors.Text,
                style = LocalTextStyle.current.copy(fontFeatureSettings = TABULAR),
            )
            Text(
                text = HomeFormat.amPm(time),
                modifier = Modifier.alignByBaseline().padding(start = 5.px),
                fontFamily = Nunito,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 20.tx,
                color = CozyColors.TextFaint,
            )
        }
        val remaining = p.remaining
        if (next && remaining != null) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "in ${Countdown.english(remaining)}",
                    fontFamily = Nunito,
                    fontWeight = FontWeight.Black,
                    fontSize = 24.tx,
                    color = LocalAccent.current,
                    textAlign = TextAlign.Center,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = TABULAR),
                )
                ArabicText(Countdown.format(remaining), 20, FontWeight.Bold, CozyColors.TextMuted)
            }
        }
    }
}

/** Arabic text in its own right-to-left composable (Tajawal, with room for its dots: [arabicSafe]). */
@Composable
private fun ArabicText(text: String, size: Int, weight: FontWeight, color: Color) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Text(
            text = text,
            fontFamily = Tajawal,
            fontWeight = weight,
            fontSize = size.tx,
            color = color,
            style = LocalTextStyle.current.arabicSafe(),
        )
    }
}

/** Earlier prayers at 55% (hi-fi). */
private const val DONE_ALPHA = 0.55f
/** The hi-fi's "Done" tag colour (#A08C78). */
private val DONE_TAG = Color(0xFFA08C78)
