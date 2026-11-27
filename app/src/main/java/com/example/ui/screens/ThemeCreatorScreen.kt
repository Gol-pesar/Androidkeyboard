package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.db.ClipboardItemEntity
import com.example.domain.model.BuiltInThemes
import com.example.domain.model.KeyAction
import com.example.domain.model.KeyFontStyle
import com.example.domain.model.KeyboardSettings
import com.example.domain.model.KeyboardThemeConfig
import com.example.domain.model.PatternOverlay
import com.example.domain.model.PredictionCandidate
import com.example.ui.keyboard.CursorAction
import com.example.ui.keyboard.KeyboardCallbacks
import com.example.ui.keyboard.SwiftFlowKeyboardView
import java.util.UUID

private val bgSwatches = listOf(
    0xFF0A0F1A, 0xFF082029, 0xFF130E2E, 0xFF2C1215, 0xFF091E16,
    0xFF1F0D18, 0xFF000000, 0xFF1E293B, 0xFF0F3D5E, 0xFF3B0764,
    0xFFE8EDF5, 0xFFF5F2EB, 0xFFFCE7F3, 0xFFECFDF5
)

private val keySwatches = listOf(
    0xFF1E293B, 0xFF124658, 0xFF2B255E, 0xFF4B2120, 0xFF194534,
    0xFF471C35, 0xFF14181F, 0xFF334155, 0xFFFFFFFF, 0xFFFFFDF9,
    0xFFF1F5F9, 0xFFE2E8F0
)

private val accentSwatches = listOf(
    0xFF14B8A6, 0xFF0EA5E9, 0xFF38BDF8, 0xFFEC4899, 0xFFF97316,
    0xFF10B981, 0xFFEAB308, 0xFF8B5CF6, 0xFFF43F5E, 0xFF292524
)

private val textSwatches = listOf(
    0xFFFFFFFF, 0xFFF0FDFA, 0xFFFEF08A, 0xFFE0F2FE, 0xFF0F172A, 0xFF4A042E, 0xFF1C1917
)

