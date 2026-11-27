package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.KeyboardHeightPreset
import com.example.domain.model.KeyboardSettings
import com.example.domain.model.OneHandedMode
import com.example.domain.model.SpacebarGestureMode
import com.example.domain.model.TypingStats
import java.util.Locale

@Composable
fun SettingsAndStatsScreen(
    settings: KeyboardSettings,
    stats: TypingStats,
    learnedWordsCount: Int,
    onUpdateSettings: ((KeyboardSettings) -> KeyboardSettings) -> Unit,
    onResetStats: () -> Unit,
    onClearLearnedDictionary: () -> Unit,
    onClearUnpinnedClipboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        item {
            Text(
                text = "تنظیمات و آمار هوشمند تایپ",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Refined Graphite Telemetry Dashboard Card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(0.8.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.AutoGraph,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "آمار تایپ SwiftFlow",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        TextButton(onClick = onResetStats) {
                            Text(
                                "بازنشانی",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatMiniCard("بهره‌وری", "${stats.efficiencyPercent}%", Modifier.weight(1f))
                        StatMiniCard("کلمات", "${stats.totalWords}", Modifier.weight(1f))
                        StatMiniCard(
                            "مسافت Flow",
                            String.format(Locale.US, "%.1f m", stats.flowDistanceMeters),
                            Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatMiniCard("پیش‌بینی‌ها", "${stats.predictionsAccepted}", Modifier.weight(1f))
                        StatMiniCard("اصلاح خودکار", "${stats.autoCorrections}", Modifier.weight(1f))
                        StatMiniCard("کلمات یادگرفته", "$learnedWordsCount", Modifier.weight(1f))
                    }
                }
            }
        }

        // Section 1: Typing & Flow
        item {
            SettingsGroupCard(title = "تایپ هوشمند و SwiftKey Flow", icon = Icons.Rounded.Gesture) {
                SettingSwitchRow(
                    title = "تایپ کشیدنی (Glide / Flow)",
                    subtitle = "با کشیدن انگشت روی حروف، کلمه را به‌صورت پیوسته بنویسید",
                    checked = settings.glideTypingEnabled,
                    tag = "setting_glide_typing",
                    onCheckedChange = { v -> onUpdateSettings { it.copy(glideTypingEnabled = v) } }
                )
                SettingSwitchRow(
                    title = "اصلاح خودکار هوشمند (Auto-Correct)",
                    subtitle = "تصحیح خطاهای تایپی هنگام زدن کلید فاصله",
                    checked = settings.autoCorrectEnabled,
                    tag = "setting_auto_correct",
                    onCheckedChange = { v -> onUpdateSettings { it.copy(autoCorrectEnabled = v) } }
                )
                SettingSwitchRow(
                    title = "حروف بزرگ خودکار",
                    subtitle = "بزرگ کردن حرف اول جمله در زبان‌های لاتین و سیریلیک",
                    checked = settings.autoCapitalize,
                    tag = "setting_auto_cap",
                    onCheckedChange = { v -> onUpdateSettings { it.copy(autoCapitalize = v) } }
                )
                SettingSwitchRow(
                    title = "دو بار فاصله برای نقطه",
                    subtitle = "درج سریع نقطه و فاصله با دو بار لمس کلید Space",
                    checked = settings.doubleSpacePeriod,
                    tag = "setting_double_space",
                    onCheckedChange = { v -> onUpdateSettings { it.copy(doubleSpacePeriod = v) } }
                )
                SettingSwitchRow(
                    title = "پیشنهاد هوشمند ایموجی",
                    subtitle = "نمایش ایموجی مرتبط در نوار پیش‌بینی کلمات",
                    checked = settings.emojiPredictionsEnabled,
                    tag = "setting_emoji_predict",
                    onCheckedChange = { v -> onUpdateSettings { it.copy(emojiPredictionsEnabled = v) } }
                )
            }
        }

        // Section 2: Layout & Keys
        item {
            SettingsGroupCard(title = "چیدمان و کلیدها", icon = Icons.Rounded.Keyboard) {
                SettingSwitchRow(
                    title = "ردیف اعداد اختصاصی",
                    subtitle = "نمایش دائمی ردیف اعداد در بالای حروف",
                    checked = settings.showNumberRow,
                    tag = "setting_number_row",
                    onCheckedChange = { v -> onUpdateSettings { it.copy(showNumberRow = v) } }
                )
                SettingSwitchRow(
                    title = "نمایش علائم ثانویه روی کلیدها",
                    subtitle = "نمایش کاراکتر لمس طولانی در گوشه بالای کلید",
                    checked = settings.showSecondaryHints,
                    tag = "setting_secondary_hints",
                    onCheckedChange = { v -> onUpdateSettings { it.copy(showSecondaryHints = v) } }
                )
                SettingSwitchRow(
                    title = "حباب پیش‌نمایش هنگام لمس کلید",
                    subtitle = "نمایش بزرگ‌شده حرف لمس‌شده بالای انگشت",
                    checked = settings.showKeyPopup,
                    tag = "setting_key_popup",
                    onCheckedChange = { v -> onUpdateSettings { it.copy(showKeyPopup = v) } }
                )

                Text(
                    text = "ارتفاع کیبورد",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    KeyboardHeightPreset.entries.forEach { preset ->
                        val active = settings.heightPreset == preset
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .clickable { onUpdateSettings { it.copy(heightPreset = preset) } }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = preset.displayNameFa,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Text(
                    text = "حالت یک‌دستی",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OneHandedMode.entries.forEach { mode ->
                        val active = settings.oneHandedMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .clickable { onUpdateSettings { it.copy(oneHandedMode = mode) } }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.displayNameFa,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Text(
                    text = "ژست کشیدن روی کلید فاصله (Spacebar)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SpacebarGestureMode.entries.forEach { gMode ->
                        val active = settings.spacebarGestureMode == gMode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .clickable { onUpdateSettings { it.copy(spacebarGestureMode = gMode) } }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = gMode.displayNameFa,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Section 3: Sound & Haptics
        item {
            SettingsGroupCard(title = "صدا و بازخورد لمسی (Haptics)", icon = Icons.Rounded.Vibration) {
                SettingSwitchRow(
                    title = "صدای کلیدها هنگام تایپ",
                    subtitle = "پخش افکت صوتی استاندارد سیستم هنگام لمس کلیدها",
                    checked = settings.soundEnabled,
                    tag = "setting_sound",
                    onCheckedChange = { v -> onUpdateSettings { it.copy(soundEnabled = v) } }
                )
                SettingSwitchRow(
                    title = "لرزش لمسی کلیدها",
                    subtitle = "ایجاد حس تایپ دقیق با ویبره کوتاه",
                    checked = settings.hapticEnabled,
                    tag = "setting_haptic",
                    onCheckedChange = { v -> onUpdateSettings { it.copy(hapticEnabled = v) } }
                )
                if (settings.hapticEnabled) {
                    Column {
                        Text(
                            text = "شدت/مدت لرزش: ${settings.hapticDurationMs} میلی‌ثانیه",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Slider(
                            value = settings.hapticDurationMs.toFloat(),
                            onValueChange = { v -> onUpdateSettings { it.copy(hapticDurationMs = v.toInt()) } },
                            valueRange = 5f..55f
                        )
                    }
                }
            }
        }

        // Section 4: Privacy & Personal Dictionary
        item {
            SettingsGroupCard(title = "حریم خصوصی و دیکشنری شخصی", icon = Icons.Rounded.PrivacyTip) {
                SettingSwitchRow(
                    title = "حالت ناشناس (Incognito Mode)",
                    subtitle = "توقف موقت یادگیری کلمات جدید و ذخیره تاریخچه کلیپ‌بورد",
                    checked = settings.incognitoMode,
                    tag = "setting_incognito",
                    onCheckedChange = { v -> onUpdateSettings { it.copy(incognitoMode = v) } }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onClearLearnedDictionary,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("پاک‌سازی دیکشنری", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onClearUnpinnedClipboard,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("پاک‌سازی کلیپ‌بورد", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun StatMiniCard(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f))
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingsGroupCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            content()
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag)
        )
    }
}
