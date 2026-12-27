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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BuiltInThemes
import com.example.data.KeyDef
import com.example.data.KeyboardLayoutDef
import com.example.data.KeyboardThemePalette
import java.util.UUID

private val presetSwatches = listOf(
    Color(0xFF141824), Color(0xFF262D42), Color(0xFF1E2436), Color(0xFFEAF0FC),
    Color(0xFF3949AB), Color(0xFF0284C7), Color(0xFF0F766E), Color(0xFF16A34A),
    Color(0xFFD97706), Color(0xFFDC2626), Color(0xFF9333EA), Color(0xFFEC4899),
    Color(0xFFF4F6FB), Color(0xFFFFFFFF), Color(0xFFD8DFEC), Color(0xFF172033)
)

private data class LayoutPreset(
    val title: String,
    val code: String,
    val name: String,
    val isRtl: Boolean = false,
    val row1: String,
    val row2: String,
    val row3: String,
    val row4: String
)

private val layoutPresets = listOf(
    LayoutPreset(
        title = "Белорус.",
        code = "BE",
        name = "Беларуская",
        row1 = "ё/Ё 1/! 2/\" 3/№ 4/; 5/% 6/: 7/? 8/* 9/( 0/) -/_",
        row2 = "й/Й ц/Ц у/У к/К е/Е н/Н г/Г ш/Ш ў/Ў з/З х/Х '/\"",
        row3 = "ф/Ф ы/Ы в/В а/А п/П р/Р о/О л/Л д/Д ж/Ж э/Э",
        row4 = "я/Я ч/Ч с/С м/М і/І т/Т ь/Ь б/Б ю/Ю ./,"
    ),
    LayoutPreset(
        title = "Казах.",
        code = "KK",
        name = "Қазақша",
        row1 = "ә/Ә і/І ң/Ң ғ/Ғ ,/; .// ү/Ү ұ/Ұ қ/Қ ө/Ө һ/Һ -/_",
        row2 = "й/Й ц/Ц у/У к/К е/Е н/Н г/Г ш/Ш щ/Щ з/З х/Х ъ/Ъ",
        row3 = "ф/Ф ы/Ы в/В а/А п/П р/Р о/О л/Л д/Д ж/Ж э/Э",
        row4 = "я/Я ч/Ч с/С м/М и/И т/Т ь/Ь б/Б ю/Ю 1/! 0/)"
    ),
    LayoutPreset(
        title = "Dvorak",
        code = "DV",
        name = "Dvorak",
        row1 = "1/! 2/@ 3/# 4/$ 5/% 6/^ 7/& 8/* 9/( 0/) [/{ ]/}",
        row2 = "'/\" ,/< ./> p/P y/Y f/F g/G c/C r/R l/L //?",
        row3 = "a/A o/O e/E u/U i/I d/D h/H t/T n/N s/S -/_",
        row4 = ";/: q/Q j/J k/K x/X b/B m/M w/W v/V z/Z"
    ),
    LayoutPreset(
        title = "Colemak",
        code = "CM",
        name = "Colemak",
        row1 = "1/! 2/@ 3/# 4/$ 5/% 6/^ 7/& 8/* 9/( 0/) -/_",
        row2 = "q/Q w/W f/F p/P g/G j/J l/L u/U y/Y ;/: [/{",
        row3 = "a/A r/R s/S t/T d/D h/H n/N e/E i/I o/O '/\"",
        row4 = "z/Z x/X c/C v/V b/B k/K m/M ,/< ./> //?"
    ),
    LayoutPreset(
        title = "Иврит",
        code = "HE",
        name = "עברית",
        isRtl = true,
        row1 = "1/! 2/@ 3/# 4/$ 5/% 6/^ 7/& 8/* 9/( 0/) -/_",
        row2 = "/ ק ר א ט ו ן ם פ ] [",
        row3 = "ש ד ג כ ע י ח ל ך ף ,",
        row4 = "ז ס ב ה נ מ צ ת ץ ."
    )
)

/**
 * Inline custom theme builder (safe inside InputMethodService — never creates a Dialog/AlertDialog window).
 */
