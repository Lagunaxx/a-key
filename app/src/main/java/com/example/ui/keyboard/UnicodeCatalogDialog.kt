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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.KeyboardThemePalette
import com.example.data.UnicodeCatalog
import com.example.data.UnicodeEntry

/**
 * Inline Unicode catalog overlay rendered inside KeyboardRoot (safe in InputMethodService — never spawns a Dialog window).
 */
@Composable
fun UnicodeCatalogOverlay(
    palette: KeyboardThemePalette,
    targetSlot: Pair<Int, Int>?,
    onInsert: (String) -> Unit,
    onCopy: (String) -> Unit,
    onAssignToSlot: ((row: Int, index: Int, glyph: String) -> Unit)?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedBlock by remember { mutableStateOf(UnicodeCatalog.blocks.first().id) }
    var searchQuery by remember { mutableStateOf("") }
    val filtered = remember(selectedBlock, searchQuery) {
        UnicodeCatalog.search(if (searchQuery.isBlank()) selectedBlock else null, searchQuery)
    }
    var selectedEntry by remember(filtered) {
        mutableStateOf<UnicodeEntry?>(filtered.firstOrNull())
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.chassisColor)
            .padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Header + compact search + close button in one row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = if (targetSlot != null) "Слот ${targetSlot.first + 1}.${targetSlot.second + 1}" else "Unicode",
                color = palette.keyText,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(28.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(palette.keyBg)
                    .border(0.6.dp, palette.borderColor.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Search, contentDescription = "Поиск", tint = palette.hintText, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(4.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text("sum, U+2211, 8721…", color = palette.hintText, fontSize = 10.5.sp, maxLines = 1)
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(color = palette.keyText, fontSize = 11.sp),
                        cursorBrush = SolidColor(palette.accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("unicode_search_input")
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Icon(
                        Icons.Filled.Clear,
                        contentDescription = "Очистить",
                        tint = palette.hintText,
                        modifier = Modifier.size(13.dp).clickable { searchQuery = "" }
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(palette.modifierBg)
                    .clickable(onClick = onDismiss)
                    .testTag("unicode_close_btn"),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Close, contentDescription = "Закрыть каталог", tint = palette.modifierText, modifier = Modifier.size(15.dp))
            }
        }

        // 14 Block chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            UnicodeCatalog.blocks.forEach { block ->
                val active = searchQuery.isBlank() && selectedBlock == block.id
                Box(
                    modifier = Modifier
                        .height(23.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (active) palette.accent else palette.modifierBg)
                        .clickable {
                            selectedBlock = block.id
                            searchQuery = ""
                        }
                        .padding(horizontal = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = block.title,
                        color = if (active) palette.accentText else palette.modifierText,
                        fontSize = 10.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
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
                .clip(RoundedCornerShape(7.dp))
                .background(palette.surfaceColor)
                .padding(3.dp)
        ) {
            if (filtered.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Символы не найдены", color = palette.hintText, fontSize = 11.5.sp)
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    items(filtered) { entry ->
                        val isSel = selectedEntry?.glyph == entry.glyph && selectedEntry?.blockId == entry.blockId
                        Box(
                            modifier = Modifier
                                .height(34.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isSel) palette.accent else palette.keyBg)
                                .border(
                                    width = if (isSel) 1.2.dp else 0.5.dp,
                                    color = if (isSel) palette.accent else palette.borderColor.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .clickable { selectedEntry = entry },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = entry.glyph,
                                color = if (isSel) palette.accentText else palette.keyText,
                                fontSize = if (entry.glyph.length > 1) 10.5.sp else 16.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Compact Inspector bar
        val inspected = selectedEntry
        if (inspected != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.keyBg)
                    .border(0.6.dp, palette.borderColor.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(palette.surfaceColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(inspected.glyph, color = palette.keyText, fontSize = if (inspected.glyph.length > 1) 11.sp else 19.sp)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = inspected.nameRu,
                        color = palette.keyText,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${inspected.hexCode} · ${inspected.decCode} · ${inspected.effectiveHtmlEntity}",
                        color = palette.hintText,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(palette.modifierBg)
                        .clickable { onCopy(inspected.glyph) }
                        .testTag("unicode_copy_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = "Копировать", tint = palette.modifierText, modifier = Modifier.size(14.dp))
                }
                Box(
                    modifier = Modifier
                        .height(28.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(palette.accent)
                        .clickable {
                            if (targetSlot != null && onAssignToSlot != null) {
                                onAssignToSlot(targetSlot.first, targetSlot.second, inspected.glyph)
                                onDismiss()
                            } else {
                                onInsert(inspected.glyph)
                            }
                        }
                        .testTag(if (targetSlot != null) "unicode_assign_slot_btn" else "unicode_insert_btn")
                        .padding(horizontal = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (targetSlot != null) "В слот" else "Вставить",
                        color = palette.accentText,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
