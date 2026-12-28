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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.KeyboardThemePalette
import com.example.data.local.LearnedWordEntity
import com.example.data.local.WordBigramEntity
import kotlinx.coroutines.delay

/**
 * Reusable dictionary editor for managing learned words and next-word bigrams.
 * Safe as an inline overlay inside InputMethodService (never creates a Dialog or PopupWindow)
 * and also usable inside a spacious dialog in MainActivity.
 */
@Composable
fun DictionaryEditorOverlay(
    words: List<LearnedWordEntity>,
    bigrams: List<WordBigramEntity>,
    enabledLanguages: List<String>,
    defaultLangCode: String,
    palette: KeyboardThemePalette,
    onSaveWord: (word: String, langCode: String, frequency: Int, origNorm: String?, origLang: String?) -> Unit,
    onDeleteWord: (normalized: String, langCode: String) -> Unit,
    onSaveBigram: (prev: String, next: String, langCode: String, frequency: Int, orig: WordBigramEntity?) -> Unit,
    onDeleteBigram: (prev: String, next: String, langCode: String) -> Unit,
    onClearAll: () -> Unit,
    onClearByLang: (langCode: String) -> Unit,
    onShowToast: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = true
) {
    var modeTab by remember { mutableIntStateOf(0) } // 0 = Words, 1 = Bigrams
    var langFilter by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }
    var confirmClear by remember { mutableStateOf(false) }

    // Inline Add/Edit state for Words
    var wordFormOpen by remember { mutableStateOf(false) }
    var editingWord by remember { mutableStateOf<LearnedWordEntity?>(null) }
    var wordText by remember { mutableStateOf("") }
    var formLang by remember { mutableStateOf(defaultLangCode.uppercase().ifEmpty { "RU" }) }
    var formFreq by remember { mutableIntStateOf(1) }

    // Inline Add/Edit state for Bigrams
    var editingBigram by remember { mutableStateOf<WordBigramEntity?>(null) }
    var bigramPrev by remember { mutableStateOf("") }
    var bigramNext by remember { mutableStateOf("") }

    LaunchedEffect(confirmClear) {
        if (confirmClear) {
            delay(3000L)
            confirmClear = false
        }
    }

    val languageOptions = remember(enabledLanguages, words, bigrams, defaultLangCode) {
        val codes = LinkedHashSet<String>()
        codes.add("ALL")
        enabledLanguages.forEach { codes.add(it.uppercase()) }
        codes.add(defaultLangCode.uppercase().ifEmpty { "RU" })
        words.forEach { codes.add(it.langCode.uppercase()) }
        bigrams.forEach { codes.add(it.langCode.uppercase()) }
        codes.toList()
    }

    val editableLanguages = remember(languageOptions) {
        languageOptions.filter { it != "ALL" }.ifEmpty { listOf("RU", "EN") }
    }

    val filteredWords = remember(words, langFilter, searchQuery) {
        val q = searchQuery.trim().lowercase()
        words.filter { item ->
            (langFilter == "ALL" || item.langCode.equals(langFilter, ignoreCase = true)) &&
                (q.isEmpty() || item.displayWord.lowercase().contains(q) || item.normalized.contains(q))
        }
    }

    val filteredBigrams = remember(bigrams, langFilter, searchQuery) {
        val q = searchQuery.trim().lowercase()
        bigrams.filter { item ->
            (langFilter == "ALL" || item.langCode.equals(langFilter, ignoreCase = true)) &&
                (q.isEmpty() || item.prevWord.contains(q) || item.nextWord.contains(q))
        }
    }

    fun openNewForm() {
        editingWord = null
        editingBigram = null
        wordText = if (modeTab == 0) searchQuery.trim() else ""
        bigramPrev = ""
        bigramNext = ""
        formLang = if (langFilter != "ALL") langFilter else defaultLangCode.uppercase().ifEmpty { "RU" }
        formFreq = 1
        wordFormOpen = true
    }

    val rowPad = if (compact) 6.dp else 10.dp
    val fieldH = if (compact) 28.dp else 36.dp

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.chassisColor)
            .padding(rowPad),
        verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 7.dp)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compact) 28.dp else 34.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.MenuBook,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(if (compact) 16.dp else 19.dp)
            )
            Text(
                text = "Редактор словаря",
                color = palette.keyText,
                fontSize = if (compact) 12.sp else 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            // Safe two-tap clear button
            Row(
                modifier = Modifier
                    .height(if (compact) 24.dp else 30.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (confirmClear) palette.accent else palette.modifierBg)
                    .clickable {
                        if (!confirmClear) {
                            confirmClear = true
                        } else {
                            confirmClear = false
                            if (langFilter == "ALL") {
                                onClearAll()
                                onShowToast("Весь словарь очищен")
                            } else {
                                onClearByLang(langFilter)
                                onShowToast("Словарь $langFilter очищен")
                            }
                        }
                    }
                    .testTag("dict_clear_btn")
                    .padding(horizontal = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteSweep,
                    contentDescription = "Очистить словарь",
                    tint = if (confirmClear) palette.accentText else palette.modifierText,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = if (confirmClear) "Точно?" else if (langFilter == "ALL") "Сброс" else "Сброс $langFilter",
                    color = if (confirmClear) palette.accentText else palette.modifierText,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
            // Add button
            Box(
                modifier = Modifier
                    .size(if (compact) 24.dp else 30.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(palette.accent)
                    .clickable { openNewForm() }
                    .testTag("dict_add_btn"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Добавить запись",
                    tint = palette.accentText,
                    modifier = Modifier.size(15.dp)
                )
            }
            // Close button
            Box(
                modifier = Modifier
                    .size(if (compact) 24.dp else 30.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(palette.modifierBg)
                    .clickable(onClick = onDismiss)
                    .testTag("dict_close_btn"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Закрыть",
                    tint = palette.modifierText,
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        // Mode tabs (Слова / Связки) + Search
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            DictModeChip(
                text = "Слова (${words.size})",
                active = modeTab == 0,
                palette = palette,
                tag = "dict_tab_words",
                onClick = {
                    modeTab = 0
                    wordFormOpen = false
                }
            )
            DictModeChip(
                text = "Связки (${bigrams.size})",
                active = modeTab == 1,
                palette = palette,
                tag = "dict_tab_bigrams",
                onClick = {
                    modeTab = 1
                    wordFormOpen = false
                }
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(if (compact) 26.dp else 32.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(palette.keyBg)
                    .border(0.6.dp, palette.borderColor.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Search, contentDescription = null, tint = palette.hintText, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(4.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text("Поиск…", color = palette.hintText, fontSize = 10.sp, maxLines = 1)
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(color = palette.keyText, fontSize = 10.5.sp),
                        cursorBrush = SolidColor(palette.accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dict_search_input")
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Filled.Clear,
                        contentDescription = "Очистить",
                        tint = palette.hintText,
                        modifier = Modifier
                            .size(13.dp)
                            .clickable { searchQuery = "" }
                    )
                }
            }
        }

        // Language filter chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            languageOptions.forEach { code ->
                val active = langFilter == code
                Box(
                    modifier = Modifier
                        .height(if (compact) 22.dp else 26.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (active) palette.accent else palette.modifierBg.copy(alpha = 0.7f))
                        .clickable {
                            langFilter = code
                            confirmClear = false
                        }
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (code == "ALL") "Все" else code,
                        color = if (active) palette.accentText else palette.modifierText,
                        fontSize = 10.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }

        // Inline Add / Edit Form
        if (wordFormOpen) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.surfaceColor)
                    .border(0.8.dp, palette.accent.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                    .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (modeTab == 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(fieldH)
                                .clip(RoundedCornerShape(6.dp))
                                .background(palette.keyBg)
                                .border(0.6.dp, palette.borderColor, RoundedCornerShape(6.dp))
                                .padding(horizontal = 7.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (wordText.isEmpty()) {
                                Text("Введите слово…", color = palette.hintText, fontSize = 10.5.sp)
                            }
                            BasicTextField(
                                value = wordText,
                                onValueChange = { if (it.length <= 48) wordText = it },
                                singleLine = true,
                                textStyle = TextStyle(color = palette.keyText, fontSize = 11.5.sp),
                                cursorBrush = SolidColor(palette.accent),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dict_word_input")
                            )
                        }
                        // Frequency stepper
                        FreqStepper(freq = formFreq, palette = palette, onChange = { formFreq = it })
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(fieldH)
                                .clip(RoundedCornerShape(6.dp))
                                .background(palette.keyBg)
                                .border(0.6.dp, palette.borderColor, RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (bigramPrev.isEmpty()) {
                                Text("Слово 1", color = palette.hintText, fontSize = 10.sp)
                            }
                            BasicTextField(
                                value = bigramPrev,
                                onValueChange = { if (it.length <= 48) bigramPrev = it },
                                singleLine = true,
                                textStyle = TextStyle(color = palette.keyText, fontSize = 11.sp),
                                cursorBrush = SolidColor(palette.accent),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dict_bigram_prev_input")
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = palette.hintText,
                            modifier = Modifier.size(13.dp)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(fieldH)
                                .clip(RoundedCornerShape(6.dp))
                                .background(palette.keyBg)
                                .border(0.6.dp, palette.borderColor, RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (bigramNext.isEmpty()) {
                                Text("Слово 2", color = palette.hintText, fontSize = 10.sp)
                            }
                            BasicTextField(
                                value = bigramNext,
                                onValueChange = { if (it.length <= 48) bigramNext = it },
                                singleLine = true,
                                textStyle = TextStyle(color = palette.keyText, fontSize = 11.sp),
                                cursorBrush = SolidColor(palette.accent),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dict_bigram_next_input")
                            )
                        }
                        FreqStepper(freq = formFreq, palette = palette, onChange = { formFreq = it })
                    }
                }

                // Language selector + Save / Cancel
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        editableLanguages.forEach { code ->
                            val selected = formLang == code
                            Box(
                                modifier = Modifier
                                    .height(22.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(if (selected) palette.accent.copy(alpha = 0.22f) else palette.keyBg)
                                    .border(
                                        width = 0.7.dp,
                                        color = if (selected) palette.accent else palette.borderColor.copy(alpha = 0.5f),
                                        shape = RoundedCornerShape(5.dp)
                                    )
                                    .clickable { formLang = code }
                                    .padding(horizontal = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = code,
                                    color = if (selected) palette.accent else palette.keyText,
                                    fontSize = 9.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .height(24.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(palette.modifierBg)
                            .clickable {
                                wordFormOpen = false
                                editingWord = null
                                editingBigram = null
                            }
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Отмена", color = palette.modifierText, fontSize = 10.sp)
                    }
                    Row(
                        modifier = Modifier
                            .height(24.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(palette.accent)
                            .clickable {
                                if (modeTab == 0) {
                                    val clean = wordText.trim()
                                    if (clean.isEmpty()) {
                                        onShowToast("Введите слово")
                                    } else {
                                        onSaveWord(
                                            clean,
                                            formLang,
                                            formFreq,
                                            editingWord?.normalized,
                                            editingWord?.langCode
                                        )
                                        onShowToast(if (editingWord != null) "Слово обновлено" else "Слово добавлено")
                                        wordFormOpen = false
                                        editingWord = null
                                        wordText = ""
                                    }
                                } else {
                                    val p = bigramPrev.trim()
                                    val n = bigramNext.trim()
                                    if (p.isEmpty() || n.isEmpty()) {
                                        onShowToast("Заполните оба слова")
                                    } else {
                                        onSaveBigram(p, n, formLang, formFreq, editingBigram)
                                        onShowToast(if (editingBigram != null) "Связка обновлена" else "Связка добавлена")
                                        wordFormOpen = false
                                        editingBigram = null
                                        bigramPrev = ""
                                        bigramNext = ""
                                    }
                                }
                            }
                            .testTag("dict_save_btn")
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = palette.accentText, modifier = Modifier.size(13.dp))
                        Text("Сохранить", color = palette.accentText, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Scrollable list of words or bigrams
        if (modeTab == 0) {
            if (filteredWords.isEmpty()) {
                DictEmptyState(
                    text = if (searchQuery.isBlank()) "Словарь пуст. Слова добавляются при вводе или кнопкой «+»."
                    else "Ничего не найдено. Нажмите «+», чтобы добавить слово.",
                    palette = palette,
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    items(
                        items = filteredWords,
                        key = { "${it.langCode}|${it.normalized}" }
                    ) { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (compact) 30.dp else 38.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(palette.keyBg)
                                .border(0.5.dp, palette.borderColor.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                                .clickable {
                                    editingWord = entry
                                    wordText = entry.displayWord
                                    formLang = entry.langCode.uppercase()
                                    formFreq = entry.frequency
                                    wordFormOpen = true
                                }
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(palette.accent.copy(alpha = 0.14f))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = entry.langCode,
                                    color = palette.accent,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = entry.displayWord,
                                color = palette.keyText,
                                fontSize = if (compact) 11.5.sp else 13.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "×${entry.frequency}",
                                color = palette.hintText,
                                fontSize = 10.sp
                            )
                            Box(
                                modifier = Modifier
                                    .size(if (compact) 24.dp else 30.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .clickable {
                                        editingWord = entry
                                        wordText = entry.displayWord
                                        formLang = entry.langCode.uppercase()
                                        formFreq = entry.frequency
                                        wordFormOpen = true
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = "Изменить", tint = palette.modifierText, modifier = Modifier.size(14.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .size(if (compact) 24.dp else 30.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .clickable {
                                        onDeleteWord(entry.normalized, entry.langCode)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Удалить", tint = palette.hintText, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }
            }
        } else {
            if (filteredBigrams.isEmpty()) {
                DictEmptyState(
                    text = if (searchQuery.isBlank()) "Связки слов пока отсутствуют. Они запоминаются автоматически или через «+»."
                    else "Связки по запросу не найдены.",
                    palette = palette,
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    items(
                        items = filteredBigrams,
                        key = { "${it.langCode}|${it.prevWord}|${it.nextWord}" }
                    ) { bg ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (compact) 30.dp else 38.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(palette.keyBg)
                                .border(0.5.dp, palette.borderColor.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                                .clickable {
                                    editingBigram = bg
                                    bigramPrev = bg.prevWord
                                    bigramNext = bg.nextWord
                                    formLang = bg.langCode.uppercase()
                                    formFreq = bg.frequency
                                    wordFormOpen = true
                                }
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(palette.accent.copy(alpha = 0.14f))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = bg.langCode,
                                    color = palette.accent,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "${bg.prevWord} → ${bg.nextWord}",
                                color = palette.keyText,
                                fontSize = if (compact) 11.sp else 12.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "×${bg.frequency}",
                                color = palette.hintText,
                                fontSize = 10.sp
                            )
                            Box(
                                modifier = Modifier
                                    .size(if (compact) 24.dp else 30.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .clickable {
                                        onDeleteBigram(bg.prevWord, bg.nextWord, bg.langCode)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Удалить", tint = palette.hintText, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DictModeChip(
    text: String,
    active: Boolean,
    palette: KeyboardThemePalette,
    tag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .height(26.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (active) palette.accent else palette.modifierBg)
            .clickable(onClick = onClick)
            .testTag(tag)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (active) palette.accentText else palette.modifierText,
            fontSize = 10.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun FreqStepper(
    freq: Int,
    palette: KeyboardThemePalette,
    onChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .height(26.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(palette.modifierBg),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clickable { onChange((freq - 1).coerceAtLeast(1)) },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Remove, contentDescription = "Уменьшить вес", tint = palette.modifierText, modifier = Modifier.size(13.dp))
        }
        Text(
            text = freq.toString(),
            color = palette.keyText,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
        Box(
            modifier = Modifier
                .size(22.dp)
                .clickable { onChange((freq + 1).coerceAtMost(9999)) },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Увеличить вес", tint = palette.modifierText, modifier = Modifier.size(13.dp))
        }
    }
}

@Composable
private fun DictEmptyState(
    text: String,
    palette: KeyboardThemePalette,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = palette.hintText,
            fontSize = 11.sp,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
}
