package com.example.ime

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.os.SystemClock
import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.SwiftFlowApplication
import com.example.data.db.ClipboardItemEntity
import com.example.data.db.LearnedWordEntity
import com.example.domain.model.BuiltInThemes
import com.example.domain.model.EditorInputConfig
import com.example.domain.model.KeyAction
import com.example.domain.model.KeyboardInputMode
import com.example.domain.model.KeyboardSettings
import com.example.domain.model.PredictionCandidate
import com.example.ui.keyboard.CursorAction
import com.example.ui.keyboard.KeyboardCallbacks
import com.example.ui.keyboard.SwiftFlowKeyboardView
import com.example.ui.theme.SwiftFlowAppTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class SwiftFlowImeService :
    InputMethodService(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val currentWordFlow = MutableStateFlow("")
    private val previousWordFlow = MutableStateFlow<String?>(null)
    private val predictionsFlow = MutableStateFlow<List<PredictionCandidate>>(emptyList())
    private val inputConfigFlow = MutableStateFlow(EditorInputConfig())

    @Volatile
    private var latestLearnedWords: List<LearnedWordEntity> = emptyList()

    private var hasTextSelection = false
    private var lastInternalEditUptimeMs = 0L

    private var clipboardManager: ClipboardManager? = null
    private val clipboardListener = ClipboardManager.OnPrimaryClipChangedListener {
        captureSystemClipboard()
    }

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    private val appContainer by lazy {
        (application as SwiftFlowApplication).container
    }

    // Allocated ONCE for the entire service lifetime so SwiftFlowKeyboardView never gets unstable callback instances!
    private val imeCallbacks = object : KeyboardCallbacks {
        override fun onCommitText(text: String, isGlide: Boolean, glideDistanceMeters: Float) {
            handleCommitText(text, isGlide, glideDistanceMeters, appContainer.repository.settings.value)
        }

        override fun onBackspace() = handleBackspace()
        override fun onDeleteWord() = handleDeleteWord()
        override fun onEnter() = handleEnter(appContainer.repository.settings.value)
        override fun onSpace() = handleSpace(appContainer.repository.settings.value)

        override fun onPredictionSelected(candidate: PredictionCandidate) {
            handlePredictionCommit(candidate, appContainer.repository.settings.value)
        }

        override fun onPredictionForgotten(candidate: PredictionCandidate) {
            serviceScope.launch(Dispatchers.IO) {
                appContainer.repository.forgetWord(candidate.text)
            }
        }

        override fun onCursorAction(action: CursorAction) = handleCursorAction(action)

        override fun onCycleLanguage(direction: Int) {
            // 0ms synchronous in-memory language switch!
            appContainer.repository.cycleLanguageInstant(direction)
        }

        override fun onSelectTheme(themeId: String) {
            appContainer.repository.updateSettingsInstant { it.copy(activeThemeId = themeId) }
        }

        override fun onUpdateSettings(transform: (KeyboardSettings) -> KeyboardSettings) {
            appContainer.repository.updateSettingsInstant(transform)
        }

        override fun onAddClipboard(content: String, shortcut: String?) {
            serviceScope.launch(Dispatchers.IO) {
                appContainer.repository.addClipboardClip(content, shortcut, pinned = !shortcut.isNullOrBlank())
            }
        }

        override fun onToggleClipboardPin(item: ClipboardItemEntity) {
            serviceScope.launch(Dispatchers.IO) {
                appContainer.repository.toggleClipboardPin(item.id, item.isPinned)
            }
        }

        override fun onDeleteClipboard(id: Long) {
            serviceScope.launch(Dispatchers.IO) {
                appContainer.repository.deleteClipboardItem(id)
            }
        }

        override fun onOpenAppSettings() {
            val intent = Intent(this@SwiftFlowImeService, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
        }

        override fun onKeyFeedback(action: KeyAction) {
            appContainer.feedbackManager.performKeyFeedback(appContainer.repository.settings.value, action)
        }
    }

    private val decodeGlideCallback: (String) -> String? = { seq ->
        appContainer.predictionEngine.decodeGlidePath(
            seq,
            appContainer.repository.settings.value,
            latestLearnedWords
        )
    }

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        moveLifecycleTo(Lifecycle.State.CREATED)

        clipboardManager = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboardManager?.addPrimaryClipChangedListener(clipboardListener)

        // Pre-index clipboard shortcuts in memory so zero SQLite queries happen per keystroke
        val shortcutMapFlow = appContainer.repository.clipboardItems
            .map { items ->
                buildMap {
                    for (item in items) {
                        val sc = item.shortcut?.trim()
                        if (!sc.isNullOrEmpty()) put(sc.lowercase(), item.content)
                    }
                }
            }
            .distinctUntilChanged()

        val wordContextFlow = combine(currentWordFlow, previousWordFlow) { word, prev -> word to prev }

        // Compute predictions strictly off the Main Thread (Dispatchers.Default) with conflation!
        serviceScope.launch {
            combine(
                wordContextFlow,
                appContainer.repository.settings,
                appContainer.repository.learnedWords,
                appContainer.repository.bigrams,
                shortcutMapFlow
            ) { (word, prev), settings, learned, bigrams, shortcuts ->
                latestLearnedWords = learned
                val shortcut = if (word.length >= 2 && shortcuts.isNotEmpty()) {
                    shortcuts[word.lowercase()]
                } else null
                appContainer.predictionEngine.predict(
                    currentWord = word,
                    previousWord = prev,
                    settings = settings,
                    learnedWords = learned,
                    learnedBigrams = bigrams,
                    shortcutMatch = shortcut
                )
            }
                .conflate()
                .flowOn(Dispatchers.Default)
                .collect { candidates ->
                    predictionsFlow.value = candidates
                }
        }
    }

    override fun onCreateInputView(): View {
        val decorView = window?.window?.decorView
        decorView?.setViewTreeLifecycleOwner(this)
        decorView?.setViewTreeViewModelStoreOwner(this)
        decorView?.setViewTreeSavedStateRegistryOwner(this)

        moveLifecycleTo(Lifecycle.State.STARTED)

        return ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setViewTreeLifecycleOwner(this@SwiftFlowImeService)
            setViewTreeViewModelStoreOwner(this@SwiftFlowImeService)
            setViewTreeSavedStateRegistryOwner(this@SwiftFlowImeService)

            setContent {
                val settings by appContainer.repository.settings.collectAsState()
                val activeTheme by appContainer.repository.activeTheme.collectAsState(initial = BuiltInThemes.SwiftKeyPitch)
                val allThemes by appContainer.repository.allThemes.collectAsState(initial = BuiltInThemes.all)
                val clipboardItems by appContainer.repository.clipboardItems.collectAsState(initial = emptyList())
                val predictions by predictionsFlow.collectAsState()
                val inputConfig by inputConfigFlow.collectAsState()

                SwiftFlowAppTheme(darkTheme = true) {
                    SwiftFlowKeyboardView(
                        theme = activeTheme,
                        settings = settings,
                        allThemes = allThemes,
                        predictions = predictions,
                        clipboardItems = clipboardItems,
                        onDecodeGlide = decodeGlideCallback,
                        callbacks = imeCallbacks,
                        inputConfig = inputConfig,
                        modifier = Modifier.navigationBarsPadding()
                    )
                }
            }
        }
    }

    override fun onWindowShown() {
        super.onWindowShown()
        moveLifecycleTo(Lifecycle.State.RESUMED)
    }

    override fun onStartInputView(editorInfo: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(editorInfo, restarting)
        moveLifecycleTo(Lifecycle.State.RESUMED)
        val config = parseEditorInputConfig(editorInfo)
        inputConfigFlow.value = config
        if (config.mode == KeyboardInputMode.TEXT && !config.isPassword) {
            syncContextFromInputConnection()
        } else {
            currentWordFlow.value = ""
            previousWordFlow.value = null
        }
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        appContainer.repository.flushStatsNow()
        moveLifecycleTo(Lifecycle.State.STARTED)
    }

    override fun onWindowHidden() {
        super.onWindowHidden()
        appContainer.repository.flushStatsNow()
        // Stop Compose Recomposer & Choreographer completely when keyboard is hidden -> 0% background CPU!
        moveLifecycleTo(Lifecycle.State.CREATED)
    }

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        hasTextSelection = newSelStart != newSelEnd
        // Skip redundant synchronous Binder IPC when in numeric/password mode or echoing our own keystroke
        if (inputConfigFlow.value.mode != KeyboardInputMode.TEXT || inputConfigFlow.value.isPassword) return
        if (SystemClock.uptimeMillis() - lastInternalEditUptimeMs < 160L) return
        syncContextFromInputConnection()
    }

    override fun onDestroy() {
        clipboardManager?.removePrimaryClipChangedListener(clipboardListener)
        appContainer.repository.flushStatsNow()
        moveLifecycleTo(Lifecycle.State.DESTROYED)
        store.clear()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun moveLifecycleTo(target: Lifecycle.State) {
        if (lifecycleRegistry.currentState != Lifecycle.State.DESTROYED) {
            lifecycleRegistry.currentState = target
        }
    }

    private fun handleCommitText(
        text: String,
        isGlide: Boolean,
        glideDistanceMeters: Float,
        settings: KeyboardSettings
    ) {
        val ic = currentInputConnection ?: return
        lastInternalEditUptimeMs = SystemClock.uptimeMillis()
        hasTextSelection = false

        if (isGlide) {
            val before = ic.getTextBeforeCursor(2, 0)?.toString().orEmpty()
            val prefix = if (before.isNotEmpty() && !before.last().isWhitespace()) " " else ""
            ic.commitText("$prefix$text ", 1)
            learnIfAllowed(text, previousWordFlow.value, settings)
            previousWordFlow.value = text
            currentWordFlow.value = ""
            appContainer.repository.recordStats(
                wordsDelta = 1,
                flowWordsDelta = 1,
                flowMetersDelta = glideDistanceMeters
            )
        } else {
            ic.commitText(text, 1)
            appContainer.repository.recordStats(keystrokesDelta = 1)
            // Update current word incrementally in RAM without blocking Binder IPC!
            if (text.length == 1) {
                val ch = text[0]
                if (ch.isWhitespace()) {
                    val prev = currentWordFlow.value
                    if (prev.isNotBlank()) previousWordFlow.value = prev
                    currentWordFlow.value = ""
                } else if (isWordDelimiter(ch)) {
                    val prev = currentWordFlow.value
                    if (prev.isNotBlank()) previousWordFlow.value = prev
                    currentWordFlow.value = ""
                } else {
                    currentWordFlow.value = currentWordFlow.value + ch
                }
            } else {
                // Multi-char paste / emoji / punctuation
                if (text.isNotEmpty() && text.last().isWhitespace()) {
                    currentWordFlow.value = ""
                } else {
                    syncContextFromInputConnection()
                }
            }
        }
    }

    private fun handleSpace(settings: KeyboardSettings) {
        val ic = currentInputConnection ?: return
        lastInternalEditUptimeMs = SystemClock.uptimeMillis()
        hasTextSelection = false

        val typed = currentWordFlow.value
        val primary = predictionsFlow.value.firstOrNull { it.isPrimary }
        if (typed.isNotBlank() &&
            settings.autoCorrectEnabled &&
            primary != null &&
            !primary.isEmoji &&
            !primary.isTransliteration &&
            !primary.text.equals(typed, ignoreCase = true) &&
            primary.text.length >= 2 &&
            typed.length >= 3
        ) {
            ic.deleteSurroundingText(typed.length, 0)
            ic.commitText("${primary.text} ", 1)
            learnIfAllowed(primary.text, previousWordFlow.value, settings)
            previousWordFlow.value = primary.text
            currentWordFlow.value = ""
            appContainer.repository.recordStats(keystrokesDelta = 1, wordsDelta = 1, autoCorrectsDelta = 1)
        } else {
            ic.commitText(" ", 1)
            if (typed.isNotBlank()) {
                learnIfAllowed(typed, previousWordFlow.value, settings)
                previousWordFlow.value = typed
                appContainer.repository.recordStats(keystrokesDelta = 1, wordsDelta = 1)
            } else {
                appContainer.repository.recordStats(keystrokesDelta = 1)
            }
            currentWordFlow.value = ""
        }
    }

    private fun handlePredictionCommit(candidate: PredictionCandidate, settings: KeyboardSettings) {
        val ic = currentInputConnection ?: return
        lastInternalEditUptimeMs = SystemClock.uptimeMillis()
        hasTextSelection = false

        val typed = currentWordFlow.value
        if (typed.isNotEmpty() && !candidate.isEmoji) {
            ic.deleteSurroundingText(typed.length, 0)
        }
        val suffix = if (candidate.isEmoji) "" else " "
        ic.commitText("${candidate.text}$suffix", 1)
        if (!candidate.isEmoji) {
            learnIfAllowed(candidate.text, previousWordFlow.value, settings)
            previousWordFlow.value = candidate.text
            currentWordFlow.value = ""
        }
        appContainer.repository.recordStats(wordsDelta = 1, predictionsDelta = 1)
    }

    private fun handleBackspace() {
        val ic = currentInputConnection ?: return
        lastInternalEditUptimeMs = SystemClock.uptimeMillis()

        if (hasTextSelection) {
            ic.commitText("", 1)
            hasTextSelection = false
            syncContextFromInputConnection()
            return
        }

        ic.deleteSurroundingText(1, 0)
        val curr = currentWordFlow.value
        if (curr.isNotEmpty()) {
            // Fast in-memory update — zero Binder IPC!
            currentWordFlow.value = curr.substring(0, curr.length - 1)
        } else {
            syncContextFromInputConnection()
        }
    }

    private fun handleDeleteWord() {
        val ic = currentInputConnection ?: return
        lastInternalEditUptimeMs = SystemClock.uptimeMillis()
        hasTextSelection = false

        val before = ic.getTextBeforeCursor(40, 0)?.toString().orEmpty()
        if (before.isEmpty()) return
        var idx = before.length
        while (idx > 0 && before[idx - 1].isWhitespace()) idx--
        while (idx > 0 && !before[idx - 1].isWhitespace()) idx--
        val deleteCount = before.length - idx
        if (deleteCount > 0) {
            ic.deleteSurroundingText(deleteCount, 0)
        }
        syncContextFromInputConnection()
    }

    private fun handleEnter(settings: KeyboardSettings) {
        val ic = currentInputConnection ?: return
        lastInternalEditUptimeMs = SystemClock.uptimeMillis()
        hasTextSelection = false

        val typed = currentWordFlow.value
        if (typed.isNotBlank()) {
            learnIfAllowed(typed, previousWordFlow.value, settings)
            previousWordFlow.value = typed
            currentWordFlow.value = ""
        }
        val imeOptions = currentInputEditorInfo?.imeOptions ?: 0
        val action = imeOptions and EditorInfo.IME_MASK_ACTION
        val noEnterAction = (imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0

        if (!noEnterAction && (
                action == EditorInfo.IME_ACTION_DONE ||
                    action == EditorInfo.IME_ACTION_NEXT ||
                    action == EditorInfo.IME_ACTION_PREVIOUS ||
                    action == EditorInfo.IME_ACTION_SEARCH ||
                    action == EditorInfo.IME_ACTION_SEND ||
                    action == EditorInfo.IME_ACTION_GO
                )
        ) {
            val handled = ic.performEditorAction(action)
            if (!handled && action == EditorInfo.IME_ACTION_DONE) {
                requestHideSelf(0)
            }
        } else {
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
        }
    }

    private fun handleCursorAction(action: CursorAction) {
        val ic = currentInputConnection ?: return
        when (action) {
            CursorAction.LEFT -> sendDownUpKeyEvents(KeyEvent.KEYCODE_DPAD_LEFT)
            CursorAction.RIGHT -> sendDownUpKeyEvents(KeyEvent.KEYCODE_DPAD_RIGHT)
            CursorAction.UP -> sendDownUpKeyEvents(KeyEvent.KEYCODE_DPAD_UP)
            CursorAction.DOWN -> sendDownUpKeyEvents(KeyEvent.KEYCODE_DPAD_DOWN)
            CursorAction.SELECT_ALL -> ic.performContextMenuAction(android.R.id.selectAll)
            CursorAction.COPY -> {
                ic.performContextMenuAction(android.R.id.copy)
                captureSystemClipboard()
            }
            CursorAction.CUT -> {
                ic.performContextMenuAction(android.R.id.cut)
                captureSystemClipboard()
            }
            CursorAction.PASTE -> ic.performContextMenuAction(android.R.id.paste)
        }
    }

    private fun syncContextFromInputConnection() {
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(48, 0)?.toString().orEmpty()
        if (before.isEmpty()) {
            currentWordFlow.value = ""
            previousWordFlow.value = null
            return
        }
        val endsWithSpace = before.last().isWhitespace()
        // Zero-regex fast reverse scan for last two words
        var end = before.length
        while (end > 0 && before[end - 1].isWhitespace()) end--
        if (end == 0) {
            currentWordFlow.value = ""
            previousWordFlow.value = null
            return
        }
        var start = end
        while (start > 0 && !before[start - 1].isWhitespace()) start--
        val lastToken = before.substring(start, end)

        if (endsWithSpace) {
            currentWordFlow.value = ""
            previousWordFlow.value = lastToken
        } else {
            currentWordFlow.value = lastToken
            var prevEnd = start
            while (prevEnd > 0 && before[prevEnd - 1].isWhitespace()) prevEnd--
            if (prevEnd > 0) {
                var prevStart = prevEnd
                while (prevStart > 0 && !before[prevStart - 1].isWhitespace()) prevStart--
                previousWordFlow.value = before.substring(prevStart, prevEnd)
            } else {
                previousWordFlow.value = null
            }
        }
    }

    private fun isWordDelimiter(ch: Char): Boolean {
        return ch == '.' || ch == ',' || ch == '!' || ch == '?' ||
            ch == '؟' || ch == '،' || ch == '؛' || ch == ':' ||
            ch == ';' || ch == '(' || ch == ')' || ch == '"' || ch == '\n'
    }

    private fun parseEditorInputConfig(editorInfo: EditorInfo?): EditorInputConfig {
        val inputType = editorInfo?.inputType ?: InputType.TYPE_NULL
        val inputClass = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        val flags = inputType and InputType.TYPE_MASK_FLAGS

        return when (inputClass) {
            InputType.TYPE_CLASS_PHONE -> EditorInputConfig(
                mode = KeyboardInputMode.PHONE,
                allowDecimal = false,
                allowSigned = false,
                isPassword = false
            )

            InputType.TYPE_CLASS_NUMBER -> EditorInputConfig(
                mode = KeyboardInputMode.NUMBER,
                allowDecimal = (flags and InputType.TYPE_NUMBER_FLAG_DECIMAL) != 0,
                allowSigned = (flags and InputType.TYPE_NUMBER_FLAG_SIGNED) != 0,
                isPassword = variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
            )

            InputType.TYPE_CLASS_DATETIME -> EditorInputConfig(
                mode = KeyboardInputMode.DATETIME,
                allowDecimal = false,
                allowSigned = false,
                isPassword = false
            )

            else -> {
                val isTextPassword = variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                    variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                    variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
                EditorInputConfig(
                    mode = KeyboardInputMode.TEXT,
                    isPassword = isTextPassword
                )
            }
        }
    }

    private fun learnIfAllowed(word: String, prevWord: String?, settings: KeyboardSettings) {
        val config = inputConfigFlow.value
        if (settings.incognitoMode || config.isPassword || config.mode != KeyboardInputMode.TEXT) return
        appContainer.repository.learnWordAsync(word, prevWord, settings.currentLanguageCode)
    }

    private fun captureSystemClipboard() {
        if (appContainer.repository.settings.value.incognitoMode) return
        val clipText = clipboardManager?.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString()
        if (!clipText.isNullOrBlank()) {
            serviceScope.launch(Dispatchers.IO) {
                appContainer.repository.addClipboardClip(clipText)
            }
        }
    }
}
