package com.example.ui.keyboard

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.db.ClipboardItemEntity
import com.example.domain.model.KeyAction
import com.example.domain.model.KeySpec
import com.example.domain.model.KeyboardLanguage
import com.example.domain.model.KeyboardLayer
import com.example.domain.model.KeyboardLayouts
import com.example.domain.model.KeyboardSettings
import com.example.domain.model.KeyboardThemeConfig
import com.example.domain.model.OneHandedMode
import com.example.domain.model.PredictionCandidate
import com.example.domain.model.ShiftState
import com.example.domain.model.SpacebarGestureMode
import com.example.domain.model.ToolbarPanel
import com.example.ui.theme.toFontFamily
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

interface KeyboardCallbacks {
    fun onCommitText(text: String, isGlide: Boolean = false, glideDistanceMeters: Float = 0f)
    fun onBackspace()
    fun onDeleteWord()
    fun onEnter()
    fun onSpace()
    fun onPredictionSelected(candidate: PredictionCandidate)
    fun onPredictionForgotten(candidate: PredictionCandidate)
    fun onCursorAction(action: CursorAction)
    fun onCycleLanguage(direction: Int)
    fun onSelectTheme(themeId: String)
    fun onUpdateSettings(transform: (KeyboardSettings) -> KeyboardSettings)
    fun onAddClipboard(content: String, shortcut: String?)
    fun onToggleClipboardPin(item: ClipboardItemEntity)
    fun onDeleteClipboard(id: Long)
    fun onOpenAppSettings()
    fun onKeyFeedback(action: KeyAction)
}

