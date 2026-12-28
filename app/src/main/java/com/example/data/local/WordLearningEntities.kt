package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "learned_words",
    primaryKeys = ["normalized", "langCode"]
)
data class LearnedWordEntity(
    val normalized: String,
    val langCode: String,
    val displayWord: String,
    val frequency: Int = 1,
    val lastUsedMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "word_bigrams",
    primaryKeys = ["prevWord", "nextWord", "langCode"]
)
data class WordBigramEntity(
    val prevWord: String,
    val nextWord: String,
    val langCode: String,
    val frequency: Int = 1,
    val lastUsedMs: Long = System.currentTimeMillis()
)

@Dao
interface WordLearningDao {
    @Query("SELECT COUNT(*) FROM learned_words")
    fun observeLearnedCount(): Flow<Int>

    @Query("SELECT * FROM learned_words ORDER BY frequency DESC, lastUsedMs DESC")
    fun observeAllWords(): Flow<List<LearnedWordEntity>>

    @Query("SELECT * FROM learned_words WHERE normalized = :normalized AND langCode = :langCode LIMIT 1")
    suspend fun findWord(normalized: String, langCode: String): LearnedWordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWord(entity: LearnedWordEntity)

    @Query("DELETE FROM learned_words WHERE normalized = :normalized AND langCode = :langCode")
    suspend fun deleteWord(normalized: String, langCode: String)

    @Query("DELETE FROM learned_words WHERE langCode = :langCode")
    suspend fun clearWordsByLang(langCode: String)

    @Query(
        """
        SELECT * FROM learned_words
        WHERE langCode = :langCode AND normalized LIKE :prefixPattern
        ORDER BY frequency DESC, lastUsedMs DESC
        LIMIT :limit
        """
    )
    suspend fun suggestByPrefix(langCode: String, prefixPattern: String, limit: Int): List<LearnedWordEntity>

    @Query(
        """
        SELECT * FROM learned_words
        WHERE langCode = :langCode
        ORDER BY frequency DESC, lastUsedMs DESC
        LIMIT :limit
        """
    )
    suspend fun topWords(langCode: String, limit: Int): List<LearnedWordEntity>

    @Query("SELECT * FROM word_bigrams ORDER BY frequency DESC, lastUsedMs DESC LIMIT 300")
    fun observeAllBigrams(): Flow<List<WordBigramEntity>>

    @Query("SELECT * FROM word_bigrams WHERE prevWord = :prev AND nextWord = :next AND langCode = :langCode LIMIT 1")
    suspend fun findBigram(prev: String, next: String, langCode: String): WordBigramEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBigram(entity: WordBigramEntity)

    @Query("DELETE FROM word_bigrams WHERE prevWord = :prev AND nextWord = :next AND langCode = :langCode")
    suspend fun deleteBigram(prev: String, next: String, langCode: String)

    @Query("DELETE FROM word_bigrams WHERE langCode = :langCode")
    suspend fun clearBigramsByLang(langCode: String)

    @Query(
        """
        SELECT * FROM word_bigrams
        WHERE prevWord = :prev AND langCode = :langCode
        ORDER BY frequency DESC, lastUsedMs DESC
        LIMIT :limit
        """
    )
    suspend fun suggestNextWords(prev: String, langCode: String, limit: Int): List<WordBigramEntity>

    @Query("DELETE FROM learned_words")
    suspend fun clearWords()

    @Query("DELETE FROM word_bigrams")
    suspend fun clearBigrams()
}
