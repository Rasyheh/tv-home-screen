package com.rabuaysheh.tvcozyui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.tv.material3.Text
import com.rabuaysheh.tvcozyui.rows.CatalogEntry
import com.rabuaysheh.tvcozyui.ui.components.cozyClickable
import com.rabuaysheh.tvcozyui.ui.components.cozyHoldable
import com.rabuaysheh.tvcozyui.ui.components.rememberInteraction
import com.rabuaysheh.tvcozyui.ui.theme.CozyColors
import com.rabuaysheh.tvcozyui.ui.theme.CozyIcons
import com.rabuaysheh.tvcozyui.ui.theme.LocalAccent
import com.rabuaysheh.tvcozyui.ui.theme.Nunito
import com.rabuaysheh.tvcozyui.ui.theme.Tajawal
import com.rabuaysheh.tvcozyui.ui.theme.px
import com.rabuaysheh.tvcozyui.ui.theme.tx

/** Inputs popover title row: "Inputs" (28, 900) and «مصادر الإدخال» (22, muted), then "Now showing: Home". */
@Composable
fun InputsHeader() {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 14.px, end = 14.px, top = 6.px, bottom = 4.px),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        Text("Inputs", fontFamily = Nunito, fontWeight = FontWeight.Black, fontSize = 28.tx, color = CozyColors.Text)
        Text("مصادر الإدخال", fontFamily = Tajawal, fontWeight = FontWeight.Medium, fontSize = 22.tx, color = CozyColors.TextMuted)
    }
    Text(
        "Now showing: Home",
        modifier = Modifier.padding(start = 14.px, end = 14.px, bottom = 12.px),
        fontFamily = Nunito,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.tx,
        color = CozyColors.TextMuted,
    )
}

/** Home line at the top of the list ("On now"); OK just closes the popover. */
@Composable
fun InputsHomeItem(onClick: () -> Unit, modifier: Modifier = Modifier) {
    InputItem(CozyIcons.Home, "Home", "Cozy Home", Badge.ON_NOW, off = false, onClick = onClick, onHold = {}, modifier = modifier)
}

/** One input: HDMI 1 / PS5 / Live TV. OK switches to it; hold OK adds it to Around the house. */
@Composable
fun InputsEntryItem(entry: CatalogEntry, onClick: () -> Unit, onHold: () -> Unit, modifier: Modifier = Modifier) {
    InputItem(
        icon = inputIcon(entry),
        title = entry.name,
        subtitle = entry.subtitle,
        badge = if (entry.connected) Badge.READY else Badge.NONE,
        off = !entry.connected,
        onClick = onClick,
        onHold = onHold,
        modifier = modifier,
    )
}

@Composable
fun InputsFooter() {
    Text(
        "Hold OK to add an input to a row on Home",
        modifier = Modifier.padding(start = 14.px, end = 14.px, top = 12.px, bottom = 4.px),
        fontFamily = Nunito,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.tx,
        color = CozyColors.TextFaint,
    )
}

private enum class Badge { NONE, READY, ON_NOW }

/** The mock's `.pop .item`: 88 px min, radius 20, icon well 52, t1 26/800, t2 19/600; off = dimmed. */
@Composable
private fun InputItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badge: Badge,
    off: Boolean,
    onClick: () -> Unit,
    onHold: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = rememberInteraction()
    val focused by interaction.collectIsFocusedAsState()
    val shape = RoundedCornerShape(20.px)
    val accent = LocalAccent.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 88.px)
            .then(if (focused) Modifier.background(CozyColors.Surface2, shape).border(3.px, accent, shape) else Modifier)
            .semantics { contentDescription = "$title, $subtitle" }
            .cozyHoldable(onClick = onClick, onHold = onHold)
            .cozyClickable(interaction, onClick)
            .padding(horizontal = 18.px, vertical = 14.px),
        horizontalArrangement = Arrangement.spacedBy(20.px),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val dim = if (off) 0.5f else 1f
        Box(
            Modifier.size(52.px).alpha(dim).background(if (focused) CozyColors.Surface else CozyColors.Surface2, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Image(icon, contentDescription = null, modifier = Modifier.size(26.px), colorFilter = ColorFilter.tint(CozyColors.TextMuted))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.px)) {
            Text(
                title,
                modifier = Modifier.alpha(dim),
                fontFamily = Nunito,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 26.tx,
                color = CozyColors.Text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(subtitle, fontFamily = Nunito, fontWeight = FontWeight.SemiBold, fontSize = 19.tx, color = CozyColors.TextMuted, maxLines = 1)
        }
        if (badge != Badge.NONE) {
            val live = badge == Badge.ON_NOW
            Text(
                text = if (live) "ON NOW" else "READY",
                modifier = Modifier
                    .background(if (live) accent else CozyColors.Surface, RoundedCornerShape(50))
                    .padding(horizontal = 12.px, vertical = 6.px),
                fontFamily = Nunito,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.tx,
                letterSpacing = 1.5.tx,
                color = if (live) CozyColors.AccentInk else CozyColors.TextMuted,
            )
        }
    }
}
