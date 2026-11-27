package com.example.domain.model

enum class KeyboardHeightPreset(val displayNameFa: String, val keyRowHeightDp: Float) {
    COMPACT("فشرده", 48f),
    STANDARD("استاندارد", 54f),
    TALL("بزرگ", 60f),
    EXTRA_TALL("خیلی بزرگ", 66f)
}

enum class OneHandedMode(val displayNameFa: String) {
    OFF("تمام‌عرض"),
    LEFT("چپ‌دست"),
    RIGHT("راست‌دست")
}

enum class SpacebarGestureMode(val displayNameFa: String) {
    SWITCH_LANGUAGE("تغییر زبان با کشیدن"),
    CURSOR_CONTROL("جابه‌جایی مکان‌نما")
}

data class KeyboardSettings(
    val activeThemeId: String = BuiltInThemes.SwiftKeyPitch.id,
    val activeLanguageCodes: List<String> = listOf("fa", "en"),
    val currentLanguageCode: String = "fa",
    val showNumberRow: Boolean = true,
    val showSecondaryHints: Boolean = true,
    val showKeyPopup: Boolean = true,
    val glideTypingEnabled: Boolean = true,
    val autoCorrectEnabled: Boolean = true,
    val autoCapitalize: Boolean = true,
    val doubleSpacePeriod: Boolean = true,
    val smartFinglishEnabled: Boolean = true,
    val autoDetectLanguage: Boolean = true,
    val useLocalizedDigits: Boolean = false,
    val emojiPredictionsEnabled: Boolean = true,
    val hapticEnabled: Boolean = true,
    val hapticDurationMs: Int = 18,
    val soundEnabled: Boolean = true,
    val heightPreset: KeyboardHeightPreset = KeyboardHeightPreset.STANDARD,
    val oneHandedMode: OneHandedMode = OneHandedMode.OFF,
    val spacebarGestureMode: SpacebarGestureMode = SpacebarGestureMode.SWITCH_LANGUAGE,
    val incognitoMode: Boolean = false,
    val toolbarExpanded: Boolean = true
)

data class TypingStats(
    val totalKeystrokes: Long = 0L,
    val totalWords: Long = 0L,
    val flowWords: Long = 0L,
    val flowDistanceMeters: Float = 0f,
    val predictionsAccepted: Long = 0L,
    val autoCorrections: Long = 0L
) {
    val efficiencyPercent: Int
        get() {
            if (totalWords <= 0) return 0
            val saved = (predictionsAccepted + flowWords + autoCorrections).toFloat()
            return ((saved / totalWords.toFloat()) * 100f).toInt().coerceIn(0, 99)
        }
}
