package com.rabuaysheh.tvcozyui.calendar

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.em
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.Text
import com.rabuaysheh.tvcozyui.data.CozySettings
import com.rabuaysheh.tvcozyui.ui.components.Grow
import com.rabuaysheh.tvcozyui.ui.components.cozyClickable
import com.rabuaysheh.tvcozyui.ui.components.cozyFocus
import com.rabuaysheh.tvcozyui.ui.components.rememberInteraction
import com.rabuaysheh.tvcozyui.ui.theme.CozyIcons
import com.rabuaysheh.tvcozyui.ui.theme.Focus
import com.rabuaysheh.tvcozyui.ui.theme.LocalThemeId
import com.rabuaysheh.tvcozyui.ui.theme.Nunito
import com.rabuaysheh.tvcozyui.ui.theme.SafeArea
import com.rabuaysheh.tvcozyui.ui.theme.Tajawal
import com.rabuaysheh.tvcozyui.ui.theme.arabicSafe
import com.rabuaysheh.tvcozyui.ui.theme.px
import com.rabuaysheh.tvcozyui.ui.theme.tx
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth

/** What the calendar asks Home to do (save a setting, talk to Google). */
interface CalendarActions {
    fun setSound(on: Boolean)
    fun setHijri(on: Boolean)
    fun setArabic(on: Boolean)
    fun setMonthView(on: Boolean)
    fun connect()
    fun allow()
    fun retry()
    fun monthShown(month: YearMonth)
}

private enum class Layer { NONE, PICKER, PANEL }

private val Amber = Color(0xFFF2B66D)
private val Green = Color(0xFF62C896)

/**
 * 0.10.0 family calendar (mock https://claude.ai/artifact/VFp17QrxdpyjmyCVKog8Z2, approved by Rasheed):
 * soft-calendar's raised look in the Home theme's colours, week or month view, a month/year picker
 * (1900–2100) and a small settings panel. View only: events are added on the phones.
 * D-pad: moving onto a day selects it; days of other months can't be focused (use ‹ ›, PgUp/PgDn or
 * the channel keys). Back closes the picker or panel first, then the calendar.
 */
