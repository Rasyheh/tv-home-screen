package com.rabuaysheh.tvcozyui.settings

import com.rabuaysheh.tvcozyui.ui.components.subtleShadow
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.tv.material3.LocalTextStyle
import com.rabuaysheh.tvcozyui.ui.theme.arabicSafe
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.tv.material3.Text
import com.rabuaysheh.tvcozyui.data.CozySettings
import com.rabuaysheh.tvcozyui.home.HomeFormat
import com.rabuaysheh.tvcozyui.prayer.DayPrayers
import com.rabuaysheh.tvcozyui.photos.PhotoMode
import com.rabuaysheh.tvcozyui.prayer.LookSetting
import com.rabuaysheh.tvcozyui.prayer.Prayer
import com.rabuaysheh.tvcozyui.photos.Slideshow
import com.rabuaysheh.tvcozyui.ui.components.PanelGroupLabel
import com.rabuaysheh.tvcozyui.ui.components.cozyClickable
import com.rabuaysheh.tvcozyui.ui.components.rememberInteraction
import com.rabuaysheh.tvcozyui.ui.theme.CozyColors
import com.rabuaysheh.tvcozyui.ui.theme.CozyPalettes
import com.rabuaysheh.tvcozyui.ui.theme.CozyThemeId
import com.rabuaysheh.tvcozyui.ui.theme.CozyEasing
import com.rabuaysheh.tvcozyui.ui.theme.CozyIcons
import com.rabuaysheh.tvcozyui.ui.theme.LocalAccent
import com.rabuaysheh.tvcozyui.ui.theme.Nunito
import com.rabuaysheh.tvcozyui.ui.theme.SafeArea
import com.rabuaysheh.tvcozyui.ui.theme.Tajawal
import com.rabuaysheh.tvcozyui.ui.theme.px
import com.rabuaysheh.tvcozyui.ui.theme.tx

/** v2 "Day and night look" choices, in Settings order, with their labels. */
val LookNames = mapOf(
    LookSetting.AUTO to "Auto · night from Maghrib, day from sunrise",
    LookSetting.ALWAYS_DAY to "Always day",
    LookSetting.ALWAYS_NIGHT to "Always night",
)

/** The Photos USB row's second line, e.g. "Connected · CozyPhotos · 48 photos", with a green dot when connected. */
data class PhotosStatus(val text: String, val connected: Boolean)

/** Everything the sheet can ask for; HomeScreen saves it and shows the toasts. */
interface SettingsActions {
    fun theme(theme: CozyThemeId)
    fun alert(prayer: Prayer, on: Boolean)
    fun autoAdhan(prayer: Prayer, on: Boolean)
    fun photoModeAfter(minutes: Int)
    fun photoModeFor(minutes: Int)
    fun photoModeClock(on: Boolean)
    fun showPhotoDate(on: Boolean)
    fun look(setting: LookSetting)
    fun testAlert()
    fun previewDay()
    fun photoEvery(minutes: Int)
    fun photos()
    fun systemSettings()
    fun close()
}

/**
 * The Settings sheet from `cozy-home-settings-inputs.html`: slides in from the right over a scrim.
 * The panel's background runs to the screen edge like the mock, but everything on it (text, items,
 * focus rings) stays inside the safe area: 96 px from the right, 54 top, 48 bottom.
 * Back closes it; focus can't leave it.
 */
