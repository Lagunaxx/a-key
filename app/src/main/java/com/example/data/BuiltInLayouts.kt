package com.example.data

private fun k(primary: String, shift: String = "", altGr: String = "", w: Float = 1f): KeyDef {
    val autoShift = if (shift.isEmpty() && primary.length == 1 && primary[0].isLetter()) {
        primary.uppercase()
    } else {
        shift
    }
    return KeyDef(primary = primary, shift = autoShift, altGr = altGr, widthWeight = w)
}

object BuiltInLayouts {
    val allBuiltIn: List<KeyboardLayoutDef> = listOf(
        KeyboardLayoutDef(
            code = "RU",
            name = "Русский",
            nativeName = "ЙЦУКЕН",
            rows = listOf(
                listOf(k("ё", "Ё"), k("1", "!"), k("2", "\"", "@"), k("3", "№"), k("4", ";"), k("5", "%"), k("6", ":"), k("7", "?"), k("8", "*"), k("9", "("), k("0", ")"), k("-", "_")),
                listOf(k("й"), k("ц"), k("у"), k("к"), k("е"), k("н"), k("г"), k("ш"), k("щ"), k("з"), k("х"), k("ъ")),
                listOf(k("ф"), k("ы"), k("в"), k("а"), k("п"), k("р"), k("о"), k("л"), k("д"), k("ж"), k("э")),
                listOf(k("я"), k("ч"), k("с"), k("м"), k("и"), k("т"), k("ь"), k("б"), k("ю"), k(".", ","), k("@", "#"))
            )
        ),
        KeyboardLayoutDef(
            code = "EN",
            name = "English",
            nativeName = "QWERTY",
            rows = listOf(
                listOf(k("1", "!", "¡"), k("2", "@", "²"), k("3", "#", "³"), k("4", "$", "€"), k("5", "%", "‰"), k("6", "^", "¬"), k("7", "&", "½"), k("8", "*", "•"), k("9", "(", "«"), k("0", ")", "»"), k("-", "_", "—"), k("=", "+", "≠")),
                listOf(k("q", "Q", "°"), k("w"), k("e", "E", "€"), k("r", "R", "®"), k("t", "T", "™"), k("y"), k("u"), k("i"), k("o"), k("p"), k("[", "{"), k("]", "}")),
                listOf(k("a"), k("s", "S", "ß"), k("d"), k("f"), k("g"), k("h"), k("j"), k("k"), k("l"), k(";", ":"), k("'", "\"")),
                listOf(k("z"), k("x"), k("c", "C", "©"), k("v"), k("b"), k("n"), k("m"), k(",", "<"), k(".", ">"), k("/", "?"))
            )
        ),
        KeyboardLayoutDef(
            code = "DE",
            name = "Deutsch",
            nativeName = "QWERTZ",
            rows = listOf(
                listOf(k("1", "!"), k("2", "\""), k("3", "§"), k("4", "$"), k("5", "%"), k("6", "&"), k("7", "/"), k("8", "("), k("9", ")"), k("0", "="), k("ß", "?"), k("'", "`")),
                listOf(k("q", "Q", "@"), k("w"), k("e", "E", "€"), k("r"), k("t"), k("z"), k("u"), k("i"), k("o"), k("p"), k("ü"), k("+", "*")),
                listOf(k("a"), k("s"), k("d"), k("f"), k("g"), k("h"), k("j"), k("k"), k("l"), k("ö"), k("ä")),
                listOf(k("y"), k("x"), k("c"), k("v"), k("b"), k("n"), k("m", "M", "µ"), k(",", ";"), k(".", ":"), k("-", "_"))
            )
        ),
        KeyboardLayoutDef(
            code = "FR",
            name = "Français",
            nativeName = "AZERTY",
            rows = listOf(
                listOf(k("1", "&"), k("2", "é", "~"), k("3", "\"", "#"), k("4", "'", "{"), k("5", "(", "["), k("6", "-", "|"), k("7", "è", "`"), k("8", "_", "\\"), k("9", "ç", "^"), k("0", "à", "@"), k(")", "°", "]"), k("=", "+", "}")),
                listOf(k("a"), k("z"), k("e", "E", "€"), k("r"), k("t"), k("y"), k("u"), k("i"), k("o"), k("p"), k("^", "¨"), k("$", "£")),
                listOf(k("q"), k("s"), k("d"), k("f"), k("g"), k("h"), k("j"), k("k"), k("l"), k("m"), k("ù", "%")),
                listOf(k("w"), k("x"), k("c"), k("v"), k("b"), k("n"), k(",", "?"), k(";", "."), k(":", "/"), k("!", "§"))
            )
        ),
        KeyboardLayoutDef(
            code = "ES",
            name = "Español",
            nativeName = "QWERTY",
            rows = listOf(
                listOf(k("1", "!"), k("2", "\"", "@"), k("3", "·"), k("4", "$"), k("5", "%"), k("6", "&"), k("7", "/"), k("8", "("), k("9", ")"), k("0", "="), k("'", "?"), k("¡", "¿")),
                listOf(k("q"), k("w"), k("e", "E", "€"), k("r"), k("t"), k("y"), k("u"), k("i"), k("o"), k("p"), k("`", "^"), k("+", "*")),
                listOf(k("a"), k("s"), k("d"), k("f"), k("g"), k("h"), k("j"), k("k"), k("l"), k("ñ"), k("ç")),
                listOf(k("z"), k("x"), k("c"), k("v"), k("b"), k("n"), k("m"), k(",", ";"), k(".", ":"), k("-", "_"), k("@", "#"))
            )
        ),
        KeyboardLayoutDef(
            code = "IT",
            name = "Italiano",
            nativeName = "QWERTY",
            rows = listOf(
                listOf(k("1", "!"), k("2", "\""), k("3", "£"), k("4", "$"), k("5", "%"), k("6", "&"), k("7", "/"), k("8", "("), k("9", ")"), k("0", "="), k("'", "?"), k("ì", "^")),
                listOf(k("q"), k("w"), k("e", "E", "€"), k("r"), k("t"), k("y"), k("u"), k("i"), k("o"), k("p"), k("è", "é", "["), k("+", "*", "]")),
                listOf(k("a"), k("s"), k("d"), k("f"), k("g"), k("h"), k("j"), k("k"), k("l"), k("ò", "ç", "@"), k("à", "°", "#")),
                listOf(k("z"), k("x"), k("c"), k("v"), k("b"), k("n"), k("m"), k(",", ";"), k(".", ":"), k("-", "_"))
            )
        ),
        KeyboardLayoutDef(
            code = "PT",
            name = "Português",
            nativeName = "QWERTY",
            rows = listOf(
                listOf(k("1", "!"), k("2", "\"", "@"), k("3", "#"), k("4", "$"), k("5", "%"), k("6", "&"), k("7", "/"), k("8", "("), k("9", ")"), k("0", "="), k("'", "?"), k("«", "»")),
                listOf(k("q"), k("w"), k("e", "E", "€"), k("r"), k("t"), k("y"), k("u"), k("i"), k("o"), k("p"), k("+", "*"), k("´", "`")),
                listOf(k("a"), k("s"), k("d"), k("f"), k("g"), k("h"), k("j"), k("k"), k("l"), k("ç"), k("º", "ª")),
                listOf(k("z"), k("x"), k("c"), k("v"), k("b"), k("n"), k("m"), k(",", ";"), k(".", ":"), k("-", "_"), k("@", "#"))
            )
        ),
        KeyboardLayoutDef(
            code = "PL",
            name = "Polski",
            nativeName = "QWERTY",
            rows = listOf(
                listOf(k("1", "!"), k("2", "@"), k("3", "#"), k("4", "$"), k("5", "%"), k("6", "^"), k("7", "&"), k("8", "*"), k("9", "("), k("0", ")"), k("-", "_"), k("=", "+")),
                listOf(k("q"), k("w"), k("e", "E", "ę"), k("r"), k("t"), k("y"), k("u", "U", "€"), k("i"), k("o", "O", "ó"), k("p"), k("[", "{"), k("]", "}")),
                listOf(k("a", "A", "ą"), k("s", "S", "ś"), k("d"), k("f"), k("g"), k("h"), k("j"), k("k"), k("l", "L", "ł"), k(";", ":"), k("'", "\"")),
                listOf(k("z", "Z", "ż"), k("x", "X", "ź"), k("c", "C", "ć"), k("v"), k("b"), k("n", "N", "ń"), k("m"), k(",", "<"), k(".", ">"), k("/", "?"))
            )
        ),
        KeyboardLayoutDef(
            code = "UK",
            name = "Українська",
            nativeName = "ЙЦУКЕН",
            rows = listOf(
                listOf(k("'", "₴"), k("1", "!"), k("2", "\"", "@"), k("3", "№"), k("4", ";"), k("5", "%"), k("6", ":"), k("7", "?"), k("8", "*"), k("9", "("), k("0", ")"), k("-", "_")),
                listOf(k("й"), k("ц"), k("у"), k("к"), k("е"), k("н"), k("г", "Г", "ґ"), k("ш"), k("щ"), k("з"), k("х"), k("ї")),
                listOf(k("ф"), k("і"), k("в"), k("а"), k("п"), k("р"), k("о"), k("л"), k("д"), k("ж"), k("є")),
                listOf(k("я"), k("ч"), k("с"), k("м"), k("и"), k("т"), k("ь"), k("б"), k("ю"), k(".", ","), k("@", "#"))
            )
        ),
        KeyboardLayoutDef(
            code = "TR",
            name = "Türkçe",
            nativeName = "QWERTY",
            rows = listOf(
                listOf(k("1", "!"), k("2", "'"), k("3", "^"), k("4", "+"), k("5", "%"), k("6", "&"), k("7", "/"), k("8", "("), k("9", ")"), k("0", "="), k("*", "?"), k("-", "_")),
                listOf(k("q", "Q", "@"), k("w"), k("e", "E", "€"), k("r"), k("t"), k("y"), k("u"), k("ı"), k("o"), k("p"), k("ğ"), k("ü")),
                listOf(k("a"), k("s"), k("d"), k("f"), k("g"), k("h"), k("j"), k("k"), k("l"), k("ş"), k("i")),
                listOf(k("z"), k("x"), k("c"), k("v"), k("b"), k("n"), k("m"), k("ö"), k("ç"), k(".", ":"))
            )
        ),
        KeyboardLayoutDef(
            code = "EL",
            name = "Ελληνικά",
            nativeName = "QWERTY",
            rows = listOf(
                listOf(k("1", "!"), k("2", "@"), k("3", "#"), k("4", "$"), k("5", "%"), k("6", "^"), k("7", "&"), k("8", "*"), k("9", "("), k("0", ")"), k("-", "_"), k("=", "+")),
                listOf(k(";", ":"), k("ς"), k("ε", "Ε", "€"), k("ρ"), k("τ"), k("υ"), k("θ"), k("ι"), k("ο"), k("π"), k("[", "{"), k("]", "}")),
                listOf(k("α"), k("σ"), k("δ"), k("φ"), k("γ"), k("η"), k("ξ"), k("κ"), k("λ"), k("΄", "¨"), k("'", "\"")),
                listOf(k("ζ"), k("χ"), k("ψ"), k("ω"), k("β"), k("ν"), k("μ"), k(",", "<"), k(".", ">"), k("/", "?"))
            )
        ),
        KeyboardLayoutDef(
            code = "AR",
            name = "العربية",
            nativeName = "RTL",
            isRtl = true,
            rows = listOf(
                listOf(k("ذ", "ّ"), k("1", "!"), k("2", "@"), k("3", "#"), k("4", "$"), k("5", "%"), k("6", "^"), k("7", "&"), k("8", "*"), k("9", "("), k("0", ")"), k("-", "_")),
                listOf(k("ض", "َ"), k("ص", "ً"), k("ث", "ُ"), k("ق", "ٌ"), k("ف", "ﻹ"), k("غ", "إ"), k("ع", "‘"), k("ه", "÷"), k("خ", "×"), k("ح", "؛"), k("ج", "<"), k("د", ">")),
                listOf(k("ش", "ِ"), k("س", "ٍ"), k("ي", "]"), k("ب", "["), k("ل", "ﻷ"), k("ا", "أ"), k("ت", "ـ"), k("ن", "،"), k("م", "/"), k("ك", ":"), k("ط", "\"")),
                listOf(k("ئ", "~"), k("ء", "ْ"), k("ؤ", "}"), k("ر", "{"), k("لا", "ﻵ"), k("ى", "آ"), k("ة", "’"), k("و", ","), k("ز", "."), k("ظ", "؟"))
            )
        )
    )

    fun allWithCustom(customLayouts: List<KeyboardLayoutDef>): List<KeyboardLayoutDef> =
        allBuiltIn + customLayouts

    fun findByCode(code: String, customLayouts: List<KeyboardLayoutDef>): KeyboardLayoutDef {
        return allWithCustom(customLayouts).firstOrNull { it.code == code } ?: allBuiltIn.first()
    }
}
