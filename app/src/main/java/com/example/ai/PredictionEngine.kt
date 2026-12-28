package com.example.ai

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.example.data.AiModelOption
import com.example.data.InputContextSnapshot
import com.example.data.KeyboardSettings
import com.example.data.PredictionRepository
import com.example.data.PredictionSuggestion
import com.example.data.PredictionUiState
import com.example.data.SuggestionKind
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.UnknownException
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URI
import java.net.URL
import java.util.concurrent.TimeoutException

private const val TAG = "PredictionEngine"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val CUSTOM_TIMEOUT_MS = 15_000L
private const val AI_DEBOUNCE_MS = 550L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

private data class AiPredictionResult(
    val words: List<String>,
    val sentences: List<String>
)

/**
 * Hybrid prediction engine: instant local dictionary/bigram matches + debounced cloud AI
 * (Firebase AI Logic Gemini models with failover, or optional user-configured OpenAI-compatible API).
 */
class PredictionEngine(
    private val context: Context,
    private val repository: PredictionRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _uiState = MutableStateFlow(PredictionUiState())
    val uiState: StateFlow<PredictionUiState> = _uiState.asStateFlow()

    private var activeJob: Job? = null
    private var lastRequestKey: String = ""

    private val predictionSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "words" to Schema.array(
                    items = Schema.string(),
                    description = "Up to 3 completions or likely next single words matching the user's input language"
                ),
                "sentences" to Schema.array(
                    items = Schema.string(),
                    description = "Up to 2 short natural sentence continuations (2-6 words each)"
                )
            )
        )
    }

    private fun createGeminiModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = predictionSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val hydrogenModel by lazy {
        createGeminiModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val flashModel by lazy {
        createGeminiModel("gemini-3.8-flash", ThinkingLevel.LOW)
    }

    private val flashLiteModel by lazy {
        createGeminiModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    init {
        scope.launch {
            repository.learnedWordCount.collect { count ->
                _uiState.value = _uiState.value.copy(learnedWordCount = count)
            }
        }
    }

    fun requestPredictions(
        input: InputContextSnapshot,
        settings: KeyboardSettings
    ) {
        if (!settings.showInputBar || input.isPasswordField || (!settings.predictWords && !settings.predictSentences)) {
            activeJob?.cancel()
            lastRequestKey = ""
            _uiState.value = _uiState.value.copy(
                suggestions = emptyList(),
                isLoadingAi = false,
                errorMessage = null
            )
            return
        }

        val requestKey = "${settings.activeLanguageCode}|${settings.aiModelOption}|${settings.predictWords}|${settings.predictSentences}|${settings.learnFromInput}|${input.beforeCursor.takeLast(120)}"
        if (requestKey == lastRequestKey &&
            (activeJob?.isActive == true || _uiState.value.suggestions.isNotEmpty() || _uiState.value.isLoadingAi)
        ) {
            return
        }
        lastRequestKey = requestKey

        activeJob?.cancel()
        activeJob = scope.launch {
            val localSuggestions = if (settings.predictWords) {
                repository.getLocalSuggestions(
                    activeWord = input.activeWord,
                    previousWord = input.previousWord,
                    langCode = settings.activeLanguageCode,
                    limit = 4
                ).map { PredictionSuggestion(it, SuggestionKind.WORD_LOCAL) }
            } else {
                emptyList()
            }

            _uiState.value = _uiState.value.copy(
                suggestions = localSuggestions,
                isLoadingAi = false,
                errorMessage = null
            )

            val contextText = input.beforeCursor.trim()
            val shouldCallAi = settings.aiModelOption != AiModelOption.LOCAL_ONLY &&
                (contextText.length >= 2 || input.activeWord.length >= 2)

            if (!shouldCallAi) return@launch

            delay(AI_DEBOUNCE_MS)
            currentCoroutineContext().ensureActive()

            if (!isNetworkAvailable()) {
                _uiState.value = _uiState.value.copy(
                    isLoadingAi = false,
                    errorMessage = "Нет сети — показаны локальные подсказки"
                )
                return@launch
            }

            _uiState.value = _uiState.value.copy(isLoadingAi = true, errorMessage = null)

            try {
                val aiResult = when (settings.aiModelOption) {
                    AiModelOption.LOCAL_ONLY -> AiPredictionResult(emptyList(), emptyList())
                    AiModelOption.GEMINI_FLASH_LITE -> fetchGemini(
                        primary = flashLiteModel,
                        fallback = null,
                        prompt = buildPrompt(input, settings)
                    )
                    AiModelOption.GEMINI_HYDROGEN -> fetchGemini(
                        primary = hydrogenModel,
                        fallback = flashLiteModel,
                        prompt = buildPrompt(input, settings)
                    )
                    AiModelOption.GEMINI_FLASH -> fetchGemini(
                        primary = flashModel,
                        fallback = flashLiteModel,
                        prompt = buildPrompt(input, settings)
                    )
                    AiModelOption.CUSTOM_ENDPOINT -> fetchCustomEndpoint(
                        prompt = buildPrompt(input, settings),
                        settings = settings
                    )
                }

                currentCoroutineContext().ensureActive()

                val merged = mergeSuggestions(
                    local = localSuggestions,
                    ai = aiResult,
                    includeWords = settings.predictWords,
                    includeSentences = settings.predictSentences
                )
                _uiState.value = _uiState.value.copy(
                    suggestions = merged,
                    isLoadingAi = false,
                    errorMessage = null
                )
            } catch (e: TimeoutCancellationException) {
                Log.w(TAG, "AI prediction timed out", e)
                _uiState.value = _uiState.value.copy(
                    isLoadingAi = false,
                    errorMessage = "Таймаут ответа ИИ"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Firebase AI's generateContentStream Flow.catch wraps upstream cancellations
                // into UnknownException("Something unexpected happened.").
                if (!currentCoroutineContext().isActive || hasCancellationCause(e)) {
                    throw CancellationException("Prediction cancelled", e)
                }
                val root = rootCause(e)
                if (root is SocketTimeoutException || root is TimeoutException) {
                    Log.w(TAG, "AI prediction network timeout: ${root.message}", e)
                    _uiState.value = _uiState.value.copy(
                        isLoadingAi = false,
                        errorMessage = "Таймаут сети при обращении к ИИ"
                    )
                } else {
                    val detail = root.message?.take(70) ?: root.javaClass.simpleName
                    Log.e(TAG, "AI prediction failed (${e.javaClass.simpleName} -> ${root.javaClass.simpleName}: $detail)", e)
                    val userMsg = when {
                        root is IOException -> "Ошибка сети — показаны локальные подсказки"
                        e is UnknownException && e.cause != null -> "ИИ: $detail"
                        else -> e.localizedMessage?.take(90) ?: "Ошибка обращения к ИИ"
                    }
                    _uiState.value = _uiState.value.copy(
                        isLoadingAi = false,
                        errorMessage = userMsg
                    )
                }
            }
        }
    }

    fun learnCommittedWord(word: String, previousWord: String, settings: KeyboardSettings, isPasswordField: Boolean) {
        if (!settings.learnFromInput || isPasswordField) return
        scope.launch {
            repository.learnWord(word, previousWord, settings.activeLanguageCode)
        }
    }

    fun learnSelectedSuggestion(suggestion: PredictionSuggestion, previousWord: String, settings: KeyboardSettings, isPasswordField: Boolean) {
        if (!settings.learnFromInput || isPasswordField) return
        scope.launch {
            if (suggestion.kind == SuggestionKind.SENTENCE_AI) {
                repository.learnPhrase(suggestion.text, settings.activeLanguageCode)
            } else {
                repository.learnWord(suggestion.text, previousWord, settings.activeLanguageCode)
            }
        }
    }

    fun clearLearnedData() {
        scope.launch {
            repository.clearAll()
            lastRequestKey = ""
        }
    }

    private fun buildPrompt(input: InputContextSnapshot, settings: KeyboardSettings): String {
        val snippet = input.beforeCursor.takeLast(140)
        val wantWords = settings.predictWords
        val wantSentences = settings.predictSentences
        val activeInfo = if (input.activeWord.isNotEmpty()) {
            "Current unfinished word: \"${input.activeWord}\"."
        } else {
            "User just typed a space or punctuation; predict the next word."
        }
        return buildString {
            append("You are an inline mobile keyboard autocomplete engine. ")
            append("Primary keyboard language code: ${settings.activeLanguageCode}. ")
            append("Respond strictly with raw JSON object {\"words\": [...], \"sentences\": [...]}. ")
            if (wantWords) {
                append("Provide up to 3 single-word completions/next words in \"words\" (no punctuation, matching language & casing). ")
            } else {
                append("Return an empty array for \"words\". ")
            }
            if (wantSentences) {
                append("Provide up to 2 short natural continuations (2-5 words each, continuing AFTER the typed text) in \"sentences\". ")
            } else {
                append("Return an empty array for \"sentences\". ")
            }
            append(activeInfo)
            append("\nText before cursor:\n\"\"\"$snippet\"\"\"")
        }
    }

    private fun hasCancellationCause(throwable: Throwable): Boolean {
        var cur: Throwable? = throwable
        var depth = 0
        while (cur != null && depth < 10) {
            if (cur is CancellationException) return true
            cur = cur.cause
            depth++
        }
        return false
    }

    private fun rootCause(throwable: Throwable): Throwable {
        var cur = throwable
        var depth = 0
        while (cur.cause != null && cur.cause !== cur && depth < 10) {
            cur = cur.cause!!
            depth++
        }
        return cur
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is UnknownException) {
            val root = rootCause(e)
            if (root is SocketTimeoutException || root is TimeoutException || root is IOException) {
                return true
            }
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun fetchGemini(
        primary: GenerativeModel,
        fallback: GenerativeModel?,
        prompt: String
    ): AiPredictionResult {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        val json = runWithFallback(primary, fallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        return parsePredictionJson(json)
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel?,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            if (fallback == null) throw e
            Log.w(TAG, "Primary Gemini timed out; falling back to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!currentCoroutineContext().isActive || hasCancellationCause(e)) {
                throw CancellationException("Prediction cancelled", e)
            }
            if (fallback == null || !isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary Gemini transient error; falling back to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private suspend fun fetchCustomEndpoint(
        prompt: String,
        settings: KeyboardSettings
    ): AiPredictionResult = withContext(Dispatchers.IO) {
        val rawUrl = settings.customAiBaseUrl.trim()
        require(rawUrl.isNotEmpty()) { "Укажите URL сервера в настройках строки ввода" }
        val normalizedBase = rawUrl.trimEnd('/')
        val fullUrlString = if (normalizedBase.endsWith("/chat/completions")) {
            normalizedBase
        } else if (normalizedBase.endsWith("/v1")) {
            "$normalizedBase/chat/completions"
        } else {
            "$normalizedBase/v1/chat/completions"
        }
        val parsedUri = runCatching { URI(fullUrlString) }.getOrNull()
        val scheme = parsedUri?.scheme?.lowercase()
        require(scheme == "http" || scheme == "https") { "URL должен начинаться с http:// или https://" }

        val modelName = settings.customAiModel.trim().ifEmpty { "gpt-4o-mini" }

        withTimeout(CUSTOM_TIMEOUT_MS) {
            var conn: HttpURLConnection? = null
            try {
                conn = (URL(fullUrlString).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 7_000
                    readTimeout = 10_000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                    if (settings.customAiApiKey.isNotBlank()) {
                        setRequestProperty("Authorization", "Bearer ${settings.customAiApiKey.trim()}")
                    }
                }
                val payload = JSONObject().apply {
                    put("model", modelName)
                    put("temperature", 0.2)
                    put("max_tokens", 160)
                    put("messages", JSONArray().apply {
                        put(JSONObject().apply {
                            put("role", "system")
                            put("content", "Return ONLY valid JSON: {\"words\":[...],\"sentences\":[...]}.")
                        })
                        put(JSONObject().apply {
                            put("role", "user")
                            put("content", prompt)
                        })
                    })
                }
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(payload.toString())
                    writer.flush()
                }
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val body = stream?.let { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use(BufferedReader::readText) }.orEmpty()
                if (code !in 200..299) {
                    error("HTTP $code от своего API")
                }
                val root = JSONObject(body)
                val choices = root.optJSONArray("choices")
                val content = choices
                    ?.optJSONObject(0)
                    ?.optJSONObject("message")
                    ?.optString("content")
                    .orEmpty()
                val jsonSlice = extractJsonObject(content)
                parsePredictionJson(jsonSlice)
            } finally {
                conn?.disconnect()
            }
        }
    }

    private fun extractJsonObject(raw: String): String {
        val trimmed = raw.trim()
        val start = trimmed.indexOf('{')
        val end = trimmed.lastIndexOf('}')
        return if (start >= 0 && end > start) trimmed.substring(start, end + 1) else trimmed
    }

    private fun parsePredictionJson(jsonString: String): AiPredictionResult {
        if (jsonString.isBlank()) return AiPredictionResult(emptyList(), emptyList())
        val obj = JSONObject(jsonString)
        val wordsArr = obj.optJSONArray("words")
        val sentArr = obj.optJSONArray("sentences")
        val words = buildList {
            if (wordsArr != null) {
                for (i in 0 until wordsArr.length().coerceAtMost(4)) {
                    val w = wordsArr.optString(i).trim()
                    if (w.isNotEmpty() && !w.contains('\n')) add(w)
                }
            }
        }
        val sentences = buildList {
            if (sentArr != null) {
                for (i in 0 until sentArr.length().coerceAtMost(3)) {
                    val s = sentArr.optString(i).trim()
                    if (s.isNotEmpty() && !s.contains('\n')) add(s)
                }
            }
        }
        return AiPredictionResult(words = words, sentences = sentences)
    }

    private fun mergeSuggestions(
        local: List<PredictionSuggestion>,
        ai: AiPredictionResult,
        includeWords: Boolean,
        includeSentences: Boolean
    ): List<PredictionSuggestion> {
        val seen = LinkedHashSet<String>()
        val result = mutableListOf<PredictionSuggestion>()
        fun addUnique(item: PredictionSuggestion) {
            val key = item.text.trim().lowercase()
            if (key.isNotEmpty() && seen.add(key)) {
                result.add(item)
            }
        }
        if (includeWords) {
            local.take(2).forEach(::addUnique)
            ai.words.take(3).forEach { addUnique(PredictionSuggestion(it, SuggestionKind.WORD_AI)) }
            local.drop(2).forEach(::addUnique)
        }
        if (includeSentences) {
            ai.sentences.take(2).forEach { addUnique(PredictionSuggestion(it, SuggestionKind.SENTENCE_AI)) }
        }
        return result.take(7)
    }

    private fun isNetworkAvailable(): Boolean = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }.getOrDefault(false)
}
