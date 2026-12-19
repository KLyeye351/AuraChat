package com.aurachat.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.aurachat.app.data.model.ThinkingEffort
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "aurachat_settings")

enum class ThemeMode(val label: String) {
    SYSTEM("跟随系统"),
    LIGHT("浅色"),
    DARK("深色");

    companion object {
        fun fromNameSafe(name: String?): ThemeMode =
            entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}

data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val systemPrompt: String = DEFAULT_SYSTEM_PROMPT,
    val temperature: Float = 0.7f,
    val imageMaxDimension: Int = 1280,
    val thinkingEffort: ThinkingEffort = ThinkingEffort.AUTO
) {
    companion object {
        const val DEFAULT_SYSTEM_PROMPT =
            "你是一个简洁、准确、条理清晰的 AI 助手。回答尽量直接重点，支持 Markdown 排版。"
    }
}

class AppPreferences(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SYSTEM_PROMPT = stringPreferencesKey("system_prompt")
        val TEMPERATURE = floatPreferencesKey("temperature")
        val IMAGE_MAX_DIMENSION = intPreferencesKey("image_max_dimension")
        val THINKING_EFFORT = stringPreferencesKey("thinking_effort")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            themeMode = ThemeMode.fromNameSafe(prefs[Keys.THEME_MODE]),
            systemPrompt = prefs[Keys.SYSTEM_PROMPT] ?: UserSettings.DEFAULT_SYSTEM_PROMPT,
            temperature = (prefs[Keys.TEMPERATURE] ?: 0.7f).coerceIn(0f, 1.5f),
            imageMaxDimension = prefs[Keys.IMAGE_MAX_DIMENSION] ?: 1280,
            thinkingEffort = ThinkingEffort.fromNameSafe(prefs[Keys.THINKING_EFFORT])
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setSystemPrompt(prompt: String) {
        context.dataStore.edit { it[Keys.SYSTEM_PROMPT] = prompt }
    }

    suspend fun setTemperature(value: Float) {
        context.dataStore.edit { it[Keys.TEMPERATURE] = value.coerceIn(0f, 1.5f) }
    }

    suspend fun setImageMaxDimension(maxDim: Int) {
        context.dataStore.edit { it[Keys.IMAGE_MAX_DIMENSION] = maxDim }
    }

    suspend fun setThinkingEffort(effort: ThinkingEffort) {
        context.dataStore.edit { it[Keys.THINKING_EFFORT] = effort.name }
    }
}
