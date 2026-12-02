package com.rabuaysheh.tvcozyui.alert

import com.rabuaysheh.tvcozyui.ui.components.subtleShadow
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.tv.material3.Text
import com.rabuaysheh.tvcozyui.ui.components.cozyClickable
import com.rabuaysheh.tvcozyui.ui.components.cozyFocus
import com.rabuaysheh.tvcozyui.ui.components.outsideRing
import com.rabuaysheh.tvcozyui.ui.components.rememberInteraction
import com.rabuaysheh.tvcozyui.ui.theme.CozyColors
import com.rabuaysheh.tvcozyui.ui.theme.CozyEasing
import com.rabuaysheh.tvcozyui.ui.theme.CozyIcons
import com.rabuaysheh.tvcozyui.ui.theme.LocalAccent
import com.rabuaysheh.tvcozyui.ui.theme.Nunito
import com.rabuaysheh.tvcozyui.ui.theme.Tajawal
import com.rabuaysheh.tvcozyui.ui.theme.px
import com.rabuaysheh.tvcozyui.ui.theme.tx
import com.rabuaysheh.tvcozyui.prayer.AdhanCountdown
import android.os.SystemClock
import kotlin.math.ceil

/**
 * What the card shows. [playing] is set when the Adhan starts (by itself, or Play Adhan).
 * [adhanLengthMs] is 0 until the sound really starts; then the footer counts down to the Adhan's end.
 */
@Stable
class PrayerCardState(val title: String, val subtitle: String, val canPlayAdhan: Boolean) {
    var playing by mutableStateOf(false)
    var adhanLengthMs by mutableLongStateOf(0L)
        private set
    var adhanStartedAt = 0L
        private set

    fun adhanStarted(lengthMs: Long) {
        adhanStartedAt = SystemClock.uptimeMillis()
        adhanLengthMs = lengthMs
    }
}

/** Room around the card inside the overlay window, for its shadow and the slide-in (hi-fi px). */
const val CARD_MARGIN = 48

/** The card's outer edge (its 3 px ring included) sits on the 96 px safe-area lines, top and right. */
const val CARD_TOP = 96
const val CARD_END = 96

private const val HIDE_AFTER_S = 30
private const val RING = 3

/**
 * The hi-fi prayer alert (`.alert`): 660 px panel card, radius 34, 3 px accent ring, deep shadow,
 * slides in from the right. Crescent well + Arabic title + English subtitle, **Play Adhan** and
 * **Dismiss**, and a "Hides by itself in N s" footer with a shrinking accent bar. While the Adhan plays
 * the footer reads "Adhan ends in m:ss" and the bar runs for the Adhan's length (Rasheed, 2026-12-03).
 */
