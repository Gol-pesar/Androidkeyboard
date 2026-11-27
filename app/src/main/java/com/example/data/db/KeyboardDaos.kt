package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LearnedWordDao {
    @Query("SELECT * FROM learned_words ORDER BY frequency DESC, lastUsedAt DESC LIMIT 500")
    fun observeLearnedWords(): Flow<List<LearnedWordEntity>>

    @Query("SELECT * FROM learned_words WHERE word = :word AND languageCode = :languageCode LIMIT 1")
    suspend fun findWord(word: String, languageCode: String): LearnedWordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWord(entity: LearnedWordEntity)

    @Query("DELETE FROM learned_words WHERE word = :word")
    suspend fun deleteWord(word: String)

    @Query("DELETE FROM learned_words")
    suspend fun clearAllWords()

    @Query("SELECT * FROM word_bigrams ORDER BY frequency DESC LIMIT 500")
    fun observeBigrams(): Flow<List<BigramEntity>>

    @Query("SELECT * FROM word_bigrams WHERE previousWord = :prev AND nextWord = :next AND languageCode = :lang LIMIT 1")
    suspend fun findBigram(prev: String, next: String, lang: String): BigramEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBigram(entity: BigramEntity)

    @Query("DELETE FROM word_bigrams")
    suspend fun clearAllBigrams()
}

@Dao
interface ClipboardDao {
    @Query("SELECT * FROM clipboard_items ORDER BY isPinned DESC, createdAt DESC LIMIT 60")
    fun observeClipboard(): Flow<List<ClipboardItemEntity>>

    @Query("SELECT * FROM clipboard_items WHERE content = :content LIMIT 1")
    suspend fun findByContent(content: String): ClipboardItemEntity?

    @Query("SELECT * FROM clipboard_items WHERE shortcut = :shortcut LIMIT 1")
    suspend fun findByShortcut(shortcut: String): ClipboardItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertClip(item: ClipboardItemEntity)

    @Query("UPDATE clipboard_items SET isPinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean)

    @Query("DELETE FROM clipboard_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM clipboard_items WHERE isPinned = 0")
    suspend fun clearUnpinned()
}

@Dao
interface CustomThemeDao {
    @Query("SELECT * FROM custom_themes ORDER BY createdAt DESC")
    fun observeCustomThemes(): Flow<List<CustomThemeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTheme(theme: CustomThemeEntity)

    @Query("DELETE FROM custom_themes WHERE id = :id")
    suspend fun deleteTheme(id: String)
}
