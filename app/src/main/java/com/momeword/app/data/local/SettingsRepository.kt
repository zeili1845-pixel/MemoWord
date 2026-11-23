package com.momeword.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.momeword.app.domain.model.AccentPreference
import com.momeword.app.domain.model.AiConfigUi
import com.momeword.app.domain.model.AiProviderPreset
import com.momeword.app.domain.model.AppIconStyle
import com.momeword.app.domain.model.ThemePreference
import com.momeword.app.domain.model.UserSettingsUi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "momeword_settings")

class SettingsRepository(context: Context) {

    private val dataStore = context.settingsDataStore
    private val secureKeyStore = SecureKeyStore(context)
    private val apiKeyFlow = MutableStateFlow(secureKeyStore.loadApiKey())

    val settingsFlow: Flow<UserSettingsUi> = combine(dataStore.data, apiKeyFlow) { prefs, apiKey ->
        val preset = AiProviderPreset.fromId(prefs[KEY_AI_PRESET] ?: AiProviderPreset.DEEPSEEK.id)
        val baseUrl = prefs[KEY_AI_BASE_URL] ?: preset.defaultBaseUrl
        val modelName = prefs[KEY_AI_MODEL] ?: preset.defaultModel
        UserSettingsUi(
            dailyGoal = prefs[KEY_DAILY_GOAL] ?: 20,
            retentionThreshold = prefs[KEY_RETENTION_THRESHOLD] ?: 0.75f,
            includePhrasesInReview = prefs[KEY_INCLUDE_PHRASES] ?: true,
            includeIdiomsInReview = prefs[KEY_INCLUDE_IDIOMS] ?: true,
            themePreference = ThemePreference.fromKey(prefs[KEY_THEME] ?: ThemePreference.SYSTEM.key),
            accentPreference = AccentPreference.fromKey(prefs[KEY_ACCENT] ?: AccentPreference.US.key),
            autoPronounce = prefs[KEY_AUTO_PRONOUNCE] ?: true,
            dndEnabled = prefs[KEY_DND_ENABLED] ?: true,
            dndStartHour = prefs[KEY_DND_START] ?: 23,
            dndEndHour = prefs[KEY_DND_END] ?: 7,
            appIconStyle = AppIconStyle.fromKey(prefs[KEY_APP_ICON] ?: AppIconStyle.ABYSSAL.key),
            customIconPath = prefs[KEY_CUSTOM_ICON_PATH] ?: "",
            customIconLabel = prefs[KEY_CUSTOM_ICON_LABEL] ?: "MomeWord",
            customIconVersion = prefs[KEY_CUSTOM_ICON_VERSION] ?: 0L,
            aiConfig = AiConfigUi(
                preset = preset,
                baseUrl = baseUrl,
                modelName = modelName,
                apiKey = apiKey,
                isConfigured = apiKey.isNotBlank() && baseUrl.isNotBlank() && modelName.isNotBlank()
            ),
            onboardingCompleted = prefs[KEY_ONBOARDING_COMPLETED] ?: false
        )
    }

    val onboardingCompletedFlow: Flow<Boolean> = dataStore.data.combine(apiKeyFlow) { prefs, _ ->
        prefs[KEY_ONBOARDING_COMPLETED] ?: false
    }

    suspend fun getCurrentSettings(): UserSettingsUi = settingsFlow.first()

    suspend fun updateDailyGoal(goal: Int) {
        dataStore.edit { it[KEY_DAILY_GOAL] = goal.coerceIn(5, 200) }
    }

    suspend fun updateRetentionThreshold(threshold: Float) {
        dataStore.edit { it[KEY_RETENTION_THRESHOLD] = threshold.coerceIn(0.50f, 0.95f) }
    }

    suspend fun updateIncludePhrases(include: Boolean) {
        dataStore.edit { it[KEY_INCLUDE_PHRASES] = include }
    }

