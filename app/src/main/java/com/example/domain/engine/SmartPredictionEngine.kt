package com.example.domain.engine

import com.example.data.db.BigramEntity
import com.example.data.db.LearnedWordEntity
import com.example.domain.model.KeyboardSettings
import com.example.domain.model.PredictionCandidate
import kotlin.math.abs
import kotlin.math.min

class SmartPredictionEngine {

    private data class IndexedWord(val original: String, val lower: String, val rankBoost: Int)

    // Pre-indexed once at startup so predict() allocates almost zero strings!
    private val indexedDicts: Map<String, List<IndexedWord>> =
        MultilingualDictionaries.wordsByLanguage.mapValues { (_, list) ->
            list.mapIndexed { idx, w ->
                IndexedWord(
                    original = w,
                    lower = w.lowercase(),
                    rankBoost = (list.size - idx).coerceAtLeast(0) / 5
                )
            }
        }

    fun predict(
        currentWord: String,
        previousWord: String?,
        settings: KeyboardSettings,
        learnedWords: List<LearnedWordEntity>,
        learnedBigrams: List<BigramEntity>,
        shortcutMatch: String? = null
    ): List<PredictionCandidate> {
        val activeLangs = settings.activeLanguageCodes.ifEmpty { listOf(settings.currentLanguageCode) }
        val results = ArrayList<PredictionCandidate>(4)

        if (!shortcutMatch.isNullOrBlank()) {
            results.add(
                PredictionCandidate(
                    text = shortcutMatch,
                    displayLabel = "⚡ $shortcutMatch",
                    isPrimary = true,
                    sourceLanguageCode = settings.currentLanguageCode
                )
            )
        }

        if (currentWord.isBlank()) {
            val prev = previousWord?.trim()?.lowercase()
            if (!prev.isNullOrBlank()) {
                for (bg in learnedBigrams) {
                    if (results.size >= 3) break
                    if (bg.languageCode in activeLangs && bg.previousWord.equals(prev, ignoreCase = true)) {
                        if (results.none { it.text == bg.nextWord }) {
                            results.add(
                                PredictionCandidate(
                                    text = bg.nextWord,
                                    isPrimary = results.isEmpty(),
                                    sourceLanguageCode = bg.languageCode
                                )
                            )
                        }
                    }
                }

                MultilingualDictionaries.staticBigrams[prev]?.forEach { next ->
                    if (results.size < 3 && results.none { it.text == next }) {
                        results.add(
                            PredictionCandidate(
                                text = next,
                                isPrimary = results.isEmpty(),
                                sourceLanguageCode = settings.currentLanguageCode
                            )
                        )
                    }
                }

                if (settings.emojiPredictionsEnabled && results.size < 3) {
                    MultilingualDictionaries.emojiTriggers[prev]?.let { emoji ->
                        if (results.none { it.text == emoji }) {
                            results.add(
                                PredictionCandidate(
                                    text = emoji,
                                    isEmoji = true,
                                    sourceLanguageCode = settings.currentLanguageCode
                                )
                            )
                        }
                    }
                }
            }

            if (results.size < 3) {
                val safeStarters = when (settings.currentLanguageCode) {
                    "fa" -> listOf("سلام", "چطوری", "من")
                    "ar" -> listOf("السلام", "مرحبا", "شكرا")
                    "tr" -> listOf("Merhaba", "Nasılsın", "Teşekkürler")
                    "fr" -> listOf("Bonjour", "Merci", "Salut")
                    "de" -> listOf("Hallo", "Danke", "Guten")
                    "es" -> listOf("Hola", "Gracias", "Buenos")
                    "ru" -> listOf("Привет", "Спасибо", "Хорошо")
                    else -> listOf("Hello", "Thanks", "Great")
                }
                for (word in safeStarters) {
                    if (results.size >= 3) break
                    if (results.none { it.text.equals(word, ignoreCase = true) }) {
                        results.add(
                            PredictionCandidate(
                                text = word,
                                isPrimary = results.isEmpty(),
                                sourceLanguageCode = settings.currentLanguageCode
                            )
                        )
                    }
                }
            }
            return orderSwiftKeySlots(results)
        }

        val query = currentWord.trim()
        val queryLower = query.lowercase()
        val queryLen = queryLower.length
        val isCapitalized = query[0].isUpperCase()

        if (settings.smartFinglishEnabled && "fa" in activeLangs && isLatinWord(queryLower)) {
            val exactFinglish = MultilingualDictionaries.finglishToPersian[queryLower]
            if (exactFinglish != null) {
                for (faWord in exactFinglish) {
                    results.add(
                        PredictionCandidate(
                            text = faWord,
                            displayLabel = faWord,
                            isPrimary = results.isEmpty(),
                            isTransliteration = true,
                            sourceLanguageCode = "fa"
                        )
                    )
                }
            } else if (queryLen >= 2) {
                var added = 0
                for ((k, v) in MultilingualDictionaries.finglishToPersian) {
                    if (k.startsWith(queryLower)) {
                        val faWord = v[0]
                        if (results.none { it.text == faWord }) {
                            results.add(
                                PredictionCandidate(
                                    text = faWord,
                                    isPrimary = false,
                                    isTransliteration = true,
                                    sourceLanguageCode = "fa"
                                )
                            )
                            if (++added >= 2) break
                        }
                    }
                }
            }
        }

        val languagesToSearch = if (settings.autoDetectLanguage) activeLangs else listOf(settings.currentLanguageCode)

        var best1Word: String? = null
        var best1Score = Int.MIN_VALUE
        var best1Lang = settings.currentLanguageCode

        var best2Word: String? = null
        var best2Score = Int.MIN_VALUE
        var best2Lang = settings.currentLanguageCode

        var best3Word: String? = null
        var best3Score = Int.MIN_VALUE
        var best3Lang = settings.currentLanguageCode

        fun consider(word: String, score: Int, lang: String) {
            if (word.equals(best1Word, ignoreCase = true)) {
                if (score > best1Score) best1Score = score
                return
            }
            if (word.equals(best2Word, ignoreCase = true)) {
                if (score > best2Score) best2Score = score
                return
            }
            if (word.equals(best3Word, ignoreCase = true)) {
                if (score > best3Score) best3Score = score
                return
            }
            when {
                score > best1Score -> {
                    best3Word = best2Word; best3Score = best2Score; best3Lang = best2Lang
                    best2Word = best1Word; best2Score = best1Score; best2Lang = best1Lang
                    best1Word = word; best1Score = score; best1Lang = lang
                }
                score > best2Score -> {
                    best3Word = best2Word; best3Score = best2Score; best3Lang = best2Lang
                    best2Word = word; best2Score = score; best2Lang = lang
                }
                score > best3Score -> {
                    best3Word = word; best3Score = score; best3Lang = lang
                }
            }
        }

        // Learned words (bounded scan for instant performance)
        val learnedLimit = min(learnedWords.size, 150)
        for (i in 0 until learnedLimit) {
            val lw = learnedWords[i]
            if (lw.languageCode !in languagesToSearch) continue
            val wLower = lw.word.lowercase()
            val langBoost = if (lw.languageCode == settings.currentLanguageCode) 35 else 15
            when {
                wLower == queryLower -> consider(lw.word, 300 + lw.frequency * 8 + langBoost, lw.languageCode)
                wLower.startsWith(queryLower) -> consider(lw.word, 220 + lw.frequency * 5 + langBoost - (wLower.length - queryLen) * 3, lw.languageCode)
                settings.autoCorrectEnabled && queryLen >= 3 && abs(wLower.length - queryLen) <= 1 && wLower[0] == queryLower[0] -> {
                    if (isEditDistanceOne(queryLower, wLower)) {
                        consider(lw.word, 165 + lw.frequency * 4 + langBoost, lw.languageCode)
                    }
                }
            }
        }

        // Pre-indexed built-in dictionaries
        for (lang in languagesToSearch) {
            val dict = indexedDicts[lang] ?: continue
            val langBoost = if (lang == settings.currentLanguageCode) 30 else 10
            for (item in dict) {
                val wLower = item.lower
                when {
                    wLower == queryLower -> consider(item.original, 260 + langBoost + item.rankBoost, lang)
                    wLower.startsWith(queryLower) -> consider(item.original, 195 + langBoost + item.rankBoost - (wLower.length - queryLen) * 4, lang)
                    settings.autoCorrectEnabled && queryLen >= 3 && abs(wLower.length - queryLen) <= 1 && wLower[0] == queryLower[0] -> {
                        if (isEditDistanceOne(queryLower, wLower)) {
                            consider(item.original, 150 + langBoost + item.rankBoost, lang)
                        }
                    }
                }
            }
        }

        fun appendTop(word: String?, lang: String) {
            if (word == null || results.size >= 3) return
            val formatted = if (isCapitalized && isLatinWord(word)) {
                word.replaceFirstChar { it.uppercase() }
            } else word
            if (results.none { it.text.equals(formatted, ignoreCase = true) }) {
                results.add(
                    PredictionCandidate(
                        text = formatted,
                        isPrimary = results.isEmpty(),
                        sourceLanguageCode = lang
                    )
                )
            }
        }
        appendTop(best1Word, best1Lang)
        appendTop(best2Word, best2Lang)
        appendTop(best3Word, best3Lang)

        if (settings.emojiPredictionsEnabled) {
            val emoji = MultilingualDictionaries.emojiTriggers[queryLower]
                ?: results.firstOrNull()?.text?.lowercase()?.let { MultilingualDictionaries.emojiTriggers[it] }
            if (emoji != null && results.none { it.text == emoji }) {
                if (results.size >= 3) {
                    results[2] = PredictionCandidate(text = emoji, isEmoji = true, sourceLanguageCode = settings.currentLanguageCode)
                } else {
                    results.add(PredictionCandidate(text = emoji, isEmoji = true, sourceLanguageCode = settings.currentLanguageCode))
                }
            }
        }

        if (results.size < 3 && results.none { it.text.equals(query, ignoreCase = true) }) {
            results.add(PredictionCandidate(text = query, sourceLanguageCode = settings.currentLanguageCode))
        }

        return orderSwiftKeySlots(results)
    }

