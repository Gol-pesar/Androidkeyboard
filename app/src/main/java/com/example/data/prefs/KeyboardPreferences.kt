package com.example.data.prefs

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
import com.example.domain.model.BuiltInThemes
import com.example.domain.model.KeyboardHeightPreset
import com.example.domain.model.KeyboardSettings
import com.example.domain.model.OneHandedMode
import com.example.domain.model.SpacebarGestureMode
import com.example.domain.model.TypingStats
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private val Context.keyboardDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "swiftflow_keyboard_prefs"
)

class KeyboardPreferences(private val context: Context) {

    private object Keys {
        val ACTIVE_THEME_ID = stringPreferencesKey("active_theme_id")
        val ACTIVE_LANGUAGES = stringPreferencesKey("active_languages")
        val CURRENT_LANGUAGE = stringPreferencesKey("current_language")
        val SHOW_NUMBER_ROW = booleanPreferencesKey("show_number_row")
        val SHOW_SECONDARY_HINTS = booleanPreferencesKey("show_secondary_hints")
        val SHOW_KEY_POPUP = booleanPreferencesKey("show_key_popup")
        val GLIDE_TYPING = booleanPreferencesKey("glide_typing")
        val AUTO_CORRECT = booleanPreferencesKey("auto_correct")
        val AUTO_CAPITALIZE = booleanPreferencesKey("auto_capitalize")
        val DOUBLE_SPACE_PERIOD = booleanPreferencesKey("double_space_period")
        val SMART_FINGLISH = booleanPreferencesKey("smart_finglish")
        val AUTO_DETECT_LANG = booleanPreferencesKey("auto_detect_lang")
        val LOCALIZED_DIGITS = booleanPreferencesKey("localized_digits")
        val EMOJI_PREDICTIONS = booleanPreferencesKey("emoji_predictions")
        val HAPTIC_ENABLED = booleanPreferencesKey("haptic_enabled")
        val HAPTIC_DURATION = intPreferencesKey("haptic_duration")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HEIGHT_PRESET = stringPreferencesKey("height_preset")
        val ONE_HANDED_MODE = stringPreferencesKey("one_handed_mode")
        val SPACEBAR_GESTURE = stringPreferencesKey("spacebar_gesture")
        val INCOGNITO_MODE = booleanPreferencesKey("incognito_mode")
        val TOOLBAR_EXPANDED = booleanPreferencesKey("toolbar_expanded")

        val STAT_KEYSTROKES = longPreferencesKey("stat_keystrokes")
        val STAT_WORDS = longPreferencesKey("stat_words")
        val STAT_FLOW_WORDS = longPreferencesKey("stat_flow_words")
        val STAT_FLOW_METERS = floatPreferencesKey("stat_flow_meters")
        val STAT_PREDICTIONS = longPreferencesKey("stat_predictions")
        val STAT_AUTOCORRECTS = longPreferencesKey("stat_autocorrects")
    }

    val settingsFlow: Flow<KeyboardSettings> = context.keyboardDataStore.data.map { p ->
        val rawLangs = p[Keys.ACTIVE_LANGUAGES] ?: "fa,en"
        val langs = rawLangs.split(",").filter { it.isNotBlank() }.ifEmpty { listOf("fa", "en") }
        val currentLang = p[Keys.CURRENT_LANGUAGE]?.takeIf { it in langs } ?: langs.first()
        KeyboardSettings(
            activeThemeId = p[Keys.ACTIVE_THEME_ID] ?: BuiltInThemes.SwiftKeyPitch.id,
            activeLanguageCodes = langs,
            currentLanguageCode = currentLang,
            showNumberRow = p[Keys.SHOW_NUMBER_ROW] ?: true,
            showSecondaryHints = p[Keys.SHOW_SECONDARY_HINTS] ?: true,
            showKeyPopup = p[Keys.SHOW_KEY_POPUP] ?: true,
            glideTypingEnabled = p[Keys.GLIDE_TYPING] ?: true,
            autoCorrectEnabled = p[Keys.AUTO_CORRECT] ?: true,
            autoCapitalize = p[Keys.AUTO_CAPITALIZE] ?: true,
            doubleSpacePeriod = p[Keys.DOUBLE_SPACE_PERIOD] ?: true,
            smartFinglishEnabled = p[Keys.SMART_FINGLISH] ?: true,
            autoDetectLanguage = p[Keys.AUTO_DETECT_LANG] ?: true,
            useLocalizedDigits = p[Keys.LOCALIZED_DIGITS] ?: false,
            emojiPredictionsEnabled = p[Keys.EMOJI_PREDICTIONS] ?: true,
            hapticEnabled = p[Keys.HAPTIC_ENABLED] ?: true,
            hapticDurationMs = p[Keys.HAPTIC_DURATION] ?: 18,
            soundEnabled = p[Keys.SOUND_ENABLED] ?: true,
            heightPreset = runCatching {
                KeyboardHeightPreset.valueOf(p[Keys.HEIGHT_PRESET] ?: "")
            }.getOrDefault(KeyboardHeightPreset.STANDARD),
            oneHandedMode = runCatching {
                OneHandedMode.valueOf(p[Keys.ONE_HANDED_MODE] ?: "")
            }.getOrDefault(OneHandedMode.OFF),
            spacebarGestureMode = runCatching {
                SpacebarGestureMode.valueOf(p[Keys.SPACEBAR_GESTURE] ?: "")
            }.getOrDefault(SpacebarGestureMode.SWITCH_LANGUAGE),
            incognitoMode = p[Keys.INCOGNITO_MODE] ?: false,
            toolbarExpanded = p[Keys.TOOLBAR_EXPANDED] ?: true
        )
    }.distinctUntilChanged()

