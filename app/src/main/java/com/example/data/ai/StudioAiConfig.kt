package com.example.data.ai

import com.example.domain.model.EffortLevel
import com.example.domain.model.GroundingSource
import com.example.domain.model.StudioMessage
import com.example.domain.model.StudioModelOption
import org.json.JSONArray
import org.json.JSONObject

data class SystemPromptPreset(
    val id: String,
    val label: String,
    val instruction: String
)

data class StudioStarterPrompt(
    val title: String,
    val subtitle: String,
    val prompt: String,
    val suggestedSearch: Boolean = false,
    val suggestedCode: Boolean = false
)

object StudioAiConfig {

    val systemPresets: List<SystemPromptPreset> = listOf(
        SystemPromptPreset(
            id = "copilot",
            label = "NEXORA Co-pilot",
            instruction = "You are NEXORA Studio, a sharp, concise creative-tech co-pilot for designers, editors, and Android engineers. Give structured, actionable answers with clean Markdown."
        ),
        SystemPromptPreset(
            id = "android",
            label = "Android Architect",
            instruction = "You are a principal Android engineer specializing in Kotlin, Jetpack Compose, Material 3, Hilt, Coroutines, and Clean Architecture. Provide production-ready code with concise rationale."
        ),
        SystemPromptPreset(
            id = "critic",
            label = "UI/UX Critic",
            instruction = "You are a design director reviewing mobile interfaces for visual hierarchy, spacing, accessibility (48dp targets, WCAG contrast), and motion polish. Give punchy, prioritized feedback."
        ),
        SystemPromptPreset(
            id = "research",
            label = "Research Analyst",
            instruction = "You are an objective research analyst. Compare trade-offs cleanly, cite concrete facts and sources when search is enabled, and end with a crisp recommendation."
        ),
        SystemPromptPreset(
            id = "tutor",
            label = "Concise Tutor",
            instruction = "Explain complex concepts clearly using simple analogies, tiny examples, and a 3-bullet recap."
        )
    )

    val starterPrompts: List<StudioStarterPrompt> = listOf(
        StudioStarterPrompt(
            title = "Build Compose UI",
            subtitle = "Production Kotlin + M3 code",
            prompt = "Write a sleek Jetpack Compose Material 3 pricing toggle card with spring animation, dark mode tokens, and 48dp accessible touch targets."
        ),
        StudioStarterPrompt(
            title = "Search the live web",
            subtitle = "Grounded answers + sources",
            prompt = "What are the latest Jetpack Compose and Android Studio highlights this year? Give me a concise bullet summary with sources.",
            suggestedSearch = true
        ),
        StudioStarterPrompt(
            title = "Code sandbox check",
            subtitle = "Verify math & algorithms",
            prompt = "Write and execute Python code to calculate WCAG 2.1 contrast ratios for #14121A against #FFC24D, #8B7CFF, #4EDEA3, and #FF6B57. Rank them.",
            suggestedCode = true
        ),
        StudioStarterPrompt(
            title = "Brainstorm a launch",
            subtitle = "Positioning + 30-sec script",
            prompt = "Help me craft a punchy 30-second launch reel script, hook options, and thumbnail concept for a Gen Z creative productivity app called NEXORA."
        )
    )

    /**
     * Pure Kotlin name mapping for each (model, effort) pair so unit tests can verify
     * no unsupported MINIMAL level is ever sent to gemini-4-hydrogen or gemini-3.8-flash.
     */
    fun thinkingLevelName(model: StudioModelOption, effort: EffortLevel): String = when (model) {
        StudioModelOption.HYDROGEN,
        StudioModelOption.FLASH_38 -> when (effort) {
            EffortLevel.LOW -> "LOW"
            EffortLevel.HIGH -> "MEDIUM"
            EffortLevel.MAX -> "HIGH"
        }
        StudioModelOption.HELIUM -> when (effort) {
            EffortLevel.LOW -> "LOW"
            EffortLevel.HIGH -> "MEDIUM"
            EffortLevel.MAX -> "HIGH"
        }
        StudioModelOption.FLASH_LITE -> when (effort) {
            EffortLevel.LOW -> "MINIMAL"
            EffortLevel.HIGH -> "LOW"
            EffortLevel.MAX -> "HIGH"
        }
        else -> when (effort) {
            EffortLevel.LOW -> "LOW"
            EffortLevel.HIGH -> "MEDIUM"
            EffortLevel.MAX -> "HIGH"
        }
    }

