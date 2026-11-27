package com.example.ui.keyboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.KeyboardHeightPreset
import com.example.domain.model.KeyboardSettings
import com.example.domain.model.KeyboardThemeConfig
import com.example.domain.model.OneHandedMode
import com.example.ui.theme.toFontFamily

enum class CursorAction {
    LEFT, RIGHT, UP, DOWN, SELECT_ALL, COPY, CUT, PASTE
}

@Composable
fun CursorControlPanel(
    theme: KeyboardThemeConfig,
    onCursorAction: (CursorAction) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fontFamily = theme.fontStyle.toFontFamily()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(216.dp)
            .background(theme.toolbarColor.copy(alpha = 0.96f))
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "پد ویرایش و مکان‌نما",
                color = theme.keyTextColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = fontFamily
            )
            IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "بستن", tint = theme.hintTextColor)
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: D-Pad Navigation
            Column(
                modifier = Modifier.weight(1.2f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CursorButton(
                    icon = Icons.Rounded.ArrowUpward,
                    label = "بالا",
                    theme = theme,
                    onClick = { onCursorAction(CursorAction.UP) },
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .height(44.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CursorButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        label = "چپ",
                        theme = theme,
                        onClick = { onCursorAction(CursorAction.LEFT) },
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    )
                    CursorButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowForward,
                        label = "راست",
                        theme = theme,
                        onClick = { onCursorAction(CursorAction.RIGHT) },
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    )
                }
                CursorButton(
                    icon = Icons.Rounded.ArrowDownward,
                    label = "پایین",
                    theme = theme,
                    onClick = { onCursorAction(CursorAction.DOWN) },
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .height(44.dp)
                )
            }

            // Right: Edit Actions
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CursorActionTile(
                        icon = Icons.Rounded.SelectAll,
                        label = "انتخاب همه",
                        theme = theme,
                        onClick = { onCursorAction(CursorAction.SELECT_ALL) },
                        modifier = Modifier.weight(1f)
                    )
                    CursorActionTile(
                        icon = Icons.Rounded.ContentCopy,
                        label = "کپی",
                        theme = theme,
                        onClick = { onCursorAction(CursorAction.COPY) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CursorActionTile(
                        icon = Icons.Rounded.ContentCut,
                        label = "برش",
                        theme = theme,
                        onClick = { onCursorAction(CursorAction.CUT) },
                        modifier = Modifier.weight(1f)
                    )
                    CursorActionTile(
                        icon = Icons.Rounded.ContentPaste,
                        label = "جای‌گذاری",
                        theme = theme,
                        onClick = { onCursorAction(CursorAction.PASTE) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun CursorButton(
    icon: ImageVector,
    label: String,
    theme: KeyboardThemeConfig,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(theme.keyFillColor)
            .border(0.7.dp, theme.keyBorderColor, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = label, tint = theme.keyTextColor, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun CursorActionTile(
    icon: ImageVector,
    label: String,
    theme: KeyboardThemeConfig,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fontFamily = theme.fontStyle.toFontFamily()
    Column(
        modifier = modifier
            .height(68.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(theme.specialKeyColor)
            .border(0.7.dp, theme.keyBorderColor, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = label, tint = theme.accentKeyColor, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            color = theme.keyTextColor,
            fontSize = 11.sp,
            fontFamily = fontFamily,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun QuickThemesPanel(
    currentTheme: KeyboardThemeConfig,
    allThemes: List<KeyboardThemeConfig>,
    onSelectTheme: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fontFamily = currentTheme.fontStyle.toFontFamily()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(172.dp)
            .background(currentTheme.toolbarColor.copy(alpha = 0.96f))
            .padding(vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "تغییر سریع تم کیبورد",
                color = currentTheme.keyTextColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = fontFamily
            )
            IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "بستن", tint = currentTheme.hintTextColor)
            }
        }
        Spacer(Modifier.height(6.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(allThemes, key = { it.id }) { item ->
                val selected = item.id == currentTheme.id
                Column(
                    modifier = Modifier
                        .width(104.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.linearGradient(listOf(item.bgStartColor, item.bgEndColor))
                        )
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) item.accentKeyColor else item.keyBorderColor,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { onSelectTheme(item.id) }
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Mini visual keycaps preview
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        repeat(4) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(16.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(item.keyFillColor)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(2.2f)
                                .height(14.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(item.keyFillColor)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(14.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(item.accentKeyColor)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (selected) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(item.accentKeyColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = item.accentTextColor,
                                    modifier = Modifier.size(10.dp)
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                        }
                        Text(
                            text = item.nameFa,
                            color = item.keyTextColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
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

@Composable
fun ResizeAndLayoutPanel(
    theme: KeyboardThemeConfig,
    settings: KeyboardSettings,
    onSelectHeight: (KeyboardHeightPreset) -> Unit,
    onSelectOneHanded: (OneHandedMode) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fontFamily = theme.fontStyle.toFontFamily()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(theme.toolbarColor.copy(alpha = 0.96f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "ابعاد کیبورد و حالت یک‌دستی",
                color = theme.keyTextColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = fontFamily
            )
            IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "بستن", tint = theme.hintTextColor)
            }
        }

        Text(
            text = "ارتفاع ردیف کلیدها",
            color = theme.hintTextColor,
            fontSize = 11.sp,
            fontFamily = fontFamily
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            KeyboardHeightPreset.entries.forEach { preset ->
                val selected = settings.heightPreset == preset
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) theme.accentKeyColor else theme.keyFillColor)
                        .clickable { onSelectHeight(preset) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = preset.displayNameFa,
                        color = if (selected) theme.accentTextColor else theme.keyTextColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = fontFamily
                    )
                }
            }
        }

        Text(
            text = "چیدمان افقی (حالت یک‌دستی)",
            color = theme.hintTextColor,
            fontSize = 11.sp,
            fontFamily = fontFamily
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OneHandedMode.entries.forEach { mode ->
                val selected = settings.oneHandedMode == mode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) theme.accentKeyColor else theme.keyFillColor)
                        .clickable { onSelectOneHanded(mode) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = mode.displayNameFa,
                        color = if (selected) theme.accentTextColor else theme.keyTextColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = fontFamily
                    )
                }
            }
        }
    }
}
