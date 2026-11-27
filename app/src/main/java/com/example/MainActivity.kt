package com.example

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.db.ClipboardItemEntity
import com.example.domain.model.KeyAction
import com.example.domain.model.KeyboardSettings
import com.example.domain.model.KeyboardThemeConfig
import com.example.domain.model.PredictionCandidate
import com.example.ui.keyboard.CursorAction
import com.example.ui.keyboard.KeyboardCallbacks
import com.example.ui.screens.HomeSandboxScreen
import com.example.ui.screens.LanguagesScreen
import com.example.ui.screens.SettingsAndStatsScreen
import com.example.ui.screens.ThemeCreatorScreen
import com.example.ui.screens.ThemesGalleryScreen
import com.example.ui.theme.SwiftFlowAppTheme
import com.example.ui.viewmodel.KeyboardAppViewModel
import kotlinx.coroutines.launch

private enum class AppTab(val labelFa: String, val icon: ImageVector, val tag: String) {
    SANDBOX("آزمایش زنده", Icons.Rounded.Keyboard, "nav_sandbox"),
    THEMES("تم‌ها", Icons.Rounded.Palette, "nav_themes"),
    LANGUAGES("زبان‌ها", Icons.Rounded.Language, "nav_languages"),
    SETTINGS("تنظیمات", Icons.Rounded.Tune, "nav_settings")
}

class MainActivity : ComponentActivity() {

    private val viewModel: KeyboardAppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SwiftFlowAppTheme(darkTheme = true) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    SwiftFlowRootScreen(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
private fun SwiftFlowRootScreen(viewModel: KeyboardAppViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val activeTheme by viewModel.activeTheme.collectAsStateWithLifecycle()
    val allThemes by viewModel.allThemes.collectAsStateWithLifecycle()
    val customThemes by viewModel.customThemes.collectAsStateWithLifecycle()
    val clipboardItems by viewModel.clipboardItems.collectAsStateWithLifecycle()
    val learnedWords by viewModel.learnedWords.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val imeStatus by viewModel.imeStatus.collectAsStateWithLifecycle()

    val sandboxText by viewModel.sandboxText.collectAsStateWithLifecycle()
    val sandboxCursor by viewModel.sandboxCursor.collectAsStateWithLifecycle()
    val sandboxSelectionAll by viewModel.sandboxSelectionAll.collectAsStateWithLifecycle()
    val sandboxPredictions by viewModel.sandboxPredictions.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(AppTab.SANDBOX) }
    var showThemeCreator by remember { mutableStateOf(false) }
    var editingTheme by remember { mutableStateOf<KeyboardThemeConfig?>(null) }

    // Refresh real system IME status whenever returning from Android Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshImeStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val sandboxCallbacks = remember(viewModel) {
        object : KeyboardCallbacks {
            override fun onCommitText(text: String, isGlide: Boolean, glideDistanceMeters: Float) {
                viewModel.sandboxCommitText(text, isGlide, glideDistanceMeters)
            }

            override fun onBackspace() = viewModel.sandboxBackspace()
            override fun onDeleteWord() = viewModel.sandboxDeleteWord()
            override fun onEnter() = viewModel.sandboxEnter()
            override fun onSpace() = viewModel.sandboxSpace()
            override fun onPredictionSelected(candidate: PredictionCandidate) = viewModel.sandboxPredictionSelected(candidate)
            override fun onPredictionForgotten(candidate: PredictionCandidate) {
                viewModel.forgetWord(candidate.text)
                scope.launch { snackbarHostState.showSnackbar("کلمه «${candidate.text}» از دیکشنری حذف شد") }
            }

            override fun onCursorAction(action: CursorAction) = viewModel.sandboxCursorAction(action)
            override fun onCycleLanguage(direction: Int) = viewModel.cycleLanguage(direction)
            override fun onSelectTheme(themeId: String) = viewModel.selectTheme(themeId)
            override fun onUpdateSettings(transform: (KeyboardSettings) -> KeyboardSettings) = viewModel.updateSettings(transform)
            override fun onAddClipboard(content: String, shortcut: String?) {
                viewModel.addClipboardClip(content, shortcut, pinned = !shortcut.isNullOrBlank())
            }

            override fun onToggleClipboardPin(item: ClipboardItemEntity) = viewModel.toggleClipboardPin(item)
            override fun onDeleteClipboard(id: Long) = viewModel.deleteClipboardItem(id)
            override fun onOpenAppSettings() {
                currentTab = AppTab.SETTINGS
            }

            override fun onKeyFeedback(action: KeyAction) = viewModel.performKeyFeedback(action)
        }
    }

