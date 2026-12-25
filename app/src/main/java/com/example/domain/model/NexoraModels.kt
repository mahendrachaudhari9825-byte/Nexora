package com.example.domain.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AccentKey {
    VIOLET,
    CORAL,
    MINT,
    AMBER,
    SKY;

    companion object {
        fun fromRaw(raw: String?): AccentKey =
            entries.firstOrNull { it.name == raw } ?: VIOLET
    }
}

enum class AssetCategory(val label: String) {
    STACK("Stacks"),
    SPEC("Specs"),
    CODE("Code"),
    LINK("Links"),
    IMAGE("Visuals");

    companion object {
        fun fromRaw(raw: String?): AssetCategory =
            entries.firstOrNull { it.name == raw } ?: STACK
    }
}

enum class SolveSource {
    STUCK_SOLVER,
    COMMAND_STACK;

    companion object {
        fun fromRaw(raw: String?): SolveSource =
            entries.firstOrNull { it.name == raw } ?: STUCK_SOLVER
    }
}

enum class TimelineEventType(val label: String) {
    TASK_DONE("Tasks"),
    PROJECT("Projects"),
    DRAFT("Drafts"),
    HANDOFF("Handoff"),
    DECISION("Decisions"),
    SOLVE("Solver");

    companion object {
        fun fromRaw(raw: String?): TimelineEventType =
            entries.firstOrNull { it.name == raw } ?: PROJECT
    }
}

