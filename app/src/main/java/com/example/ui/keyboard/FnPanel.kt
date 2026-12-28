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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.KeyboardSettings
import com.example.data.KeyboardThemePalette
import com.example.data.ModifierState
import com.example.ime.KeyboardAction

private enum class FnSection(val code: String, val shortLabel: String, val fullTitle: String) {
    MODIFIERS("A", "Мод", "A. Модификаторы (залипание)"),
    EDITING("B", "Правка", "B. Редактирование и буфер"),
    NAVIGATION("C", "Курсор", "C. Перемещение и стрелки"),
    FUNCTION("D", "F1–12", "D. Функциональные (F1–F12)"),
    SYSTEM("E", "Сис", "E. Системные и прочие")
}

@Composable
fun FnPanel(
    settings: KeyboardSettings,
    modifiers: ModifierState,
    palette: KeyboardThemePalette,
    onUpdateModifiers: (ModifierState) -> Unit,
    onAction: (KeyboardAction) -> Unit,
    onFunctionKey: (Int) -> Unit,
    onBackToLetters: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSection by remember { mutableStateOf(FnSection.MODIFIERS) }
    val gap = settings.keyGapDp.dp
    val keyHeight = 42.dp

    val hasActiveMod = modifiers.ctrl || modifiers.shift || modifiers.shiftLocked ||
        modifiers.alt || modifiers.meta || modifiers.altGr || modifiers.caps || modifiers.insertOvr
    val hasActiveSysLock = modifiers.scrLock || modifiers.fnLock

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Top segmented switcher row: A | B | C | D | E
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FnSection.entries.forEach { section ->
                val active = selectedSection == section
                val showDot = (section == FnSection.MODIFIERS && hasActiveMod) ||
                    (section == FnSection.SYSTEM && hasActiveSysLock)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(30.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (active) palette.accent else palette.modifierBg)
                        .border(
                            width = 0.6.dp,
                            color = if (active) palette.accent else palette.borderColor.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(7.dp)
                        )
                        .clickable { selectedSection = section }
                        .semantics { contentDescription = section.fullTitle }
                        .testTag("fn_tab_${section.code.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    if (showDot) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 3.dp, end = 4.dp)
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(if (active) palette.accentText else palette.activeLed)
                        )
                    }
                    Text(
                        text = "${section.code}·${section.shortLabel}",
                        color = if (active) palette.accentText else palette.modifierText,
                        fontSize = 10.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Clip
                    )
                }
            }
        }

        // Section subtitle + active modifiers indicator
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = selectedSection.fullTitle,
                color = palette.hintText,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (hasActiveMod) {
                Text(
                    text = buildString {
                        append(modifiers.activeSummary())
                        if (modifiers.insertOvr) {
                            if (modifiers.activeSummary() != "нет") append(" · ")
                            append("OVR")
                        }
                    },
                    color = palette.accent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }

        // Active block keys (fits comfortably without scrolling)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(gap, Alignment.CenterVertically)
        ) {
            when (selectedSection) {
                FnSection.MODIFIERS -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                        KeyCap("Ctrl", palette, settings.keyStyle, settings.keyCornerRadiusDp, isModifier = true, isStickyActive = modifiers.ctrl, ledActive = modifiers.ctrl, fontSize = 13.5.sp, tag = "fn_ctrl", onClick = { onUpdateModifiers(modifiers.copy(ctrl = !modifiers.ctrl)) }, modifier = Modifier.weight(1f).height(keyHeight))
                        KeyCap("Shift", palette, settings.keyStyle, settings.keyCornerRadiusDp, isModifier = true, isStickyActive = modifiers.shift || modifiers.shiftLocked, ledActive = modifiers.shiftLocked, fontSize = 13.5.sp, tag = "fn_shift", onDoubleTap = { onUpdateModifiers(modifiers.copy(shiftLocked = !modifiers.shiftLocked, shift = false)) }, onClick = { onUpdateModifiers(modifiers.copy(shift = !modifiers.shift, shiftLocked = false)) }, modifier = Modifier.weight(1f).height(keyHeight))
                        KeyCap("Alt", palette, settings.keyStyle, settings.keyCornerRadiusDp, isModifier = true, isStickyActive = modifiers.alt, ledActive = modifiers.alt, fontSize = 13.5.sp, tag = "fn_alt", onClick = { onUpdateModifiers(modifiers.copy(alt = !modifiers.alt)) }, modifier = Modifier.weight(1f).height(keyHeight))
                        KeyCap("Win", palette, settings.keyStyle, settings.keyCornerRadiusDp, isModifier = true, isStickyActive = modifiers.meta, ledActive = modifiers.meta, fontSize = 13.5.sp, tag = "fn_meta", onClick = { onUpdateModifiers(modifiers.copy(meta = !modifiers.meta)) }, modifier = Modifier.weight(1f).height(keyHeight))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                        KeyCap("AltGr", palette, settings.keyStyle, settings.keyCornerRadiusDp, isModifier = true, isStickyActive = modifiers.altGr, ledActive = modifiers.altGr, fontSize = 13.5.sp, tag = "fn_altgr", onClick = { onUpdateModifiers(modifiers.copy(altGr = !modifiers.altGr)) }, modifier = Modifier.weight(1f).height(keyHeight))
                        KeyCap("Caps", palette, settings.keyStyle, settings.keyCornerRadiusDp, isModifier = true, ledActive = modifiers.caps, fontSize = 13.5.sp, tag = "fn_caps", onClick = { onUpdateModifiers(modifiers.copy(caps = !modifiers.caps)) }, modifier = Modifier.weight(1f).height(keyHeight))
                        KeyCap("Esc", palette, settings.keyStyle, settings.keyCornerRadiusDp, isModifier = true, fontSize = 13.5.sp, tag = "fn_esc", onClick = { onAction(KeyboardAction.ESC) }, modifier = Modifier.weight(1f).height(keyHeight))
                        KeyCap(if (modifiers.insertOvr) "OVR" else "INS", palette, settings.keyStyle, settings.keyCornerRadiusDp, isModifier = true, ledActive = modifiers.insertOvr, fontSize = 13.5.sp, tag = "fn_ins", onClick = { onAction(KeyboardAction.INS) }, modifier = Modifier.weight(1f).height(keyHeight))
                    }
                }

                FnSection.EDITING -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                        KeyCap("⌫ Bksp", palette, settings.keyStyle, settings.keyCornerRadiusDp, isModifier = true, autoRepeat = true, fontSize = 12.sp, onClick = { onAction(KeyboardAction.BACKSPACE) }, modifier = Modifier.weight(1f).height(keyHeight))
                        KeyCap("Delete", palette, settings.keyStyle, settings.keyCornerRadiusDp, isModifier = true, autoRepeat = true, fontSize = 12.sp, onClick = { onAction(KeyboardAction.DELETE) }, modifier = Modifier.weight(1f).height(keyHeight))
                        KeyCap("Tab ⇥", palette, settings.keyStyle, settings.keyCornerRadiusDp, isModifier = true, fontSize = 12.sp, onClick = { onAction(KeyboardAction.TAB) }, modifier = Modifier.weight(0.9f).height(keyHeight))
                        KeyCap("Enter ↵", palette, settings.keyStyle, settings.keyCornerRadiusDp, isAccent = true, fontSize = 12.sp, onClick = { onAction(KeyboardAction.ENTER) }, modifier = Modifier.weight(1.05f).height(keyHeight))
                        KeyCap("Уд.слово", palette, settings.keyStyle, settings.keyCornerRadiusDp, fontSize = 11.sp, onClick = { onAction(KeyboardAction.DELETE_WORD) }, modifier = Modifier.weight(1.1f).height(keyHeight))
                        KeyCap("Уд.строку", palette, settings.keyStyle, settings.keyCornerRadiusDp, fontSize = 11.sp, onClick = { onAction(KeyboardAction.DELETE_LINE) }, modifier = Modifier.weight(1.15f).height(keyHeight))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                        KeyCap("Копир.", palette, settings.keyStyle, settings.keyCornerRadiusDp, fontSize = 12.sp, onClick = { onAction(KeyboardAction.COPY) }, modifier = Modifier.weight(1f).height(keyHeight))
                        KeyCap("Вырез.", palette, settings.keyStyle, settings.keyCornerRadiusDp, fontSize = 12.sp, onClick = { onAction(KeyboardAction.CUT) }, modifier = Modifier.weight(1f).height(keyHeight))
                        KeyCap("Встав.", palette, settings.keyStyle, settings.keyCornerRadiusDp, fontSize = 12.sp, onClick = { onAction(KeyboardAction.PASTE) }, modifier = Modifier.weight(1f).height(keyHeight))
                        KeyCap("Всё (A)", palette, settings.keyStyle, settings.keyCornerRadiusDp, fontSize = 12.sp, onClick = { onAction(KeyboardAction.SELECT_ALL) }, modifier = Modifier.weight(1f).height(keyHeight))
                        KeyCap("Отм. (Z)", palette, settings.keyStyle, settings.keyCornerRadiusDp, fontSize = 12.sp, onClick = { onAction(KeyboardAction.UNDO) }, modifier = Modifier.weight(1f).height(keyHeight))
                        KeyCap("Повт. (Y)", palette, settings.keyStyle, settings.keyCornerRadiusDp, fontSize = 12.sp, onClick = { onAction(KeyboardAction.REDO) }, modifier = Modifier.weight(1f).height(keyHeight))
                    }
                }

                FnSection.NAVIGATION -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(gap),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(2.2f), verticalArrangement = Arrangement.spacedBy(gap)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                                Spacer(Modifier.weight(1f))
                                KeyCap("↑", palette, settings.keyStyle, settings.keyCornerRadiusDp, isModifier = true, autoRepeat = true, fontSize = 17.sp, onClick = { onAction(KeyboardAction.ARROW_UP) }, modifier = Modifier.weight(1f).height(keyHeight))
                                Spacer(Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                                KeyCap("←", palette, settings.keyStyle, settings.keyCornerRadiusDp, isModifier = true, autoRepeat = true, fontSize = 17.sp, onClick = { onAction(KeyboardAction.ARROW_LEFT) }, modifier = Modifier.weight(1f).height(keyHeight))
                                KeyCap("↓", palette, settings.keyStyle, settings.keyCornerRadiusDp, isModifier = true, autoRepeat = true, fontSize = 17.sp, onClick = { onAction(KeyboardAction.ARROW_DOWN) }, modifier = Modifier.weight(1f).height(keyHeight))
                                KeyCap("→", palette, settings.keyStyle, settings.keyCornerRadiusDp, isModifier = true, autoRepeat = true, fontSize = 17.sp, onClick = { onAction(KeyboardAction.ARROW_RIGHT) }, modifier = Modifier.weight(1f).height(keyHeight))
                            }
                        }
                        Column(modifier = Modifier.weight(3.1f), verticalArrangement = Arrangement.spacedBy(gap)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                                KeyCap("Home", palette, settings.keyStyle, settings.keyCornerRadiusDp, fontSize = 12.5.sp, onClick = { onAction(KeyboardAction.HOME) }, modifier = Modifier.weight(1f).height(keyHeight))
                                KeyCap("End", palette, settings.keyStyle, settings.keyCornerRadiusDp, fontSize = 12.5.sp, onClick = { onAction(KeyboardAction.END) }, modifier = Modifier.weight(1f).height(keyHeight))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                                KeyCap("PgUp", palette, settings.keyStyle, settings.keyCornerRadiusDp, fontSize = 12.5.sp, onClick = { onAction(KeyboardAction.PAGE_UP) }, modifier = Modifier.weight(1f).height(keyHeight))
                                KeyCap("PgDn", palette, settings.keyStyle, settings.keyCornerRadiusDp, fontSize = 12.5.sp, onClick = { onAction(KeyboardAction.PAGE_DOWN) }, modifier = Modifier.weight(1f).height(keyHeight))
                            }
                        }
                    }
                }

                FnSection.FUNCTION -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                        (1..6).forEach { num ->
                            KeyCap("F$num", palette, settings.keyStyle, settings.keyCornerRadiusDp, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, tag = "fn_f$num", onClick = { onFunctionKey(num) }, modifier = Modifier.weight(1f).height(keyHeight))
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                        (7..12).forEach { num ->
                            KeyCap("F$num", palette, settings.keyStyle, settings.keyCornerRadiusDp, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, tag = "fn_f$num", onClick = { onFunctionKey(num) }, modifier = Modifier.weight(1f).height(keyHeight))
                        }
                    }
                }

                FnSection.SYSTEM -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                        KeyCap("PrtSc", palette, settings.keyStyle, settings.keyCornerRadiusDp, isModifier = true, fontSize = 13.5.sp, onClick = { onAction(KeyboardAction.PRTSC) }, modifier = Modifier.weight(1f).height(keyHeight))
                        KeyCap("ScrLk", palette, settings.keyStyle, settings.keyCornerRadiusDp, isModifier = true, ledActive = modifiers.scrLock, fontSize = 13.5.sp, onClick = { onAction(KeyboardAction.SCRLK) }, modifier = Modifier.weight(1f).height(keyHeight))
                        KeyCap("Pause", palette, settings.keyStyle, settings.keyCornerRadiusDp, isModifier = true, fontSize = 13.5.sp, onClick = { onAction(KeyboardAction.PAUSE) }, modifier = Modifier.weight(1f).height(keyHeight))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                        KeyCap("Menu", palette, settings.keyStyle, settings.keyCornerRadiusDp, isModifier = true, fontSize = 13.5.sp, onClick = { onAction(KeyboardAction.MENU) }, modifier = Modifier.weight(1f).height(keyHeight))
                        KeyCap("NumLk", palette, settings.keyStyle, settings.keyCornerRadiusDp, isModifier = true, ledActive = modifiers.numLock, fontSize = 13.5.sp, onClick = { onAction(KeyboardAction.NUMLK) }, modifier = Modifier.weight(1f).height(keyHeight))
                        KeyCap("FnLk", palette, settings.keyStyle, settings.keyCornerRadiusDp, isModifier = true, ledActive = modifiers.fnLock, fontSize = 13.5.sp, onClick = { onAction(KeyboardAction.FNLK) }, modifier = Modifier.weight(1f).height(keyHeight))
                    }
                }
            }
        }

        // Pinned bottom bar across all A–E modes
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp),
            horizontalArrangement = Arrangement.spacedBy(gap)
        ) {
            KeyCap(
                label = "К буквам (АБВ)",
                palette = palette,
                keyStyle = settings.keyStyle,
                cornerRadiusDp = settings.keyCornerRadiusDp,
                isAccent = true,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                tag = "fn_back_to_letters",
                onClick = onBackToLetters,
                modifier = Modifier
                    .weight(1.9f)
                    .height(36.dp)
            )
            KeyCap(
                label = "Пробел",
                palette = palette,
                keyStyle = settings.keyStyle,
                cornerRadiusDp = settings.keyCornerRadiusDp,
                fontSize = 13.sp,
                tag = "fn_space",
                onClick = { onAction(KeyboardAction.SPACE) },
                modifier = Modifier
                    .weight(1.8f)
                    .height(36.dp)
            )
            KeyCap(
                label = "⌫",
                palette = palette,
                keyStyle = settings.keyStyle,
                cornerRadiusDp = settings.keyCornerRadiusDp,
                isModifier = true,
                autoRepeat = true,
                fontSize = 16.sp,
                accessibilityLabel = "Удалить символ",
                tag = "fn_bottom_bksp",
                onClick = { onAction(KeyboardAction.BACKSPACE) },
                modifier = Modifier
                    .weight(0.85f)
                    .height(36.dp)
            )
        }
    }
}