@Composable
fun BoxScope.CalendarScreen(
    visible: Boolean,
    today: LocalDate,
    snapshot: CalendarSnapshot,
    eventsOn: (LocalDate) -> List<DayEvent>,
    state: SyncState,
    settings: CozySettings,
    actions: CalendarActions,
    onClose: () -> Unit,
) {
    if (!visible) return
    val c = rememberSoftColors()
    val t = remember(settings.calendarArabic) { CalendarText(settings.calendarArabic) }
    val monthView = settings.calendarMonth
    var selected by remember { mutableStateOf(today) }
    var layer by remember { mutableStateOf(Layer.NONE) }
    val scope = rememberCoroutineScope()

    val sound = remember { ClickSound() }
    DisposableEffect(Unit) { onDispose { sound.release() } }

    val dayRequesters = remember { mutableStateMapOf<LocalDate, FocusRequester>() }
    fun dayRequester(d: LocalDate) = dayRequesters.getOrPut(d) { FocusRequester() }
    val monthButton = remember { FocusRequester() }
    val gear = remember { FocusRequester() }
    val firstSwitch = remember { FocusRequester() }
    val monthPicks = remember { List(12) { FocusRequester() } }
    var focusedDay by remember { mutableStateOf(false) }

    fun focusDay(d: LocalDate) = scope.launch {
        repeat(10) {
            withFrameNanos { }
            if (runCatching { dayRequester(d).requestFocus() }.isSuccess) return@launch
        }
    }
    fun focusLater(r: FocusRequester) = scope.launch {
        repeat(10) {
            withFrameNanos { }
            if (runCatching { r.requestFocus() }.isSuccess) return@launch
        }
    }

    // Start on today. The grid only exists after its first layout, so keep trying for a few frames.
    LaunchedEffect(Unit) {
        repeat(20) {
            withFrameNanos { }
            if (focusedDay) return@LaunchedEffect
            runCatching { dayRequester(selected).requestFocus() }
        }
    }
    // A month outside the saved year is fetched from Google while browsing (kept in memory only).
    val shownMonth = YearMonth.from(selected)
    LaunchedEffect(shownMonth) { actions.monthShown(shownMonth) }

    fun closeLayer() {
        val was = layer
        layer = Layer.NONE
        focusLater(if (was == Layer.PICKER) monthButton else gear)
    }
    fun step(by: Int) {
        selected = CalendarGrid.step(selected, weekView = !monthView, by = by)
    }

    BackHandler {
        if (layer != Layer.NONE) closeLayer() else onClose()
    }

    CompositionLocalProvider(LocalLayoutDirection provides if (t.arabic) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        Box(
            Modifier
                .fillMaxSize()
                .background(c.background())
                .onPreviewKeyEvent { e ->
                    if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    val k = e.key
                    if (settings.calendarSound) {
                        when (k) {
                            Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> sound.press()
                            Key.DirectionUp, Key.DirectionDown, Key.DirectionLeft, Key.DirectionRight, Key.Back,
                            Key.PageUp, Key.PageDown, Key.ChannelUp, Key.ChannelDown -> sound.move()
                            else -> Unit
                        }
                    }
                    if (layer == Layer.NONE && k in PAGE_KEYS) {
                        step(if (k == Key.PageUp || k == Key.ChannelDown) -1 else 1)
                        focusDay(selected)
                        true
                    } else {
                        false
                    }
                }
                .focusProperties { onExit = { cancelFocusChange() } }
                .focusGroup(),
        ) {
            CompositionLocalProvider(LocalTextStyle provides LocalTextStyle.current.copy(color = c.ink, fontFamily = if (t.arabic) Tajawal else Nunito)) {
                // ---------- top bar ----------
                Row(
                    Modifier
                        .padding(start = SafeArea.SIDES.px, end = SafeArea.SIDES.px, top = SafeArea.TOP.px)
                        .fillMaxWidth()
                        .height(96.px),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(28.px),
                ) {
                    Column {
                        Text(t.title, fontWeight = FontWeight.Black, fontSize = 46.tx, lineHeight = 1.1.em, letterSpacing = if (t.arabic) 0.tx else (-0.6).tx, maxLines = 1)
                        Text(
                            t.subtitle,
                            fontFamily = if (t.arabic) Nunito else Tajawal,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.tx,
                            color = c.muted,
                            style = LocalTextStyle.current.copy(textDirection = if (t.arabic) TextDirection.Ltr else TextDirection.Rtl),
                        )
                    }
                    // The status line gets only the room that's left, and ends in "…" rather than overlap.
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                        SyncLine(state, snapshot.updated, t, c, actions)
                    }
                    Segmented(
                        first = t.week,
                        second = t.month,
                        secondOn = monthView,
                        width = 320,
                        height = 64,
                        fontSize = 24,
                        c = c,
                        onFirst = { actions.setMonthView(false); focusDay(selected) },
                        onSecond = { actions.setMonthView(true); focusDay(selected) },
                    )
                    SoftRound(
                        icon = CozyIcons.Sliders,
                        label = t.settings,
                        c = c,
                        grow = Grow.FROM_END,
                        modifier = Modifier.focusRequester(gear),
                    ) {
                        if (layer == Layer.PANEL) closeLayer() else {
                            layer = Layer.PANEL
                            focusLater(firstSwitch)
                        }
                    }
                }

                // ---------- left: the date card and the day's events ----------
                Column(
                    Modifier
                        .padding(start = SafeArea.SIDES.px, top = 186.px, bottom = SafeArea.BOTTOM.px)
                        .width(560.px)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(30.px),
                ) {
                    DateCard(selected, today, t, c, settings.calendarHijri, monthButton, layer == Layer.PICKER,
                        onPicker = { layer = Layer.PICKER; focusLater(monthPicks[selected.monthValue - 1]) },
                        onPrev = { step(-1) },
                        onToday = { selected = today; focusDay(today) },
                        onNext = { step(1) },
                    )
                    DayEvents(selected, eventsOn(selected), snapshot, t, c)
                }

                // ---------- right: the tray with the month or week ----------
                Column(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = SafeArea.SIDES.px, top = 186.px, bottom = SafeArea.BOTTOM.px)
                        .width(1128.px)
                        .fillMaxHeight()
                        .well(RoundedCornerShape(40.px), c)
                        .padding(start = 22.px, end = 22.px, top = 20.px, bottom = 22.px),
                ) {
                    val days = remember(monthView, if (monthView) shownMonth else CalendarGrid.startOfWeek(selected)) {
                        if (monthView) CalendarGrid.month(shownMonth) else CalendarGrid.week(selected)
                    }
                    Row(Modifier.fillMaxWidth().height(44.px), verticalAlignment = Alignment.CenterVertically) {
                        days.take(7).forEach { d ->
                            Text(
                                t.weekday(d, long = !monthView),
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 22.tx,
                                color = if (FamilyRules.isWeekend(d)) c.top else c.muted,
                                maxLines = 1,
                            )
                        }
                    }
                    Column(Modifier.fillMaxWidth().weight(1f)) {
                        days.chunked(7).forEach { week ->
                            Row(Modifier.fillMaxWidth().weight(1f)) {
                                week.forEach { d ->
                                    val inMonth = !monthView || YearMonth.from(d) == shownMonth
                                    val cell = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .padding(5.px)
                                        .then(
                                            if (inMonth) {
                                                Modifier
                                                    .focusRequester(dayRequester(d))
                                                    .onFocusChanged {
                                                        if (it.isFocused) {
                                                            focusedDay = true
                                                            if (layer == Layer.NONE && selected != d) selected = d
                                                        }
                                                    }
                                            } else {
                                                Modifier
                                            },
                                        )
                                    if (monthView) {
                                        MonthDay(d, inMonth, d == today, d == selected, eventsOn(d), snapshot, settings.calendarHijri, t, c, cell)
                                    } else {
                                        WeekDay(d, d == today, d == selected, eventsOn(d), snapshot, settings.calendarHijri, t, c, cell)
                                    }
                                }
                            }
                        }
                    }
                    // The family's calendars, one colour each, in a thin row under the days (the top bar has no
                    // room for six names). Names and colours are the ones set in Google Calendar.
                    if (snapshot.calendars.isNotEmpty()) {
                        Box(Modifier.fillMaxWidth().padding(top = 10.px).height(36.px), contentAlignment = Alignment.Center) {
                            Legend(snapshot.calendars, c)
                        }
                    }
                }

                Text(
                    t.back,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = SafeArea.SIDES.px, bottom = 14.px),
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.tx,
                    color = c.muted,
                )

                // ---------- layers ----------
                if (layer == Layer.PICKER) {
                    Picker(selected, t, c, monthPicks,
                        onYear = { by ->
                            selected = CalendarGrid.stepYear(selected, by)
                            // At 1900 or 2100 that button turns off: move focus onto the month instead.
                            if (selected.year + by !in FamilyRules.YEAR_MIN..FamilyRules.YEAR_MAX) focusLater(monthPicks[selected.monthValue - 1])
                        },
                        onMonth = { m ->
                            selected = CalendarGrid.sameDayIn(selected, YearMonth.of(selected.year, m))
                            if (!monthView) actions.setMonthView(true)
                            layer = Layer.NONE
                            focusDay(selected)
                        },
                    )
                }
                if (layer == Layer.PANEL) {
                    SettingsPanel(settings, t, c, firstSwitch, actions, LocalThemeId.current.let { if (t.arabic) it.arabic else it.english })
                }
            }
        }
    }
}

