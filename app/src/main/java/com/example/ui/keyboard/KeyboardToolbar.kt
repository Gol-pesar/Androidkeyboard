package com.example.ui.keyboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.OpenWith
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.KeyboardSettings
import com.example.domain.model.KeyboardThemeConfig
import com.example.domain.model.OneHandedMode
import com.example.domain.model.PredictionCandidate
import com.example.domain.model.ToolbarPanel
import com.example.ui.theme.toFontFamily

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun KeyboardToolbarAndSuggestions(
    theme: KeyboardThemeConfig,
    settings: KeyboardSettings,
    activePanel: ToolbarPanel,
    predictions: List<PredictionCandidate>,
    onToggleToolbarExpanded: () -> Unit,
    onSelectPanel: (ToolbarPanel) -> Unit,
    onToggleOneHanded: () -> Unit,
    onToggleIncognito: () -> Unit,
    onToggleFinglish: () -> Unit,
    onOpenSettings: () -> Unit,
    onPredictionClick: (PredictionCandidate) -> Unit,
    onPredictionLongPress: (PredictionCandidate) -> Unit,
    modifier: Modifier = Modifier
) {
    val fontFamily = theme.fontStyle.toFontFamily()
    val flatMode = theme.isBorderlessFlat

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .background(if (flatMode) Color.Transparent else theme.toolbarColor.copy(alpha = 0.96f))
        ) {
            // Row 1: Authentic SwiftKey Minimal Monochrome Icon Toolbar
            AnimatedVisibility(visible = settings.toolbarExpanded) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SwiftKeyToolbarIcon(
                        icon = Icons.Outlined.AutoAwesome,
                        description = "حالت ناشناس",
                        isActive = settings.incognitoMode,
                        activeTint = Color(0xFFF59E0B),
                        theme = theme,
                        tag = "toolbar_incognito",
                        onClick = onToggleIncognito
                    )
                    SwiftKeyToolbarIcon(
                        icon = Icons.Outlined.Palette,
                        description = "تم سریع",
                        isActive = activePanel == ToolbarPanel.THEMES,
                        theme = theme,
                        tag = "toolbar_themes",
                        onClick = { onSelectPanel(if (activePanel == ToolbarPanel.THEMES) ToolbarPanel.NONE else ToolbarPanel.THEMES) }
                    )
                    SwiftKeyToolbarIcon(
                        icon = Icons.Outlined.EmojiEmotions,
                        description = "ایموجی و کائوموجی",
                        isActive = activePanel == ToolbarPanel.EMOJI,
                        theme = theme,
                        tag = "toolbar_emoji",
                        onClick = { onSelectPanel(if (activePanel == ToolbarPanel.EMOJI) ToolbarPanel.NONE else ToolbarPanel.EMOJI) }
                    )
                    SwiftKeyToolbarIcon(
                        icon = Icons.Outlined.ContentPaste,
                        description = "کلیپ‌بورد",
                        isActive = activePanel == ToolbarPanel.CLIPBOARD,
                        theme = theme,
                        tag = "toolbar_clipboard",
                        onClick = { onSelectPanel(if (activePanel == ToolbarPanel.CLIPBOARD) ToolbarPanel.NONE else ToolbarPanel.CLIPBOARD) }
                    )
                    SwiftKeyToolbarIcon(
                        icon = Icons.Outlined.Translate,
                        description = "فینگلیش هوشمند",
                        isActive = settings.smartFinglishEnabled,
                        theme = theme,
                        tag = "toolbar_finglish",
                        onClick = onToggleFinglish
                    )
                    SwiftKeyToolbarIcon(
                        icon = Icons.Outlined.OpenWith,
                        description = "پد مکان‌نما",
                        isActive = activePanel == ToolbarPanel.CURSOR,
                        theme = theme,
                        tag = "toolbar_cursor",
                        onClick = { onSelectPanel(if (activePanel == ToolbarPanel.CURSOR) ToolbarPanel.NONE else ToolbarPanel.CURSOR) }
                    )
                    SwiftKeyToolbarIcon(
                        icon = Icons.Outlined.MoreHoriz,
                        description = "ابعاد و امکانات بیشتر",
                        isActive = activePanel == ToolbarPanel.RESIZE || settings.oneHandedMode != OneHandedMode.OFF,
                        theme = theme,
                        tag = "toolbar_resize",
                        onClick = { onSelectPanel(if (activePanel == ToolbarPanel.RESIZE) ToolbarPanel.NONE else ToolbarPanel.RESIZE) }
                    )
                }
            }

            // Row 2: Circular Chevron Toggle on Left + 3 Clean Spacious SwiftKey Prediction Slots
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Iconic SwiftKey circular chevron button on the far left
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .border(1.dp, theme.keyTextColor.copy(alpha = 0.55f), CircleShape)
                        .background(theme.keyTextColor.copy(alpha = 0.06f))
                        .clickable(onClick = onToggleToolbarExpanded)
                        .testTag("toolbar_expand_toggle"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (settings.toolbarExpanded) {
                            Icons.Rounded.KeyboardArrowDown
                        } else {
                            Icons.Rounded.KeyboardArrowUp
                        },
                        contentDescription = "نمایش یا مخفی کردن نوار ابزار",
                        tint = theme.keyTextColor.copy(alpha = 0.85f),
                        modifier = Modifier.size(18.dp)
                    )
                }

                // 3-Slot Clean Prediction Row
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(start = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (predictions.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (settings.incognitoMode) {
                                    Icon(
                                        imageVector = Icons.Rounded.VisibilityOff,
                                        contentDescription = null,
                                        tint = Color(0xFFF59E0B),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Text(
                                    text = if (settings.incognitoMode) "حالت ناشناس فعال است" else "سلام · چطوری · من",
                                    color = theme.hintTextColor,
                                    fontSize = 13.sp,
                                    fontFamily = fontFamily
                                )
                            }
                        }
                    } else {
                        predictions.forEachIndexed { index, candidate ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .padding(horizontal = 3.dp, vertical = 4.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (!flatMode && candidate.isPrimary) {
                                            theme.suggestionHighlightColor.copy(alpha = 0.72f)
                                        } else {
                                            Color.Transparent
                                        }
                                    )
                                    .combinedClickable(
                                        onClick = { onPredictionClick(candidate) },
                                        onLongClick = { onPredictionLongPress(candidate) }
                                    )
                                    .testTag("prediction_slot_$index"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (candidate.isTransliteration) {
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(theme.glideTrailColor)
                                        )
                                    }
                                    Text(
                                        text = candidate.displayLabel,
                                        color = if (candidate.isPrimary) theme.keyTextColor else theme.keyTextColor.copy(alpha = 0.88f),
                                        fontSize = if (candidate.isEmoji) 19.sp else 16.sp,
                                        fontWeight = if (candidate.isPrimary) FontWeight.SemiBold else FontWeight.Normal,
                                        fontFamily = fontFamily,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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
private fun SwiftKeyToolbarIcon(
    icon: ImageVector,
    description: String,
    isActive: Boolean,
    theme: KeyboardThemeConfig,
    tag: String,
    activeTint: Color = theme.glideTrailColor,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (isActive) activeTint.copy(alpha = 0.14f) else Color.Transparent)
            .testTag(tag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (isActive) activeTint else theme.keyTextColor.copy(alpha = 0.92f),
            modifier = Modifier.size(21.dp)
        )
    }
}
