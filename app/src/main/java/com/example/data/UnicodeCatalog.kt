package com.example.data

data class UnicodeEntry(
    val glyph: String,
    val nameRu: String,
    val keywords: String,
    val blockId: String,
    val htmlEntity: String = ""
) {
    val codePoint: Int = glyph.codePointAt(0)
    val hexCode: String = String.format("U+%04X", codePoint)
    val decCode: String = codePoint.toString()
    val effectiveHtmlEntity: String = htmlEntity.ifEmpty { "&#$codePoint;" }
}

data class UnicodeBlock(
    val id: String,
    val title: String
)

data class SymbolPreset(
    val id: String,
    val title: String,
    val row1: List<String>,
    val row2: List<String>
)

object UnicodeCatalog {
    val frequentRows: List<List<String>> = listOf(
        listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
        listOf("!", "?", "@", "#", "№", "$", "€", "₽", "%", "&"),
        listOf("(", ")", "[", "]", "{", "}", "<", ">", "/", "\\"),
        listOf("-", "—", "_", "+", "=", "*", ":", ";", "\"", "'"),
        listOf("«", "»", "…", "•", "°", "±", "×", "÷", "←", "→")
    )

    val customPresets: List<SymbolPreset> = listOf(
        SymbolPreset(
            id = "default",
            title = "Базовый",
            row1 = DEFAULT_CUSTOM_SYMBOL_ROW_1,
            row2 = DEFAULT_CUSTOM_SYMBOL_ROW_2
        ),
        SymbolPreset(
            id = "box",
            title = "Псевдографика",
            row1 = listOf("─", "│", "┌", "┐", "└", "┘", "├", "┤", "┬", "┴"),
            row2 = listOf("┼", "═", "║", "╔", "╗", "╚", "╝", "░", "▓", "█")
        ),
        SymbolPreset(
            id = "science",
            title = "Научные",
            row1 = listOf("∑", "∏", "∫", "√", "∂", "∇", "∆", "∞", "≈", "≠"),
            row2 = listOf("≤", "≥", "±", "×", "÷", "≡", "∝", "∠", "⊥", "∥")
        ),
        SymbolPreset(
            id = "logic",
            title = "Логика",
            row1 = listOf("∀", "∃", "∄", "∈", "∉", "∅", "⊂", "⊃", "⊆", "∪"),
            row2 = listOf("∩", "∧", "∨", "¬", "⇒", "⇔", "⇐", "∴", "∵", "ℕ")
        ),
        SymbolPreset(
            id = "greek",
            title = "Греческий",
            row1 = listOf("α", "β", "γ", "δ", "ε", "θ", "λ", "μ", "π", "σ"),
            row2 = listOf("τ", "φ", "ψ", "ω", "Δ", "Θ", "Λ", "Σ", "Φ", "Ω")
        ),
        SymbolPreset(
            id = "currency",
            title = "Валюты",
            row1 = listOf("₽", "$", "€", "£", "¥", "₴", "₸", "₺", "₹", "₩"),
            row2 = listOf("₿", "¢", "₪", "₫", "₱", "¤", "ƒ", "%", "‰", "№")
        ),
        SymbolPreset(
            id = "scripts",
            title = "Индексы и дроби",
            row1 = listOf("⁰", "¹", "²", "³", "⁴", "⁵", "ⁿ", "⁺", "⁻", "°"),
            row2 = listOf("₀", "₁", "₂", "₃", "₄", "½", "⅓", "⅔", "¼", "¾")
        ),
        SymbolPreset(
            id = "tech",
            title = "Клавиши",
            row1 = listOf("⌘", "⌥", "⌃", "⇧", "⌫", "⌦", "⏎", "⎋", "␣", "⇥"),
            row2 = listOf("⌀", "⌂", "⌛", "⌨", "←", "↑", "→", "↓", "↔", "↕")
        ),
        SymbolPreset(
            id = "typo",
            title = "Типографика",
            row1 = listOf("«", "»", "„", "“", "”", "‚", "‘", "’", "‹", "›"),
            row2 = listOf("§", "¶", "†", "‡", "№", "…", "—", "–", "·", "•")
        ),
        SymbolPreset(
            id = "geom",
            title = "Геометрия",
            row1 = listOf("■", "□", "▪", "●", "○", "◉", "◆", "◇", "▲", "▼"),
            row2 = listOf("△", "▽", "◀", "▶", "✓", "✗", "★", "☆", "♥", "⚠")
        )
    )