    suspend fun updateIncludeIdioms(include: Boolean) {
        dataStore.edit { it[KEY_INCLUDE_IDIOMS] = include }
    }

    suspend fun updateTheme(theme: ThemePreference) {
        dataStore.edit { it[KEY_THEME] = theme.key }
    }

    suspend fun updateAccent(accent: AccentPreference) {
        dataStore.edit { it[KEY_ACCENT] = accent.key }
    }

    suspend fun updateAutoPronounce(enabled: Boolean) {
        dataStore.edit { it[KEY_AUTO_PRONOUNCE] = enabled }
    }

    suspend fun updateDnd(enabled: Boolean, startHour: Int, endHour: Int) {
        dataStore.edit {
            it[KEY_DND_ENABLED] = enabled
            it[KEY_DND_START] = startHour.coerceIn(0, 23)
            it[KEY_DND_END] = endHour.coerceIn(0, 23)
        }
    }

    suspend fun updateAppIconStyle(style: AppIconStyle) {
        dataStore.edit { it[KEY_APP_ICON] = style.key }
    }

    suspend fun updateCustomIcon(path: String, version: Long) {
        dataStore.edit {
            it[KEY_CUSTOM_ICON_PATH] = path
            it[KEY_CUSTOM_ICON_VERSION] = version
        }
    }

    suspend fun updateCustomIconLabel(label: String) {
        dataStore.edit { it[KEY_CUSTOM_ICON_LABEL] = label.trim().ifBlank { "MomeWord" }.take(24) }
    }

    suspend fun clearCustomIcon() {
        dataStore.edit {
            it[KEY_CUSTOM_ICON_PATH] = ""
            it[KEY_CUSTOM_ICON_VERSION] = System.currentTimeMillis()
        }
    }

    suspend fun updateAiConfig(preset: AiProviderPreset, baseUrl: String, modelName: String, apiKey: String) {
        val cleanKey = apiKey.trim()
        secureKeyStore.saveApiKey(cleanKey)
        apiKeyFlow.value = cleanKey
        dataStore.edit {
            it[KEY_AI_PRESET] = preset.id
            it[KEY_AI_BASE_URL] = baseUrl.trim()
            it[KEY_AI_MODEL] = modelName.trim()
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { it[KEY_ONBOARDING_COMPLETED] = completed }
    }

    companion object {
        private val KEY_DAILY_GOAL = intPreferencesKey("daily_goal")
        private val KEY_RETENTION_THRESHOLD = floatPreferencesKey("retention_threshold")
        private val KEY_INCLUDE_PHRASES = booleanPreferencesKey("include_phrases_in_review")
        private val KEY_INCLUDE_IDIOMS = booleanPreferencesKey("include_idioms_in_review")
        private val KEY_THEME = stringPreferencesKey("theme_pref")
        private val KEY_ACCENT = stringPreferencesKey("accent_pref")
        private val KEY_AUTO_PRONOUNCE = booleanPreferencesKey("auto_pronounce")
        private val KEY_DND_ENABLED = booleanPreferencesKey("dnd_enabled")
        private val KEY_DND_START = intPreferencesKey("dnd_start_hour")
        private val KEY_DND_END = intPreferencesKey("dnd_end_hour")
        private val KEY_AI_PRESET = stringPreferencesKey("ai_preset")
        private val KEY_AI_BASE_URL = stringPreferencesKey("ai_base_url")
        private val KEY_AI_MODEL = stringPreferencesKey("ai_model")
        private val KEY_APP_ICON = stringPreferencesKey("app_icon_style")
        private val KEY_CUSTOM_ICON_PATH = stringPreferencesKey("custom_icon_path")
        private val KEY_CUSTOM_ICON_LABEL = stringPreferencesKey("custom_icon_label")
        private val KEY_CUSTOM_ICON_VERSION = longPreferencesKey("custom_icon_version")
        private val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }
}
