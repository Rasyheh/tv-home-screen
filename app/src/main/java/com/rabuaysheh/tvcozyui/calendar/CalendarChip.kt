package com.rabuaysheh.tvcozyui.calendar

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.Text
import com.rabuaysheh.tvcozyui.ui.components.cozyClickable
import com.rabuaysheh.tvcozyui.ui.components.cozyFocus
import com.rabuaysheh.tvcozyui.ui.components.glass
import com.rabuaysheh.tvcozyui.ui.components.rememberInteraction
import com.rabuaysheh.tvcozyui.ui.theme.CozyColors
import com.rabuaysheh.tvcozyui.ui.theme.CozyIcons
import com.rabuaysheh.tvcozyui.ui.theme.Nunito
import com.rabuaysheh.tvcozyui.ui.theme.Tajawal
import com.rabuaysheh.tvcozyui.ui.theme.px
import com.rabuaysheh.tvcozyui.ui.theme.tx
import java.time.LocalDateTime

/**
 * 0.10.0 Home chip (mock option A): a 76 px glass pill in the top bar with the next family event,
 * "Tomorrow 5:00 PM ● Dentist". OK opens the calendar. Before Google is connected it says so.
 */
@Composable
fun CalendarChip(
    snapshot: CalendarSnapshot,
    connected: Boolean,
    now: LocalDateTime,
    modifier: Modifier = Modifier,
    onOpen: () -> Unit,
) {
    // Recomputed once a minute at most (now ticks per minute) or when Google sends new events.
    val next = remember(snapshot, now) { Upcoming.next(snapshot, now, count = 1).firstOrNull() }
    val interaction = rememberInteraction()
    val shape = RoundedCornerShape(38.px)
    val en = CalendarText(arabic = false)
    val label = when {
        next != null -> "${Upcoming.dayLabel(next.date, now.toLocalDate(), next.time)} ${en.time(next.time)}"
        connected -> "Nothing coming up"
        else -> "Family calendar"
    }
    Row(
        modifier
            .height(76.px)
            .widthIn(max = 620.px)
            .cozyFocus(interaction, shape)
            .glass(shape)
            .semantics { contentDescription = "Family calendar" }
            .cozyClickable(interaction, onOpen)
            .padding(start = 22.px, end = 28.px),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.px),
    ) {
        Image(CozyIcons.Calendar, null, Modifier.size(30.px), colorFilter = ColorFilter.tint(CozyColors.Top))
        Text(
            label,
            fontFamily = Nunito,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 24.tx,
            color = if (next != null) CozyColors.Top else CozyColors.Text,
            maxLines = 1,
        )
        if (next != null) {
            val color = snapshot.calendar(next.calendarId)?.color ?: 0xFF888888
            Box(Modifier.size(14.px).background(Color(color), CircleShape))
            val arabic = next.title.any { it in '\u0600'..'\u06FF' }
            Text(
                next.title,
                fontFamily = if (arabic) Tajawal else Nunito,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 24.tx,
                color = CozyColors.Text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = LocalTextStyle.current.copy(textDirection = TextDirection.Content),
            )
        }
    }
}