    val statsFlow: Flow<TypingStats> = context.keyboardDataStore.data.map { p ->
        TypingStats(
            totalKeystrokes = p[Keys.STAT_KEYSTROKES] ?: 0L,
            totalWords = p[Keys.STAT_WORDS] ?: 0L,
            flowWords = p[Keys.STAT_FLOW_WORDS] ?: 0L,
            flowDistanceMeters = p[Keys.STAT_FLOW_METERS] ?: 0f,
            predictionsAccepted = p[Keys.STAT_PREDICTIONS] ?: 0L,
            autoCorrections = p[Keys.STAT_AUTOCORRECTS] ?: 0L
        )
    }.distinctUntilChanged()

    suspend fun updateSettings(transform: (KeyboardSettings) -> KeyboardSettings) {
        context.keyboardDataStore.edit { prefs ->
            val rawLangs = prefs[Keys.ACTIVE_LANGUAGES] ?: "fa,en"
            val langs = rawLangs.split(",").filter { it.isNotBlank() }.ifEmpty { listOf("fa", "en") }
            val current = KeyboardSettings(
                activeThemeId = prefs[Keys.ACTIVE_THEME_ID] ?: BuiltInThemes.SwiftKeyPitch.id,
                activeLanguageCodes = langs,
                currentLanguageCode = prefs[Keys.CURRENT_LANGUAGE]?.takeIf { it in langs } ?: langs.first(),
                showNumberRow = prefs[Keys.SHOW_NUMBER_ROW] ?: true,
                showSecondaryHints = prefs[Keys.SHOW_SECONDARY_HINTS] ?: true,
                showKeyPopup = prefs[Keys.SHOW_KEY_POPUP] ?: true,
                glideTypingEnabled = prefs[Keys.GLIDE_TYPING] ?: true,
                autoCorrectEnabled = prefs[Keys.AUTO_CORRECT] ?: true,
                autoCapitalize = prefs[Keys.AUTO_CAPITALIZE] ?: true,
                doubleSpacePeriod = prefs[Keys.DOUBLE_SPACE_PERIOD] ?: true,
                smartFinglishEnabled = prefs[Keys.SMART_FINGLISH] ?: true,
                autoDetectLanguage = prefs[Keys.AUTO_DETECT_LANG] ?: true,
                useLocalizedDigits = prefs[Keys.LOCALIZED_DIGITS] ?: false,
                emojiPredictionsEnabled = prefs[Keys.EMOJI_PREDICTIONS] ?: true,
                hapticEnabled = prefs[Keys.HAPTIC_ENABLED] ?: true,
                hapticDurationMs = prefs[Keys.HAPTIC_DURATION] ?: 18,
                soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
                heightPreset = runCatching {
                    KeyboardHeightPreset.valueOf(prefs[Keys.HEIGHT_PRESET] ?: "")
                }.getOrDefault(KeyboardHeightPreset.STANDARD),
                oneHandedMode = runCatching {
                    OneHandedMode.valueOf(prefs[Keys.ONE_HANDED_MODE] ?: "")
                }.getOrDefault(OneHandedMode.OFF),
                spacebarGestureMode = runCatching {
                    SpacebarGestureMode.valueOf(prefs[Keys.SPACEBAR_GESTURE] ?: "")
                }.getOrDefault(SpacebarGestureMode.SWITCH_LANGUAGE),
                incognitoMode = prefs[Keys.INCOGNITO_MODE] ?: false,
                toolbarExpanded = prefs[Keys.TOOLBAR_EXPANDED] ?: true
            )
            val updated = transform(current)
            val safeLangs = updated.activeLanguageCodes.distinct().ifEmpty { listOf("fa") }
            val safeCurrent = updated.currentLanguageCode.takeIf { it in safeLangs } ?: safeLangs.first()

            prefs[Keys.ACTIVE_THEME_ID] = updated.activeThemeId
            prefs[Keys.ACTIVE_LANGUAGES] = safeLangs.joinToString(",")
            prefs[Keys.CURRENT_LANGUAGE] = safeCurrent
            prefs[Keys.SHOW_NUMBER_ROW] = updated.showNumberRow
            prefs[Keys.SHOW_SECONDARY_HINTS] = updated.showSecondaryHints
            prefs[Keys.SHOW_KEY_POPUP] = updated.showKeyPopup
            prefs[Keys.GLIDE_TYPING] = updated.glideTypingEnabled
            prefs[Keys.AUTO_CORRECT] = updated.autoCorrectEnabled
            prefs[Keys.AUTO_CAPITALIZE] = updated.autoCapitalize
            prefs[Keys.DOUBLE_SPACE_PERIOD] = updated.doubleSpacePeriod
            prefs[Keys.SMART_FINGLISH] = updated.smartFinglishEnabled
            prefs[Keys.AUTO_DETECT_LANG] = updated.autoDetectLanguage
            prefs[Keys.LOCALIZED_DIGITS] = updated.useLocalizedDigits
            prefs[Keys.EMOJI_PREDICTIONS] = updated.emojiPredictionsEnabled
            prefs[Keys.HAPTIC_ENABLED] = updated.hapticEnabled
            prefs[Keys.HAPTIC_DURATION] = updated.hapticDurationMs.coerceIn(5, 60)
            prefs[Keys.SOUND_ENABLED] = updated.soundEnabled
            prefs[Keys.HEIGHT_PRESET] = updated.heightPreset.name
            prefs[Keys.ONE_HANDED_MODE] = updated.oneHandedMode.name
            prefs[Keys.SPACEBAR_GESTURE] = updated.spacebarGestureMode.name
            prefs[Keys.INCOGNITO_MODE] = updated.incognitoMode
            prefs[Keys.TOOLBAR_EXPANDED] = updated.toolbarExpanded
        }
    }

