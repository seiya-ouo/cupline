package dev.seiya.cupline.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

class SettingsRepository(private val context: Context) {

    val defaultUnit: Flow<String> = context.settingsDataStore.data.map { it[KEY_UNIT] ?: "ml" }
    val themeMode: Flow<String> = context.settingsDataStore.data.map { it[KEY_THEME] ?: "dark" }

    suspend fun setDefaultUnit(value: String) {
        context.settingsDataStore.edit { it[KEY_UNIT] = value }
    }

    suspend fun setThemeMode(value: String) {
        context.settingsDataStore.edit { it[KEY_THEME] = value }
    }

    private companion object {
        val KEY_UNIT = stringPreferencesKey("default_unit")
        val KEY_THEME = stringPreferencesKey("theme_mode")
    }
}
