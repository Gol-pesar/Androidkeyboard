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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class KeyboardRepository(
    private val preferences: KeyboardPreferences,
    private val learnedWordDao: LearnedWordDao,
    private val clipboardDao: ClipboardDao,
    private val customThemeDao: CustomThemeDao
) {
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // Optimistic in-memory StateFlow for 0ms instant language switching, theme selection & toggles!
    private val _settings = MutableStateFlow(KeyboardSettings())
    val settings: StateFlow<KeyboardSettings> = _settings.asStateFlow()

    val stats: Flow<TypingStats> = preferences.statsFlow
    val clipboardItems: Flow<List<ClipboardItemEntity>> = clipboardDao.observeClipboard()
    val learnedWords: Flow<List<LearnedWordEntity>> = learnedWordDao.observeLearnedWords()
    val bigrams: Flow<List<BigramEntity>> = learnedWordDao.observeBigrams()

    // Buffered in-memory stats deltas to avoid disk fsync on every keystroke!
    private val statsLock = Any()
    private var pendingKeystrokes = 0L
    private var pendingWords = 0L
    private var pendingFlowWords = 0L
    private var pendingFlowMeters = 0f
    private var pendingPredictions = 0L
    private var pendingAutoCorrects = 0L
    private var statsFlushJob: Job? = null

    val customThemes: Flow<List<KeyboardThemeConfig>> = customThemeDao.observeCustomThemes()
        .map { list -> list.map { it.toModel() } }

    val allThemes: Flow<List<KeyboardThemeConfig>> = customThemes.map { custom ->
        custom + BuiltInThemes.all
    }

    val activeTheme: Flow<KeyboardThemeConfig> = combine(settings, allThemes) { s, themes ->
        themes.firstOrNull { it.id == s.activeThemeId } ?: BuiltInThemes.SwiftKeyPitch
    }.distinctUntilChanged()

    init {
        // Hydrate in-memory settings cache once from DataStore on IO thread
        ioScope.launch {
            _settings.value = preferences.settingsFlow.first()
        }
    }

    fun updateSettingsInstant(transform: (KeyboardSettings) -> KeyboardSettings) {
        var normalized = _settings.value
        _settings.update { current ->
            val updated = transform(current)
            val safeLangs = updated.activeLanguageCodes.distinct().ifEmpty { listOf("fa") }
            val safeCurrent = updated.currentLanguageCode.takeIf { it in safeLangs } ?: safeLangs.first()
            normalized = updated.copy(activeLanguageCodes = safeLangs, currentLanguageCode = safeCurrent)
            normalized
        }
        val toPersist = normalized
        ioScope.launch {
            preferences.updateSettings { toPersist }
        }
    }

    suspend fun updateSettings(transform: (KeyboardSettings) -> KeyboardSettings) {
        updateSettingsInstant(transform)
    }

    suspend fun selectTheme(themeId: String) {
        updateSettingsInstant { it.copy(activeThemeId = themeId) }
    }

    suspend fun saveCustomTheme(theme: KeyboardThemeConfig) {
        customThemeDao.upsertTheme(CustomThemeEntity.fromModel(theme))
        updateSettingsInstant { it.copy(activeThemeId = theme.id) }
    }

    suspend fun deleteCustomTheme(themeId: String) {
        customThemeDao.deleteTheme(themeId)
        updateSettingsInstant {
            if (it.activeThemeId == themeId) it.copy(activeThemeId = BuiltInThemes.SwiftKeyPitch.id) else it
        }
    }

    fun cycleLanguageInstant(direction: Int = 1) {
        updateSettingsInstant { s ->
            val langs = s.activeLanguageCodes
            if (langs.size <= 1) return@updateSettingsInstant s
            val idx = langs.indexOf(s.currentLanguageCode).coerceAtLeast(0)
            val nextIdx = (idx + direction).mod(langs.size)
            s.copy(currentLanguageCode = langs[nextIdx])
        }
    }

    suspend fun cycleLanguage(direction: Int = 1) {
        cycleLanguageInstant(direction)
    }

    suspend fun toggleLanguageActive(code: String) {
        updateSettingsInstant { s ->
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
        updateSettingsInstant { s ->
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

    fun learnWordAsync(word: String, previousWord: String?, languageCode: String) {
        val clean = word.trim()
        if (clean.length < 2 || clean.length > 32) return
        ioScope.launch {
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
    }

    suspend fun learnWord(word: String, previousWord: String?, languageCode: String) {
        learnWordAsync(word, previousWord, languageCode)
    }

    suspend fun forgetWord(word: String) {
        learnedWordDao.deleteWord(word)
    }

    suspend fun clearLearnedDictionary() {
        learnedWordDao.clearAllWords()
        learnedWordDao.clearAllBigrams()
    }

    /**
     * Batches typing stats in memory and flushes asynchronously to DataStore every 8 seconds
     * (or explicitly on flushStatsNow()) — zero disk I/O during typing!
     */
    fun recordStats(
        keystrokesDelta: Long = 0,
        wordsDelta: Long = 0,
        flowWordsDelta: Long = 0,
        flowMetersDelta: Float = 0f,
        predictionsDelta: Long = 0,
        autoCorrectsDelta: Long = 0
    ) {
        synchronized(statsLock) {
            pendingKeystrokes += keystrokesDelta
            pendingWords += wordsDelta
            pendingFlowWords += flowWordsDelta
            pendingFlowMeters += flowMetersDelta
            pendingPredictions += predictionsDelta
            pendingAutoCorrects += autoCorrectsDelta
            if (statsFlushJob?.isActive != true) {
                statsFlushJob = ioScope.launch {
                    delay(8_000L)
                    flushPendingStatsInternal()
                }
            }
        }
    }

    fun flushStatsNow() {
        ioScope.launch { flushPendingStatsInternal() }
    }

    private suspend fun flushPendingStatsInternal() {
        val ks: Long
        val ws: Long
        val fw: Long
        val fm: Float
        val pr: Long
        val ac: Long
        synchronized(statsLock) {
            ks = pendingKeystrokes
            ws = pendingWords
            fw = pendingFlowWords
            fm = pendingFlowMeters
            pr = pendingPredictions
            ac = pendingAutoCorrects
            pendingKeystrokes = 0L
            pendingWords = 0L
            pendingFlowWords = 0L
            pendingFlowMeters = 0f
            pendingPredictions = 0L
            pendingAutoCorrects = 0L
            statsFlushJob = null
        }
        if (ks == 0L && ws == 0L && fw == 0L && fm == 0f && pr == 0L && ac == 0L) return
        preferences.recordStats(
            keystrokesDelta = ks,
            wordsDelta = ws,
            flowWordsDelta = fw,
            flowMetersDelta = fm,
            predictionsDelta = pr,
            autoCorrectsDelta = ac
        )
    }

    suspend fun resetStats() {
        synchronized(statsLock) {
            pendingKeystrokes = 0L
            pendingWords = 0L
            pendingFlowWords = 0L
            pendingFlowMeters = 0f
            pendingPredictions = 0L
            pendingAutoCorrects = 0L
        }
        preferences.resetStats()
    }
}