@Composable
fun PrayerCard(state: PrayerCardState, onPlay: () -> Unit, onDismiss: () -> Unit) {
    val accent = LocalAccent.current
    val shape = RoundedCornerShape(34.px)
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) { enter.animateTo(1f, tween(450, easing = CozyEasing)) }
    val slide = with(LocalDensity.current) { 40.px.toPx() }

    // Not playing: 30 s countdown, then the card hides. Playing (0.8.0): the bar refills, then counts down
    // the Adhan's own length once the sound starts; the card closes when the Adhan ends (AlertService).
    val left = remember { Animatable(1f) }
    LaunchedEffect(state.playing, state.adhanLengthMs) {
        val length = state.adhanLengthMs
        when {
            !state.playing -> {
                left.animateTo(0f, tween(HIDE_AFTER_S * 1000, easing = LinearEasing))
                onDismiss()
            }
            length <= 0 -> left.snapTo(1f)
            else -> {
                val remaining = (length - (SystemClock.uptimeMillis() - state.adhanStartedAt)).coerceIn(0, length)
                left.snapTo(remaining.toFloat() / length)
                left.animateTo(0f, tween(remaining.toInt(), easing = LinearEasing))
            }
        }
    }
    val seconds by remember { derivedStateOf { ceil(left.value * HIDE_AFTER_S).toInt() } }
    val adhanLeft by remember { derivedStateOf { AdhanCountdown.label((left.value * state.adhanLengthMs).toLong()) } }

    val playFocus = remember { FocusRequester() }
    val dismissFocus = remember { FocusRequester() }
    LaunchedEffect(state.playing) {
        withFrameNanos { }
        val target = if (state.canPlayAdhan && !state.playing) playFocus else dismissFocus
        runCatching { target.requestFocus() }
    }

    Box(Modifier.padding((CARD_MARGIN + RING).px)) {
        Column(
            Modifier
                .graphicsLayer {
                    alpha = enter.value
                    translationX = (1f - enter.value) * slide
                }
                .width(660.px)
                .subtleShadow(shape)
                .outsideRing(shape, accent, RING.px)
                .background(CozyColors.Panel, shape)
                .padding(start = 34.px, end = 34.px, top = 32.px, bottom = 26.px)
                .focusProperties { onExit = { cancelFocusChange() } }
                .focusGroup(),
            verticalArrangement = Arrangement.spacedBy(24.px),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(22.px), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(78.px).background(CozyColors.Surface2, CircleShape), contentAlignment = Alignment.Center) {
                    Image(CozyIcons.Crescent, null, Modifier.size(40.px), colorFilter = ColorFilter.tint(accent))
                }
                Column(Modifier.weight(1f)) {
                    // Arabic reads RTL in its own box, but sits on the left like the hi-fi (text-align:left).
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                            Text(
                                text = state.title,
                                fontFamily = Tajawal,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 34.tx,
                                color = CozyColors.Text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Text(
                        text = state.subtitle,
                        modifier = Modifier.padding(top = 2.px),
                        fontFamily = Nunito,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 22.tx,
                        color = CozyColors.TextMuted,
                        maxLines = 1,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(16.px)) {
                if (state.canPlayAdhan) {
                    CardButton(
                        label = if (state.playing) "Adhan playing" else "Play Adhan",
                        primary = true,
                        icon = if (state.playing) null else CozyIcons.Play,
                        equalizer = state.playing,
                        onClick = { if (!state.playing) onPlay() },
                        modifier = Modifier.weight(1f).focusRequester(playFocus),
                    )
                }
                CardButton(
                    label = "Dismiss",
                    primary = false,
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).focusRequester(dismissFocus),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(14.px), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = when {
                        !state.playing -> "Hides by itself in $seconds s"
                        state.adhanLengthMs > 0 -> "Adhan ends in $adhanLeft · then your show resumes"
                        else -> "Your show is paused · it resumes after the Adhan"
                    },
                    fontFamily = Nunito,
                    fontSize = 18.tx,
                    color = CozyColors.TextFaint,
                    maxLines = 1,
                )
                val radius = with(LocalDensity.current) { 3.px.toPx() }
                val track = CozyColors.Surface2
                Box(
                    Modifier
                        .weight(1f)
                        .height(5.px)
                        .drawBehind {
                            val r = CornerRadius(radius)
                            drawRoundRect(track, cornerRadius = r)
                            drawRoundRect(accent, size = Size(size.width * left.value, size.height), cornerRadius = r)
                        },
                )
            }
        }
    }
}

/** A 72 px pill button: accent fill (primary) or surface-2; focused = scale 1.04 + 4 px text-colour ring. */
@Composable
private fun CardButton(
    label: String,
    primary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
    icon: ImageVector? = null,
    equalizer: Boolean = false,
) {
    val interaction = rememberInteraction()
    val shape = RoundedCornerShape(36.px)
    val ink = if (primary) CozyColors.AccentInk else CozyColors.Text
    Row(
        modifier = modifier
            .height(72.px)
            .cozyFocus(interaction, shape, scale = 1.04f, ringColor = CozyColors.Text, ringWidth = 4.px, shadow = false)
            .background(if (primary) LocalAccent.current else CozyColors.Surface2, shape)
            .semantics { contentDescription = label }
            .cozyClickable(interaction, onClick),
        horizontalArrangement = Arrangement.spacedBy(12.px, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Image(icon, null, Modifier.size(26.px), colorFilter = ColorFilter.tint(ink))
        if (equalizer) Equalizer(ink)
        Text(text = label, fontFamily = Nunito, fontWeight = FontWeight.Black, fontSize = 24.tx, color = ink, maxLines = 1)
    }
}

/** Four 5 px bars bouncing 6 → 24 px every 0.9 s, each 0.15 s behind the last (hi-fi `.eq`). */
@Composable
private fun Equalizer(color: Color) {
    val transition = rememberInfiniteTransition(label = "eq")
    Row(Modifier.height(26.px), horizontalArrangement = Arrangement.spacedBy(5.px), verticalAlignment = Alignment.Bottom) {
        repeat(4) { i ->
            val h by transition.animateFloat(
                initialValue = 6f,
                targetValue = 24f,
                animationSpec = infiniteRepeatable(
                    animation = tween(450, easing = CozyEasing),
                    repeatMode = RepeatMode.Reverse,
                    initialStartOffset = androidx.compose.animation.core.StartOffset(i * 150),
                ),
                label = "bar$i",
            )
            Box(
                Modifier
                    .width(5.px)
                    .fillMaxHeight()
                    .drawBehind {
                        val barH = size.height * (h / 26f)
                        drawRoundRect(
                            color,
                            topLeft = androidx.compose.ui.geometry.Offset(0f, size.height - barH),
                            size = Size(size.width, barH),
                            cornerRadius = CornerRadius(2f * size.width / 5f),
                        )
                    },
            )
        }
    }
}