@Keep
@IgnoreExtraProperties
data class ProjectItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val initials: String = "NX",
    val accentKey: String = AccentKey.VIOLET.name,
    val progress: Long = 0L,
    val summary: String = "",
    val stackApps: List<String> = emptyList(),
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyTask(
    @DocumentId val id: String = "",
    val title: String = "",
    val completed: Boolean = false,
    val sortOrder: Long = 0L,
    val projectId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorkspaceDraft(
    @DocumentId val id: String = "",
    val title: String = "",
    val appsCount: Long = 0L,
    val progress: Long = 0L,
    val snapshotNote: String = "",
    val hoursLeft: Long = 23L,
    val projectId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AssetItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = AssetCategory.STACK.name,
    val content: String = "",
    val projectId: String? = null,
    val imageUri: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DecisionEntry(
    @DocumentId val id: String = "",
    val title: String = "",
    val decisionMade: String = "",
    val rationale: String = "",
    val alternatives: String = "",
    val projectId: String? = null,
    val aiSummary: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StuckSolveEntry(
    @DocumentId val id: String = "",
    val blocker: String = "",
    val steps: List<String> = emptyList(),
    val source: String = SolveSource.STUCK_SOLVER.name,
    val projectId: String? = null,
    val stackTitle: String? = null,
    val tools: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TimelineEvent(
    @DocumentId val id: String = "",
    val eventType: String = TimelineEventType.PROJECT.name,
    val title: String = "",
    val detail: String = "",
    val accentKey: String = AccentKey.VIOLET.name,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class SmartStackResult(
    val stackTitle: String,
    val summary: String,
    val tools: List<String>,
    val steps: List<String>,
    val estimatedMinutes: Int
)

data class HandoffSpecResult(
    val title: String,
    val overview: String,
    val designTokens: List<String>,
    val components: List<String>,
    val codeSnippet: String
)

data class StuckStepsResult(
    val headline: String,
    val steps: List<String>
)

data class UserPreferences(
    val isDarkMode: Boolean = false,
    val hasExplicitThemeChoice: Boolean = false,
    val isCalmMode: Boolean = false,
    val isSoundEnabled: Boolean = true,
    val openRouterApiKey: String = "",
    val groqApiKey: String = "",
    val providerApiKeys: Map<String, String> = emptyMap()
) {
    fun apiKeyFor(provider: AiProvider): String = when (provider) {
        AiProvider.GEMINI -> ""
        AiProvider.OPENROUTER -> providerApiKeys[provider.name].orEmpty().ifBlank { openRouterApiKey }
        AiProvider.GROQ -> providerApiKeys[provider.name].orEmpty().ifBlank { groqApiKey }
        else -> providerApiKeys[provider.name].orEmpty()
    }
}

data class FocusTimerState(
    val label: String = "Deep Focus",
    val linkedProjectId: String? = null,
    val totalSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60,
    val isRunning: Boolean = false,
    val completedSessions: Int = 0
) {
    val progress: Float
        get() = if (totalSeconds <= 0) 0f else (totalSeconds - remainingSeconds).toFloat() / totalSeconds.toFloat()

    val isActiveOrPaused: Boolean
        get() = isRunning || remainingSeconds < totalSeconds

    fun formattedTime(): String {
        val m = (remainingSeconds / 60).coerceAtLeast(0)
        val s = (remainingSeconds % 60).coerceAtLeast(0)
        return "%02d:%02d".format(m, s)
    }
}

enum class NexoraPluginId {
    FOCUS_TIMER,
    VOICE_CAPTURE,
    TEMPLATE_VAULT,
    COLOR_TOKEN_LAB,
    EXPORT_HUB
}

data class PluginInfo(
    val id: NexoraPluginId,
    val title: String,
    val tagline: String,
    val badge: String,
    val accent: AccentKey
)

data class WorkflowTemplate(
    val id: String,
    val title: String,
    val summary: String,
    val accent: AccentKey,
    val stackApps: List<String>,
    val starterTasks: List<String>,
    val notes: String
)

// --- AI Providers & Models ---

enum class AiProvider(
    val displayName: String,
    val shortName: String,
    val badge: String,
    val defaultEndpoint: String,
    val requiresKey: Boolean,
    val envKeyName: String,
    val keyHint: String = "api_key_...",
    val keyPortalUrl: String = ""
) {
    GEMINI(
        displayName = "Google Gemini",
        shortName = "Gemini",
        badge = "Keyless",
        defaultEndpoint = "",
        requiresKey = false,
        envKeyName = "",
        keyHint = "",
        keyPortalUrl = "https://aistudio.google.com/apikey"
    ),
    OPENROUTER(
        displayName = "OpenRouter",
        shortName = "OpenRouter",
        badge = "Multi-LLM",
        defaultEndpoint = "https://openrouter.ai/api/v1/chat/completions",
        requiresKey = true,
        envKeyName = "OPENROUTER_API_KEY",
        keyHint = "sk-or-v1-...",
        keyPortalUrl = "https://openrouter.ai/keys"
    ),
    GROQ(
        displayName = "Groq LPU",
        shortName = "Groq",
        badge = "Ultra-Fast",
        defaultEndpoint = "https://api.groq.com/openai/v1/chat/completions",
        requiresKey = true,
        envKeyName = "GROQ_API_KEY",
        keyHint = "gsk_...",
        keyPortalUrl = "https://console.groq.com/keys"
    ),
    CEREBRAS(
        displayName = "Cerebras",
        shortName = "Cerebras",
        badge = "2000 T/S",
        defaultEndpoint = "https://api.cerebras.ai/v1/chat/completions",
        requiresKey = true,
        envKeyName = "CEREBRAS_API_KEY",
        keyHint = "csk-...",
        keyPortalUrl = "https://cloud.cerebras.ai/"
    ),
    MISTRAL(
        displayName = "Mistral AI",
        shortName = "Mistral",
        badge = "Free Tier",
        defaultEndpoint = "https://api.mistral.ai/v1/chat/completions",
        requiresKey = true,
        envKeyName = "MISTRAL_API_KEY",
        keyHint = "mistral-...",
        keyPortalUrl = "https://console.mistral.ai/api-keys/"
    ),
    TOGETHER(
        displayName = "Together AI",
        shortName = "Together",
        badge = "Free Models",
        defaultEndpoint = "https://api.together.xyz/v1/chat/completions",
        requiresKey = true,
        envKeyName = "TOGETHER_API_KEY",
        keyHint = "tgp_v1_...",
        keyPortalUrl = "https://api.together.ai/settings/api-keys"
    ),
    SAMBANOVA(
        displayName = "SambaNova",
        shortName = "SambaNova",
        badge = "Fast Cloud",
        defaultEndpoint = "https://api.sambanova.ai/v1/chat/completions",
        requiresKey = true,
        envKeyName = "SAMBANOVA_API_KEY",
        keyHint = "sn-...",
        keyPortalUrl = "https://cloud.sambanova.ai/apis"
    ),
    GITHUB_MODELS(
        displayName = "GitHub Models",
        shortName = "GitHub",
        badge = "Free w/ PAT",
        defaultEndpoint = "https://models.inference.ai.azure.com/chat/completions",
        requiresKey = true,
        envKeyName = "GITHUB_MODELS_KEY",
        keyHint = "ghp_...",
        keyPortalUrl = "https://github.com/marketplace/models"
    ),
    COHERE(
        displayName = "Cohere",
        shortName = "Cohere",
        badge = "Trial Free",
        defaultEndpoint = "https://api.cohere.com/compatibility/v1/chat/completions",
        requiresKey = true,
        envKeyName = "COHERE_API_KEY",
        keyHint = "cohere-...",
        keyPortalUrl = "https://dashboard.cohere.com/api-keys"
    ),
    FIREWORKS(
        displayName = "Fireworks AI",
        shortName = "Fireworks",
        badge = "Fast OSS",
        defaultEndpoint = "https://api.fireworks.ai/inference/v1/chat/completions",
        requiresKey = true,
        envKeyName = "FIREWORKS_API_KEY",
        keyHint = "fw_...",
        keyPortalUrl = "https://fireworks.ai/account/api-keys"
    ),
    HUGGINGFACE(
        displayName = "Hugging Face",
        shortName = "HF Router",
        badge = "Open Weights",
        defaultEndpoint = "https://router.huggingface.co/v1/chat/completions",
        requiresKey = true,
        envKeyName = "HF_API_KEY",
        keyHint = "hf_...",
        keyPortalUrl = "https://huggingface.co/settings/tokens"
    ),
    NVIDIA_NIM(
        displayName = "NVIDIA NIM",
        shortName = "NVIDIA",
        badge = "Dev Credits",
        defaultEndpoint = "https://integrate.api.nvidia.com/v1/chat/completions",
        requiresKey = true,
        envKeyName = "NVIDIA_API_KEY",
        keyHint = "nvapi-...",
        keyPortalUrl = "https://build.nvidia.com/"
    )
}

enum class EffortLevel(
    val label: String,
    val tagline: String,
    val timeoutMs: Long
) {
    LOW("Low", "Fastest replies · light reasoning", 30_000L),
    HIGH("High", "Balanced depth · multi-step thinking", 45_000L),
    MAX("Max", "Deepest reasoning · peak power", 65_000L);

    companion object {
        fun fromRaw(raw: String?): EffortLevel =
            entries.firstOrNull { it.name == raw } ?: LOW
    }
}

enum class StudioModelOption(
    val modelId: String,
    val displayName: String,
    val shortName: String,
    val badge: String,
    val description: String,
    val accent: AccentKey,
    val speedScore: Int,      // 1..5
    val reasoningScore: Int,  // 1..5
    val supportsMinimalThinking: Boolean,
    val supportsSearch: Boolean = true,
    val supportsCodeExecution: Boolean = true,
    val provider: AiProvider = AiProvider.GEMINI
) {
    // --- Google Gemini (Firebase AI Logic: Keyless, App Check attested) ---
    HYDROGEN(
        modelId = "gemini-4-hydrogen",
        displayName = "Gemini 4 Hydrogen",
        shortName = "4 Hydrogen",
        badge = "FLAGSHIP",
        description = "Flagship fast intelligence for coding, multimodal, and daily builds.",
        accent = AccentKey.VIOLET,
        speedScore = 4,
        reasoningScore = 5,
        supportsMinimalThinking = false,
        provider = AiProvider.GEMINI
    ),
    HELIUM(
        modelId = "gemini-helium",
        displayName = "Gemini Helium",
        shortName = "Helium",
        badge = "REASONING",
        description = "High-efficiency deep reasoning model for hard problems & analysis.",
        accent = AccentKey.AMBER,
        speedScore = 4,
        reasoningScore = 5,
        supportsMinimalThinking = true,
        provider = AiProvider.GEMINI
    ),
    FLASH_38(
        modelId = "gemini-3.8-flash",
        displayName = "Gemini 3.8 Flash",
        shortName = "3.8 Flash",
        badge = "BALANCED",
        description = "Crisp low-latency multimodal model for UI specs, editing & drafts.",
        accent = AccentKey.SKY,
        speedScore = 5,
        reasoningScore = 4,
        supportsMinimalThinking = false,
        provider = AiProvider.GEMINI
    ),
    FLASH_LITE(
        modelId = "gemini-3.5-flash-lite",
        displayName = "Gemini 3.5 Flash-Lite",
        shortName = "3.5 Lite",
        badge = "ULTRA FAST",
        description = "Instant high-throughput model for rapid iteration & quick prompts.",
        accent = AccentKey.MINT,
        speedScore = 5,
        reasoningScore = 3,
        supportsMinimalThinking = true,
        provider = AiProvider.GEMINI
    ),

    // --- OpenRouter (Multi-LLM router, Free & Open models) ---
    OPENROUTER_FREE(
        modelId = "openrouter/free",
        displayName = "OpenRouter Free Auto",
        shortName = "OR Free",
        badge = "FREE AUTO",
        description = "Auto-routes to the best available free tier model on OpenRouter.",
        accent = AccentKey.CORAL,
        speedScore = 4,
        reasoningScore = 4,
        supportsMinimalThinking = true,
        supportsSearch = false,
        supportsCodeExecution = false,
        provider = AiProvider.OPENROUTER
    ),
    OR_LLAMA_33(
        modelId = "meta-llama/llama-3.3-70b-instruct:free",
        displayName = "Llama 3.3 70B (Free)",
        shortName = "Llama 3.3",
        badge = "OPEN META",
        description = "Meta flagship 70B open instruct model served via OpenRouter.",
        accent = AccentKey.SKY,
        speedScore = 4,
        reasoningScore = 5,
        supportsMinimalThinking = true,
        supportsSearch = false,
        supportsCodeExecution = false,
        provider = AiProvider.OPENROUTER
    ),
    OR_DEEPSEEK_R1(
        modelId = "deepseek/deepseek-r1:free",
        displayName = "DeepSeek R1 (Free)",
        shortName = "DeepSeek R1",
        badge = "REASONING",
        description = "Open-weights chain-of-thought deep reasoning architecture.",
        accent = AccentKey.AMBER,
        speedScore = 3,
        reasoningScore = 5,
        supportsMinimalThinking = true,
        supportsSearch = false,
        supportsCodeExecution = false,
        provider = AiProvider.OPENROUTER
    ),
    OR_MISTRAL_SMALL(
        modelId = "mistralai/mistral-small-3.2-24b-instruct:free",
        displayName = "Mistral Small 24B",
        shortName = "Mistral 24B",
        badge = "EU FAST",
        description = "High efficiency European multilingual model for code & writing.",
        accent = AccentKey.MINT,
        speedScore = 5,
        reasoningScore = 4,
        supportsMinimalThinking = true,
        supportsSearch = false,
        supportsCodeExecution = false,
        provider = AiProvider.OPENROUTER
    ),

    // --- Groq (Ultra-high-speed LPU inference, 300-600 tok/sec) ---
    GROQ_LLAMA_33(
        modelId = "llama-3.3-70b-versatile",
        displayName = "Llama 3.3 70B (Groq)",
        shortName = "Groq Llama",
        badge = "300 T/S",
        description = "Meta Llama 3.3 running on Groq LPUs with blazing fast speed.",
        accent = AccentKey.CORAL,
        speedScore = 5,
        reasoningScore = 5,
        supportsMinimalThinking = true,
        supportsSearch = false,
        supportsCodeExecution = false,
        provider = AiProvider.GROQ
    ),
    GROQ_DEEPSEEK_R1(
        modelId = "deepseek-r1-distill-llama-70b",
        displayName = "DeepSeek R1 70B (Groq)",
        shortName = "Groq R1",
        badge = "500 T/S",
        description = "Distilled DeepSeek R1 reasoning on Groq at 500+ tokens/sec.",
        accent = AccentKey.AMBER,
        speedScore = 5,
        reasoningScore = 5,
        supportsMinimalThinking = true,
        supportsSearch = false,
        supportsCodeExecution = false,
        provider = AiProvider.GROQ
    ),
    GROQ_MIXTRAL(
        modelId = "mixtral-8x7b-32768",
        displayName = "Mixtral 8x7B (Groq)",
        shortName = "Groq Mixtral",
        badge = "600 T/S",
        description = "Mixture of Experts architecture with 32k context on Groq LPU.",
        accent = AccentKey.VIOLET,
        speedScore = 5,
        reasoningScore = 4,
        supportsMinimalThinking = true,
        supportsSearch = false,
        supportsCodeExecution = false,
        provider = AiProvider.GROQ
    ),

    // --- Cerebras (Ultra-fast wafer-scale inference) ---
    CEREBRAS_LLAMA_33(
        modelId = "llama-3.3-70b",
        displayName = "Llama 3.3 70B (Cerebras)",
        shortName = "Cerebras 70B",
        badge = "2000 T/S",
        description = "Wafer-scale inference with sub-second Llama 3.3 70B generation.",
        accent = AccentKey.SKY,
        speedScore = 5,
        reasoningScore = 5,
        supportsMinimalThinking = true,
        supportsSearch = false,
        supportsCodeExecution = false,
        provider = AiProvider.CEREBRAS
    ),
    CEREBRAS_LLAMA_8B(
        modelId = "llama3.1-8b",
        displayName = "Llama 3.1 8B (Cerebras)",
        shortName = "Cerebras 8B",
        badge = "INSTANT",
        description = "Instant lightweight model for high-volume chat & quick edits.",
        accent = AccentKey.MINT,
        speedScore = 5,
        reasoningScore = 3,
        supportsMinimalThinking = true,
        supportsSearch = false,
        supportsCodeExecution = false,
        provider = AiProvider.CEREBRAS
    ),

    // --- Mistral AI (Experiment free tier) ---
    MISTRAL_SMALL(
        modelId = "mistral-small-latest",
        displayName = "Mistral Small (Direct)",
        shortName = "Mistral Sm",
        badge = "EU FREE",
        description = "Balanced multilingual model direct from Mistral AI API.",
        accent = AccentKey.AMBER,
        speedScore = 5,
        reasoningScore = 4,
        supportsMinimalThinking = true,
        supportsSearch = false,
        supportsCodeExecution = false,
        provider = AiProvider.MISTRAL
    ),
    MISTRAL_CODESTRAL(
        modelId = "codestral-latest",
        displayName = "Codestral (Mistral)",
        shortName = "Codestral",
        badge = "CODE",
        description = "Dedicated code completion & refactoring model from Mistral.",
        accent = AccentKey.VIOLET,
        speedScore = 5,
        reasoningScore = 4,
        supportsMinimalThinking = true,
        supportsSearch = false,
        supportsCodeExecution = false,
        provider = AiProvider.MISTRAL
    ),

    // --- Together AI ---
    TOGETHER_LLAMA_FREE(
        modelId = "meta-llama/Llama-3.3-70B-Instruct-Turbo-Free",
        displayName = "Llama 3.3 Turbo (Together)",
        shortName = "Together 70B",
        badge = "FREE TIER",
        description = "Free-tier turbo Llama 3.3 70B Instruct hosted on Together AI.",
        accent = AccentKey.SKY,
        speedScore = 5,
        reasoningScore = 5,
        supportsMinimalThinking = true,
        supportsSearch = false,
        supportsCodeExecution = false,
        provider = AiProvider.TOGETHER
    ),
    TOGETHER_DEEPSEEK_FREE(
        modelId = "deepseek-ai/DeepSeek-R1-Distill-Llama-70B-free",
        displayName = "DeepSeek R1 Free (Together)",
        shortName = "Together R1",
        badge = "REASONING",
        description = "Free DeepSeek R1 distilled reasoning model on Together AI.",
        accent = AccentKey.AMBER,
        speedScore = 4,
        reasoningScore = 5,
        supportsMinimalThinking = true,
        supportsSearch = false,
        supportsCodeExecution = false,
        provider = AiProvider.TOGETHER
    ),

    // --- SambaNova ---
    SAMBANOVA_LLAMA_70B(
        modelId = "Meta-Llama-3.3-70B-Instruct",
        displayName = "Llama 3.3 70B (SambaNova)",
        shortName = "Samba 70B",
        badge = "FAST RDU",
        description = "High-throughput Llama 3.3 70B on SambaNova RDU hardware.",
        accent = AccentKey.CORAL,
        speedScore = 5,
        reasoningScore = 5,
        supportsMinimalThinking = true,
        supportsSearch = false,
        supportsCodeExecution = false,
        provider = AiProvider.SAMBANOVA
    ),
    SAMBANOVA_DEEPSEEK_R1(
        modelId = "DeepSeek-R1",
        displayName = "DeepSeek R1 (SambaNova)",
        shortName = "Samba R1",
        badge = "FULL R1",
        description = "Full-parameter DeepSeek R1 reasoning served via SambaNova.",
        accent = AccentKey.AMBER,
        speedScore = 4,
        reasoningScore = 5,
        supportsMinimalThinking = true,
        supportsSearch = false,
        supportsCodeExecution = false,
        provider = AiProvider.SAMBANOVA
    ),

    // --- GitHub Models (Free with GitHub PAT) ---
    GITHUB_GPT4O_MINI(
        modelId = "gpt-4o-mini",
        displayName = "GPT-4o mini (GitHub)",
        shortName = "GH 4o-mini",
        badge = "GITHUB FREE",
        description = "OpenAI GPT-4o mini free developer tier via GitHub Models.",
        accent = AccentKey.MINT,
        speedScore = 5,
        reasoningScore = 4,
        supportsMinimalThinking = true,
        supportsSearch = false,
        supportsCodeExecution = false,
        provider = AiProvider.GITHUB_MODELS
    ),
    GITHUB_LLAMA_70B(
        modelId = "Meta-Llama-3.1-70B-Instruct",
        displayName = "Llama 3.1 70B (GitHub)",
        shortName = "GH Llama",
        badge = "GITHUB FREE",
        description = "Meta Llama 3.1 70B Instruct free tier via GitHub Models.",
        accent = AccentKey.SKY,
        speedScore = 4,
        reasoningScore = 4,
        supportsMinimalThinking = true,
        supportsSearch = false,
        supportsCodeExecution = false,
        provider = AiProvider.GITHUB_MODELS
    ),

    // --- Cohere (OpenAI-compatible endpoint) ---
    COHERE_COMMAND_A(
        modelId = "command-a-03-2025",
        displayName = "Command A (Cohere)",
        shortName = "Command A",
        badge = "RAG PRO",
        description = "Enterprise-grade Cohere model tuned for grounding & synthesis.",
        accent = AccentKey.VIOLET,
        speedScore = 4,
        reasoningScore = 5,
        supportsMinimalThinking = true,
        supportsSearch = false,
        supportsCodeExecution = false,
        provider = AiProvider.COHERE
    ),

    // --- Fireworks AI ---
    FIREWORKS_LLAMA_70B(
        modelId = "accounts/fireworks/models/llama-v3p3-70b-instruct",
        displayName = "Llama 3.3 70B (Fireworks)",
        shortName = "FW Llama",
        badge = "LOW LATENCY",
        description = "Production-fast Llama 3.3 70B hosted on Fireworks AI.",
        accent = AccentKey.CORAL,
        speedScore = 5,
        reasoningScore = 5,
        supportsMinimalThinking = true,
        supportsSearch = false,
        supportsCodeExecution = false,
        provider = AiProvider.FIREWORKS
    ),

    // --- Hugging Face Inference Router ---
    HF_QWEN_CODER(
        modelId = "Qwen/Qwen2.5-Coder-32B-Instruct",
        displayName = "Qwen 2.5 Coder 32B (HF)",
        shortName = "Qwen Coder",
        badge = "CODE OSS",
        description = "Strong open-weights coding model via Hugging Face Router.",
        accent = AccentKey.MINT,
        speedScore = 4,
        reasoningScore = 5,
        supportsMinimalThinking = true,
        supportsSearch = false,
        supportsCodeExecution = false,
        provider = AiProvider.HUGGINGFACE
    ),
    HF_LLAMA_70B(
        modelId = "meta-llama/Llama-3.3-70B-Instruct",
        displayName = "Llama 3.3 70B (HF)",
        shortName = "HF Llama",
        badge = "OPEN HF",
        description = "Meta Llama 3.3 70B Instruct served via Hugging Face Router.",
        accent = AccentKey.SKY,
        speedScore = 4,
        reasoningScore = 5,
        supportsMinimalThinking = true,
        supportsSearch = false,
        supportsCodeExecution = false,
        provider = AiProvider.HUGGINGFACE
    ),

    // --- NVIDIA NIM ---
    NVIDIA_LLAMA_70B(
        modelId = "meta/llama-3.3-70b-instruct",
        displayName = "Llama 3.3 70B (NVIDIA)",
        shortName = "NV Llama",
        badge = "NIM FREE",
        description = "TensorRT-accelerated Llama 3.3 70B via NVIDIA Build credits.",
        accent = AccentKey.MINT,
        speedScore = 5,
        reasoningScore = 5,
        supportsMinimalThinking = true,
        supportsSearch = false,
        supportsCodeExecution = false,
        provider = AiProvider.NVIDIA_NIM
    ),
    NVIDIA_DEEPSEEK_R1(
        modelId = "deepseek-ai/deepseek-r1",
        displayName = "DeepSeek R1 (NVIDIA)",
        shortName = "NV R1",
        badge = "NIM R1",
        description = "DeepSeek R1 reasoning hosted on NVIDIA NIM infrastructure.",
        accent = AccentKey.AMBER,
        speedScore = 4,
        reasoningScore = 5,
        supportsMinimalThinking = true,
        supportsSearch = false,
        supportsCodeExecution = false,
        provider = AiProvider.NVIDIA_NIM
    );

    companion object {
        fun fromId(id: String?): StudioModelOption =
            entries.firstOrNull { it.modelId == id } ?: HYDROGEN
    }
}

// --- AgentForge Collaborative Multi-AI Models ---

enum class ForgeMode(
    val title: String,
    val subtitle: String,
    val promptPrefix: String,
    val accent: AccentKey
) {
    FULL_ARCHITECT(
        title = "App Architecture Forge",
        subtitle = "Systems blueprint, architecture, schema & implementation",
        promptPrefix = "Architect an end-to-end production Android & multiplatform system for: ",
        accent = AccentKey.VIOLET
    ),
    CODE_AUDIT(
        title = "Security & Logic Audit",
        subtitle = "Zero-trust review, bug hunting & hardened refactoring",
        promptPrefix = "Perform a ruthless security and logic audit with production refactored code for: ",
        accent = AccentKey.AMBER
    ),
    DESIGN_SPEC(
        title = "UI/UX & Design Tokens",
        subtitle = "Design tokens, component hierarchy & Jetpack Compose code",
        promptPrefix = "Create comprehensive UI/UX design tokens, micro-interactions, and Compose specs for: ",
        accent = AccentKey.SKY
    ),
    PRODUCT_STRATEGY(
        title = "Product Strategy & Tech Stack",
        subtitle = "Tech stack triage, competitive edge & execution roadmap",
        promptPrefix = "Formulate a decisive product and technology stack execution roadmap for: ",
        accent = AccentKey.MINT
    ),
    CUSTOM(
        title = "Custom Council Forge",
        subtitle = "Multi-agent council tackling your exact custom prompt",
        promptPrefix = "",
        accent = AccentKey.CORAL
    )
}

enum class AgentRole(
    val displayName: String,
    val subtitle: String,
    val avatarBadge: String,
    val defaultModel: StudioModelOption,
    val accent: AccentKey
) {
    ARCHITECT(
        displayName = "Chief Architect",
        subtitle = "Systems blueprint & foundational design",
        avatarBadge = "ARCH",
        defaultModel = StudioModelOption.HYDROGEN,
        accent = AccentKey.VIOLET
    ),
    CHALLENGER(
        displayName = "Speed Challenger",
        subtitle = "Stress-testing, edge cases & speed synthesis",
        avatarBadge = "CHAL",
        defaultModel = StudioModelOption.GROQ_LLAMA_33,
        accent = AccentKey.CORAL
    ),
    REASONER(
        displayName = "Deep Reasoner",
        subtitle = "Chain-of-thought analysis & verification",
        avatarBadge = "REAS",
        defaultModel = StudioModelOption.OR_DEEPSEEK_R1,
        accent = AccentKey.AMBER
    ),
    SYNTHESIS(
        displayName = "Master Arbiter",
        subtitle = "Consensus synthesis & finalized master output",
        avatarBadge = "FORGE",
        defaultModel = StudioModelOption.HYDROGEN,
        accent = AccentKey.SKY
    )
}

enum class AgentStatus {
    IDLE,
    THINKING,
    STREAMING,
    DONE,
    ERROR
}

data class AgentContribution(
    val role: AgentRole,
    val modelUsed: StudioModelOption,
    val content: String = "",
    val status: AgentStatus = AgentStatus.IDLE,
    val latencyMs: Long = 0L,
    val notes: String = ""
)

data class ForgeSessionState(
    val sessionId: String = java.util.UUID.randomUUID().toString(),
    val prompt: String = "",
    val mode: ForgeMode = ForgeMode.FULL_ARCHITECT,
    val isRunning: Boolean = false,
    val activeRole: AgentRole? = null,
    val consensusScore: Int = 0,
    val contributions: Map<AgentRole, AgentContribution> = emptyMap(),
    val masterSolution: String = "",
    val errorMessage: String? = null
)

enum class JsonOutputPreset(val label: String, val description: String) {
    OFF("Off", "Natural formatted text & Markdown"),
    ACTION_PLAN("Action Plan", "Title, summary, steps & risks JSON"),
    TASK_LIST("Task List", "Array of prioritized task items"),
    TECH_SPEC("Tech Spec", "Components, tokens & code notes JSON")
}

enum class SafetyPreset(val label: String) {
    BALANCED("Balanced"),
    STRICT("Strict"),
    RELAXED("Standard")
}

enum class AttachmentKind(val label: String) {
    IMAGE("Image"),
    PDF("PDF"),
    DOCUMENT("File"),
    AUDIO("Audio"),
    ASSET("Asset")
}

data class StudioAttachment(
    val id: String,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val kind: AttachmentKind,
    val previewUri: String? = null,
    val inlineBytes: ByteArray? = null,
    val textSnippet: String? = null
) {
    fun formattedSize(): String = when {
        sizeBytes <= 0L && !textSnippet.isNullOrBlank() -> "${textSnippet.length} ch"
        sizeBytes < 1024L -> "${sizeBytes} B"
        sizeBytes < 1024L * 1024L -> "${sizeBytes / 1024L} KB"
        else -> "%.1f MB".format(sizeBytes / (1024.0 * 1024.0))
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is StudioAttachment) return false
        return id == other.id &&
            displayName == other.displayName &&
            mimeType == other.mimeType &&
            sizeBytes == other.sizeBytes &&
            kind == other.kind &&
            previewUri == other.previewUri &&
            textSnippet == other.textSnippet &&
            (inlineBytes?.contentEquals(other.inlineBytes) ?: (other.inlineBytes == null))
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + displayName.hashCode()
        result = 31 * result + mimeType.hashCode()
        result = 31 * result + sizeBytes.hashCode()
        result = 31 * result + kind.hashCode()
        result = 31 * result + (previewUri?.hashCode() ?: 0)
        result = 31 * result + (textSnippet?.hashCode() ?: 0)
        result = 31 * result + (inlineBytes?.contentHashCode() ?: 0)
        return result
    }
}

data class GroundingSource(
    val title: String,
    val url: String,
    val domain: String = ""
)

data class StudioMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val role: String, // "user" or "model"
    val text: String,
    val thoughtSummary: String = "",
    val modelId: String = StudioModelOption.HYDROGEN.modelId,
    val modelVersion: String = "",
    val effortKey: String = EffortLevel.LOW.name,
    val latencyMs: Long = 0L,
    val promptTokens: Int = 0,
    val outputTokens: Int = 0,
    val thoughtTokens: Int = 0,
    val totalTokens: Int = 0,
    val wasFallback: Boolean = false,
    val attachmentLabels: List<String> = emptyList(),
    val attachmentPreviewUris: List<String> = emptyList(),
    val groundingSources: List<GroundingSource> = emptyList(),
    val isError: Boolean = false,
    val timestampMs: Long = System.currentTimeMillis()
)

data class StudioRunSettings(
    val model: StudioModelOption = StudioModelOption.HYDROGEN,
    val effort: EffortLevel = EffortLevel.LOW,
    val systemInstruction: String = "",
    val temperature: Float = 0.7f,
    val topP: Float = 0.95f,
    val maxOutputTokens: Int = 4096,
    val stopSequences: List<String> = emptyList(),
    val enableGoogleSearch: Boolean = false,
    val enableUrlContext: Boolean = false,
    val enableCodeExecution: Boolean = false,
    val jsonPreset: JsonOutputPreset = JsonOutputPreset.OFF,
    val includeThoughts: Boolean = true,
    val injectProjectContext: Boolean = true,
    val injectTasksAndAssets: Boolean = false,
    val safetyPreset: SafetyPreset = SafetyPreset.BALANCED
) {
    fun enabledToolKeys(): List<String> = buildList {
        if (enableGoogleSearch) add("SEARCH")
        if (enableUrlContext) add("URL")
        if (enableCodeExecution) add("CODE")
        if (jsonPreset != JsonOutputPreset.OFF) add("JSON_${jsonPreset.name}")
    }
}

@Keep
@IgnoreExtraProperties
data class PlaygroundSession(
    @DocumentId val id: String = "",
    val title: String = "New Chat",
    val projectId: String? = null,
    val modelId: String = StudioModelOption.HYDROGEN.modelId,
    val effortKey: String = EffortLevel.LOW.name,
    val systemInstruction: String = "",
    val temperature: Double = 0.7,
    val topP: Double = 0.95,
    val maxOutputTokens: Long = 4096L,
    val toolsEnabled: List<String> = emptyList(),
    val messagesJson: String = "[]",
    val messageCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

