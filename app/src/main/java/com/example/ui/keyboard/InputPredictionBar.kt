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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AiModelOption
import com.example.data.InputContextSnapshot
import com.example.data.KeyboardSettings
import com.example.data.KeyboardThemePalette
import com.example.data.PredictionSuggestion
import com.example.data.PredictionUiState
import com.example.data.SuggestionKind

val INPUT_BAR_HEIGHT = 32.dp

/**
 * Compact input display & prediction strip rendered above the mode switcher row.
 * Includes a settings button at the start for word completion, sentence continuation,
 * AI model / custom API endpoint selection, and input learning toggle.
 */
@Composable
fun InputPredictionBar(
    inputContext: InputContextSnapshot,
    predictionState: PredictionUiState,
    settings: KeyboardSettings,
    palette: KeyboardThemePalette,
    onOpenSettings: () -> Unit,
    onSelectSuggestion: (PredictionSuggestion) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(INPUT_BAR_HEIGHT)
            .clip(RoundedCornerShape(8.dp))
            .background(palette.surfaceColor)
            .border(0.5.dp, palette.borderColor.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
            .padding(horizontal = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Settings button at the START of the bar
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(palette.accent.copy(alpha = 0.16f))
                .clickable(onClick = onOpenSettings)
                .semantics { contentDescription = "Настройки строки ввода и ИИ" }
                .testTag("input_bar_settings_btn"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = "Настройки строки ввода",
                tint = palette.accent,
                modifier = Modifier.size(15.dp)
            )
        }

        // Current typed fragment chip
        if (inputContext.isPasswordField) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(palette.modifierBg)
                    .padding(horizontal = 7.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = palette.hintText,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = "Поле пароля — ИИ и обучение отключены",
                    color = palette.hintText,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.weight(1f))
        } else {
            val displaySnippet = remember(inputContext.activeWord, inputContext.beforeCursor) {
                when {
                    inputContext.activeWord.isNotEmpty() -> inputContext.activeWord
                    inputContext.beforeCursor.isNotBlank() -> {
                        val trimmed = inputContext.beforeCursor.trimEnd()
                        if (trimmed.length > 18) "…" + trimmed.takeLast(17) else trimmed
                    }
                    else -> ""
                }
            }

            if (displaySnippet.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 112.dp)
                        .height(24.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(palette.keyBg)
                        .border(0.6.dp, palette.accent.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = displaySnippet,
                        color = palette.keyText,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Separator between current input and suggestions
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(18.dp)
                    .background(palette.borderColor.copy(alpha = 0.5f))
            )

            // Suggestions stream next to current input
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (predictionState.suggestions.isEmpty() && !predictionState.isLoadingAi) {
                    val hint = when {
                        !settings.predictWords && !settings.predictSentences -> "Подбор выключен"
                        predictionState.errorMessage != null -> predictionState.errorMessage
                        else -> "Начните ввод (${settings.aiModelOption.shortTitle})"
                    }
                    Text(
                        text = hint,
                        color = palette.hintText,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                } else {
                    predictionState.suggestions.forEachIndexed { idx, item ->
                        val isSentence = item.kind == SuggestionKind.SENTENCE_AI
                        val isAi = item.kind != SuggestionKind.WORD_LOCAL
                        Row(
                            modifier = Modifier
                                .height(24.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    when {
                                        isSentence -> palette.accent.copy(alpha = 0.16f)
                                        isAi -> palette.keyBg
                                        else -> palette.modifierBg.copy(alpha = 0.8f)
                                    }
                                )
                                .border(
                                    width = 0.6.dp,
                                    color = if (isSentence) palette.accent.copy(alpha = 0.5f) else palette.borderColor.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .clickable { onSelectSuggestion(item) }
                                .testTag("suggestion_chip_$idx")
                                .padding(horizontal = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            if (isAi) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(10.dp)
                                )
                            }
                            Text(
                                text = item.text,
                                color = if (isSentence) palette.accent else palette.keyText,
                                fontSize = 11.sp,
                                fontWeight = if (isSentence) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (predictionState.isLoadingAi) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .size(13.dp)
                        .padding(end = 2.dp),
                    strokeWidth = 1.6.dp,
                    color = palette.accent
                )
            }
        }
    }
}

/**
 * Inline settings overlay for the input/prediction bar.
 * Safe inside InputMethodService (never creates a Dialog or PopupWindow).
 */
@Composable
fun InputBarSettingsOverlay(
    settings: KeyboardSettings,
    predictionState: PredictionUiState,
    palette: KeyboardThemePalette,
    onUpdateSettings: ((KeyboardSettings) -> KeyboardSettings) -> Unit,
    onClearLearnedData: () -> Unit,
    onOpenDictionary: () -> Unit = {},
    onShowToast: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var baseUrl by remember(settings.customAiBaseUrl) { mutableStateOf(settings.customAiBaseUrl) }
    var modelName by remember(settings.customAiModel) { mutableStateOf(settings.customAiModel) }
    var apiKey by remember(settings.customAiApiKey) { mutableStateOf(settings.customAiApiKey) }
    var showApiKey by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.chassisColor)
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Настройки строки ввода и ИИ",
                color = palette.keyText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(palette.modifierBg)
                    .clickable(onClick = onDismiss)
                    .testTag("input_bar_settings_close"),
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

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            BarToggleItem(
                label = "Подбор набираемого слова",
                checked = settings.predictWords,
                palette = palette,
                tag = "toggle_predict_words",
                onCheckedChange = { c -> onUpdateSettings { it.copy(predictWords = c) } }
            )
            BarToggleItem(
                label = "Подбор продолжения предложения",
                checked = settings.predictSentences,
                palette = palette,
                tag = "toggle_predict_sentences",
                onCheckedChange = { c -> onUpdateSettings { it.copy(predictSentences = c) } }
            )
            BarToggleItem(
                label = "Анализ ввода для обучения подбора",
                checked = settings.learnFromInput,
                palette = palette,
                tag = "toggle_learn_input",
                onCheckedChange = { c -> onUpdateSettings { it.copy(learnFromInput = c) } }
            )
            BarToggleItem(
                label = "Показывать строку над переключателями",
                checked = settings.showInputBar,
                palette = palette,
                tag = "toggle_show_input_bar",
                onCheckedChange = { c -> onUpdateSettings { it.copy(showInputBar = c) } }
            )

            // AI model picker
            Text(
                text = "Модель ИИ для подбора:",
                color = palette.hintText,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 2.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AiModelOption.entries.forEach { option ->
                    val active = settings.aiModelOption == option
                    Box(
                        modifier = Modifier
                            .height(26.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (active) palette.accent else palette.modifierBg)
                            .border(
                                width = 0.6.dp,
                                color = if (active) palette.accent else palette.borderColor.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(6.dp)
                            )
                            .clickable { onUpdateSettings { it.copy(aiModelOption = option) } }
                            .testTag("ai_model_${option.name.lowercase()}")
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = option.shortTitle,
                            color = if (active) palette.accentText else palette.modifierText,
                            fontSize = 10.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1
                        )
                    }
                }
            }
            Text(
                text = settings.aiModelOption.title,
                color = palette.keyText.copy(alpha = 0.78f),
                fontSize = 9.5.sp
            )

            // Optional custom OpenAI-compatible API endpoint config
            if (settings.aiModelOption == AiModelOption.CUSTOM_ENDPOINT) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(7.dp))
                        .background(palette.surfaceColor)
                        .border(0.6.dp, palette.borderColor.copy(alpha = 0.6f), RoundedCornerShape(7.dp))
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "OpenAI-совместимый сервер (Ollama, LM Studio, шлюз):",
                        color = palette.hintText,
                        fontSize = 9.5.sp
                    )
                    CompactInlineTextField(
                        value = baseUrl,
                        onValueChange = { baseUrl = it },
                        placeholder = "URL, например https://api.example.com/v1",
                        palette = palette,
                        tag = "custom_ai_url_input"
                    )
                    CompactInlineTextField(
                        value = modelName,
                        onValueChange = { modelName = it },
                        placeholder = "Имя модели (напр. gpt-4o-mini)",
                        palette = palette,
                        tag = "custom_ai_model_input"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        CompactInlineTextField(
                            value = apiKey,
                            onValueChange = { apiKey = it },
                            placeholder = "API-ключ (необязательно)",
                            palette = palette,
                            masked = !showApiKey,
                            tag = "custom_ai_key_input",
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(palette.modifierBg)
                                .clickable { showApiKey = !showApiKey },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (showApiKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = "Показать ключ",
                                tint = palette.modifierText,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.accent)
                            .clickable {
                                val trimmedUrl = baseUrl.trim()
                                if (trimmedUrl.isNotEmpty() && !trimmedUrl.startsWith("http://") && !trimmedUrl.startsWith("https://")) {
                                    onShowToast("URL должен начинаться с http:// или https://")
                                } else {
                                    onUpdateSettings {
                                        it.copy(
                                            customAiBaseUrl = trimmedUrl,
                                            customAiModel = modelName.trim(),
                                            customAiApiKey = apiKey.trim()
                                        )
                                    }
                                    onShowToast("Параметры подключения сохранены")
                                }
                            }
                            .testTag("custom_ai_save_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Сохранить подключение", color = palette.accentText, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // Status / last error message
            if (predictionState.errorMessage != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(palette.modifierBg)
                        .padding(horizontal = 7.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Статус ИИ: ${predictionState.errorMessage}",
                        color = palette.keyText,
                        fontSize = 9.5.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Learned dictionary counter + clear button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(palette.keyBg)
                    .border(0.5.dp, palette.borderColor.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Слов: ${predictionState.learnedWordCount}",
                    color = palette.keyText,
                    fontSize = 10.5.sp,
                    modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(palette.accent.copy(alpha = 0.16f))
                            .clickable(onClick = onOpenDictionary)
                            .testTag("open_dictionary_from_bar_btn")
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Filled.MenuBook, contentDescription = null, tint = palette.accent, modifier = Modifier.size(12.dp))
                        Text("Словарь", color = palette.accent, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(palette.modifierBg)
                            .clickable {
                                onClearLearnedData()
                                onShowToast("Словарь обучения очищен")
                            }
                            .testTag("clear_learned_words_btn")
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = null, tint = palette.modifierText, modifier = Modifier.size(12.dp))
                        Text("Сбросить", color = palette.modifierText, fontSize = 9.5.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
        }
    }
}

@Composable
private fun BarToggleItem(
    label: String,
    checked: Boolean,
    palette: KeyboardThemePalette,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp)
            .clickable { onCheckedChange(!checked) }
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = palette.keyText,
            fontSize = 10.8.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun CompactInlineTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    palette: KeyboardThemePalette,
    modifier: Modifier = Modifier,
    masked: Boolean = false,
    tag: String? = null
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(26.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(palette.keyBg)
            .border(0.6.dp, palette.borderColor.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        if (value.isEmpty()) {
            Text(placeholder, color = palette.hintText, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            visualTransformation = if (masked) PasswordVisualTransformation() else VisualTransformation.None,
            textStyle = TextStyle(color = palette.keyText, fontSize = 10.5.sp),
            cursorBrush = SolidColor(palette.accent),
            modifier = Modifier
                .fillMaxWidth()
                .then(if (tag != null) Modifier.testTag(tag) else Modifier)
        )
    }
}
