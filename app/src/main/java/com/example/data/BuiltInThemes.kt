package com.example.data

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb

object BuiltInThemes {
    val lightThemes: List<KeyboardThemePalette> = listOf(
        KeyboardThemePalette(
            id = "light_classic",
            name = "Светлая классика",
            isDark = false,
            chassisColor = Color(0xFFE5E9F2),
            surfaceColor = Color(0xFFD8DFEC),
            keyBg = Color(0xFFFFFFFF),
            keyText = Color(0xFF172033),
            modifierBg = Color(0xFFC9D2E3),
            modifierText = Color(0xFF1F2B44),
            accent = Color(0xFF3949AB),
            accentText = Color(0xFFFFFFFF),
            borderColor = Color(0xFFB3BFD4),
            hintText = Color(0xFF637089),
            activeLed = Color(0xFF00A878),
            hoverBg = Color(0xFFEFF3FC),
            activeBg = Color(0xFFD4DEFA),
            shadowColor = Color(0xFF9AA7BE)
        ),
        KeyboardThemePalette(
            id = "warm_paper",
            name = "Тёплая бумага",
            isDark = false,
            chassisColor = Color(0xFFEDE6DA),
            surfaceColor = Color(0xFFE0D7C7),
            keyBg = Color(0xFFFFFCF6),
            keyText = Color(0xFF2B231A),
            modifierBg = Color(0xFFD6CBB7),
            modifierText = Color(0xFF3A2F22),
            accent = Color(0xFFB25D2A),
            accentText = Color(0xFFFFFFFF),
            borderColor = Color(0xFFC4B69E),
            hintText = Color(0xFF7B6D59),
            activeLed = Color(0xFF2E8B57),
            hoverBg = Color(0xFFF6EFE2),
            activeBg = Color(0xFFE8DAC2),
            shadowColor = Color(0xFFB0A188)
        ),
        KeyboardThemePalette(
            id = "nordic_ice",
            name = "Северный лёд",
            isDark = false,
            chassisColor = Color(0xFFDFECF5),
            surfaceColor = Color(0xFFCCE0EE),
            keyBg = Color(0xFFF7FBFF),
            keyText = Color(0xFF0F293A),
            modifierBg = Color(0xFFBCD4E6),
            modifierText = Color(0xFF17384F),
            accent = Color(0xFF0277BD),
            accentText = Color(0xFFFFFFFF),
            borderColor = Color(0xFF9ABBD2),
            hintText = Color(0xFF4F728A),
            activeLed = Color(0xFF009688),
            hoverBg = Color(0xFFE6F2FA),
            activeBg = Color(0xFFC5DFF2),
            shadowColor = Color(0xFF8AA8BE)
        )
    )

    val darkThemes: List<KeyboardThemePalette> = listOf(
        KeyboardThemePalette(
            id = "dark_classic",
            name = "Тёмная классика",
            isDark = true,
            chassisColor = Color(0xFF141824),
            surfaceColor = Color(0xFF1B2030),
            keyBg = Color(0xFF262D42),
            keyText = Color(0xFFEAF0FC),
            modifierBg = Color(0xFF1E2436),
            modifierText = Color(0xFFB8C4E0),
            accent = Color(0xFF5C6BC0),
            accentText = Color(0xFFFFFFFF),
            borderColor = Color(0xFF363F5C),
            hintText = Color(0xFF8795B5),
            activeLed = Color(0xFF34D399),
            hoverBg = Color(0xFF313A54),
            activeBg = Color(0xFF3F4C6E),
            shadowColor = Color(0xFF090C14)
        ),
        KeyboardThemePalette(
            id = "graphite",
            name = "Графит",
            isDark = true,
            chassisColor = Color(0xFF18191C),
            surfaceColor = Color(0xFF202226),
            keyBg = Color(0xFF2E3136),
            keyText = Color(0xFFECEFF4),
            modifierBg = Color(0xFF24272B),
            modifierText = Color(0xFFBDC3CC),
            accent = Color(0xFF3B82F6),
            accentText = Color(0xFFFFFFFF),
            borderColor = Color(0xFF42464D),
            hintText = Color(0xFF9096A0),
            activeLed = Color(0xFF4ADE80),
            hoverBg = Color(0xFF3A3E45),
            activeBg = Color(0xFF4A505A),
            shadowColor = Color(0xFF0B0C0E)
        ),
        KeyboardThemePalette(
            id = "midnight",
            name = "Полночь",
            isDark = true,
            chassisColor = Color(0xFF0A0D1A),
            surfaceColor = Color(0xFF0F1528),
            keyBg = Color(0xFF17203A),
            keyText = Color(0xFFE3ECFF),
            modifierBg = Color(0xFF11192E),
            modifierText = Color(0xFFA7B8DE),
            accent = Color(0xFF38BDF8),
            accentText = Color(0xFF071A29),
            borderColor = Color(0xFF263459),
            hintText = Color(0xFF7488B5),
            activeLed = Color(0xFF22D3EE),
            hoverBg = Color(0xFF202D50),
            activeBg = Color(0xFF2B3D6B),
            shadowColor = Color(0xFF03050A)
        ),
        KeyboardThemePalette(
            id = "dark_sage",
            name = "Тёмный шалфей",
            isDark = true,
            chassisColor = Color(0xFF121A17),
            surfaceColor = Color(0xFF192420),
            keyBg = Color(0xFF23322C),
            keyText = Color(0xFFE6F2EC),
            modifierBg = Color(0xFF1B2722),
            modifierText = Color(0xFFAFC7BB),
            accent = Color(0xFF4EA885),
            accentText = Color(0xFF081F15),
            borderColor = Color(0xFF33473F),
            hintText = Color(0xFF7FA090),
            activeLed = Color(0xFF6EE7B7),
            hoverBg = Color(0xFF2D4039),
            activeBg = Color(0xFF395248),
            shadowColor = Color(0xFF080D0B)
        )
    )

