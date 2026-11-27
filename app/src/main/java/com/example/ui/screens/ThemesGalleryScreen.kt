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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.BuiltInThemes
import com.example.domain.model.KeyboardThemeConfig
import com.example.ui.keyboard.KeyboardBackgroundLayer

@Composable
fun ThemesGalleryScreen(
    activeThemeId: String,
    customThemes: List<KeyboardThemeConfig>,
    onSelectTheme: (String) -> Unit,
    onCreateNewTheme: () -> Unit,
    onEditCustomTheme: (KeyboardThemeConfig) -> Unit,
    onDeleteCustomTheme: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 158.dp),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Refined Header + Architectural Carbon Theme Studio Banner
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "تم‌ها و ظاهر کیبورد",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "پوسته دلخواه را انتخاب کنید یا تم اختصاصی بسازید",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .border(
                            0.9.dp,
                            Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.22f),
                                    MaterialTheme.colorScheme.outline
                                )
                            ),
                            RoundedCornerShape(16.dp)
                        )
                        .clickable(onClick = onCreateNewTheme)
                        .testTag("btn_open_theme_studio")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoFixHigh,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(19.dp)
                                )
                                Text(
                                    text = "استودیو طراحی تم اختصاصی",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "تصویر گالری، گرادیانت، نقش هندسی، شفافیت و شکل کلیدها را دقیق تنظیم کنید",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "ساخت تم جدید",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }

        // User's Custom Saved Themes Section
        if (customThemes.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = "تم‌های اختصاصی شما (${customThemes.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            items(customThemes, key = { it.id }) { theme ->
                ThemePreviewCard(
                    theme = theme,
                    isSelected = theme.id == activeThemeId,
                    onClick = { onSelectTheme(theme.id) },
                    onEdit = { onEditCustomTheme(theme) },
                    onDelete = { onDeleteCustomTheme(theme.id) }
                )
            }
        }

        // Built-in Themes Section
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text(
                text = "مجموعه تم‌های آماده (${BuiltInThemes.all.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        items(BuiltInThemes.all, key = { it.id }) { theme ->
            ThemePreviewCard(
                theme = theme,
                isSelected = theme.id == activeThemeId,
                onClick = { onSelectTheme(theme.id) }
            )
        }
    }
}

@Composable
private fun ThemePreviewCard(
    theme: KeyboardThemeConfig,
    isSelected: Boolean,
    onClick: () -> Unit,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(
                width = if (isSelected) 1.5.dp else 0.8.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .testTag("theme_card_${theme.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(98.dp)
            ) {
                KeyboardBackgroundLayer(
                    theme = theme,
                    modifier = Modifier.matchParentSize()
                )

                // Authentic Mini Keycap / Borderless Preview
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.Bottom)
                ) {
                    val sampleRow1 = listOf("ص", "ق", "ف", "غ", "ع", "ه", "خ")
                    val sampleRow2 = listOf("ش", "س", "ی", "ب", "ل", "ا", "ت")
                    listOf(sampleRow1, sampleRow2).forEach { letters ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            letters.forEach { ch ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(18.dp)
                                        .clip(RoundedCornerShape((theme.keyCornerRadiusDp * 0.45f).dp))
                                        .background(if (theme.isBorderlessFlat) Color.Transparent else theme.keyFillColor)
                                        .then(
                                            if (theme.showKeyBorders && !theme.isBorderlessFlat) {
                                                Modifier.border(
                                                    0.5.dp,
                                                    theme.keyBorderColor,
                                                    RoundedCornerShape((theme.keyCornerRadiusDp * 0.45f).dp)
                                                )
                                            } else Modifier
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = ch,
                                        color = theme.keyTextColor.copy(alpha = 0.85f),
                                        fontSize = 9.sp
                                    )
                                }
                            }
                        }
                    }
                    // Bottom bar preview
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1.2f)
                                .height(15.dp)
                                .clip(RoundedCornerShape((theme.keyCornerRadiusDp * 0.45f).dp))
                                .background(if (theme.isBorderlessFlat) Color.Transparent else theme.specialKeyColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("123", color = theme.hintTextColor, fontSize = 7.sp)
                        }
                        Box(
                            modifier = Modifier
                                .weight(3.6f)
                                .height(15.dp)
                                .clip(RoundedCornerShape((theme.keyCornerRadiusDp * 0.45f).dp))
                                .background(if (theme.isBorderlessFlat) Color.Transparent else theme.keyFillColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("فارسی", color = theme.keyTextColor.copy(alpha = 0.8f), fontSize = 8.sp)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1.4f)
                                .height(15.dp)
                                .clip(RoundedCornerShape((theme.keyCornerRadiusDp * 0.45f).dp))
                                .background(if (theme.isBorderlessFlat) Color.Transparent else theme.accentKeyColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "↵",
                                color = if (theme.isBorderlessFlat) theme.keyTextColor else theme.accentTextColor,
                                fontSize = 9.sp
                            )
                        }
                    }
                }

                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(7.dp)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "انتخاب شده",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = theme.nameFa,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (theme.isBorderlessFlat) "بدون کادر · مشکی مطلق" else theme.patternOverlay.displayNameFa,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }

                if (onEdit != null && onDelete != null) {
                    Row {
                        IconButton(onClick = onEdit, modifier = Modifier.size(30.dp)) {
                            Icon(
                                Icons.Outlined.Edit,
                                contentDescription = "ویرایش تم",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = "حذف تم",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
