package com.example.data

/**
 * Provides curated long-press alternate characters for keyboard letter, digit,
 * and punctuation keys across all built-in and custom layouts.
 */
object AlternateCharsCatalog {

    private const val MAX_ALTERNATES = 8

    private val digitAndPunctuationMap: Map<String, List<String>> = mapOf(
        "1" to listOf("!", "¹", "½", "⅓", "¼", "¡"),
        "2" to listOf("\"", "@", "²", "⅔"),
        "3" to listOf("№", "#", "³", "¾", "§"),
        "4" to listOf(";", "$", "€", "£", "₽", "¢", "¤"),
        "5" to listOf("%", "‰", "½", "⅚"),
        "6" to listOf(":", "^", "¬", "⁶"),
        "7" to listOf("?", "&", "¿", "⅞"),
        "8" to listOf("*", "•", "×", "∞", "★"),
        "9" to listOf("(", "[", "{", "«", "‹"),
        "0" to listOf(")", "]", "}", "»", "›", "°", "∅"),
        "-" to listOf("_", "—", "–", "±", "−"),
        "=" to listOf("+", "≠", "≈", "≤", "≥", "≡"),
        "." to listOf(",", "?", "!", ":", ";", "…", "·"),
        "," to listOf(".", ";", ":", "«", "»", "„", "“"),
        "@" to listOf("#", "№", "&", "_", "."),
        "/" to listOf("\\", "|", "÷", "⁄"),
        "'" to listOf("\"", "`", "’", "‘", "«", "»"),
        "\"" to listOf("'", "«", "»", "„", "“", "”"),
        ";" to listOf(":", ",", ".", "!", "?"),
        ":" to listOf(";", ".", "…"),
        "?" to listOf("!", "¿", "…"),
        "!" to listOf("?", "¡", "‼"),
        "(" to listOf("[", "{", "«", "<"),
        ")" to listOf("]", "}", "»", ">"),
        "[" to listOf("{", "(", "«", "<"),
        "]" to listOf("}", ")", "»", ">"),
        "+" to listOf("±", "×", "÷", "≠", "≈")
    )

    private val cyrillicMap: Map<String, List<String>> = mapOf(
        "а" to listOf("а́", "@", "ä", "á", "à"),
        "б" to listOf("«", "»", "„"),
        "в" to listOf("√", "ў"),
        "г" to listOf("ґ", "ғ"),
        "д" to listOf("ђ", "°"),
        "е" to listOf("ё", "э", "є", "е́", "€"),
        "ё" to listOf("е", "э", "є"),
        "ж" to listOf("җ"),
        "з" to listOf("ҙ"),
        "и" to listOf("й", "і", "ї", "и́"),
        "й" to listOf("и", "і", "ї"),
        "і" to listOf("ї", "и", "й", "ы"),
        "ї" to listOf("і", "и", "й"),
        "к" to listOf("қ", "ќ"),
        "л" to listOf("љ", "£"),
        "м" to listOf("µ", "—"),
        "н" to listOf("ң", "њ"),
        "о" to listOf("о́", "ö", "ó", "ò", "ø"),
        "п" to listOf("π", "¶"),
        "р" to listOf("₽", "®"),
        "с" to listOf("ҫ", "§", "$", "©"),
        "т" to listOf("™", "†"),
        "у" to listOf("у́", "ў", "ü", "ú", "ù"),
        "ф" to listOf("£", "φ"),
        "х" to listOf("ҳ", "×"),
        "ц" to listOf("¢", "щ"),
        "ч" to listOf("ҷ"),
        "ш" to listOf("щ"),
        "щ" to listOf("ш"),
        "ъ" to listOf("ь"),
        "ы" to listOf("ы́", "і"),
        "ь" to listOf("ъ"),
        "э" to listOf("э́", "є", "ё", "€"),
        "є" to listOf("э", "е", "ё"),
        "ю" to listOf("ю́"),
        "я" to listOf("я́")
    )

