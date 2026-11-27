package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.ClipboardItemEntity
import com.example.domain.model.EditorInputConfig
import com.example.domain.model.KeyboardInputMode
import com.example.domain.model.KeyboardLanguage
import com.example.domain.model.KeyboardSettings
import com.example.domain.model.KeyboardThemeConfig
import com.example.domain.model.PredictionCandidate
import com.example.ui.keyboard.KeyboardCallbacks
import com.example.ui.keyboard.SwiftFlowKeyboardView
import com.example.ui.viewmodel.ImeStatus
import kotlinx.coroutines.delay

@Composable
fun HomeSandboxScreen(
    imeStatus: ImeStatus,
    settings: KeyboardSettings,
    activeTheme: KeyboardThemeConfig,
    allThemes: List<KeyboardThemeConfig>,
    clipboardItems: List<ClipboardItemEntity>,
    predictions: List<PredictionCandidate>,
    sandboxText: String,
    sandboxCursor: Int,
    sandboxSelectionAll: Boolean,
    onOpenImeSettings: () -> Unit,
    onOpenImePicker: () -> Unit,
    onNavigateToThemes: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onCopySandbox: () -> Unit,
    onClearSandbox: () -> Unit,
    onDecodeGlide: (String) -> String?,
    callbacks: KeyboardCallbacks,
    modifier: Modifier = Modifier
) {
    var showSetupCard by remember(imeStatus) { mutableStateOf(!imeStatus.isSelectedAsDefault) }
    var sandboxMode by remember { mutableStateOf(KeyboardInputMode.TEXT) }
    val currentLang = remember(settings.currentLanguageCode) {
        KeyboardLanguage.fromCode(settings.currentLanguageCode)
    }

    // Remember stable wrapped callbacks so SwiftFlowKeyboardView never recomposes due to callback identity churn
    val stableCallbacks = remember(callbacks, onNavigateToSettings) {
        object : KeyboardCallbacks by callbacks {
            override fun onOpenAppSettings() = onNavigateToSettings()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Minimal Executive Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .border(0.8.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Keyboard,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = "SwiftFlow",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${activeTheme.nameFa} · ${currentLang.nativeName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Understated Live Status Pill
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .border(0.8.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                    .clickable { showSetupCard = !showSetupCard }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("ime_status_chip"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(
                            if (imeStatus.isSelectedAsDefault) Color(0xFF22C55E)
                            else MaterialTheme.colorScheme.secondary
                        )
                )
                Text(
                    text = if (imeStatus.isSelectedAsDefault) "فعال" else "راه‌اندازی",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Upper Workspace: Sleek Activation Bar + Matte Editorial Sandbox
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AnimatedVisibility(visible = showSetupCard) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.8.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "فعال‌سازی کیبورد در سیستم",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (imeStatus.isEnabledInSettings) "مرحله ۱ انجام شد" else "۲ مرحله",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onOpenImeSettings,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (imeStatus.isEnabledInSettings) {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    contentColor = if (imeStatus.isEnabledInSettings) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.onPrimary
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("btn_enable_ime")
                            ) {
                                Text("۱. فعال‌سازی", style = MaterialTheme.typography.labelLarge)
                            }
                            OutlinedButton(
                                onClick = onOpenImePicker,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("btn_select_ime")
                            ) {
                                Text(
                                    "۲. انتخاب کیبورد",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Minimal Editorial Typing Surface
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .border(0.8.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "محیط تایپ آزمایشی",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (sandboxMode == KeyboardInputMode.NUMBER) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        }
                                    )
                                    .border(
                                        0.7.dp,
                                        if (sandboxMode == KeyboardInputMode.NUMBER) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outline
                                        },
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable {
                                        sandboxMode = if (sandboxMode == KeyboardInputMode.TEXT) {
                                            KeyboardInputMode.NUMBER
                                        } else {
                                            KeyboardInputMode.TEXT
                                        }
                                    }
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                                    .testTag("sandbox_mode_toggle")
                            ) {
                                Text(
                                    text = if (sandboxMode == KeyboardInputMode.NUMBER) "عددی ۱۲۳" else "حالت عددی",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (sandboxMode == KeyboardInputMode.NUMBER) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onNavigateToThemes,
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("sandbox_quick_theme_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Palette,
                                    contentDescription = "گالری تم‌ها",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = onCopySandbox,
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("sandbox_copy_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = "کپی در کلیپ‌بورد",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            IconButton(
                                onClick = onClearSandbox,
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("sandbox_clear_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "پاک کردن متن",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    HorizontalDivider(
                        thickness = 0.7.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp)
                    ) {
                        if (sandboxText.isEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "متن خود را اینجا تایپ کنید یا روی حروف بکشید…",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                )
                                Text(
                                    text = "تغییر زبان با کشیدن روی کلید فاصله · تبدیل هوشمند فینگلیش · نیم‌فاصله سریع",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                )
                            }
                        } else {
                            // Isolated blinking text scope -> zero recomposition of keyboard when blinking!
                            SandboxTextDisplay(
                                sandboxText = sandboxText,
                                sandboxCursor = sandboxCursor,
                                sandboxSelectionAll = sandboxSelectionAll
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        HorizontalDivider(
            thickness = 0.8.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
        )

        // Authentic Full-Width Embedded SwiftFlow Keyboard
        SwiftFlowKeyboardView(
            theme = activeTheme,
            settings = settings,
            allThemes = allThemes,
            predictions = predictions,
            clipboardItems = clipboardItems,
            onDecodeGlide = onDecodeGlide,
            callbacks = stableCallbacks,
            inputConfig = EditorInputConfig(mode = sandboxMode),
            modifier = Modifier.testTag("embedded_swiftflow_keyboard")
        )
    }
}

@Composable
private fun SandboxTextDisplay(
    sandboxText: String,
    sandboxCursor: Int,
    sandboxSelectionAll: Boolean
) {
    var cursorVisible by remember { mutableStateOf(true) }

    LaunchedEffect(sandboxText, sandboxCursor) {
        cursorVisible = true
        while (true) {
            delay(550L)
            cursorVisible = !cursorVisible
        }
    }

    val safeCursor = sandboxCursor.coerceIn(0, sandboxText.length)
    val highlightBg = MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)
    val cursorColor = if (cursorVisible) MaterialTheme.colorScheme.secondary else Color.Transparent

    val annotated = buildAnnotatedString {
        if (sandboxSelectionAll) {
            withStyle(SpanStyle(background = highlightBg)) {
                append(sandboxText)
            }
        } else {
            append(sandboxText.substring(0, safeCursor))
            withStyle(SpanStyle(color = cursorColor, fontWeight = FontWeight.Medium)) {
                append("|")
            }
            append(sandboxText.substring(safeCursor))
        }
    }

    Text(
        text = annotated,
        style = MaterialTheme.typography.bodyLarge.copy(
            fontSize = 17.sp,
            lineHeight = 27.sp
        ),
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sandbox_text_output")
    )
}
