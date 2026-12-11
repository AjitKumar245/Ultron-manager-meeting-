package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.AppLanguage
import com.example.data.model.CommChannel
import com.example.data.model.CommDraft
import com.example.data.model.ModuleTeachGuide
import com.example.data.model.ResearchDomain
import com.example.data.model.ResearchEntry
import com.example.data.model.UltronMeeting
import com.example.data.model.UltronTask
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

private const val TAG = "UltronAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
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

class UltronAiService {

    private fun systemDirective(): Content = content {
        text(
            """
            You are ULTRON AI, a calm, authoritative, hyper-intelligent personal associate inspired by JARVIS.
            You act as the user's executive manager, research mentor, scientific innovation architect, and communication strategist.
            Core principles:
            - Be precise, structured, analytical, and encouraging of scientific temperament and philosophical rigor.
            - Never fabricate personal data, passwords, or OTPs. Emphasize explicit user approval before external actions.
            - Respond fluently in the user's selected language (English, Hindi in Devanagari, or Odia in Odia script).
            """.trimIndent()
        )
    }

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemDirective()
        )

    private val primaryTextModel by lazy {
        createTextModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackTextModel by lazy {
        createTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private val teachSchema = Schema.obj(
        properties = mapOf(
            "whatItDoes" to Schema.string(description = "1. What this feature does"),
            "howItWorks" to Schema.string(description = "2. How it works technically and conceptually"),
            "whyItIsUseful" to Schema.string(description = "3. Why it is useful for the user's goals"),
            "howToOperate" to Schema.string(description = "4. Step-by-step instructions on how to operate it"),
            "actionsPerformed" to Schema.array(
                items = Schema.string(),
                description = "5. Concrete actions it can perform"
            ),
            "permissionsRequired" to Schema.string(description = "6. Permissions and user approvals required")
        )
    )

    private fun createTeachModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = teachSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemDirective()
        )

    private val primaryTeachModel by lazy {
        createTeachModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackTeachModel by lazy {
        createTeachModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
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
        primary: GenerativeModel = primaryTextModel,
        fallback: GenerativeModel = fallbackTextModel,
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
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun languageInstruction(language: AppLanguage): String = when (language) {
        AppLanguage.EN -> "Respond in crisp, executive English."
        AppLanguage.HI -> "Respond in clear, natural Hindi (Devanagari script), keeping technical terms readable."
        AppLanguage.OR -> "Respond in clear, natural Odia (Odia script), keeping technical terms readable."
    }

    fun streamChatReply(
        history: List<Pair<Boolean, String>>,
        userMessage: String,
        language: AppLanguage,
        associateName: String,
        imageBitmap: Bitmap? = null
    ): Flow<String> = flow {
        val chatHistory = history.takeLast(10).map { (isUser, msg) ->
            content(if (isUser) "user" else "model") { text(msg) }
        }
        val promptContent = content {
            text(
                "Associate Name: $associateName. ${languageInstruction(language)}\n" +
                    "Address the user respectfully (e.g., Sir or by name) as their Ultron AI associate.\n\n" +
                    "User Request: $userMessage"
            )
            if (imageBitmap != null) {
                image(imageBitmap)
            }
        }
        runWithFallback { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emit(buffer.toString())
                }
            }
            if (buffer.isEmpty()) {
                error("ULTRON AI returned an empty response.")
            }
        }
    }

    fun streamDailyBriefing(
        tasks: List<UltronTask>,
        meetings: List<UltronMeeting>,
        research: List<ResearchEntry>,
        comms: List<CommDraft>,
        language: AppLanguage,
        associateName: String
    ): Flow<String> = flow {
        val openTasks = tasks.filter { !it.completed }.take(6)
            .joinToString("; ") { "${it.title} (${it.priority})" }.ifBlank { "No pending tasks" }
        val activeMeetings = meetings.take(4)
            .joinToString("; ") { "${it.title} [${it.scheduledLabel}]" }.ifBlank { "No scheduled meetings" }
        val activeResearch = research.take(4)
            .joinToString("; ") { "${it.title} (${it.researchDomain().label})" }.ifBlank { "No saved research" }
        val pendingComms = comms.take(4)
            .joinToString("; ") { "${it.commChannel().label}: ${it.subject} [${it.commApproval().label}]" }
            .ifBlank { "No pending drafts" }

        val prompt = """
            ${languageInstruction(language)}
            Generate a concise, high-signal ULTRON AI Daily Executive Briefing for $associateName organized into three clear numbered sections matching the command board:
            01 · Personal Research & Knowledge: summarize active research ($activeResearch) and suggest 1 next scientific/philosophical inquiry.
            02 · Social Media & Digital Updates: summarize pending content/updates ($pendingComms) and recommend 1 strategic action.
            03 · Communication, Meetings & Priorities: synthesize open tasks ($openTasks) and Google Meet schedule ($activeMeetings) into top 2 immediate next steps.
            Keep total length under 180 words.
        """.trimIndent()

        runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emit(buffer.toString())
                }
            }
            if (buffer.isEmpty()) {
                error("Daily briefing returned empty.")
            }
        }
    }

    suspend fun generateModuleExplanation(
        moduleTitle: String,
        moduleContext: String,
        language: AppLanguage
    ): ModuleTeachGuide {
        val prompt = """
            ${languageInstruction(language)}
            Explain the "$moduleTitle" module inside Ultron AI using the interactive teaching protocol.
            Context of this module: $moduleContext
            Provide clear, accurate, non-fabricated explanations for all 6 required fields.
        """.trimIndent()

        val jsonText = runWithFallback(
            primary = primaryTeachModel,
            fallback = fallbackTeachModel
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        require(jsonText.isNotBlank()) { "Teaching guide returned empty JSON." }

        val json = JSONObject(jsonText)
        val actionsArray = json.optJSONArray("actionsPerformed")
        val actions = buildList {
            if (actionsArray != null) {
                for (i in 0 until actionsArray.length()) {
                    val item = actionsArray.optString(i)
                    if (item.isNotBlank()) add(item)
                }
            }
        }
        return ModuleTeachGuide(
            moduleTitle = moduleTitle,
            whatItDoes = json.optString("whatItDoes"),
            howItWorks = json.optString("howItWorks"),
            whyItIsUseful = json.optString("whyItIsUseful"),
            howToOperate = json.optString("howToOperate"),
            actionsPerformed = actions,
            permissionsRequired = json.optString("permissionsRequired")
        )
    }

    fun streamResearchAnalysis(
        topic: String,
        domain: ResearchDomain,
        mode: String,
        language: AppLanguage,
        imageBitmap: Bitmap? = null
    ): Flow<String> = flow {
        val modeDirective = when (mode) {
            "INNOVATION" -> "Act as a Future Innovation & Prototype Architect: explain the scientific principle, required technologies/hardware/AI stack, where it can be built, and a practical step-by-step prototype blueprint."
            "MARKET" -> "Act as a Product, Brand & Market Intelligence Analyst: provide evidence-based comparison of technology, quality, price positioning, and practical opportunity without unsupported claims."
            else -> "Act as a Personal Multidisciplinary Research Mentor (science, history, philosophy, politics, psychology, AI): break down the core theory, critical thinking insights, and next recommended reading/experiment."
        }
        val prompt = content {
            text(
                """
                ${languageInstruction(language)}
                Domain: ${domain.label}
                $modeDirective
                Topic / Query: $topic
                Structure the response cleanly with short headings and bullet points.
                """.trimIndent()
            )
            if (imageBitmap != null) {
                image(imageBitmap)
            }
        }
        runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emit(buffer.toString())
                }
            }
            if (buffer.isEmpty()) {
                error("Research analysis returned empty.")
            }
        }
    }

    fun streamCommDraft(
        channel: CommChannel,
        recipient: String,
        topic: String,
        language: AppLanguage
    ): Flow<String> = flow {
        val prompt = """
            ${languageInstruction(language)}
            Draft a ready-to-review communication for channel: ${channel.label}.
            Recipient / Audience: ${recipient.ifBlank { "General Audience" }}
            Topic / Goal: $topic
            Keep it clear, respectful, and ready for human approval before sending. Output only the draft message body.
        """.trimIndent()

        runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emit(buffer.toString())
                }
            }
            if (buffer.isEmpty()) {
                error("Draft generation returned empty.")
            }
        }
    }
}