    fun encodeMessagesJson(messages: List<StudioMessage>, maxChars: Int = 55_000): String {
        val trimmed = if (messages.size > 40) messages.takeLast(40) else messages
        val array = JSONArray()
        for (msg in trimmed) {
            if (msg.isError) continue
            val obj = JSONObject()
                .put("id", msg.id)
                .put("role", msg.role)
                .put("text", msg.text.take(6_000))
                .put("thoughtSummary", msg.thoughtSummary.take(2_500))
                .put("modelId", msg.modelId)
                .put("modelVersion", msg.modelVersion)
                .put("effortKey", msg.effortKey)
                .put("latencyMs", msg.latencyMs)
                .put("promptTokens", msg.promptTokens)
                .put("outputTokens", msg.outputTokens)
                .put("thoughtTokens", msg.thoughtTokens)
                .put("totalTokens", msg.totalTokens)
                .put("wasFallback", msg.wasFallback)
                .put("timestampMs", msg.timestampMs)
            val attArr = JSONArray()
            msg.attachmentLabels.take(8).forEach { attArr.put(it) }
            obj.put("attachmentLabels", attArr)
            val srcArr = JSONArray()
            msg.groundingSources.take(8).forEach { src ->
                srcArr.put(
                    JSONObject()
                        .put("title", src.title)
                        .put("url", src.url)
                        .put("domain", src.domain)
                )
            }
            obj.put("groundingSources", srcArr)
            array.put(obj)
        }
        var result = array.toString()
        while (result.length > maxChars && array.length() > 1) {
            array.remove(0)
            result = array.toString()
        }
        return result
    }

    fun decodeMessagesJson(raw: String): List<StudioMessage> {
        if (raw.isBlank()) return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val attArr = obj.optJSONArray("attachmentLabels")
                    val labels = if (attArr != null) {
                        (0 until attArr.length()).mapNotNull { attArr.optString(it).takeIf { s -> s.isNotBlank() } }
                    } else emptyList()
                    val srcArr = obj.optJSONArray("groundingSources")
                    val sources = if (srcArr != null) {
                        (0 until srcArr.length()).mapNotNull { idx ->
                            val sObj = srcArr.optJSONObject(idx) ?: return@mapNotNull null
                            val url = sObj.optString("url")
                            if (url.isBlank()) null else GroundingSource(
                                title = sObj.optString("title", url),
                                url = url,
                                domain = sObj.optString("domain", "")
                            )
                        }
                    } else emptyList()
                    add(
                        StudioMessage(
                            id = obj.optString("id", "msg_$i"),
                            role = obj.optString("role", "user"),
                            text = obj.optString("text", ""),
                            thoughtSummary = obj.optString("thoughtSummary", ""),
                            modelId = obj.optString("modelId", StudioModelOption.HYDROGEN.modelId),
                            modelVersion = obj.optString("modelVersion", ""),
                            effortKey = obj.optString("effortKey", EffortLevel.LOW.name),
                            latencyMs = obj.optLong("latencyMs", 0L),
                            promptTokens = obj.optInt("promptTokens", 0),
                            outputTokens = obj.optInt("outputTokens", 0),
                            thoughtTokens = obj.optInt("thoughtTokens", 0),
                            totalTokens = obj.optInt("totalTokens", 0),
                            wasFallback = obj.optBoolean("wasFallback", false),
                            attachmentLabels = labels,
                            groundingSources = sources,
                            timestampMs = obj.optLong("timestampMs", System.currentTimeMillis())
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun exportSessionMarkdown(
        title: String,
        projectTitle: String?,
        messages: List<StudioMessage>
    ): String = buildString {
        appendLine("# $title")
        if (!projectTitle.isNullOrBlank()) {
            appendLine("**Project:** $projectTitle")
        }
        appendLine("**Turns:** ${messages.size}")
        appendLine()
        messages.forEach { m ->
            if (m.role == "user") {
                appendLine("## You")
                if (m.attachmentLabels.isNotEmpty()) {
                    appendLine("_Attachments: ${m.attachmentLabels.joinToString(", ")}_")
                }
                appendLine(m.text)
            } else {
                val modelName = StudioModelOption.fromId(m.modelId).displayName
                appendLine("## $modelName (${m.effortKey})")
                if (m.thoughtSummary.isNotBlank()) {
                    appendLine("> **Thoughts:** ${m.thoughtSummary.replace("\n", " ")}")
                    appendLine()
                }
                appendLine(m.text)
                if (m.groundingSources.isNotEmpty()) {
                    appendLine()
                    appendLine("**Sources:**")
                    m.groundingSources.forEach { s -> appendLine("- [${s.title}](${s.url})") }
                }
            }
            appendLine()
        }
    }.trim()
}
