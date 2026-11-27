package com.example.ui.keyboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.KeyboardThemeConfig
import com.example.ui.theme.toFontFamily

private data class EmojiCategory(
    val title: String,
    val icon: String,
    val items: List<String>,
    val isWide: Boolean = false
)

private val emojiCategories = listOf(
    EmojiCategory(
        title = "لبخند",
        icon = "😀",
        items = listOf(
            "😀", "😃", "😄", "😁", "😆", "😅", "🤣", "😂", "🙂", "😉", "😊", "😇",
            "🥰", "😍", "🤩", "😘", "😗", "😚", "😋", "😛", "😜", "🤪", "🤨", "🧐",
            "🤓", "😎", "🥳", "😏", "😒", "😞", "😔", "😟", "😕", "🙁", "😣", "😖",
            "😫", "😩", "🥺", "😢", "😭", "😤", "😠", "😡", "🤯", "😳", "🥵", "🥶",
            "😱", "😨", "🤔", "🤭", "🤫", "🤥", "😴", "🤤", "🤢", "🤧", "🤒", "🤕"
        )
    ),
    EmojiCategory(
        title = "قلب و دست",
        icon = "❤️",
        items = listOf(
            "❤️", "🧡", "💛", "💚", "🩵", "💙", "💜", "🖤", "🤍", "🤎", "💔", "❤️‍🔥",
            "💕", "💞", "💓", "💗", "💖", "💘", "💝", "✨", "🔥", "⭐", "🌟", "💯",
            "👍", "👎", "👏", "🙌", "🫶", "🤝", "🙏", "✌️", "🤞", "🤟", "🤘", "👌",
            "🤌", "👋", "🤚", "🖐️", "✋", "💪", "👀", "🎉", "🎊", "🎈", "🎁", "🏆"
        )
    ),
    EmojiCategory(
        title = "غذا و طبیعت",
        icon = "☕",
        items = listOf(
            "☕", "🍵", "🧋", "🥤", "🍕", "🍔", "🍟", "🌮", "🍣", "🍰", "🎂", "🍩",
            "🍪", "🍫", "🍓", "🍒", "🍉", "🍑", "🥭", "🍎", "🌹", "🌷", "🌸", "🌺",
            "🌻", "🌼", "🌿", "🍀", "🍁", "☀️", "🌙", "⭐", "🌈", "☁️", "🌧️", "❄️",
            "🌊", "🔥", "🌍", "🇮🇷", "🚀", "✈️", "🚗", "🏡"
        )
    ),
    EmojiCategory(
        title = "کائوموجی",
        icon = "ʕ•ᴥ•ʔ",
        items = listOf(
            "(◕‿◕)", "(✿◠‿◠)", "¯\\_(ツ)_/¯", "(╯°□°)╯︵ ┻━┻",
            "(づ｡◕‿‿◕｡)づ", "ʕ•ᴥ•ʔ", "(¬‿¬)", "(☞ﾟヮﾟ)☞",
            "٩(◕‿◕｡)۶", "(╥﹏╥)", "(ง'̀-'́)ง", "♥‿♥",
            "(•_•)", "(⌐■_■)", "(*^▽^*)", "(⊙_⊙)"
        ),
        isWide = true
    ),
    EmojiCategory(
        title = "نمادها",
        icon = "✦",
        items = listOf(
            "✦", "✧", "❖", "◈", "★", "☆", "♛", "♔", "✓", "✗", "➜", "➔",
            "←", "↑", "→", "↓", "↔", "∞", "≈", "≠", "≤", "≥", "±", "÷",
            "×", "√", "π", "∑", "€", "£", "$", "¥", "﷼", "«", "»", "…"
        )
    )
)

@Composable
fun EmojiAndSymbolsPanel(
    theme: KeyboardThemeConfig,
    onInsert: (String) -> Unit,
    onBackspace: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val category = emojiCategories[selectedTab]
    val fontFamily = theme.fontStyle.toFontFamily()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(232.dp)
            .background(theme.toolbarColor.copy(alpha = 0.92f))
    ) {
        // Grid of Emojis / Kaomojis / Symbols
        LazyVerticalGrid(
            columns = GridCells.Fixed(if (category.isWide) 3 else 8),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            items(category.items) { item ->
                Box(
                    modifier = Modifier
                        .height(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (category.isWide) theme.keyFillColor.copy(alpha = 0.55f)
                            else theme.keyFillColor.copy(alpha = 0.15f)
                        )
                        .clickable { onInsert(item) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = item,
                        fontSize = if (category.isWide) 13.sp else 22.sp,
                        color = theme.keyTextColor,
                        fontFamily = fontFamily,
                        maxLines = 1
                    )
                }
            }
        }

        // Bottom Category Strip + Back to Keyboard + Backspace
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .background(theme.toolbarColor)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(40.dp)
                    .testTag("emoji_panel_close")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Keyboard,
                    contentDescription = "بازگشت به کیبورد",
                    tint = theme.accentKeyColor
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                emojiCategories.forEachIndexed { idx, cat ->
                    val active = idx == selectedTab
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (active) theme.accentKeyColor.copy(alpha = 0.22f)
                                else theme.keyFillColor.copy(alpha = 0.08f)
                            )
                            .clickable { selectedTab = idx }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = cat.icon,
                            fontSize = if (cat.isWide) 11.sp else 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (active) theme.accentKeyColor else theme.keyTextColor.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            IconButton(
                onClick = onBackspace,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                    contentDescription = "پاک کردن",
                    tint = theme.keyTextColor
                )
            }
        }
    }
}
