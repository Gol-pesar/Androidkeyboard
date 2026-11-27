package com.example.ui.keyboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.KeyboardCapslock
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.KeyAction
import com.example.domain.model.KeySpec
import com.example.domain.model.KeyboardThemeConfig
import com.example.domain.model.ShiftState
import com.example.ui.theme.toFontFamily

@Composable
fun KeyboardKeyCap(
    keySpec: KeySpec,
    theme: KeyboardThemeConfig,
    shiftState: ShiftState,
    showSecondaryHint: Boolean,
    isPressed: Boolean,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(theme.keyCornerRadiusDp.dp)
    val fontFamily = theme.fontStyle.toFontFamily()
    val flatMode = theme.isBorderlessFlat

    val baseFill = when {
        flatMode -> Color.Transparent
        keySpec.isAccent -> theme.accentKeyColor
        keySpec.isSpecial -> theme.specialKeyColor
        else -> theme.keyFillColor
    }
    val effectiveFill = if (isPressed) {
        if (flatMode) theme.keyTextColor.copy(alpha = 0.16f)
        else if (keySpec.isAccent) theme.accentKeyColor.copy(alpha = 0.78f)
        else theme.accentKeyColor.copy(alpha = 0.28f)
    } else {
        baseFill
    }

    val contentColor = when {
        flatMode -> theme.keyTextColor
        keySpec.isAccent -> theme.accentTextColor
        else -> theme.keyTextColor
    }

    val decoratedModifier = modifier
        .then(
            if (theme.keyElevation && !isPressed && !flatMode) {
                Modifier.shadow(elevation = 1.5.dp, shape = shape, clip = false)
            } else Modifier
        )
        .clip(shape)
        .background(effectiveFill)
        .then(
            if (theme.showKeyBorders && !flatMode) {
                Modifier.border(width = 0.8.dp, color = theme.keyBorderColor, shape = shape)
            } else Modifier
        )

    Box(
        modifier = decoratedModifier,
        contentAlignment = Alignment.Center
    ) {
        when (keySpec.action) {
            KeyAction.Shift -> {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = if (shiftState == ShiftState.CAPS_LOCK) {
                            Icons.Rounded.KeyboardCapslock
                        } else {
                            Icons.Rounded.KeyboardArrowUp
                        },
                        contentDescription = "تغییر حروف بزرگ",
                        tint = if (shiftState != ShiftState.OFF) theme.glideTrailColor else contentColor,
                        modifier = Modifier.size(23.dp)
                    )
                    if (shiftState == ShiftState.CAPS_LOCK) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(theme.glideTrailColor)
                        )
                    }
                }
            }

            KeyAction.Backspace -> {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Backspace,
                    contentDescription = "پاک کردن",
                    tint = contentColor,
                    modifier = Modifier.size(23.dp)
                )
            }

            KeyAction.Enter -> {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardReturn,
                    contentDescription = "تایید",
                    tint = contentColor,
                    modifier = Modifier.size(24.dp)
                )
            }

            KeyAction.LanguageSwitch -> {
                Icon(
                    imageVector = Icons.Rounded.Language,
                    contentDescription = "تغییر زبان",
                    tint = contentColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            KeyAction.EmojiToggle -> {
                Icon(
                    imageVector = Icons.Outlined.SentimentSatisfied,
                    contentDescription = "ایموجی",
                    tint = contentColor.copy(alpha = 0.92f),
                    modifier = Modifier.size(22.dp)
                )
            }

            KeyAction.Zwnj -> {
                // Authentic SwiftKey ZWNJ key: semicolon hint centered above crisp 'zwnj' label
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (showSecondaryHint && !keySpec.hint.isNullOrBlank()) {
                        Text(
                            text = keySpec.hint,
                            color = contentColor,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Normal,
                            fontFamily = fontFamily,
                            lineHeight = 18.sp
                        )
                    }
                    Text(
                        text = "zwnj",
                        color = theme.hintTextColor,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = fontFamily,
                        lineHeight = 11.sp
                    )
                }
            }

            KeyAction.Space -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = null,
                        tint = theme.hintTextColor.copy(alpha = 0.65f),
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = keySpec.label,
                        color = contentColor,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Normal,
                        fontFamily = fontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = theme.hintTextColor.copy(alpha = 0.65f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            else -> {
                val displayText = if (shiftState != ShiftState.OFF) keySpec.shiftLabel else keySpec.label
                val isNumberKey = keySpec.id.startsWith("num_")
                val showTopHint = showSecondaryHint &&
                    !keySpec.hint.isNullOrBlank() &&
                    !isNumberKey &&
                    keySpec.action is KeyAction.Character

                if (showTopHint) {
                    // Exact Microsoft SwiftKey vertical centered stack: hint centered directly above main character!
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 2.dp)
                    ) {
                        Text(
                            text = keySpec.hint!!,
                            color = theme.hintTextColor.copy(alpha = 0.9f),
                            fontSize = if (keySpec.hint.length > 2) 9.5.sp else 11.sp,
                            fontWeight = FontWeight.Normal,
                            fontFamily = fontFamily,
                            maxLines = 1,
                            lineHeight = 12.sp
                        )
                        Spacer(Modifier.height(1.dp))
                        Text(
                            text = displayText,
                            color = contentColor,
                            fontSize = if (keySpec.id == "period_key" || keySpec.id == "comma_key") 19.sp else 20.sp,
                            fontWeight = FontWeight.Normal,
                            fontFamily = fontFamily,
                            maxLines = 1,
                            lineHeight = 22.sp
                        )
                    }
                } else {
                    Text(
                        text = displayText,
                        color = contentColor,
                        fontSize = when {
                            isNumberKey -> 20.sp
                            keySpec.isSpecial && displayText.length > 1 -> 14.sp
                            else -> 20.sp
                        },
                        fontWeight = FontWeight.Normal,
                        fontFamily = fontFamily,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