@Composable
fun SwiftFlowKeyboardView(
    theme: KeyboardThemeConfig,
    settings: KeyboardSettings,
    allThemes: List<KeyboardThemeConfig>,
    predictions: List<PredictionCandidate>,
    clipboardItems: List<ClipboardItemEntity>,
    onDecodeGlide: (String) -> String?,
    callbacks: KeyboardCallbacks,
    modifier: Modifier = Modifier
) {
    var layer by remember { mutableStateOf(KeyboardLayer.LETTERS) }
    var shiftState by remember { mutableStateOf(ShiftState.OFF) }
    var activePanel by remember { mutableStateOf(ToolbarPanel.NONE) }
    var lastShiftTapMs by remember { mutableLongStateOf(0L) }
    var lastSpaceTapMs by remember { mutableLongStateOf(0L) }

    val language = remember(settings.currentLanguageCode) {
        KeyboardLanguage.fromCode(settings.currentLanguageCode)
    }

    // Reset shift state when switching to non-case language
    LaunchedEffect(language) {
        if (!language.supportsCase) shiftState = ShiftState.OFF
    }

    val spaceLabel = remember(language) {
        language.nativeName
    }

    val rows: List<List<KeySpec>> = remember(
        language,
        layer,
        settings.showNumberRow,
        settings.useLocalizedDigits,
        settings.activeLanguageCodes,
        spaceLabel
    ) {
        buildList {
            if (layer == KeyboardLayer.LETTERS && settings.showNumberRow) {
                add(KeyboardLayouts.numberRow(language, settings.useLocalizedDigits))
            }
            when (layer) {
                KeyboardLayer.LETTERS -> addAll(KeyboardLayouts.letterRows(language))
                KeyboardLayer.SYMBOLS_1 -> addAll(KeyboardLayouts.symbolsPage1(language, settings.useLocalizedDigits))
                KeyboardLayer.SYMBOLS_2 -> addAll(KeyboardLayouts.symbolsPage2())
            }
            add(
                KeyboardLayouts.bottomRow(
                    language = language,
                    layer = layer,
                    showLanguageKey = settings.activeLanguageCodes.size > 1,
                    spaceLabel = spaceLabel
                )
            )
        }
    }

    // Main keyboard container with theme background
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
    ) {
        KeyboardBackgroundLayer(
            theme = theme,
            modifier = Modifier.matchParentSize()
        )

        Column(modifier = Modifier.fillMaxWidth()) {
            // Toolbar + 3-slot Smart Prediction Strip
            KeyboardToolbarAndSuggestions(
                theme = theme,
                settings = settings,
                activePanel = activePanel,
                predictions = predictions,
                onToggleToolbarExpanded = {
                    callbacks.onUpdateSettings { it.copy(toolbarExpanded = !it.toolbarExpanded) }
                },
                onSelectPanel = { panel -> activePanel = panel },
                onToggleOneHanded = {
                    callbacks.onUpdateSettings {
                        val next = when (it.oneHandedMode) {
                            OneHandedMode.OFF -> OneHandedMode.RIGHT
                            OneHandedMode.RIGHT -> OneHandedMode.LEFT
                            OneHandedMode.LEFT -> OneHandedMode.OFF
                        }
                        it.copy(oneHandedMode = next)
                    }
                },
                onToggleIncognito = {
                    callbacks.onUpdateSettings { it.copy(incognitoMode = !it.incognitoMode) }
                },
                onToggleFinglish = {
                    callbacks.onUpdateSettings { it.copy(smartFinglishEnabled = !it.smartFinglishEnabled) }
                },
                onOpenSettings = callbacks::onOpenAppSettings,
                onPredictionClick = { cand ->
                    callbacks.onKeyFeedback(KeyAction.Space)
                    callbacks.onPredictionSelected(cand)
                },
                onPredictionLongPress = callbacks::onPredictionForgotten
            )

            // Active Toolbar Sub-Panel OR Main Key Grid
            AnimatedContent(
                targetState = activePanel,
                label = "keyboard_panel_switch"
            ) { panel ->
                when (panel) {
                    ToolbarPanel.EMOJI -> {
                        EmojiAndSymbolsPanel(
                            theme = theme,
                            onInsert = { emoji ->
                                callbacks.onKeyFeedback(KeyAction.Character(emoji))
                                callbacks.onCommitText(emoji)
                            },
                            onBackspace = {
                                callbacks.onKeyFeedback(KeyAction.Backspace)
                                callbacks.onBackspace()
                            },
                            onClose = { activePanel = ToolbarPanel.NONE }
                        )
                    }

                    ToolbarPanel.CLIPBOARD -> {
                        ClipboardPanel(
                            theme = theme,
                            items = clipboardItems,
                            onPaste = { text ->
                                callbacks.onKeyFeedback(KeyAction.Character(text))
                                callbacks.onCommitText(text)
                                activePanel = ToolbarPanel.NONE
                            },
                            onTogglePin = callbacks::onToggleClipboardPin,
                            onDelete = callbacks::onDeleteClipboard,
                            onAddClip = callbacks::onAddClipboard,
                            onClose = { activePanel = ToolbarPanel.NONE }
                        )
                    }

                    ToolbarPanel.THEMES -> {
                        QuickThemesPanel(
                            currentTheme = theme,
                            allThemes = allThemes,
                            onSelectTheme = callbacks::onSelectTheme,
                            onClose = { activePanel = ToolbarPanel.NONE }
                        )
                    }

                    ToolbarPanel.CURSOR -> {
                        CursorControlPanel(
                            theme = theme,
                            onCursorAction = { act ->
                                callbacks.onKeyFeedback(KeyAction.Space)
                                callbacks.onCursorAction(act)
                            },
                            onClose = { activePanel = ToolbarPanel.NONE }
                        )
                    }

                    ToolbarPanel.RESIZE -> {
                        ResizeAndLayoutPanel(
                            theme = theme,
                            settings = settings,
                            onSelectHeight = { h -> callbacks.onUpdateSettings { it.copy(heightPreset = h) } },
                            onSelectOneHanded = { oh -> callbacks.onUpdateSettings { it.copy(oneHandedMode = oh) } },
                            onClose = { activePanel = ToolbarPanel.NONE }
                        )
                    }

                    ToolbarPanel.NONE -> {
                        // One-Handed Wrapper + Interactive Key Grid (ALWAYS LTR for authentic key order!)
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (settings.oneHandedMode == OneHandedMode.RIGHT) {
                                    OneHandedSideRail(
                                        theme = theme,
                                        onFlip = { callbacks.onUpdateSettings { it.copy(oneHandedMode = OneHandedMode.LEFT) } },
                                        onExpand = { callbacks.onUpdateSettings { it.copy(oneHandedMode = OneHandedMode.OFF) } }
                                    )
                                }

                                InteractiveKeyGrid(
                                    rows = rows,
                                    theme = theme,
                                    settings = settings,
                                    layer = layer,
                                    shiftState = shiftState,
                                    onDecodeGlide = onDecodeGlide,
                                    onKeyPressed = { keySpec ->
                                        callbacks.onKeyFeedback(keySpec.action)
                                        when (val act = keySpec.action) {
                                            is KeyAction.Character -> {
                                                val text = if (shiftState != ShiftState.OFF) keySpec.shiftOutput else keySpec.output
                                                callbacks.onCommitText(text)
                                                if (shiftState == ShiftState.SHIFTED) shiftState = ShiftState.OFF
                                            }
                                            KeyAction.Zwnj -> {
                                                callbacks.onCommitText("\u200C")
                                            }
                                            KeyAction.Shift -> {
                                                val now = System.currentTimeMillis()
                                                shiftState = when {
                                                    shiftState == ShiftState.SHIFTED && (now - lastShiftTapMs) < 350L -> ShiftState.CAPS_LOCK
                                                    shiftState == ShiftState.OFF -> ShiftState.SHIFTED
                                                    else -> ShiftState.OFF
                                                }
                                                lastShiftTapMs = now
                                            }
                                            KeyAction.Backspace -> callbacks.onBackspace()
                                            KeyAction.Enter -> {
                                                callbacks.onEnter()
                                                if (settings.autoCapitalize && language.supportsCase && shiftState == ShiftState.OFF) {
                                                    shiftState = ShiftState.SHIFTED
                                                }
                                            }
                                            KeyAction.Space -> {
                                                val now = System.currentTimeMillis()
                                                if (settings.doubleSpacePeriod && (now - lastSpaceTapMs) < 320L) {
                                                    callbacks.onBackspace()
                                                    callbacks.onCommitText("${language.periodChar} ")
                                                    lastSpaceTapMs = 0L
                                                    if (settings.autoCapitalize && language.supportsCase) {
                                                        shiftState = ShiftState.SHIFTED
                                                    }
                                                } else {
                                                    callbacks.onSpace()
                                                    lastSpaceTapMs = now
                                                }
                                            }
                                            KeyAction.SwitchToSymbols -> layer = KeyboardLayer.SYMBOLS_1
                                            KeyAction.SwitchToLetters -> layer = KeyboardLayer.LETTERS
                                            KeyAction.SwitchSymbolsPage -> {
                                                layer = if (layer == KeyboardLayer.SYMBOLS_1) {
                                                    KeyboardLayer.SYMBOLS_2
                                                } else {
                                                    KeyboardLayer.SYMBOLS_1
                                                }
                                            }
                                            KeyAction.EmojiToggle -> activePanel = ToolbarPanel.EMOJI
                                            KeyAction.LanguageSwitch -> callbacks.onCycleLanguage(1)
                                        }
                                    },
                                    onCommitSpecial = { text ->
                                        callbacks.onKeyFeedback(KeyAction.Character(text))
                                        callbacks.onCommitText(text)
                                    },
                                    onGlideCommit = { word, meters ->
                                        callbacks.onKeyFeedback(KeyAction.Space)
                                        val finalWord = if (shiftState != ShiftState.OFF) {
                                            word.replaceFirstChar { it.uppercase() }
                                        } else word
                                        callbacks.onCommitText(finalWord, isGlide = true, glideDistanceMeters = meters)
                                        if (shiftState == ShiftState.SHIFTED) shiftState = ShiftState.OFF
                                    },
                                    onDeleteWord = {
                                        callbacks.onKeyFeedback(KeyAction.Backspace)
                                        callbacks.onDeleteWord()
                                    },
                                    onSpaceSwipe = { dir ->
                                        callbacks.onKeyFeedback(KeyAction.Space)
                                        if (settings.spacebarGestureMode == SpacebarGestureMode.SWITCH_LANGUAGE &&
                                            settings.activeLanguageCodes.size > 1
                                        ) {
                                            callbacks.onCycleLanguage(dir)
                                        } else {
                                            callbacks.onCursorAction(if (dir > 0) CursorAction.RIGHT else CursorAction.LEFT)
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )

                                if (settings.oneHandedMode == OneHandedMode.LEFT) {
                                    OneHandedSideRail(
                                        theme = theme,
                                        onFlip = { callbacks.onUpdateSettings { it.copy(oneHandedMode = OneHandedMode.RIGHT) } },
                                        onExpand = { callbacks.onUpdateSettings { it.copy(oneHandedMode = OneHandedMode.OFF) } }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OneHandedSideRail(
    theme: KeyboardThemeConfig,
    onFlip: () -> Unit,
    onExpand: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(52.dp)
            .padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        IconButton(
            onClick = onExpand,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(theme.specialKeyColor)
        ) {
            Icon(
                imageVector = Icons.Rounded.OpenInFull,
                contentDescription = "حالت تمام‌عرض",
                tint = theme.accentKeyColor,
                modifier = Modifier.size(18.dp)
            )
        }
        IconButton(
            onClick = onFlip,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(theme.specialKeyColor)
        ) {
            Icon(
                imageVector = Icons.Rounded.SwapHoriz,
                contentDescription = "جابه‌جایی جهت یک‌دستی",
                tint = theme.keyTextColor,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun InteractiveKeyGrid(
    rows: List<List<KeySpec>>,
    theme: KeyboardThemeConfig,
    settings: KeyboardSettings,
    layer: KeyboardLayer,
    shiftState: ShiftState,
    onDecodeGlide: (String) -> String?,
    onKeyPressed: (KeySpec) -> Unit,
    onCommitSpecial: (String) -> Unit,
    onGlideCommit: (word: String, meters: Float) -> Unit,
    onDeleteWord: () -> Unit,
    onSpaceSwipe: (direction: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val fontFamily = theme.fontStyle.toFontFamily()

    val currentSettings by rememberUpdatedState(settings)
    val currentLayer by rememberUpdatedState(layer)
    val currentOnDecodeGlide by rememberUpdatedState(onDecodeGlide)
    val currentOnKeyPressed by rememberUpdatedState(onKeyPressed)
    val currentOnCommitSpecial by rememberUpdatedState(onCommitSpecial)
    val currentOnGlideCommit by rememberUpdatedState(onGlideCommit)
    val currentOnDeleteWord by rememberUpdatedState(onDeleteWord)
    val currentOnSpaceSwipe by rememberUpdatedState(onSpaceSwipe)

    // Key bounding rects relative to grid root
    val keyRects = remember { mutableStateMapOf<String, Pair<KeySpec, Rect>>() }
    var gridRootOrigin by remember { mutableStateOf(Offset.Zero) }

    // Live touch states
    var pressedKey by remember { mutableStateOf<KeySpec?>(null) }
    var pressedRect by remember { mutableStateOf<Rect?>(null) }
    var longPressPopupKey by remember { mutableStateOf<KeySpec?>(null) }
    var longPressPopupRect by remember { mutableStateOf<Rect?>(null) }
    var highlightedPopupIdx by remember { mutableStateOf(0) }

    // Glide/Flow trail states
    val glidePoints = remember { mutableStateListOf<Offset>() }
    var isGliding by remember { mutableStateOf(false) }

    // Clear stale key rects when row layout changes
    LaunchedEffect(rows) {
        keyRects.clear()
    }

    fun findKeyAt(pos: Offset): Pair<KeySpec, Rect>? {
        return keyRects.values.firstOrNull { (_, rect) -> rect.contains(pos) }
            ?: keyRects.values.minByOrNull { (_, rect) ->
                val cx = rect.center.x
                val cy = rect.center.y
                hypot((pos.x - cx).toDouble(), (pos.y - cy).toDouble())
            }?.takeIf { (_, rect) ->
                val dx = (pos.x - rect.center.x)
                val dy = (pos.y - rect.center.y)
                hypot(dx.toDouble(), dy.toDouble()) < 85.0
            }
    }

    val rowHeightDp = settings.heightPreset.keyRowHeightDp.dp

    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                gridRootOrigin = coords.positionInRoot()
            }
            .pointerInput(rows) {
                val glideStartThresholdPx = with(density) { 26.dp.toPx() }
                val spaceSwipeThresholdPx = with(density) { 42.dp.toPx() }
                val backspaceSwipeThresholdPx = with(density) { 44.dp.toPx() }

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val startPos = down.position
                    val hit = findKeyAt(startPos)
                    val initialKey = hit?.first
                    pressedKey = initialKey
                    pressedRect = hit?.second
                    longPressPopupKey = null
                    longPressPopupRect = null
                    highlightedPopupIdx = 0
                    isGliding = false
                    glidePoints.clear()

                    val visitedChars = StringBuilder()
                    var totalDistancePx = 0f
                    var lastPos = startPos
                    var spaceSwiped = false
                    var backspaceSwiped = false
                    var backspaceRepeated = false

                    if (initialKey != null && initialKey.action is KeyAction.Character && currentLayer == KeyboardLayer.LETTERS) {
                        visitedChars.append(initialKey.output)
                    }

                    // Long-press timer for accent popups OR fast backspace repeat
                    val longPressJob: Job = scope.launch {
                        if (initialKey?.action == KeyAction.Backspace) {
                            delay(380L)
                            while (pressedKey?.action == KeyAction.Backspace && !backspaceSwiped) {
                                backspaceRepeated = true
                                currentOnKeyPressed(initialKey)
                                delay(65L)
                            }
                        } else if (initialKey != null && initialKey.longPressOptions.isNotEmpty()) {
                            delay(380L)
                            if (!isGliding && pressedKey?.id == initialKey.id) {
                                longPressPopupKey = initialKey
                                longPressPopupRect = hit.second
                                highlightedPopupIdx = 0
                            }
                        }
                    }

                    // Track pointer moves until release
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            change.consume()
                            break
                        }
                        val pos = change.position
                        val stepDist = hypot((pos.x - lastPos.x).toDouble(), (pos.y - lastPos.y).toDouble()).toFloat()
                        totalDistancePx += stepDist
                        lastPos = pos
                        change.consume()

                        // Case A: Long-press accent popup is open -> drag horizontally to pick option!
                        val popupKey = longPressPopupKey
                        if (popupKey != null && popupKey.longPressOptions.isNotEmpty()) {
                            val optionWidthPx = with(density) { 40.dp.toPx() }
                            val dx = pos.x - startPos.x
                            val deltaIdx = (dx / optionWidthPx).roundToInt()
                            highlightedPopupIdx = deltaIdx.coerceIn(0, popupKey.longPressOptions.lastIndex)
                            continue
                        }

                        // Case B: Spacebar swipe gesture (switch language or cursor move)
                        if (initialKey?.action == KeyAction.Space) {
                            val dx = pos.x - startPos.x
                            if (!spaceSwiped && abs(dx) > spaceSwipeThresholdPx) {
                                spaceSwiped = true
                                currentOnSpaceSwipe(if (dx > 0) 1 else -1)
                            }
                            continue
                        }

                        // Case C: Backspace swipe-left deletes whole word
                        if (initialKey?.action == KeyAction.Backspace) {
                            val dx = pos.x - startPos.x
                            if (!backspaceSwiped && dx < -backspaceSwipeThresholdPx) {
                                backspaceSwiped = true
                                longPressJob.cancel()
                                currentOnDeleteWord()
                            }
                            continue
                        }

                        // Case D: SwiftKey Flow Glide Typing across letter keys!
                        if (currentSettings.glideTypingEnabled &&
                            currentLayer == KeyboardLayer.LETTERS &&
                            initialKey?.action is KeyAction.Character &&
                            !initialKey.isSpecial
                        ) {
                            if (!isGliding && totalDistancePx > glideStartThresholdPx) {
                                isGliding = true
                                longPressJob.cancel()
                                glidePoints.add(startPos)
                            }
                            if (isGliding) {
                                glidePoints.add(pos)
                                if (glidePoints.size > 48) glidePoints.removeAt(0)
                                val over = findKeyAt(pos)?.first
                                if (over != null && over.action is KeyAction.Character && !over.isSpecial) {
                                    val ch = over.output
                                    if (visitedChars.isEmpty() || visitedChars.last().toString() != ch) {
                                        visitedChars.append(ch)
                                    }
                                }
                            }
                        }
                    }

                    longPressJob.cancel()

                    // Pointer lifted -> commit action
                    val activePopup = longPressPopupKey
                    when {
                        activePopup != null && activePopup.longPressOptions.isNotEmpty() -> {
                            val chosen = activePopup.longPressOptions.getOrElse(highlightedPopupIdx) {
                                activePopup.longPressOptions.first()
                            }
                            currentOnCommitSpecial(chosen)
                        }

                        isGliding -> {
                            val pathStr = visitedChars.toString()
                            val decoded = currentOnDecodeGlide(pathStr)
                            val meters = (totalDistancePx / (density.density * 160f)) * 0.0254f
                            if (!decoded.isNullOrBlank()) {
                                currentOnGlideCommit(decoded, meters)
                            } else if (initialKey != null) {
                                currentOnKeyPressed(initialKey)
                            }
                        }

                        spaceSwiped || backspaceSwiped || backspaceRepeated -> {
                            // Gesture already handled
                        }

                        initialKey != null -> {
                            currentOnKeyPressed(initialKey)
                        }
                    }

                    pressedKey = null
                    pressedRect = null
                    longPressPopupKey = null
                    longPressPopupRect = null
                    isGliding = false
                    glidePoints.clear()
                }
            }
    ) {
        // Key Rows
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            rows.forEachIndexed { rowIndex, rowKeys ->
                val isMiddleEnglishRow = rowKeys.size == 9 && layer == KeyboardLayer.LETTERS
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (isMiddleEnglishRow) 14.dp else 0.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    rowKeys.forEach { keySpec ->
                        KeyboardKeyCap(
                            keySpec = keySpec,
                            theme = theme,
                            shiftState = shiftState,
                            showSecondaryHint = settings.showSecondaryHints,
                            isPressed = pressedKey?.id == keySpec.id && !isGliding,
                            modifier = Modifier
                                .weight(keySpec.weight)
                                .height(if (rowIndex == 0 && settings.showNumberRow && layer == KeyboardLayer.LETTERS) 38.dp else rowHeightDp)
                                .testTag("key_${keySpec.id}")
                                .onGloballyPositioned { coords ->
                                    val rootPos = coords.positionInRoot()
                                    val localLeft = rootPos.x - gridRootOrigin.x
                                    val localTop = rootPos.y - gridRootOrigin.y
                                    keyRects[keySpec.id] = keySpec to Rect(
                                        left = localLeft,
                                        top = localTop,
                                        right = localLeft + coords.size.width,
                                        bottom = localTop + coords.size.height
                                    )
                                }
                        )
                    }
                }
            }
        }

        // Glowing Glide / Flow Trail Canvas Overlay
        if (isGliding && glidePoints.size >= 2) {
            GlideTrailOverlay(
                points = glidePoints.toList(),
                trailColor = theme.glideTrailColor,
                modifier = Modifier
                    .matchParentSize()
                    .zIndex(5f)
            )
        }

        // Floating Keypress Preview Bubble (SwiftKey Signature Detail)
        val pKey = pressedKey
        val pRect = pressedRect
        if (settings.showKeyPopup &&
            !isGliding &&
            longPressPopupKey == null &&
            pKey != null &&
            pRect != null &&
            pKey.action is KeyAction.Character &&
            !pKey.isSpecial
        ) {
            val bubbleWidthPx = with(density) { 48.dp.toPx() }
            val bubbleHeightPx = with(density) { 54.dp.toPx() }
            val xOffset = (pRect.center.x - bubbleWidthPx / 2f).roundToInt().coerceAtLeast(4)
            val yOffset = (pRect.top - bubbleHeightPx - with(density) { 6.dp.toPx() }).roundToInt()
            val labelText = if (shiftState != ShiftState.OFF) pKey.shiftLabel else pKey.label

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (theme.isBorderlessFlat) theme.suggestionHighlightColor else theme.accentKeyColor,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .offset { IntOffset(xOffset, yOffset) }
                    .size(width = 48.dp, height = 54.dp)
                    .border(
                        width = if (theme.isBorderlessFlat) 1.dp else 0.dp,
                        color = theme.keyTextColor.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(10.dp)
                    )
                    .zIndex(10f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = labelText,
                        color = if (theme.isBorderlessFlat) theme.keyTextColor else theme.accentTextColor,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = fontFamily
                    )
                }
            }
        }

        // Floating Long-Press Accent / Symbol Popup Picker
        val lpKey = longPressPopupKey
        val lpRect = longPressPopupRect
        if (lpKey != null && lpRect != null && lpKey.longPressOptions.isNotEmpty()) {
            val count = lpKey.longPressOptions.size
            val itemW = 38.dp
            val totalW = itemW * count + 12.dp
            val totalWPx = with(density) { totalW.toPx() }
            val popupHPx = with(density) { 48.dp.toPx() }
            val xOffset = (lpRect.center.x - totalWPx / 2f).roundToInt().coerceAtLeast(6)
            val yOffset = (lpRect.top - popupHPx - with(density) { 8.dp.toPx() }).roundToInt()

            Row(
                modifier = Modifier
                    .offset { IntOffset(xOffset, yOffset) }
                    .shadow(8.dp, RoundedCornerShape(12.dp))
                    .clip(RoundedCornerShape(12.dp))
                    .background(theme.toolbarColor)
                    .border(1.dp, theme.accentKeyColor, RoundedCornerShape(12.dp))
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .zIndex(12f),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                lpKey.longPressOptions.forEachIndexed { idx, opt ->
                    val isSelected = idx == highlightedPopupIdx
                    Box(
                        modifier = Modifier
                            .size(width = 36.dp, height = 40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) theme.accentKeyColor else theme.keyFillColor.copy(alpha = 0.4f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = opt,
                            color = if (isSelected) theme.accentTextColor else theme.keyTextColor,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = fontFamily
                        )
                    }
                }
            }
        }
    }
}
