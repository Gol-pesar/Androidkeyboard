package com.example.domain.engine

import com.example.data.db.BigramEntity
import com.example.data.db.LearnedWordEntity
import com.example.domain.model.KeyboardSettings
import com.example.domain.model.PredictionCandidate
import kotlin.math.abs
import kotlin.math.min

class SmartPredictionEngine {

    fun predict(
        currentWord: String,
        previousWord: String?,
        settings: KeyboardSettings,
        learnedWords: List<LearnedWordEntity>,
        learnedBigrams: List<BigramEntity>,
        shortcutMatch: String? = null
    ): List<PredictionCandidate> {
        val activeLangs = settings.activeLanguageCodes.ifEmpty { listOf(settings.currentLanguageCode) }
        val results = mutableListOf<PredictionCandidate>()

        // 1. Text shortcut match from clipboard snippets takes top priority!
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

        // 2. Empty current word -> Bigram next-word prediction!
        if (currentWord.isBlank()) {
            val prev = previousWord?.trim()?.lowercase()
            if (!prev.isNullOrBlank()) {
                learnedBigrams
                    .filter { it.previousWord.equals(prev, ignoreCase = true) && it.languageCode in activeLangs }
                    .sortedByDescending { it.frequency }
                    .take(3)
                    .forEach { bg ->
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

                MultilingualDictionaries.staticBigrams[prev]?.forEach { next ->
                    if (results.none { it.text == next }) {
                        results.add(
                            PredictionCandidate(
                                text = next,
                                isPrimary = results.isEmpty(),
                                sourceLanguageCode = settings.currentLanguageCode
                            )
                        )
                    }
                }

                if (settings.emojiPredictionsEnabled) {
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

            // Default starter words if still fewer than 3 slots
            val safeStarters = when (settings.currentLanguageCode) {
                "fa" -> listOf("سلام", "خوبی", "ممنون")
                "ar" -> listOf("السلام", "مرحبا", "شكرا")
                "tr" -> listOf("Merhaba", "Nasılsın", "Teşekkürler")
                "fr" -> listOf("Bonjour", "Merci", "Salut")
                "de" -> listOf("Hallo", "Danke", "Guten")
                "es" -> listOf("Hola", "Gracias", "Buenos")
                "ru" -> listOf("Привет", "Спасибо", "Хорошо")
                else -> listOf("Hello", "Thanks", "Great")
            }
            safeStarters.forEach { word ->
                if (results.size < 3 && results.none { it.text.equals(word, ignoreCase = true) }) {
                    results.add(
                        PredictionCandidate(
                            text = word,
                            isPrimary = results.isEmpty(),
                            sourceLanguageCode = settings.currentLanguageCode
                        )
                    )
                }
            }
            return orderSwiftKeySlots(results.take(3))
        }

        val query = currentWord.trim()
        val queryLower = query.lowercase()
        val isCapitalized = query.firstOrNull()?.isUpperCase() == true

        // 3. Smart Finglish -> Persian Transliteration if Persian is active & user types Latin!
        if (settings.smartFinglishEnabled && "fa" in activeLangs && isLatinWord(queryLower)) {
            val exactFinglish = MultilingualDictionaries.finglishToPersian[queryLower]
            if (exactFinglish != null) {
                exactFinglish.forEach { faWord ->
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
            } else if (queryLower.length >= 2) {
                MultilingualDictionaries.finglishToPersian.entries
                    .filter { it.key.startsWith(queryLower) }
                    .sortedBy { it.key.length }
                    .take(2)
                    .forEach { entry ->
                        val faWord = entry.value.first()
                        if (results.none { it.text == faWord }) {
                            results.add(
                                PredictionCandidate(
                                    text = faWord,
                                    isPrimary = false,
                                    isTransliteration = true,
                                    sourceLanguageCode = "fa"
                                )
                            )
                        }
                    }
            }
        }

        // 4. Score candidates across active languages (simultaneous multilingual!)
        val languagesToSearch = if (settings.autoDetectLanguage) {
            activeLangs
        } else {
            listOf(settings.currentLanguageCode)
        }

        data class ScoredWord(val word: String, val score: Int, val lang: String)
        val scored = mutableListOf<ScoredWord>()

        // Learned words first (high personalization weight)
        for (lw in learnedWords) {
            if (lw.languageCode !in languagesToSearch) continue
            val wLower = lw.word.lowercase()
            val langBoost = if (lw.languageCode == settings.currentLanguageCode) 35 else 15
            when {
                wLower == queryLower -> scored.add(ScoredWord(lw.word, 300 + lw.frequency * 8 + langBoost, lw.languageCode))
                wLower.startsWith(queryLower) -> scored.add(ScoredWord(lw.word, 220 + lw.frequency * 5 + langBoost - (wLower.length - queryLower.length) * 3, lw.languageCode))
                settings.autoCorrectEnabled && queryLower.length >= 3 && abs(wLower.length - queryLower.length) <= 1 -> {
                    val dist = levenshtein(queryLower, wLower)
                    if (dist == 1) scored.add(ScoredWord(lw.word, 165 + lw.frequency * 4 + langBoost, lw.languageCode))
                }
            }
        }

        // Built-in dictionaries
        for (lang in languagesToSearch) {
            val dict = MultilingualDictionaries.wordsByLanguage[lang] ?: continue
            val langBoost = if (lang == settings.currentLanguageCode) 30 else 10
            for ((index, word) in dict.withIndex()) {
                val wLower = word.lowercase()
                val freqRankBoost = (dict.size - index).coerceAtLeast(0) / 5
                when {
                    wLower == queryLower -> {
                        scored.add(ScoredWord(word, 260 + langBoost + freqRankBoost, lang))
                    }
                    wLower.startsWith(queryLower) -> {
                        val lenPenalty = (wLower.length - queryLower.length) * 4
                        scored.add(ScoredWord(word, 195 + langBoost + freqRankBoost - lenPenalty, lang))
                    }
                    settings.autoCorrectEnabled && queryLower.length >= 3 && abs(wLower.length - queryLower.length) <= 1 -> {
                        val dist = levenshtein(queryLower, wLower)
                        if (dist == 1) {
                            scored.add(ScoredWord(word, 150 + langBoost + freqRankBoost, lang))
                        }
                    }
                }
            }
        }

        scored
            .sortedByDescending { it.score }
            .distinctBy { it.word.lowercase() }
            .take(5)
            .forEach { sw ->
                val formatted = if (isCapitalized && isLatinWord(sw.word)) {
                    sw.word.replaceFirstChar { it.uppercase() }
                } else {
                    sw.word
                }
                if (results.none { it.text.equals(formatted, ignoreCase = true) }) {
                    results.add(
                        PredictionCandidate(
                            text = formatted,
                            isPrimary = results.isEmpty(),
                            sourceLanguageCode = sw.lang
                        )
                    )
                }
            }

        // 5. Emoji prediction for matching typed word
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

        // Keep verbatim typed word available if top suggestion differs significantly
        if (results.none { it.text.equals(query, ignoreCase = true) }) {
            if (results.size < 3) {
                results.add(PredictionCandidate(text = query, sourceLanguageCode = settings.currentLanguageCode))
            }
        }

        return orderSwiftKeySlots(results.take(3))
    }

    /**
     * SwiftKey Flow (Glide Typing) path decoder.
     * Takes the deduplicated sequence of keys passed over during a finger glide and finds the best
     * matching word across the active languages & learned words.
     */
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

        val candidates = mutableListOf<Pair<String, Int>>()

        fun evaluatePool(words: List<String>, langBoost: Int) {
            for (word in words) {
                val w = word.lowercase()
                if (w.length < 2) continue
                if (w.first() != startChar) continue

                val endBonus = if (w.last() == endChar) 75 else if (seq.takeLast(2).contains(w.last())) 35 else 0
                if (endBonus == 0) continue

                // Check subsequence coverage: how many chars of `word` appear in order inside `seq`
                var seqIdx = 0
                var matched = 0
                for (ch in w) {
                    val foundAt = seq.indexOf(ch, startIndex = seqIdx)
                    if (foundAt >= 0) {
                        matched++
                        seqIdx = foundAt + 1
                    }
                }
                val coverage = matched.toFloat() / w.length.toFloat()
                if (coverage >= 0.68f) {
                    val lengthDiffPenalty = abs(w.length - seq.length.coerceAtMost(w.length + 3)) * 5
                    val score = (coverage * 140).toInt() + endBonus + langBoost - lengthDiffPenalty
                    candidates.add(word to score)
                }
            }
        }

        val learnedByLang = learnedWords.groupBy { it.languageCode }
        for (lang in activeLangs) {
            val boost = if (lang == settings.currentLanguageCode) 30 else 10
            learnedByLang[lang]?.map { it.word }?.let { evaluatePool(it, boost + 20) }
            MultilingualDictionaries.wordsByLanguage[lang]?.let { evaluatePool(it, boost) }
        }

        // Also check Finglish glide if Latin path while Persian is active
        if (settings.smartFinglishEnabled && "fa" in activeLangs && isLatinWord(seq)) {
            val finglishKeys = MultilingualDictionaries.finglishToPersian.keys.toList()
            val finglishCandidates = mutableListOf<Pair<String, Int>>()
            for (fKey in finglishKeys) {
                if (fKey.first() == startChar && fKey.last() == endChar) {
                    var idx = 0
                    var hits = 0
                    for (ch in fKey) {
                        val pos = seq.indexOf(ch, idx)
                        if (pos >= 0) {
                            hits++
                            idx = pos + 1
                        }
                    }
                    if (hits.toFloat() / fKey.length >= 0.72f) {
                        val fa = MultilingualDictionaries.finglishToPersian[fKey]?.firstOrNull()
                        if (fa != null) finglishCandidates.add(fa to (hits * 30 + 60))
                    }
                }
            }
            candidates.addAll(finglishCandidates)
        }

        return candidates.maxByOrNull { it.second }?.first
    }

    /**
     * SwiftKey puts the primary / highest-confidence prediction in the CENTER slot of the 3-slot bar.
     */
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

    private fun isLatinWord(text: String): Boolean =
        text.isNotEmpty() && text.all { it in 'a'..'z' || it in 'A'..'Z' || it == '\'' }

    private fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        var prev = IntArray(b.length + 1) { it }
        var curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = min(min(curr[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost)
            }
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[b.length]
    }
}
