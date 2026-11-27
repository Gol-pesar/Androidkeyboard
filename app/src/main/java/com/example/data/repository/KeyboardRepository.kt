package com.example.data.repository

import com.example.data.db.BigramEntity
import com.example.data.db.ClipboardDao
import com.example.data.db.ClipboardItemEntity
import com.example.data.db.CustomThemeDao
import com.example.data.db.CustomThemeEntity
import com.example.data.db.LearnedWordDao
import com.example.data.db.LearnedWordEntity
import com.example.data.prefs.KeyboardPreferences
import com.example.domain.model.BuiltInThemes
import com.example.domain.model.KeyboardSettings
import com.example.domain.model.KeyboardThemeConfig
import com.example.domain.model.TypingStats
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class KeyboardRepository(
    private val preferences: KeyboardPreferences,
    private val learnedWordDao: LearnedWordDao,
    private val clipboardDao: ClipboardDao,
    private val customThemeDao: CustomThemeDao
) {
    val settings: Flow<KeyboardSettings> = preferences.settingsFlow
    val stats: Flow<TypingStats> = preferences.statsFlow
    val clipboardItems: Flow<List<ClipboardItemEntity>> = clipboardDao.observeClipboard()
    val learnedWords: Flow<List<LearnedWordEntity>> = learnedWordDao.observeLearnedWords()
    val bigrams: Flow<List<BigramEntity>> = learnedWordDao.observeBigrams()

    val customThemes: Flow<List<KeyboardThemeConfig>> = customThemeDao.observeCustomThemes()
        .map { list -> list.map { it.toModel() } }

    val allThemes: Flow<List<KeyboardThemeConfig>> = customThemes.map { custom ->
        custom + BuiltInThemes.all
    }

    val activeTheme: Flow<KeyboardThemeConfig> = combine(settings, allThemes) { s, themes ->
        themes.firstOrNull { it.id == s.activeThemeId } ?: BuiltInThemes.SwiftKeyPitch
    }

    suspend fun updateSettings(transform: (KeyboardSettings) -> KeyboardSettings) {
        preferences.updateSettings(transform)
    }

    suspend fun selectTheme(themeId: String) {
        preferences.updateSettings { it.copy(activeThemeId = themeId) }
    }

    suspend fun saveCustomTheme(theme: KeyboardThemeConfig) {
        customThemeDao.upsertTheme(CustomThemeEntity.fromModel(theme))
        preferences.updateSettings { it.copy(activeThemeId = theme.id) }
    }

    suspend fun deleteCustomTheme(themeId: String) {
        customThemeDao.deleteTheme(themeId)
        preferences.updateSettings {
            if (it.activeThemeId == themeId) it.copy(activeThemeId = BuiltInThemes.SwiftKeyPitch.id) else it
        }
    }

    suspend fun cycleLanguage(direction: Int = 1) {
        preferences.updateSettings { s ->
            val langs = s.activeLanguageCodes
            if (langs.size <= 1) return@updateSettings s
            val idx = langs.indexOf(s.currentLanguageCode).coerceAtLeast(0)
            val nextIdx = (idx + direction).mod(langs.size)
            s.copy(currentLanguageCode = langs[nextIdx])
        }
    }

    suspend fun toggleLanguageActive(code: String) {
        preferences.updateSettings { s ->
            val current = s.activeLanguageCodes.toMutableList()
            if (code in current) {
                if (current.size > 1) {
                    current.remove(code)
                }
            } else {
                if (current.size < 5) {
                    current.add(code)
                }
            }
            val activeCode = if (s.currentLanguageCode in current) s.currentLanguageCode else current.first()
            s.copy(activeLanguageCodes = current, currentLanguageCode = activeCode)
        }
    }

    suspend fun setCurrentLanguage(code: String) {
        preferences.updateSettings { s ->
            val list = if (code in s.activeLanguageCodes) s.activeLanguageCodes else s.activeLanguageCodes + code
            s.copy(activeLanguageCodes = list.take(5), currentLanguageCode = code)
        }
    }

    suspend fun addClipboardClip(content: String, shortcut: String? = null, pinned: Boolean = false) {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) return
        val existing = clipboardDao.findByContent(trimmed)
        if (existing != null) {
            clipboardDao.upsertClip(
                existing.copy(
                    shortcut = shortcut?.ifBlank { null } ?: existing.shortcut,
                    isPinned = existing.isPinned || pinned,
                    createdAt = System.currentTimeMillis()
                )
            )
        } else {
            clipboardDao.upsertClip(
                ClipboardItemEntity(
                    content = trimmed,
                    shortcut = shortcut?.ifBlank { null },
                    isPinned = pinned,
                    createdAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun findClipboardShortcut(shortcut: String): ClipboardItemEntity? =
        clipboardDao.findByShortcut(shortcut)

    suspend fun toggleClipboardPin(id: Long, currentPinned: Boolean) {
        clipboardDao.setPinned(id, !currentPinned)
    }

    suspend fun deleteClipboardItem(id: Long) {
        clipboardDao.deleteById(id)
    }

    suspend fun clearUnpinnedClipboard() {
        clipboardDao.clearUnpinned()
    }

    suspend fun learnWord(word: String, previousWord: String?, languageCode: String) {
        val clean = word.trim()
        if (clean.length < 2 || clean.length > 32) return
        val existing = learnedWordDao.findWord(clean, languageCode)
        learnedWordDao.upsertWord(
            LearnedWordEntity(
                id = existing?.id ?: 0,
                word = clean,
                languageCode = languageCode,
                frequency = (existing?.frequency ?: 0) + 1,
                lastUsedAt = System.currentTimeMillis()
            )
        )
        val prev = previousWord?.trim()
        if (!prev.isNullOrBlank() && prev.length >= 2) {
            val existingBigram = learnedWordDao.findBigram(prev, clean, languageCode)
            learnedWordDao.upsertBigram(
                BigramEntity(
                    id = existingBigram?.id ?: 0,
                    previousWord = prev,
                    nextWord = clean,
                    languageCode = languageCode,
                    frequency = (existingBigram?.frequency ?: 0) + 1
                )
            )
        }
    }

    suspend fun forgetWord(word: String) {
        learnedWordDao.deleteWord(word)
    }

    suspend fun clearLearnedDictionary() {
        learnedWordDao.clearAllWords()
        learnedWordDao.clearAllBigrams()
    }

    suspend fun recordStats(
        keystrokesDelta: Long = 0,
        wordsDelta: Long = 0,
        flowWordsDelta: Long = 0,
        flowMetersDelta: Float = 0f,
        predictionsDelta: Long = 0,
        autoCorrectsDelta: Long = 0
    ) {
        preferences.recordStats(
            keystrokesDelta = keystrokesDelta,
            wordsDelta = wordsDelta,
            flowWordsDelta = flowWordsDelta,
            flowMetersDelta = flowMetersDelta,
            predictionsDelta = predictionsDelta,
            autoCorrectsDelta = autoCorrectsDelta
        )
    }

    suspend fun resetStats() {
        preferences.resetStats()
    }
}
