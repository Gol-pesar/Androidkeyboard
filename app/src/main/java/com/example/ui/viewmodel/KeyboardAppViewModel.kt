package com.example.ui.viewmodel

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SwiftFlowApplication
import com.example.data.db.ClipboardItemEntity
import com.example.domain.model.BuiltInThemes
import com.example.domain.model.KeyAction
import com.example.domain.model.KeyboardSettings
import com.example.domain.model.KeyboardThemeConfig
import com.example.domain.model.PredictionCandidate
import com.example.domain.model.TypingStats
import com.example.ui.keyboard.CursorAction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ImeStatus(
    val isEnabledInSettings: Boolean = false,
    val isSelectedAsDefault: Boolean = false
)

class KeyboardAppViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as SwiftFlowApplication).container
    val repository = container.repository
    val predictionEngine = container.predictionEngine
    val feedbackManager = container.feedbackManager

    val settings: StateFlow<KeyboardSettings> = repository.settings.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        KeyboardSettings()
    )

    val activeTheme: StateFlow<KeyboardThemeConfig> = repository.activeTheme.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        BuiltInThemes.SwiftKeyPitch
    )

    val allThemes: StateFlow<List<KeyboardThemeConfig>> = repository.allThemes.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        BuiltInThemes.all
    )

    val customThemes: StateFlow<List<KeyboardThemeConfig>> = repository.customThemes.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    val clipboardItems: StateFlow<List<ClipboardItemEntity>> = repository.clipboardItems.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    val learnedWords = repository.learnedWords.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    val bigrams = repository.bigrams.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    val stats: StateFlow<TypingStats> = repository.stats.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        TypingStats()
    )

    private val _imeStatus = MutableStateFlow(ImeStatus())
    val imeStatus: StateFlow<ImeStatus> = _imeStatus.asStateFlow()

    // Interactive In-App Live Sandbox State
    private val _sandboxText = MutableStateFlow("")
    val sandboxText: StateFlow<String> = _sandboxText.asStateFlow()

    private val _sandboxCursor = MutableStateFlow(0)
    val sandboxCursor: StateFlow<Int> = _sandboxCursor.asStateFlow()

    private val _sandboxSelectionAll = MutableStateFlow(false)
    val sandboxSelectionAll: StateFlow<Boolean> = _sandboxSelectionAll.asStateFlow()

    val sandboxPredictions: StateFlow<List<PredictionCandidate>> = combine(
        _sandboxText,
        _sandboxCursor,
        settings,
        learnedWords,
        bigrams
    ) { text, cursor, s, learned, bgs ->
        val safeCursor = cursor.coerceIn(0, text.length)
        val before = text.substring(0, safeCursor)
        val (currentWord, prevWord) = extractWords(before)
        val shortcutMatch = if (currentWord.length >= 2) {
            repository.findClipboardShortcut(currentWord)?.content
        } else null
        predictionEngine.predict(
            currentWord = currentWord,
            previousWord = prevWord,
            settings = s,
            learnedWords = learned,
            learnedBigrams = bgs,
            shortcutMatch = shortcutMatch
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        refreshImeStatus()
    }

    fun refreshImeStatus() {
        val ctx = getApplication<Application>()
        val imm = ctx.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        val pkg = ctx.packageName
        val enabled = imm?.enabledInputMethodList?.any { it.packageName == pkg } == true
        val defaultIme = runCatching {
            Settings.Secure.getString(ctx.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
        }.getOrNull().orEmpty()
        val selected = defaultIme.contains(pkg)
        _imeStatus.value = ImeStatus(isEnabledInSettings = enabled, isSelectedAsDefault = selected)
    }

    fun decodeGlide(sequence: String): String? =
        predictionEngine.decodeGlidePath(sequence, settings.value, learnedWords.value)

    fun performKeyFeedback(action: KeyAction) {
        feedbackManager.performKeyFeedback(settings.value, action)
    }

    fun updateSettings(transform: (KeyboardSettings) -> KeyboardSettings) {
        viewModelScope.launch { repository.updateSettings(transform) }
    }

    fun selectTheme(themeId: String) {
        viewModelScope.launch { repository.selectTheme(themeId) }
    }

    fun saveCustomTheme(theme: KeyboardThemeConfig) {
        viewModelScope.launch { repository.saveCustomTheme(theme) }
    }

    fun deleteCustomTheme(themeId: String) {
        viewModelScope.launch { repository.deleteCustomTheme(themeId) }
    }

    fun cycleLanguage(direction: Int) {
        viewModelScope.launch { repository.cycleLanguage(direction) }
    }

    fun toggleLanguageActive(code: String) {
        viewModelScope.launch { repository.toggleLanguageActive(code) }
    }

    fun setCurrentLanguage(code: String) {
        viewModelScope.launch { repository.setCurrentLanguage(code) }
    }

    fun addClipboardClip(content: String, shortcut: String? = null, pinned: Boolean = false) {
        viewModelScope.launch { repository.addClipboardClip(content, shortcut, pinned) }
    }

    fun toggleClipboardPin(item: ClipboardItemEntity) {
        viewModelScope.launch { repository.toggleClipboardPin(item.id, item.isPinned) }
    }

    fun deleteClipboardItem(id: Long) {
        viewModelScope.launch { repository.deleteClipboardItem(id) }
    }

    fun clearUnpinnedClipboard() {
        viewModelScope.launch { repository.clearUnpinnedClipboard() }
    }

    fun clearLearnedDictionary() {
        viewModelScope.launch { repository.clearLearnedDictionary() }
    }

    fun resetStats() {
        viewModelScope.launch { repository.resetStats() }
    }

    fun forgetWord(word: String) {
        viewModelScope.launch { repository.forgetWord(word) }
    }

    // --- Sandbox Typing Operations ---

    fun setSandboxCursor(index: Int) {
        _sandboxSelectionAll.value = false
        _sandboxCursor.value = index.coerceIn(0, _sandboxText.value.length)
    }

    fun clearSandbox() {
        _sandboxText.value = ""
        _sandboxCursor.value = 0
        _sandboxSelectionAll.value = false
    }

    fun copySandboxToClipboard() {
        val txt = _sandboxText.value.trim()
        if (txt.isEmpty()) return
        val cm = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("SwiftFlow", txt))
        if (!settings.value.incognitoMode) {
            addClipboardClip(txt)
        }
    }

    fun sandboxCommitText(text: String, isGlide: Boolean = false, glideDistanceMeters: Float = 0f) {
        val current = if (_sandboxSelectionAll.value) "" else _sandboxText.value
        val cur = if (_sandboxSelectionAll.value) 0 else _sandboxCursor.value.coerceIn(0, current.length)
        _sandboxSelectionAll.value = false

        val before = current.substring(0, cur)
        val after = current.substring(cur)

        if (isGlide) {
            val needsSpace = before.isNotEmpty() && !before.last().isWhitespace()
            val insertion = "${if (needsSpace) " " else ""}$text "
            _sandboxText.value = before + insertion + after
            _sandboxCursor.value = before.length + insertion.length
            val (_, prevWord) = extractWords(before)
            learnIfAllowed(text, prevWord)
            viewModelScope.launch {
                repository.recordStats(wordsDelta = 1, flowWordsDelta = 1, flowMetersDelta = glideDistanceMeters)
            }
        } else {
            _sandboxText.value = before + text + after
            _sandboxCursor.value = cur + text.length
            viewModelScope.launch { repository.recordStats(keystrokesDelta = 1) }
        }
    }

    fun sandboxSpace() {
        val s = settings.value
        val current = _sandboxText.value
        val cur = _sandboxCursor.value.coerceIn(0, current.length)
        val before = current.substring(0, cur)
        val after = current.substring(cur)
        val (typed, prevWord) = extractWords(before)
        val primary = sandboxPredictions.value.firstOrNull { it.isPrimary }

        if (typed.isNotBlank() &&
            s.autoCorrectEnabled &&
            primary != null &&
            !primary.isEmoji &&
            !primary.isTransliteration &&
            !primary.text.equals(typed, ignoreCase = true) &&
            typed.length >= 3
        ) {
            val replacedBefore = before.dropLast(typed.length) + primary.text + " "
            _sandboxText.value = replacedBefore + after
            _sandboxCursor.value = replacedBefore.length
            learnIfAllowed(primary.text, prevWord)
            viewModelScope.launch {
                repository.recordStats(keystrokesDelta = 1, wordsDelta = 1, autoCorrectsDelta = 1)
            }
        } else {
            _sandboxText.value = "$before $after"
            _sandboxCursor.value = cur + 1
            if (typed.isNotBlank()) {
                learnIfAllowed(typed, prevWord)
                viewModelScope.launch { repository.recordStats(keystrokesDelta = 1, wordsDelta = 1) }
            } else {
                viewModelScope.launch { repository.recordStats(keystrokesDelta = 1) }
            }
        }
    }

    fun sandboxEnter() {
        val current = _sandboxText.value
        val cur = _sandboxCursor.value.coerceIn(0, current.length)
        val before = current.substring(0, cur)
        val (typed, prevWord) = extractWords(before)
        if (typed.isNotBlank()) learnIfAllowed(typed, prevWord)
        sandboxCommitText("\n")
    }

    fun sandboxBackspace() {
        if (_sandboxSelectionAll.value) {
            clearSandbox()
            return
        }
        val current = _sandboxText.value
        val cur = _sandboxCursor.value.coerceIn(0, current.length)
        if (cur <= 0) return
        _sandboxText.value = current.removeRange(cur - 1, cur)
        _sandboxCursor.value = cur - 1
    }

    fun sandboxDeleteWord() {
        if (_sandboxSelectionAll.value) {
            clearSandbox()
            return
        }
        val current = _sandboxText.value
        val cur = _sandboxCursor.value.coerceIn(0, current.length)
        if (cur <= 0) return
        var idx = cur
        while (idx > 0 && current[idx - 1].isWhitespace()) idx--
        while (idx > 0 && !current[idx - 1].isWhitespace()) idx--
        _sandboxText.value = current.removeRange(idx, cur)
        _sandboxCursor.value = idx
    }

    fun sandboxPredictionSelected(candidate: PredictionCandidate) {
        val current = _sandboxText.value
        val cur = _sandboxCursor.value.coerceIn(0, current.length)
        val before = current.substring(0, cur)
        val after = current.substring(cur)
        val (typed, prevWord) = extractWords(before)

        val newBefore = if (!candidate.isEmoji && typed.isNotEmpty()) {
            before.dropLast(typed.length) + candidate.text + " "
        } else {
            val suffix = if (candidate.isEmoji) "" else " "
            before + candidate.text + suffix
        }
        _sandboxText.value = newBefore + after
        _sandboxCursor.value = newBefore.length
        if (!candidate.isEmoji) {
            learnIfAllowed(candidate.text, prevWord)
        }
        viewModelScope.launch { repository.recordStats(wordsDelta = 1, predictionsDelta = 1) }
    }

    fun sandboxCursorAction(action: CursorAction) {
        val txt = _sandboxText.value
        val cur = _sandboxCursor.value.coerceIn(0, txt.length)
        when (action) {
            CursorAction.LEFT -> {
                _sandboxSelectionAll.value = false
                _sandboxCursor.value = (cur - 1).coerceAtLeast(0)
            }
            CursorAction.RIGHT -> {
                _sandboxSelectionAll.value = false
                _sandboxCursor.value = (cur + 1).coerceAtMost(txt.length)
            }
            CursorAction.UP -> {
                _sandboxSelectionAll.value = false
                _sandboxCursor.value = (cur - 20).coerceAtLeast(0)
            }
            CursorAction.DOWN -> {
                _sandboxSelectionAll.value = false
                _sandboxCursor.value = (cur + 20).coerceAtMost(txt.length)
            }
            CursorAction.SELECT_ALL -> {
                if (txt.isNotEmpty()) _sandboxSelectionAll.value = true
            }
            CursorAction.COPY -> {
                copySandboxToClipboard()
                _sandboxSelectionAll.value = false
            }
            CursorAction.CUT -> {
                copySandboxToClipboard()
                clearSandbox()
            }
            CursorAction.PASTE -> {
                val latest = clipboardItems.value.firstOrNull()?.content
                if (!latest.isNullOrBlank()) {
                    sandboxCommitText(latest)
                }
            }
        }
    }

    private fun learnIfAllowed(word: String, prevWord: String?) {
        val s = settings.value
        if (s.incognitoMode) return
        viewModelScope.launch {
            repository.learnWord(word, prevWord, s.currentLanguageCode)
        }
    }

    private fun extractWords(beforeCursor: String): Pair<String, String?> {
        if (beforeCursor.isEmpty()) return "" to null
        val endsWithSpace = beforeCursor.last().isWhitespace()
        val tokens = beforeCursor.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        return if (endsWithSpace) {
            "" to tokens.lastOrNull()
        } else {
            val curr = tokens.lastOrNull().orEmpty()
            val prev = if (tokens.size >= 2) tokens[tokens.size - 2] else null
            curr to prev
        }
    }
}
