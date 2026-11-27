package com.example.ui.keyboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.db.ClipboardItemEntity
import com.example.domain.model.EditorInputConfig
import com.example.domain.model.KeyAction
import com.example.domain.model.KeySpec
import com.example.domain.model.KeyboardInputMode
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
import kotlin.math.roundToInt
import kotlin.math.sqrt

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

/**
 * Isolated touch visual state: ONLY [TouchFeedbackOverlay] reads these properties,
 * so pressing, moving, releasing, or gliding triggers ZERO recompositions of the 46-key grid!
 */
@Stable
private class TouchOverlayState {
    var pressedKey by mutableStateOf<KeySpec?>(null)
    var pressedRect by mutableStateOf<Rect?>(null)
    var longPressPopupKey by mutableStateOf<KeySpec?>(null)
    var longPressPopupRect by mutableStateOf<Rect?>(null)
    var highlightedPopupIdx by mutableIntStateOf(0)
    var isGliding by mutableStateOf(false)
    val glidePoints = ArrayList<Offset>(64)
    var glideTick by mutableIntStateOf(0)

    fun reset() {
        pressedKey = null
        pressedRect = null
        longPressPopupKey = null
        longPressPopupRect = null
        highlightedPopupIdx = 0
        isGliding = false
        glidePoints.clear()
        glideTick++
    }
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
    modifier: Modifier = Modifier,
    inputConfig: EditorInputConfig = EditorInputConfig()
) {
    var layer by remember {
        mutableStateOf(
            if (inputConfig.mode != KeyboardInputMode.TEXT) KeyboardLayer.NUMPAD else KeyboardLayer.LETTERS
        )
    }
    var shiftState by remember { mutableStateOf(ShiftState.OFF) }
    var activePanel by remember { mutableStateOf(ToolbarPanel.NONE) }
    var lastShiftTapMs by remember { mutableLongStateOf(0L) }
    var lastSpaceTapMs by remember { mutableLongStateOf(0L) }

    // Auto-switch instantly whenever Android EditorInfo changes between text and numeric/phone/datetime fields
    LaunchedEffect(inputConfig.mode) {
        activePanel = ToolbarPanel.NONE
        layer = if (inputConfig.mode != KeyboardInputMode.TEXT) {
            KeyboardLayer.NUMPAD
        } else {
            KeyboardLayer.LETTERS
        }
    }

    val language = remember(settings.currentLanguageCode) {
        KeyboardLanguage.fromCode(settings.currentLanguageCode)
    }

    // Reset shift state when switching to non-case language
    LaunchedEffect(language) {
        if (!language.supportsCase && shiftState != ShiftState.OFF) {
            shiftState = ShiftState.OFF
        }
    }

    val spaceLabel = remember(language) { language.nativeName }
    val effectiveNumpadMode = if (inputConfig.mode == KeyboardInputMode.TEXT) {
        KeyboardInputMode.NUMBER
    } else {
        inputConfig.mode
    }

    val rows: List<List<KeySpec>> = remember(
        language,
        layer,
        effectiveNumpadMode,
        settings.showNumberRow,
        settings.useLocalizedDigits,
        settings.activeLanguageCodes,
        spaceLabel
    ) {
        if (layer == KeyboardLayer.NUMPAD) {
            KeyboardLayouts.numpadRows(effectiveNumpadMode, language)
        } else {
            buildList {
                if (layer == KeyboardLayer.LETTERS && settings.showNumberRow) {
                    add(KeyboardLayouts.numberRow(language, settings.useLocalizedDigits))
                }
                when (layer) {
                    KeyboardLayer.LETTERS -> addAll(KeyboardLayouts.letterRows(language))
                    KeyboardLayer.SYMBOLS_1 -> addAll(KeyboardLayouts.symbolsPage1(language, settings.useLocalizedDigits))
                    KeyboardLayer.SYMBOLS_2 -> addAll(KeyboardLayouts.symbolsPage2())
                    KeyboardLayer.NUMPAD -> Unit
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
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
    ) {
        KeyboardBackgroundLayer(
            theme = theme,
            modifier = Modifier.matchParentSize()
        )

        Column(modifier = Modifier.fillMaxWidth()) {
            if (layer == KeyboardLayer.NUMPAD) {
                NumpadTopBar(
                    theme = theme,
                    inputConfig = inputConfig,
                    latestClip = clipboardItems.firstOrNull()?.content,
                    clipboardOpen = activePanel == ToolbarPanel.CLIPBOARD,
                    onPasteQuickClip = { clip ->
                        callbacks.onKeyFeedback(KeyAction.Character(clip))
                        callbacks.onCommitText(clip)
                    },
                    onToggleClipboard = {
                        activePanel = if (activePanel == ToolbarPanel.CLIPBOARD) ToolbarPanel.NONE else ToolbarPanel.CLIPBOARD
                    },
                    onSwitchToLetters = {
                        activePanel = ToolbarPanel.NONE
                        layer = KeyboardLayer.LETTERS
                    }
                )
            } else {
                // Toolbar + 3-slot Smart Prediction Strip (isolated so predictions never recompose key grid)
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
            }

            // Instant panel switching (no AnimatedContent double-tree composition overhead!)
            when (activePanel) {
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
                                    when (keySpec.action) {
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
                                            if (layer == KeyboardLayer.NUMPAD) {
                                                callbacks.onCommitText(" ")
                                            } else {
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
                                        }
                                        KeyAction.SwitchToSymbols -> {
                                            layer = if (inputConfig.mode != KeyboardInputMode.TEXT) {
                                                KeyboardLayer.NUMPAD
                                            } else {
                                                KeyboardLayer.SYMBOLS_1
                                            }
                                        }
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

@Composable
private fun NumpadTopBar(
    theme: KeyboardThemeConfig,
    inputConfig: EditorInputConfig,
    latestClip: String?,
    clipboardOpen: Boolean,
    onPasteQuickClip: (String) -> Unit,
    onToggleClipboard: () -> Unit,
    onSwitchToLetters: () -> Unit
) {
    val fontFamily = remember(theme.fontStyle) { theme.fontStyle.toFontFamily() }
    val modeLabel = when (inputConfig.mode) {
        KeyboardInputMode.PHONE -> "شماره‌گیر"
        KeyboardInputMode.DATETIME -> "تاریخ و ساعت"
        else -> if (inputConfig.isPassword) "رمز عددی" else "صفحه‌کلید عددی"
    }
    // Surface quick OTP / numeric clipboard suggestion when safe (non-password) and clip contains a digit
    val quickNumericClip = remember(latestClip, inputConfig.isPassword) {
        val trimmed = latestClip?.trim().orEmpty()
        if (!inputConfig.isPassword && trimmed.length in 2..24 && trimmed.any { it.isDigit() }) trimmed else null
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .background(if (theme.isBorderlessFlat) androidx.compose.ui.graphics.Color.Transparent else theme.toolbarColor.copy(alpha = 0.96f))
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onToggleClipboard,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (clipboardOpen) theme.glideTrailColor.copy(alpha = 0.16f) else androidx.compose.ui.graphics.Color.Transparent)
                    .testTag("numpad_clipboard_btn")
            ) {
                Icon(
                    imageVector = Icons.Outlined.ContentPaste,
                    contentDescription = "کلیپ‌بورد",
                    tint = if (clipboardOpen) theme.glideTrailColor else theme.keyTextColor.copy(alpha = 0.85f),
                    modifier = Modifier.size(19.dp)
                )
            }

            if (quickNumericClip != null) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(theme.keyTextColor.copy(alpha = 0.10f))
                            .border(0.8.dp, theme.keyTextColor.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                            .clickable { onPasteQuickClip(quickNumericClip) }
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                            .testTag("numpad_quick_paste"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = quickNumericClip,
                            color = theme.keyTextColor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = fontFamily,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                Text(
                    text = modeLabel,
                    color = theme.hintTextColor,
                    fontSize = 12.sp,
                    fontFamily = fontFamily,
                    maxLines = 1
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(theme.keyTextColor.copy(alpha = 0.08f))
                    .clickable(onClick = onSwitchToLetters)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
                    .testTag("numpad_to_abc_btn"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "اب‌ج",
                    color = theme.keyTextColor.copy(alpha = 0.85f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = fontFamily
                )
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
    val fontFamily = remember(theme.fontStyle) { theme.fontStyle.toFontFamily() }
    val keyShape = remember(theme.keyCornerRadiusDp) { RoundedCornerShape(theme.keyCornerRadiusDp.dp) }

    val currentSettings by rememberUpdatedState(settings)
    val currentLayer by rememberUpdatedState(layer)
    val currentOnDecodeGlide by rememberUpdatedState(onDecodeGlide)
    val currentOnKeyPressed by rememberUpdatedState(onKeyPressed)
    val currentOnCommitSpecial by rememberUpdatedState(onCommitSpecial)
    val currentOnGlideCommit by rememberUpdatedState(onGlideCommit)
    val currentOnDeleteWord by rememberUpdatedState(onDeleteWord)
    val currentOnSpaceSwipe by rememberUpdatedState(onSpaceSwipe)

    // Plain non-snapshot structures: ZERO recomposition on layout/positioning!
    val keyRects = remember { HashMap<String, Pair<KeySpec, Rect>>(64) }
    val gridRootOrigin = remember { FloatArray(2) }
    val touchState = remember { TouchOverlayState() }

    // Synchronously clear stale key rects right before placing a new row layout
    remember(rows) {
        keyRects.clear()
        true
    }

    // Zero-allocation hit test using squared float distance
    fun findKeyAt(pos: Offset): Pair<KeySpec, Rect>? {
        val px = pos.x
        val py = pos.y
        var closest: Pair<KeySpec, Rect>? = null
        var bestDistSq = 85f * 85f
        for (entry in keyRects.values) {
            val rect = entry.second
            if (px >= rect.left && px <= rect.right && py >= rect.top && py <= rect.bottom) {
                return entry
            }
            val cx = (rect.left + rect.right) * 0.5f
            val cy = (rect.top + rect.bottom) * 0.5f
            val dx = px - cx
            val dy = py - cy
            val distSq = dx * dx + dy * dy
            if (distSq < bestDistSq) {
                bestDistSq = distSq
                closest = entry
            }
        }
        return closest
    }

    val rowHeightDp = settings.heightPreset.keyRowHeightDp.dp

    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                val root = coords.positionInRoot()
                gridRootOrigin[0] = root.x
                gridRootOrigin[1] = root.y
            }
            // Keyed on Unit so language/layer switches NEVER restart the gesture detector!
            .pointerInput(Unit) {
                val glideStartThresholdPx = with(density) { 26.dp.toPx() }
                val spaceSwipeThresholdPx = with(density) { 22.dp.toPx() }
                val backspaceSwipeThresholdPx = with(density) { 38.dp.toPx() }
                val optionWidthPx = with(density) { 40.dp.toPx() }
                val dpToMeters = 0.0254f / (density.density * 160f)

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val startPos = down.position
                    val hit = findKeyAt(startPos)
                    val initialKey = hit?.first
                    touchState.pressedKey = initialKey
                    touchState.pressedRect = hit?.second
                    touchState.longPressPopupKey = null
                    touchState.longPressPopupRect = null
                    touchState.highlightedPopupIdx = 0
                    touchState.isGliding = false
                    touchState.glidePoints.clear()

                    val visitedChars = StringBuilder(16)
                    var totalDistancePx = 0f
                    var lastPos = startPos
                    var spaceSwiped = false
                    var backspaceSwiped = false
                    var backspaceRepeated = false

                    if (initialKey != null && initialKey.action is KeyAction.Character && currentLayer == KeyboardLayer.LETTERS) {
                        visitedChars.append(initialKey.output)
                    }

                    val longPressJob: Job? = when {
                        initialKey?.action == KeyAction.Backspace -> scope.launch {
                            delay(360L)
                            while (touchState.pressedKey?.action == KeyAction.Backspace && !backspaceSwiped) {
                                backspaceRepeated = true
                                currentOnKeyPressed(initialKey)
                                delay(60L)
                            }
                        }
                        initialKey != null && initialKey.longPressOptions.isNotEmpty() -> scope.launch {
                            delay(360L)
                            if (!touchState.isGliding && touchState.pressedKey?.id == initialKey.id) {
                                touchState.longPressPopupKey = initialKey
                                touchState.longPressPopupRect = hit.second
                                touchState.highlightedPopupIdx = 0
                            }
                        }
                        else -> null
                    }

                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            change.consume()
                            break
                        }
                        val pos = change.position
                        val stepDx = pos.x - lastPos.x
                        val stepDy = pos.y - lastPos.y
                        totalDistancePx += sqrt(stepDx * stepDx + stepDy * stepDy)
                        lastPos = pos
                        change.consume()

                        // Case A: Long-press accent popup is open -> drag horizontally to pick option
                        val popupKey = touchState.longPressPopupKey
                        if (popupKey != null && popupKey.longPressOptions.isNotEmpty()) {
                            val dx = pos.x - startPos.x
                            val deltaIdx = (dx / optionWidthPx).roundToInt()
                            val clamped = deltaIdx.coerceIn(0, popupKey.longPressOptions.lastIndex)
                            if (touchState.highlightedPopupIdx != clamped) {
                                touchState.highlightedPopupIdx = clamped
                            }
                            continue
                        }

                        // Case B: Spacebar swipe gesture (skip on compact numpad space key)
                        if (initialKey?.action == KeyAction.Space && initialKey.id != "np_space") {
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
                                longPressJob?.cancel()
                                currentOnDeleteWord()
                            }
                            continue
                        }

                        // Case D: SwiftKey Flow Glide Typing across letter keys (draw-phase only!)
                        if (currentSettings.glideTypingEnabled &&
                            currentLayer == KeyboardLayer.LETTERS &&
                            initialKey?.action is KeyAction.Character &&
                            !initialKey.isSpecial
                        ) {
                            if (!touchState.isGliding && totalDistancePx > glideStartThresholdPx) {
                                touchState.isGliding = true
                                longPressJob?.cancel()
                                touchState.glidePoints.add(startPos)
                            }
                            if (touchState.isGliding) {
                                touchState.glidePoints.add(pos)
                                if (touchState.glidePoints.size > 48) {
                                    touchState.glidePoints.removeAt(0)
                                }
                                touchState.glideTick++
                                val over = findKeyAt(pos)?.first
                                if (over != null && over.action is KeyAction.Character && !over.isSpecial) {
                                    val ch = over.output
                                    if (visitedChars.isEmpty() || visitedChars[visitedChars.length - 1].toString() != ch) {
                                        visitedChars.append(ch)
                                    }
                                }
                            }
                        }
                    }

                    longPressJob?.cancel()

                    // Pointer lifted -> commit action immediately
                    val activePopup = touchState.longPressPopupKey
                    when {
                        activePopup != null && activePopup.longPressOptions.isNotEmpty() -> {
                            val chosen = activePopup.longPressOptions.getOrElse(touchState.highlightedPopupIdx) {
                                activePopup.longPressOptions.first()
                            }
                            currentOnCommitSpecial(chosen)
                        }

                        touchState.isGliding -> {
                            val pathStr = visitedChars.toString()
                            val decoded = currentOnDecodeGlide(pathStr)
                            val meters = totalDistancePx * dpToMeters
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

                    touchState.reset()
                }
            }
    ) {
        // Static Key Rows: ZERO snapshot reads of touchState -> NEVER recomposes on tap/drag/glide!
        val isNumpadLayer = layer == KeyboardLayer.NUMPAD
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (isNumpadLayer) 6.dp else 4.dp),
            verticalArrangement = Arrangement.spacedBy(if (isNumpadLayer) 6.dp else 5.dp)
        ) {
            rows.forEachIndexed { rowIndex, rowKeys ->
                val isMiddleEnglishRow = rowKeys.size == 9 && layer == KeyboardLayer.LETTERS
                val rowH = when {
                    isNumpadLayer -> (settings.heightPreset.keyRowHeightDp + 10).dp
                    rowIndex == 0 && settings.showNumberRow && layer == KeyboardLayer.LETTERS -> 38.dp
                    else -> rowHeightDp
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (isMiddleEnglishRow) 14.dp else 0.dp),
                    horizontalArrangement = Arrangement.spacedBy(if (isNumpadLayer) 6.dp else 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    rowKeys.forEach { keySpec ->
                        KeyboardKeyCap(
                            keySpec = keySpec,
                            theme = theme,
                            keyShape = keyShape,
                            fontFamily = fontFamily,
                            shiftState = shiftState,
                            showSecondaryHint = settings.showSecondaryHints,
                            modifier = Modifier
                                .weight(keySpec.weight)
                                .height(rowH)
                                .testTag("key_${keySpec.id}")
                                .onGloballyPositioned { coords ->
                                    val rootPos = coords.positionInRoot()
                                    val localLeft = rootPos.x - gridRootOrigin[0]
                                    val localTop = rootPos.y - gridRootOrigin[1]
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

        // Isolated Touch Feedback Overlay (pressed highlight + preview bubble + long-press popup + glide canvas)
        TouchFeedbackOverlay(
            touchState = touchState,
            theme = theme,
            keyShape = keyShape,
            fontFamily = fontFamily,
            shiftState = shiftState,
            showKeyPopup = settings.showKeyPopup && !isNumpadLayer,
            modifier = Modifier
                .matchParentSize()
                .zIndex(5f)
        )
    }
}

@Composable
private fun TouchFeedbackOverlay(
    touchState: TouchOverlayState,
    theme: KeyboardThemeConfig,
    keyShape: RoundedCornerShape,
    fontFamily: FontFamily,
    shiftState: ShiftState,
    showKeyPopup: Boolean,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val isGliding = touchState.isGliding
    val pKey = touchState.pressedKey
    val pRect = touchState.pressedRect
    val lpKey = touchState.longPressPopupKey
    val lpRect = touchState.longPressPopupRect

    Box(modifier = modifier) {
        // 1. Lightweight Pressed Key Highlight Overlay (avoids recomposing all 46 keys!)
        if (!isGliding && pKey != null && pRect != null) {
            val highlightColor = if (theme.isBorderlessFlat) {
                theme.keyTextColor.copy(alpha = 0.16f)
            } else if (pKey.isAccent) {
                theme.accentKeyColor.copy(alpha = 0.32f)
            } else {
                theme.accentKeyColor.copy(alpha = 0.24f)
            }
            val wDp = with(density) { pRect.width.toDp() }
            val hDp = with(density) { pRect.height.toDp() }
            Box(
                modifier = Modifier
                    .offset { IntOffset(pRect.left.roundToInt(), pRect.top.roundToInt()) }
                    .size(width = wDp, height = hDp)
                    .background(highlightColor, keyShape)
            )
        }

        // 2. Glowing Glide / Flow Trail Canvas Overlay (draw-phase only!)
        if (isGliding) {
            GlideTrailOverlay(
                points = touchState.glidePoints,
                tickProvider = { touchState.glideTick },
                trailColor = theme.glideTrailColor,
                modifier = Modifier.matchParentSize()
            )
        }

        // 3. Floating Keypress Preview Bubble
        if (showKeyPopup &&
            !isGliding &&
            lpKey == null &&
            pKey != null &&
            pRect != null &&
            pKey.action is KeyAction.Character &&
            !pKey.isSpecial
        ) {
            val bubbleWidthPx = with(density) { 48.dp.toPx() }
            val bubbleHeightPx = with(density) { 54.dp.toPx() }
            val xOffset = (pRect.center.x - bubbleWidthPx * 0.5f).roundToInt().coerceAtLeast(4)
            val yOffset = (pRect.top - bubbleHeightPx - with(density) { 6.dp.toPx() }).roundToInt()
            val labelText = if (shiftState != ShiftState.OFF) pKey.shiftLabel else pKey.label

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (theme.isBorderlessFlat) theme.suggestionHighlightColor else theme.accentKeyColor,
                shadowElevation = 4.dp,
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

        // 4. Floating Long-Press Accent / Symbol Popup Picker
        if (lpKey != null && lpRect != null && lpKey.longPressOptions.isNotEmpty()) {
            val count = lpKey.longPressOptions.size
            val itemW = 38.dp
            val totalW = itemW * count + 12.dp
            val totalWPx = with(density) { totalW.toPx() }
            val popupHPx = with(density) { 48.dp.toPx() }
            val xOffset = (lpRect.center.x - totalWPx * 0.5f).roundToInt().coerceAtLeast(6)
            val yOffset = (lpRect.top - popupHPx - with(density) { 8.dp.toPx() }).roundToInt()
            val highlightedIdx = touchState.highlightedPopupIdx

            Row(
                modifier = Modifier
                    .offset { IntOffset(xOffset, yOffset) }
                    .shadow(6.dp, RoundedCornerShape(12.dp))
                    .clip(RoundedCornerShape(12.dp))
                    .background(theme.toolbarColor)
                    .border(1.dp, theme.accentKeyColor, RoundedCornerShape(12.dp))
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .zIndex(12f),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                lpKey.longPressOptions.forEachIndexed { idx, opt ->
                    val isSelected = idx == highlightedIdx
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