    val blocks: List<UnicodeBlock> = listOf(
        UnicodeBlock("popular", "Популярные"),
        UnicodeBlock("currency", "Валюты"),
        UnicodeBlock("math", "Математика"),
        UnicodeBlock("arrows", "Стрелки"),
        UnicodeBlock("typo", "Типографика"),
        UnicodeBlock("greek", "Греческий"),
        UnicodeBlock("geom", "Геометрия"),
        UnicodeBlock("box", "Псевдографика"),
        UnicodeBlock("signs", "Знаки и символы"),
        UnicodeBlock("picto", "Пиктограммы"),
        UnicodeBlock("tech", "Технические"),
        UnicodeBlock("scripts", "Индексы и дроби"),
        UnicodeBlock("latin_ext", "Латиница расш."),
        UnicodeBlock("cyrillic", "Кириллица")
    )

    val entries: List<UnicodeEntry> by lazy { buildEntries() }

    fun search(blockId: String?, query: String): List<UnicodeEntry> {
        val trimmed = query.trim()
        val source = if (trimmed.isEmpty() && blockId != null) {
            entries.filter { it.blockId == blockId }
        } else {
            entries
        }
        if (trimmed.isEmpty()) return source

        val q = trimmed.lowercase()
        val hexCandidate = q
            .removePrefix("u+")
            .removePrefix("0x")
            .takeIf { it.length in 2..6 && it.all { c -> c in '0'..'9' || c in 'a'..'f' } }
            ?.toIntOrNull(16)
        val decCandidate = q.takeIf { it.length in 2..7 && it.all { c -> c.isDigit() } }?.toIntOrNull()

        return source.filter { entry ->
            entry.glyph == trimmed ||
                entry.nameRu.lowercase().contains(q) ||
                entry.keywords.lowercase().contains(q) ||
                entry.hexCode.lowercase().contains(q) ||
                entry.effectiveHtmlEntity.lowercase().contains(q) ||
                entry.decCode == q ||
                (hexCandidate != null && entry.codePoint == hexCandidate) ||
                (decCandidate != null && entry.codePoint == decCandidate)
        }
    }

    private fun e(glyph: String, nameRu: String, kw: String, block: String, html: String = "") =
        UnicodeEntry(glyph, nameRu, kw, block, html)