    val allBuiltIn: List<KeyboardThemePalette> = lightThemes + darkThemes

    fun resolve(settings: KeyboardSettings, isSystemDark: Boolean): KeyboardThemePalette {
        val useDark = when (settings.themeMode) {
            ThemeMode.SYSTEM -> isSystemDark
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }
        val pool = allBuiltIn + settings.customThemes
        val targetId = if (useDark) settings.selectedDarkThemeId else settings.selectedLightThemeId
        return pool.firstOrNull { it.id == targetId }
            ?: if (useDark) darkThemes.first() else lightThemes.first()
    }

    /**
     * Auto-computes contrasting hover, active, border, shadow, hint, and accentText shades
     * for user-created custom themes.
     */
    fun buildCustomTheme(
        id: String,
        name: String,
        isDark: Boolean,
        chassisColor: Color,
        keyBg: Color,
        modifierBg: Color,
        keyText: Color,
        accent: Color
    ): KeyboardThemePalette {
        val mixTarget = if (isDark) Color.White else Color.Black
        val shadowMix = Color.Black
        val surfaceColor = lerp(chassisColor, keyBg, 0.22f)
        val borderColor = lerp(keyBg, mixTarget, if (isDark) 0.16f else 0.18f)
        val hoverBg = lerp(keyBg, mixTarget, if (isDark) 0.12f else 0.06f)
        val activeBg = lerp(keyBg, accent, 0.28f)
        val shadowColor = lerp(chassisColor, shadowMix, if (isDark) 0.55f else 0.26f)
        val hintText = lerp(keyText, keyBg, 0.42f)
        val modifierText = lerp(keyText, modifierBg, 0.12f)
        val accentText = if (accent.luminance() > 0.48f) Color(0xFF101520) else Color.White
        val activeLed = if (isDark) Color(0xFF34D399) else Color(0xFF00966B)
        return KeyboardThemePalette(
            id = id,
            name = name.ifBlank { "Моя тема" },
            isDark = isDark,
            isCustom = true,
            chassisColor = chassisColor,
            surfaceColor = surfaceColor,
            keyBg = keyBg,
            keyText = keyText,
            modifierBg = modifierBg,
            modifierText = modifierText,
            accent = accent,
            accentText = accentText,
            borderColor = borderColor,
            hintText = hintText,
            activeLed = activeLed,
            hoverBg = hoverBg,
            activeBg = activeBg,
            shadowColor = shadowColor
        )
    }

    fun Color.toHexRgb(): String {
        val argb = toArgb() and 0xFFFFFF
        return String.format("#%06X", argb)
    }

    fun parseHexColor(raw: String, fallback: Color): Color {
        val clean = raw.trim().removePrefix("#")
        val value = clean.toLongOrNull(16) ?: return fallback
        return when (clean.length) {
            6 -> Color((0xFF000000L or value).toInt())
            8 -> Color(value.toInt())
            else -> fallback
        }
    }
}
