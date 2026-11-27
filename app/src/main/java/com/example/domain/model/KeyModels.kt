package com.example.domain.model

sealed interface KeyAction {
    data class Character(val text: String) : KeyAction
    data object Shift : KeyAction
    data object Backspace : KeyAction
    data object Enter : KeyAction
    data object Space : KeyAction
    data object Zwnj : KeyAction
    data object SwitchToSymbols : KeyAction
    data object SwitchToLetters : KeyAction
    data object SwitchSymbolsPage : KeyAction
    data object EmojiToggle : KeyAction
    data object LanguageSwitch : KeyAction
}

data class KeySpec(
    val id: String,
    val label: String,
    val output: String = label,
    val shiftLabel: String = label.uppercase(),
    val shiftOutput: String = output.uppercase(),
    val hint: String? = null,
    val longPressOptions: List<String> = emptyList(),
    val weight: Float = 1f,
    val action: KeyAction = KeyAction.Character(output),
    val isSpecial: Boolean = false,
    val isAccent: Boolean = false
)

enum class KeyboardLayer {
    LETTERS,
    SYMBOLS_1,
    SYMBOLS_2,
    NUMPAD
}

enum class KeyboardInputMode {
    TEXT,
    NUMBER,
    PHONE,
    DATETIME
}

data class EditorInputConfig(
    val mode: KeyboardInputMode = KeyboardInputMode.TEXT,
    val allowDecimal: Boolean = true,
    val allowSigned: Boolean = true,
    val isPassword: Boolean = false
)

enum class ShiftState {
    OFF,
    SHIFTED,
    CAPS_LOCK
}

enum class ToolbarPanel {
    NONE,
    EMOJI,
    CLIPBOARD,
    THEMES,
    CURSOR,
    RESIZE
}

data class PredictionCandidate(
    val text: String,
    val displayLabel: String = text,
    val isPrimary: Boolean = false,
    val isEmoji: Boolean = false,
    val isTransliteration: Boolean = false,
    val sourceLanguageCode: String = "fa"
)