    suspend fun recordStats(
        keystrokesDelta: Long = 0,
        wordsDelta: Long = 0,
        flowWordsDelta: Long = 0,
        flowMetersDelta: Float = 0f,
        predictionsDelta: Long = 0,
        autoCorrectsDelta: Long = 0
    ) {
        context.keyboardDataStore.edit { p ->
            if (keystrokesDelta > 0) p[Keys.STAT_KEYSTROKES] = (p[Keys.STAT_KEYSTROKES] ?: 0L) + keystrokesDelta
            if (wordsDelta > 0) p[Keys.STAT_WORDS] = (p[Keys.STAT_WORDS] ?: 0L) + wordsDelta
            if (flowWordsDelta > 0) p[Keys.STAT_FLOW_WORDS] = (p[Keys.STAT_FLOW_WORDS] ?: 0L) + flowWordsDelta
            if (flowMetersDelta > 0f) p[Keys.STAT_FLOW_METERS] = (p[Keys.STAT_FLOW_METERS] ?: 0f) + flowMetersDelta
            if (predictionsDelta > 0) p[Keys.STAT_PREDICTIONS] = (p[Keys.STAT_PREDICTIONS] ?: 0L) + predictionsDelta
            if (autoCorrectsDelta > 0) p[Keys.STAT_AUTOCORRECTS] = (p[Keys.STAT_AUTOCORRECTS] ?: 0L) + autoCorrectsDelta
        }
    }

    suspend fun resetStats() {
        context.keyboardDataStore.edit { p ->
            p[Keys.STAT_KEYSTROKES] = 0L
            p[Keys.STAT_WORDS] = 0L
            p[Keys.STAT_FLOW_WORDS] = 0L
            p[Keys.STAT_FLOW_METERS] = 0f
            p[Keys.STAT_PREDICTIONS] = 0L
            p[Keys.STAT_AUTOCORRECTS] = 0L
        }
    }
}