@Composable
fun CustomThemeBuilderPanel(
    palette: KeyboardThemePalette,
    onSave: (KeyboardThemePalette) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var name by remember { mutableStateOf("Моя тема") }
    var isDark by remember { mutableStateOf(palette.isDark) }
    var chassis by remember { mutableStateOf(if (palette.isDark) Color(0xFF161A28) else Color(0xFFE5E9F2)) }
    var keyBg by remember { mutableStateOf(if (palette.isDark) Color(0xFF242B42) else Color(0xFFFFFFFF)) }
    var modifierBg by remember { mutableStateOf(if (palette.isDark) Color(0xFF1C2236) else Color(0xFFC9D2E3)) }
    var keyText by remember { mutableStateOf(if (palette.isDark) Color(0xFFEAF0FC) else Color(0xFF172033)) }
    var accent by remember { mutableStateOf(Color(0xFF5C6BC0)) }

    val preview = remember(name, isDark, chassis, keyBg, modifierBg, keyText, accent) {
        BuiltInThemes.buildCustomTheme(
            id = "preview",
            name = name,
            isDark = isDark,
            chassisColor = chassis,
            keyBg = keyBg,
            modifierBg = modifierBg,
            keyText = keyText,
            accent = accent
        )
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        BuilderHeader(
            title = "Новая тема",
            palette = palette,
            onBack = onDismiss,
            onSave = {
                val saved = BuiltInThemes.buildCustomTheme(
                    id = "custom_${UUID.randomUUID().toString().take(8)}",
                    name = name.trim().ifBlank { "Моя тема" },
                    isDark = isDark,
                    chassisColor = chassis,
                    keyBg = keyBg,
                    modifierBg = modifierBg,
                    keyText = keyText,
                    accent = accent
                )
                onSave(saved)
            },
            saveTag = "theme_builder_save"
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                InlineInputField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = "Название",
                    palette = palette,
                    modifier = Modifier.weight(1f)
                )
                CompactChoiceChip("Светл.", !isDark, palette) {
                    isDark = false
                    chassis = Color(0xFFE5E9F2)
                    keyBg = Color(0xFFFFFFFF)
                    modifierBg = Color(0xFFC9D2E3)
                    keyText = Color(0xFF172033)
                }
                CompactChoiceChip("Тёмн.", isDark, palette) {
                    isDark = true
                    chassis = Color(0xFF161A28)
                    keyBg = Color(0xFF242B42)
                    modifierBg = Color(0xFF1C2236)
                    keyText = Color(0xFFEAF0FC)
                }
            }

            // Live mini preview
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(7.dp))
                    .background(preview.chassisColor)
                    .padding(5.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("А", "Б", "В").forEach { ch ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(26.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(preview.keyBg),
                        contentAlignment = Alignment.Center
                    ) { Text(ch, color = preview.keyText, fontSize = 11.sp) }
                }
                Box(
                    modifier = Modifier
                        .weight(1.2f)
                        .height(26.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(preview.modifierBg),
                    contentAlignment = Alignment.Center
                ) { Text("Ctrl", color = preview.modifierText, fontSize = 9.5.sp) }
                Box(
                    modifier = Modifier
                        .weight(1.2f)
                        .height(26.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(preview.accent),
                    contentAlignment = Alignment.Center
                ) { Text("↵", color = preview.accentText, fontSize = 12.sp) }
            }

            ColorPickerRow("Корпус", chassis, palette) { chassis = it }
            ColorPickerRow("Клавиши", keyBg, palette) { keyBg = it }
            ColorPickerRow("Модификаторы", modifierBg, palette) { modifierBg = it }
            ColorPickerRow("Текст", keyText, palette) { keyText = it }
            ColorPickerRow("Акцент", accent, palette) { accent = it }
            Spacer(Modifier.height(2.dp))
        }
    }
}

/**
 * Inline custom language layout builder (safe inside InputMethodService — never creates a Dialog/AlertDialog window).
 */
@Composable
fun CustomLayoutBuilderPanel(
    palette: KeyboardThemePalette,
    existingCodes: Set<String>,
    onSave: (KeyboardLayoutDef) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var name by remember { mutableStateOf("Беларуская") }
    var code by remember { mutableStateOf(makeUniqueCode("BE", existingCodes)) }
    var isRtl by remember { mutableStateOf(false) }
    var row1 by remember { mutableStateOf(layoutPresets.first().row1) }
    var row2 by remember { mutableStateOf(layoutPresets.first().row2) }
    var row3 by remember { mutableStateOf(layoutPresets.first().row3) }
    var row4 by remember { mutableStateOf(layoutPresets.first().row4) }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        BuilderHeader(
            title = "Новая раскладка",
            palette = palette,
            onBack = onDismiss,
            onSave = {
                val baseCode = code.trim().uppercase().ifBlank { "MY" }
                val finalCode = makeUniqueCode(baseCode, existingCodes)
                val rows = listOf(row1, row2, row3, row4).map { parseKeyRow(it) }
                onSave(
                    KeyboardLayoutDef(
                        code = finalCode,
                        name = name.trim().ifBlank { finalCode },
                        nativeName = "Своя",
                        isRtl = isRtl,
                        isCustom = true,
                        rows = rows
                    )
                )
            },
            saveTag = "layout_builder_save"
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // One-tap preset layouts (also works without hardware keyboard inside system IME!)
            Text("Быстрый шаблон:", color = palette.hintText, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                layoutPresets.forEach { preset ->
                    val selected = name == preset.name
                    CompactChoiceChip(preset.title, selected, palette) {
                        name = preset.name
                        code = makeUniqueCode(preset.code, existingCodes)
                        isRtl = preset.isRtl
                        row1 = preset.row1
                        row2 = preset.row2
                        row3 = preset.row3
                        row4 = preset.row4
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                InlineInputField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = "Название",
                    palette = palette,
                    modifier = Modifier.weight(2f)
                )
                InlineInputField(
                    value = code,
                    onValueChange = { if (it.length <= 4) code = it.uppercase() },
                    placeholder = "Код",
                    palette = palette,
                    modifier = Modifier.weight(0.9f)
                )
                CompactChoiceChip(if (isRtl) "RTL" else "LTR", isRtl, palette) {
                    isRtl = !isRtl
                }
            }

            Text(
                text = "Ряды через пробел: осн/Shift/AltGr",
                color = palette.hintText,
                fontSize = 9.5.sp
            )
            InlineLabeledRowInput("Ряд 1:", row1, palette) { row1 = it }
            InlineLabeledRowInput("Ряд 2:", row2, palette) { row2 = it }
            InlineLabeledRowInput("Ряд 3:", row3, palette) { row3 = it }
            InlineLabeledRowInput("Ряд 4:", row4, palette) { row4 = it }
            Spacer(Modifier.height(2.dp))
        }
    }
}

