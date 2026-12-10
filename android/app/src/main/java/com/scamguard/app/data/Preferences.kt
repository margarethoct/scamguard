package com.scamguard.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.appcompat.app.AppCompatDelegate
import kotlinx.coroutines.flow.map

private val Context.store by preferencesDataStore("preferences")

enum class Appearance(val nightMode: Int) {
    SYSTEM(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM),
    LIGHT(AppCompatDelegate.MODE_NIGHT_NO),
    DARK(AppCompatDelegate.MODE_NIGHT_YES)
}

data class Preferences(val welcomed: Boolean, val appearance: Appearance, val history: Boolean)

class PreferenceRepository(context: Context) {
    private val store = context.applicationContext.store
    private val welcomed = booleanPreferencesKey("welcomed")
    private val theme = stringPreferencesKey("appearance")
    private val history = booleanPreferencesKey("save_history")

    val values = store.data.map { prefs ->
        Preferences(prefs[welcomed] ?: false,
            Appearance.entries.firstOrNull { it.name == prefs[theme] } ?: Appearance.SYSTEM,
            prefs[history] ?: true)
    }

    suspend fun welcome(complete: Boolean = true) { store.edit { it[welcomed] = complete } }
    suspend fun appearance(value: Appearance) { store.edit { it[theme] = value.name } }
    suspend fun history(value: Boolean) { store.edit { it[history] = value } }
}
