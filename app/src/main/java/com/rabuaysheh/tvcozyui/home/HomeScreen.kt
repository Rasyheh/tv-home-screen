package com.rabuaysheh.tvcozyui.home

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.rabuaysheh.tvcozyui.calendar.CalendarActions
import com.rabuaysheh.tvcozyui.calendar.CalendarChip
import com.rabuaysheh.tvcozyui.calendar.CalendarRepository
import com.rabuaysheh.tvcozyui.calendar.CalendarScreen
import com.rabuaysheh.tvcozyui.calendar.SyncState
import java.time.YearMonth
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.rabuaysheh.tvcozyui.alert.AlertScheduler
import com.rabuaysheh.tvcozyui.data.CozySettings
import com.rabuaysheh.tvcozyui.data.LayoutStore
import com.rabuaysheh.tvcozyui.data.SettingsStore
import com.rabuaysheh.tvcozyui.photos.PhotoMode
import com.rabuaysheh.tvcozyui.photos.PhotoSlideshowState
import com.rabuaysheh.tvcozyui.photos.PhotoSource
import com.rabuaysheh.tvcozyui.photos.rememberPhotoSlideshow
import com.rabuaysheh.tvcozyui.prayer.DayLook
import com.rabuaysheh.tvcozyui.prayer.DayPrayers
import com.rabuaysheh.tvcozyui.prayer.Look
import com.rabuaysheh.tvcozyui.prayer.Prayer
import kotlinx.coroutines.delay
import com.rabuaysheh.tvcozyui.prayer.PrayerRow
import com.rabuaysheh.tvcozyui.prayer.PrayerTimesCalculator
import com.rabuaysheh.tvcozyui.rows.Catalog
import com.rabuaysheh.tvcozyui.rows.CatalogEntry
import com.rabuaysheh.tvcozyui.rows.CatalogSnapshot
import com.rabuaysheh.tvcozyui.rows.HomeLayout
import com.rabuaysheh.tvcozyui.rows.RowId
import com.rabuaysheh.tvcozyui.rows.TileImages
import com.rabuaysheh.tvcozyui.rows.TileKey
import com.rabuaysheh.tvcozyui.settings.LookNames
import com.rabuaysheh.tvcozyui.prayer.LookSetting
import com.rabuaysheh.tvcozyui.settings.PhotosStatus
import com.rabuaysheh.tvcozyui.settings.SettingsActions
import com.rabuaysheh.tvcozyui.settings.SettingsSheet
import com.rabuaysheh.tvcozyui.ui.components.CozyPanel
import com.rabuaysheh.tvcozyui.ui.components.LocalGlassPhoto
import com.rabuaysheh.tvcozyui.ui.components.CozyToast
import com.rabuaysheh.tvcozyui.ui.components.MenuItem
import com.rabuaysheh.tvcozyui.ui.components.PanelGroupLabel
import com.rabuaysheh.tvcozyui.ui.components.PanelPlacement
import com.rabuaysheh.tvcozyui.ui.components.firstFocus
import com.rabuaysheh.tvcozyui.ui.components.rememberToastState
import com.rabuaysheh.tvcozyui.ui.theme.CozyColors
import com.rabuaysheh.tvcozyui.ui.theme.CozyThemeId
import com.rabuaysheh.tvcozyui.ui.theme.CozyIcons
import com.rabuaysheh.tvcozyui.ui.theme.SafeArea
import com.rabuaysheh.tvcozyui.ui.theme.px
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class MenuTarget(val row: RowId, val tile: CatalogEntry, val anchor: Rect)