@Composable
private fun BuilderHeader(
    title: String,
    palette: KeyboardThemePalette,
    onBack: () -> Unit,
    onSave: () -> Unit,
    saveTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(palette.modifierBg)
                .clickable(onClick = onBack),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Назад",
                tint = palette.modifierText,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = title,
            color = palette.keyText,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .height(28.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(palette.accent)
                .clickable(onClick = onSave)
                .testTag(saveTag)
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("Сохранить", color = palette.accentText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun InlineChoiceRowLabel(label: String, palette: KeyboardThemePalette) {
    Text(label, color = palette.hintText, fontSize = 10.sp, fontWeight = FontWeight.Medium)
}

@Composable
private fun InlineLabeledRowInput(
    label: String,
    value: String,
    palette: KeyboardThemePalette,
    onValueChange: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = label,
            color = palette.hintText,
            fontSize = 10.sp,
            modifier = Modifier.width(36.dp)
        )
        InlineInputField(
            value = value,
            onValueChange = onValueChange,
            placeholder = "",
            palette = palette,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun InlineInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    palette: KeyboardThemePalette,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(28.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(palette.keyBg)
            .border(0.7.dp, palette.borderColor.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        if (value.isEmpty() && placeholder.isNotEmpty()) {
            Text(placeholder, color = palette.hintText, fontSize = 10.5.sp, maxLines = 1)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(color = palette.keyText, fontSize = 11.sp),
            cursorBrush = SolidColor(palette.accent),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun CompactChoiceChip(
    text: String,
    active: Boolean,
    palette: KeyboardThemePalette,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .height(26.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (active) palette.accent else palette.modifierBg)
            .border(0.6.dp, if (active) palette.accent else palette.borderColor.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (active) palette.accentText else palette.modifierText,
            fontSize = 10.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1
        )
    }
}

@Composable
private fun ColorPickerRow(
    label: String,
    selected: Color,
    palette: KeyboardThemePalette,
    onPick: (Color) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        InlineChoiceRowLabel(label, palette)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            presetSwatches.forEach { color ->
                val isSel = color == selected
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(
                            width = if (isSel) 2.2.dp else 0.7.dp,
                            color = if (isSel) palette.accent else palette.borderColor.copy(alpha = 0.6f),
                            shape = CircleShape
                        )
                        .clickable { onPick(color) }
                )
            }
        }
    }
}

private fun makeUniqueCode(base: String, existing: Set<String>): String {
    if (!existing.contains(base)) return base
    var i = 2
    while (existing.contains("${base}$i") && i < 99) i++
    return "${base}$i"
}

private fun parseKeyRow(raw: String): List<KeyDef> {
    val tokens = raw.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (tokens.isEmpty()) return listOf(KeyDef("?"))
    return tokens.map { token ->
        when {
            token == "/" -> KeyDef(primary = "/", shift = "?", altGr = "")
            token.startsWith("//") && token.length >= 3 -> {
                val rest = token.substring(2).split("/")
                KeyDef(primary = "/", shift = rest.getOrElse(0) { "" }, altGr = rest.getOrElse(1) { "" })
            }
            else -> {
                val parts = token.split("/")
                val p = parts.getOrElse(0) { "?" }.ifEmpty { "?" }
                KeyDef(
                    primary = p,
                    shift = parts.getOrElse(1) { "" },
                    altGr = parts.getOrElse(2) { "" }
                )
            }
        }
    }
}