private val PAGE_KEYS = setOf(Key.PageUp, Key.PageDown, Key.ChannelUp, Key.ChannelDown)

// ---------------------------------------------------------------- top bar pieces

@Composable
private fun Legend(calendars: List<FamilyCalendar>, c: SoftColors) {
    Row(horizontalArrangement = Arrangement.spacedBy(22.px), verticalAlignment = Alignment.CenterVertically) {
        calendars.take(6).forEach { cal ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.px), verticalAlignment = Alignment.CenterVertically) {
                Dot(Color(cal.color), 14)
                Text(cal.name, fontWeight = FontWeight.Bold, fontSize = 22.tx, color = c.muted, maxLines = 1)
            }
        }
    }
}

@Composable
private fun SyncLine(state: SyncState, updated: Instant, t: CalendarText, c: SoftColors, actions: CalendarActions) {
    val hasCopy = updated != Instant.EPOCH
    val at = remember(updated) { updated.atZone(FamilyRules.ZONE).toLocalTime() }
    when (state) {
        SyncState.NotConnected -> SoftPill(t.connect, c, onClick = actions::connect)
        is SyncState.NeedsAllow -> SoftPill(t.allow, c, onClick = actions::allow)
        is SyncState.Failed -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.px)) {
            StatusText(t.failed(state.reason), Amber, c)
            SoftPill(t.retry, c, onClick = actions::retry)
        }
        SyncState.Offline -> StatusText(if (hasCopy) t.offline(at) else t.offlineNoCopy(), Amber, c)
        SyncState.Syncing -> StatusText(if (hasCopy) t.updated(at) else t.connecting, Green, c)
        SyncState.Ok -> StatusText(t.updated(at), Green, c)
    }
}