/** The cozy home screen, laid out on the hi-fi's 1920×1080 grid with its safe area. */
@Composable
fun HomeScreen(settings: CozySettings, store: SettingsStore, homePresses: Int = 0, idle: IdleWatch = remember { IdleWatch() }) {
    // Phase 8: Cozy Home is the Home screen, so Back on it does nothing (there's nowhere to go back to).
    // Registered first, so the panels' own Back handlers (Settings, picker, menu, Inputs) still win while open.
    BackHandler(enabled = true) {}
    val calculator = remember { PrayerTimesCalculator() }
    val now by rememberRiyadhNow()
    val date = now.toLocalDate()
    val today = remember(date) { calculator.timesFor(date) }
    // 0.9.0 prayer box: current prayer, next one with its countdown, and the five rows (all from :prayer).
    val prayerBox = remember(now) { PrayerRow.box(calculator, now) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val layoutStore = remember { LayoutStore(context) }
    val catalog = remember { Catalog(context) }
    val images = remember { TileImages(catalog) }

    // The layout as last read or edited (edits show at once; the save runs in the background).
    var layout by remember { mutableStateOf<HomeLayout?>(null) }
    LaunchedEffect(Unit) { layoutStore.layout.collect { layout = it } }
    var snapshot by remember { mutableStateOf<CatalogSnapshot?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { reload++ }
    PackageChanges { images.clear(); reload++ }
    val names = layout?.names
    LaunchedEffect(reload, names) {
        val current = layout ?: return@LaunchedEffect
        val fresh = withContext(Dispatchers.IO) { catalog.load(current.names) }
        prefetch(images, current, fresh)
        snapshot = fresh
    }

    val toast = rememberToastState()
    val slideshow = rememberPhotoSlideshow(now, settings.photoEvery)
    val photoLayers = rememberPhotoLayers(slideshow.photo)
    var settingsOpen by remember { mutableStateOf(false) }
    // Leaving Home (an app, an input) closes Settings, so coming back lands on the home screen.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { settingsOpen = false }
    var inputsPanel by remember { mutableStateOf(false) }
    var allApps by remember { mutableStateOf(false) }
    val allAppsRequester = remember { FocusRequester() }

    // 0.10.0 family calendar: read-only from Google with the TV's own account, last good copy on disk.
    val calendarRepo = remember { CalendarRepository(context) }
    val calendarSnapshot by calendarRepo.snapshot.collectAsState()
    val calendarState by calendarRepo.state.collectAsState()
    val calendarExtra by calendarRepo.extra.collectAsState()
    var calendarOpen by remember { mutableStateOf(false) }
    val calendarChipRequester = remember { FocusRequester() }
    // Asks Google only while Home (or the calendar on it) is on screen: on open, then every 5 minutes.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(Unit) {
        calendarRepo.load()
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                calendarRepo.refresh(DateLine.riyadhDate(java.time.ZonedDateTime.now()))
                delay(CalendarRepository.REFRESH_MS)
            }
        }
    }
    // Android's account picker and Google's one-time Allow screen; either way, try again when they close.
    val googleScreen = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        scope.launch { calendarRepo.refresh(DateLine.riyadhDate(java.time.ZonedDateTime.now())) }
    }
    var menu by remember { mutableStateOf<MenuTarget?>(null) }
    var pickerRow by remember { mutableStateOf<RowId?>(null) }
    var focusTarget by remember { mutableStateOf<Pair<RowId, String>?>(null) }
    var started by remember { mutableStateOf(false) }

    val rowFocus = remember { RowId.entries.associateWith { RowFocus() } }
    val settingsRequester = remember { FocusRequester() }
    val inputsRequester = remember { FocusRequester() }
    val firstItem = remember { FocusRequester() }

    val ready = layout != null && snapshot != null
    val present: (String) -> Boolean = { snapshot?.has(it) == true }
    fun tiles(row: RowId): List<CatalogEntry> {
        val l = layout ?: return emptyList()
        val s = snapshot ?: return emptyList()
        return l.visible(row) { s.has(it) }.map { s.byKey.getValue(it) }
    }
    fun edit(change: (HomeLayout) -> HomeLayout) {
        val old = layout ?: return
        val new = change(old)
        if (new == old) return
        layout = new
        scope.launch { layoutStore.save(new) }
    }
    fun open(tile: CatalogEntry) {
        if (!catalog.open(context, tile.key)) toast.show("Couldn't open ${tile.name}")
    }

    LaunchedEffect(ready) {
        if (ready && !started) {
            started = true
            focusTarget = RowId.WATCH to (tiles(RowId.WATCH).firstOrNull()?.key ?: ADD_KEY)
        }
    }

    // Phase 8: the Home button closes whatever is open and puts focus back on the first tile.
    LaunchedEffect(homePresses) {
        if (homePresses == 0 || !ready) return@LaunchedEffect
        settingsOpen = false
        inputsPanel = false
        allApps = false
        calendarOpen = false
        menu = null
        pickerRow = null
        focusTarget = RowId.WATCH to (tiles(RowId.WATCH).firstOrNull()?.key ?: ADD_KEY)
    }

    // 0.9.1 photo mode: after the chosen idle time with nothing open over Home and a photo to show.
    val homeIdle = !settingsOpen && !inputsPanel && !allApps && !calendarOpen && menu == null && pickerRow == null
    val hasPhoto = slideshow.photo != null
    // The timer reads the last key time only here, never in composition, so a key press doesn't recompose Home.
    LaunchedEffect(settings.photoModeAfter, homeIdle, hasPhoto) {
        val minutes = settings.photoModeAfter
        val wait = PhotoMode.idleMillis(minutes) ?: return@LaunchedEffect
        while (true) {
            val left = wait - idle.idleMillis()
            if (left > 0) {
                delay(left)
            } else {
                if (!idle.showing && PhotoMode.shouldStart(minutes, idle.idleMillis(), hasPhoto, homeIdle)) idle.showing = true
                delay(1_000)
            }
        }
    }
    // The USB drive pulled out (or every photo gone) ends photo mode.
    LaunchedEffect(hasPhoto) { if (!hasPhoto && idle.showing) idle.wake() }
    // Cards fade out (and back in) over 1 s.
    val photoModeShown by animateFloatAsState(if (idle.showing) 1f else 0f, tween(PHOTO_MODE_FADE_MS), label = "photo mode")

    // v2: the glass cards draw their piece of the photo's blurred copy behind their tint.
    CompositionLocalProvider(LocalGlassPhoto provides photoLayers.glass) {
    Box(Modifier.fillMaxSize().background(CozyColors.Background)) {
        // v2: the family photo fills the screen (or the glowing backdrop with no photo), with the dark fades.
        PhotoBackground(photoLayers)
        Column(
            Modifier
                .graphicsLayer { alpha = 1f - photoModeShown }
                .padding(start = SafeArea.SIDES.px, end = SafeArea.SIDES.px, top = SafeArea.TOP.px, bottom = SafeArea.BOTTOM.px),
        ) {
            TopBar(
                time = now.toLocalTime(),
                date = DateLine.riyadhDate(now),
                onInputs = { inputsPanel = true },
                onAllApps = { allApps = true },
                allAppsRequester = allAppsRequester,
                onSettings = { settingsOpen = true },
                settingsRequester = settingsRequester,
                inputsRequester = inputsRequester,
                calendarChip = {
                    CalendarChip(
                        snapshot = calendarSnapshot,
                        connected = calendarState !is SyncState.NotConnected,
                        now = now.toLocalDateTime(),
                        modifier = Modifier.focusRequester(calendarChipRequester),
                        onOpen = { calendarOpen = true },
                    )
                },
            )
            Spacer(Modifier.height(36.px))
            // 0.9.0: the 0.7 frame row is back: the photo card and, on its right, the prayer box.
            PhotoFrame(slideshow, showDate = settings.showPhotoDate) { m -> PrayerBoxCard(prayerBox, m) }
            Spacer(Modifier.height(40.px))
            if (ready) {
                val kids = rowFocus.getValue(RowId.KIDS)
                @Composable
                fun RowSlot(row: RowId, style: TileStyle, modifier: Modifier, bleedEnd: Int, endsAtEdge: Boolean, down: ((Float) -> FocusRequester)?) {
                    val focus = rowFocus.getValue(row)
                    AppRow(
                        label = row.label,
                        tiles = tiles(row),
                        style = style,
                        focus = focus,
                        images = images,
                        onOpen = ::open,
                        onHold = { tile ->
                            val anchor = focus.bounds[tile.key] ?: Rect.Zero
                            menu = MenuTarget(row, tile, anchor)
                        },
                        onAdd = {
                            val l = layout ?: return@AppRow
                            val s = snapshot ?: return@AppRow
                            if ((s.apps + s.inputs).all { l.isOnHome(it.key) }) {
                                toast.show("All apps are already on Home")
                            } else {
                                pickerRow = row
                            }
                        },
                        modifier = modifier,
                        bleedEnd = bleedEnd.px,
                        endsAtEdge = endsAtEdge,
                        down = down,
                        focusKey = focusTarget?.takeIf { it.first == row }?.second,
                        onFocused = { focusTarget = null },
                    )
                }
                // Down from Watch together always lands in Kids corner, on the nearest tile (hi-fi D-pad).
                RowSlot(RowId.WATCH, TileStyle.BIG, Modifier, SafeArea.SIDES, endsAtEdge = true) { x -> kids.nearest(x) }
                Spacer(Modifier.height(36.px))
                // Kids corner on the left line, Around the house ending on the right line (at least 64 px apart).
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(64.px, Alignment.End),
                ) {
                    RowSlot(RowId.KIDS, TileStyle.PILL, Modifier.weight(1f), 32, endsAtEdge = false, down = null)
                    RowSlot(RowId.HOUSE, TileStyle.SMALL, Modifier, SafeArea.SIDES, endsAtEdge = true, down = null)
                }
            }
        }

        // 0.9.1 photo mode over the home screen (under the toasts); composed only while it shows or fades.
        if (photoModeShown > 0f) {
            PhotoModeScreen(
                slideshow = slideshow,
                now = now,
                box = prayerBox,
                showClock = settings.photoModeClock,
                showDate = settings.showPhotoDate,
                modifier = Modifier.graphicsLayer { alpha = photoModeShown },
            )
        }

        TileMenu(
            target = menu,
            tilesOf = ::tiles,
            firstItem = firstItem,
            onDismiss = { t ->
                menu = null
                focusTarget = t.row to t.tile.key
            },
            onAction = { t, action ->
                menu = null
                val key = t.tile.key
                when (action) {
                    is MenuAction.Left -> {
                        edit { it.moveLeft(t.row, key, present) }
                        focusTarget = t.row to key
                    }
                    is MenuAction.Right -> {
                        edit { it.moveRight(t.row, key, present) }
                        focusTarget = t.row to key
                    }
                    is MenuAction.MoveTo -> {
                        edit { it.moveTo(t.row, key, action.to) }
                        focusTarget = action.to to key
                        toast.show("${t.tile.name} moved to ${action.to.label}")
                    }
                    is MenuAction.Remove -> {
                        val shown = tiles(t.row).map { it.key }
                        val i = shown.indexOf(key)
                        val next = shown.getOrNull(i - 1) ?: shown.getOrNull(i + 1) ?: ADD_KEY
                        edit { it.remove(t.row, key) }
                        focusTarget = t.row to next
                        toast.show("${t.tile.name} removed")
                    }
                }
            },
        )

        val pickRow = pickerRow
        val pickL = layout
        val pickS = snapshot
        CozyPanel(
            visible = pickRow != null && pickL != null && pickS != null,
            title = "Add to this row",
            onDismiss = {
                pickerRow = null
                if (pickRow != null) focusTarget = pickRow to ADD_KEY
            },
            firstFocus = firstItem,
            // Hi-fi: the whole picker is at most 860 px tall; ~90 of that is padding and title.
            maxHeight = 770.px,
        ) {
            if (pickRow != null && pickL != null && pickS != null) {
                val apps = pickS.apps.filter { !pickL.isOnHome(it.key) }
                val inputs = pickS.inputs.filter { !pickL.isOnHome(it.key) }
                val add = { entry: CatalogEntry ->
                    pickerRow = null
                    edit { it.add(pickRow, entry.key) }
                    focusTarget = pickRow to entry.key
                    toast.show("${entry.name} added")
                }
                apps.forEachIndexed { i, entry ->
                    MenuItem(CozyIcons.App, entry.name, { add(entry) }, Modifier.firstFocus(if (i == 0) firstItem else null))
                }
                if (inputs.isNotEmpty()) {
                    PanelGroupLabel("Inputs")
                    inputs.forEachIndexed { i, entry ->
                        MenuItem(inputIcon(entry), entry.name, { add(entry) }, Modifier.firstFocus(if (apps.isEmpty() && i == 0) firstItem else null))
                    }
                }
            }
        }

        val inputsList = snapshot?.inputs.orEmpty()
        val focusInput = inputsList.firstOrNull { it.connected && it.inputKind != com.rabuaysheh.tvcozyui.rows.InputKind.TUNER }
        CozyPanel(
            visible = inputsPanel,
            title = "Inputs",
            onDismiss = {
                inputsPanel = false
                runCatching { inputsRequester.requestFocus() }
            },
            placement = PanelPlacement.TopEnd(top = 168, end = SafeArea.SIDES),
            firstFocus = firstItem,
            width = 620.px,
            pointerFromEnd = INPUTS_POINTER_FROM_END,
            header = { InputsHeader() },
        ) {
            InputsHomeItem(
                onClick = {
                    inputsPanel = false
                    runCatching { inputsRequester.requestFocus() }
                },
                modifier = Modifier.firstFocus(if (focusInput == null) firstItem else null),
            )
            inputsList.forEach { entry ->
                InputsEntryItem(
                    entry = entry,
                    onClick = {
                        if (!entry.connected) {
                            toast.show("${entry.name}: nothing is plugged in")
                        } else {
                            inputsPanel = false
                            runCatching { inputsRequester.requestFocus() }
                            open(entry)
                        }
                    },
                    onHold = {
                        inputsPanel = false
                        if (layout?.isOnHome(entry.key) == true) {
                            toast.show("${entry.name} is already on Home")
                            runCatching { inputsRequester.requestFocus() }
                        } else {
                            edit { it.add(RowId.HOUSE, entry.key) }
                            focusTarget = RowId.HOUSE to entry.key
                            toast.show("${entry.name} added to Around the house")
                        }
                    },
                    modifier = Modifier.firstFocus(if (entry == focusInput) firstItem else null),
                )
            }
            InputsFooter()
        }

        // v2 All apps page; its banner cache lives only while it's open.
        val pageImages = remember(allApps) { TileImages(catalog) }
        AllAppsPage(
            visible = allApps,
            apps = snapshot?.apps.orEmpty(),
            images = pageImages,
            rowOf = { key -> layout?.let { l -> RowId.entries.firstOrNull { key in l.row(it) } } },
            onOpen = ::open,
            onAddTo = { entry, row ->
                edit { it.add(row, entry.key) }
                toast.show("${entry.name} added to ${row.label}")
            },
            onMoveTo = { entry, from, to ->
                edit { it.moveTo(from, entry.key, to) }
                toast.show("${entry.name} moved to ${to.label}")
            },
            onClose = {
                allApps = false
                scope.launch {
                    withFrameNanos { }
                    runCatching { allAppsRequester.requestFocus() }
                }
            },
        )

        SettingsSheet(
            visible = settingsOpen,
            settings = settings,
            today = today,
            version = remember { appVersion(context) },
            photos = photosStatus(slideshow),
            actions = object : SettingsActions {
                override fun look(setting: LookSetting) {
                    scope.launch { store.setLook(setting) }
                    toast.show(LookNames.getValue(setting).substringBefore(" ·"))
                }
                override fun previewDay() {
                    settingsOpen = false
                    runCatching { settingsRequester.requestFocus() }
                    scope.launch { runDayPreview(calculator, today) { toast.show(it) } }
                }
                override fun theme(theme: CozyThemeId) {
                    scope.launch { store.setTheme(theme) }
                    toast.show("${theme.english} theme")
                }
                override fun alert(prayer: Prayer, on: Boolean) {
                    scope.launch {
                        store.setAlert(prayer, on)
                        AlertScheduler.reschedule(context)
                    }
                    toast.show("${prayer.english} alert ${if (on) "on" else "off"}")
                }
                override fun autoAdhan(prayer: Prayer, on: Boolean) {
                    scope.launch { store.setAutoAdhan(prayer, on) }
                    toast.show("${prayer.english}: Adhan ${if (on) "plays by itself" else "on the Play button"}")
                }
                override fun photoModeAfter(minutes: Int) {
                    scope.launch { store.setPhotoModeAfter(minutes) }
                    toast.show(if (minutes == 0) "Photo mode off" else "Photo mode after ${PhotoMode.label(minutes)}")
                }
                override fun photoModeFor(minutes: Int) {
                    scope.launch { store.setPhotoModeFor(minutes) }
                    toast.show(if (minutes == 0) "Photo mode stays on" else "Photo mode for ${PhotoMode.labelFor(minutes)}")
                }
                override fun photoModeClock(on: Boolean) {
                    scope.launch { store.setPhotoModeClock(on) }
                    toast.show("Photo mode clock ${if (on) "on" else "off"}")
                }
                override fun showPhotoDate(on: Boolean) {
                    scope.launch { store.setShowPhotoDate(on) }
                    toast.show("Photo date ${if (on) "on" else "off"}")
                }
                override fun testAlert() {
                    if (!android.provider.Settings.canDrawOverlays(context)) {
                        toast.show("The card isn't allowed over other apps yet")
                    } else {
                        AlertScheduler.scheduleTest(context)
                        toast.show("Test alert in 10 s · open a show now")
                    }
                }
                override fun photoEvery(minutes: Int) {
                    scope.launch { store.setPhotoEvery(minutes) }
                    toast.show("New photo every $minutes minutes")
                }
                override fun photos() {
                    slideshow.rescanAndNext()
                    toast.show("Rescanning the USB drive…")
                }
                override fun systemSettings() {
                    runCatching {
                        context.startActivity(Intent(android.provider.Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }.onFailure { toast.show("Couldn't open System settings") }
                }
                override fun close() {
                    settingsOpen = false
                    runCatching { settingsRequester.requestFocus() }
                }
            },
        )

        CalendarScreen(
            visible = calendarOpen,
            today = date,
            snapshot = calendarSnapshot,
            eventsOn = { d -> calendarRepo.on(d, calendarSnapshot, calendarExtra) },
            state = calendarState,
            settings = settings,
            actions = object : CalendarActions {
                override fun setSound(on: Boolean) { scope.launch { store.setCalendarSound(on) } }
                override fun setHijri(on: Boolean) { scope.launch { store.setCalendarHijri(on) } }
                override fun setArabic(on: Boolean) { scope.launch { store.setCalendarArabic(on) } }
                override fun setMonthView(on: Boolean) { scope.launch { store.setCalendarMonth(on) } }
                override fun connect() {
                    runCatching { googleScreen.launch(calendarRepo.chooseAccountIntent()) }
                        .onFailure { toast.show("Couldn't open the account picker") }
                }
                override fun allow() {
                    val needs = calendarState as? SyncState.NeedsAllow ?: return
                    runCatching { googleScreen.launch(needs.intent) }.onFailure { toast.show("Couldn't open Google's Allow screen") }
                }
                override fun retry() { scope.launch { calendarRepo.refresh(date) } }
                override fun monthShown(month: YearMonth) { scope.launch { calendarRepo.ensureMonth(month, date) } }
            },
            onClose = {
                calendarOpen = false
                scope.launch {
                    withFrameNanos { }
                    runCatching { calendarChipRequester.requestFocus() }
                }
            },
        )

        CozyToast(toast)
    }
    }
}