@Composable
fun BoxScope.SettingsSheet(
    visible: Boolean,
    settings: CozySettings,
    today: DayPrayers,
    version: String,
    photos: PhotosStatus,
    actions: SettingsActions,
) {
    BackHandler(enabled = visible, onBack = actions::close)
    if (!visible) return
    Box(Modifier.fillMaxSize().background(CozyColors.Scrim))

    val slide = remember { Animatable(1.04f) }
    LaunchedEffect(Unit) { slide.animateTo(0f, tween(350, easing = CozyEasing)) }
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        runCatching { first.requestFocus() }
    }
    val shape = RoundedCornerShape(topStart = 34.px, bottomStart = 34.px)
    val edgeLine = CozyColors.Line

    Column(
        Modifier
            .align(Alignment.CenterEnd)
            .fillMaxHeight()
            .width(SHEET_WIDTH.px)
            .graphicsLayer { translationX = slide.value * size.width }
            .subtleShadow(shape)
            .background(CozyColors.Panel, shape)
            .drawBehind { drawRect(edgeLine, size = size.copy(width = 2f)) }
            .padding(top = SafeArea.TOP.px, bottom = SafeArea.BOTTOM.px)
            .focusProperties { onExit = { cancelFocusChange() } }
            .focusGroup(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 56.px, end = SafeArea.SIDES.px, bottom = 22.px),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Text("Settings", fontFamily = Nunito, fontWeight = FontWeight.Black, fontSize = 44.tx, letterSpacing = (-0.5).tx, color = CozyColors.Text)
            Text("الإعدادات", fontFamily = Tajawal, fontWeight = FontWeight.Medium, fontSize = 24.tx, color = CozyColors.TextMuted)
        }

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 40.px, end = SafeArea.SIDES.px, top = 6.px, bottom = 30.px),
            verticalArrangement = Arrangement.spacedBy(6.px),
        ) {
            PanelGroupLabel("Look")
            // 0.9.2: Theme replaces "Accent colour"; each theme brings its own day/night colours and ring.
            val themes = CozyThemeId.entries
            val themeIndex = themes.indexOf(settings.theme)
            SettingsItem(
                icon = CozyIcons.Palette,
                onClick = { actions.theme(themes[(themeIndex + 1) % themes.size]) },
                onLeftRight = { d -> actions.theme(themes[Math.floorMod(themeIndex + d, themes.size)]) },
                modifier = Modifier.focusRequester(first),
                label = "Theme, ${settings.theme.english}",
                right = { ThemeDots(settings.theme) },
            ) { Lines("Theme", "${settings.theme.english} · left/right to change") }
            val looks = LookSetting.entries
            val lookIndex = looks.indexOf(settings.look)
            SettingsItem(
                icon = CozyIcons.Crescent,
                onClick = { actions.look(looks[(lookIndex + 1) % looks.size]) },
                onLeftRight = { d -> actions.look(looks[(lookIndex + d + looks.size) % looks.size]) },
                label = "Day and night look",
            ) { Lines("Day and night look", "${LookNames.getValue(settings.look)} · left/right") }

            PanelGroupLabel("Prayer alerts · Riyadh, Umm al-Qura")
            // 0.9.1: the alerts are one row of five chips, like "Play Adhan automatically" below it. Both rows'
            // chips are the same size and line up chip over chip; each shows the Arabic name and today's time.
            var alertPick by remember { mutableIntStateOf(0) }
            val alertPrayer = Prayer.entries[alertPick]
            val alertOn = alertPrayer in settings.alerts
            SettingsItem(
                icon = CozyIcons.Bell,
                onClick = { actions.alert(alertPrayer, !alertOn) },
                onLeftRight = { d -> alertPick = (alertPick + d).coerceIn(0, Prayer.entries.size - 1) },
                label = "Prayer alert for ${alertPrayer.english}, ${if (alertOn) "on" else "off"}",
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.px)) {
                    Lines("Prayer alerts", "${alertPrayer.english} ${if (alertOn) "on" else "off"} · left/right to pick, OK to switch")
                    PrayerChips(today, on = settings.alerts, picked = alertPick, showPick = it)
                }
            }
            // 0.8.0: one row with the five prayers as chips (v2 Settings mock). Left/right picks a chip,
            // OK switches it. On = the Adhan starts by itself with the card. A prayer whose alert is off
            // has its chip dimmed: with no card, there's no Adhan either.
            var autoPick by remember { mutableIntStateOf(0) }
            val pickPrayer = Prayer.entries[autoPick]
            val pickOn = pickPrayer in settings.autoAdhan
            SettingsItem(
                icon = CozyIcons.PlayOutline,
                onClick = { actions.autoAdhan(pickPrayer, !pickOn) },
                onLeftRight = { d -> autoPick = (autoPick + d).coerceIn(0, Prayer.entries.size - 1) },
                label = "Play Adhan automatically for ${pickPrayer.english}, ${if (pickOn) "on" else "off"}",
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.px)) {
                    val note = if (pickPrayer !in settings.alerts) " (alert off)" else ""
                    Lines("Play Adhan automatically", "${pickPrayer.english} ${if (pickOn) "on" else "off"}$note · left/right to pick, OK to switch")
                    PrayerChips(today, on = settings.autoAdhan, picked = autoPick, showPick = it, dimmed = Prayer.entries.toSet() - settings.alerts)
                }
            }
            SettingsItem(
                icon = CozyIcons.Bell,
                onClick = actions::testAlert,
                label = "Test the prayer alert",
                right = { Chevron() },
            ) { Lines("Test the prayer alert", "Card in 10 s · Adhan too if that prayer is switched on") }
            SettingsItem(
                icon = CozyIcons.PlayOutline,
                onClick = actions::previewDay,
                label = "Preview the day",
                right = { Chevron() },
            ) { Lines("Preview the day", "Runs the day/night colours through the day in 15 s") }

            PanelGroupLabel("Family photos")
            val everyChoices = Slideshow.INTERVAL_CHOICES
            val everyIndex = everyChoices.indexOf(settings.photoEvery).coerceAtLeast(0)
            SettingsItem(
                icon = CozyIcons.Usb,
                onClick = { actions.photoEvery(everyChoices[(everyIndex + 1) % everyChoices.size]) },
                onLeftRight = { d -> actions.photoEvery(everyChoices[(everyIndex + d + everyChoices.size) % everyChoices.size]) },
                label = "Change photo every ${settings.photoEvery} minutes",
            ) { Lines("Change photo every", "${settings.photoEvery} min · left/right: ${everyChoices.joinToString(" / ")}") }
            SettingsItem(
                icon = CozyIcons.Photo,
                onClick = { actions.showPhotoDate(!settings.showPhotoDate) },
                label = "Show photo date, ${if (settings.showPhotoDate) "on" else "off"}",
                right = { Switch(settings.showPhotoDate) },
            ) { Lines("Show photo date", "Under the photo's title, from the camera or the file") }
            SettingsItem(
                icon = CozyIcons.Usb,
                onClick = actions::photos,
                label = "Photos USB",
                right = { Chevron() },
            ) { Lines("Photos USB", photos.text, dot = photos.connected) }

            PanelGroupLabel("Photo mode")
            val after = settings.photoModeAfter
            SettingsItem(
                icon = CozyIcons.Photo,
                onClick = { actions.photoModeAfter(PhotoMode.step(after, 1)) },
                onLeftRight = { d -> actions.photoModeAfter(PhotoMode.step(after, d)) },
                label = "Photo mode after ${PhotoMode.label(after)}",
            ) { Lines("Photo mode after", "${PhotoMode.label(after)} with no remote press · left/right: ${PhotoMode.CHOICES_TEXT}") }
            val runFor = settings.photoModeFor
            SettingsItem(
                icon = CozyIcons.Photo,
                onClick = { actions.photoModeFor(PhotoMode.stepFor(runFor, 1)) },
                onLeftRight = { d -> actions.photoModeFor(PhotoMode.stepFor(runFor, d)) },
                dim = after == 0,
                label = "Photo mode for ${PhotoMode.labelFor(runFor)}",
            ) { Lines("Photo mode for", "${PhotoMode.labelFor(runFor)}, then the TV may sleep · left/right: ${PhotoMode.FOR_CHOICES_TEXT}") }
            SettingsItem(
                icon = CozyIcons.Crescent,
                onClick = { actions.photoModeClock(!settings.photoModeClock) },
                dim = after == 0,
                label = "Show clock and next prayer in photo mode, ${if (settings.photoModeClock) "on" else "off"}",
                right = { Switch(settings.photoModeClock) },
            ) { Lines("Show clock and next prayer", "Small card at the bottom left of photo mode") }

            PanelGroupLabel("TV")
            SettingsItem(
                icon = CozyIcons.Gear,
                onClick = actions::systemSettings,
                label = "System settings",
                right = { Chevron() },
            ) { Lines("System settings", "Wi-Fi, picture, sound, accounts") }
        }

        Row(
            Modifier.fillMaxWidth().padding(start = 56.px, end = SafeArea.SIDES.px, top = 14.px),
            horizontalArrangement = Arrangement.spacedBy(18.px),
        ) {
            Text("Cozy Home $version", fontFamily = Nunito, fontWeight = FontWeight.ExtraBold, fontSize = 17.tx, color = CozyColors.TextMuted)
            Text("Adhan: Sheikh Ibrahim Al-Madani, Masjid al-Haram", fontFamily = Nunito, fontSize = 17.tx, color = CozyColors.TextFaint, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Sheet width in hi-fi px: the mock's 760, plus room so the list still gets its 680 px inside the safe line. */
private const val SHEET_WIDTH = 816

/** A settings line (`.item`): 52 px icon well, text, something on the right. Focused = surface-2 + 3 px accent ring inside. */
@Composable
private fun SettingsItem(
    icon: ImageVector,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    dim: Boolean = false,
    onLeftRight: ((Int) -> Unit)? = null,
    right: @Composable RowScope.() -> Unit = {},
    content: @Composable (focused: Boolean) -> Unit,
) {
    val interaction = rememberInteraction()
    val focused by interaction.collectIsFocusedAsState()
    val shape = RoundedCornerShape(20.px)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 84.px)
            .then(if (focused) Modifier.background(CozyColors.Surface2, shape).border(3.px, LocalAccent.current, shape) else Modifier)
            .then(
                if (onLeftRight != null) {
                    Modifier.onPreviewKeyEvent { e ->
                        val d = when (e.key) {
                            Key.DirectionLeft -> -1
                            Key.DirectionRight -> 1
                            else -> return@onPreviewKeyEvent false
                        }
                        if (e.type == KeyEventType.KeyDown) onLeftRight(d)
                        true
                    }
                } else {
                    Modifier
                },
            )
            .semantics { contentDescription = label }
            .cozyClickable(interaction, onClick)
            .padding(horizontal = 18.px, vertical = 14.px),
        horizontalArrangement = Arrangement.spacedBy(20.px),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(52.px).background(if (focused) CozyColors.Surface else CozyColors.Surface2, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Image(icon, null, Modifier.size(26.px), colorFilter = ColorFilter.tint(CozyColors.TextMuted))
        }
        Box(Modifier.weight(1f).alpha(if (dim) 0.55f else 1f)) { content(focused) }
        right()
    }
}

