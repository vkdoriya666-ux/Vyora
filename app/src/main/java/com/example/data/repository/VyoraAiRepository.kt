package com.example.data.repository

import android.util.Log
import com.example.data.model.AiBlueprintResult
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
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

private const val TAG = "VyoraAiRepo"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

class VyoraAiRepository {

    private val blueprintSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "A futuristic, concise name (2-6 words)"),
            "theme" to Schema.string(description = "A short theme or archetype tag (1-3 words)"),
            "summary" to Schema.string(description = "A vivid 2-sentence overview"),
            "details" to Schema.string(description = "Key features, mechanics, or lore bullets separated by newlines")
        )
    )

    private fun createStructuredModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content {
                text(
                    "You are VYORA Architect, the creative engine for a futuristic social universe game. " +
                        "Respond concisely, imaginatively, and without clichés."
                )
            },
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = blueprintSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content {
                text(
                    "You are a concise, charismatic AI companion inside the VYORA futuristic social universe. " +
                        "Stay in character and keep responses under 4 sentences."
                )
            },
            generationConfig = generationConfig {
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryStructured by lazy {
        createStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }
    private val fallbackStructured by lazy {
        createStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }
    private val primaryChat by lazy {
        createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }
    private val fallbackChat by lazy {
        createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel, String) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary, PRIMARY_MODEL) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback, FALLBACK_MODEL) }
    }

    suspend fun generateBlueprint(
        creationType: String,
        userPrompt: String,
        onStreamChunk: (String) -> Unit = {}
    ): Result<AiBlueprintResult> {
        return try {
            val fullPrompt = "Create a $creationType blueprint for VYORA based on: $userPrompt"
            val result = runWithFallback(primaryStructured, fallbackStructured) { model, usedModel ->
                val buffer = StringBuilder()
                model.generateContentStream(fullPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        onStreamChunk(buffer.toString())
                    }
                }
                val rawJson = buffer.toString()
                if (rawJson.isBlank()) {
                    throw IllegalStateException("AI model returned an empty response.")
                }
                val obj = JSONObject(rawJson)
                AiBlueprintResult(
                    title = obj.getString("title").take(80),
                    theme = obj.getString("theme").take(40),
                    summary = obj.getString("summary").take(500),
                    details = obj.getString("details").take(2000),
                    modelName = usedModel
                )
            }
            Result.success(result)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI blueprint generation timed out", e)
            Result.failure(Exception("Generation timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI blueprint generation failed", e)
            Result.failure(e)
        }
    }

    suspend fun chatWithCompanion(
        companionName: String,
        personality: String,
        message: String,
        onStreamChunk: (String) -> Unit = {}
    ): Result<String> {
        return try {
            val prompt = "Character: $companionName. Personality: $personality. Explorer says: $message"
            val reply = runWithFallback(primaryChat, fallbackChat) { model, _ ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        onStreamChunk(buffer.toString())
                    }
                }
                buffer.toString()
            }
            if (reply.isBlank()) {
                Result.failure(IllegalStateException("Companion returned an empty response."))
            } else {
                Result.success(reply)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Companion chat timed out", e)
            Result.failure(Exception("Companion response timed out. Try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Companion chat failed", e)
            Result.failure(e)
        }
    }
}