/**
 * The popover's arrow sits under the Inputs button: its centre is 132 px from the panel's right edge
 * (Settings 76 + gap 18 + half of Inputs 38), so the 22 px arrow starts 121 px in.
 */
private const val INPUTS_POINTER_FROM_END = 121

private const val PHOTO_MODE_FADE_MS = 1000

private sealed interface MenuAction {
    data object Left : MenuAction
    data object Right : MenuAction
    data class MoveTo(val to: RowId) : MenuAction
    data object Remove : MenuAction
}

/** The hi-fi tile menu, under the tile (above if no room): Move left/right, Move to <row>, Remove. */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.TileMenu(
    target: MenuTarget?,
    tilesOf: (RowId) -> List<CatalogEntry>,
    firstItem: FocusRequester,
    onDismiss: (MenuTarget) -> Unit,
    onAction: (MenuTarget, MenuAction) -> Unit,
) {
    CozyPanel(
        visible = target != null,
        title = target?.tile?.name.orEmpty(),
        onDismiss = { target?.let(onDismiss) },
        placement = target?.let { PanelPlacement.Under(it.anchor) } ?: PanelPlacement.Center,
        firstFocus = firstItem,
    ) {
        val t = target ?: return@CozyPanel
        val shown = tilesOf(t.row).map { it.key }
        val i = shown.indexOf(t.tile.key)
        val items = buildList {
            if (i > 0) add(Triple(CozyIcons.Left, "Move left", MenuAction.Left))
            if (i in 0 until shown.lastIndex) add(Triple(CozyIcons.Right, "Move right", MenuAction.Right))
            RowId.entries.filter { it != t.row }.forEach { add(Triple(CozyIcons.Rows, "Move to ${it.label}", MenuAction.MoveTo(it))) }
            add(Triple(CozyIcons.Trash, "Remove from home", MenuAction.Remove))
        }
        items.forEachIndexed { n, (icon, label, action) ->
            MenuItem(
                icon = icon,
                label = label,
                onClick = { onAction(t, action) },
                modifier = Modifier.firstFocus(if (n == 0) firstItem else null),
                danger = action == MenuAction.Remove,
            )
        }
    }
}

