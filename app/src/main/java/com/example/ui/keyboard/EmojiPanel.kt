package com.example.ui.keyboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.EmojiCatalog
import com.example.data.KeyboardSettings
import com.example.data.KeyboardThemePalette
import com.example.ime.KeyboardAction
import kotlinx.coroutines.delay

@Composable
fun EmojiPanel(
    settings: KeyboardSettings,
    palette: KeyboardThemePalette,
    onSelectEmoji: (String) -> Unit,
    onSkinToneChange: (Int) -> Unit,
    onAction: (KeyboardAction) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember {
        mutableStateOf(if (settings.recentEmojis.isNotEmpty()) "recent" else "smileys")
    }
    var tooltipText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(tooltipText) {
        if (tooltipText != null) {
            delay(1800L)
            tooltipText = null
        }
    }

    val displayed = remember(searchQuery, selectedCategory, settings.recentEmojis) {
        if (searchQuery.isNotBlank()) EmojiCatalog.search(searchQuery)
        else EmojiCatalog.byCategory(selectedCategory, settings.recentEmojis)
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Strictly single top row: search + 6 skin tones + Backspace
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Compact search field
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.keyBg)
                    .border(0.6.dp, palette.borderColor.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = "Поиск смайлов",
                    tint = palette.hintText,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Поиск RU/EN…",
                            color = palette.hintText,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(color = palette.keyText, fontSize = 11.5.sp),
                        cursorBrush = SolidColor(palette.accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("emoji_search_input")
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Filled.Clear,
                        contentDescription = "Очистить поиск",
                        tint = palette.hintText,
                        modifier = Modifier
                            .size(14.dp)
                            .clickable { searchQuery = "" }
                    )
                }
            }

            // 6 Fitzpatrick skin-tone dots with generous spacing around active ring
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                EmojiCatalog.skinTones.forEachIndexed { idx, tone ->
                    val active = settings.skinToneIndex == idx
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .then(
                                if (active) Modifier.border(1.5.dp, palette.accent, CircleShape)
                                else Modifier
                            )
                            .clickable { onSkinToneChange(idx) }
                            .semantics { contentDescription = "Тон кожи: ${tone.title}" }
                            .padding(3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(tone.previewColor)
                                .border(0.5.dp, palette.borderColor.copy(alpha = 0.6f), CircleShape)
                        )
                    }
                }
            }

            // Backspace in the exact same row
            KeyCap(
                label = "⌫",
                palette = palette,
                keyStyle = settings.keyStyle,
                cornerRadiusDp = settings.keyCornerRadiusDp,
                isModifier = true,
                autoRepeat = true,
                accessibilityLabel = "Удалить символ",
                tag = "emoji_backspace",
                onClick = { onAction(KeyboardAction.BACKSPACE) },
                modifier = Modifier
                    .width(36.dp)
                    .height(30.dp),
                customContent = { tint ->
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                        contentDescription = "Удалить",
                        tint = tint,
                        modifier = Modifier.size(15.dp)
                    )
                }
            )
        }

        // Category tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            EmojiCatalog.categories.forEach { cat ->
                val active = searchQuery.isBlank() && selectedCategory == cat.id
                Row(
                    modifier = Modifier
                        .height(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (active) palette.accent else palette.modifierBg.copy(alpha = 0.65f))
                        .clickable {
                            selectedCategory = cat.id
                            searchQuery = ""
                        }
                        .padding(horizontal = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(cat.icon, fontSize = 11.sp)
                    Text(
                        text = cat.title,
                        color = if (active) palette.accentText else palette.modifierText,
                        fontSize = 10.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1
                    )
                }
            }
        }

        // Tooltip banner on long-press
        AnimatedVisibility(visible = tooltipText != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(palette.accent.copy(alpha = 0.16f))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = tooltipText.orEmpty(),
                    color = palette.keyText,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Dense compact emoji grid matching ~38dp key height
        if (displayed.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (selectedCategory == "recent" && searchQuery.isBlank()) {
                        "Здесь появятся ваши частые эмодзи"
                    } else {
                        "Ничего не найдено"
                    },
                    color = palette.hintText,
                    fontSize = 12.sp
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 38.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                itemsIndexed(
                    items = displayed,
                    key = { idx, item -> "${item.categoryId}_${item.emoji}_$idx" }
                ) { _, entry ->
                    val glyph = EmojiCatalog.applySkinTone(entry, settings.skinToneIndex)
                    Box(
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .combinedClickable(
                                onClick = { onSelectEmoji(glyph) },
                                onLongClick = { tooltipText = "${glyph}  ${entry.nameRu}" }
                            )
                            .semantics { contentDescription = entry.nameRu },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = glyph, fontSize = 20.sp)
                    }
                }
            }
        }
    }
}