    if (showThemeCreator) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            ThemeCreatorScreen(
                initialTheme = editingTheme,
                settings = settings,
                onSaveTheme = { saved ->
                    viewModel.saveCustomTheme(saved)
                    showThemeCreator = false
                    editingTheme = null
                    scope.launch { snackbarHostState.showSnackbar("تم «${saved.nameFa}» ذخیره و فعال شد") }
                },
                onBack = {
                    showThemeCreator = false
                    editingTheme = null
                }
            )
        }
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useNavRail) {
                    androidx.compose.foundation.layout.Column {
                        androidx.compose.material3.HorizontalDivider(
                            thickness = 0.7.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                        )
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.background,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            AppTab.entries.forEach { tab ->
                                NavigationBarItem(
                                    selected = currentTab == tab,
                                    onClick = { currentTab = tab },
                                    icon = { Icon(tab.icon, contentDescription = tab.labelFa) },
                                    label = { Text(tab.labelFa, style = MaterialTheme.typography.labelMedium) },
                                    colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag(tab.tag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        AppTab.entries.forEach { tab ->
                            NavigationRailItem(
                                selected = currentTab == tab,
                                onClick = { currentTab = tab },
                                icon = { Icon(tab.icon, contentDescription = tab.labelFa) },
                                label = { Text(tab.labelFa, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (currentTab) {
                        AppTab.SANDBOX -> {
                            HomeSandboxScreen(
                                imeStatus = imeStatus,
                                settings = settings,
                                activeTheme = activeTheme,
                                allThemes = allThemes,
                                clipboardItems = clipboardItems,
                                predictions = sandboxPredictions,
                                sandboxText = sandboxText,
                                sandboxCursor = sandboxCursor,
                                sandboxSelectionAll = sandboxSelectionAll,
                                onOpenImeSettings = {
                                    runCatching {
                                        context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                                    }
                                },
                                onOpenImePicker = {
                                    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                                    imm?.showInputMethodPicker()
                                },
                                onNavigateToThemes = { currentTab = AppTab.THEMES },
                                onNavigateToSettings = { currentTab = AppTab.SETTINGS },
                                onCopySandbox = {
                                    viewModel.copySandboxToClipboard()
                                    scope.launch { snackbarHostState.showSnackbar("متن در کلیپ‌بورد ذخیره شد") }
                                },
                                onClearSandbox = viewModel::clearSandbox,
                                onDecodeGlide = viewModel::decodeGlide,
                                callbacks = sandboxCallbacks
                            )
                        }

                        AppTab.THEMES -> {
                            ThemesGalleryScreen(
                                activeThemeId = settings.activeThemeId,
                                customThemes = customThemes,
                                onSelectTheme = { id ->
                                    viewModel.selectTheme(id)
                                    scope.launch { snackbarHostState.showSnackbar("تم کیبورد تغییر کرد") }
                                },
                                onCreateNewTheme = {
                                    editingTheme = null
                                    showThemeCreator = true
                                },
                                onEditCustomTheme = { theme ->
                                    editingTheme = theme
                                    showThemeCreator = true
                                },
                                onDeleteCustomTheme = { id ->
                                    viewModel.deleteCustomTheme(id)
                                    scope.launch { snackbarHostState.showSnackbar("تم سفارشی حذف شد") }
                                }
                            )
                        }

                        AppTab.LANGUAGES -> {
                            LanguagesScreen(
                                settings = settings,
                                onToggleLanguage = viewModel::toggleLanguageActive,
                                onSetCurrentLanguage = viewModel::setCurrentLanguage,
                                onUpdateSettings = viewModel::updateSettings
                            )
                        }

                        AppTab.SETTINGS -> {
                            SettingsAndStatsScreen(
                                settings = settings,
                                stats = stats,
                                learnedWordsCount = learnedWords.size,
                                onUpdateSettings = viewModel::updateSettings,
                                onResetStats = {
                                    viewModel.resetStats()
                                    scope.launch { snackbarHostState.showSnackbar("آمار تایپ بازنشانی شد") }
                                },
                                onClearLearnedDictionary = {
                                    viewModel.clearLearnedDictionary()
                                    scope.launch { snackbarHostState.showSnackbar("دیکشنری شخصی پاک‌سازی شد") }
                                },
                                onClearUnpinnedClipboard = {
                                    viewModel.clearUnpinnedClipboard()
                                    scope.launch { snackbarHostState.showSnackbar("موارد غیرپین‌شده کلیپ‌بورد پاک شد") }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
