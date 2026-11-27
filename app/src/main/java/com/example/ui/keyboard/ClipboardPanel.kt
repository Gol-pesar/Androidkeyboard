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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.ClipboardItemEntity
import com.example.domain.model.KeyboardThemeConfig
import com.example.ui.theme.toFontFamily

@Composable
fun ClipboardPanel(
    theme: KeyboardThemeConfig,
    items: List<ClipboardItemEntity>,
    onPaste: (String) -> Unit,
    onTogglePin: (ClipboardItemEntity) -> Unit,
    onDelete: (Long) -> Unit,
    onAddClip: (content: String, shortcut: String?) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fontFamily = theme.fontStyle.toFontFamily()
    var showAddForm by remember { mutableStateOf(false) }
    var newClipText by remember { mutableStateOf("") }
    var newShortcut by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(232.dp)
            .background(theme.toolbarColor.copy(alpha = 0.96f))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.ContentPaste,
                    contentDescription = null,
                    tint = theme.accentKeyColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "کلیپ‌بورد و میان‌برها",
                    color = theme.keyTextColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(theme.accentKeyColor.copy(alpha = 0.2f))
                        .clickable { showAddForm = !showAddForm }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("clipboard_add_toggle")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "افزودن کلیپ",
                            tint = theme.accentKeyColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = if (showAddForm) "بستن" else "افزودن",
                            color = theme.accentKeyColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = fontFamily
                        )
                    }
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "بستن کلیپ‌بورد",
                        tint = theme.hintTextColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (showAddForm) {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newClipText,
                    onValueChange = { newClipText = it },
                    placeholder = { Text("متن آماده…", fontSize = 11.sp, fontFamily = fontFamily) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = theme.keyTextColor,
                        unfocusedTextColor = theme.keyTextColor,
                        focusedBorderColor = theme.accentKeyColor,
                        unfocusedBorderColor = theme.keyBorderColor
                    ),
                    modifier = Modifier.weight(1.7f)
                )
                OutlinedTextField(
                    value = newShortcut,
                    onValueChange = { newShortcut = it },
                    placeholder = { Text("میان‌بر", fontSize = 11.sp, fontFamily = fontFamily) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = theme.keyTextColor,
                        unfocusedTextColor = theme.keyTextColor,
                        focusedBorderColor = theme.accentKeyColor,
                        unfocusedBorderColor = theme.keyBorderColor
                    ),
                    modifier = Modifier.weight(0.9f)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(theme.accentKeyColor)
                        .clickable {
                            if (newClipText.isNotBlank()) {
                                onAddClip(newClipText.trim(), newShortcut.trim().ifBlank { null })
                                newClipText = ""
                                newShortcut = ""
                                showAddForm = false
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 14.dp)
                ) {
                    Text(
                        text = "ذخیره",
                        color = theme.accentTextColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamily
                    )
                }
            }
        } else if (items.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "کلیپ‌بورد شما خالی است",
                        color = theme.keyTextColor.copy(alpha = 0.8f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = fontFamily
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "روی «افزودن» بزنید یا متنی را در کادر آزمایش کپی کنید تا اینجا ذخیره شود.",
                        color = theme.hintTextColor,
                        fontSize = 11.sp,
                        fontFamily = fontFamily
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                items(items, key = { it.id }) { clip ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(theme.keyFillColor.copy(alpha = 0.72f))
                            .border(
                                width = if (clip.isPinned) 1.dp else 0.5.dp,
                                color = if (clip.isPinned) theme.accentKeyColor.copy(alpha = 0.7f) else theme.keyBorderColor,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { onPaste(clip.content) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = clip.content,
                                color = theme.keyTextColor,
                                fontSize = 13.sp,
                                fontFamily = fontFamily,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!clip.shortcut.isNullOrBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "⚡ میان‌بر: ${clip.shortcut}",
                                    color = theme.accentKeyColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = fontFamily
                                )
                            }
                        }
                        IconButton(
                            onClick = { onTogglePin(clip) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = "پین کردن",
                                tint = if (clip.isPinned) theme.accentKeyColor else theme.hintTextColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(
                            onClick = { onDelete(clip.id) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "حذف",
                                tint = theme.hintTextColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
