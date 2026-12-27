package com.example.data

import androidx.compose.ui.graphics.Color

data class EmojiEntry(
    val emoji: String,
    val nameRu: String,
    val keywords: String,
    val categoryId: String,
    val supportsSkinTone: Boolean = false
)

data class EmojiCategory(
    val id: String,
    val icon: String,
    val title: String
)

data class SkinToneOption(
    val modifier: String,
    val previewColor: Color,
    val title: String
)

object EmojiCatalog {
    val skinTones: List<SkinToneOption> = listOf(
        SkinToneOption("", Color(0xFFFFD54F), "По умолчанию"),
        SkinToneOption("\uD83C\uDFFB", Color(0xFFFAD7C3), "Светлый"),
        SkinToneOption("\uD83C\uDFFC", Color(0xFFE5BE9E), "Светло-средний"),
        SkinToneOption("\uD83C\uDFFD", Color(0xFFC8986E), "Средний"),
        SkinToneOption("\uD83C\uDFFE", Color(0xFF9C6944), "Смуглый"),
        SkinToneOption("\uD83C\uDFFF", Color(0xFF633E24), "Тёмный")
    )

    val categories: List<EmojiCategory> = listOf(
        EmojiCategory("recent", "🕘", "Частые"),
        EmojiCategory("smileys", "😀", "Смайлы"),
        EmojiCategory("gestures", "👋", "Жесты"),
        EmojiCategory("nature", "🌿", "Природа"),
        EmojiCategory("food", "🍕", "Еда"),
        EmojiCategory("places", "🏙", "Места"),
        EmojiCategory("activity", "⚽", "Досуг"),
        EmojiCategory("objects", "💡", "Предметы"),
        EmojiCategory("symbols", "❤️", "Символы"),
        EmojiCategory("flags", "🏳️", "Флаги")
    )

    val entries: List<EmojiEntry> by lazy { buildEntries() }

    fun applySkinTone(entry: EmojiEntry, skinToneIndex: Int): String {
        if (!entry.supportsSkinTone || skinToneIndex !in 1..5) return entry.emoji
        val modifier = skinTones[skinToneIndex].modifier
        val base = entry.emoji.replace("\uFE0F", "")
        return "$base$modifier"
    }

