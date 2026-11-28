package com.rabuaysheh.tvcozyui.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.rabuaysheh.tvcozyui.prayer.LookSetting
import com.rabuaysheh.tvcozyui.prayer.Prayer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsStore by preferencesDataStore(name = "settings")

/** What the Settings panel controls. Defaults: amber, every prayer alert on, "Play Adhan" shown. */
data class CozySettings(
    val accent: Int = 0,
    val alerts: Set<Prayer> = Prayer.entries.toSet(),
    val adhanButton: Boolean = true,
    /** v2: day/night look. AUTO = night from Maghrib until sunrise. */
    val look: LookSetting = LookSetting.AUTO,
)

/** Settings on disk (Jetpack DataStore, app-private). Read by the home screen and the alarm receivers. */
class SettingsStore(context: Context) {
    private val store = context.applicationContext.settingsStore

    val settings: Flow<CozySettings> = store.data.map { prefs ->
        CozySettings(
            accent = prefs[ACCENT] ?: 0,
            alerts = prefs[ALERTS]?.let(::decodePrayers) ?: Prayer.entries.toSet(),
            adhanButton = prefs[ADHAN_BUTTON] ?: true,
            look = prefs[LOOK]?.let { name -> LookSetting.entries.firstOrNull { it.name == name } } ?: LookSetting.AUTO,
        )
    }

    suspend fun setLook(look: LookSetting) = store.edit { it[LOOK] = look.name }

    suspend fun current(): CozySettings = settings.first()

    suspend fun setAccent(index: Int) = store.edit { it[ACCENT] = index }

    suspend fun setAlert(prayer: Prayer, on: Boolean) = store.edit { prefs ->
        val now = prefs[ALERTS]?.let(::decodePrayers) ?: Prayer.entries.toSet()
        prefs[ALERTS] = encodePrayers(if (on) now + prayer else now - prayer)
    }

    suspend fun setAdhanButton(on: Boolean) = store.edit { it[ADHAN_BUTTON] = on }

    private companion object {
        val ACCENT = intPreferencesKey("accent")
        val ALERTS = stringPreferencesKey("alerts")
        val ADHAN_BUTTON = booleanPreferencesKey("adhan_button")
        val LOOK = stringPreferencesKey("look")

        // "FAJR,ASR"; an empty string means every alert is off. Unknown names are ignored.
        fun encodePrayers(set: Set<Prayer>): String = Prayer.entries.filter { it in set }.joinToString(",") { it.name }
        fun decodePrayers(text: String): Set<Prayer> =
            text.split(',').mapNotNull { name -> Prayer.entries.firstOrNull { it.name == name } }.toSet()
    }
}
