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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BuiltInLayouts
import com.example.data.BuiltInThemes
import com.example.data.KeyStyle
import com.example.data.KeyboardLayoutDef
import com.example.data.KeyboardSettings
import com.example.data.KeyboardThemePalette
import com.example.data.SoundProfile
import com.example.data.ThemeMode

@Composable
fun SettingsPanel(
    settings: KeyboardSettings,
    palette: KeyboardThemePalette,
    initialSection: Int = 0,
    learnedWordCount: Int = 0,
    onOpenDictionary: () -> Unit = {},
    onUpdateSettings: ((KeyboardSettings) -> KeyboardSettings) -> Unit,
    onPreviewSound: (SoundProfile, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var section by remember(initialSection) { mutableIntStateOf(initialSection.coerceIn(0, 3)) }
    var showThemeBuilder by remember { mutableStateOf(false) }
    var showLayoutBuilder by remember { mutableStateOf(false) }

    val titles = listOf("Оформление", "Звук и вибро", "Темы", "Языки (12+)")

    if (showThemeBuilder) {
        CustomThemeBuilderPanel(
            palette = palette,
            onSave = { created ->
                onUpdateSettings { s ->
                    s.copy(
                        customThemes = s.customThemes + created,
                        selectedLightThemeId = if (!created.isDark) created.id else s.selectedLightThemeId,
                        selectedDarkThemeId = if (created.isDark) created.id else s.selectedDarkThemeId,
                        themeMode = if (created.isDark) ThemeMode.DARK else ThemeMode.LIGHT
                    )
                }
                showThemeBuilder = false
            },
            onDismiss = { showThemeBuilder = false },
            modifier = modifier
        )
        return
    }

    if (showLayoutBuilder) {
        val existingCodes = remember(settings.customLayouts) {
            BuiltInLayouts.allWithCustom(settings.customLayouts).map { it.code }.toSet()
        }
        CustomLayoutBuilderPanel(
            palette = palette,
            existingCodes = existingCodes,
            onSave = { created ->
                onUpdateSettings { s ->
                    val filtered = s.customLayouts.filterNot { it.code == created.code } + created
                    val enabled = (s.enabledLanguages + created.code).distinct()
                    s.copy(
                        customLayouts = filtered,
                        enabledLanguages = enabled,
                        activeLanguageCode = created.code
                    )
                }
                showLayoutBuilder = false
            },
            onDismiss = { showLayoutBuilder = false },
            modifier = modifier
        )
        return
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // 4 compact settings sub-tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            titles.forEachIndexed { idx, title ->
                val active = section == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(28.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (active) palette.accent else palette.modifierBg)
                        .clickable { section = idx }
                        .testTag("settings_subtab_$idx"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        color = if (active) palette.accentText else palette.modifierText,
                        fontSize = 10.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            when (section) {
                0 -> AppearanceSection(settings, palette, onUpdateSettings)
                1 -> SoundVibrationSection(settings, palette, onUpdateSettings, onPreviewSound)
                2 -> ThemesSection(settings, palette, onUpdateSettings, onOpenBuilder = { showThemeBuilder = true })
                3 -> LanguagesSection(
                    settings = settings,
                    palette = palette,
                    learnedWordCount = learnedWordCount,
                    onUpdateSettings = onUpdateSettings,
                    onOpenBuilder = { showLayoutBuilder = true },
                    onOpenDictionary = onOpenDictionary
                )
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun AppearanceSection(
    settings: KeyboardSettings,
    palette: KeyboardThemePalette,
    onUpdateSettings: ((KeyboardSettings) -> KeyboardSettings) -> Unit
) {
    SectionLabel("Стиль клавиш", palette)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        KeyStyle.entries.forEach { style ->
            val active = settings.keyStyle == style
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(30.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (active) palette.accent else palette.keyBg)
                    .border(0.7.dp, if (active) palette.accent else palette.borderColor, RoundedCornerShape(6.dp))
                    .clickable { onUpdateSettings { it.copy(keyStyle = style) } },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = style.title,
                    color = if (active) palette.accentText else palette.keyText,
                    fontSize = 11.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }
    }

    CompactSliderRow(
        label = "Скругление клавиш: ${settings.keyCornerRadiusDp.toInt()} dp",
        value = settings.keyCornerRadiusDp,
        range = 0f..14f,
        palette = palette,
        onValueChange = { v -> onUpdateSettings { it.copy(keyCornerRadiusDp = v) } }
    )
    CompactSliderRow(
        label = "Зазор между клавишами: ${settings.keyGapDp.toInt()} dp",
        value = settings.keyGapDp,
        range = 1f..6f,
        palette = palette,
        onValueChange = { v -> onUpdateSettings { it.copy(keyGapDp = v) } }
    )

    CompactToggleRow(
        label = "Подсказки Shift / AltGr на клавишах",
        checked = settings.showHints,
        palette = palette,
        onCheckedChange = { c -> onUpdateSettings { it.copy(showHints = c) } }
    )
    CompactToggleRow(
        label = "Всплывающий символ при нажатии",
        checked = settings.showKeyPopup,
        palette = palette,
        onCheckedChange = { c -> onUpdateSettings { it.copy(showKeyPopup = c) } }
    )
    CompactToggleRow(
        label = "Строка отображения ввода и подсказок",
        checked = settings.showInputBar,
        palette = palette,
        onCheckedChange = { c -> onUpdateSettings { it.copy(showInputBar = c) } }
    )
}

@Composable
private fun SoundVibrationSection(
    settings: KeyboardSettings,
    palette: KeyboardThemePalette,
    onUpdateSettings: ((KeyboardSettings) -> KeyboardSettings) -> Unit,
    onPreviewSound: (SoundProfile, Float) -> Unit
) {
    SectionLabel("Профиль звука (синтез AudioTrack)", palette)
    SoundProfile.entries.forEach { profile ->
        val active = settings.soundProfile == profile
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (active) palette.accent.copy(alpha = 0.2f) else palette.keyBg)
                .border(0.6.dp, if (active) palette.accent else palette.borderColor.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                .clickable {
                    onUpdateSettings { it.copy(soundProfile = profile) }
                    onPreviewSound(profile, settings.soundVolume)
                }
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = profile.title,
                color = palette.keyText,
                fontSize = 11.5.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
            )
            if (profile != SoundProfile.SILENT) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Прослушать",
                    tint = palette.accent,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }

    CompactSliderRow(
        label = "Громкость: ${(settings.soundVolume * 100).toInt()}%",
        value = settings.soundVolume,
        range = 0f..1f,
        palette = palette,
        onValueChange = { v -> onUpdateSettings { it.copy(soundVolume = v) } }
    )
    CompactToggleRow(
        label = "Тактильная вибрация",
        checked = settings.vibrationEnabled,
        palette = palette,
        onCheckedChange = { c -> onUpdateSettings { it.copy(vibrationEnabled = c) } }
    )
    if (settings.vibrationEnabled) {
        CompactSliderRow(
            label = "Длительность вибро: ${settings.vibrationDurationMs} мс",
            value = settings.vibrationDurationMs.toFloat(),
            range = 5f..40f,
            palette = palette,
            onValueChange = { v -> onUpdateSettings { it.copy(vibrationDurationMs = v.toInt().coerceIn(5, 40)) } }
        )
    }
}

@Composable
private fun ThemesSection(
    settings: KeyboardSettings,
    palette: KeyboardThemePalette,
    onUpdateSettings: ((KeyboardSettings) -> KeyboardSettings) -> Unit,
    onOpenBuilder: () -> Unit
) {
    SectionLabel("Режим темы", palette)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        ThemeMode.entries.forEach { mode ->
            val active = settings.themeMode == mode
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(28.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (active) palette.accent else palette.keyBg)
                    .border(0.6.dp, if (active) palette.accent else palette.borderColor, RoundedCornerShape(6.dp))
                    .clickable { onUpdateSettings { it.copy(themeMode = mode) } },
                contentAlignment = Alignment.Center
            ) {
                Text(mode.title, color = if (active) palette.accentText else palette.keyText, fontSize = 10.5.sp)
            }
        }
    }

    SectionLabel("Светлые темы", palette)
    (BuiltInThemes.lightThemes + settings.customThemes.filter { !it.isDark }).forEach { theme ->
        ThemeRow(
            theme = theme,
            selected = settings.selectedLightThemeId == theme.id,
            palette = palette,
            onSelect = { onUpdateSettings { it.copy(selectedLightThemeId = theme.id, themeMode = ThemeMode.LIGHT) } },
            onDelete = if (theme.isCustom) {
                {
                    onUpdateSettings { s ->
                        s.copy(
                            customThemes = s.customThemes.filterNot { it.id == theme.id },
                            selectedLightThemeId = if (s.selectedLightThemeId == theme.id) "light_classic" else s.selectedLightThemeId
                        )
                    }
                }
            } else null
        )
    }

    SectionLabel("Тёмные темы", palette)
    (BuiltInThemes.darkThemes + settings.customThemes.filter { it.isDark }).forEach { theme ->
        ThemeRow(
            theme = theme,
            selected = settings.selectedDarkThemeId == theme.id,
            palette = palette,
            onSelect = { onUpdateSettings { it.copy(selectedDarkThemeId = theme.id, themeMode = ThemeMode.DARK) } },
            onDelete = if (theme.isCustom) {
                {
                    onUpdateSettings { s ->
                        s.copy(
                            customThemes = s.customThemes.filterNot { it.id == theme.id },
                            selectedDarkThemeId = if (s.selectedDarkThemeId == theme.id) "dark_classic" else s.selectedDarkThemeId
                        )
                    }
                }
            } else null
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(32.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(palette.accent)
            .clickable(onClick = onOpenBuilder),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Add, contentDescription = null, tint = palette.accentText, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text("Создать свою тему", color = palette.accentText, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ThemeRow(
    theme: KeyboardThemePalette,
    selected: Boolean,
    palette: KeyboardThemePalette,
    onSelect: () -> Unit,
    onDelete: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(32.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(palette.keyBg)
            .border(if (selected) 1.4.dp else 0.5.dp, if (selected) palette.accent else palette.borderColor.copy(alpha = 0.5f), RoundedCornerShape(7.dp))
            .clickable(onClick = onSelect)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            listOf(theme.chassisColor, theme.keyBg, theme.accent).forEach { swatch ->
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(swatch)
                        .border(0.5.dp, palette.borderColor.copy(alpha = 0.6f), CircleShape)
                )
            }
        }
        Text(
            text = theme.name,
            color = palette.keyText,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Icon(Icons.Filled.CheckCircle, contentDescription = "Выбрана", tint = palette.accent, modifier = Modifier.size(15.dp))
        }
        if (onDelete != null) {
            Icon(
                Icons.Filled.DeleteOutline,
                contentDescription = "Удалить тему",
                tint = palette.hintText,
                modifier = Modifier.size(16.dp).clickable(onClick = onDelete)
            )
        }
    }
}

@Composable
private fun LanguagesSection(
    settings: KeyboardSettings,
    palette: KeyboardThemePalette,
    learnedWordCount: Int,
    onUpdateSettings: ((KeyboardSettings) -> KeyboardSettings) -> Unit,
    onOpenBuilder: () -> Unit,
    onOpenDictionary: () -> Unit
) {
    val allLayouts = remember(settings.customLayouts) {
        BuiltInLayouts.allWithCustom(settings.customLayouts)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .height(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(palette.accent)
                .clickable(onClick = onOpenBuilder),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, tint = palette.accentText, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Раскладка", color = palette.accentText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .height(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(palette.modifierBg)
                .border(0.6.dp, palette.borderColor.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                .clickable(onClick = onOpenDictionary)
                .testTag("settings_open_dict_btn"),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.MenuBook, contentDescription = null, tint = palette.accent, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                text = if (learnedWordCount > 0) "Словарь ($learnedWordCount)" else "Словарь",
                color = palette.keyText,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }

    allLayouts.forEach { layout ->
        val enabled = settings.enabledLanguages.contains(layout.code)
        val isActive = settings.activeLanguageCode == layout.code
        LanguageRow(
            layout = layout,
            enabled = enabled,
            isActive = isActive,
            palette = palette,
            onToggleEnabled = {
                onUpdateSettings { s ->
                    val next = if (enabled) {
                        if (s.enabledLanguages.size > 1) s.enabledLanguages - layout.code else s.enabledLanguages
                    } else {
                        (s.enabledLanguages + layout.code).distinct()
                    }
                    val nextActive = if (next.contains(s.activeLanguageCode)) s.activeLanguageCode else next.first()
                    s.copy(enabledLanguages = next, activeLanguageCode = nextActive)
                }
            },
            onSelectActive = {
                onUpdateSettings { s ->
                    s.copy(
                        enabledLanguages = (s.enabledLanguages + layout.code).distinct(),
                        activeLanguageCode = layout.code
                    )
                }
            },
            onDelete = if (layout.isCustom) {
                {
                    onUpdateSettings { s ->
                        val nextCustom = s.customLayouts.filterNot { it.code == layout.code }
                        val nextEnabled = (s.enabledLanguages - layout.code).ifEmpty { listOf("RU") }
                        val nextActive = if (nextEnabled.contains(s.activeLanguageCode)) s.activeLanguageCode else nextEnabled.first()
                        s.copy(customLayouts = nextCustom, enabledLanguages = nextEnabled, activeLanguageCode = nextActive)
                    }
                }
            } else null
        )
    }
}

@Composable
private fun LanguageRow(
    layout: KeyboardLayoutDef,
    enabled: Boolean,
    isActive: Boolean,
    palette: KeyboardThemePalette,
    onToggleEnabled: () -> Unit,
    onSelectActive: () -> Unit,
    onDelete: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(if (isActive) palette.accent.copy(alpha = 0.16f) else palette.keyBg)
            .border(if (isActive) 1.dp else 0.5.dp, if (isActive) palette.accent else palette.borderColor.copy(alpha = 0.5f), RoundedCornerShape(7.dp))
            .clickable(onClick = onSelectActive)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = enabled,
            onCheckedChange = { onToggleEnabled() },
            modifier = Modifier.size(30.dp)
        )
        Text(
            text = "${layout.code} · ${layout.name} (${layout.nativeName})",
            color = palette.keyText,
            fontSize = 11.sp,
            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (layout.isRtl) {
            Text("RTL", color = palette.accent, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 6.dp))
        }
        if (onDelete != null) {
            Icon(
                Icons.Filled.DeleteOutline,
                contentDescription = "Удалить раскладку",
                tint = palette.hintText,
                modifier = Modifier.size(16.dp).clickable(onClick = onDelete).padding(end = 2.dp)
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String, palette: KeyboardThemePalette) {
    Text(text = text, color = palette.hintText, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun CompactSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    palette: KeyboardThemePalette,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, color = palette.keyText, fontSize = 11.sp)
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier.fillMaxWidth().height(26.dp)
        )
    }
}

@Composable
private fun CompactToggleRow(
    label: String,
    checked: Boolean,
    palette: KeyboardThemePalette,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(30.dp)
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = palette.keyText, fontSize = 11.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
