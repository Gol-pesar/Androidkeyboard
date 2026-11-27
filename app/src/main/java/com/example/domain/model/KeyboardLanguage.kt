package com.example.domain.model

enum class KeyboardLanguage(
    val code: String,
    val nativeName: String,
    val persianName: String,
    val shortLabel: String,
    val isRtl: Boolean,
    val supportsCase: Boolean,
    val hasZwnj: Boolean,
    val localizedDigits: List<String>,
    val primaryPunctuation: String,
    val periodChar: String
) {
    PERSIAN(
        code = "fa",
        nativeName = "فارسی",
        persianName = "فارسی (ایران)",
        shortLabel = "FA",
        isRtl = true,
        supportsCase = false,
        hasZwnj = true,
        localizedDigits = listOf("۱", "۲", "۳", "۴", "۵", "۶", "۷", "۸", "۹", "۰"),
        primaryPunctuation = "،",
        periodChar = "."
    ),
    ENGLISH(
        code = "en",
        nativeName = "English",
        persianName = "انگلیسی (QWERTY)",
        shortLabel = "EN",
        isRtl = false,
        supportsCase = true,
        hasZwnj = false,
        localizedDigits = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
        primaryPunctuation = ",",
        periodChar = "."
    ),
    ARABIC(
        code = "ar",
        nativeName = "العربية",
        persianName = "عربی",
        shortLabel = "AR",
        isRtl = true,
        supportsCase = false,
        hasZwnj = false,
        localizedDigits = listOf("١", "٢", "٣", "٤", "٥", "٦", "٧", "٨", "٩", "٠"),
        primaryPunctuation = "،",
        periodChar = "."
    ),
    TURKISH(
        code = "tr",
        nativeName = "Türkçe",
        persianName = "ترکی استانبولی",
        shortLabel = "TR",
        isRtl = false,
        supportsCase = true,
        hasZwnj = false,
        localizedDigits = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
        primaryPunctuation = ",",
        periodChar = "."
    ),
    FRENCH(
        code = "fr",
        nativeName = "Français",
        persianName = "فرانسوی (AZERTY)",
        shortLabel = "FR",
        isRtl = false,
        supportsCase = true,
        hasZwnj = false,
        localizedDigits = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
        primaryPunctuation = ",",
        periodChar = "."
    ),
    GERMAN(
        code = "de",
        nativeName = "Deutsch",
        persianName = "آلمانی (QWERTZ)",
        shortLabel = "DE",
        isRtl = false,
        supportsCase = true,
        hasZwnj = false,
        localizedDigits = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
        primaryPunctuation = ",",
        periodChar = "."
    ),
    SPANISH(
        code = "es",
        nativeName = "Español",
        persianName = "اسپانیایی",
        shortLabel = "ES",
        isRtl = false,
        supportsCase = true,
        hasZwnj = false,
        localizedDigits = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
        primaryPunctuation = ",",
        periodChar = "."
    ),
    RUSSIAN(
        code = "ru",
        nativeName = "Русский",
        persianName = "روسی (ЙЦУКЕН)",
        shortLabel = "RU",
        isRtl = false,
        supportsCase = true,
        hasZwnj = false,
        localizedDigits = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
        primaryPunctuation = ",",
        periodChar = "."
    );

    companion object {
        fun fromCode(code: String): KeyboardLanguage =
            entries.firstOrNull { it.code == code } ?: PERSIAN
    }
}

object KeyboardLayouts {

    private fun letter(
        ch: String,
        hint: String? = null,
        accents: List<String> = emptyList(),
        shiftCh: String = ch.uppercase()
    ): KeySpec = KeySpec(
        id = "key_$ch",
        label = ch,
        output = ch,
        shiftLabel = shiftCh,
        shiftOutput = shiftCh,
        hint = hint,
        longPressOptions = buildList {
            if (hint != null) add(hint)
            accents.forEach { if (it != hint) add(it) }
        },
        action = KeyAction.Character(ch)
    )

    fun numberRow(language: KeyboardLanguage, useLocalizedDigits: Boolean): List<KeySpec> {
        val digits = if (useLocalizedDigits) language.localizedDigits
        else listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
        val altDigits = if (useLocalizedDigits && language.isRtl) {
            listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
        } else {
            listOf("!", "@", "#", "$", "%", "^", "&", "*", "(", ")")
        }
        return digits.mapIndexed { idx, d ->
            KeySpec(
                id = "num_$idx",
                label = d,
                output = d,
                shiftLabel = d,
                shiftOutput = d,
                hint = altDigits.getOrNull(idx),
                longPressOptions = listOfNotNull(altDigits.getOrNull(idx)),
                action = KeyAction.Character(d)
            )
        }
    }

