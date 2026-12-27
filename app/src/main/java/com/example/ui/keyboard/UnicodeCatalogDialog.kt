package com.example.ui.keyboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.KeyboardThemePalette
import com.example.data.UnicodeCatalog
import com.example.data.UnicodeEntry

@Composable
fun UnicodeCatalogDialog(
    palette: KeyboardThemePalette,
    targetSlot: Pair<Int, Int>?,
    onInsert: (String) -> Unit,
    onCopy: (String) -> Unit,
    onAssignToSlot: ((row: Int, index: Int, glyph: String) -> Unit)?,
    onDismiss: () -> Unit
) {
    var selectedBlock by remember { mutableStateOf(UnicodeCatalog.blocks.first().id) }
    var searchQuery by remember { mutableStateOf("") }
    val filtered = remember(selectedBlock, searchQuery) {
        UnicodeCatalog.search(if (searchQuery.isBlank()) selectedBlock else null, searchQuery)
    }
    var selectedEntry by remember(filtered) {
        mutableStateOf<UnicodeEntry?>(filtered.firstOrNull())
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .fillMaxHeight(0.88f),
            shape = RoundedCornerShape(16.dp),
            color = palette.chassisColor,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (targetSlot != null) "Выбор символа для слота ${targetSlot.first + 1}.${targetSlot.second + 1}"
                            else "Каталог символов Unicode",
                            color = palette.keyText,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "14 блоков · поиск по RU/EN, U+XXXX, dec и HTML",
                            color = palette.hintText,
                            fontSize = 11.sp
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("unicode_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Закрыть каталог",
                            tint = palette.keyText
                        )
                    }
                }

                // Search bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Поиск: сумма, sum, U+2211, 8721, &sum;…", fontSize = 12.sp) },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = "Поиск", modifier = Modifier.size(18.dp))
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Clear, contentDescription = "Очистить", modifier = Modifier.size(18.dp))
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("unicode_search_input")
                )

                // 14 Block chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    UnicodeCatalog.blocks.forEach { block ->
                        val active = searchQuery.isBlank() && selectedBlock == block.id
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) palette.accent else palette.modifierBg)
                                .clickable {
                                    selectedBlock = block.id
                                    searchQuery = ""
                                }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = block.title,
                                color = if (active) palette.accentText else palette.modifierText,
                                fontSize = 11.5.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Symbol grid
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.surfaceColor)
                        .padding(6.dp)
                ) {
                    if (filtered.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "Символы не найдены",
                                color = palette.hintText,
                                fontSize = 13.sp
                            )
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 44.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(filtered) { entry ->
                                val isSel = selectedEntry?.glyph == entry.glyph && selectedEntry?.blockId == entry.blockId
                                Box(
                                    modifier = Modifier
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(if (isSel) palette.accent else palette.keyBg)
                                        .border(
                                            width = if (isSel) 1.5.dp else 0.5.dp,
                                            color = if (isSel) palette.accent else palette.borderColor.copy(alpha = 0.5f),
                                            shape = RoundedCornerShape(7.dp)
                                        )
                                        .clickable { selectedEntry = entry },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = entry.glyph,
                                        color = if (isSel) palette.accentText else palette.keyText,
                                        fontSize = if (entry.glyph.length > 1) 12.sp else 18.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // Inspector Card
                val inspected = selectedEntry
                if (inspected != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.keyBg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, palette.borderColor.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.surfaceColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = inspected.glyph,
                                        color = palette.keyText,
                                        fontSize = if (inspected.glyph.length > 1) 18.sp else 30.sp
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = inspected.nameRu,
                                        color = palette.keyText,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "${inspected.hexCode}  ·  Dec: ${inspected.decCode}  ·  ${inspected.effectiveHtmlEntity}",
                                        color = palette.hintText,
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (targetSlot != null && onAssignToSlot != null) {
                                    Button(
                                        onClick = {
                                            onAssignToSlot(targetSlot.first, targetSlot.second, inspected.glyph)
                                            onDismiss()
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("unicode_assign_slot_btn")
                                    ) {
                                        Text("Назначить в слот", fontSize = 12.sp, maxLines = 1)
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            onInsert(inspected.glyph)
                                            onDismiss()
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("unicode_insert_btn")
                                    ) {
                                        Text("Вставить", fontSize = 12.sp)
                                    }
                                }
                                OutlinedButton(
                                    onClick = { onCopy(inspected.glyph) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("unicode_copy_btn")
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Копировать", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