    fun search(query: String): List<EmojiEntry> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return entries
        return entries.filter {
            it.nameRu.lowercase().contains(q) ||
                it.keywords.lowercase().contains(q) ||
                it.emoji == q
        }
    }

    fun byCategory(categoryId: String, recent: List<String>): List<EmojiEntry> {
        if (categoryId == "recent") {
            if (recent.isEmpty()) return emptyList()
            val byChar = entries.associateBy { it.emoji }
            return recent.map { glyph ->
                byChar[glyph] ?: EmojiEntry(glyph, "Недавний эмодзи", "", "recent")
            }
        }
        return entries.filter { it.categoryId == categoryId }
    }

    private fun e(glyph: String, name: String, kw: String, cat: String, tone: Boolean = false) =
        EmojiEntry(glyph, name, kw, cat, tone)

    private fun buildEntries(): List<EmojiEntry> = listOf(
        // Смайлы
        e("😀", "Широкая улыбка", "smile happy grin улыбка радость", "smileys"),
        e("😁", "Сияющая улыбка", "grin happy laugh радость смех", "smileys"),
        e("😂", "Смех до слёз", "lol laugh tears смех слезы", "smileys"),
        e("🤣", "Катаюсь со смеху", "rofl laugh смех", "smileys"),
        e("😊", "Тёплая улыбка", "blush smile warm милый", "smileys"),
        e("😇", "Ангел", "angel halo нимб", "smileys"),
        e("🙂", "Лёгкая улыбка", "slight smile ок", "smileys"),
        e("😉", "Подмигивание", "wink подмиг", "smileys"),
        e("😍", "Влюблённый", "love heart eyes любовь", "smileys"),
        e("🥰", "Умиление с сердечками", "love adore cute любовь", "smileys"),
        e("😘", "Воздушный поцелуй", "kiss поцелуй", "smileys"),
        e("😋", "Вкусно", "yum tasty вкусно", "smileys"),
        e("😛", "Показывает язык", "tongue язык", "smileys"),
        e("😜", "Подмигивает с языком", "wink tongue шутка", "smileys"),
        e("🤪", "Безумное лицо", "crazy goofy сумасшедший", "smileys"),
        e("😎", "В очках (крутой)", "cool sunglasses крутой очки", "smileys"),
        e("🤩", "Звёзды в глазах", "star amazed восторг", "smileys"),
        e("🥳", "Праздник", "party celebrate вечеринка", "smileys"),
        e("🤔", "Задумчивый", "think hmm думаю", "smileys"),
        e("🤨", "Скептический", "raised eyebrow сомнение", "smileys"),
        e("😐", "Нейтральное лицо", "neutral pokerface", "smileys"),
        e("😶", "Без рта", "silent quiet тишина", "smileys"),
        e("😏", "Ухмылка", "smirk ухмылка", "smileys"),
        e("😒", "Недовольный", "unamused bored скучно", "smileys"),
        e("🙄", "Закатывает глаза", "eye roll устал", "smileys"),
        e("😌", "Облегчение", "relieved calm покой", "smileys"),
        e("😴", "Сонный", "sleep zzz спать", "smileys"),
        e("😷", "В маске", "mask sick маска", "smileys"),
        e("🤒", "С температурой", "fever thermometer болен", "smileys"),
        e("🤯", "Взрыв мозга", "mind blown шок", "smileys"),
        e("😳", "Смущение / шок", "flushed blush шок", "smileys"),
        e("🥺", "Умоляющие глаза", "pleading puppy пожалуйста", "smileys"),
        e("😢", "Грусть со слезой", "cry sad слеза грусть", "smileys"),
        e("😭", "Громко плачет", "sob cry плач", "smileys"),
        e("😤", "Фыркает", "steam angry злость", "smileys"),
        e("😠", "Злой", "angry mad злой", "smileys"),
        e("🤬", "Ругается", "cursing swear злой", "smileys"),
        e("😱", "Крик ужаса", "scream fear ужас", "smileys"),
        e("🤗", "Объятия", "hug объятия", "smileys"),
        e("🤫", "Тише", "shush quiet тихо", "smileys"),

        // Жесты
        e("👋", "Приветствие", "wave hello привет пока", "gestures", true),
        e("🤚", "Поднятая ладонь", "raised hand стоп", "gestures", true),
        e("✋", "Ладонь", "hand stop рука", "gestures", true),
        e("👌", "Окей", "ok perfect отлично", "gestures", true),
        e("🤌", "Щепотка", "pinched fingers италия", "gestures", true),
        e("✌️", "Победа / мир", "peace victory победа", "gestures", true),
        e("🤞", "Скрещённые пальцы", "luck crossed fingers удача", "gestures", true),
        e("🤟", "Жест любви", "love you жест", "gestures", true),
        e("🤘", "Рок", "rock metal рок", "gestures", true),
        e("👍", "Нравится", "thumbs up like класс лайк", "gestures", true),
        e("👎", "Не нравится", "thumbs down dislike дизлайк", "gestures", true),
        e("✊", "Кулак", "fist punch сила", "gestures", true),
        e("👊", "Удар кулаком", "bump fist", "gestures", true),
        e("👏", "Аплодисменты", "clap bravo браво", "gestures", true),
        e("🙌", "Ура! Руки вверх", "hooray praise ура", "gestures", true),
        e("🤝", "Рукопожатие", "handshake deal сделка", "gestures", true),
        e("🙏", "Просьба / спасибо", "pray please thanks спасибо", "gestures", true),
        e("💪", "Бицепс / сила", "muscle strong сила", "gestures", true),
        e("☝️", "Палец вверх", "point up внимание", "gestures", true),
        e("👉", "Указатель вправо", "point right вправо", "gestures", true),
        e("👈", "Указатель влево", "point left влево", "gestures", true),
        e("👇", "Указатель вниз", "point down вниз", "gestures", true),
        e("✍️", "Пишет рукой", "write pen писать", "gestures", true),
        e("🤳", "Селфи", "selfie phone", "gestures", true),

        // Природа
        e("🐶", "Собака", "dog puppy пес", "nature"),
        e("🐱", "Кошка", "cat kitty кот", "nature"),
        e("🐭", "Мышь", "mouse мышка", "nature"),
        e("🐰", "Кролик", "rabbit bunny заяц", "nature"),
        e("🦊", "Лиса", "fox лиса", "nature"),
        e("🐻", "Медведь", "bear мишка", "nature"),
        e("🐼", "Панда", "panda панда", "nature"),
        e("🦁", "Лев", "lion лев", "nature"),
        e("🐸", "Лягушка", "frog лягушка", "nature"),
        e("🐧", "Пингвин", "penguin пингвин", "nature"),
        e("🦉", "Сова", "owl сова", "nature"),
        e("🦋", "Бабочка", "butterfly бабочка", "nature"),
        e("🐝", "Пчела", "bee пчела", "nature"),
        e("🐢", "Черепаха", "turtle черепаха", "nature"),
        e("🐬", "Дельфин", "dolphin дельфин", "nature"),
        e("🌹", "Роза", "rose flower роза", "nature"),
        e("🌻", "Подсолнух", "sunflower цветок", "nature"),
        e("🌸", "Сакура", "blossom sakura цветок", "nature"),
        e("🌿", "Веточка", "herb leaf зелень", "nature"),
        e("🌲", "Ель", "pine tree дерево", "nature"),
        e("🌴", "Пальма", "palm beach пальма", "nature"),
        e("🍁", "Кленовый лист", "maple autumn осень", "nature"),
        e("🔥", "Огонь", "fire hot flame огонь топ", "nature"),
        e("🌈", "Радуга", "rainbow радуга", "nature"),
        e("☀️", "Солнце", "sun sunny солнце", "nature"),
        e("🌙", "Луна", "moon night луна", "nature"),
        e("⭐", "Звезда", "star звезда", "nature"),
        e("⚡", "Молния", "lightning bolt молния", "nature"),
        e("❄️", "Снежинка", "snow winter снег", "nature"),
        e("💧", "Капля", "drop water вода", "nature"),

        // Еда
        e("🍎", "Яблоко", "apple fruit яблоко", "food"),
        e("🍌", "Банан", "banana банан", "food"),
        e("🍓", "Клубника", "strawberry ягода", "food"),
        e("🍇", "Виноград", "grapes виноград", "food"),
        e("🍉", "Арбуз", "watermelon арбуз", "food"),
        e("🍋", "Лимон", "lemon лимон", "food"),
        e("🥑", "Авокадо", "avocado авокадо", "food"),
        e("🍕", "Пицца", "pizza пицца", "food"),
        e("🍔", "Бургер", "burger бургер", "food"),
        e("🍟", "Картошка фри", "fries картошка", "food"),
        e("🍣", "Суши", "sushi суши", "food"),
        e("🍜", "Лапша", "ramen noodles суп", "food"),
        e("🥗", "Салат", "salad салат", "food"),
        e("🥐", "Круассан", "croissant выпечка", "food"),
        e("🍩", "Пончик", "donut пончик", "food"),
        e("🍰", "Тортик", "cake торт", "food"),
        e("🍫", "Шоколад", "chocolate шоколад", "food"),
        e("🍦", "Мороженое", "ice cream мороженое", "food"),
        e("☕", "Кофе", "coffee кофе", "food"),
        e("🍵", "Чай", "tea чай", "food"),
        e("🧃", "Сок", "juice сок", "food"),
        e("🥤", "Напиток", "drink soda", "food"),
        e("🥂", "Бокалы", "cheers toast тост", "food"),
        e("🍺", "Пиво", "beer кружка", "food"),

        // Места
        e("🏠", "Дом", "home house дом", "places"),
        e("🏢", "Офис", "office building офис", "places"),
        e("🏙", "Город", "city skyline город", "places"),
        e("🏔", "Гора", "mountain гора", "places"),
        e("🏖", "Пляж", "beach море пляж", "places"),
        e("🏕", "Кемпинг", "camp tent палатка", "places"),
        e("🚗", "Автомобиль", "car машина авто", "places"),
        e("🚕", "Такси", "taxi такси", "places"),
        e("🚌", "Автобус", "bus автобус", "places"),
        e("🚆", "Поезд", "train поезд", "places"),
        e("🚲", "Велосипед", "bike велосипед", "places"),
        e("✈️", "Самолёт", "plane flight самолет", "places"),
        e("🚀", "Ракета", "rocket space ракета", "places"),
        e("🚢", "Корабль", "ship boat корабль", "places"),
        e("🧭", "Компас", "compass компас", "places"),
        e("🗺", "Карта", "map карта", "places"),
        e("🌍", "Земля", "earth globe мир", "places"),
        e("📍", "Метка на карте", "pin location гео", "places"),

        // Досуг
        e("⚽", "Футбол", "soccer football мяч", "activity"),
        e("🏀", "Баскетбол", "basketball мяч", "activity"),
        e("🎾", "Теннис", "tennis теннис", "activity"),
        e("🏐", "Волейбол", "volleyball мяч", "activity"),
        e("🎮", "Геймпад / игры", "game controller игра", "activity"),
        e("🎲", "Кубик", "dice game кубик", "activity"),
        e("♟️", "Шахматы", "chess шахматы", "activity"),
        e("🎸", "Гитара", "guitar music гитара", "activity"),
        e("🎧", "Наушники", "headphones music наушники", "activity"),
        e("🎤", "Микрофон", "mic microphone", "activity"),
        e("🎨", "Палитра", "art paint рисунок", "activity"),
        e("🎬", "Кино", "movie film кино", "activity"),
        e("📚", "Книги", "books read учеба", "activity"),
        e("🏆", "Кубок", "trophy win победа", "activity"),
        e("🎯", "Мишень / цель", "target goal цель", "activity"),
        e("🎉", "Хлопушка", "party tada праздник", "activity"),
        e("🎁", "Подарок", "gift present подарок", "activity"),
        e("🎈", "Воздушный шар", "balloon шар", "activity"),

        // Предметы
        e("💡", "Идея / лампа", "idea bulb лампа", "objects"),
        e("📱", "Смартфон", "phone mobile телефон", "objects"),
        e("💻", "Ноутбук", "laptop pc комп", "objects"),
        e("⌨️", "Клавиатура", "keyboard клавиша", "objects"),
        e("🖥️", "Монитор", "desktop screen", "objects"),
        e("📷", "Камера", "camera photo фото", "objects"),
        e("⏰", "Будильник", "alarm clock время", "objects"),
        e("📅", "Календарь", "calendar date дата", "objects"),
        e("📝", "Заметка", "note memo запись", "objects"),
        e("📌", "Кнопка", "pin закрепить", "objects"),
        e("📎", "Скрепка", "paperclip файл", "objects"),
        e("🔒", "Замок", "lock private пароль", "objects"),
        e("🔓", "Открытый замок", "unlock open", "objects"),
        e("🔑", "Ключ", "key ключ", "objects"),
        e("🔧", "Гаечный ключ", "wrench tool ремонт", "objects"),
        e("⚙️", "Шестерёнка", "settings gear настройки", "objects"),
        e("🔎", "Лупа", "search find поиск", "objects"),
        e("💰", "Мешок денег", "money cash деньги", "objects"),
        e("💳", "Карта оплаты", "card credit оплата", "objects"),
        e("📦", "Коробка / посылка", "box package заказ", "objects"),
        e("✉️", "Письмо", "mail email почта", "objects"),
        e("🛒", "Тележка покупок", "cart shop покупки", "objects"),
        e("💊", "Таблетка", "pill medicine лекарство", "objects"),
        e("☂️", "Зонт", "umbrella дождь", "objects"),

        // Символы
        e("❤️", "Красное сердце", "heart red love любовь", "symbols"),
        e("🧡", "Оранжевое сердце", "heart orange", "symbols"),
        e("💛", "Жёлтое сердце", "heart yellow", "symbols"),
        e("💚", "Зелёное сердце", "heart green", "symbols"),
        e("💙", "Синее сердце", "heart blue", "symbols"),
        e("💜", "Фиолетовое сердце", "heart purple", "symbols"),
        e("🤍", "Белое сердце", "heart white", "symbols"),
        e("🖤", "Чёрное сердце", "heart black", "symbols"),
        e("💔", "Разбитое сердце", "broken heart грусть", "symbols"),
        e("✨", "Искры", "sparkles magic магия", "symbols"),
        e("💯", "Сто баллов", "100 hundred perfect", "symbols"),
        e("✅", "Зелёная галочка", "check done ok готово", "symbols"),
        e("❌", "Красный крест", "cross no error нет", "symbols"),
        e("❓", "Вопросительный знак", "question help", "symbols"),
        e("❗", "Восклицательный знак", "exclamation important", "symbols"),
        e("⚠️", "Предупреждение", "warning alert", "symbols"),
        e("⛔", "Кирпич / стоп", "stop no entry", "symbols"),
        e("♻️", "Переработка", "recycle eco", "symbols"),
        e("🔔", "Колокольчик", "bell notify", "symbols"),
        e("🔕", "Без звука", "mute bell", "symbols"),
        e("➕", "Плюс", "plus add", "symbols"),
        e("➖", "Минус", "minus", "symbols"),
        e("♾️", "Бесконечность", "infinity", "symbols"),
        e("💬", "Сообщение", "chat bubble", "symbols"),

        // Флаги
        e("🇷🇺", "Россия", "russia ru россия", "flags"),
        e("🇺🇸", "США", "usa us america сша", "flags"),
        e("🇬🇧", "Великобритания", "uk gb britain англия", "flags"),
        e("🇩🇪", "Германия", "germany de германия", "flags"),
        e("🇫🇷", "Франция", "france fr франция", "flags"),
        e("🇪🇸", "Испания", "spain es испания", "flags"),
        e("🇮🇹", "Италия", "italy it италия", "flags"),
        e("🇵🇹", "Португалия", "portugal pt португалия", "flags"),
        e("🇵🇱", "Польша", "poland pl польша", "flags"),
        e("🇺🇦", "Украина", "ukraine ua украина", "flags"),
        e("🇧🇾", "Беларусь", "belarus by беларусь", "flags"),
        e("🇰🇿", "Казахстан", "kazakhstan kz казахстан", "flags"),
        e("🇹🇷", "Турция", "turkey tr турция", "flags"),
        e("🇬🇷", "Греция", "greece gr греция", "flags"),
        e("🇦🇪", "ОАЭ", "uae dubai оаэ", "flags"),
        e("🇯🇵", "Япония", "japan jp япония", "flags"),
        e("🇨🇳", "Китай", "china cn китай", "flags"),
        e("🇰🇷", "Южная Корея", "korea kr корея", "flags"),
        e("🇧🇷", "Бразилия", "brazil br бразилия", "flags"),
        e("🇨🇦", "Канада", "canada ca канада", "flags"),
        e("🏳️", "Белый флаг", "white flag", "flags"),
        e("🏁", "Финишный флаг", "checkered race", "flags")
    )
}