    fun letterRows(language: KeyboardLanguage): List<List<KeySpec>> = when (language) {
        KeyboardLanguage.PERSIAN -> listOf(
            // Exact Microsoft SwiftKey Persian Row 1 (10 keys, LTR)
            listOf(
                letter("ص", "۱ ض", listOf("ض", "۱", "ً", "َ")),
                letter("ق", "۲", listOf("۲", "ّ", "ْ")),
                letter("ف", "۳", listOf("۳", "«", "»")),
                letter("غ", "۴", listOf("۴", "»", "«")),
                letter("ع", "۵", listOf("۵", "؟", "?")),
                letter("ه", "۶", listOf("۶", "ة", "ۀ")),
                letter("خ", "۷", listOf("۷", "؛", ";")),
                letter("ح", "۸", listOf("۸", ":", "!")),
                letter("ج", "۹", listOf("۹", "چ")),
                letter("چ", "۰", listOf("۰", "ج", "]", "["))
            ),
            // Exact Microsoft SwiftKey Persian Row 2 (10 keys, LTR)
            listOf(
                letter("ش", "@", listOf("@", "ـ", "ّ")),
                letter("س", "_", listOf("_", "ئ", "ء")),
                letter("ی", "/", listOf("/", "ي", "ئ", "ى")),
                letter("ب", "(", listOf("(", "پ")),
                letter("ل", ")", listOf(")", "لا")),
                letter("ا", "آ", listOf("آ", "أ", "إ", "ء")),
                letter("ت", "ث", listOf("ث", "ة")),
                letter("ن", "-", listOf("-", "،")),
                letter("م", "+", listOf("+", "!")),
                letter("ک", "&", listOf("&", "ك", "گ"))
            ),
            // Exact Microsoft SwiftKey Persian Row 3 (10 keys, LTR)
            listOf(
                KeySpec(
                    id = "zwnj",
                    label = "zwnj",
                    output = "\u200C",
                    shiftLabel = "zwnj",
                    shiftOutput = "\u200C",
                    hint = "؛",
                    longPressOptions = listOf("؛", "،", ";", "\u200C"),
                    weight = 1.0f,
                    action = KeyAction.Zwnj,
                    isSpecial = false
                ),
                letter("َ", "ً", listOf("َ", "ُ", "ِ", "ً", "ٌ", "ٍ", "ّ", "ْ", "ـ")),
                letter("ط", "ظ", listOf("ظ", "ط")),
                letter("ز", "ژ", listOf("ژ", "ذ")),
                letter("ر", "«", listOf("«", "ژ")),
                letter("ذ", "»", listOf("»", "ز")),
                letter("د", "£", listOf("£", "$", "﷼", "ذ")),
                letter("و", "ؤ", listOf("ؤ", "ء")),
                letter("گ", "پ", listOf("پ", "گ", "ک")),
                KeySpec(
                    id = "backspace",
                    label = "⌫",
                    weight = 1.15f,
                    action = KeyAction.Backspace,
                    isSpecial = true
                )
            )
        )

        KeyboardLanguage.ENGLISH -> listOf(
            listOf(
                letter("q", "1", listOf("1")),
                letter("w", "2", listOf("2")),
                letter("e", "3", listOf("3", "é", "è", "ê", "ë")),
                letter("r", "4", listOf("4")),
                letter("t", "5", listOf("5")),
                letter("y", "6", listOf("6", "ÿ")),
                letter("u", "7", listOf("7", "ú", "ù", "û", "ü")),
                letter("i", "8", listOf("8", "í", "ì", "î", "ï")),
                letter("o", "9", listOf("9", "ó", "ò", "ô", "ö", "ø")),
                letter("p", "0", listOf("0"))
            ),
            listOf(
                letter("a", "@", listOf("@", "á", "à", "â", "ä", "æ")),
                letter("s", "#", listOf("#", "ß", "š")),
                letter("d", "$", listOf("$")),
                letter("f", "_", listOf("_")),
                letter("g", "&", listOf("&")),
                letter("h", "-", listOf("-")),
                letter("j", "+", listOf("+")),
                letter("k", "(", listOf("(")),
                letter("l", ")", listOf(")"))
            ),
            listOf(
                KeySpec("shift", "⇧", weight = 1.45f, action = KeyAction.Shift, isSpecial = true),
                letter("z", "*", listOf("*")),
                letter("x", "\"", listOf("\"")),
                letter("c", "'", listOf("'", "ç", "ć")),
                letter("v", ":", listOf(":")),
                letter("b", ";", listOf(";")),
                letter("n", "!", listOf("!", "ñ")),
                letter("m", "?", listOf("?")),
                KeySpec("backspace", "⌫", weight = 1.45f, action = KeyAction.Backspace, isSpecial = true)
            )
        )

        KeyboardLanguage.ARABIC -> listOf(
            listOf(
                letter("ض", "َ", listOf("َ", "ً")),
                letter("ص", "ُ", listOf("ُ", "ٌ")),
                letter("ث", "ِ", listOf("ِ", "ٍ")),
                letter("ق", "ّ", listOf("ّ")),
                letter("ف", "ْ", listOf("ْ")),
                letter("غ", "؟", listOf("؟")),
                letter("ع", "،", listOf("،")),
                letter("ه", "ة", listOf("ة")),
                letter("خ", "؛", listOf("؛")),
                letter("ح", ":", listOf(":")),
                letter("ج", "!", listOf("!"))
            ),
            listOf(
                letter("ش", "ـ", listOf("ـ")),
                letter("س", "ئ", listOf("ئ")),
                letter("ي", "ى", listOf("ى", "ئ")),
                letter("ب", "پ", listOf("پ")),
                letter("ل", "لا", listOf("لا")),
                letter("ا", "أ", listOf("أ", "إ", "آ", "ء")),
                letter("ت", "ة", listOf("ة")),
                letter("ن", "،", listOf("،")),
                letter("م", "!", listOf("!")),
                letter("ك", "گ", listOf("گ")),
                letter("ط", "ظ", listOf("ظ"))
            ),
            listOf(
                letter("ئ", "ء", listOf("ء")),
                letter("ء", "ؤ", listOf("ؤ")),
                letter("ؤ", "و", listOf("و")),
                letter("ر", "ز", listOf("ز")),
                letter("لا", "لأ", listOf("لأ", "لإ", "لآ")),
                letter("ى", "ي", listOf("ي")),
                letter("ة", "ه", listOf("ه")),
                letter("و", "ؤ", listOf("ؤ")),
                letter("ز", "ذ", listOf("ذ")),
                letter("د", "ذ", listOf("ذ")),
                KeySpec("backspace", "⌫", weight = 1.4f, action = KeyAction.Backspace, isSpecial = true)
            )
        )

        KeyboardLanguage.TURKISH -> listOf(
            listOf(
                letter("q", "1"), letter("w", "2"), letter("e", "3", listOf("3", "é")),
                letter("r", "4"), letter("t", "5"), letter("y", "6"),
                letter("u", "7", listOf("7", "ü", "û")), letter("ı", "8", listOf("8", "i", "î"), "I"),
                letter("o", "9", listOf("9", "ö")), letter("p", "0"),
                letter("ğ", "[", listOf("[")), letter("ü", "]", listOf("]"))
            ),
            listOf(
                letter("a", "@", listOf("@", "â")), letter("s", "#", listOf("#", "ş")),
                letter("d", "$"), letter("f", "_"), letter("g", "&", listOf("&", "ğ")),
                letter("h", "-"), letter("j", "+"), letter("k", "("),
                letter("l", ")"), letter("ş", ";"), letter("i", ":", listOf(":", "ı"), "İ")
            ),
            listOf(
                KeySpec("shift", "⇧", weight = 1.35f, action = KeyAction.Shift, isSpecial = true),
                letter("z", "*"), letter("x", "\""), letter("c", "'", listOf("'", "ç")),
                letter("v", ":"), letter("b", ";"), letter("n", "!"),
                letter("m", "?"), letter("ö", "/"), letter("ç", "."),
                KeySpec("backspace", "⌫", weight = 1.35f, action = KeyAction.Backspace, isSpecial = true)
            )
        )

        KeyboardLanguage.FRENCH -> listOf(
            listOf(
                letter("a", "1", listOf("1", "à", "â", "æ")),
                letter("z", "2"),
                letter("e", "3", listOf("3", "é", "è", "ê", "ë")),
                letter("r", "4"),
                letter("t", "5"),
                letter("y", "6", listOf("6", "ÿ")),
                letter("u", "7", listOf("7", "ù", "û", "ü")),
                letter("i", "8", listOf("8", "î", "ï")),
                letter("o", "9", listOf("9", "ô", "œ")),
                letter("p", "0")
            ),
            listOf(
                letter("q", "@"), letter("s", "#"), letter("d", "€"),
                letter("f", "_"), letter("g", "&"), letter("h", "-"),
                letter("j", "+"), letter("k", "("), letter("l", ")"), letter("m", "?")
            ),
            listOf(
                KeySpec("shift", "⇧", weight = 1.45f, action = KeyAction.Shift, isSpecial = true),
                letter("w", "*"), letter("x", "\""), letter("c", "ç", listOf("ç", "'")),
                letter("v", ":"), letter("b", ";"), letter("n", "!"),
                letter("é", "è", listOf("è", "ê", "à")),
                KeySpec("backspace", "⌫", weight = 1.45f, action = KeyAction.Backspace, isSpecial = true)
            )
        )

        KeyboardLanguage.GERMAN -> listOf(
            listOf(
                letter("q", "1"), letter("w", "2"), letter("e", "3", listOf("3", "é")),
                letter("r", "4"), letter("t", "5"), letter("z", "6"),
                letter("u", "7", listOf("7", "ü")), letter("i", "8"),
                letter("o", "9", listOf("9", "ö")), letter("p", "0"),
                letter("ü", "/", listOf("/"))
            ),
            listOf(
                letter("a", "@", listOf("@", "ä")), letter("s", "ß", listOf("ß", "#")),
                letter("d", "€"), letter("f", "_"), letter("g", "&"),
                letter("h", "-"), letter("j", "+"), letter("k", "("),
                letter("l", ")"), letter("ö", ":"), letter("ä", ";")
            ),
            listOf(
                KeySpec("shift", "⇧", weight = 1.4f, action = KeyAction.Shift, isSpecial = true),
                letter("y", "*"), letter("x", "\""), letter("c", "'"),
                letter("v", ":"), letter("b", ";"), letter("n", "!"),
                letter("m", "?"), letter("ß", "!"),
                KeySpec("backspace", "⌫", weight = 1.4f, action = KeyAction.Backspace, isSpecial = true)
            )
        )

        KeyboardLanguage.SPANISH -> listOf(
            listOf(
                letter("q", "1"), letter("w", "2"), letter("e", "3", listOf("3", "é")),
                letter("r", "4"), letter("t", "5"), letter("y", "6"),
                letter("u", "7", listOf("7", "ú", "ü")), letter("i", "8", listOf("8", "í")),
                letter("o", "9", listOf("9", "ó")), letter("p", "0")
            ),
            listOf(
                letter("a", "@", listOf("@", "á")), letter("s", "#"), letter("d", "$"),
                letter("f", "_"), letter("g", "&"), letter("h", "-"),
                letter("j", "+"), letter("k", "("), letter("l", ")"), letter("ñ", "¡", listOf("¡", "¿"))
            ),
            listOf(
                KeySpec("shift", "⇧", weight = 1.45f, action = KeyAction.Shift, isSpecial = true),
                letter("z", "*"), letter("x", "\""), letter("c", "'"),
                letter("v", ":"), letter("b", ";"), letter("n", "!", listOf("!", "¡")),
                letter("m", "?", listOf("?", "¿")),
                KeySpec("backspace", "⌫", weight = 1.45f, action = KeyAction.Backspace, isSpecial = true)
            )
        )

        KeyboardLanguage.RUSSIAN -> listOf(
            listOf(
                letter("й", "1"), letter("ц", "2"), letter("у", "3"), letter("к", "4"),
                letter("е", "5", listOf("5", "ё")), letter("н", "6"), letter("г", "7"),
                letter("ш", "8"), letter("щ", "9"), letter("з", "0"), letter("х", "-")
            ),
            listOf(
                letter("ф", "@"), letter("ы", "#"), letter("в", "₽"), letter("а", "_"),
                letter("п", "&"), letter("р", "-"), letter("о", "+"), letter("л", "("),
                letter("д", ")"), letter("ж", ":"), letter("э", ";")
            ),
            listOf(
                KeySpec("shift", "⇧", weight = 1.35f, action = KeyAction.Shift, isSpecial = true),
                letter("я", "*"), letter("ч", "\""), letter("с", "'"), letter("м", "!"),
                letter("и", "?"), letter("т", "/"), letter("ь", "ъ", listOf("ъ")),
                letter("б", ","), letter("ю", "."),
                KeySpec("backspace", "⌫", weight = 1.35f, action = KeyAction.Backspace, isSpecial = true)
            )
        )
    }

