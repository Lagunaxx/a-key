package com.example.ui.keyboard

import android.view.inputmethod.EditorInfo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.automirrored.filled.KeyboardTab
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardCapslock
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SpaceBar
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AlternateCharsCatalog
import com.example.data.KeyDef
import com.example.data.KeyboardLayoutDef
import com.example.data.KeyboardSettings
import com.example.data.KeyboardThemePalette
import com.example.data.ModifierState
import com.example.ime.KeyboardAction

@Composable
fun LettersPanel(
    layout: KeyboardLayoutDef,
    settings: KeyboardSettings,
    modifiers: ModifierState,
    palette: KeyboardThemePalette,
    imeAction: Int,
    onCharKey: (String) -> Unit,
    onAction: (KeyboardAction) -> Unit,
    onToggleShift: () -> Unit,
    onToggleShiftLock: () -> Unit,
    onToggleCaps: () -> Unit,
    onCycleLanguage: () -> Unit,
    onOpenSymbols: () -> Unit,
    onPreviewKey: (String?) -> Unit,
    onAltPopupStart: ((List<String>, LayoutCoordinates?, Offset) -> Boolean)? = null,
    onAltPopupMove: ((LayoutCoordinates?, Offset) -> Unit)? = null,
    onAltPopupCommit: ((LayoutCoordinates?, Offset) -> Unit)? = null,
    onAltPopupCancel: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val gap = settings.keyGapDp.dp
    val keyHeight = 38.dp
    val isUpper = modifiers.isUpperCase

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(gap)
    ) {
        val rowDirection = if (layout.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
        // 4 character rows (1 digit row + 3 alpha/symbol rows)
        layout.rows.filter { it.isNotEmpty() }.take(4).forEachIndexed { rowIndex, rowKeys ->
            CompositionLocalProvider(LocalLayoutDirection provides rowDirection) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(keyHeight),
                    horizontalArrangement = Arrangement.spacedBy(gap)
                ) {
                    rowKeys.forEachIndexed { keyIdx, def ->
                        val mainChar = resolveKeyChar(def, modifiers, isUpper)
                        val hintText = if (settings.showHints) {
                            when {
                                modifiers.altGr && def.altGr.isNotEmpty() -> {
                                    if (isUpper && def.shift.isNotEmpty()) def.shift else def.primary
                                }
                                isUpper && def.shift.isNotEmpty() && !def.primary.all(Char::isLetter) && def.shift != def.primary -> def.primary
                                !isUpper && def.shift.isNotEmpty() && !def.primary.all(Char::isLetter) -> def.shift
                                def.altGr.isNotEmpty() -> def.altGr
                                else -> ""
                            }
                        } else ""

                        val altChars = remember(def, layout.code, modifiers.altGr, isUpper, mainChar, hintText) {
                            AlternateCharsCatalog.forKey(
                                def = def,
                                layoutCode = layout.code,
                                modifiers = modifiers,
                                isUpper = isUpper,
                                mainChar = mainChar,
                                hintText = hintText
                            )
                        }

                        KeyCap(
                            label = mainChar,
                            hint = hintText,
                            palette = palette,
                            keyStyle = settings.keyStyle,
                            cornerRadiusDp = settings.keyCornerRadiusDp,
                            fontSize = if (mainChar.length > 1) 13.5.sp else 16.5.sp,
                            tag = "letter_${rowIndex}_${keyIdx}",
                            altChars = altChars,
                            showAltDot = settings.showHints && hintText.isEmpty() && altChars.isNotEmpty(),
                            onPressPreview = if (settings.showKeyPopup) onPreviewKey else null,
                            onAltPopupStart = onAltPopupStart,
                            onAltPopupMove = onAltPopupMove,
                            onAltPopupCommit = onAltPopupCommit,
                            onAltPopupCancel = onAltPopupCancel,
                            onClick = { onCharKey(mainChar) },
                            modifier = Modifier
                                .weight(def.widthWeight.coerceAtLeast(0.1f))
                                .height(keyHeight)
                        )
                    }
                }
            }
        }

        // 5th Row: Bottom controls (Shift double-tap, Caps, Lang, Tab, Arrows, Space, Sym, Backspace, Enter)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(keyHeight),
            horizontalArrangement = Arrangement.spacedBy(gap)
        ) {
            KeyCap(
                label = if (modifiers.shiftLocked) "⇪" else "⇧",
                palette = palette,
                keyStyle = settings.keyStyle,
                cornerRadiusDp = settings.keyCornerRadiusDp,
                isModifier = true,
                isStickyActive = modifiers.shift || modifiers.shiftLocked,
                ledActive = modifiers.shiftLocked,
                fontSize = 17.sp,
                accessibilityLabel = "Регистр Shift",
                tag = "key_shift",
                onDoubleTap = onToggleShiftLock,
                onClick = onToggleShift,
                modifier = Modifier
                    .weight(1.1f)
                    .height(keyHeight)
            )
            KeyCap(
                label = "Caps",
                palette = palette,
                keyStyle = settings.keyStyle,
                cornerRadiusDp = settings.keyCornerRadiusDp,
                isModifier = true,
                ledActive = modifiers.caps,
                accessibilityLabel = "Caps Lock",
                tag = "key_caps",
                onClick = onToggleCaps,
                modifier = Modifier
                    .weight(0.95f)
                    .height(keyHeight),
                customContent = { tint ->
                    Icon(
                        imageVector = Icons.Filled.KeyboardCapslock,
                        contentDescription = "Caps Lock",
                        tint = tint,
                        modifier = Modifier.size(16.dp)
                    )
                }
            )
            KeyCap(
                label = layout.code,
                palette = palette,
                keyStyle = settings.keyStyle,
                cornerRadiusDp = settings.keyCornerRadiusDp,
                isModifier = true,
                accessibilityLabel = "Сменить язык",
                tag = "key_lang_globe",
                onClick = onCycleLanguage,
                modifier = Modifier
                    .weight(0.95f)
                    .height(keyHeight),
                customContent = { tint ->
                    Icon(
                        imageVector = Icons.Filled.Language,
                        contentDescription = "Сменить язык",
                        tint = tint,
                        modifier = Modifier.size(16.dp)
                    )
                }
            )
            KeyCap(
                label = "Tab",
                palette = palette,
                keyStyle = settings.keyStyle,
                cornerRadiusDp = settings.keyCornerRadiusDp,
                isModifier = true,
                accessibilityLabel = "Табуляция",
                tag = "key_tab",
                onClick = { onAction(KeyboardAction.TAB) },
                modifier = Modifier
                    .weight(0.85f)
                    .height(keyHeight),
                customContent = { tint ->
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardTab,
                        contentDescription = "Tab",
                        tint = tint,
                        modifier = Modifier.size(16.dp)
                    )
                }
            )
            KeyCap(
                label = "←",
                palette = palette,
                keyStyle = settings.keyStyle,
                cornerRadiusDp = settings.keyCornerRadiusDp,
                isModifier = true,
                autoRepeat = true,
                accessibilityLabel = "Курсор влево",
                tag = "key_left",
                onClick = { onAction(KeyboardAction.ARROW_LEFT) },
                modifier = Modifier
                    .weight(0.85f)
                    .height(keyHeight),
                customContent = { tint ->
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Влево",
                        tint = tint,
                        modifier = Modifier.size(15.dp)
                    )
                }
            )
            KeyCap(
                label = layout.code,
                palette = palette,
                keyStyle = settings.keyStyle,
                cornerRadiusDp = settings.keyCornerRadiusDp,
                fontSize = 11.sp,
                fontWeight = FontWeight.Normal,
                accessibilityLabel = "Пробел",
                tag = "key_space",
                onClick = { onAction(KeyboardAction.SPACE) },
                modifier = Modifier
                    .weight(2.8f)
                    .height(keyHeight),
                customContent = { tint ->
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(
                            imageVector = Icons.Filled.SpaceBar,
                            contentDescription = "Пробел",
                            tint = tint.copy(alpha = 0.65f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            )
            KeyCap(
                label = "→",
                palette = palette,
                keyStyle = settings.keyStyle,
                cornerRadiusDp = settings.keyCornerRadiusDp,
                isModifier = true,
                autoRepeat = true,
                accessibilityLabel = "Курсор вправо",
                tag = "key_right",
                onClick = { onAction(KeyboardAction.ARROW_RIGHT) },
                modifier = Modifier
                    .weight(0.85f)
                    .height(keyHeight),
                customContent = { tint ->
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Вправо",
                        tint = tint,
                        modifier = Modifier.size(15.dp)
                    )
                }
            )
            KeyCap(
                label = "?123",
                palette = palette,
                keyStyle = settings.keyStyle,
                cornerRadiusDp = settings.keyCornerRadiusDp,
                isModifier = true,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                accessibilityLabel = "Перейти к символам",
                tag = "key_to_symbols",
                onClick = onOpenSymbols,
                modifier = Modifier
                    .weight(1.05f)
                    .height(keyHeight)
            )
            KeyCap(
                label = "⌫",
                palette = palette,
                keyStyle = settings.keyStyle,
                cornerRadiusDp = settings.keyCornerRadiusDp,
                isModifier = true,
                autoRepeat = true,
                accessibilityLabel = "Удалить символ",
                tag = "key_backspace",
                onClick = { onAction(KeyboardAction.BACKSPACE) },
                modifier = Modifier
                    .weight(1.1f)
                    .height(keyHeight),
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
                accessibilityLabel = enterActionDescription(imeAction),
                tag = "key_enter",
                onClick = { onAction(KeyboardAction.ENTER) },
                modifier = Modifier
                    .weight(1.25f)
                    .height(keyHeight),
                customContent = { tint ->
                    val icon = when (imeAction) {
                        EditorInfo.IME_ACTION_SEARCH -> Icons.Filled.Search
                        EditorInfo.IME_ACTION_SEND -> Icons.AutoMirrored.Filled.Send
                        EditorInfo.IME_ACTION_DONE -> Icons.Filled.Check
                        EditorInfo.IME_ACTION_NEXT -> Icons.AutoMirrored.Filled.ArrowForward
                        else -> Icons.AutoMirrored.Filled.KeyboardReturn
                    }
                    Icon(
                        imageVector = icon,
                        contentDescription = enterActionDescription(imeAction),
                        tint = tint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            )
        }
    }
}

private fun resolveKeyChar(def: KeyDef, modifiers: ModifierState, isUpper: Boolean): String {
    return when {
        modifiers.altGr && def.altGr.isNotEmpty() -> def.altGr
        isUpper && def.shift.isNotEmpty() -> def.shift
        isUpper -> def.primary.uppercase()
        else -> def.primary
    }
}

fun enterActionDescription(imeAction: Int): String = when (imeAction) {
    EditorInfo.IME_ACTION_SEARCH -> "Поиск"
    EditorInfo.IME_ACTION_DONE -> "Готово"
    EditorInfo.IME_ACTION_NEXT -> "Далее"
    EditorInfo.IME_ACTION_SEND -> "Отправить"
    EditorInfo.IME_ACTION_GO -> "Перейти"
    else -> "Перенос строки"
}
