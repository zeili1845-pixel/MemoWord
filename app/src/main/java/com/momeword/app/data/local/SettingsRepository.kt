package com.momeword.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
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
import com.momeword.app.domain.model.RetentionEngine
import com.momeword.app.domain.model.ThemePreference
import com.momeword.app.domain.model.UserMemoryProfile
import com.momeword.app.domain.model.UserSettingsUi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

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
            memoryProfile = parseMemoryProfile(prefs),
            onboardingCompleted = prefs[KEY_ONBOARDING_COMPLETED] ?: false
        )
    }

    val memoryProfileFlow: Flow<UserMemoryProfile> = dataStore.data
        .map(::parseMemoryProfile)
        .distinctUntilChanged()

    private fun parseMemoryProfile(prefs: Preferences): UserMemoryProfile = UserMemoryProfile(
        decayExponent = (prefs[KEY_PROFILE_DECAY_EXPONENT] ?: RetentionEngine.DEFAULT_DECAY_EXPONENT)
            .coerceIn(RetentionEngine.MIN_DECAY_EXPONENT, RetentionEngine.MAX_DECAY_EXPONENT),
        stabilityScale = (prefs[KEY_PROFILE_STABILITY_SCALE] ?: 1.0)
            .coerceIn(RetentionEngine.MIN_STABILITY_SCALE, RetentionEngine.MAX_STABILITY_SCALE),
        initialEncodingFactor = (prefs[KEY_PROFILE_INITIAL_ENCODING] ?: 1.0)
            .coerceIn(RetentionEngine.MIN_INITIAL_ENCODING, RetentionEngine.MAX_INITIAL_ENCODING),
        lapseRecoveryFactor = (prefs[KEY_PROFILE_LAPSE_RECOVERY] ?: 1.0)
            .coerceIn(RetentionEngine.MIN_LAPSE_RECOVERY, RetentionEngine.MAX_LAPSE_RECOVERY),
        totalObservations = (prefs[KEY_PROFILE_TOTAL_OBS] ?: 0).coerceAtLeast(0),
        knownCount = (prefs[KEY_PROFILE_KNOWN_COUNT] ?: 0).coerceAtLeast(0),
        vagueCount = (prefs[KEY_PROFILE_VAGUE_COUNT] ?: 0).coerceAtLeast(0),
        forgotCount = (prefs[KEY_PROFILE_FORGOT_COUNT] ?: 0).coerceAtLeast(0),
        ewmaResidual = (prefs[KEY_PROFILE_EWMA_RESIDUAL] ?: 0.0).coerceIn(-1.0, 1.0),
        ewmaBrierError = (prefs[KEY_PROFILE_EWMA_BRIER] ?: 0.12).coerceIn(0.0, 1.0),
        lastCalibratedAt = prefs[KEY_PROFILE_LAST_CALIBRATED_AT] ?: 0L
    )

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

    suspend fun updateMemoryProfile(profile: UserMemoryProfile) {
        dataStore.edit {
            it[KEY_PROFILE_DECAY_EXPONENT] = profile.decayExponent
                .coerceIn(RetentionEngine.MIN_DECAY_EXPONENT, RetentionEngine.MAX_DECAY_EXPONENT)
            it[KEY_PROFILE_STABILITY_SCALE] = profile.stabilityScale
                .coerceIn(RetentionEngine.MIN_STABILITY_SCALE, RetentionEngine.MAX_STABILITY_SCALE)
            it[KEY_PROFILE_INITIAL_ENCODING] = profile.initialEncodingFactor
                .coerceIn(RetentionEngine.MIN_INITIAL_ENCODING, RetentionEngine.MAX_INITIAL_ENCODING)
            it[KEY_PROFILE_LAPSE_RECOVERY] = profile.lapseRecoveryFactor
                .coerceIn(RetentionEngine.MIN_LAPSE_RECOVERY, RetentionEngine.MAX_LAPSE_RECOVERY)
            it[KEY_PROFILE_TOTAL_OBS] = profile.totalObservations.coerceAtLeast(0)
            it[KEY_PROFILE_KNOWN_COUNT] = profile.knownCount.coerceAtLeast(0)
            it[KEY_PROFILE_VAGUE_COUNT] = profile.vagueCount.coerceAtLeast(0)
            it[KEY_PROFILE_FORGOT_COUNT] = profile.forgotCount.coerceAtLeast(0)
            it[KEY_PROFILE_EWMA_RESIDUAL] = profile.ewmaResidual.coerceIn(-1.0, 1.0)
            it[KEY_PROFILE_EWMA_BRIER] = profile.ewmaBrierError.coerceIn(0.0, 1.0)
            it[KEY_PROFILE_LAST_CALIBRATED_AT] = profile.lastCalibratedAt
        }
    }

    suspend fun resetMemoryProfile() {
        updateMemoryProfile(UserMemoryProfile.DEFAULT)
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
        private val KEY_PROFILE_DECAY_EXPONENT = doublePreferencesKey("profile_decay_exponent")
        private val KEY_PROFILE_STABILITY_SCALE = doublePreferencesKey("profile_stability_scale")
        private val KEY_PROFILE_INITIAL_ENCODING = doublePreferencesKey("profile_initial_encoding")
        private val KEY_PROFILE_LAPSE_RECOVERY = doublePreferencesKey("profile_lapse_recovery")
        private val KEY_PROFILE_TOTAL_OBS = intPreferencesKey("profile_total_obs")
        private val KEY_PROFILE_KNOWN_COUNT = intPreferencesKey("profile_known_count")
        private val KEY_PROFILE_VAGUE_COUNT = intPreferencesKey("profile_vague_count")
        private val KEY_PROFILE_FORGOT_COUNT = intPreferencesKey("profile_forgot_count")
        private val KEY_PROFILE_EWMA_RESIDUAL = doublePreferencesKey("profile_ewma_residual")
        private val KEY_PROFILE_EWMA_BRIER = doublePreferencesKey("profile_ewma_brier")
        private val KEY_PROFILE_LAST_CALIBRATED_AT = longPreferencesKey("profile_last_calibrated_at")
    }
}
