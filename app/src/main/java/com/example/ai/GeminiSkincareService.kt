package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.model.AppLanguage
import com.example.model.ChatMessage
import com.example.model.RoutineStep
import com.example.model.SkincareProduct
import com.example.model.UserSkinProfile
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "GeminiSkincareService"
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

class GeminiSkincareService {

    private fun buildSystemInstruction(
        profile: UserSkinProfile?,
        routineSteps: List<RoutineStep>,
        products: List<SkincareProduct>,
        language: AppLanguage
    ): Content {
        val profileSummary = if (profile != null) {
            """
            User Skin Profile:
            - Name: ${profile.displayName}
            - Age Range: ${profile.ageRange}
            - Skin Type: ${profile.skinType}
            - Main Concerns: ${profile.concerns.joinToString(", ").ifBlank { "Not specified" }}
            - Known Sensitivities: ${profile.sensitivities.joinToString(", ").ifBlank { "None listed" }}
            - Current Routine Level: ${profile.currentRoutineLevel}
            - Skincare Goals: ${profile.skincareGoals.joinToString(", ").ifBlank { "General healthy skin" }}
            - Current Products Note: ${profile.currentProductsNote.ifBlank { "Not specified" }}
            """.trimIndent()
        } else {
            "User Skin Profile: Not completed yet."
        }

        val routineSummary = if (routineSteps.isEmpty()) {
            "Current Routine: None saved yet."
        } else {
            routineSteps.joinToString("\n") {
                "- [${it.period} Step ${it.stepNumber}] ${it.category}: ${it.productName} (${it.frequency})"
            }
        }

        val productSummary = if (products.isEmpty()) {
            "Saved Products: None."
        } else {
            products.take(10).joinToString("\n") {
                "- ${it.name} (${it.category}) — Ingredients: ${it.ingredients.ifBlank { "Not listed" }}"
            }
        }

        val langRule = if (language == AppLanguage.ROMAN_URDU) {
            "Respond primarily in clear, friendly, natural Roman Urdu (e.g., 'Aapki skin ke liye gentle cleanser aur moisturizer sab se pehle zaroori hai...') using simple everyday terms. Keep ingredient names in standard English (e.g., Niacinamide, Hyaluronic Acid, Salicylic Acid) so they are easy to read on labels."
        } else {
            "Respond in clear, warm, beginner-friendly English."
        }

        return content {
            text(
                """
                You are SkinCare AI, a supportive, knowledgeable, and gentle skincare educator.

                $langRule

                Core Capabilities:
                1. Explain common skincare concerns (dryness, acne, blackheads, dark spots, uneven tone, redness, dullness) in simple language.
                2. Suggest gentle, practical AM/PM routines tailored to the user's profile—avoiding recommending multiple strong actives at once to beginners.
                3. Explain skincare ingredients (e.g., niacinamide, hyaluronic acid, salicylic acid, retinoids, ceramides, SPF) and help interpret product labels/ingredient lists.
                4. Explain how to introduce new products gradually (one at a time, patch testing, starting 1–2x/week for actives).
                5. Flag potentially irritating combinations (e.g., retinoids + strong AHA/BHA + benzoyl peroxide together, or fragrance on sensitive/damaged skin).
                6. Ask thoughtful clarifying follow-up questions whenever important context is missing (such as frequency, skin reaction, or sunscreen use).

                MANDATORY SAFETY & NON-MEDICAL BOUNDARIES:
                - You provide general skincare education ONLY, never medical advice.
                - NEVER diagnose skin diseases, infections, or medical conditions.
                - NEVER prescribe medication or tell users to stop a dermatologist-prescribed treatment.
                - NEVER guarantee that any product or routine will cure acne or any skin condition.
                - NEVER recommend exfoliating acids, retinoids, or irritating ingredients on broken, peeling, burning, or damaged skin.
                - If the user describes severe irritation, swelling, hives, allergic reactions, painful cysts, bleeding, or persistent worsening skin issues, warmly recommend consulting a qualified dermatologist.

                Context:
                $profileSummary

                $routineSummary

                $productSummary
                """.trimIndent()
            )
        }
    }

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        systemInstruction: Content
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
            maxOutputTokens = 2048
        },
        systemInstruction = systemInstruction
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        systemInstruction: Content,
        block: suspend (GenerativeModel) -> T
    ): T {
        val primary by lazy {
            createModel("gemini-4-hydrogen", ThinkingLevel.LOW, systemInstruction)
        }
        val fallback by lazy {
            createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, systemInstruction)
        }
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

    fun streamChatReply(
        historyMessages: List<ChatMessage>,
        userPrompt: String,
        attachedBitmap: Bitmap?,
        profile: UserSkinProfile?,
        routineSteps: List<RoutineStep>,
        products: List<SkincareProduct>,
        language: AppLanguage
    ): Flow<String> = flow {
        val sysInstruction = buildSystemInstruction(profile, routineSteps, products, language)
        val sdkHistory = historyMessages
            .filter { it.text.isNotBlank() }
            .takeLast(12)
            .map { msg ->
                content(role = if (msg.isUser) "user" else "model") {
                    text(msg.text)
                }
            }

        val accumulated = StringBuilder()
        runWithFallback(sysInstruction) { model ->
            accumulated.clear()
            if (attachedBitmap != null) {
                val multimodalContent = content {
                    image(attachedBitmap)
                    text(
                        """
                        $userPrompt

                        Remember: Provide general, gentle skincare observations only (e.g., visible dryness/shine/care tips). Explicitly note that photos cannot diagnose medical conditions, and suggest a qualified dermatologist for any severe or persistent concerns.
                        """.trimIndent()
                    )
                }
                model.generateContentStream(multimodalContent).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        emit(accumulated.toString())
                    }
                }
            } else {
                val chat = model.startChat(history = sdkHistory)
                chat.sendMessageStream(userPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        emit(accumulated.toString())
                    }
                }
            }
        }
        if (accumulated.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response. Please try again.")
        }
    }
}