@Composable
private fun StatusText(text: String, dot: Color, c: SoftColors) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.px), verticalAlignment = Alignment.CenterVertically) {
        Dot(dot, 12)
        Text(
            text,
            fontWeight = FontWeight.Bold,
            fontSize = 19.tx,
            color = if (dot == Amber) Amber else c.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// ---------------------------------------------------------------- left column

@Composable
private fun DateCard(
    selected: LocalDate,
    today: LocalDate,
    t: CalendarText,
    c: SoftColors,
    hijri: Boolean,
    monthButton: FocusRequester,
    pickerOpen: Boolean,
    onPicker: () -> Unit,
    onPrev: () -> Unit,
    onToday: () -> Unit,
    onNext: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .raised(RoundedCornerShape(40.px), c, big = true)
            .padding(horizontal = 36.px, vertical = 30.px),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                t.num(selected.dayOfMonth),
                fontFamily = Nunito,
                fontWeight = FontWeight.Light,
                fontSize = 170.tx,
                lineHeight = 0.95.em,
                letterSpacing = if (t.arabic) 0.em else (-0.05).em,
            )
            Column(horizontalAlignment = Alignment.End) {
                Text(t.weekday(selected), fontWeight = FontWeight.Bold, fontSize = 36.tx, maxLines = 1)
                val interaction = rememberInteraction()
                val focused by interaction.collectIsFocusedAsState()
                Row(
                    Modifier
                        .padding(top = 4.px)
                        .offset(x = 18.px)
                        .height(60.px)
                        .focusRequester(monthButton)
                        .cozyFocus(interaction, RoundedCornerShape(18.px))
                        .cozyClickable(interaction, onPicker)
                        .padding(horizontal = 18.px),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.px),
                ) {
                    val color = if (focused || pickerOpen) c.accent else c.muted
                    Text(t.monthYear(YearMonth.from(selected)), fontWeight = FontWeight.Bold, fontSize = 26.tx, color = color, maxLines = 1)
                    Image(CozyIcons.ChevronDown, null, Modifier.size(20.px), colorFilter = ColorFilter.tint(color))
                }
                if (hijri) {
                    CalendarText.hijriLong(selected)?.let {
                        Text(
                            it,
                            fontFamily = Tajawal,
                            fontWeight = FontWeight.Medium,
                            fontSize = 24.tx,
                            color = c.muted,
                            style = LocalTextStyle.current.arabicSafe(),
                        )
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 24.px), horizontalArrangement = Arrangement.spacedBy(16.px)) {
            val mirror = if (t.arabic) -1f else 1f
            SoftButton(Modifier.width(120.px).height(68.px), RoundedCornerShape(22.px), c, t.previous, onPrev) {
                Image(CozyIcons.Left, null, Modifier.size(28.px).graphicsLayer { scaleX = mirror }, colorFilter = ColorFilter.tint(c.ink))
            }
            SoftButton(Modifier.weight(1f).height(68.px), RoundedCornerShape(22.px), c, t.today, onToday) {
                Text(t.today, fontWeight = FontWeight.ExtraBold, fontSize = 24.tx, color = if (selected == today) c.muted else c.accent)
            }
            SoftButton(Modifier.width(120.px).height(68.px), RoundedCornerShape(22.px), c, t.next, onNext) {
                Image(CozyIcons.Right, null, Modifier.size(28.px).graphicsLayer { scaleX = mirror }, colorFilter = ColorFilter.tint(c.ink))
            }
        }
    }
}