/** Banners and icons for what's on Home, loaded before the rows first show (no pop-in). */
private suspend fun prefetch(images: TileImages, layout: HomeLayout, snapshot: CatalogSnapshot) {
    RowId.entries.forEach { row ->
        layout.visible(row) { snapshot.has(it) }.forEach { key ->
            val pkg = TileKey.packageOf(key) ?: return@forEach
            if (row == RowId.WATCH) images.load(TileImages.bannerId(pkg))
            images.load(TileImages.iconId(pkg))
        }
    }
}

/** Calls [onChange] when an app is installed, removed or updated, while Home is on screen. */
@Composable
private fun PackageChanges(onChange: () -> Unit) {
    val context = LocalContext.current
    val latest by androidx.compose.runtime.rememberUpdatedState(onChange)
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) = latest()
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { context.unregisterReceiver(receiver) }
    }
}

private fun photosStatus(s: PhotoSlideshowState): PhotosStatus = when (s.source) {
    null -> PhotosStatus("Looking for the USB drive…", connected = false)
    PhotoSource.NoPermission -> PhotosStatus("Photo access is off for Cozy Home", connected = false)
    PhotoSource.NoDrive -> PhotosStatus("No USB drive · plug one in with a CozyPhotos folder", connected = false)
    PhotoSource.Empty -> PhotosStatus("Connected · no photos in CozyPhotos", connected = true)
    is PhotoSource.Ready -> {
        val n = s.count
        PhotosStatus("Connected · CozyPhotos · $n ${if (n == 1) "photo" else "photos"}", connected = true)
    }
}

private fun appVersion(context: Context): String =
    runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()

/**
 * "Preview the day": the day/night look steps through the six moments of the day, 2.5 s each,
 * starting a minute after each one begins today. Only the pretend time changes; nothing is saved.
 */
private suspend fun runDayPreview(calculator: PrayerTimesCalculator, today: DayPrayers, say: (String) -> Unit) {
    val steps = listOf(
        today[Prayer.FAJR], today.sunrise, today[Prayer.DHUHR], today[Prayer.ASR], today[Prayer.MAGHRIB], today[Prayer.ISHA],
    )
    try {
        for (start in steps) {
            val t = start.plusMinutes(1)
            DayPreview.fakeNow = t
            val mood = DayLook.moodAt(calculator, t)
            say("${mood.english} · ${if (DayLook.lookAt(calculator, t) == Look.DAY) "day" else "night"} colours")
            delay(2_500)
        }
    } finally {
        DayPreview.fakeNow = null
    }
}
