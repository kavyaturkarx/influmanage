package com.example.ai

import android.util.Log
import com.example.data.models.BrainMessage
import com.example.data.models.CreatorProfile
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

private const val TAG = "InflumanageAI"
private const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
private const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"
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

class InflumanageAiService {

    private val ideaSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Strong, clear content title under 100 characters"),
            "summary" to Schema.string(description = "Concise 2-3 sentence summary of the idea"),
            "targetAudience" to Schema.string(description = "Specific viewer or reader audience"),
            "hook" to Schema.string(description = "Attention-grabbing opening hook for the first 3-5 seconds"),
            "contentFormat" to Schema.string(description = "Matching content format"),
            "valueProposition" to Schema.string(description = "Main value the audience takes away"),
            "thumbnailConcept" to Schema.string(description = "Visual thumbnail or cover concept"),
            "suggestedDuration" to Schema.string(description = "Recommended duration or slide count"),
            "suggestedCta" to Schema.string(description = "Natural closing call to action"),
            "contentStructure" to Schema.array(
                items = Schema.string(),
                description = "5 to 8 sequential outline beats"
            )
        )
    )

    private fun ideaConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = ideaSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun textConfig(level: ThinkingLevel, maxTokens: Int = 8192) = generationConfig {
        maxOutputTokens = maxTokens
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryIdeaModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL_NAME,
            generationConfig = ideaConfig(ThinkingLevel.LOW),
            systemInstruction = content {
                text(
                    "You are an elite creative strategist inside INFLUMANAGE, a refined productivity studio for content creators. " +
                        "Return crisp, original, non-clickbait, practical content ideas tailored strictly to the user's niche, platform, audience, and language."
                )
            }
        )
    }

    private val fallbackIdeaModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL_NAME,
            generationConfig = ideaConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content {
                text(
                    "You are an elite creative strategist inside INFLUMANAGE, a refined productivity studio for content creators. " +
                        "Return crisp, original, non-clickbait, practical content ideas tailored strictly to the user's niche, platform, audience, and language."
                )
            }
        )
    }

    private val primaryScriptModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL_NAME,
            generationConfig = textConfig(ThinkingLevel.LOW, 8192),
            systemInstruction = content {
                text(
                    "You are a senior scriptwriter for top YouTube, Instagram, and podcast creators inside INFLUMANAGE. " +
                        "Write natural, speakable scripts formatted cleanly with section headers (no emojis, no fluff, no meta commentary)."
                )
            }
        )
    }

    private val fallbackScriptModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL_NAME,
            generationConfig = textConfig(ThinkingLevel.MINIMAL, 8192),
            systemInstruction = content {
                text(
                    "You are a senior scriptwriter for top YouTube, Instagram, and podcast creators inside INFLUMANAGE. " +
                        "Write natural, speakable scripts formatted cleanly with section headers (no emojis, no fluff, no meta commentary)."
                )
            }
        )
    }

    private val primaryBrainModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL_NAME,
            generationConfig = textConfig(ThinkingLevel.LOW, 4096),
            systemInstruction = content {
                text(
                    "You are Creator Brain, a personal AI content and business strategist inside INFLUMANAGE. " +
                        "Give calm, strategic, actionable guidance tailored to the creator's profile and workspace context. " +
                        "CRITICAL HONESTY RULE: You do NOT have access to live YouTube, Instagram, Facebook, TikTok, or LinkedIn analytics or connected social accounts. " +
                        "Never fabricate follower counts, revenue figures, or external analytics."
                )
            }
        )
    }

    private val fallbackBrainModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL_NAME,
            generationConfig = textConfig(ThinkingLevel.MINIMAL, 4096),
            systemInstruction = content {
                text(
                    "You are Creator Brain, a personal AI content and business strategist inside INFLUMANAGE. " +
                        "Give calm, strategic, actionable guidance tailored to the creator's profile and workspace context. " +
                        "CRITICAL HONESTY RULE: You do NOT have access to live YouTube, Instagram, Facebook, TikTok, or LinkedIn analytics or connected social accounts. " +
                        "Never fabricate follower counts, revenue figures, or external analytics."
                )
            }
        )
    }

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
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateIdea(request: IdeaRequest): GeneratedIdeaPayload {
        val prompt = """
            Generate ONE high-value, original creator content idea using these exact specifications:
            - Niche: ${request.niche}
            - Platform: ${request.platform}
            - Topic: ${request.topic}
            - Target audience: ${request.targetAudience}
            - Language: ${request.language}
            - Content format: ${request.contentFormat}
            - Content objective: ${request.objective}
            - Preferred tone: ${request.tone}

            Ensure every field is filled thoughtfully in ${request.language}. Keep contentStructure to 5-8 crisp beats.
        """.trimIndent()

        val jsonString = runWithFallback(primaryIdeaModel, fallbackIdeaModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI returned an empty idea response. Please try again.")
        }

        val json = JSONObject(jsonString)
        val structureArray = json.optJSONArray("contentStructure")
        val structure = buildList {
            if (structureArray != null) {
                for (i in 0 until structureArray.length().coerceAtMost(15)) {
                    val beat = structureArray.optString(i).trim()
                    if (beat.isNotEmpty()) add(beat)
                }
            }
        }

        val title = json.optString("title").trim()
        if (title.isEmpty()) {
            throw IllegalStateException("AI response was missing a content title. Please retry.")
        }

        return GeneratedIdeaPayload(
            title = title.take(160),
            summary = json.optString("summary").trim().take(1200),
            targetAudience = json.optString("targetAudience").trim().take(300),
            hook = json.optString("hook").trim().take(600),
            contentFormat = json.optString("contentFormat").trim().ifEmpty { request.contentFormat }.take(80),
            valueProposition = json.optString("valueProposition").trim().take(800),
            thumbnailConcept = json.optString("thumbnailConcept").trim().take(600),
            suggestedDuration = json.optString("suggestedDuration").trim().take(80),
            suggestedCta = json.optString("suggestedCta").trim().take(400),
            contentStructure = structure
        )
    }

    suspend fun generateScriptStream(
        request: ScriptRequest,
        onChunk: (String) -> Unit
    ): String {
        val narrativeGuidance = if (
            request.format.equals("Documentary", ignoreCase = true) ||
            request.format.equals("Storytelling", ignoreCase = true)
        ) {
            "Prioritize cinematic narrative progression, tension arcs, and retention-focused transitions between beats."
        } else {
            "Use crisp spoken transitions and practical clarity suited for camera or microphone delivery."
        }

        val ideaBlock = if (request.ideaContext.isNotBlank()) {
            "\nSource idea context:\n${request.ideaContext}\n"
        } else ""

        val prompt = """
            Write a complete, production-ready creator script with these specifications:
            - Topic: ${request.topic}
            - Platform: ${request.platform}
            - Format: ${request.format}
            - Language: ${request.language}
            - Target duration: ${request.duration}
            - Target audience: ${request.targetAudience}
            - Tone: ${request.tone}
            - Storytelling style: ${request.storytellingStyle}
            - Objective: ${request.objective}
            $ideaBlock
            $narrativeGuidance

            Structure the script clearly using these exact section headings:
            ## Opening Hook
            ## Introduction
            ## Main Content
            ## Supporting Examples
            ## Transitions
            ## Key Takeaways
            ## Conclusion
            ## Call to Action

            Write strictly the script ready to read aloud in ${request.language}. Do not add preamble or disclaimers.
        """.trimIndent()

        val result = runWithFallback(primaryScriptModel, fallbackScriptModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString().trim()
        }

        if (result.isBlank()) {
            throw IllegalStateException("AI returned an empty script. Please try again.")
        }
        return result
    }

    suspend fun applyScriptEditStream(
        currentScript: String,
        action: AiEditAction,
        platform: String,
        language: String,
        onChunk: (String) -> Unit
    ): String {
        val outputContract = if (action.replacesFullScript) {
            "Return ONLY the revised full script ready to replace the editor text. Preserve section headings cleanly and write in $language."
        } else {
            "Return ONLY the requested numbered list of options written in $language, with zero preamble."
        }

        val prompt = """
            Platform: $platform
            Language: $language
            Editing task: ${action.label}
            Instructions: ${action.instruction}
            $outputContract

            Current script:
            ---
            ${currentScript.take(24000)}
            ---
        """.trimIndent()

        val result = runWithFallback(primaryScriptModel, fallbackScriptModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString().trim()
        }

        if (result.isBlank()) {
            throw IllegalStateException("AI returned an empty response. Please try again.")
        }
        return result
    }

    suspend fun streamCreatorBrainReply(
        profile: CreatorProfile?,
        savedIdeaCount: Int,
        savedScriptCount: Int,
        recentIdeaTitles: List<String>,
        recentScriptTitles: List<String>,
        history: List<BrainMessage>,
        userMessage: String,
        onChunk: (String) -> Unit
    ): String {
        val contextSummary = buildString {
            append("Creator workspace context (user-saved data only, no live social APIs):\n")
            if (profile != null) {
                append("- Name: ${profile.fullName} (@${profile.username})\n")
                append("- Niche: ${profile.niche}\n")
                append("- Main platform: ${profile.mainPlatform}\n")
                if (profile.otherPlatforms.isNotEmpty()) {
                    append("- Other platforms: ${profile.otherPlatforms.joinToString(", ")}\n")
                }
                append("- Language: ${profile.preferredLanguage}\n")
                append("- Stage: ${profile.experienceLevel}, self-reported audience range: ${profile.followerRange}\n")
                append("- Primary objective: ${profile.primaryObjective}\n")
                append("- Monthly goals: ${profile.monthlyContentGoal} pieces, +${profile.monthlyFollowerGoal} followers\n")
                append("- Currency preference: ${profile.currencyCode}\n")
            }
            append("- Saved ideas count: $savedIdeaCount\n")
            if (recentIdeaTitles.isNotEmpty()) {
                append("- Recent saved idea titles: ${recentIdeaTitles.joinToString(" | ")}\n")
            }
            append("- Saved scripts count: $savedScriptCount\n")
            if (recentScriptTitles.isNotEmpty()) {
                append("- Recent script titles: ${recentScriptTitles.joinToString(" | ")}\n")
            }
        }

        val chatHistory = history.takeLast(12).map { msg ->
            content(role = if (msg.role == "model") "model" else "user") {
                text(msg.text.take(4000))
            }
        }

        val contextualPrompt = "$contextSummary\nCreator message:\n$userMessage"

        val reply = runWithFallback(primaryBrainModel, fallbackBrainModel) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(contextualPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString().trim()
        }

        if (reply.isBlank()) {
            throw IllegalStateException("Creator Brain returned an empty response. Please try again.")
        }
        return reply
    }
}
