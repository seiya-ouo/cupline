package dev.seiya.cupline.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.seiya.cupline.core.ai.AiConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

class SettingsRepository(private val context: Context) {

    val defaultUnit: Flow<String> = context.settingsDataStore.data.map { it[KEY_UNIT] ?: "ml" }
    val themeMode: Flow<String> = context.settingsDataStore.data.map { it[KEY_THEME] ?: "dark" }
    val accentMode: Flow<String> = context.settingsDataStore.data.map { it[KEY_ACCENT] ?: "amber" }
    val cupMl: Flow<Int> = context.settingsDataStore.data.map { it[KEY_CUP_ML] ?: 500 }

    val provider: Flow<String> = context.settingsDataStore.data.map { it[KEY_PROVIDER] ?: "DeepSeek" }
    val baseUrl: Flow<String> = context.settingsDataStore.data.map {
        it[KEY_BASE_URL] ?: "https://api.deepseek.com/v1"
    }
    val model: Flow<String> = context.settingsDataStore.data.map { it[KEY_MODEL] ?: "deepseek-chat" }
    val hasApiKey: Flow<Boolean> = context.settingsDataStore.data.map { !it[KEY_KEY].isNullOrBlank() }

    suspend fun setDefaultUnit(value: String) {
        context.settingsDataStore.edit { it[KEY_UNIT] = value }
    }

    suspend fun setThemeMode(value: String) {
        context.settingsDataStore.edit { it[KEY_THEME] = value }
    }

    suspend fun setAccentMode(value: String) {
        context.settingsDataStore.edit { it[KEY_ACCENT] = value }
    }

    suspend fun setCupMl(value: Int) {
        context.settingsDataStore.edit { it[KEY_CUP_ML] = value.coerceIn(80, 900) }
    }

    /** 保存 AI 配置；apiKey 留空表示不修改已保存的 Key。 */
    suspend fun saveAiConfig(config: AiConfig) {
        context.settingsDataStore.edit { prefs ->
            prefs[KEY_PROVIDER] = config.provider
            prefs[KEY_BASE_URL] = config.baseUrl
            prefs[KEY_MODEL] = config.model
            prefs[KEY_TEMPERATURE] = config.temperature.toString()
            if (config.apiKey.isNotBlank()) {
                prefs[KEY_KEY] = SecretCrypto.encrypt(config.apiKey.trim())
            }
        }
    }

    suspend fun clearAiKey() {
        context.settingsDataStore.edit { it.remove(KEY_KEY) }
    }

    suspend fun aiConfig(): AiConfig {
        val prefs = context.settingsDataStore.data.first()
        return AiConfig(
            provider = prefs[KEY_PROVIDER] ?: "DeepSeek",
            baseUrl = prefs[KEY_BASE_URL] ?: "https://api.deepseek.com/v1",
            model = prefs[KEY_MODEL] ?: "deepseek-chat",
            apiKey = prefs[KEY_KEY]?.let { SecretCrypto.decrypt(it) }.orEmpty(),
            temperature = prefs[KEY_TEMPERATURE]?.toDoubleOrNull() ?: 0.4,
        )
    }

    private companion object {
        val KEY_UNIT = stringPreferencesKey("default_unit")
        val KEY_THEME = stringPreferencesKey("theme_mode")
        val KEY_ACCENT = stringPreferencesKey("theme_accent")
        val KEY_CUP_ML = intPreferencesKey("cup_ml")
        val KEY_PROVIDER = stringPreferencesKey("ai_provider")
        val KEY_BASE_URL = stringPreferencesKey("ai_base_url")
        val KEY_MODEL = stringPreferencesKey("ai_model")
        val KEY_TEMPERATURE = stringPreferencesKey("ai_temperature")
        val KEY_KEY = stringPreferencesKey("ai_key_cipher")
    }
}