@Composable
private fun ColumnScope.DayEvents(date: LocalDate, events: List<DayEvent>, snapshot: CalendarSnapshot, t: CalendarText, c: SoftColors) {
    Column(
        Modifier
            .fillMaxWidth()
            .weight(1f)
            .well(RoundedCornerShape(32.px), c)
            .padding(horizontal = 30.px, vertical = 24.px),
    ) {
        Text(t.dayHeading(date), fontWeight = FontWeight.ExtraBold, fontSize = 22.tx, color = c.muted, modifier = Modifier.padding(bottom = 8.px))
        if (events.isEmpty()) {
            Text(t.nothing, fontSize = 26.tx, color = c.muted, modifier = Modifier.padding(top = 8.px))
        }
        val shown = if (events.size > MAX_LIST) events.take(MAX_LIST - 1) else events
        shown.forEach { e ->
            val cal = snapshot.calendar(e.calendarId)
            Row(
                Modifier.fillMaxWidth().height(62.px).padding(vertical = 3.px),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.px),
            ) {
                Dot(Color(cal?.color ?: 0xFF888888), 14)
                Text(t.time(e.time), modifier = Modifier.width(132.px), fontWeight = FontWeight.Bold, fontSize = 22.tx, color = c.muted, maxLines = 1)
                EventTitle(e.title, 28, Modifier.weight(1f), scroll = true)
                cal?.let {
                    Text(it.name, modifier = Modifier.widthIn(max = 140.px), fontWeight = FontWeight.Bold, fontSize = 19.tx, color = c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        if (events.size > MAX_LIST) {
            Text(t.more(events.size - shown.size), fontWeight = FontWeight.Bold, fontSize = 22.tx, color = c.muted, modifier = Modifier.padding(top = 6.px))
        }
    }
}

private const val MAX_LIST = 6

/**
 * An event's title as the family typed it: Arabic titles right-to-left in Tajawal, the rest Nunito.
 * Rasheed: a title too long for its place scrolls (marquee), but only where you're looking ([scroll]:
 * the selected day's list, the focused week day); elsewhere it ends in "…", so the TV isn't redrawing
 * dozens of moving titles every frame.
 */
@Composable
internal fun EventTitle(title: String, size: Int, modifier: Modifier = Modifier, scroll: Boolean = false, color: Color = Color.Unspecified) {
    val arabic = remember(title) { isArabic(title) }
    CompositionLocalProvider(LocalLayoutDirection provides if (arabic) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        Text(
            title,
            modifier = modifier.then(if (scroll) Modifier.basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 1_200, repeatDelayMillis = 1_500) else Modifier),
            fontFamily = if (arabic) Tajawal else Nunito,
            fontWeight = FontWeight.ExtraBold,
            fontSize = size.tx,
            lineHeight = 1.2.em,
            color = color,
            maxLines = 1,
            overflow = if (scroll) TextOverflow.Clip else TextOverflow.Ellipsis,
            style = LocalTextStyle.current.copy(textDirection = if (arabic) TextDirection.Rtl else TextDirection.Ltr),
        )
    }
}

internal fun isArabic(text: String) = text.any { it in '\u0600'..'\u06FF' }

// ---------------------------------------------------------------- the grid

@Composable
private fun MonthDay(
    d: LocalDate,
    inMonth: Boolean,
    isToday: Boolean,
    isSelected: Boolean,
    events: List<DayEvent>,
    snapshot: CalendarSnapshot,
    hijri: Boolean,
    t: CalendarText,
    c: SoftColors,
    modifier: Modifier,
) {
    val shape = RoundedCornerShape(24.px)
    val interaction = rememberInteraction()
    Box(
        modifier
            .then(if (inMonth) Modifier.cozyFocus(interaction, shape).cozyClickable(interaction) {} else Modifier)
            .then(if (isSelected && inMonth) Modifier.raised(shape, c) else Modifier)
            .graphicsLayer { alpha = if (inMonth) 1f else 0.6f },
        contentAlignment = Alignment.Center,
    ) {
        if (hijri) {
            CalendarText.hijriCell(d)?.let {
                Text(
                    it,
                    modifier = Modifier.align(Alignment.TopEnd).padding(top = 6.px, end = 14.px),
                    fontFamily = Tajawal,
                    fontWeight = FontWeight.Medium,
                    fontSize = 18.tx,
                    color = c.muted,
                    maxLines = 1,
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                t.num(d.dayOfMonth),
                fontFamily = Nunito,
                fontWeight = if (inMonth) FontWeight.Bold else FontWeight.Normal,
                fontSize = 36.tx,
                lineHeight = 1.em,
                color = when {
                    !inMonth -> c.muted
                    isSelected -> c.accent
                    else -> c.ink
                },
                modifier = if (isToday) Modifier.underline(c.accent) else Modifier,
            )
            Row(Modifier.padding(top = 14.px).height(12.px), horizontalArrangement = Arrangement.spacedBy(7.px)) {
                events.distinctBy { it.calendarId }.take(3).forEach { e ->
                    Dot(Color(snapshot.calendar(e.calendarId)?.color ?: 0xFF888888), 12)
                }
            }
        }
    }
}

@Composable
private fun WeekDay(
    d: LocalDate,
    isToday: Boolean,
    isSelected: Boolean,
    events: List<DayEvent>,
    snapshot: CalendarSnapshot,
    hijri: Boolean,
    t: CalendarText,
    c: SoftColors,
    modifier: Modifier,
) {
    val shape = RoundedCornerShape(24.px)
    val interaction = rememberInteraction()
    val focused by interaction.collectIsFocusedAsState()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Column(
        modifier
            .cozyFocus(interaction, shape, scale = 1.02f)
            .cozyClickable(interaction) {}
            .then(if (isSelected) Modifier.raised(shape, c) else Modifier)
            .padding(horizontal = 14.px, vertical = 16.px),
        verticalArrangement = Arrangement.spacedBy(10.px),
    ) {
        Row(Modifier.fillMaxWidth().padding(bottom = 6.px), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.Bottom) {
            Text(
                t.num(d.dayOfMonth),
                fontFamily = Nunito,
                fontWeight = FontWeight.Bold,
                fontSize = 44.tx,
                lineHeight = 1.em,
                color = if (isSelected) c.accent else c.ink,
                modifier = if (isToday) Modifier.underline(c.accent) else Modifier,
            )
            if (hijri) {
                CalendarText.hijriCell(d, withMonth = true)?.let {
                    Text(it, modifier = Modifier.padding(start = 10.px), fontFamily = Tajawal, fontSize = 18.tx, color = c.muted, maxLines = 1)
                }
            }
        }
        val shown = if (events.size > WEEK_LIST) events.take(WEEK_LIST - 1) else events
        shown.forEach { e ->
            val color = Color(snapshot.calendar(e.calendarId)?.color ?: 0xFF888888)
            val bar = 6.px
            val radius = 14.px
            Column(
                Modifier
                    .fillMaxWidth()
                    .drawWithCache {
                        val r = CornerRadius(radius.toPx())
                        val w = bar.toPx()
                        onDrawBehind {
                            drawRoundRect(Color(0x1F7F7F7F), cornerRadius = r)
                            drawRoundRect(color, topLeft = Offset(if (rtl) size.width - w else 0f, 0f), size = Size(w, size.height), cornerRadius = CornerRadius(w / 2))
                        }
                    }
                    .padding(start = 16.px, end = 10.px, top = 8.px, bottom = 8.px),
            ) {
                Text(t.time(e.time), fontWeight = FontWeight.Bold, fontSize = 16.tx, color = c.muted, maxLines = 1)
                EventTitle(e.title, 19, scroll = focused)
            }
        }
        if (events.size > WEEK_LIST) {
            Text("+${t.num(events.size - shown.size)}", fontWeight = FontWeight.ExtraBold, fontSize = 19.tx, color = c.muted)
        }
    }
}

private const val WEEK_LIST = 5

/** Today's mark: a 4 px accent line 8 px under the number (the mock's underline). */
private fun Modifier.underline(color: Color): Modifier = drawBehind {
    val h = size.height * 0.07f
    drawRect(color, topLeft = Offset(size.width * 0.1f, size.height + h), size = Size(size.width * 0.8f, h))
}

// ---------------------------------------------------------------- layers

@Composable
private fun BoxScope.Picker(
    selected: LocalDate,
    t: CalendarText,
    c: SoftColors,
    monthPicks: List<FocusRequester>,
    onYear: (Int) -> Unit,
    onMonth: (Int) -> Unit,
) {
    Column(
        Modifier
            .padding(start = SafeArea.SIDES.px, top = 420.px)
            .width(560.px)
            .raised(RoundedCornerShape(32.px), c, big = true)
            .padding(28.px)
            .focusProperties { onExit = { cancelFocusChange() } }
            .focusGroup(),
        verticalArrangement = Arrangement.spacedBy(22.px),
    ) {
        val year = selected.year
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.px), verticalAlignment = Alignment.CenterVertically) {
            YearButton(-10, year, t, c, onYear)
            YearButton(-1, year, t, c, onYear)
            Box(Modifier.weight(1.6f).height(66.px).well(RoundedCornerShape(20.px), c), contentAlignment = Alignment.Center) {
                Text(t.num(year), fontFamily = Nunito, fontWeight = FontWeight.ExtraBold, fontSize = 32.tx)
            }
            YearButton(1, year, t, c, onYear)
            YearButton(10, year, t, c, onYear)
        }
        (0 until 3).forEach { r ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.px)) {
                (0 until 4).forEach { col ->
                    val m = r * 4 + col + 1
                    val current = m == selected.monthValue
                    SoftButton(
                        Modifier.weight(1f).height(70.px).focusRequester(monthPicks[m - 1]),
                        RoundedCornerShape(20.px),
                        c,
                        label = t.monthName(YearMonth.of(year, m)),
                        onClick = { onMonth(m) },
                        sunk = current,
                    ) {
                        Text(
                            t.monthName(YearMonth.of(year, m), short = true),
                            fontWeight = if (current) FontWeight.ExtraBold else FontWeight.Bold,
                            fontSize = 23.tx,
                            color = if (current) c.accent else c.ink,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.YearButton(by: Int, year: Int, t: CalendarText, c: SoftColors, onYear: (Int) -> Unit) {
    val target = year + by
    val enabled = target in FamilyRules.YEAR_MIN..FamilyRules.YEAR_MAX
    val text = (if (by < 0) "−" else "+") + t.num(kotlin.math.abs(by))
    SoftButton(
        Modifier.weight(1f).height(66.px).graphicsLayer { alpha = if (enabled) 1f else 0.35f },
        RoundedCornerShape(20.px),
        c,
        label = text,
        onClick = { if (enabled) onYear(by) },
        enabled = enabled,
    ) {
        Text(text, fontFamily = Nunito, fontWeight = FontWeight.ExtraBold, fontSize = 22.tx)
    }
}

@Composable
private fun BoxScope.SettingsPanel(
    settings: CozySettings,
    t: CalendarText,
    c: SoftColors,
    firstSwitch: FocusRequester,
    actions: CalendarActions,
    themeName: String,
) {
    Column(
        Modifier
            .align(Alignment.TopEnd)
            .padding(end = SafeArea.SIDES.px, top = 160.px)
            .width(520.px)
            .raised(RoundedCornerShape(32.px), c, big = true)
            .padding(28.px)
            .focusProperties { onExit = { cancelFocusChange() } }
            .focusGroup(),
        verticalArrangement = Arrangement.spacedBy(22.px),
    ) {
        PanelRow(t.sound) { Switch(settings.calendarSound, c, Modifier.focusRequester(firstSwitch)) { actions.setSound(!settings.calendarSound) } }
        PanelRow(t.hijri) { Switch(settings.calendarHijri, c) { actions.setHijri(!settings.calendarHijri) } }
        PanelRow(t.language) {
            Segmented(
                first = "English",
                second = "العربية",
                secondOn = settings.calendarArabic,
                width = 300,
                height = 56,
                fontSize = 22,
                c = c,
                secondFont = Tajawal,
                firstFont = Nunito,
                onFirst = { actions.setArabic(false) },
                onSecond = { actions.setArabic(true) },
            )
        }
        Text(t.theme(themeName), fontWeight = FontWeight.ExtraBold, fontSize = 20.tx, color = c.muted)
    }
}

@Composable
private fun PanelRow(label: String, content: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontWeight = FontWeight.Bold, fontSize = 25.tx, modifier = Modifier.weight(1f).padding(end = 16.px))
        content()
    }
}

// ---------------------------------------------------------------- soft controls

@Composable
private fun SoftButton(
    modifier: Modifier,
    shape: Shape,
    c: SoftColors,
    label: String,
    onClick: () -> Unit,
    sunk: Boolean = false,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val interaction = rememberInteraction()
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier
            .focusProperties { canFocus = enabled }
            .cozyFocus(interaction, shape)
            .raised(shape, c, sunk = sunk || pressed)
            .semantics { contentDescription = label }
            .cozyClickable(interaction, onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun SoftPill(text: String, c: SoftColors, onClick: () -> Unit) {
    SoftButton(Modifier.height(64.px), RoundedCornerShape(32.px), c, text, onClick) {
        Text(text, modifier = Modifier.padding(horizontal = 26.px), fontWeight = FontWeight.ExtraBold, fontSize = 22.tx, color = c.accent, maxLines = 1)
    }
}

@Composable
private fun SoftRound(icon: ImageVector, label: String, c: SoftColors, grow: Grow, modifier: Modifier, onClick: () -> Unit) {
    val interaction = rememberInteraction()
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier
            .size(76.px)
            .cozyFocus(interaction, CircleShape, scale = Focus.ROUND_BUTTON_SCALE, grow = grow)
            .raised(CircleShape, c, sunk = pressed)
            .semantics { contentDescription = label }
            .cozyClickable(interaction, onClick),
        contentAlignment = Alignment.Center,
    ) {
        Image(icon, null, Modifier.size(30.px), colorFilter = ColorFilter.tint(c.ink))
    }
}

/** Two choices in a well; the chosen one sits on a raised thumb (Week/Month, English/العربية). */
@Composable
private fun Segmented(
    first: String,
    second: String,
    secondOn: Boolean,
    width: Int,
    height: Int,
    fontSize: Int,
    c: SoftColors,
    onFirst: () -> Unit,
    onSecond: () -> Unit,
    firstFont: FontFamily? = null,
    secondFont: FontFamily? = null,
) {
    Row(
        Modifier
            .width(width.px)
            .well(RoundedCornerShape(99.px), c)
            .padding(6.px),
    ) {
        listOf(Triple(first, !secondOn, onFirst) to firstFont, Triple(second, secondOn, onSecond) to secondFont).forEach { (choice, font) ->
            val (text, on, click) = choice
            val interaction = rememberInteraction()
            val shape = RoundedCornerShape(99.px)
            Box(
                Modifier
                    .weight(1f)
                    .height(height.px)
                    .cozyFocus(interaction, shape)
                    .then(if (on) Modifier.raised(shape, c) else Modifier)
                    .semantics { contentDescription = text }
                    .cozyClickable(interaction, click),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text,
                    fontFamily = font ?: LocalTextStyle.current.fontFamily,
                    fontWeight = if (on) FontWeight.ExtraBold else FontWeight.Bold,
                    fontSize = fontSize.tx,
                    color = if (on) c.ink else c.muted,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Soft-calendar's switch: a 104×58 well with a 44 px knob that turns accent when on. */
@Composable
private fun Switch(on: Boolean, c: SoftColors, modifier: Modifier = Modifier, onToggle: () -> Unit) {
    val interaction = rememberInteraction()
    val shape = RoundedCornerShape(99.px)
    Box(
        modifier
            .width(104.px)
            .height(58.px)
            .cozyFocus(interaction, shape)
            .well(shape, c)
            .cozyClickable(interaction, onToggle)
            .padding(7.px),
        contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .size(44.px)
                .then(if (on) Modifier.background(c.accent, CircleShape) else Modifier.raised(CircleShape, c)),
        )
    }
}

@Composable
private fun Dot(color: Color, size: Int) {
    Box(Modifier.size(size.px).background(color, CircleShape))
}
