package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.domain.model.EffortLevel
import com.example.domain.model.GroundingSource
import com.example.domain.model.HandoffSpecResult
import com.example.domain.model.JsonOutputPreset
import com.example.domain.model.SafetyPreset
import com.example.domain.model.SmartStackResult
import com.example.domain.model.StudioAttachment
import com.example.domain.model.StudioMessage
import com.example.domain.model.StudioModelOption
import com.example.domain.model.StudioRunSettings
import com.example.domain.model.StuckStepsResult
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.HarmBlockThreshold
import com.google.firebase.ai.type.HarmCategory
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.SafetySetting
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "NexoraAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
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

data class StudioStreamUpdate(
    val text: String,
    val thoughtSummary: String,
    val activeModelId: String,
    val modelVersion: String,
    val wasFallback: Boolean,
    val groundingSources: List<GroundingSource>,
    val promptTokens: Int = 0,
    val outputTokens: Int = 0,
    val thoughtTokens: Int = 0,
    val totalTokens: Int = 0,
    val latencyMs: Long = 0L
)

@Singleton
class NexoraAiService @Inject constructor(
    private val multiProviderAiClient: MultiProviderAiClient
) {

    // --- Schemas for Workspace Tools & Studio JSON Output ---
    private val smartStackSchema = Schema.obj(
        properties = mapOf(
            "stackTitle" to Schema.string(description = "Short punchy name for the Smart Stack"),
            "summary" to Schema.string(description = "One-sentence goal overview"),
            "tools" to Schema.array(
                items = Schema.string(),
                description = "3 to 6 recommended apps or tools"
            ),
            "steps" to Schema.array(
                items = Schema.string(),
                description = "3 to 5 crisp, ordered action steps"
            ),
            "estimatedMinutes" to Schema.integer(description = "Estimated minutes to complete")
        )
    )

    private val stuckStepsSchema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(description = "Encouraging 3-6 word header"),
            "steps" to Schema.array(
                items = Schema.string(),
                description = "Exactly 3 concrete, immediately doable unblock steps"
            )
        )
    )

    private val handoffSpecSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short spec title"),
            "overview" to Schema.string(description = "Concise implementation summary"),
            "designTokens" to Schema.array(
                items = Schema.string(),
                description = "3 to 6 key spacing, color, border, or typography tokens"
            ),
            "components" to Schema.array(
                items = Schema.string(),
                description = "3 to 6 Jetpack Compose or UI component breakdowns"
            ),
            "codeSnippet" to Schema.string(description = "Clean, starter Jetpack Compose Kotlin snippet")
        )
    )

    private val actionPlanSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Concise plan title"),
            "summary" to Schema.string(description = "Executive summary"),
            "steps" to Schema.array(items = Schema.string(), description = "Ordered action steps"),
            "risks" to Schema.array(items = Schema.string(), description = "Key risks to watch")
        )
    )

    private val taskListSchema = Schema.obj(
        properties = mapOf(
            "listName" to Schema.string(description = "Task list heading"),
            "tasks" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(),
                        "priority" to Schema.enumeration(listOf("HIGH", "MEDIUM", "LOW")),
                        "minutes" to Schema.integer()
                    )
                )
            )
        )
    )

    private val techSpecSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(),
            "architecture" to Schema.string(),
            "components" to Schema.array(items = Schema.string()),
            "apiNotes" to Schema.array(items = Schema.string()),
            "sampleCode" to Schema.string()
        )
    )

    private fun resolveThinkingLevel(model: StudioModelOption, effort: EffortLevel): ThinkingLevel =
        when (StudioAiConfig.thinkingLevelName(model, effort)) {
            "MINIMAL" -> ThinkingLevel.MINIMAL
            "MEDIUM" -> ThinkingLevel.MEDIUM
            "HIGH" -> ThinkingLevel.HIGH
            else -> ThinkingLevel.LOW
        }

    private fun buildSafetySettings(preset: SafetyPreset): List<SafetySetting> {
        val threshold = when (preset) {
            SafetyPreset.STRICT -> HarmBlockThreshold.LOW_AND_ABOVE
            SafetyPreset.BALANCED -> HarmBlockThreshold.MEDIUM_AND_ABOVE
            SafetyPreset.RELAXED -> HarmBlockThreshold.ONLY_HIGH
        }
        return listOf(
            SafetySetting(HarmCategory.HARASSMENT, threshold),
            SafetySetting(HarmCategory.HATE_SPEECH, threshold),
            SafetySetting(HarmCategory.SEXUALLY_EXPLICIT, threshold),
            SafetySetting(HarmCategory.DANGEROUS_CONTENT, threshold)
        )
    }

    private fun buildPlaygroundModel(
        modelOption: StudioModelOption,
        settings: StudioRunSettings,
        effectiveSystemInstruction: String
    ): GenerativeModel {
        val level = resolveThinkingLevel(modelOption, settings.effort)
        val hasJsonSchema = settings.jsonPreset != JsonOutputPreset.OFF
        val schema = when (settings.jsonPreset) {
            JsonOutputPreset.ACTION_PLAN -> actionPlanSchema
            JsonOutputPreset.TASK_LIST -> taskListSchema
            JsonOutputPreset.TECH_SPEC -> techSpecSchema
            JsonOutputPreset.OFF -> null
        }

        // Gemini rejects combining responseSchema/JSON mime type with Search/CodeExecution tools
        val tools: List<Tool>? = if (hasJsonSchema) {
            null
        } else {
            buildList {
                if (settings.enableGoogleSearch && modelOption.supportsSearch) {
                    add(Tool.googleSearch())
                }
                if (settings.enableUrlContext) {
                    add(Tool.urlContext())
                }
                if (settings.enableCodeExecution && modelOption.supportsCodeExecution) {
                    add(Tool.codeExecution())
                }
            }.takeIf { it.isNotEmpty() }
        }

        val config = generationConfig {
            temperature = settings.temperature.coerceIn(0f, 2f)
            topP = settings.topP.coerceIn(0.05f, 1f)
            maxOutputTokens = settings.maxOutputTokens.coerceIn(512, 16384)
            if (settings.stopSequences.isNotEmpty()) {
                stopSequences = settings.stopSequences.take(5)
            }
            if (schema != null) {
                responseMimeType = "application/json"
                responseSchema = schema
            }
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
                includeThoughts = settings.includeThoughts
            }
        }

        val sysContent: Content? = effectiveSystemInstruction.trim().takeIf { it.isNotEmpty() }?.let {
            content("system") { text(it) }
        }

        return Firebase.ai.generativeModel(
            modelName = modelOption.modelId,
            generationConfig = config,
            safetySettings = buildSafetySettings(settings.safetyPreset),
            tools = tools,
            systemInstruction = sysContent
        )
    }

    /**
     * Real multi-model, multi-turn streaming execution engine for the Google AI Studio Playground.
     * Switches the exact underlying Gemini model ID, thinking effort level, tools, safety preset,
     * system instruction, sampling params, and multimodal inline attachments per request.
     */
    suspend fun streamPlaygroundReply(
        settings: StudioRunSettings,
        effectiveSystemInstruction: String,
        history: List<StudioMessage>,
        userPrompt: String,
        attachments: List<StudioAttachment>,
        apiKeyOverride: String? = null,
        onStreamUpdate: (StudioStreamUpdate) -> Unit
    ): Result<StudioStreamUpdate> {
        val startedMs = System.currentTimeMillis()
        val chosen = settings.model

        // If non-Gemini (OpenRouter or Groq), route via MultiProviderAiClient
        if (chosen.provider != com.example.domain.model.AiProvider.GEMINI) {
            return try {
                val effectiveKey = multiProviderAiClient.resolveEffectiveApiKey(chosen.provider, apiKeyOverride)
                val fullMessages = history.filter { !it.isError && it.text.isNotBlank() } +
                    StudioMessage(role = "user", text = userPrompt)

                val res = multiProviderAiClient.streamChatCompletion(
                    modelOption = chosen,
                    apiKey = effectiveKey,
                    messages = fullMessages,
                    systemInstruction = effectiveSystemInstruction,
                    settings = settings,
                    attachments = attachments,
                    onChunk = { accumulated, _ ->
                        onStreamUpdate(
                            StudioStreamUpdate(
                                text = accumulated,
                                thoughtSummary = "",
                                activeModelId = chosen.modelId,
                                modelVersion = chosen.modelId,
                                wasFallback = false,
                                groundingSources = emptyList(),
                                promptTokens = 0,
                                outputTokens = (accumulated.length / 4).coerceAtLeast(1),
                                thoughtTokens = 0,
                                totalTokens = (accumulated.length / 4).coerceAtLeast(1),
                                latencyMs = System.currentTimeMillis() - startedMs
                            )
                        )
                    }
                )
                Result.success(
                    StudioStreamUpdate(
                        text = res.text,
                        thoughtSummary = "",
                        activeModelId = res.modelId,
                        modelVersion = res.modelId,
                        wasFallback = false,
                        groundingSources = emptyList(),
                        promptTokens = res.promptTokens,
                        outputTokens = res.completionTokens,
                        thoughtTokens = 0,
                        totalTokens = res.totalTokens,
                        latencyMs = res.latencyMs
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "External AI provider ${chosen.provider.displayName} failed", e)
                Result.failure(e)
            }
        }

        val sdkHistory = history
            .filter { !it.isError && it.text.isNotBlank() }
            .takeLast(24)
            .map { msg ->
                content(if (msg.role == "model") "model" else "user") {
                    text(msg.text)
                }
            }

        val userContent = content("user") {
            attachments.forEach { att ->
                when {
                    att.textSnippet != null -> {
                        text("\n--- Attached file: ${att.displayName} (${att.mimeType}) ---\n${att.textSnippet}\n--- End attachment ---\n")
                    }
                    att.inlineBytes != null -> {
                        inlineData(att.inlineBytes, att.mimeType)
                    }
                }
            }
            val finalText = userPrompt.trim().ifBlank {
                "Analyze the attached ${if (attachments.size == 1) "file" else "files"} carefully."
            }
            text(finalText)
        }

        suspend fun executeAttempt(
            modelOption: StudioModelOption,
            isFallback: Boolean,
            timeoutMs: Long
        ): StudioStreamUpdate = withTimeout(timeoutMs) {
            val model = buildPlaygroundModel(modelOption, settings, effectiveSystemInstruction)
            val chat = model.startChat(history = sdkHistory)
            val textBuf = StringBuilder()
            val thoughtBuf = StringBuilder()
            val sourcesMap = linkedMapOf<String, GroundingSource>()
            var modelVersion = modelOption.modelId
            var promptTokens = 0
            var outputTokens = 0
            var thoughtTokens = 0
            var totalTokens = 0

            chat.sendMessageStream(userContent).collect { chunk ->
                val mv = chunk.modelVersion
                if (!mv.isNullOrBlank()) modelVersion = mv

                val usage = chunk.usageMetadata
                if (usage != null) {
                    promptTokens = usage.promptTokenCount
                    outputTokens = usage.candidatesTokenCount ?: outputTokens
                    thoughtTokens = usage.thoughtsTokenCount
                    totalTokens = usage.totalTokenCount
                }

                val thoughtDelta = chunk.thoughtSummary
                if (!thoughtDelta.isNullOrEmpty()) {
                    thoughtBuf.append(thoughtDelta)
                }

                chunk.candidates.firstOrNull()?.groundingMetadata?.groundingChunks?.forEach { gChunk ->
                    val web = gChunk.web
                    val url = web?.uri
                    if (!url.isNullOrBlank() && url !in sourcesMap) {
                        sourcesMap[url] = GroundingSource(
                            title = web.title?.takeIf { it.isNotBlank() } ?: web.domain.orEmpty().ifBlank { url },
                            url = url,
                            domain = web.domain.orEmpty()
                        )
                    }
                }

                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    textBuf.append(delta)
                }

                if (textBuf.isNotEmpty() || thoughtBuf.isNotEmpty()) {
                    onStreamUpdate(
                        StudioStreamUpdate(
                            text = textBuf.toString(),
                            thoughtSummary = thoughtBuf.toString(),
                            activeModelId = modelOption.modelId,
                            modelVersion = modelVersion,
                            wasFallback = isFallback,
                            groundingSources = sourcesMap.values.toList(),
                            promptTokens = promptTokens,
                            outputTokens = outputTokens,
                            thoughtTokens = thoughtTokens,
                            totalTokens = totalTokens,
                            latencyMs = System.currentTimeMillis() - startedMs
                        )
                    )
                }
            }

            StudioStreamUpdate(
                text = textBuf.toString().trim(),
                thoughtSummary = thoughtBuf.toString().trim(),
                activeModelId = modelOption.modelId,
                modelVersion = modelVersion,
                wasFallback = isFallback,
                groundingSources = sourcesMap.values.toList(),
                promptTokens = promptTokens,
                outputTokens = outputTokens,
                thoughtTokens = thoughtTokens,
                totalTokens = totalTokens,
                latencyMs = System.currentTimeMillis() - startedMs
            )
        }

        return try {
            val result = try {
                executeAttempt(chosen, isFallback = false, timeoutMs = settings.effort.timeoutMs)
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                if (chosen == StudioModelOption.FLASH_LITE) throw e
                Log.w(TAG, "Playground ${chosen.modelId} timed out; falling back to flash-lite", e)
                executeAttempt(StudioModelOption.FLASH_LITE, isFallback = true, timeoutMs = 35_000L)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isTransientFailure(e) || chosen == StudioModelOption.FLASH_LITE) throw e
                Log.w(TAG, "Playground ${chosen.modelId} transient error; falling back to flash-lite", e)
                executeAttempt(StudioModelOption.FLASH_LITE, isFallback = true, timeoutMs = 35_000L)
            }

            if (result.text.isBlank()) {
                Result.failure(IllegalStateException("${chosen.displayName} returned an empty response. Try adjusting Effort or Prompt."))
            } else {
                Result.success(result)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Playground request timed out", e)
            Result.failure(Exception("Request timed out. Try lowering Effort to Low or switching to Gemini 3.5 Flash-Lite."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Playground generation failed", e)
            Result.failure(e)
        }
    }

    suspend fun streamPlaygroundReply(
        modelOption: StudioModelOption,
        chatHistory: List<StudioMessage>,
        systemInstruction: String,
        settings: StudioRunSettings,
        attachments: List<StudioAttachment> = emptyList(),
        apiKeyOverride: String? = null,
        onChunk: (accumulated: String, delta: String) -> Unit
    ): Result<StudioStreamUpdate> {
        val userPrompt = chatHistory.lastOrNull { it.role == "user" }?.text ?: ""
        val historyWithoutLast = if (chatHistory.isNotEmpty() && chatHistory.last().role == "user") {
            chatHistory.dropLast(1)
        } else {
            chatHistory
        }
        var lastAccumulated = ""

        return streamPlaygroundReply(
            settings = settings.copy(model = modelOption),
            effectiveSystemInstruction = systemInstruction,
            history = historyWithoutLast,
            userPrompt = userPrompt,
            attachments = attachments,
            apiKeyOverride = apiKeyOverride,
            onStreamUpdate = { update ->
                val delta = if (update.text.length > lastAccumulated.length) {
                    update.text.substring(lastAccumulated.length)
                } else update.text
                lastAccumulated = update.text
                onChunk(update.text, delta)
            }
        )
    }

    // --- Existing Lazily Initialized Models for Tools ---
    private fun jsonModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        maxTokens: Int = 4096
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    private fun textModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryStackModel by lazy { jsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, smartStackSchema) }
    private val fallbackStackModel by lazy { jsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, smartStackSchema) }

    private val primaryStuckModel by lazy { jsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, stuckStepsSchema) }
    private val fallbackStuckModel by lazy { jsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, stuckStepsSchema) }

    private val primaryHandoffModel by lazy { jsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, handoffSpecSchema, 8192) }
    private val fallbackHandoffModel by lazy { jsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, handoffSpecSchema, 8192) }

    private val primarySummaryModel by lazy { textModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackSummaryModel by lazy { textModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_REGEX.containsMatchIn(message) ||
                TRANSIENT_PHRASES.any { it in message }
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
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateSmartStack(
        prompt: String,
        onPartialLength: (Int) -> Unit = {}
    ): Result<SmartStackResult> = try {
        val raw = runWithFallback(primaryStackModel, fallbackStackModel) { model ->
            val buf = StringBuilder()
            val fullPrompt = """
                You are NEXORA, a sharp creative-tech workflow planner for Gen Z designers, editors, and devs.
                Build an actionable Smart Stack for this request:
                "$prompt"
                Keep titles punchy, tools concrete (real apps), and steps concise and doable today.
            """.trimIndent()
            model.generateContentStream(fullPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buf.append(delta)
                    onPartialLength(buf.length)
                }
            }
            buf.toString()
        }
        if (raw.isBlank()) {
            Result.failure(IllegalStateException("Gemini returned an empty Smart Stack response."))
        } else {
            val json = JSONObject(raw)
            val toolsArr = json.getJSONArray("tools")
            val stepsArr = json.getJSONArray("steps")
            Result.success(
                SmartStackResult(
                    stackTitle = json.getString("stackTitle").take(80),
                    summary = json.getString("summary").take(300),
                    tools = (0 until toolsArr.length()).map { toolsArr.getString(it) }.take(10),
                    steps = (0 until stepsArr.length()).map { stepsArr.getString(it) }.take(5),
                    estimatedMinutes = json.optInt("estimatedMinutes", 45).coerceIn(5, 600)
                )
            )
        }
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Smart Stack timed out after fallback", e)
        Result.failure(Exception("AI took too long to respond. Please try again."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Smart Stack generation failed", e)
        Result.failure(e)
    }

    suspend fun generateStuckSteps(
        blocker: String,
        activeProjectContext: String? = null,
        onPartialLength: (Int) -> Unit = {}
    ): Result<StuckStepsResult> = try {
        val contextLine = if (!activeProjectContext.isNullOrBlank()) {
            "Active project context: $activeProjectContext"
        } else {
            "General creative/dev workflow."
        }
        val raw = runWithFallback(primaryStuckModel, fallbackStuckModel) { model ->
            val buf = StringBuilder()
            val fullPrompt = """
                You are NEXORA's Stuck Solver. Give exactly 3 tiny, concrete, momentum-building next steps to unblock the user.
                $contextLine
                Blocker: "$blocker"
                Keep each step under 12 words and action-verb first.
            """.trimIndent()
            model.generateContentStream(fullPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buf.append(delta)
                    onPartialLength(buf.length)
                }
            }
            buf.toString()
        }
        if (raw.isBlank()) {
            Result.failure(IllegalStateException("Gemini returned an empty unblock plan."))
        } else {
            val json = JSONObject(raw)
            val stepsArr = json.getJSONArray("steps")
            val steps = (0 until stepsArr.length()).map { stepsArr.getString(it) }.take(3)
            if (steps.isEmpty()) {
                Result.failure(IllegalStateException("No steps generated. Please refine your blocker."))
            } else {
                Result.success(
                    StuckStepsResult(
                        headline = json.optString("headline", "Stuck? Try these 3"),
                        steps = steps
                    )
                )
            }
        }
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Stuck Solver timed out after fallback", e)
        Result.failure(Exception("Stuck Solver timed out. Please try again."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Stuck Solver failed", e)
        Result.failure(e)
    }

    suspend fun generateHandoffSpec(
        designBrief: String,
        attachedBitmap: Bitmap? = null,
        onPartialLength: (Int) -> Unit = {}
    ): Result<HandoffSpecResult> = try {
        val raw = runWithFallback(primaryHandoffModel, fallbackHandoffModel) { model ->
            val buf = StringBuilder()
            val promptContent = content {
                if (attachedBitmap != null) {
                    image(attachedBitmap)
                }
                text(
                    """
                    You are NEXORA Handoff Bridge, converting design briefs or screenshots into developer specs and clean Jetpack Compose Material 3 code.
                    Design brief: "$designBrief"
                    Provide crisp tokens, component hierarchy, and a compact, valid Kotlin Compose starter snippet.
                    """.trimIndent()
                )
            }
            model.generateContentStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buf.append(delta)
                    onPartialLength(buf.length)
                }
            }
            buf.toString()
        }
        if (raw.isBlank()) {
            Result.failure(IllegalStateException("Gemini returned an empty handoff spec."))
        } else {
            val json = JSONObject(raw)
            val tokensArr = json.getJSONArray("designTokens")
            val compArr = json.getJSONArray("components")
            Result.success(
                HandoffSpecResult(
                    title = json.getString("title").take(120),
                    overview = json.getString("overview").take(800),
                    designTokens = (0 until tokensArr.length()).map { tokensArr.getString(it) }.take(10),
                    components = (0 until compArr.length()).map { compArr.getString(it) }.take(10),
                    codeSnippet = json.getString("codeSnippet").take(8000)
                )
            )
        }
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Handoff Bridge timed out after fallback", e)
        Result.failure(Exception("Handoff Bridge timed out. Try a shorter prompt or smaller image."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Handoff Bridge failed", e)
        Result.failure(e)
    }

    suspend fun summarizeDecision(
        title: String,
        decisionMade: String,
        rationale: String,
        alternatives: String
    ): Result<String> = try {
        val text = runWithFallback(primarySummaryModel, fallbackSummaryModel) { model ->
            val buf = StringBuilder()
            val prompt = """
                In 2 crisp sentences, critique the trade-off and highlight one risk to watch for this decision.
                Title: $title
                Decision: $decisionMade
                Rationale: $rationale
                Alternatives: ${alternatives.ifBlank { "None listed" }}
            """.trimIndent()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) buf.append(delta)
            }
            buf.toString().trim()
        }
        if (text.isBlank()) {
            Result.failure(IllegalStateException("Gemini returned an empty summary."))
        } else {
            Result.success(text.take(1900))
        }
    } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Decision summary timed out", e)
        Result.failure(Exception("Summary timed out. Please try again."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Decision summary failed", e)
        Result.failure(e)
    }
}
