package com.rabuaysheh.tvcozyui.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.rabuaysheh.tvcozyui.rows.HomeLayout
import com.rabuaysheh.tvcozyui.rows.LayoutCodec
import com.rabuaysheh.tvcozyui.rows.RowId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.homeStore by preferencesDataStore(name = "home_layout")

/**
 * The Home layout on disk (Jetpack DataStore, app-private, survives reboots and updates).
 * Nothing saved yet → the starting layout. Every edit writes the whole (tiny) layout.
 */
class LayoutStore(context: Context) {
    private val store = context.applicationContext.homeStore

    val layout: Flow<HomeLayout> = store.data.map { prefs ->
        if (prefs[VERSION] == null) {
            HomeLayout.STARTING
        } else {
            HomeLayout(
                rows = RowId.entries.associateWith { LayoutCodec.decodeRow(prefs[rowKey(it)]) },
                names = LayoutCodec.decodeNames(prefs[NAMES]),
            )
        }
    }

    suspend fun save(layout: HomeLayout) {
        store.edit { prefs ->
            prefs[VERSION] = 1
            RowId.entries.forEach { prefs[rowKey(it)] = LayoutCodec.encodeRow(layout.row(it)) }
            prefs[NAMES] = LayoutCodec.encodeNames(layout.names)
        }
    }

    private companion object {
        val VERSION = intPreferencesKey("version")
        val NAMES = stringPreferencesKey("names")
        fun rowKey(id: RowId): Preferences.Key<String> = stringPreferencesKey("row.${id.storeKey}")
    }
}