    fun decodeGlidePath(
        keySequence: String,
        settings: KeyboardSettings,
        learnedWords: List<LearnedWordEntity>
    ): String? {
        val seq = keySequence.lowercase().trim()
        if (seq.length < 2) return null

        val startChar = seq.first()
        val endChar = seq.last()
        val activeLangs = if (settings.autoDetectLanguage) {
            settings.activeLanguageCodes.ifEmpty { listOf(settings.currentLanguageCode) }
        } else {
            listOf(settings.currentLanguageCode)
        }

        var bestWord: String? = null
        var bestScore = Int.MIN_VALUE

        fun evalWord(original: String, lower: String, langBoost: Int) {
            if (lower.length < 2 || lower[0] != startChar) return
            val endBonus = when {
                lower[lower.lastIndex] == endChar -> 75
                seq.length >= 2 && lower[lower.lastIndex] == seq[seq.lastIndex - 1] -> 35
                else -> return
            }
            var seqIdx = 0
            var matched = 0
            for (c in lower) {
                val found = seq.indexOf(c, seqIdx)
                if (found >= 0) {
                    matched++
                    seqIdx = found + 1
                }
            }
            val coverage = matched.toFloat() / lower.length.toFloat()
            if (coverage >= 0.68f) {
                val diffPenalty = abs(lower.length - min(seq.length, lower.length + 3)) * 5
                val score = (coverage * 140).toInt() + endBonus + langBoost - diffPenalty
                if (score > bestScore) {
                    bestScore = score
                    bestWord = original
                }
            }
        }

        for (lang in activeLangs) {
            val boost = if (lang == settings.currentLanguageCode) 30 else 10
            for (lw in learnedWords) {
                if (lw.languageCode == lang) evalWord(lw.word, lw.word.lowercase(), boost + 20)
            }
            indexedDicts[lang]?.forEach { item ->
                evalWord(item.original, item.lower, boost)
            }
        }

        if (settings.smartFinglishEnabled && "fa" in activeLangs && isLatinWord(seq)) {
            for ((fKey, faList) in MultilingualDictionaries.finglishToPersian) {
                if (fKey[0] == startChar && fKey[fKey.lastIndex] == endChar) {
                    var idx = 0
                    var hits = 0
                    for (c in fKey) {
                        val pos = seq.indexOf(c, idx)
                        if (pos >= 0) {
                            hits++
                            idx = pos + 1
                        }
                    }
                    if (hits.toFloat() / fKey.length >= 0.72f) {
                        val score = hits * 30 + 60
                        if (score > bestScore) {
                            bestScore = score
                            bestWord = faList[0]
                        }
                    }
                }
            }
        }

        return bestWord
    }

