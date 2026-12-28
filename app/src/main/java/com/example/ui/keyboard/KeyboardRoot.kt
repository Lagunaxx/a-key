package com.example.ui.keyboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.KeyboardHide
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.Tune
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import com.example.data.BuiltInLayouts
import com.example.data.BuiltInThemes
import com.example.data.DEFAULT_CUSTOM_SYMBOL_ROW_1
import com.example.data.DEFAULT_CUSTOM_SYMBOL_ROW_2
import com.example.data.InputContextSnapshot
import com.example.data.KeyboardSettings
import com.example.data.KeyboardTab
import com.example.data.KeyboardThemePalette
import com.example.data.ModifierState
import com.example.data.PredictionUiState
import com.example.data.ThemeMode
import com.example.data.local.ClipboardEntity
import com.example.data.local.LearnedWordEntity
import com.example.data.local.WordBigramEntity
import com.example.feedback.FeedbackEngine
import com.example.ime.KeyboardAction
import com.example.ime.KeyboardInputBridge

// Fixed compact height so switching between ALL 6 modes never causes layout jumps
val KEYBOARD_BODY_FIXED_HEIGHT = 208.dp

@Composable
fun KeyboardRoot(
    settings: KeyboardSettings,
    modifiers: ModifierState,
    clipboardItems: List<ClipboardEntity>,
    bridge: KeyboardInputBridge,
    feedbackEngine: FeedbackEngine,
    onUpdateModifiers: (ModifierState) -> Unit,
    onUpdateSettings: ((KeyboardSettings) -> KeyboardSettings) -> Unit,
    onAddClip: (String) -> Unit,
    onTogglePinClip: (ClipboardEntity) -> Unit,
    onDeleteClip: (Long) -> Unit,
    onClearUnpinnedClips: () -> Unit,
    onShowToast: (String) -> Unit,
    showUnicodeDialog: Boolean,
    unicodeTargetSlot: Pair<Int, Int>?,
    onOpenUnicodeDialog: (Pair<Int, Int>?) -> Unit,
    onCloseUnicodeDialog: () -> Unit,
    modifier: Modifier = Modifier,
    inputContext: InputContextSnapshot = InputContextSnapshot(),
    predictionState: PredictionUiState = PredictionUiState(),
    onClearLearnedData: () -> Unit = {},
    dictionaryWords: List<LearnedWordEntity> = emptyList(),
    dictionaryBigrams: List<WordBigramEntity> = emptyList(),
    onSaveDictWord: (word: String, langCode: String, frequency: Int, origNorm: String?, origLang: String?) -> Unit = { _, _, _, _, _ -> },
    onDeleteDictWord: (normalized: String, langCode: String) -> Unit = { _, _ -> },
    onSaveDictBigram: (prev: String, next: String, langCode: String, frequency: Int, orig: WordBigramEntity?) -> Unit = { _, _, _, _, _ -> },
    onDeleteDictBigram: (prev: String, next: String, langCode: String) -> Unit = { _, _, _ -> },
    onClearDictByLang: (langCode: String) -> Unit = {}
) {
    val isSysDark = isSystemInDarkTheme()
    val palette = remember(settings, isSysDark) {
        BuiltInThemes.resolve(settings, isSysDark)
    }
    val activeLayout = remember(settings.activeLanguageCode, settings.customLayouts) {
        BuiltInLayouts.findByCode(settings.activeLanguageCode, settings.customLayouts)
    }
    val enabledLayouts = remember(settings.enabledLanguages, settings.customLayouts) {
        val all = BuiltInLayouts.allWithCustom(settings.customLayouts)
        val filtered = all.filter { settings.enabledLanguages.contains(it.code) }
        filtered.ifEmpty { listOf(all.first()) }
    }

    var langMenuOpen by remember { mutableStateOf(false) }
    var inputBarSettingsOpen by remember { mutableStateOf(false) }
    var dictionaryEditorOpen by remember { mutableStateOf(false) }
    var previewKey by remember { mutableStateOf<String?>(null) }
    var settingsSubTab by remember { mutableIntStateOf(0) }
    var rootCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var rootSizePx by remember { mutableStateOf(IntSize.Zero) }
    var activeAltPopup by remember { mutableStateOf<AltCharsPopupState?>(null) }
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    val showInputBarNow = settings.showInputBar && settings.activeTab != KeyboardTab.SETTINGS

    LaunchedEffect(settings.activeTab, settings.activeLanguageCode, showInputBarNow) {
        activeAltPopup = null
    }

    fun feedback(isSpecial: Boolean = false) {
        feedbackEngine.performKeyFeedback(
            soundProfile = settings.soundProfile,
            volume = settings.soundVolume,
            vibrationEnabled = settings.vibrationEnabled,
            vibrationMs = settings.vibrationDurationMs,
            isSpecialKey = isSpecial
        )
    }

    fun cycleLanguage() {
        if (enabledLayouts.isEmpty()) return
        val idx = enabledLayouts.indexOfFirst { it.code == activeLayout.code }.coerceAtLeast(0)
        val next = enabledLayouts[(idx + 1) % enabledLayouts.size]
        onUpdateSettings { it.copy(activeLanguageCode = next.code) }
        feedback(isSpecial = true)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.chassisColor)
            .onGloballyPositioned { coords ->
                rootCoords = coords
                rootSizePx = coords.size
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // INPUT & PREDICTION BAR ABOVE TOP MODE BAR (auto-hidden on Settings tab & by toggle)
            AnimatedVisibility(visible = showInputBarNow) {
                InputPredictionBar(
                    inputContext = inputContext,
                    predictionState = predictionState,
                    settings = settings,
                    palette = palette,
                    onOpenSettings = {
                        inputBarSettingsOpen = !inputBarSettingsOpen
                        feedback(isSpecial = true)
                    },
                    onSelectSuggestion = { suggestion ->
                        bridge.commitSuggestion(suggestion)
                        feedback(isSpecial = false)
                    }
                )
            }

            // SINGLE-ROW TOP MODE BAR (never wraps or clips)
            TopModeBar(
                activeTab = settings.activeTab,
                activeLangCode = activeLayout.code,
                enabledLayouts = enabledLayouts,
                langMenuOpen = langMenuOpen,
                onLangMenuChange = { langMenuOpen = it },
                themeMode = settings.themeMode,
                clipboardCount = clipboardItems.size,
                palette = palette,
                onSelectTab = { tab ->
                    inputBarSettingsOpen = false
                    onUpdateSettings { it.copy(activeTab = tab) }
                    feedback(isSpecial = true)
                },
                onSelectLanguage = { code ->
                    onUpdateSettings { it.copy(activeLanguageCode = code) }
                    langMenuOpen = false
                    feedback(isSpecial = true)
                },
                onOpenManageLanguages = {
                    langMenuOpen = false
                    inputBarSettingsOpen = false
                    settingsSubTab = 3
                    onUpdateSettings { it.copy(activeTab = KeyboardTab.SETTINGS) }
                },
                onCycleThemeMode = {
                    val next = when (settings.themeMode) {
                        ThemeMode.SYSTEM -> ThemeMode.LIGHT
                        ThemeMode.LIGHT -> ThemeMode.DARK
                        ThemeMode.DARK -> ThemeMode.SYSTEM
                    }
                    onUpdateSettings { it.copy(themeMode = next) }
                    onShowToast("Тема: ${next.title}")
                    feedback(isSpecial = true)
                },
                onHideKeyboard = {
                    langMenuOpen = false
                    inputBarSettingsOpen = false
                    dictionaryEditorOpen = false
                    activeAltPopup = null
                    bridge.hideKeyboard()
                    feedback(isSpecial = true)
                }
            )

            // STRICTLY FIXED-HEIGHT BODY FOR ALL 6 MODES
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(KEYBOARD_BODY_FIXED_HEIGHT)
            ) {
                when (settings.activeTab) {
                    KeyboardTab.LETTERS -> LettersPanel(
                        layout = activeLayout,
                        settings = settings,
                        modifiers = modifiers,
                        palette = palette,
                        imeAction = bridge.imeAction,
                        onCharKey = { ch ->
                            bridge.commitChar(ch)
                            feedback()
                        },
                        onAction = { action ->
                            bridge.performAction(action)
                            feedback(isSpecial = true)
                        },
                        onToggleShift = {
                            onUpdateModifiers(modifiers.copy(shift = !modifiers.shift, shiftLocked = false))
                            feedback(isSpecial = true)
                        },
                        onToggleShiftLock = {
                            onUpdateModifiers(modifiers.copy(shiftLocked = !modifiers.shiftLocked, shift = false))
                            feedback(isSpecial = true)
                        },
                        onToggleCaps = {
                            onUpdateModifiers(modifiers.copy(caps = !modifiers.caps))
                            feedback(isSpecial = true)
                        },
                        onCycleLanguage = { cycleLanguage() },
                        onOpenSymbols = {
                            onUpdateSettings { it.copy(activeTab = KeyboardTab.SYMBOLS) }
                            feedback(isSpecial = true)
                        },
                        onPreviewKey = { previewKey = it },
                        onAltPopupStart = { items, keyCoords, localPos ->
                            val rc = rootCoords
                            if (rc != null && rc.isAttached && keyCoords != null && keyCoords.isAttached) {
                                val keyTopLeft = rc.localPositionOf(keyCoords, androidx.compose.ui.geometry.Offset.Zero)
                                val rect = Rect(keyTopLeft, keyCoords.size.toSize())
                                val built = buildAltCharsPopupState(rect, rootSizePx, density, items)
                                if (built != null) {
                                    activeAltPopup = updateAltCharsSelection(built, keyTopLeft + localPos, density)
                                    if (settings.vibrationEnabled) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                    true
                                } else false
                            } else false
                        },
                        onAltPopupMove = { keyCoords, localPos ->
                            val current = activeAltPopup ?: return@LettersPanel
                            val rc = rootCoords
                            if (rc != null && rc.isAttached && keyCoords != null && keyCoords.isAttached) {
                                val keyTopLeft = rc.localPositionOf(keyCoords, androidx.compose.ui.geometry.Offset.Zero)
                                val updated = updateAltCharsSelection(current, keyTopLeft + localPos, density)
                                if (updated.selectedIndex != current.selectedIndex && !updated.isCanceled && settings.vibrationEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                activeAltPopup = updated
                            }
                        },
                        onAltPopupCommit = { keyCoords, localPos ->
                            val current = activeAltPopup
                            activeAltPopup = null
                            if (current != null) {
                                val rc = rootCoords
                                val finalState = if (rc != null && rc.isAttached && keyCoords != null && keyCoords.isAttached) {
                                    val keyTopLeft = rc.localPositionOf(keyCoords, androidx.compose.ui.geometry.Offset.Zero)
                                    updateAltCharsSelection(current, keyTopLeft + localPos, density)
                                } else {
                                    current
                                }
                                finalState.selectedChar?.let { chosen ->
                                    bridge.commitChar(chosen)
                                    feedback()
                                }
                            }
                        },
                        onAltPopupCancel = {
                            activeAltPopup = null
                        }
                    )

                    KeyboardTab.FN -> FnPanel(
                        settings = settings,
                        modifiers = modifiers,
                        palette = palette,
                        onUpdateModifiers = {
                            onUpdateModifiers(it)
                            feedback(isSpecial = true)
                        },
                        onAction = { action ->
                            bridge.performAction(action)
                            feedback(isSpecial = true)
                        },
                        onFunctionKey = { num ->
                            bridge.sendFunctionKey(num)
                            feedback(isSpecial = true)
                        },
                        onBackToLetters = {
                            onUpdateSettings { it.copy(activeTab = KeyboardTab.LETTERS) }
                            feedback(isSpecial = true)
                        }
                    )

                    KeyboardTab.SYMBOLS -> SymbolsPanel(
                        settings = settings,
                        palette = palette,
                        onInsertSymbol = { sym ->
                            bridge.commitChar(sym)
                            feedback()
                        },
                        onAction = { action ->
                            bridge.performAction(action)
                            feedback(isSpecial = true)
                        },
                        onUpdateCustomSlot = { row, idx, value ->
                            onUpdateSettings { s ->
                                if (row == 0) {
                                    val list = s.customSymbolRow1.ifEmpty { DEFAULT_CUSTOM_SYMBOL_ROW_1 }.toMutableList()
                                    if (idx in list.indices) list[idx] = value
                                    s.copy(customSymbolRow1 = list)
                                } else {
                                    val list = s.customSymbolRow2.ifEmpty { DEFAULT_CUSTOM_SYMBOL_ROW_2 }.toMutableList()
                                    if (idx in list.indices) list[idx] = value
                                    s.copy(customSymbolRow2 = list)
                                }
                            }
                        },
                        onApplyCustomPreset = { title, row1, row2 ->
                            onUpdateSettings {
                                it.copy(
                                    customSymbolRow1 = row1,
                                    customSymbolRow2 = row2
                                )
                            }
                            onShowToast("Набор: $title")
                            feedback(isSpecial = true)
                        },
                        onResetCustomRows = {
                            onUpdateSettings {
                                it.copy(
                                    customSymbolRow1 = DEFAULT_CUSTOM_SYMBOL_ROW_1,
                                    customSymbolRow2 = DEFAULT_CUSTOM_SYMBOL_ROW_2
                                )
                            }
                            onShowToast("Настраиваемые ряды сброшены")
                        },
                        onOpenUnicodeCatalog = onOpenUnicodeDialog
                    )

                    KeyboardTab.EMOJI -> EmojiPanel(
                        settings = settings,
                        palette = palette,
                        onSelectEmoji = { emoji ->
                            bridge.commitEmoji(emoji)
                            feedback()
                        },
                        onAction = { action ->
                            bridge.performAction(action)
                            feedback(isSpecial = true)
                        }
                    )

                    KeyboardTab.CLIPBOARD -> ClipboardPanel(
                        items = clipboardItems,
                        palette = palette,
                        onInsertClip = { text ->
                            bridge.commitChar(text)
                            feedback()
                        },
                        onCopyClip = { text ->
                            bridge.copyToSystemClipboard(text)
                            onShowToast("Скопировано")
                        },
                        onTogglePin = onTogglePinClip,
                        onDeleteClip = onDeleteClip,
                        onAddManualClip = onAddClip,
                        onClearUnpinned = {
                            onClearUnpinnedClips()
                            onShowToast("Незакреплённые записи удалены")
                        }
                    )

                    KeyboardTab.SETTINGS -> SettingsPanel(
                        settings = settings,
                        palette = palette,
                        initialSection = settingsSubTab,
                        learnedWordCount = predictionState.learnedWordCount,
                        onOpenDictionary = {
                            inputBarSettingsOpen = false
                            dictionaryEditorOpen = true
                            feedback(isSpecial = true)
                        },
                        onUpdateSettings = onUpdateSettings,
                        onPreviewSound = { profile, vol ->
                            feedbackEngine.previewSound(profile, vol)
                        }
                    )
                }
            }
        }

        // Optional pressed-key floating preview bubble
        AnimatedVisibility(
            visible = settings.showKeyPopup && previewKey != null && activeAltPopup == null && settings.activeTab == KeyboardTab.LETTERS,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 2.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = palette.accent,
                shadowElevation = 6.dp
            ) {
                Text(
                    text = previewKey.orEmpty(),
                    color = palette.accentText,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                )
            }
        }

        // In-layout long-press alternate character popup (never uses PopupWindow/Dialog)
        activeAltPopup?.let { popupState ->
            AltCharsPopupOverlay(
                state = popupState,
                palette = palette
            )
        }
        // Inline language switcher overlay (avoids PopupWindow BadTokenException inside InputMethodService)
        if (langMenuOpen) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(palette.shadowColor.copy(alpha = 0.25f))
                    .clickable { langMenuOpen = false }
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.keyBg,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = if (showInputBarNow) 76.dp else 42.dp, end = 6.dp)
                        .width(195.dp)
                        .border(0.8.dp, palette.borderColor, RoundedCornerShape(10.dp))
                        .clickable(enabled = false) {}
                ) {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 4.dp)
                    ) {
                        enabledLayouts.forEach { layout ->
                            val isActive = layout.code == activeLayout.code
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (isActive) palette.accent.copy(alpha = 0.16f) else palette.keyBg)
                                    .clickable {
                                        onUpdateSettings { it.copy(activeLanguageCode = layout.code) }
                                        langMenuOpen = false
                                        feedback(isSpecial = true)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${layout.code} · ${layout.name}",
                                    color = if (isActive) palette.accent else palette.keyText,
                                    fontSize = 12.sp,
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                        HorizontalDivider(color = palette.borderColor.copy(alpha = 0.5f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    langMenuOpen = false
                                    inputBarSettingsOpen = false
                                    settingsSubTab = 3
                                    onUpdateSettings { it.copy(activeTab = KeyboardTab.SETTINGS) }
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Управление языками…",
                                color = palette.accent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Inline input/prediction bar settings overlay (safe inside InputMethodService)
        if (inputBarSettingsOpen) {
            Box(modifier = Modifier.matchParentSize()) {
                InputBarSettingsOverlay(
                    settings = settings,
                    predictionState = predictionState,
                    palette = palette,
                    onUpdateSettings = onUpdateSettings,
                    onClearLearnedData = onClearLearnedData,
                    onOpenDictionary = {
                        inputBarSettingsOpen = false
                        dictionaryEditorOpen = true
                        feedback(isSpecial = true)
                    },
                    onShowToast = onShowToast,
                    onDismiss = { inputBarSettingsOpen = false }
                )
            }
        }

        // Inline dictionary editor overlay (safe inside InputMethodService)
        if (dictionaryEditorOpen) {
            Box(modifier = Modifier.matchParentSize()) {
                DictionaryEditorOverlay(
                    words = dictionaryWords,
                    bigrams = dictionaryBigrams,
                    enabledLanguages = enabledLayouts.map { it.code },
                    defaultLangCode = activeLayout.code,
                    palette = palette,
                    onSaveWord = onSaveDictWord,
                    onDeleteWord = onDeleteDictWord,
                    onSaveBigram = onSaveDictBigram,
                    onDeleteBigram = onDeleteDictBigram,
                    onClearAll = onClearLearnedData,
                    onClearByLang = onClearDictByLang,
                    onShowToast = onShowToast,
                    onDismiss = { dictionaryEditorOpen = false },
                    compact = true
                )
            }
        }

        // Inline Unicode catalog overlay (avoids Dialog BadTokenException inside InputMethodService)
        if (showUnicodeDialog) {
            Box(modifier = Modifier.matchParentSize()) {
                UnicodeCatalogOverlay(
                    palette = palette,
                    targetSlot = unicodeTargetSlot,
                    onInsert = { glyph -> bridge.commitChar(glyph) },
                    onCopy = { glyph ->
                        bridge.copyToSystemClipboard(glyph)
                        onShowToast("Скопировано: $glyph")
                    },
                    onAssignToSlot = { row, idx, glyph ->
                        onUpdateSettings { s ->
                            if (row == 0) {
                                val list = s.customSymbolRow1.ifEmpty { DEFAULT_CUSTOM_SYMBOL_ROW_1 }.toMutableList()
                                if (idx in list.indices) list[idx] = glyph
                                s.copy(customSymbolRow1 = list)
                            } else {
                                val list = s.customSymbolRow2.ifEmpty { DEFAULT_CUSTOM_SYMBOL_ROW_2 }.toMutableList()
                                if (idx in list.indices) list[idx] = glyph
                                s.copy(customSymbolRow2 = list)
                            }
                        }
                        onShowToast("Назначено в слот ${row + 1}.${idx + 1}: $glyph")
                    },
                    onDismiss = onCloseUnicodeDialog
                )
            }
        }
    }
}

@Composable
private fun TopModeBar(
    activeTab: KeyboardTab,
    activeLangCode: String,
    enabledLayouts: List<com.example.data.KeyboardLayoutDef>,
    langMenuOpen: Boolean,
    onLangMenuChange: (Boolean) -> Unit,
    themeMode: ThemeMode,
    clipboardCount: Int,
    palette: KeyboardThemePalette,
    onSelectTab: (KeyboardTab) -> Unit,
    onSelectLanguage: (String) -> Unit,
    onOpenManageLanguages: () -> Unit,
    onCycleThemeMode: () -> Unit,
    onHideKeyboard: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(36.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(palette.surfaceColor)
            .padding(horizontal = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        TopTabButton(Icons.Filled.Keyboard, "Буквы", activeTab == KeyboardTab.LETTERS, palette, "tab_letters", null, { onSelectTab(KeyboardTab.LETTERS) }, Modifier.weight(1f))
        TopTabButton(Icons.Filled.Tune, "F1–F12", activeTab == KeyboardTab.FN, palette, "tab_fn", null, { onSelectTab(KeyboardTab.FN) }, Modifier.weight(1f))
        TopTabButton(Icons.Filled.Tag, "Символы", activeTab == KeyboardTab.SYMBOLS, palette, "tab_symbols", null, { onSelectTab(KeyboardTab.SYMBOLS) }, Modifier.weight(1f))
        TopTabButton(Icons.Filled.EmojiEmotions, "Смайлы", activeTab == KeyboardTab.EMOJI, palette, "tab_emoji", null, { onSelectTab(KeyboardTab.EMOJI) }, Modifier.weight(1f))
        TopTabButton(Icons.Filled.ContentPaste, "Буфер", activeTab == KeyboardTab.CLIPBOARD, palette, "tab_clipboard", clipboardCount.takeIf { it > 0 }, { onSelectTab(KeyboardTab.CLIPBOARD) }, Modifier.weight(1f))
        TopTabButton(Icons.Filled.Settings, "Настройки", activeTab == KeyboardTab.SETTINGS, palette, "tab_settings", null, { onSelectTab(KeyboardTab.SETTINGS) }, Modifier.weight(1f))

        Box(
            modifier = Modifier
                .width(1.dp)
                .height(20.dp)
                .background(palette.borderColor.copy(alpha = 0.6f))
        )

        // Language switcher button (menu rendered inline inside KeyboardRoot)
        Row(
            modifier = Modifier
                .height(30.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(palette.modifierBg)
                .clickable { onLangMenuChange(!langMenuOpen) }
                .semantics { contentDescription = "Язык ввода: $activeLangCode" }
                .padding(horizontal = 5.dp)
                .testTag("topbar_lang_btn"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(Icons.Filled.Language, contentDescription = null, tint = palette.modifierText, modifier = Modifier.size(12.dp))
            Text(activeLangCode, color = palette.modifierText, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
        }

        // Theme cycle button (System / Light / Dark)
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(palette.modifierBg)
                .clickable(onClick = onCycleThemeMode)
                .semantics { contentDescription = "Переключить тему: ${themeMode.title}" }
                .testTag("topbar_theme_btn"),
            contentAlignment = Alignment.Center
        ) {
            val icon = when (themeMode) {
                ThemeMode.SYSTEM -> Icons.Filled.BrightnessAuto
                ThemeMode.LIGHT -> Icons.Filled.LightMode
                ThemeMode.DARK -> Icons.Filled.DarkMode
            }
            Icon(icon, contentDescription = themeMode.title, tint = palette.modifierText, modifier = Modifier.size(15.dp))
        }

        // Hide / collapse keyboard button
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(palette.modifierBg)
                .clickable(onClick = onHideKeyboard)
                .semantics { contentDescription = "Скрыть клавиатуру" }
                .testTag("topbar_hide_kb_btn"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.KeyboardHide,
                contentDescription = "Скрыть клавиатуру",
                tint = palette.modifierText,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
private fun TopTabButton(
    icon: ImageVector,
    description: String,
    active: Boolean,
    palette: KeyboardThemePalette,
    tag: String,
    badgeCount: Int?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(30.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (active) palette.accent else palette.surfaceColor)
            .clickable(onClick = onClick)
            .semantics { contentDescription = description }
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (active) palette.accentText else palette.modifierText,
            modifier = Modifier.size(17.dp)
        )
        if (badgeCount != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 1.dp, end = 2.dp)
                    .clip(CircleShape)
                    .background(if (active) palette.accentText else palette.accent)
                    .padding(horizontal = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (badgeCount > 99) "99" else badgeCount.toString(),
                    color = if (active) palette.accent else palette.accentText,
                    fontSize = 8.sp,
                    lineHeight = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