    fun symbolsPage1(language: KeyboardLanguage, useLocalizedDigits: Boolean): List<List<KeySpec>> {
        val nums = numberRow(language, useLocalizedDigits)
        return listOf(
            nums,
            listOf(
                letter("@"), letter("#"), letter("$"), letter("_"), letter("&"),
                letter("-"), letter("+"), letter("("), letter(")"), letter("/")
            ),
            listOf(
                KeySpec("sym_page", "=\\<", weight = 1.45f, action = KeyAction.SwitchSymbolsPage, isSpecial = true),
                letter("*"), letter("\""), letter("'"), letter(":"), letter(";"),
                letter("!"), letter(if (language.isRtl) "؟" else "?"),
                KeySpec("backspace", "⌫", weight = 1.45f, action = KeyAction.Backspace, isSpecial = true)
            )
        )
    }

    fun symbolsPage2(): List<List<KeySpec>> = listOf(
        listOf(
            letter("~"), letter("`"), letter("|"), letter("•"), letter("√"),
            letter("π"), letter("÷"), letter("×"), letter("¶"), letter("Δ")
        ),
        listOf(
            letter("£"), letter("€"), letter("¥"), letter("¢"), letter("^"),
            letter("°"), letter("="), letter("{"), letter("}"), letter("\\")
        ),
        listOf(
            KeySpec("sym_page", "123", weight = 1.45f, action = KeyAction.SwitchSymbolsPage, isSpecial = true),
            letter("%"), letter("©"), letter("®"), letter("™"), letter("✓"),
            letter("["), letter("]"),
            KeySpec("backspace", "⌫", weight = 1.45f, action = KeyAction.Backspace, isSpecial = true)
        )
    )

