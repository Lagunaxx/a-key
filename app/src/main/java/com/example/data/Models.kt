package com.example.data

import androidx.compose.ui.graphics.Color

enum class KeyboardTab(val labelResName: String) {
    LETTERS("Буквы"),
    FN("F1–F12"),
    SYMBOLS("Символы"),
    EMOJI("Смайлы"),
    CLIPBOARD("Буфер"),
    SETTINGS("Настройки")
}

enum class KeyStyle(val title: String) {
    RAISED("Объёмные"),
    FLAT("Плоские"),
    OUTLINE("Контур")
}

enum class SoundProfile(val title: String) {
    SILENT("Без звука"),
    SOFT_CLICK("Мягкий клик"),
    MECHANICAL("Механика"),
    MEMBRANE("Мембрана"),
    TYPEWRITER("Печатная машинка")
}

enum class ThemeMode(val title: String) {
    SYSTEM("Системная"),
    LIGHT("Светлая"),
    DARK("Тёмная")
}

enum class AiModelOption(val title: String, val shortTitle: String, val modelId: String?) {
    LOCAL_ONLY("Только локально (офлайн)", "Локально", null),
    GEMINI_FLASH_LITE("Gemini 3.5 Flash-Lite", "Flash-Lite", "gemini-3.5-flash-lite"),
    GEMINI_HYDROGEN("Gemini 4 Hydrogen", "Hydrogen", "gemini-4-hydrogen"),
    GEMINI_FLASH("Gemini 3.8 Flash", "Flash", "gemini-3.8-flash"),
    CUSTOM_ENDPOINT("Своё подключение (API)", "Свой API", null)
}

enum class SuggestionKind {
    WORD_LOCAL,
    WORD_AI,
    SENTENCE_AI
}

data class PredictionSuggestion(
    val text: String,
    val kind: SuggestionKind
)

data class InputContextSnapshot(
    val beforeCursor: String = "",
    val activeWord: String = "",
    val previousWord: String = "",
    val isPasswordField: Boolean = false
)

data class PredictionUiState(
    val suggestions: List<PredictionSuggestion> = emptyList(),
    val isLoadingAi: Boolean = false,
    val errorMessage: String? = null,
    val learnedWordCount: Int = 0
)

data class KeyboardThemePalette(
    val id: String,
    val name: String,
    val isDark: Boolean,
    val isCustom: Boolean = false,
    val chassisColor: Color,
    val surfaceColor: Color,
    val keyBg: Color,
    val keyText: Color,
    val modifierBg: Color,
    val modifierText: Color,
    val accent: Color,
    val accentText: Color,
    val borderColor: Color,
    val hintText: Color,
    val activeLed: Color,
    val hoverBg: Color,
    val activeBg: Color,
    val shadowColor: Color
)

data class KeyDef(
    val primary: String,
    val shift: String = "",
    val altGr: String = "",
    val widthWeight: Float = 1f
)

data class KeyboardLayoutDef(
    val code: String,
    val name: String,
    val nativeName: String,
    val isRtl: Boolean = false,
    val isCustom: Boolean = false,
    val rows: List<List<KeyDef>>
)

data class ModifierState(
    val ctrl: Boolean = false,
    val shift: Boolean = false,
    val shiftLocked: Boolean = false,
    val alt: Boolean = false,
    val meta: Boolean = false,
    val altGr: Boolean = false,
    val caps: Boolean = false,
    val insertOvr: Boolean = false,
    val numLock: Boolean = true,
    val fnLock: Boolean = false,
    val scrLock: Boolean = false
) {
    val isUpperCase: Boolean get() = shift || shiftLocked || caps
    fun activeSummary(): String {
        val parts = mutableListOf<String>()
        if (ctrl) parts += "Ctrl"
        if (shiftLocked) parts += "ShiftLock" else if (shift) parts += "Shift"
        if (alt) parts += "Alt"
        if (meta) parts += "Win"
        if (altGr) parts += "AltGr"
        if (caps) parts += "Caps"
        return if (parts.isEmpty()) "нет" else parts.joinToString("+")
    }
}

data class KeyboardSettings(
    val activeTab: KeyboardTab = KeyboardTab.LETTERS,
    val activeLanguageCode: String = "RU",
    val enabledLanguages: List<String> = listOf("RU", "EN"),
    val keyStyle: KeyStyle = KeyStyle.RAISED,
    val keyCornerRadiusDp: Float = 6f,
    val keyGapDp: Float = 3f,
    val showHints: Boolean = true,
    val showKeyPopup: Boolean = true,
    val soundProfile: SoundProfile = SoundProfile.SOFT_CLICK,
    val soundVolume: Float = 0.65f,
    val vibrationEnabled: Boolean = true,
    val vibrationDurationMs: Int = 14,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val selectedLightThemeId: String = "light_classic",
    val selectedDarkThemeId: String = "dark_classic",
    val customThemes: List<KeyboardThemePalette> = emptyList(),
    val customLayouts: List<KeyboardLayoutDef> = emptyList(),
    val customSymbolRow1: List<String> = DEFAULT_CUSTOM_SYMBOL_ROW_1,
    val customSymbolRow2: List<String> = DEFAULT_CUSTOM_SYMBOL_ROW_2,
    val recentEmojis: List<String> = emptyList(),
    val skinToneIndex: Int = 0,
    val showInputBar: Boolean = true,
    val predictWords: Boolean = true,
    val predictSentences: Boolean = true,
    val learnFromInput: Boolean = true,
    val aiModelOption: AiModelOption = AiModelOption.GEMINI_FLASH_LITE,
    val customAiBaseUrl: String = "",
    val customAiModel: String = "",
    val customAiApiKey: String = ""
)

val DEFAULT_CUSTOM_SYMBOL_ROW_1 = listOf("§", "¶", "†", "‡", "№", "°", "±", "×", "÷", "≈")
val DEFAULT_CUSTOM_SYMBOL_ROW_2 = listOf("←", "→", "↑", "↓", "«", "»", "—", "…", "✓", "★")

data class EditorMetrics(
    val line: Int = 1,
    val column: Int = 1,
    val charCount: Int = 0,
    val wordCount: Int = 0,
    val selectionLength: Int = 0
)
