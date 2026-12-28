package com.rabuaysheh.tvcozyui.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.rabuaysheh.tvcozyui.prayer.LookSetting
import com.rabuaysheh.tvcozyui.prayer.Prayer
import com.rabuaysheh.tvcozyui.photos.PhotoMode
import com.rabuaysheh.tvcozyui.photos.Slideshow
import com.rabuaysheh.tvcozyui.ui.theme.CozyThemeId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsStore by preferencesDataStore(name = "settings")

/** What the Settings panel controls. Defaults: Earthy brown, every prayer alert on, every Adhan plays by itself. */
data class CozySettings(
    /** 0.9.2: the app theme; replaces the old accent colour (whose stored key is no longer read). */
    val theme: CozyThemeId = CozyThemeId.EARTHY,
    val alerts: Set<Prayer> = Prayer.entries.toSet(),
    /** 0.8.0: prayers whose Adhan starts by itself with the card (replaces the old "Show Play Adhan" switch). */
    val autoAdhan: Set<Prayer> = Prayer.entries.toSet(),
    /** v2: day/night look. AUTO = night from Maghrib until sunrise. */
    val look: LookSetting = LookSetting.AUTO,
    /** 0.8.0: "Change photo every" 1 / 3 / 5 / 10 / 30 minutes (1 since 0.9.2). */
    val photoEvery: Int = Slideshow.INTERVAL_MINUTES,
    /** 0.9.1: photo mode after this many idle minutes (0 = Off). */
    val photoModeAfter: Int = PhotoMode.DEFAULT_AFTER,
    /** 0.9.2: how long photo mode keeps the screen awake before the TV may sleep (0 = Always). */
    val photoModeFor: Int = PhotoMode.DEFAULT_FOR,
    /** 0.9.1: photo mode's bottom-left card (clock and next prayer). */
    val photoModeClock: Boolean = true,
    /** 0.9.1: the photo's date on its caption / label. */
    val showPhotoDate: Boolean = true,
    /** 0.10.0 family calendar: the soft click on each remote key while the calendar is open. */
    val calendarSound: Boolean = true,
    /** 0.10.0: small Umm al-Qura day numbers in the calendar's days. */
    val calendarHijri: Boolean = true,
    /** 0.10.0: the calendar in Arabic, right to left (the rest of Cozy Home stays English). */
    val calendarArabic: Boolean = false,
    /** 0.10.0: month view (true) or week view. */
    val calendarMonth: Boolean = true,
)

/** Settings on disk (Jetpack DataStore, app-private). Read by the home screen and the alarm receivers. */
class SettingsStore(context: Context) {
    private val store = context.applicationContext.settingsStore

    val settings: Flow<CozySettings> = store.data.map { prefs ->
        CozySettings(
            theme = CozyThemeId.fromName(prefs[THEME]),
            alerts = prefs[ALERTS]?.let(::decodePrayers) ?: Prayer.entries.toSet(),
            autoAdhan = prefs[AUTO_ADHAN]?.let(::decodePrayers) ?: Prayer.entries.toSet(),
            look = prefs[LOOK]?.let { name -> LookSetting.entries.firstOrNull { it.name == name } } ?: LookSetting.AUTO,
            photoEvery = prefs[PHOTO_EVERY]?.takeIf { it in Slideshow.INTERVAL_CHOICES } ?: Slideshow.INTERVAL_MINUTES,
            photoModeAfter = PhotoMode.sanitize(prefs[PHOTO_MODE_AFTER]),
            photoModeFor = PhotoMode.sanitizeFor(prefs[PHOTO_MODE_FOR]),
            photoModeClock = prefs[PHOTO_MODE_CLOCK] ?: true,
            showPhotoDate = prefs[PHOTO_DATE] ?: true,
            calendarSound = prefs[CAL_SOUND] ?: true,
            calendarHijri = prefs[CAL_HIJRI] ?: true,
            calendarArabic = prefs[CAL_ARABIC] ?: false,
            calendarMonth = prefs[CAL_MONTH] ?: true,
        )
    }

    suspend fun setLook(look: LookSetting) = store.edit { it[LOOK] = look.name }

    suspend fun setPhotoEvery(minutes: Int) = store.edit { it[PHOTO_EVERY] = minutes }

    suspend fun setPhotoModeAfter(minutes: Int) = store.edit { it[PHOTO_MODE_AFTER] = PhotoMode.sanitize(minutes) }

    suspend fun setPhotoModeFor(minutes: Int) = store.edit { it[PHOTO_MODE_FOR] = PhotoMode.sanitizeFor(minutes) }

    suspend fun setPhotoModeClock(on: Boolean) = store.edit { it[PHOTO_MODE_CLOCK] = on }

    suspend fun setShowPhotoDate(on: Boolean) = store.edit { it[PHOTO_DATE] = on }

    suspend fun setCalendarSound(on: Boolean) = store.edit { it[CAL_SOUND] = on }

    suspend fun setCalendarHijri(on: Boolean) = store.edit { it[CAL_HIJRI] = on }

    suspend fun setCalendarArabic(on: Boolean) = store.edit { it[CAL_ARABIC] = on }

    suspend fun setCalendarMonth(on: Boolean) = store.edit { it[CAL_MONTH] = on }

    suspend fun current(): CozySettings = settings.first()

    suspend fun setTheme(theme: CozyThemeId) = store.edit { it[THEME] = theme.name }

    suspend fun setAlert(prayer: Prayer, on: Boolean) = store.edit { prefs ->
        val now = prefs[ALERTS]?.let(::decodePrayers) ?: Prayer.entries.toSet()
        prefs[ALERTS] = encodePrayers(if (on) now + prayer else now - prayer)
    }

    suspend fun setAutoAdhan(prayer: Prayer, on: Boolean) = store.edit { prefs ->
        val now = prefs[AUTO_ADHAN]?.let(::decodePrayers) ?: Prayer.entries.toSet()
        prefs[AUTO_ADHAN] = encodePrayers(if (on) now + prayer else now - prayer)
    }

    private companion object {
        // The old "accent" key (0.9.1 and earlier) is no longer read; Theme replaced it.
        val THEME = stringPreferencesKey("theme")
        val ALERTS = stringPreferencesKey("alerts")
        // The old "adhan_button" key (0.7.0 and earlier) is no longer read; the Play Adhan button
        // now shows whenever an Adhan file exists.
        val AUTO_ADHAN = stringPreferencesKey("auto_adhan")
        val LOOK = stringPreferencesKey("look")
        val PHOTO_EVERY = intPreferencesKey("photo_every")
        val PHOTO_MODE_AFTER = intPreferencesKey("photo_mode_after")
        val PHOTO_MODE_FOR = intPreferencesKey("photo_mode_for")
        val PHOTO_MODE_CLOCK = booleanPreferencesKey("photo_mode_clock")
        val PHOTO_DATE = booleanPreferencesKey("photo_date")
        val CAL_SOUND = booleanPreferencesKey("calendar_sound")
        val CAL_HIJRI = booleanPreferencesKey("calendar_hijri")
        val CAL_ARABIC = booleanPreferencesKey("calendar_arabic")
        val CAL_MONTH = booleanPreferencesKey("calendar_month")

        // "FAJR,ASR"; an empty string means every alert is off. Unknown names are ignored.
        fun encodePrayers(set: Set<Prayer>): String = Prayer.entries.filter { it in set }.joinToString(",") { it.name }
        fun decodePrayers(text: String): Set<Prayer> =
            text.split(',').mapNotNull { name -> Prayer.entries.firstOrNull { it.name == name } }.toSet()
    }
}