    fun bottomRow(
        language: KeyboardLanguage,
        layer: KeyboardLayer,
        showLanguageKey: Boolean,
        spaceLabel: String
    ): List<KeySpec> {
        val leftSwitch = if (layer == KeyboardLayer.LETTERS) {
            KeySpec(
                id = "mode_sym",
                label = "123",
                weight = 1.15f,
                action = KeyAction.SwitchToSymbols,
                isSpecial = true
            )
        } else {
            KeySpec(
                id = "mode_abc",
                label = if (language.isRtl) "اب‌ج" else "ABC",
                weight = 1.15f,
                action = KeyAction.SwitchToLetters,
                isSpecial = true
            )
        }

        val emojiKey = KeySpec(
            id = "emoji_key",
            label = "☺",
            weight = 0.95f,
            action = KeyAction.EmojiToggle,
            isSpecial = true
        )

        val commaKey = KeySpec(
            id = "comma_key",
            label = language.primaryPunctuation,
            output = language.primaryPunctuation,
            hint = if (showLanguageKey) "🌐" else null,
            longPressOptions = listOf(language.primaryPunctuation, "؛", ";", ":", "!", "؟", "?"),
            weight = 0.95f,
            action = KeyAction.Character(language.primaryPunctuation),
            isSpecial = true
        )

        val spaceKey = KeySpec(
            id = "space_key",
            label = spaceLabel,
            output = " ",
            weight = 4.45f,
            action = KeyAction.Space,
            isSpecial = false
        )

        val periodKey = KeySpec(
            id = "period_key",
            label = language.periodChar,
            output = language.periodChar,
            hint = if (language.isRtl) "؟!" else "?!",
            longPressOptions = if (language.isRtl) {
                listOf(".", "؟", "!", "،", "؛", "…", ":", "«", "»")
            } else {
                listOf(".", "?", "!", ",", ";", "…", ":", "\"", "-")
            },
            weight = 1.05f,
            action = KeyAction.Character(language.periodChar),
            isSpecial = true
        )

        val enterKey = KeySpec(
            id = "enter_key",
            label = "↵",
            weight = 1.45f,
            action = KeyAction.Enter,
            isAccent = true
        )

        return listOf(leftSwitch, emojiKey, commaKey, spaceKey, periodKey, enterKey)
    }

