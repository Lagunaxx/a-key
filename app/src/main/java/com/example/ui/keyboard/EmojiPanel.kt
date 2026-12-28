package com.example.ui.keyboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
    onAction: (KeyboardAction) -> Unit,
    modifier: Modifier = Modifier
) {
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

    val displayed = remember(selectedCategory, settings.recentEmojis) {
        EmojiCatalog.byCategory(selectedCategory, settings.recentEmojis)
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Single compact row: scrollable category tabs + pinned Backspace on the right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                EmojiCatalog.categories.forEach { cat ->
                    val active = selectedCategory == cat.id
                    Row(
                        modifier = Modifier
                            .height(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (active) palette.accent else palette.modifierBg.copy(alpha = 0.65f))
                            .clickable { selectedCategory = cat.id }
                            .testTag("emoji_cat_${cat.id}")
                            .padding(horizontal = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(cat.icon, fontSize = 12.sp)
                        Text(
                            text = cat.title,
                            color = if (active) palette.accentText else palette.modifierText,
                            fontSize = 10.5.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(20.dp)
                    .background(palette.borderColor.copy(alpha = 0.55f))
            )

            // Always-accessible Backspace pinned to the right edge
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
                    .width(42.dp)
                    .height(30.dp),
                customContent = { tint ->
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                        contentDescription = "Удалить",
                        tint = tint,
                        modifier = Modifier.size(16.dp)
                    )
                }
            )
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

        // Expanded emoji grid using the extra vertical space freed above
        if (displayed.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Здесь появятся ваши частые эмодзи",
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
                    Box(
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .combinedClickable(
                                onClick = { onSelectEmoji(entry.emoji) },
                                onLongClick = { tooltipText = "${entry.emoji}  ${entry.nameRu}" }
                            )
                            .semantics { contentDescription = entry.nameRu },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = entry.emoji, fontSize = 20.sp)
                    }
                }
            }
        }
    }
}
