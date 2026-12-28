package com.example.ui.keyboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SpaceBar
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DEFAULT_CUSTOM_SYMBOL_ROW_1
import com.example.data.DEFAULT_CUSTOM_SYMBOL_ROW_2
import com.example.data.KeyboardSettings
import com.example.data.KeyboardThemePalette
import com.example.data.UnicodeCatalog
import com.example.ime.KeyboardAction

@Composable
fun SymbolsPanel(
    settings: KeyboardSettings,
    palette: KeyboardThemePalette,
    onInsertSymbol: (String) -> Unit,
    onAction: (KeyboardAction) -> Unit,
    onUpdateCustomSlot: (row: Int, index: Int, value: String) -> Unit,
    onApplyCustomPreset: (title: String, row1: List<String>, row2: List<String>) -> Unit,
    onResetCustomRows: () -> Unit,
    onOpenUnicodeCatalog: (targetSlot: Pair<Int, Int>?) -> Unit,
    modifier: Modifier = Modifier
) {
    var customMode by remember { mutableStateOf(false) }
    var editMode by remember { mutableStateOf(false) }
    var editingSlot by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var manualInput by remember { mutableStateOf("") }
    val gap = settings.keyGapDp.dp

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(gap)
        ) {
        // Submode toggle row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SubModePill(
                text = "Часто используемые",
                active = !customMode,
                palette = palette,
                onClick = { customMode = false; editMode = false },
                modifier = Modifier.weight(1f)
            )
            SubModePill(
                text = "Настраиваемые",
                active = customMode,
                palette = palette,
                onClick = { customMode = true },
                modifier = Modifier.weight(1f)
            )
            if (customMode) {
                Box(
                    modifier = Modifier
                        .height(28.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (editMode) palette.accent else palette.modifierBg)
                        .clickable { editMode = !editMode }
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Режим редактирования слотов",
                        tint = if (editMode) palette.accentText else palette.modifierText,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .height(28.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(palette.modifierBg)
                        .clickable { onResetCustomRows() }
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.RestartAlt,
                        contentDescription = "Сбросить ряды",
                        tint = palette.modifierText,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        // Scrollable symbol rows inside fixed body
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(gap)
        ) {
            if (!customMode) {
                UnicodeCatalog.frequentRows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(gap)
                    ) {
                        row.forEach { sym ->
                            KeyCap(
                                label = sym,
                                palette = palette,
                                keyStyle = settings.keyStyle,
                                cornerRadiusDp = settings.keyCornerRadiusDp,
                                fontSize = 17.sp,
                                onClick = { onInsertSymbol(sym) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                            )
                        }
                    }
                }
            } else {
                val curRow1 = settings.customSymbolRow1.ifEmpty { DEFAULT_CUSTOM_SYMBOL_ROW_1 }
                val curRow2 = settings.customSymbolRow2.ifEmpty { DEFAULT_CUSTOM_SYMBOL_ROW_2 }

                // Ready-to-use preset groups
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UnicodeCatalog.customPresets.forEach { preset ->
                        val active = curRow1 == preset.row1 && curRow2 == preset.row2
                        Box(
                            modifier = Modifier
                                .height(24.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) palette.accent else palette.modifierBg)
                                .border(
                                    width = 0.5.dp,
                                    color = if (active) palette.accent else palette.borderColor.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .clickable { onApplyCustomPreset(preset.title, preset.row1, preset.row2) }
                                .testTag("sym_preset_${preset.id}")
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = preset.title,
                                color = if (active) palette.accentText else palette.modifierText,
                                fontSize = 10.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1
                            )
                        }
                    }
                }

                Text(
                    text = if (editMode) "Нажмите слот, чтобы заменить вручную или из Unicode:"
                    else "Выберите группу выше или нажмите карандаш для правки слотов:",
                    color = palette.hintText,
                    fontSize = 9.5.sp
                )
                CustomSymbolRow(
                    rowItems = curRow1,
                    rowIndex = 0,
                    editMode = editMode,
                    settings = settings,
                    palette = palette,
                    gap = gap,
                    onClickSlot = { idx, sym ->
                        if (editMode) {
                            editingSlot = 0 to idx
                            manualInput = sym
                        } else {
                            onInsertSymbol(sym)
                        }
                    }
                )
                CustomSymbolRow(
                    rowItems = curRow2,
                    rowIndex = 1,
                    editMode = editMode,
                    settings = settings,
                    palette = palette,
                    gap = gap,
                    onClickSlot = { idx, sym ->
                        if (editMode) {
                            editingSlot = 1 to idx
                            manualInput = sym
                        } else {
                            onInsertSymbol(sym)
                        }
                    }
                )
            }
        }

        // Pinned bottom row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp),
            horizontalArrangement = Arrangement.spacedBy(gap)
        ) {
            KeyCap(
                label = "Все символы Unicode",
                palette = palette,
                keyStyle = settings.keyStyle,
                cornerRadiusDp = settings.keyCornerRadiusDp,
                isModifier = true,
                tag = "sym_open_unicode",
                onClick = { onOpenUnicodeCatalog(null) },
                modifier = Modifier
                    .weight(2.6f)
                    .height(38.dp),
                customContent = { tint ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.TravelExplore,
                            contentDescription = "Все символы Unicode",
                            tint = tint,
                            modifier = Modifier.size(15.dp)
                        )
                        Text("Unicode", color = tint, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            )
            KeyCap(
                label = "Пробел",
                palette = palette,
                keyStyle = settings.keyStyle,
                cornerRadiusDp = settings.keyCornerRadiusDp,
                onClick = { onAction(KeyboardAction.SPACE) },
                modifier = Modifier
                    .weight(2.2f)
                    .height(38.dp),
                customContent = { tint ->
                    Icon(
                        imageVector = Icons.Filled.SpaceBar,
                        contentDescription = "Пробел",
                        tint = tint.copy(alpha = 0.7f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            )
            KeyCap(
                label = "⌫",
                palette = palette,
                keyStyle = settings.keyStyle,
                cornerRadiusDp = settings.keyCornerRadiusDp,
                isModifier = true,
                autoRepeat = true,
                onClick = { onAction(KeyboardAction.BACKSPACE) },
                modifier = Modifier
                    .weight(1.0f)
                    .height(38.dp),
                customContent = { tint ->
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                        contentDescription = "Удалить",
                        tint = tint,
                        modifier = Modifier.size(16.dp)
                    )
                }
            )
            KeyCap(
                label = "↵",
                palette = palette,
                keyStyle = settings.keyStyle,
                cornerRadiusDp = settings.keyCornerRadiusDp,
                isAccent = true,
                onClick = { onAction(KeyboardAction.ENTER) },
                modifier = Modifier
                    .weight(1.1f)
                    .height(38.dp),
                customContent = { tint ->
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardReturn,
                        contentDescription = "Ввод",
                        tint = tint,
                        modifier = Modifier.size(17.dp)
                    )
                }
            )
        }
    }

    val slot = editingSlot
    if (slot != null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.shadowColor.copy(alpha = 0.35f))
                .clickable { editingSlot = null },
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
                Text(
                    text = "Редактировать слот ${slot.first + 1}.${slot.second + 1}",
                    color = palette.keyText,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(palette.keyBg)
                        .border(0.6.dp, palette.borderColor, RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    BasicTextField(
                        value = manualInput,
                        onValueChange = { if (it.length <= 4) manualInput = it },
                        singleLine = true,
                        textStyle = TextStyle(color = palette.keyText, fontSize = 14.sp),
                        cursorBrush = SolidColor(palette.accent),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1.4f)
                            .height(30.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.modifierBg)
                            .clickable {
                                editingSlot = null
                                onOpenUnicodeCatalog(slot)
                            }
                            .testTag("slot_pick_unicode"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Из Unicode", color = palette.modifierText, fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
                    }
                    Box(
                        modifier = Modifier
                            .weight(0.9f)
                            .height(30.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.modifierBg)
                            .clickable { editingSlot = null },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Отмена", color = palette.modifierText, fontSize = 10.5.sp)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(30.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.accent)
                            .clickable {
                                if (manualInput.isNotEmpty()) {
                                    onUpdateCustomSlot(slot.first, slot.second, manualInput)
                                }
                                editingSlot = null
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("ОК", color = palette.accentText, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun CustomSymbolRow(
    rowItems: List<String>,
    rowIndex: Int,
    editMode: Boolean,
    settings: KeyboardSettings,
    palette: KeyboardThemePalette,
    gap: androidx.compose.ui.unit.Dp,
    onClickSlot: (Int, String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(gap)
    ) {
        rowItems.forEachIndexed { idx, sym ->
            KeyCap(
                label = sym,
                palette = palette,
                keyStyle = settings.keyStyle,
                cornerRadiusDp = settings.keyCornerRadiusDp,
                isStickyActive = editMode,
                fontSize = 17.sp,
                tag = "custom_sym_${rowIndex}_${idx}",
                onClick = { onClickSlot(idx, sym) },
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
            )
        }
    }
}

@Composable
private fun SubModePill(
    text: String,
    active: Boolean,
    palette: KeyboardThemePalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(28.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (active) palette.accent else palette.modifierBg)
            .border(0.5.dp, if (active) palette.accent else palette.borderColor.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (active) palette.accentText else palette.modifierText,
            fontSize = 10.5.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1
        )
    }
}
