package com.example.data

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.BuiltInThemes.toHexRgb
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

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
    }

    val settings: Flow<KeyboardSettings> = context.klavishaDataStore.data.map { prefs ->
        val enabled = prefs[Keys.ENABLED_LANGS]?.let { decodeStringList(it) }?.takeIf { it.isNotEmpty() }
            ?: listOf("RU", "EN")
        val customLayouts = prefs[Keys.CUSTOM_LAYOUTS_JSON]?.let { decodeLayouts(it) } ?: emptyList()
        val activeLang = prefs[Keys.ACTIVE_LANG]?.takeIf { code ->
            enabled.contains(code) || customLayouts.any { it.code == code }
        } ?: enabled.first()

        KeyboardSettings(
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
            skinToneIndex = (prefs[Keys.SKIN_TONE] ?: 0).coerceIn(0, 5)
        )
    }

    suspend fun update(block: (KeyboardSettings) -> KeyboardSettings) {
        context.klavishaDataStore.edit { prefs ->
            val currentEnabled = prefs[Keys.ENABLED_LANGS]?.let { decodeStringList(it) }?.takeIf { it.isNotEmpty() }
                ?: listOf("RU", "EN")
            val current = KeyboardSettings(
                activeTab = prefs[Keys.ACTIVE_TAB]?.let { runCatching { KeyboardTab.valueOf(it) }.getOrNull() }
                    ?: KeyboardTab.LETTERS,
                activeLanguageCode = prefs[Keys.ACTIVE_LANG] ?: currentEnabled.first(),
                enabledLanguages = currentEnabled,
                keyStyle = prefs[Keys.KEY_STYLE]?.let { runCatching { KeyStyle.valueOf(it) }.getOrNull() }
                    ?: KeyStyle.RAISED,
                keyCornerRadiusDp = prefs[Keys.CORNER_RADIUS] ?: 6f,
                keyGapDp = prefs[Keys.KEY_GAP] ?: 3f,
                showHints = prefs[Keys.SHOW_HINTS] ?: true,
                showKeyPopup = prefs[Keys.SHOW_POPUP] ?: true,
                soundProfile = prefs[Keys.SOUND_PROFILE]?.let { runCatching { SoundProfile.valueOf(it) }.getOrNull() }
                    ?: SoundProfile.SOFT_CLICK,
                soundVolume = prefs[Keys.SOUND_VOLUME] ?: 0.65f,
                vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
                vibrationDurationMs = prefs[Keys.VIBRATION_MS] ?: 14,
                themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                    ?: ThemeMode.SYSTEM,
                selectedLightThemeId = prefs[Keys.LIGHT_THEME_ID] ?: "light_classic",
                selectedDarkThemeId = prefs[Keys.DARK_THEME_ID] ?: "dark_classic",
                customThemes = prefs[Keys.CUSTOM_THEMES_JSON]?.let { decodeThemes(it) } ?: emptyList(),
                customLayouts = prefs[Keys.CUSTOM_LAYOUTS_JSON]?.let { decodeLayouts(it) } ?: emptyList(),
                customSymbolRow1 = prefs[Keys.CUSTOM_SYM_ROW_1]?.let { decodeStringList(it) }?.takeIf { it.isNotEmpty() }
                    ?: DEFAULT_CUSTOM_SYMBOL_ROW_1,
                customSymbolRow2 = prefs[Keys.CUSTOM_SYM_ROW_2]?.let { decodeStringList(it) }?.takeIf { it.isNotEmpty() }
                    ?: DEFAULT_CUSTOM_SYMBOL_ROW_2,
                recentEmojis = prefs[Keys.RECENT_EMOJIS]?.let { decodeStringList(it) } ?: emptyList(),
                skinToneIndex = prefs[Keys.SKIN_TONE] ?: 0
            )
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
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val rowsArr = o.getJSONArray("rows")
            val rows = List(rowsArr.length()) { r ->
                val rowArr = rowsArr.getJSONArray(r)
                List(rowArr.length()) { k ->
                    val ko = rowArr.getJSONObject(k)
                    KeyDef(
                        primary = ko.getString("p"),
                        shift = ko.optString("s", ""),
                        altGr = ko.optString("a", "")
                    )
                }
            }
            KeyboardLayoutDef(
                code = o.getString("code"),
                name = o.optString("name", "Custom"),
                nativeName = o.optString("nativeName", "Своя"),
                isRtl = o.optBoolean("isRtl", false),
                isCustom = true,
                rows = rows
            )
        }
    }.getOrDefault(emptyList())
}