@Composable
private fun Lines(title: String, subtitle: String, dot: Boolean = false) {
    Column(verticalArrangement = Arrangement.spacedBy(2.px)) {
        Text(title, fontFamily = Nunito, fontWeight = FontWeight.ExtraBold, fontSize = 26.tx, color = CozyColors.Text, maxLines = 1)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.px)) {
            // `.pill-status i`: a 10 px "ok" dot before the text.
            if (dot) Box(Modifier.size(10.px).background(CozyColors.Ok, CircleShape))
            Text(subtitle, fontFamily = Nunito, fontWeight = FontWeight.SemiBold, fontSize = 19.tx, color = CozyColors.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** On/off switch (`.switch`): 76×42 track, 32 px knob; on = accent track, ink knob on the right. */
@Composable
private fun Switch(on: Boolean) {
    val accent = LocalAccent.current
    val shape = RoundedCornerShape(21.px)
    Box(
        Modifier
            .size(76.px, 42.px)
            .background(if (on) accent else CozyColors.Surface, shape)
            .then(if (on) Modifier else Modifier.border(2.px, CozyColors.Line, shape)),
    ) {
        Box(
            Modifier
                .offset(x = if (on) 39.px else 5.px, y = 5.px)
                .size(32.px)
                .background(if (on) CozyColors.AccentInk else CozyColors.TextFaint, CircleShape),
        )
    }
}

/**
 * 0.9.2 theme dots (34 px, 10 apart, so six fit beside the text): each is the theme's night panel with
 * its ring colour in the middle; the chosen one gets a 3 px text-colour ring 5 px out.
 */
@Composable
private fun ThemeDots(selected: CozyThemeId) {
    val ring = 3.px
    val gap = 5.px
    val ringColor = CozyColors.Text
    Row(horizontalArrangement = Arrangement.spacedBy(10.px)) {
        CozyThemeId.entries.forEach { theme ->
            val night = CozyPalettes.night(theme)
            Box(
                Modifier
                    .size(34.px)
                    .drawBehind {
                        if (theme == selected) {
                            val w = ring.toPx()
                            drawCircle(ringColor, radius = size.minDimension / 2 + gap.toPx() + w / 2, style = Stroke(w))
                        }
                    }
                    .background(night.panel, CircleShape)
                    .padding(9.px)
                    .background(night.accent(0), CircleShape),
            )
        }
    }
}

@Composable
private fun Chevron() {
    Image(CozyIcons.Right, null, Modifier.size(28.px), colorFilter = ColorFilter.tint(CozyColors.TextFaint))
}

/**
 * Five prayer chips (0.9.1, Rasheed): every chip the same size, [CHIP_H] tall and an equal share of the
 * row's width, 10 px apart, so the alerts row and the Adhan row line up chip over chip. Each shows the
 * Arabic name over today's time (Latin digits), centred. On = accent fill; off = faint surface; [dimmed]
 * chips at 40%. While the row has focus, the picked chip gets a 3 px text-colour ring.
 */
@Composable
private fun PrayerChips(today: DayPrayers, on: Set<Prayer>, picked: Int, showPick: Boolean, dimmed: Set<Prayer> = emptySet()) {
    val accent = LocalAccent.current
    val shape = RoundedCornerShape(18.px)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(CHIP_GAP.px)) {
        Prayer.entries.forEachIndexed { i, prayer ->
            val isOn = prayer in on
            val ink = if (isOn) CozyColors.AccentInk else CozyColors.TextMuted
            Column(
                Modifier
                    .weight(1f)
                    .height(CHIP_H.px)
                    .alpha(if (prayer in dimmed) 0.4f else 1f)
                    .then(if (showPick && i == picked) Modifier.border(3.px, CozyColors.Text, shape) else Modifier)
                    .background(if (isOn) accent else CozyColors.Surface, shape),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        prayer.arabic,
                        fontFamily = Tajawal,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.tx,
                        color = ink,
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                        style = LocalTextStyle.current.arabicSafe(),
                    )
                }
                Text(
                    HomeFormat.clock(today[prayer].toLocalTime()),
                    fontFamily = Nunito,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.tx,
                    color = ink,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                )
            }
        }
    }
}

/** Prayer chips: fixed height and gap; widths are equal shares of the (identical) row width. */
private const val CHIP_H = 76
private const val CHIP_GAP = 10