    private fun orderSwiftKeySlots(list: List<PredictionCandidate>): List<PredictionCandidate> {
        if (list.size < 2) return list.mapIndexed { idx, c -> c.copy(isPrimary = idx == 0) }
        val primary = list[0].copy(isPrimary = true)
        val secondary = list[1].copy(isPrimary = false)
        return if (list.size == 2) {
            listOf(secondary, primary)
        } else {
            val tertiary = list[2].copy(isPrimary = false)
            listOf(secondary, primary, tertiary)
        }
    }

    private fun isLatinWord(text: String): Boolean {
        if (text.isEmpty()) return false
        for (c in text) {
            if (c !in 'a'..'z' && c !in 'A'..'Z' && c != '\'') return false
        }
        return true
    }

    /**
     * Zero-allocation O(N) edit-distance == 1 check (replaces full Levenshtein matrix allocation!)
     */
    private fun isEditDistanceOne(a: String, b: String): Boolean {
        val m = a.length
        val n = b.length
        if (abs(m - n) > 1) return false
        var i = 0
        var j = 0
        var edits = 0
        while (i < m && j < n) {
            if (a[i] == b[j]) {
                i++; j++
            } else {
                if (++edits > 1) return false
                when {
                    m > n -> i++
                    n > m -> j++
                    else -> { i++; j++ }
                }
            }
        }
        if (i < m || j < n) edits++
        return edits == 1
    }
}
