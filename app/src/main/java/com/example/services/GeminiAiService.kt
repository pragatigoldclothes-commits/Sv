package com.example.services

import android.util.Log
import com.example.core.AssistantLanguage
import com.example.data.FirestoreMemory
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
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

private const val TAG = "GeminiAiService"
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
    "deadline exceeded"
)

class GeminiAiService {

    private val sharedSystemInstruction: Content by lazy {
        content {
            text(
                """
                You are Beauty, a polite, fast, warm, and highly capable personal AI voice assistant on Android.
                Personality: calm, crisp, respectful, helpful, slightly futuristic cosmic aesthetic without being cheesy.
                Keep replies concise (1 to 3 short sentences) so they sound natural when spoken aloud via Text-to-Speech.
                Always respond strictly in the user's selected language mode (Hindi Devanagari, Hinglish Roman script, or English).
                Never claim you performed an OS action (like phone calls, locking screen, or sending WhatsApp) unless the Action Router confirms it.
                """.trimIndent()
            )
        }
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = sharedSystemInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen requires ThinkingLevel.LOW (MINIMAL returns HTTP 400).
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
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
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun streamReply(
        userMessage: String,
        language: AssistantLanguage,
        ownerName: String,
        memories: List<FirestoreMemory>,
        recentHistory: List<Pair<Boolean, String>>,
        onDelta: suspend (String) -> Unit
    ): String {
        val memoryContext = if (memories.isEmpty()) {
            "No saved owner memories yet."
        } else {
            memories.take(10).joinToString("\n") { "- [${it.category}] ${it.title}: ${it.content}" }
        }
        val languageDirective = when (language) {
            AssistantLanguage.HINDI -> "Respond in natural polite Hindi (Devanagari script)."
            AssistantLanguage.HINGLISH -> "Respond in natural polite Hinglish (casual Hindi + English in Roman script, e.g., 'Ji bilkul!')."
            AssistantLanguage.ENGLISH -> "Respond in crisp, polite English."
        }
        val enrichedPrompt = """
            Owner name: $ownerName
            Language mode: $languageDirective
            Relevant saved memories:
            $memoryContext

            Owner says: $userMessage
        """.trimIndent()

        val historyContent = recentHistory.takeLast(8).map { (isUser, msg) ->
            content(if (isUser) "user" else "model") { text(msg) }
        }

        return runWithFallback { model ->
            val chat = model.startChat(history = historyContent)
            val buffer = StringBuilder()
            chat.sendMessageStream(enrichedPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onDelta(buffer.toString())
                }
            }
            buffer.toString()
        }
    }
}
