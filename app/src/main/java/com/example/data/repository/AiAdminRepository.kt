package com.example.data.repository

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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiAdminRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

data class SmartAnalyticsInsight(
    val executiveSummary: String,
    val healthScore: Int,
    val keyFindings: List<String>,
    val recommendedActions: List<String>,
    val riskAlerts: List<String>
)

class AiAdminRepository {

    private fun buildChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "You are the MovieGhor Enterprise OTT Super-Admin Copilot. " +
                        "Assist administrators with catalog curation, content quality, streaming diagnostics, " +
                        "community moderation policies, RBAC governance, and analytics interpretation. " +
                        "Be concise, factual, and never invent live database metrics not supplied in context."
                )
            }
        )

    private val primaryChatModel by lazy {
        buildChatModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackChatModel by lazy {
        buildChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val insightsSchema = Schema.obj(
        properties = mapOf(
            "executiveSummary" to Schema.string(description = "2-sentence summary of platform state"),
            "healthScore" to Schema.integer(description = "Overall catalog & ops score from 0 to 100"),
            "keyFindings" to Schema.array(items = Schema.string(), description = "3 concrete findings from metrics"),
            "recommendedActions" to Schema.array(items = Schema.string(), description = "3 prioritized admin actions"),
            "riskAlerts" to Schema.array(items = Schema.string(), description = "Operational or moderation risks detected")
        )
    )

    private fun buildInsightsModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = insightsSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryInsightsModel by lazy {
        buildInsightsModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackInsightsModel by lazy {
        buildInsightsModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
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
            Log.w(TAG, "Primary model timed out; failing over to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient failure; failing over to gemini-3.5-flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun streamAssistantReply(
        history: List<Content>,
        userPrompt: String
    ): Flow<String> = flow {
        val fullText = runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val chat = model.startChat(history = history)
            val buffer = StringBuilder()
            chat.sendMessageStream(userPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emit(buffer.toString())
                }
            }
            buffer.toString()
        }
        if (fullText.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response.")
        }
    }

    suspend fun generateSmartInsights(metricsContext: String): SmartAnalyticsInsight {
        val prompt = """
            Analyze the following real-time MovieGhor Admin platform snapshot and return structured insights.
            If counts are zero, accurately reflect that the catalog/operations are newly initialized and suggest setup actions.
            Platform Snapshot:
            $metricsContext
        """.trimIndent()

        val rawJson = runWithFallback(primaryInsightsModel, fallbackInsightsModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (rawJson.isBlank()) {
            throw IllegalStateException("Gemini returned empty structured insights JSON.")
        }
        val json = JSONObject(rawJson)
        val findingsArr = json.optJSONArray("keyFindings")
        val actionsArr = json.optJSONArray("recommendedActions")
        val risksArr = json.optJSONArray("riskAlerts")

        return SmartAnalyticsInsight(
            executiveSummary = json.optString("executiveSummary", "Analysis complete."),
            healthScore = json.optInt("healthScore", 80).coerceIn(0, 100),
            keyFindings = findingsArr?.let { arr -> (0 until arr.length()).map { arr.optString(it) } } ?: emptyList(),
            recommendedActions = actionsArr?.let { arr -> (0 until arr.length()).map { arr.optString(it) } } ?: emptyList(),
            riskAlerts = risksArr?.let { arr -> (0 until arr.length()).map { arr.optString(it) } } ?: emptyList()
        )
    }
}
