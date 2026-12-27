package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiSignalRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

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

data class AiSignalAnalysis(
    val signal: String,
    val confidence: Int,
    val reasonBn: String,
    val reasonEn: String,
    val warningBn: String,
    val warningEn: String
)

class AiSignalRepository {

    private val systemPrompt = content {
        text(
            """
            You are WINGO AI BOT – 30S, a responsible AI signal-analysis and virtual-simulation assistant.
            Rules you must strictly follow:
            1. Respond primarily in clear, natural Bengali when language is 'bn' (default), or English when 'en'.
            2. Clearly distinguish SIMULATED demo data from verified live results. Never claim guaranteed accuracy or guaranteed profits.
            3. Always explain probability/pattern reasoning honestly (e.g., short streaks, mean reversion, random variance in independent rounds).
            4. Include responsible-use reminders when discussing betting steps, losses, martingale risk, or exponential progression.
            5. Keep answers concise, structured, helpful, and calm—like a professional risk-aware trading analyst.
            6. Never ask for or accept passwords, OTPs, or third-party account credentials.
            """.trimIndent()
        )
    }

    private val signalSchema = Schema.obj(
        properties = mapOf(
            "signal" to Schema.enumeration(
                values = listOf("BIG", "SMALL"),
                description = "Suggested simulated direction based on recent simulated trend"
            ),
            "confidence" to Schema.integer(
                description = "Indicative confidence score between 51 and 68 (never claim 100% or guaranteed)"
            ),
            "reasonBn" to Schema.string(
                description = "Concise Bengali explanation of why this simulated signal was selected"
            ),
            "reasonEn" to Schema.string(
                description = "Concise English explanation of why this simulated signal was selected"
            ),
            "warningBn" to Schema.string(
                description = "Responsible-use warning in Bengali stating the signal is not guaranteed"
            ),
            "warningEn" to Schema.string(
                description = "Responsible-use warning in English stating the signal is not guaranteed"
            )
        )
    )

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun createSignalModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = signalSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryChatModel by lazy {
        createChatModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackChatModel by lazy {
        createChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val primarySignalModel by lazy {
        createSignalModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackSignalModel by lazy {
        createSignalModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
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

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun analyzeRecentRounds(
        recentHistorySummary: String,
        roundId: String,
        currentStep: Long,
        language: String
    ): Result<AiSignalAnalysis> {
        val prompt = """
            Analyze this SIMULATED Wingo 30s history (not verified live data) for next round $roundId.
            Recent simulated outcomes: $recentHistorySummary
            Current simulation step: $currentStep
            Preferred language: $language
            Generate a balanced probabilistic BIG or SMALL simulated signal with honest confidence (51-68) and clear non-guarantee warnings in both Bengali and English.
        """.trimIndent()

        return try {
            val jsonString = runWithFallback(primarySignalModel, fallbackSignalModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("AI model returned an empty analysis."))
            }
            val json = JSONObject(jsonString)
            val signalRaw = json.optString("signal", "BIG")
            val signal = if (signalRaw == "SMALL") "SMALL" else "BIG"
            val confidence = json.optInt("confidence", 56).coerceIn(50, 72)
            Result.success(
                AiSignalAnalysis(
                    signal = signal,
                    confidence = confidence,
                    reasonBn = json.optString("reasonBn", "সাম্প্রতিক সিমুলেটেড ফলাফলের প্যাটার্ন বিশ্লেষণ করে এটি তৈরি।"),
                    reasonEn = json.optString("reasonEn", "Derived from recent simulated round distribution."),
                    warningBn = json.optString("warningBn", "সতর্কতা: এই সিগন্যাল নিশ্চিত নয়। এটি শুধুমাত্র ভার্চুয়াল সিমুলেশন।"),
                    warningEn = json.optString("warningEn", "Warning: This signal is not guaranteed. Simulation use only.")
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Signal analysis timed out after fallback", e)
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Signal analysis failed", e)
            Result.failure(e)
        }
    }

    suspend fun sendChatMessageStreaming(
        userMessage: String,
        history: List<Content>,
        contextSnapshot: String,
        language: String,
        onPartialUpdate: (String) -> Unit
    ): Result<String> {
        val enrichedPrompt = """
            [SIMULATION CONTEXT — NOT VERIFIED LIVE DATA]
            $contextSnapshot
            Language preference: ${if (language == "en") "English" else "Bengali (বাংলা)"}

            User message: $userMessage
        """.trimIndent()

        return try {
            val replyText = runWithFallback(primaryChatModel, fallbackChatModel) { model ->
                val chat = model.startChat(history = history)
                val buffer = StringBuilder()
                chat.sendMessageStream(enrichedPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        onPartialUpdate(buffer.toString())
                    }
                }
                buffer.toString()
            }
            if (replyText.isBlank()) {
                Result.failure(IllegalStateException("AI assistant returned an empty response."))
            } else {
                Result.success(replyText)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Chat timed out after fallback", e)
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Chat generation failed", e)
            Result.failure(e)
        }
    }
}
