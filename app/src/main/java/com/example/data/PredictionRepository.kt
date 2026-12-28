package com.example.data

import android.util.Log
import com.example.data.local.LearnedWordEntity
import com.example.data.local.WordBigramEntity
import com.example.data.local.WordLearningDao
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.withContext

/**
 * Local-first prediction dictionary and on-device learning store backed by Room.
 */
class PredictionRepository(private val dao: WordLearningDao) {

    val learnedWordCount: Flow<Int> = dao.observeLearnedCount()
        .catch { e ->
            if (e is CancellationException) throw e
            Log.e(TAG, "Failed observing learned count", e)
            emit(0)
        }

    suspend fun getLocalSuggestions(
        activeWord: String,
        previousWord: String,
        langCode: String,
        limit: Int = 5
    ): List<String> = withContext(Dispatchers.IO) {
        val result = LinkedHashSet<String>()
        val cleanActive = activeWord.trim().lowercase()
        val cleanPrev = previousWord.trim().lowercase()
        val normalizedLang = langCode.uppercase()

        try {
            if (cleanActive.isNotEmpty()) {
                val safePrefix = escapeLike(cleanActive) + "%"
                val dbMatches = dao.suggestByPrefix(normalizedLang, safePrefix, limit)
                dbMatches.forEach { entity ->
                    if (!entity.displayWord.equals(activeWord, ignoreCase = false)) {
                        result.add(applySourceCasing(entity.displayWord, activeWord))
                    }
                }
                if (result.size < limit) {
                    val builtin = builtinDictionary(normalizedLang)
                    for (word in builtin) {
                        if (word.lowercase().startsWith(cleanActive) && word.lowercase() != cleanActive) {
                            result.add(applySourceCasing(word, activeWord))
                            if (result.size >= limit) break
                        }
                    }
                }
            } else if (cleanPrev.isNotEmpty()) {
                val nextMatches = dao.suggestNextWords(cleanPrev, normalizedLang, limit)
                nextMatches.forEach { result.add(it.nextWord) }
                if (result.size < limit) {
                    val top = dao.topWords(normalizedLang, limit)
                    top.forEach {
                        if (result.size < limit) result.add(it.displayWord)
                    }
                }
            } else {
                val top = dao.topWords(normalizedLang, limit)
                top.forEach { result.add(it.displayWord) }
                if (result.size < limit) {
                    val builtin = builtinDictionary(normalizedLang)
                    for (word in builtin) {
                        result.add(word)
                        if (result.size >= limit) break
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Local suggestion lookup failed", e)
        }
        result.take(limit)
    }

    suspend fun learnWord(word: String, previousWord: String, langCode: String) = withContext(Dispatchers.IO) {
        val trimmed = word.trim { !it.isLetterOrDigit() && it != '-' && it != '\'' }
        if (trimmed.length < 2 || trimmed.length > 48) return@withContext
        if (trimmed.all { it.isDigit() }) return@withContext
        val norm = trimmed.lowercase()
        val lang = langCode.uppercase()
        val now = System.currentTimeMillis()
        try {
            val existing = dao.findWord(norm, lang)
            dao.upsertWord(
                LearnedWordEntity(
                    normalized = norm,
                    langCode = lang,
                    displayWord = existing?.displayWord ?: trimmed.lowercase(),
                    frequency = (existing?.frequency ?: 0) + 1,
                    lastUsedMs = now
                )
            )
            val prevNorm = previousWord.trim { !it.isLetterOrDigit() && it != '-' && it != '\'' }.lowercase()
            if (prevNorm.length >= 2 && prevNorm.length <= 48 && !prevNorm.all { it.isDigit() }) {
                val bg = dao.findBigram(prevNorm, norm, lang)
                dao.upsertBigram(
                    WordBigramEntity(
                        prevWord = prevNorm,
                        nextWord = norm,
                        langCode = lang,
                        frequency = (bg?.frequency ?: 0) + 1,
                        lastUsedMs = now
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to learn word", e)
        }
    }

    suspend fun learnPhrase(phrase: String, langCode: String) = withContext(Dispatchers.IO) {
        val tokens = WORD_REGEX.findAll(phrase).map { it.value }.toList()
        if (tokens.isEmpty()) return@withContext
        var prev = ""
        tokens.take(12).forEach { token ->
            learnWord(token, prev, langCode)
            prev = token
        }
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) {
        try {
            dao.clearBigrams()
            dao.clearWords()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to clear learned dictionary", e)
        }
    }

    private fun escapeLike(prefix: String): String =
        prefix.replace("%", "").replace("_", "").replace("\\", "")

    private fun applySourceCasing(candidate: String, typed: String): String {
        if (typed.isEmpty()) return candidate
        return when {
            typed.length >= 2 && typed.all { it.isUpperCase() } -> candidate.uppercase()
            typed[0].isUpperCase() -> candidate.replaceFirstChar { it.uppercase() }
            else -> candidate
        }
    }

    private fun builtinDictionary(langCode: String): List<String> = when (langCode) {
        "RU", "UK" -> RU_SEED_WORDS
        else -> EN_SEED_WORDS
    }

    companion object {
        private const val TAG = "PredictionRepo"
        private val WORD_REGEX = Regex("[\\p{L}][\\p{L}\\p{N}'-]{1,40}")

        private val RU_SEED_WORDS = listOf(
            "привет", "пожалуйста", "спасибо", "хорошо", "сейчас", "сегодня", "завтра", "вчера",
            "можно", "нужно", "давайте", "работает", "приложение", "сообщение", "вопрос", "ответ",
            "время", "место", "человек", "каждый", "всегда", "иногда", "потому", "конечно",
            "проверка", "настройка", "клавиатура", "подсказка", "предложение", "слово", "текст",
            "отправить", "сохранить", "готово", "удалить", "добавить", "выбрать", "открыть",
            "встреча", "работа", "проект", "задача", "список", "номер", "адрес", "почта",
            "добрый", "утро", "вечер", "день", "ночь", "пока", "извините", "отлично"
        )

        private val EN_SEED_WORDS = listOf(
            "hello", "thanks", "please", "today", "tomorrow", "yesterday", "great", "good",
            "morning", "evening", "message", "question", "answer", "working", "meeting",
            "project", "update", "keyboard", "settings", "custom", "search", "confirm",
            "continue", "cancel", "always", "never", "maybe", "because", "before", "after",
            "should", "would", "could", "right", "there", "where", "which", "about", "people"
        )
    }
}
