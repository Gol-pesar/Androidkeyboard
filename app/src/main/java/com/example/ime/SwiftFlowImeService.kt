package com.example.ime

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.inputmethodservice.InputMethodService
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
import com.example.domain.model.BuiltInThemes
import com.example.domain.model.KeyAction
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
import kotlinx.coroutines.flow.first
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

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)

        clipboardManager = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboardManager?.addPrimaryClipChangedListener(clipboardListener)

        // Reactively recompute predictions whenever composing word, settings, or learned words change
        serviceScope.launch {
            combine(
                currentWordFlow,
                previousWordFlow,
                appContainer.repository.settings,
                appContainer.repository.learnedWords,
                appContainer.repository.bigrams
            ) { word, prev, settings, learned, bigrams ->
                val shortcut = if (word.length >= 2) {
                    appContainer.repository.findClipboardShortcut(word)?.content
                } else null
                appContainer.predictionEngine.predict(
                    currentWord = word,
                    previousWord = prev,
                    settings = settings,
                    learnedWords = learned,
                    learnedBigrams = bigrams,
                    shortcutMatch = shortcut
                )
            }.collect { candidates ->
                predictionsFlow.value = candidates
            }
        }
    }

    override fun onCreateInputView(): View {
        val decorView = window?.window?.decorView
        decorView?.setViewTreeLifecycleOwner(this)
        decorView?.setViewTreeViewModelStoreOwner(this)
        decorView?.setViewTreeSavedStateRegistryOwner(this)

        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

        return ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setViewTreeLifecycleOwner(this@SwiftFlowImeService)
            setViewTreeViewModelStoreOwner(this@SwiftFlowImeService)
            setViewTreeSavedStateRegistryOwner(this@SwiftFlowImeService)

            setContent {
                val settings by appContainer.repository.settings.collectAsState(initial = KeyboardSettings())
                val activeTheme by appContainer.repository.activeTheme.collectAsState(initial = BuiltInThemes.SwiftKeyPitch)
                val allThemes by appContainer.repository.allThemes.collectAsState(initial = BuiltInThemes.all)
                val clipboardItems by appContainer.repository.clipboardItems.collectAsState(initial = emptyList())
                val learnedWords by appContainer.repository.learnedWords.collectAsState(initial = emptyList())
                val predictions by predictionsFlow.collectAsState()

                SwiftFlowAppTheme(darkTheme = true) {
                    SwiftFlowKeyboardView(
                        theme = activeTheme,
                        settings = settings,
                        allThemes = allThemes,
                        predictions = predictions,
                        clipboardItems = clipboardItems,
                        onDecodeGlide = { seq ->
                            appContainer.predictionEngine.decodeGlidePath(seq, settings, learnedWords)
                        },
                        callbacks = object : KeyboardCallbacks {
                            override fun onCommitText(text: String, isGlide: Boolean, glideDistanceMeters: Float) {
                                handleCommitText(text, isGlide, glideDistanceMeters, settings)
                            }

                            override fun onBackspace() = handleBackspace()
                            override fun onDeleteWord() = handleDeleteWord()
                            override fun onEnter() = handleEnter(settings)
                            override fun onSpace() = handleSpace(settings)

                            override fun onPredictionSelected(candidate: PredictionCandidate) {
                                handlePredictionCommit(candidate, settings)
                            }

                            override fun onPredictionForgotten(candidate: PredictionCandidate) {
                                serviceScope.launch { appContainer.repository.forgetWord(candidate.text) }
                            }

                            override fun onCursorAction(action: CursorAction) = handleCursorAction(action)

                            override fun onCycleLanguage(direction: Int) {
                                serviceScope.launch { appContainer.repository.cycleLanguage(direction) }
                            }

                            override fun onSelectTheme(themeId: String) {
                                serviceScope.launch { appContainer.repository.selectTheme(themeId) }
                            }

                            override fun onUpdateSettings(transform: (KeyboardSettings) -> KeyboardSettings) {
                                serviceScope.launch { appContainer.repository.updateSettings(transform) }
                            }

                            override fun onAddClipboard(content: String, shortcut: String?) {
                                serviceScope.launch {
                                    appContainer.repository.addClipboardClip(content, shortcut, pinned = !shortcut.isNullOrBlank())
                                }
                            }

                            override fun onToggleClipboardPin(item: ClipboardItemEntity) {
                                serviceScope.launch { appContainer.repository.toggleClipboardPin(item.id, item.isPinned) }
                            }

                            override fun onDeleteClipboard(id: Long) {
                                serviceScope.launch { appContainer.repository.deleteClipboardItem(id) }
                            }

                            override fun onOpenAppSettings() {
                                val intent = Intent(this@SwiftFlowImeService, MainActivity::class.java).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                startActivity(intent)
                            }

                            override fun onKeyFeedback(action: KeyAction) {
                                appContainer.feedbackManager.performKeyFeedback(settings, action)
                            }
                        },
                        modifier = Modifier.navigationBarsPadding()
                    )
                }
            }
        }
    }

    override fun onStartInputView(editorInfo: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(editorInfo, restarting)
        syncContextFromInputConnection()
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
        syncContextFromInputConnection()
    }

    override fun onDestroy() {
        clipboardManager?.removePrimaryClipChangedListener(clipboardListener)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun handleCommitText(
        text: String,
        isGlide: Boolean,
        glideDistanceMeters: Float,
        settings: KeyboardSettings
    ) {
        val ic = currentInputConnection ?: return
        if (isGlide) {
            val before = ic.getTextBeforeCursor(2, 0)?.toString().orEmpty()
            val prefix = if (before.isNotEmpty() && !before.last().isWhitespace()) " " else ""
            ic.commitText("$prefix$text ", 1)
            learnIfAllowed(text, previousWordFlow.value, settings)
            previousWordFlow.value = text
            currentWordFlow.value = ""
            serviceScope.launch {
                appContainer.repository.recordStats(
                    wordsDelta = 1,
                    flowWordsDelta = 1,
                    flowMetersDelta = glideDistanceMeters
                )
            }
        } else {
            ic.commitText(text, 1)
            serviceScope.launch { appContainer.repository.recordStats(keystrokesDelta = 1) }
            syncContextFromInputConnection()
        }
    }

    private fun handleSpace(settings: KeyboardSettings) {
        val ic = currentInputConnection ?: return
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
            serviceScope.launch {
                appContainer.repository.recordStats(keystrokesDelta = 1, wordsDelta = 1, autoCorrectsDelta = 1)
            }
        } else {
            ic.commitText(" ", 1)
            if (typed.isNotBlank()) {
                learnIfAllowed(typed, previousWordFlow.value, settings)
                previousWordFlow.value = typed
                serviceScope.launch { appContainer.repository.recordStats(keystrokesDelta = 1, wordsDelta = 1) }
            } else {
                serviceScope.launch { appContainer.repository.recordStats(keystrokesDelta = 1) }
            }
            currentWordFlow.value = ""
        }
    }

    private fun handlePredictionCommit(candidate: PredictionCandidate, settings: KeyboardSettings) {
        val ic = currentInputConnection ?: return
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
        serviceScope.launch {
            appContainer.repository.recordStats(wordsDelta = 1, predictionsDelta = 1)
        }
    }

    private fun handleBackspace() {
        val ic = currentInputConnection ?: return
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            ic.commitText("", 1)
        } else {
            ic.deleteSurroundingText(1, 0)
        }
        syncContextFromInputConnection()
    }

    private fun handleDeleteWord() {
        val ic = currentInputConnection ?: return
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
        val typed = currentWordFlow.value
        if (typed.isNotBlank()) {
            learnIfAllowed(typed, previousWordFlow.value, settings)
            previousWordFlow.value = typed
            currentWordFlow.value = ""
        }
        val action = currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
        if (action == EditorInfo.IME_ACTION_SEARCH || action == EditorInfo.IME_ACTION_SEND || action == EditorInfo.IME_ACTION_GO) {
            ic.performEditorAction(action)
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
        val before = ic.getTextBeforeCursor(60, 0)?.toString().orEmpty()
        if (before.isEmpty()) {
            currentWordFlow.value = ""
            previousWordFlow.value = null
            return
        }
        val endsWithSpace = before.last().isWhitespace()
        val tokens = before.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (endsWithSpace) {
            currentWordFlow.value = ""
            previousWordFlow.value = tokens.lastOrNull()
        } else {
            currentWordFlow.value = tokens.lastOrNull().orEmpty()
            previousWordFlow.value = if (tokens.size >= 2) tokens[tokens.size - 2] else null
        }
    }

    private fun learnIfAllowed(word: String, prevWord: String?, settings: KeyboardSettings) {
        if (settings.incognitoMode) return
        serviceScope.launch {
            appContainer.repository.learnWord(word, prevWord, settings.currentLanguageCode)
        }
    }

    private fun captureSystemClipboard() {
        serviceScope.launch {
            val settings = appContainer.repository.settings.first()
            if (settings.incognitoMode) return@launch
            val clipText = clipboardManager?.primaryClip?.getItemAt(0)?.coerceToText(this@SwiftFlowImeService)?.toString()
            if (!clipText.isNullOrBlank()) {
                appContainer.repository.addClipboardClip(clipText)
            }
        }
    }
}