    private fun buildEntries(): List<UnicodeEntry> = listOf(
        // Популярные
        e("№", "Знак номера", "number numero номер", "popular", "&numero;"),
        e("©", "Знак авторского права", "copyright copy копирайт", "popular", "&copy;"),
        e("®", "Зарегистрированный товарный знак", "registered trademark", "popular", "&reg;"),
        e("™", "Товарный знак", "trademark tm", "popular", "&trade;"),
        e("°", "Знак градуса", "degree градус температура", "popular", "&deg;"),
        e("§", "Параграф", "section paragraph параграф", "popular", "&sect;"),
        e("¶", "Знак абзаца", "pilcrow paragraph абзац", "popular", "&para;"),
        e("•", "Маркер списка", "bullet dot точка маркер", "popular", "&bull;"),
        e("…", "Многоточие", "ellipsis dots многоточие", "popular", "&hellip;"),
        e("—", "Длинное тире", "em dash тире", "popular", "&mdash;"),
        e("–", "Среднее тире", "en dash дефис диапазон", "popular", "&ndash;"),
        e("«", "Левая кавычка-ёлочка", "guillemet quote кавычка", "popular", "&laquo;"),
        e("»", "Правая кавычка-ёлочка", "guillemet quote кавычка", "popular", "&raquo;"),
        e("±", "Плюс-минус", "plus minus", "popular", "&plusmn;"),
        e("×", "Умножение", "multiply times крест умножить", "popular", "&times;"),
        e("÷", "Деление", "divide division делить", "popular", "&divide;"),
        e("≠", "Не равно", "not equal", "popular", "&ne;"),
        e("≈", "Примерно равно", "approx almost", "popular", "&asymp;"),
        e("≤", "Меньше или равно", "less equal", "popular", "&le;"),
        e("≥", "Больше или равно", "greater equal", "popular", "&ge;"),
        e("∞", "Бесконечность", "infinity", "popular", "&infin;"),
        e("✓", "Галочка", "check ok done верно", "popular", "&#10003;"),
        e("✗", "Крестик", "cross cancel no нет", "popular", "&#10007;"),
        e("★", "Чёрная звезда", "star rating звезда", "popular", "&starf;"),
        e("☆", "Белая звезда", "star outline звезда", "popular", "&star;"),
        e("♥", "Сердце", "heart love любовь", "popular", "&hearts;"),
        e("♪", "Нота восьмая", "music note музыка", "popular", "&#9834;"),
        e("♫", "Две ноты", "music notes музыка", "popular", "&#9835;"),

        // Валюты
        e("₽", "Российский рубль", "ruble rub рубль россия", "currency", "&#8381;"),
        e("$", "Доллар", "dollar usd доллар", "currency", "$"),
        e("€", "Евро", "euro eur евро", "currency", "&euro;"),
        e("£", "Фунт стерлингов", "pound gbp фунт", "currency", "&pound;"),
        e("¥", "Иена / юань", "yen yuan jpy cny", "currency", "&yen;"),
        e("₴", "Украинская гривна", "hryvnia uah гривна", "currency", "&#8372;"),
        e("₸", "Казахстанский тенге", "tenge kzt тенге", "currency", "&#8376;"),
        e("₺", "Турецкая лира", "lira try лира", "currency", "&#8378;"),
        e("₹", "Индийская рупия", "rupee inr рупия", "currency", "&#8377;"),
        e("₩", "Корейская вона", "won krw вона", "currency", "&#8361;"),
        e("₿", "Биткоин", "bitcoin btc крипто", "currency", "&#8383;"),
        e("¢", "Цент", "cent цент", "currency", "&cent;"),
        e("₪", "Шекель", "shekel ils шекель", "currency", "&#8362;"),
        e("₫", "Вьетнамский донг", "dong vnd", "currency", "&#8363;"),
        e("₱", "Песо", "peso php", "currency", "&#8369;"),
        e("CHF", "Франк (текст)", "franc swiss швейцарский", "currency", "CHF"),
        e("¤", "Знак валюты", "currency generic валюта", "currency", "&curren;"),
        e("ƒ", "Флорин / гульден", "florin guilder", "currency", "&fnof;"),

        // Математика
        e("∑", "Сумма", "sum sigma summation сумма", "math", "&sum;"),
        e("∏", "Произведение", "product prod произведение", "math", "&prod;"),
        e("∫", "Интеграл", "integral интеграл", "math", "&int;"),
        e("∬", "Двойной интеграл", "double integral", "math", "&#8748;"),
        e("∮", "Контурный интеграл", "contour integral", "math", "&#8750;"),
        e("√", "Квадратный корень", "sqrt root корень", "math", "&radic;"),
        e("∛", "Кубический корень", "cube root", "math", "&#8731;"),
        e("∂", "Частная производная", "partial derivative", "math", "&part;"),
        e("∇", "Набла / градиент", "nabla grad gradient", "math", "&nabla;"),
        e("∆", "Приращение / дельта", "delta increment", "math", "&#8710;"),
        e("∀", "Для всех", "for all quantifier", "math", "&forall;"),
        e("∃", "Существует", "exists quantifier", "math", "&exist;"),
        e("∄", "Не существует", "not exists", "math", "&#8708;"),
        e("∈", "Принадлежит", "in element of", "math", "&isin;"),
        e("∉", "Не принадлежит", "not in", "math", "&notin;"),
        e("∅", "Пустое множество", "empty set null", "math", "&empty;"),
        e("⊂", "Подмножество", "subset", "math", "&sub;"),
        e("⊃", "Надмножество", "superset", "math", "&sup;"),
        e("⊆", "Подмножество или равно", "subset equal", "math", "&sube;"),
        e("∪", "Объединение", "union", "math", "&cup;"),
        e("∩", "Пересечение", "intersection", "math", "&cap;"),
        e("∧", "Логическое И", "and conjunction", "math", "&and;"),
        e("∨", "Логическое ИЛИ", "or disjunction", "math", "&or;"),
        e("¬", "Отрицание", "not negation", "math", "&not;"),
        e("≡", "Тождественно равно", "identical equiv", "math", "&equiv;"),
        e("∝", "Пропорционально", "proportional", "math", "&prop;"),
        e("∠", "Угол", "angle угол", "math", "&ang;"),
        e("⊥", "Перпендикулярно", "perp perpendicular", "math", "&perp;"),
        e("∥", "Параллельно", "parallel", "math", "&#8741;"),
        e("∴", "Следовательно", "therefore", "math", "&there4;"),
        e("∵", "Потому что", "because", "math", "&#8757;"),
        e("ℕ", "Натуральные числа", "natural numbers", "math", "&#8469;"),
        e("ℤ", "Целые числа", "integers", "math", "&#8484;"),
        e("ℚ", "Рациональные числа", "rationals", "math", "&#8474;"),
        e("ℝ", "Вещественные числа", "real numbers", "math", "&#8477;"),
        e("ℂ", "Комплексные числа", "complex numbers", "math", "&#8450;"),

        // Стрелки
        e("←", "Стрелка влево", "left arrow влево", "arrows", "&larr;"),
        e("↑", "Стрелка вверх", "up arrow вверх", "arrows", "&uarr;"),
        e("→", "Стрелка вправо", "right arrow вправо", "arrows", "&rarr;"),
        e("↓", "Стрелка вниз", "down arrow вниз", "arrows", "&darr;"),
        e("↔", "Двунаправленная гор.", "left right arrow", "arrows", "&harr;"),
        e("↕", "Двунаправленная верт.", "up down arrow", "arrows", "&#8597;"),
        e("↖", "Стрелка вверх-влево", "north west arrow", "arrows", "&#8598;"),
        e("↗", "Стрелка вверх-вправо", "north east arrow", "arrows", "&#8599;"),
        e("↘", "Стрелка вниз-вправо", "south east arrow", "arrows", "&#8600;"),
        e("↙", "Стрелка вниз-влево", "south west arrow", "arrows", "&#8601;"),
        e("⇐", "Двойная влево", "double left implied", "arrows", "&lArr;"),
        e("⇒", "Двойная вправо (следует)", "double right implies", "arrows", "&rArr;"),
        e("⇑", "Двойная вверх", "double up", "arrows", "&uArr;"),
        e("⇓", "Двойная вниз", "double down", "arrows", "&dArr;"),
        e("⇔", "Эквивалентно", "iff double left right", "arrows", "&hArr;"),
        e("↺", "Против часовой", "counterclockwise undo", "arrows", "&#8634;"),
        e("↻", "По часовой", "clockwise redo refresh", "arrows", "&#8635;"),
        e("↵", "Возврат каретки", "enter return newline", "arrows", "&crarr;"),
        e("⇥", "Табуляция", "tab forward", "arrows", "&#8677;"),
        e("⇤", "Обратная табуляция", "backtab", "arrows", "&#8676;"),
        e("➔", "Жирная вправо", "heavy right arrow", "arrows", "&#10132;"),
        e("➜", "Контурная вправо", "round arrow right", "arrows", "&#10140;"),

        // Типографика
        e("„", "Нижняя открывающая", "low quote лапки", "typo", "&bdquo;"),
        e("“", "Верхняя открывающая", "left double quote", "typo", "&ldquo;"),
        e("”", "Верхняя закрывающая", "right double quote", "typo", "&rdquo;"),
        e("‚", "Одинарная нижняя", "single low quote", "typo", "&sbquo;"),
        e("‘", "Одинарная левая", "left single quote", "typo", "&lsquo;"),
        e("’", "Апостроф типографский", "right single apostrophe", "typo", "&rsquo;"),
        e("‹", "Одинарная ёлочка лев.", "single guillemet", "typo", "&lsaquo;"),
        e("›", "Одинарная ёлочка прав.", "single guillemet", "typo", "&rsaquo;"),
        e("†", "Крестик (сноска)", "dagger сноска", "typo", "&dagger;"),
        e("‡", "Двойной крестик", "double dagger", "typo", "&Dagger;"),
        e("‰", "Промилле", "permille промилле", "typo", "&permil;"),
        e("‱", "Базисный пункт", "basis point", "typo", "&#8241;"),
        e("′", "Штрих / минуты", "prime minute foot", "typo", "&prime;"),
        e("″", "Двойной штрих / секунды", "double prime inch", "typo", "&Prime;"),
        e("‧", "Точка переноса", "hyphenation point", "typo", "&#8231;"),
        e("·", "Средняя точка", "middle dot интерпункт", "typo", "&middot;"),
        e("※", "Знак ссылки", "reference mark", "typo", "&#8251;"),
        e("⁂", "Астеризм", "asterism", "typo", "&#8258;"),
        e("‽", "Интерробанг", "interrobang", "typo", "&#8253;"),
        e("¡", "Перевёрнутый воскл.", "inverted exclamation", "typo", "&iexcl;"),
        e("¿", "Перевёрнутый вопрос", "inverted question", "typo", "&iquest;"),

        // Греческий
        e("α", "Альфа", "alpha альфа", "greek", "&alpha;"),
        e("β", "Бета", "beta бета", "greek", "&beta;"),
        e("γ", "Гамма", "gamma гамма", "greek", "&gamma;"),
        e("δ", "Дельта", "delta дельта", "greek", "&delta;"),
        e("ε", "Эпсилон", "epsilon эпсилон", "greek", "&epsilon;"),
        e("ζ", "Дзета", "zeta дзета", "greek", "&zeta;"),
        e("η", "Эта", "eta эта", "greek", "&eta;"),
        e("θ", "Тета", "theta тета", "greek", "&theta;"),
        e("λ", "Лямбда", "lambda лямбда", "greek", "&lambda;"),
        e("μ", "Мю (микро)", "mu micro микро", "greek", "&mu;"),
        e("ν", "Ню", "nu ню", "greek", "&nu;"),
        e("ξ", "Кси", "xi кси", "greek", "&xi;"),
        e("π", "Пи", "pi пи число", "greek", "&pi;"),
        e("ρ", "Ро", "rho ро", "greek", "&rho;"),
        e("σ", "Сигма", "sigma сигма", "greek", "&sigma;"),
        e("τ", "Тау", "tau тау", "greek", "&tau;"),
        e("φ", "Фи", "phi фи", "greek", "&phi;"),
        e("χ", "Хи", "chi хи", "greek", "&chi;"),
        e("ψ", "Пси", "psi пси", "greek", "&psi;"),
        e("ω", "Омега", "omega омега", "greek", "&omega;"),
        e("Δ", "Дельта заглавная", "Delta capital", "greek", "&Delta;"),
        e("Θ", "Тета заглавная", "Theta capital", "greek", "&Theta;"),
        e("Λ", "Лямбда заглавная", "Lambda capital", "greek", "&Lambda;"),
        e("Σ", "Сигма заглавная", "Sigma capital", "greek", "&Sigma;"),
        e("Φ", "Фи заглавная", "Phi capital", "greek", "&Phi;"),
        e("Ψ", "Пси заглавная", "Psi capital", "greek", "&Psi;"),
        e("Ω", "Омега (Ом)", "Omega ohm ом", "greek", "&Omega;"),

        // Геометрия
        e("■", "Чёрный квадрат", "square black box", "geom", "&#9632;"),
        e("□", "Белый квадрат", "square white empty", "geom", "&#9633;"),
        e("▪", "Малый квадрат", "small square", "geom", "&#9642;"),
        e("●", "Чёрный круг", "circle filled dot", "geom", "&#9679;"),
        e("○", "Белый круг", "circle hollow ring", "geom", "&#9675;"),
        e("◉", "Круг с точкой", "fisheye radio", "geom", "&#9673;"),
        e("◆", "Чёрный ромб", "diamond black", "geom", "&#9670;"),
        e("◇", "Белый ромб", "diamond white", "geom", "&#9671;"),
        e("▲", "Треугольник вверх", "triangle up", "geom", "&#9650;"),
        e("△", "Контурный вверх", "triangle up hollow", "geom", "&#9651;"),
        e("▼", "Треугольник вниз", "triangle down", "geom", "&#9660;"),
        e("▽", "Контурный вниз", "triangle down hollow", "geom", "&#9661;"),
        e("◀", "Треугольник влево", "triangle left", "geom", "&#9664;"),
        e("▶", "Треугольник вправо", "triangle right play", "geom", "&#9654;"),
        e("⬟", "Пятиугольник", "pentagon", "geom", "&#11039;"),
        e("⬢", "Шестиугольник", "hexagon", "geom", "&#11042;"),

        // Псевдографика
        e("─", "Горизонтальная линия", "box horizontal line", "box", "&#9472;"),
        e("│", "Вертикальная линия", "box vertical line", "box", "&#9474;"),
        e("┌", "Угол верх-лево", "box corner top left", "box", "&#9484;"),
        e("┐", "Угол верх-право", "box corner top right", "box", "&#9488;"),
        e("└", "Угол низ-лево", "box corner bottom left", "box", "&#9492;"),
        e("┘", "Угол низ-право", "box corner bottom right", "box", "&#9496;"),
        e("├", "Т-образный лев.", "box tee left", "box", "&#9500;"),
        e("┤", "Т-образный прав.", "box tee right", "box", "&#9508;"),
        e("┬", "Т-образный верх", "box tee top", "box", "&#9516;"),
        e("┴", "Т-образный низ", "box tee bottom", "box", "&#9524;"),
        e("┼", "Перекрестие", "box cross plus", "box", "&#9532;"),
        e("═", "Двойная гориз.", "double horizontal", "box", "&#9552;"),
        e("║", "Двойная верт.", "double vertical", "box", "&#9553;"),
        e("╔", "Двойной верх-лево", "double corner tl", "box", "&#9556;"),
        e("╗", "Двойной верх-право", "double corner tr", "box", "&#9559;"),
        e("╚", "Двойной низ-лево", "double corner bl", "box", "&#9562;"),
        e("╝", "Двойной низ-право", "double corner br", "box", "&#9565;"),
        e("░", "Лёгкая штриховка", "light shade block", "box", "&#9617;"),
        e("▒", "Средняя штриховка", "medium shade block", "box", "&#9618;"),
        e("▓", "Тёмная штриховка", "dark shade block", "box", "&#9619;"),
        e("█", "Полный блок", "full block solid", "box", "&#9608;"),

        // Знаки и символы
        e("♠", "Пики", "spades card карты", "signs", "&spades;"),
        e("♣", "Трефы", "clubs card карты", "signs", "&clubs;"),
        e("♦", "Бубны", "diamonds card карты", "signs", "&diams;"),
        e("♡", "Контурное сердце", "heart outline", "signs", "&#9825;"),
        e("♪", "Нота", "note music", "signs", "&#9834;"),
        e("♭", "Бемоль", "flat music", "signs", "&#9837;"),
        e("♯", "Диез", "sharp music", "signs", "&#9839;"),
        e("♀", "Женский знак", "female venus", "signs", "&#9792;"),
        e("♂", "Мужской знак", "male mars", "signs", "&#9794;"),
        e("☯", "Инь-ян", "yin yang harmony", "signs", "&#9775;"),
        e("☮", "Мир (пацифик)", "peace sign", "signs", "&#9774;"),
        e("☣", "Биоопасность", "biohazard", "signs", "&#9763;"),
        e("☢", "Радиация", "radioactive", "signs", "&#9762;"),
        e("⚠", "Внимание", "warning alert", "signs", "&#9888;"),
        e("♻", "Переработка", "recycle eco", "signs", "&#9851;"),
        e("⚜", "Лилия", "fleur de lis", "signs", "&#9884;"),

        // Пиктограммы
        e("☀", "Солнце", "sun weather", "picto", "&#9728;"),
        e("☁", "Облако", "cloud weather", "picto", "&#9729;"),
        e("☂", "Зонт", "umbrella rain", "picto", "&#9730;"),
        e("☃", "Снеговик", "snowman winter", "picto", "&#9731;"),
        e("❄", "Снежинка", "snowflake snow", "picto", "&#10052;"),
        e("☎", "Телефон", "phone call", "picto", "&#9742;"),
        e("✉", "Конверт / почта", "mail envelope email", "picto", "&#9993;"),
        e("✎", "Карандаш", "pencil edit", "picto", "&#9998;"),
        e("✂", "Ножницы", "scissors cut", "picto", "&#9986;"),
        e("✈", "Самолёт", "plane flight", "picto", "&#9992;"),
        e("☕", "Кофе", "coffee cup", "picto", "&#9749;"),
        e("⚑", "Флаг", "flag mark", "picto", "&#9873;"),
        e("⚙", "Шестерёнка", "gear settings", "picto", "&#9881;"),
        e("⚓", "Якорь", "anchor sea", "picto", "&#9875;"),
        e("⚡", "Молния", "lightning bolt power", "picto", "&#9889;"),
        e("☘", "Трилистник", "shamrock clover", "picto", "&#9752;"),

        // Технические
        e("⌘", "Command (Mac)", "command cmd mac key", "tech", "&#8984;"),
        e("⌥", "Option / Alt", "option alt mac", "tech", "&#8997;"),
        e("⌃", "Control", "ctrl control caret", "tech", "&#8963;"),
        e("⇧", "Shift", "shift arrow", "tech", "&#8679;"),
        e("⌫", "Backspace", "backspace delete", "tech", "&#9003;"),
        e("⌦", "Delete", "delete forward", "tech", "&#8998;"),
        e("⏎", "Return / Enter", "enter return", "tech", "&#9166;"),
        e("⎋", "Escape", "esc escape", "tech", "&#9099;"),
        e("␣", "Пробел (знак)", "space symbol", "tech", "&#9251;"),
        e("⌀", "Диаметр", "diameter", "tech", "&#8960;"),
        e("⌂", "Домой", "home house", "tech", "&#8962;"),
        e("⌛", "Песочные часы", "hourglass wait", "tech", "&#8987;"),
        e("⌨", "Клавиатура", "keyboard", "tech", "&#9000;"),
        e("⏏", "Извлечь", "eject", "tech", "&#9167;"),
        e("⏭", "Следующий трек", "next track", "tech", "&#9197;"),
        e("⏮", "Предыдущий трек", "prev track", "tech", "&#9198;"),

        // Индексы и дроби
        e("⁰", "Верхний 0", "sup zero superscript", "scripts", "&#8304;"),
        e("¹", "Верхний 1", "sup one superscript", "scripts", "&sup1;"),
        e("²", "Квадрат ²", "sup two squared", "scripts", "&sup2;"),
        e("³", "Куб ³", "sup three cubed", "scripts", "&sup3;"),
        e("⁴", "Верхний 4", "sup four", "scripts", "&#8308;"),
        e("⁵", "Верхний 5", "sup five", "scripts", "&#8309;"),
        e("ⁿ", "Степень n", "sup n power", "scripts", "&#8319;"),
        e("⁺", "Верхний плюс", "sup plus", "scripts", "&#8314;"),
        e("⁻", "Верхний минус", "sup minus", "scripts", "&#8315;"),
        e("₀", "Нижний 0", "sub zero subscript", "scripts", "&#8320;"),
        e("₁", "Нижний 1", "sub one subscript", "scripts", "&#8321;"),
        e("₂", "Нижний 2", "sub two h2o", "scripts", "&#8322;"),
        e("₃", "Нижний 3", "sub three", "scripts", "&#8323;"),
        e("₄", "Нижний 4", "sub four", "scripts", "&#8324;"),
        e("½", "Одна вторая", "half 1/2", "scripts", "&frac12;"),
        e("⅓", "Одна треть", "third 1/3", "scripts", "&#8531;"),
        e("⅔", "Две трети", "two thirds 2/3", "scripts", "&#8532;"),
        e("¼", "Одна четверть", "quarter 1/4", "scripts", "&frac14;"),
        e("¾", "Три четверти", "three quarters 3/4", "scripts", "&frac34;"),
        e("⅕", "Одна пятая", "fifth 1/5", "scripts", "&#8533;"),
        e("⅛", "Одна восьмая", "eighth 1/8", "scripts", "&#8539;"),

        // Латиница расш.
        e("é", "e с акутом", "e acute french", "latin_ext", "&eacute;"),
        e("è", "e с грависом", "e grave french", "latin_ext", "&egrave;"),
        e("ê", "e с циркумфлексом", "e circumflex", "latin_ext", "&ecirc;"),
        e("ë", "e с умляутом", "e diaeresis", "latin_ext", "&euml;"),
        e("à", "a с грависом", "a grave", "latin_ext", "&agrave;"),
        e("ä", "a с умляутом", "a umlaut german", "latin_ext", "&auml;"),
        e("ö", "o с умляутом", "o umlaut german", "latin_ext", "&ouml;"),
        e("ü", "u с умляутом", "u umlaut german", "latin_ext", "&uuml;"),
        e("ß", "Эсцет", "sharp s eszett german", "latin_ext", "&szlig;"),
        e("ç", "c с седилью", "c cedilla french turkish", "latin_ext", "&ccedil;"),
        e("ñ", "n с тильдой", "n tilde spanish", "latin_ext", "&ntilde;"),
        e("ø", "o перечёркнутая", "o stroke nordic", "latin_ext", "&oslash;"),
        e("å", "a с кружком", "a ring swedish", "latin_ext", "&aring;"),
        e("æ", "Лигатура æ", "ae ligature", "latin_ext", "&aelig;"),
        e("œ", "Лигатура œ", "oe ligature", "latin_ext", "&oelig;"),
        e("ł", "Польская ł", "l stroke polish", "latin_ext", "&#322;"),
        e("ą", "Польская ą", "a ogonek polish", "latin_ext", "&#261;"),
        e("ę", "Польская ę", "e ogonek polish", "latin_ext", "&#281;"),
        e("ć", "Польская ć", "c acute polish", "latin_ext", "&#263;"),
        e("ś", "Польская ś", "s acute polish", "latin_ext", "&#347;"),
        e("ż", "Польская ż", "z dot polish", "latin_ext", "&#380;"),
        e("ğ", "Турецкая ğ", "g breve turkish", "latin_ext", "&#287;"),
        e("ş", "Турецкая ş", "s cedilla turkish", "latin_ext", "&#351;"),
        e("ı", "Турецкая ı без точки", "dotless i turkish", "latin_ext", "&#305;"),

        // Кириллица
        e("Ё", "Заглавная Ё", "yo ё", "cyrillic", "&#1025;"),
        e("ё", "Строчная ё", "yo ё", "cyrillic", "&#1105;"),
        e("Ї", "Украинская Ї", "yi ї", "cyrillic", "&#1031;"),
        e("ї", "Украинская ї", "yi ї", "cyrillic", "&#1111;"),
        e("І", "Украинская/белор. І", "i і", "cyrillic", "&#1030;"),
        e("і", "Украинская/белор. і", "i і", "cyrillic", "&#1110;"),
        e("Є", "Украинская Є", "ye є", "cyrillic", "&#1028;"),
        e("є", "Украинская є", "ye є", "cyrillic", "&#1108;"),
        e("Ґ", "Украинская Ґ", "g hard ґ", "cyrillic", "&#1168;"),
        e("ґ", "Украинская ґ", "g hard ґ", "cyrillic", "&#1169;"),
        e("Ў", "Белорусская Ў", "short u ў", "cyrillic", "&#1038;"),
        e("ў", "Белорусская ў", "short u ў", "cyrillic", "&#1118;"),
        e("Ә", "Казахская Ә", "schwa ә", "cyrillic", "&#1240;"),
        e("ә", "Казахская ә", "schwa ә", "cyrillic", "&#1241;"),
        e("Ғ", "Казахская Ғ", "gh ғ", "cyrillic", "&#1170;"),
        e("Қ", "Казахская Қ", "q қ", "cyrillic", "&#1178;"),
        e("Ң", "Казахская Ң", "ng ң", "cyrillic", "&#1186;"),
        e("Ө", "Казахская Ө", "oe ө", "cyrillic", "&#1256;"),
        e("Ұ", "Казахская Ұ", "u bar ұ", "cyrillic", "&#1200;"),
        e("Ү", "Казахская Ү", "ue ү", "cyrillic", "&#1198;"),
        e("Һ", "Казахская Һ", "h һ", "cyrillic", "&#1210;"),
        e("Ѣ", "Ять (дореформ.)", "yat old russian", "cyrillic", "&#1122;"),
        e("ѣ", "Ять строчная", "yat old russian", "cyrillic", "&#1123;"),
        e("Ѳ", "Фита", "fita old russian", "cyrillic", "&#1138;"),
        e("Ѵ", "Ижица", "izhitsa old russian", "cyrillic", "&#1140;")
    )
}