    private val latinMap: Map<String, List<String>> = mapOf(
        "a" to listOf("à", "á", "â", "ã", "ä", "å", "æ", "ą"),
        "c" to listOf("ç", "ć", "č", "©", "¢"),
        "d" to listOf("ď", "ð", "đ"),
        "e" to listOf("è", "é", "ê", "ë", "ē", "ę", "ě", "€"),
        "g" to listOf("ğ", "ģ"),
        "i" to listOf("ì", "í", "î", "ï", "ī", "ı"),
        "l" to listOf("ł", "ĺ", "ľ", "£"),
        "m" to listOf("µ"),
        "n" to listOf("ñ", "ń", "ň"),
        "o" to listOf("ò", "ó", "ô", "õ", "ö", "ø", "œ"),
        "p" to listOf("π", "¶"),
        "q" to listOf("°", "@"),
        "r" to listOf("ř", "®", "₽"),
        "s" to listOf("ß", "ś", "š", "ş", "$", "§"),
        "t" to listOf("ť", "þ", "™"),
        "u" to listOf("ù", "ú", "û", "ü", "ū", "ů"),
        "x" to listOf("×"),
        "y" to listOf("ý", "ÿ", "¥"),
        "z" to listOf("ž", "ź", "ż")
    )

    private val greekMap: Map<String, List<String>> = mapOf(
        "α" to listOf("ά", "ὰ", "ᾶ"),
        "ε" to listOf("έ", "€"),
        "η" to listOf("ή"),
        "ι" to listOf("ί", "ϊ", "ΐ"),
        "ο" to listOf("ό"),
        "σ" to listOf("ς"),
        "ς" to listOf("σ"),
        "υ" to listOf("ύ", "ϋ", "ΰ"),
        "ω" to listOf("ώ")
    )

    private val arabicMap: Map<String, List<String>> = mapOf(
        "ا" to listOf("أ", "إ", "آ", "ٱ"),
        "و" to listOf("ؤ"),
        "ي" to listOf("ى", "ئ"),
        "ه" to listOf("ة"),
        "ت" to listOf("ة"),
        "ل" to listOf("لا", "لأ", "لإ", "لآ"),
        "ء" to listOf("أ", "إ", "ؤ", "ئ")
    )

    /**
     * Resolves the ordered list of long-press alternate characters for [def].
     * Index 0 is always the default selected item (matches [hintText] when present).
     */
    fun forKey(
        def: KeyDef,
        layoutCode: String,
        modifiers: ModifierState,
        isUpper: Boolean,
        mainChar: String,
        hintText: String
    ): List<String> {
        val result = LinkedHashSet<String>()

        fun addCandidate(raw: String, applyCase: Boolean = false) {
            if (raw.isEmpty()) return
            val value = if (applyCase && isUpper && raw.all { it.isLetter() || it.code in 0x0300..0x036F }) {
                raw.uppercase()
            } else {
                raw
            }
            if (value.isNotEmpty() && value != mainChar) {
                result.add(value)
            }
        }

        // 1. Always put the visible corner hint first so hold-and-release matches it.
        if (hintText.isNotEmpty()) {
            addCandidate(hintText, applyCase = false)
        }

        // 2. Include explicit AltGr and Shift values from the layout definition.
        if (def.altGr.isNotEmpty()) {
            addCandidate(def.altGr, applyCase = false)
        }
        val primaryIsLetter = def.primary.isNotEmpty() && def.primary.all(Char::isLetter)
        if (!modifiers.altGr && def.shift.isNotEmpty() && !primaryIsLetter) {
            addCandidate(def.shift, applyCase = false)
        }
        if (modifiers.altGr && def.primary.isNotEmpty()) {
            addCandidate(if (isUpper && def.shift.isNotEmpty()) def.shift else def.primary, applyCase = false)
        }

        // 3. Add curated extras for the base character (or primary key).
        val lookupKey = def.primary.lowercase()
        val curated = when {
            digitAndPunctuationMap.containsKey(lookupKey) -> digitAndPunctuationMap[lookupKey]
            layoutCode == "EL" -> greekMap[lookupKey] ?: latinMap[lookupKey]
            layoutCode == "AR" -> arabicMap[lookupKey] ?: digitAndPunctuationMap[lookupKey]
            else -> cyrillicMap[lookupKey] ?: latinMap[lookupKey] ?: greekMap[lookupKey]
        }
        curated?.forEach { extra ->
            addCandidate(extra, applyCase = primaryIsLetter)
        }

        // 4. For letters with Shift/AltGr where no extras matched, offer the opposite case if useful.
        if (result.isEmpty() && primaryIsLetter && def.shift.isNotEmpty() && def.shift != mainChar) {
            addCandidate(def.shift, applyCase = false)
        }

        return result.take(MAX_ALTERNATES)
    }
}
