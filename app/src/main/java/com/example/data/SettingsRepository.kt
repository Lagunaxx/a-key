package com.example.data

import android.content.Context
import android.util.Log
import androidx.compose.ui.graphics.Color
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.BuiltInThemes.toHexRgb
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

private val Context.klavishaDataStore: DataStore<Preferences> by preferencesDataStore(name = "klavisha_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val ACTIVE_TAB = stringPreferencesKey("active_tab")
        val ACTIVE_LANG = stringPreferencesKey("active_lang")
        val ENABLED_LANGS = stringPreferencesKey("enabled_langs")
        val KEY_STYLE = stringPreferencesKey("key_style")
        val CORNER_RADIUS = floatPreferencesKey("corner_radius")
        val KEY_GAP = floatPreferencesKey("key_gap")
        val SHOW_HINTS = booleanPreferencesKey("show_hints")
        val SHOW_POPUP = booleanPreferencesKey("show_popup")
        val SOUND_PROFILE = stringPreferencesKey("sound_profile")
        val SOUND_VOLUME = floatPreferencesKey("sound_volume")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val VIBRATION_MS = intPreferencesKey("vibration_ms")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LIGHT_THEME_ID = stringPreferencesKey("light_theme_id")
        val DARK_THEME_ID = stringPreferencesKey("dark_theme_id")
        val CUSTOM_THEMES_JSON = stringPreferencesKey("custom_themes_json")
        val CUSTOM_LAYOUTS_JSON = stringPreferencesKey("custom_layouts_json")
        val CUSTOM_SYM_ROW_1 = stringPreferencesKey("custom_sym_row_1")
        val CUSTOM_SYM_ROW_2 = stringPreferencesKey("custom_sym_row_2")
        val RECENT_EMOJIS = stringPreferencesKey("recent_emojis")
        val SKIN_TONE = intPreferencesKey("skin_tone")
        val SHOW_INPUT_BAR = booleanPreferencesKey("show_input_bar")
        val PREDICT_WORDS = booleanPreferencesKey("predict_words")
        val PREDICT_SENTENCES = booleanPreferencesKey("predict_sentences")
        val LEARN_FROM_INPUT = booleanPreferencesKey("learn_from_input")
        val AI_MODEL_OPTION = stringPreferencesKey("ai_model_option")
        val CUSTOM_AI_BASE_URL = stringPreferencesKey("custom_ai_base_url")
        val CUSTOM_AI_MODEL = stringPreferencesKey("custom_ai_model")
        val CUSTOM_AI_API_KEY = stringPreferencesKey("custom_ai_api_key")
    }

    val settings: Flow<KeyboardSettings> = context.klavishaDataStore.data
        .catch { e ->
            if (e is IOException) {
                Log.e("SettingsRepository", "DataStore read failed, falling back to defaults", e)
                emit(emptyPreferences())
            } else {
                Log.e("SettingsRepository", "Unexpected DataStore error, falling back to defaults", e)
                emit(emptyPreferences())
            }
        }
        .map { prefs -> prefsToSettings(prefs) }

    private fun prefsToSettings(prefs: Preferences): KeyboardSettings {
        val enabled = prefs[Keys.ENABLED_LANGS]?.let { decodeStringList(it) }?.takeIf { it.isNotEmpty() }
            ?: listOf("RU", "EN")
        val customLayouts = prefs[Keys.CUSTOM_LAYOUTS_JSON]?.let { decodeLayouts(it) } ?: emptyList()
        val activeLang = prefs[Keys.ACTIVE_LANG]?.takeIf { code ->
            enabled.contains(code) || customLayouts.any { it.code == code }
        } ?: enabled.first()

        return KeyboardSettings(
            activeTab = prefs[Keys.ACTIVE_TAB]?.let { runCatching { KeyboardTab.valueOf(it) }.getOrNull() }
                ?: KeyboardTab.LETTERS,
            activeLanguageCode = activeLang,
            enabledLanguages = enabled,
            keyStyle = prefs[Keys.KEY_STYLE]?.let { runCatching { KeyStyle.valueOf(it) }.getOrNull() }
                ?: KeyStyle.RAISED,
            keyCornerRadiusDp = (prefs[Keys.CORNER_RADIUS] ?: 6f).coerceIn(0f, 14f),
            keyGapDp = (prefs[Keys.KEY_GAP] ?: 3f).coerceIn(1f, 6f),
            showHints = prefs[Keys.SHOW_HINTS] ?: true,
            showKeyPopup = prefs[Keys.SHOW_POPUP] ?: true,
            soundProfile = prefs[Keys.SOUND_PROFILE]?.let { runCatching { SoundProfile.valueOf(it) }.getOrNull() }
                ?: SoundProfile.SOFT_CLICK,
            soundVolume = (prefs[Keys.SOUND_VOLUME] ?: 0.65f).coerceIn(0f, 1f),
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            vibrationDurationMs = (prefs[Keys.VIBRATION_MS] ?: 14).coerceIn(5, 40),
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.SYSTEM,
            selectedLightThemeId = prefs[Keys.LIGHT_THEME_ID] ?: "light_classic",
            selectedDarkThemeId = prefs[Keys.DARK_THEME_ID] ?: "dark_classic",
            customThemes = prefs[Keys.CUSTOM_THEMES_JSON]?.let { decodeThemes(it) } ?: emptyList(),
            customLayouts = customLayouts,
            customSymbolRow1 = prefs[Keys.CUSTOM_SYM_ROW_1]?.let { decodeStringList(it) }?.takeIf { it.isNotEmpty() }
                ?: DEFAULT_CUSTOM_SYMBOL_ROW_1,
            customSymbolRow2 = prefs[Keys.CUSTOM_SYM_ROW_2]?.let { decodeStringList(it) }?.takeIf { it.isNotEmpty() }
                ?: DEFAULT_CUSTOM_SYMBOL_ROW_2,
            recentEmojis = prefs[Keys.RECENT_EMOJIS]?.let { decodeStringList(it) } ?: emptyList(),
            skinToneIndex = (prefs[Keys.SKIN_TONE] ?: 0).coerceIn(0, 5),
            showInputBar = prefs[Keys.SHOW_INPUT_BAR] ?: true,
            predictWords = prefs[Keys.PREDICT_WORDS] ?: true,
            predictSentences = prefs[Keys.PREDICT_SENTENCES] ?: true,
            learnFromInput = prefs[Keys.LEARN_FROM_INPUT] ?: true,
            aiModelOption = prefs[Keys.AI_MODEL_OPTION]?.let {
                runCatching { AiModelOption.valueOf(it) }.getOrNull()
            } ?: AiModelOption.GEMINI_FLASH_LITE,
            customAiBaseUrl = prefs[Keys.CUSTOM_AI_BASE_URL].orEmpty(),
            customAiModel = prefs[Keys.CUSTOM_AI_MODEL].orEmpty(),
            customAiApiKey = prefs[Keys.CUSTOM_AI_API_KEY].orEmpty()
        )
    }

    suspend fun update(block: (KeyboardSettings) -> KeyboardSettings) {
        try {
            context.klavishaDataStore.edit { prefs ->
                val current = prefsToSettings(prefs)
                val next = block(current)
                prefs[Keys.ACTIVE_TAB] = next.activeTab.name
                prefs[Keys.ACTIVE_LANG] = next.activeLanguageCode
                prefs[Keys.ENABLED_LANGS] = encodeStringList(next.enabledLanguages.ifEmpty { listOf("RU") })
                prefs[Keys.KEY_STYLE] = next.keyStyle.name
                prefs[Keys.CORNER_RADIUS] = next.keyCornerRadiusDp.coerceIn(0f, 14f)
                prefs[Keys.KEY_GAP] = next.keyGapDp.coerceIn(1f, 6f)
                prefs[Keys.SHOW_HINTS] = next.showHints
                prefs[Keys.SHOW_POPUP] = next.showKeyPopup
                prefs[Keys.SOUND_PROFILE] = next.soundProfile.name
                prefs[Keys.SOUND_VOLUME] = next.soundVolume.coerceIn(0f, 1f)
                prefs[Keys.VIBRATION_ENABLED] = next.vibrationEnabled
                prefs[Keys.VIBRATION_MS] = next.vibrationDurationMs.coerceIn(5, 40)
                prefs[Keys.THEME_MODE] = next.themeMode.name
                prefs[Keys.LIGHT_THEME_ID] = next.selectedLightThemeId
                prefs[Keys.DARK_THEME_ID] = next.selectedDarkThemeId
                prefs[Keys.CUSTOM_THEMES_JSON] = encodeThemes(next.customThemes)
                prefs[Keys.CUSTOM_LAYOUTS_JSON] = encodeLayouts(next.customLayouts)
                prefs[Keys.CUSTOM_SYM_ROW_1] = encodeStringList(next.customSymbolRow1)
                prefs[Keys.CUSTOM_SYM_ROW_2] = encodeStringList(next.customSymbolRow2)
                prefs[Keys.RECENT_EMOJIS] = encodeStringList(next.recentEmojis.take(36))
                prefs[Keys.SKIN_TONE] = next.skinToneIndex.coerceIn(0, 5)
                prefs[Keys.SHOW_INPUT_BAR] = next.showInputBar
                prefs[Keys.PREDICT_WORDS] = next.predictWords
                prefs[Keys.PREDICT_SENTENCES] = next.predictSentences
                prefs[Keys.LEARN_FROM_INPUT] = next.learnFromInput
                prefs[Keys.AI_MODEL_OPTION] = next.aiModelOption.name
                prefs[Keys.CUSTOM_AI_BASE_URL] = next.customAiBaseUrl.trim()
                prefs[Keys.CUSTOM_AI_MODEL] = next.customAiModel.trim()
                prefs[Keys.CUSTOM_AI_API_KEY] = next.customAiApiKey.trim()
            }
        } catch (e: Exception) {
            Log.e("SettingsRepository", "Failed to persist keyboard settings", e)
        }
    }

    suspend fun recordRecentEmoji(emoji: String) {
        update { s ->
            val updated = (listOf(emoji) + s.recentEmojis.filterNot { it == emoji }).take(36)
            s.copy(recentEmojis = updated)
        }
    }

    private fun encodeStringList(list: List<String>): String {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        return arr.toString()
    }

    private fun decodeStringList(json: String): List<String> = runCatching {
        val arr = JSONArray(json)
        List(arr.length()) { i -> arr.getString(i) }
    }.getOrDefault(emptyList())

    private fun encodeThemes(themes: List<KeyboardThemePalette>): String {
        val arr = JSONArray()
        themes.forEach { t ->
            arr.put(JSONObject().apply {
                put("id", t.id)
                put("name", t.name)
                put("isDark", t.isDark)
                put("chassis", t.chassisColor.toHexRgb())
                put("keyBg", t.keyBg.toHexRgb())
                put("modifierBg", t.modifierBg.toHexRgb())
                put("keyText", t.keyText.toHexRgb())
                put("accent", t.accent.toHexRgb())
            })
        }
        return arr.toString()
    }

    private fun decodeThemes(json: String): List<KeyboardThemePalette> = runCatching {
        val arr = JSONArray(json)
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val isDark = o.optBoolean("isDark", true)
            BuiltInThemes.buildCustomTheme(
                id = o.getString("id"),
                name = o.optString("name", "Моя тема"),
                isDark = isDark,
                chassisColor = BuiltInThemes.parseHexColor(o.optString("chassis"), if (isDark) Color(0xFF1A1E2E) else Color(0xFFE6EAF2)),
                keyBg = BuiltInThemes.parseHexColor(o.optString("keyBg"), if (isDark) Color(0xFF282F44) else Color.White),
                modifierBg = BuiltInThemes.parseHexColor(o.optString("modifierBg"), if (isDark) Color(0xFF202638) else Color(0xFFCBD4E3)),
                keyText = BuiltInThemes.parseHexColor(o.optString("keyText"), if (isDark) Color(0xFFEBF0FC) else Color(0xFF1A2233)),
                accent = BuiltInThemes.parseHexColor(o.optString("accent"), Color(0xFF4F46E5))
            )
        }
    }.getOrDefault(emptyList())

    private fun encodeLayouts(layouts: List<KeyboardLayoutDef>): String {
        val arr = JSONArray()
        layouts.forEach { l ->
            val rowsArr = JSONArray()
            l.rows.forEach { row ->
                val keysArr = JSONArray()
                row.forEach { key ->
                    keysArr.put(JSONObject().apply {
                        put("p", key.primary)
                        put("s", key.shift)
                        put("a", key.altGr)
                    })
                }
                rowsArr.put(keysArr)
            }
            arr.put(JSONObject().apply {
                put("code", l.code)
                put("name", l.name)
                put("nativeName", l.nativeName)
                put("isRtl", l.isRtl)
                put("rows", rowsArr)
            })
        }
        return arr.toString()
    }

    private fun decodeLayouts(json: String): List<KeyboardLayoutDef> = runCatching {
        val arr = JSONArray(json)
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val rowsArr = o.optJSONArray("rows") ?: return@mapNotNull null
            val rows = (0 until rowsArr.length()).mapNotNull { r ->
                val rowArr = rowsArr.optJSONArray(r) ?: return@mapNotNull null
                val keys = (0 until rowArr.length()).mapNotNull { k ->
                    val ko = rowArr.optJSONObject(k) ?: return@mapNotNull null
                    val p = ko.optString("p", "").ifEmpty { return@mapNotNull null }
                    KeyDef(
                        primary = p,
                        shift = ko.optString("s", ""),
                        altGr = ko.optString("a", "")
                    )
                }
                keys.takeIf { it.isNotEmpty() }
            }
            if (rows.isEmpty()) return@mapNotNull null
            val code = o.optString("code", "").ifEmpty { return@mapNotNull null }
            KeyboardLayoutDef(
                code = code,
                name = o.optString("name", "Custom"),
                nativeName = o.optString("nativeName", "Своя"),
                isRtl = o.optBoolean("isRtl", false),
                isCustom = true,
                rows = rows
            )
        }
    }.getOrDefault(emptyList())
}