@Composable
fun ThemeCreatorScreen(
    initialTheme: KeyboardThemeConfig?,
    settings: KeyboardSettings,
    onSaveTheme: (KeyboardThemeConfig) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    var draft by remember(initialTheme) {
        mutableStateOf(
            initialTheme?.copy(isCustom = true) ?: BuiltInThemes.GraphiteMinimal.copy(
                id = "custom_${UUID.randomUUID().toString().take(8)}",
                name = "تم سفارشی من",
                nameFa = "تم سفارشی من",
                isCustom = true
            )
        )
    }

    // Zero-permission Android Photo Picker for custom theme photo background
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            draft = draft.copy(
                backgroundImageUri = uri.toString(),
                keyAlpha = draft.keyAlpha.coerceAtMost(0.72f)
            )
        }
    }

    val previewCallbacks = remember {
        object : KeyboardCallbacks {
            override fun onCommitText(text: String, isGlide: Boolean, glideDistanceMeters: Float) = Unit
            override fun onBackspace() = Unit
            override fun onDeleteWord() = Unit
            override fun onEnter() = Unit
            override fun onSpace() = Unit
            override fun onPredictionSelected(candidate: PredictionCandidate) = Unit
            override fun onPredictionForgotten(candidate: PredictionCandidate) = Unit
            override fun onCursorAction(action: CursorAction) = Unit
            override fun onCycleLanguage(direction: Int) = Unit
            override fun onSelectTheme(themeId: String) = Unit
            override fun onUpdateSettings(transform: (KeyboardSettings) -> KeyboardSettings) = Unit
            override fun onAddClipboard(content: String, shortcut: String?) = Unit
            override fun onToggleClipboardPin(item: ClipboardItemEntity) = Unit
            override fun onDeleteClipboard(id: Long) = Unit
            override fun onOpenAppSettings() = Unit
            override fun onKeyFeedback(action: KeyAction) = Unit
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("theme_creator_back")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "بازگشت",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Text(
                    text = "استودیو ساخت تم",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            Button(
                onClick = {
                    val cleanName = draft.nameFa.trim().ifBlank { "تم اختصاصی" }
                    onSaveTheme(draft.copy(name = cleanName, nameFa = cleanName, isCustom = true))
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("btn_save_custom_theme")
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("ذخیره و اعمال")
            }
        }

        // Live Interactive Keyboard Preview
        Surface(
            shape = RoundedCornerShape(16.dp),
            tonalElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp)
        ) {
            SwiftFlowKeyboardView(
                theme = draft,
                settings = settings.copy(showNumberRow = false, toolbarExpanded = true),
                allThemes = listOf(draft),
                predictions = listOf(
                    PredictionCandidate("زیبا", isPrimary = false),
                    PredictionCandidate("سلام", isPrimary = true),
                    PredictionCandidate("✨", isEmoji = true)
                ),
                clipboardItems = emptyList(),
                onDecodeGlide = { null },
                callbacks = previewCallbacks
            )
        }

        Spacer(Modifier.height(10.dp))

        // Scrollable Customization Controls
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Theme Name
            OutlinedTextField(
                value = draft.nameFa,
                onValueChange = { draft = draft.copy(nameFa = it, name = it) },
                label = { Text("نام تم شما") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("theme_name_input")
            )

            // Photo Background Section
            StudioSectionCard(title = "تصویر پس‌زمینه از گالری") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_pick_theme_photo")
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (draft.backgroundImageUri == null) "انتخاب تصویر گالری" else "تغییر تصویر")
                    }

                    if (draft.backgroundImageUri != null) {
                        OutlinedButton(
                            onClick = { draft = draft.copy(backgroundImageUri = null) },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "حذف تصویر", modifier = Modifier.size(18.dp))
                        }
                    }
                }

                if (draft.backgroundImageUri != null) {
                    LabeledSlider(
                        label = "تیرگی روی تصویر (${(draft.backgroundDimAlpha * 100).toInt()}%)",
                        value = draft.backgroundDimAlpha,
                        range = 0f..0.85f,
                        onValueChange = { draft = draft.copy(backgroundDimAlpha = it) }
                    )
                }
            }

            // Gradient & Patterns Section
            StudioSectionCard(title = "رنگ پس‌زمینه و نقش هندسی") {
                SwatchRow(
                    title = "رنگ اول گرادیانت",
                    swatches = bgSwatches,
                    selectedArgb = draft.backgroundStartArgb,
                    onSelect = {
                        draft = draft.copy(
                            backgroundStartArgb = it,
                            toolbarBackgroundArgb = it
                        )
                    }
                )
                SwatchRow(
                    title = "رنگ دوم گرادیانت",
                    swatches = bgSwatches,
                    selectedArgb = draft.backgroundEndArgb,
                    onSelect = { draft = draft.copy(backgroundEndArgb = it) }
                )

                Text(
                    text = "نقش و پترن پس‌زمینه",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PatternOverlay.entries.forEach { pat ->
                        val active = draft.patternOverlay == pat
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .clickable { draft = draft.copy(patternOverlay = pat) }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = pat.displayNameFa,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Keycap Styling Section
            StudioSectionCard(title = "رنگ و شکل کلیدها") {
                SwatchRow(
                    title = "رنگ کلیدهای اصلی",
                    swatches = keySwatches,
                    selectedArgb = draft.keyFillArgb,
                    onSelect = { draft = draft.copy(keyFillArgb = it) }
                )
                SwatchRow(
                    title = "رنگ دکمه تایید و رنگ تاکیدی (Flow)",
                    swatches = accentSwatches,
                    selectedArgb = draft.accentKeyFillArgb,
                    onSelect = {
                        draft = draft.copy(
                            accentKeyFillArgb = it,
                            glideTrailArgb = it,
                            suggestionHighlightArgb = it
                        )
                    }
                )
                SwatchRow(
                    title = "رنگ حروف روی کلید",
                    swatches = textSwatches,
                    selectedArgb = draft.keyTextArgb,
                    onSelect = { draft = draft.copy(keyTextArgb = it) }
                )

                LabeledSlider(
                    label = "شفافیت کلیدها (${(draft.keyAlpha * 100).toInt()}%)",
                    value = draft.keyAlpha,
                    range = 0f..1.0f,
                    onValueChange = { draft = draft.copy(keyAlpha = it) }
                )

                LabeledSlider(
                    label = "گردی گوشه کلیدها (${draft.keyCornerRadiusDp.toInt()} dp)",
                    value = draft.keyCornerRadiusDp,
                    range = 0f..20f,
                    onValueChange = { draft = draft.copy(keyCornerRadiusDp = it) }
                )

                Text(
                    text = "فونت کلیدها",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KeyFontStyle.entries.forEach { fs ->
                        val active = draft.fontStyle == fs
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .clickable { draft = draft.copy(fontStyle = fs) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = fs.displayNameFa,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("نمایش کادر دور کلیدها", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = draft.showKeyBorders,
                        onCheckedChange = { draft = draft.copy(showKeyBorders = it) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("سایه برجسته کلیدها", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = draft.keyElevation,
                        onCheckedChange = { draft = draft.copy(keyElevation = it) }
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun StudioSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}

@Composable
private fun SwatchRow(
    title: String,
    swatches: List<Long>,
    selectedArgb: Long,
    onSelect: (Long) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            swatches.forEach { argb ->
                val selected = argb == selectedArgb
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(
                            width = if (selected) 2.5.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.35f),
                            shape = CircleShape
                        )
                        .clickable { onSelect(argb) },
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = if (argb == 0xFFFFFFFF || argb == 0xFFFFFDF9 || argb == 0xFFF1F5F9) Color.Black else Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range
        )
    }
}