    /**
     * Dedicated 4x4 SwiftKey-style Numpad / Phone Dialpad / DateTime keypad.
     * Outputs standard ASCII '0'-'9' so Android numeric/OTP/banking EditTexts never reject input,
     * while offering localized Persian/Arabic digits via long-press.
     */
    fun numpadRows(
        mode: KeyboardInputMode,
        language: KeyboardLanguage
    ): List<List<KeySpec>> {
        fun npDigit(digit: String, localizedIdx: Int, subHint: String? = null, extraLongPress: List<String> = emptyList()): KeySpec {
            val localized = language.localizedDigits.getOrNull(localizedIdx)
            val lp = buildList {
                extraLongPress.forEach { add(it) }
                if (localized != null && localized != digit) add(localized)
            }
            return KeySpec(
                id = "np_$digit",
                label = digit,
                output = digit,
                shiftLabel = digit,
                shiftOutput = digit,
                hint = subHint,
                longPressOptions = lp,
                weight = 1.15f,
                action = KeyAction.Character(digit),
                isSpecial = false
            )
        }

        fun npSymbol(
            id: String,
            label: String,
            output: String = label,
            longPress: List<String> = emptyList(),
            weight: Float = 0.95f
        ): KeySpec = KeySpec(
            id = id,
            label = label,
            output = output,
            shiftLabel = label,
            shiftOutput = output,
            longPressOptions = longPress,
            weight = weight,
            action = KeyAction.Character(output),
            isSpecial = true
        )

        val backspaceKey = KeySpec(
            id = "np_backspace",
            label = "⌫",
            weight = 0.95f,
            action = KeyAction.Backspace,
            isSpecial = true
        )

        val enterKey = KeySpec(
            id = "np_enter",
            label = "↵",
            weight = 0.95f,
            action = KeyAction.Enter,
            isAccent = true
        )

        val spaceKey = KeySpec(
            id = "np_space",
            label = "␣",
            output = " ",
            weight = 0.95f,
            action = KeyAction.Space,
            isSpecial = true
        )

        return when (mode) {
            KeyboardInputMode.PHONE -> listOf(
                listOf(
                    npDigit("1", 0),
                    npDigit("2", 1, "ABC"),
                    npDigit("3", 2, "DEF"),
                    npSymbol("np_dash", "-", "-", listOf("-", "+", "(", ")", "/"))
                ),
                listOf(
                    npDigit("4", 3, "GHI"),
                    npDigit("5", 4, "JKL"),
                    npDigit("6", 5, "MNO"),
                    spaceKey
                ),
                listOf(
                    npDigit("7", 6, "PQRS"),
                    npDigit("8", 7, "TUV"),
                    npDigit("9", 8, "WXYZ"),
                    backspaceKey
                ),
                listOf(
                    npSymbol("np_star", "*", "*", listOf("*", "#", "+", "(", ")", ",", ";"), weight = 1.15f),
                    npDigit("0", 9, "+", listOf("+")),
                    npSymbol("np_hash", "#", "#", listOf("#", "*", ".", "/", "N"), weight = 1.15f),
                    enterKey
                )
            )

            KeyboardInputMode.DATETIME -> listOf(
                listOf(
                    npDigit("1", 0),
                    npDigit("2", 1),
                    npDigit("3", 2),
                    npSymbol("np_slash", "/", "/", listOf("/", "-", "."))
                ),
                listOf(
                    npDigit("4", 3),
                    npDigit("5", 4),
                    npDigit("6", 5),
                    npSymbol("np_colon", ":", ":", listOf(":", ".", "-"))
                ),
                listOf(
                    npDigit("7", 6),
                    npDigit("8", 7),
                    npDigit("9", 8),
                    backspaceKey
                ),
                listOf(
                    npSymbol("np_minus", "-", "-", listOf("-", "/", " "), weight = 1.15f),
                    npDigit("0", 9),
                    npSymbol("np_dot", ".", ".", listOf(".", ":", ","), weight = 1.15f),
                    enterKey
                )
            )

            else -> listOf(
                listOf(
                    npDigit("1", 0),
                    npDigit("2", 1),
                    npDigit("3", 2),
                    npSymbol("np_minus", "-", "-", listOf("-", "+", "*", "/", "_"))
                ),
                listOf(
                    npDigit("4", 3),
                    npDigit("5", 4),
                    npDigit("6", 5),
                    spaceKey
                ),
                listOf(
                    npDigit("7", 6),
                    npDigit("8", 7),
                    npDigit("9", 8),
                    backspaceKey
                ),
                listOf(
                    npSymbol("np_comma", ",", ",", listOf(",", "-", "+", "/", ":"), weight = 1.15f),
                    npDigit("0", 9, "+", listOf("+")),
                    npSymbol("np_dot", ".", ".", listOf(".", ",", "/", ":"), weight = 1.15f),
                    enterKey
                )
            )
        }
    }
}
