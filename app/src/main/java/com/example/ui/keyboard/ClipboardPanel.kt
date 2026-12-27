package com.example.ui.keyboard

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.KeyboardThemePalette
import com.example.data.local.ClipboardEntity

@Composable
fun ClipboardPanel(
    items: List<ClipboardEntity>,
    palette: KeyboardThemePalette,
    onInsertClip: (String) -> Unit,
    onCopyClip: (String) -> Unit,
    onTogglePin: (ClipboardEntity) -> Unit,
    onDeleteClip: (Long) -> Unit,
    onAddManualClip: (String) -> Unit,
    onClearUnpinned: () -> Unit,
    modifier: Modifier = Modifier
) {
    var search by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    var manualText by remember { mutableStateOf("") }

    val filtered = remember(items, search) {
        if (search.isBlank()) items
        else items.filter { it.content.contains(search.trim(), ignoreCase = true) }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
        // Search + actions row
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
                    .height(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.keyBg)
                    .border(0.6.dp, palette.borderColor.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Search, contentDescription = "Поиск в буфере", tint = palette.hintText, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (search.isEmpty()) {
                        Text("Поиск (${items.size}/40)…", color = palette.hintText, fontSize = 11.sp, maxLines = 1)
                    }
                    BasicTextField(
                        value = search,
                        onValueChange = { search = it },
                        singleLine = true,
                        textStyle = TextStyle(color = palette.keyText, fontSize = 11.5.sp),
                        cursorBrush = SolidColor(palette.accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("clipboard_search_input")
                    )
                }
                if (search.isNotEmpty()) {
                    Icon(
                        Icons.Filled.Clear,
                        contentDescription = "Очистить",
                        tint = palette.hintText,
                        modifier = Modifier.size(14.dp).clickable { search = "" }
                    )
                }
            }
            SmallActionChip(
                icon = Icons.Filled.Add,
                contentDesc = "Добавить вручную",
                palette = palette,
                accent = true,
                onClick = { manualText = ""; showAddDialog = true },
                tag = "clipboard_add_btn"
            )
            SmallActionChip(
                icon = Icons.Filled.DeleteSweep,
                contentDesc = "Очистить незакреплённые",
                palette = palette,
                accent = false,
                onClick = onClearUnpinned,
                tag = "clipboard_clear_btn"
            )
        }

        // Clipboard items list
        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (items.isEmpty()) "История буфера пуста" else "Совпадений не найдено",
                        color = palette.hintText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    if (items.isEmpty()) {
                        Text(
                            text = "Скопируйте текст или нажмите «+» для ручного добавления",
                            color = palette.hintText.copy(alpha = 0.8f),
                            fontSize = 10.5.sp
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(filtered, key = { it.id }) { clip ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.keyBg)
                            .border(
                                width = if (clip.isPinned) 1.dp else 0.5.dp,
                                color = if (clip.isPinned) palette.accent.copy(alpha = 0.75f) else palette.borderColor.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable { onInsertClip(clip.content) }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = clip.content.replace('\n', ' '),
                                color = palette.keyText,
                                fontSize = 12.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TinyIconBtn(
                            icon = if (clip.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                            desc = if (clip.isPinned) "Открепить" else "Закрепить",
                            tint = if (clip.isPinned) palette.accent else palette.hintText,
                            onClick = { onTogglePin(clip) }
                        )
                        TinyIconBtn(
                            icon = Icons.Filled.ContentCopy,
                            desc = "Копировать снова",
                            tint = palette.hintText,
                            onClick = { onCopyClip(clip.content) }
                        )
                        TinyIconBtn(
                            icon = Icons.Filled.DeleteOutline,
                            desc = "Удалить запись",
                            tint = palette.hintText,
                            onClick = { onDeleteClip(clip.id) }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.shadowColor.copy(alpha = 0.35f))
                .clickable { showAddDialog = false },
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.surfaceColor)
                    .border(0.8.dp, palette.accent.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                    .clickable(enabled = false) {}
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Добавить запись в буфер", color = palette.keyText, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(palette.keyBg)
                        .border(0.6.dp, palette.borderColor, RoundedCornerShape(6.dp))
                        .padding(6.dp)
                ) {
                    if (manualText.isEmpty()) {
                        Text("Введите или вставьте текст…", color = palette.hintText, fontSize = 11.sp)
                    }
                    BasicTextField(
                        value = manualText,
                        onValueChange = { manualText = it },
                        textStyle = TextStyle(color = palette.keyText, fontSize = 11.5.sp),
                        cursorBrush = SolidColor(palette.accent),
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(30.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.modifierBg)
                            .clickable { showAddDialog = false },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Отмена", color = palette.modifierText, fontSize = 11.sp)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(30.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.accent)
                            .clickable {
                                if (manualText.isNotBlank()) onAddManualClip(manualText)
                                showAddDialog = false
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Добавить", color = palette.accentText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun SmallActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDesc: String,
    palette: KeyboardThemePalette,
    accent: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (accent) palette.accent else palette.modifierBg)
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDesc,
            tint = if (accent) palette.accentText else palette.modifierText,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun TinyIconBtn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    tint: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = icon, contentDescription = desc, tint = tint, modifier = Modifier.size(15.dp))
    }
}
