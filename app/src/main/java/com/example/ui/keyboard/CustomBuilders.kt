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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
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

@Composable
fun CustomThemeBuilderDialog(
    onSave: (KeyboardThemePalette) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("Моя тема") }
    var isDark by remember { mutableStateOf(true) }
    var chassis by remember { mutableStateOf(Color(0xFF161A28)) }
    var keyBg by remember { mutableStateOf(Color(0xFF242B42)) }
    var modifierBg by remember { mutableStateOf(Color(0xFF1C2236)) }
    var keyText by remember { mutableStateOf(Color(0xFFEAF0FC)) }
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

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Конструктор темы", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Название") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !isDark,
                        onClick = {
                            isDark = false
                            chassis = Color(0xFFE5E9F2)
                            keyBg = Color(0xFFFFFFFF)
                            modifierBg = Color(0xFFC9D2E3)
                            keyText = Color(0xFF172033)
                        },
                        label = { Text("Светлая база") }
                    )
                    FilterChip(
                        selected = isDark,
                        onClick = {
                            isDark = true
                            chassis = Color(0xFF161A28)
                            keyBg = Color(0xFF242B42)
                            modifierBg = Color(0xFF1C2236)
                            keyText = Color(0xFFEAF0FC)
                        },
                        label = { Text("Тёмная база") }
                    )
                }

                // Live mini preview
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(preview.chassisColor)
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("А", "Б", "В").forEach { ch ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(30.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(preview.keyBg),
                            contentAlignment = Alignment.Center
                        ) { Text(ch, color = preview.keyText, fontSize = 12.sp) }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1.2f)
                            .height(30.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(preview.modifierBg),
                        contentAlignment = Alignment.Center
                    ) { Text("Ctrl", color = preview.modifierText, fontSize = 10.sp) }
                    Box(
                        modifier = Modifier
                            .weight(1.2f)
                            .height(30.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(preview.accent),
                        contentAlignment = Alignment.Center
                    ) { Text("↵", color = preview.accentText, fontSize = 13.sp) }
                }

                ColorPickerRow("Корпус", chassis) { chassis = it }
                ColorPickerRow("Клавиши", keyBg) { keyBg = it }
                ColorPickerRow("Модификаторы", modifierBg) { modifierBg = it }
                ColorPickerRow("Текст", keyText) { keyText = it }
                ColorPickerRow("Акцент", accent) { accent = it }
            }
        },
        confirmButton = {
            Button(
                onClick = {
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
                }
            ) { Text("Сохранить") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}

@Composable
private fun ColorPickerRow(
    label: String,
    selected: Color,
    onPick: (Color) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            presetSwatches.forEach { color ->
                val isSel = color == selected
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(
                            width = if (isSel) 2.5.dp else 0.8.dp,
                            color = if (isSel) Color(0xFF38BDF8) else Color.Gray.copy(alpha = 0.45f),
                            shape = CircleShape
                        )
                        .clickable { onPick(color) }
                )
            }
        }
    }
}

@Composable
fun CustomLayoutBuilderDialog(
    onSave: (KeyboardLayoutDef) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("Мой язык") }
    var code by remember { mutableStateOf("MY") }
    var isRtl by remember { mutableStateOf(false) }
    var row1 by remember { mutableStateOf("1/! 2/@ 3/# 4/$ 5/% 6/^ 7/& 8/* 9/( 0/)") }
    var row2 by remember { mutableStateOf("q/Q w/W e/E/€ r/R t/T y/Y u/U i/I o/O p/P") }
    var row3 by remember { mutableStateOf("a/A s/S d/D f/F g/G h/H j/J k/K l/L ;/:") }
    var row4 by remember { mutableStateOf("z/Z x/X c/C v/V b/B n/N m/M ,/< ./> //?") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Конструктор раскладки", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Название") },
                        singleLine = true,
                        modifier = Modifier.weight(2f)
                    )
                    OutlinedTextField(
                        value = code,
                        onValueChange = { if (it.length <= 4) code = it.uppercase() },
                        label = { Text("Код") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Направление RTL (справа налево)", fontSize = 12.sp)
                    Switch(checked = isRtl, onCheckedChange = { isRtl = it })
                }
                Text(
                    text = "Формат клавиш через пробел: осн/Shift/AltGr",
                    fontSize = 10.5.sp,
                    color = Color.Gray
                )
                OutlinedTextField(value = row1, onValueChange = { row1 = it }, label = { Text("Ряд 1 (цифры)") }, modifier = Modifier.fillMaxWidth(), maxLines = 2)
                OutlinedTextField(value = row2, onValueChange = { row2 = it }, label = { Text("Ряд 2") }, modifier = Modifier.fillMaxWidth(), maxLines = 2)
                OutlinedTextField(value = row3, onValueChange = { row3 = it }, label = { Text("Ряд 3") }, modifier = Modifier.fillMaxWidth(), maxLines = 2)
                OutlinedTextField(value = row4, onValueChange = { row4 = it }, label = { Text("Ряд 4") }, modifier = Modifier.fillMaxWidth(), maxLines = 2)
                Spacer(Modifier.height(2.dp))
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanCode = code.trim().uppercase().ifBlank { "CU${(10..99).random()}" }
                    val rows = listOf(row1, row2, row3, row4).map { parseKeyRow(it) }
                    onSave(
                        KeyboardLayoutDef(
                            code = cleanCode,
                            name = name.trim().ifBlank { cleanCode },
                            nativeName = "Своя",
                            isRtl = isRtl,
                            isCustom = true,
                            rows = rows
                        )
                    )
                }
            ) { Text("Создать") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}

private fun parseKeyRow(raw: String): List<KeyDef> {
    val tokens = raw.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (tokens.isEmpty()) return listOf(KeyDef("?"))
    return tokens.map { token ->
        // Special-case literal slash key written as "//?"
        if (token.startsWith("//") && token.length >= 3) {
            val rest = token.substring(2).split("/")
            KeyDef(primary = "/", shift = rest.getOrElse(0) { "" }, altGr = rest.getOrElse(1) { "" })
        } else {
            val parts = token.split("/")
            KeyDef(
                primary = parts.getOrElse(0) { "?" },
                shift = parts.getOrElse(1) { "" },
                altGr = parts.getOrElse(2) { "" }
            )
        }
    }
}
