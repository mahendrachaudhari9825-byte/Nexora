package com.example.ui.viewmodel

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.UiState
import com.example.core.friendlyFirestoreMessage
import com.example.data.ai.NexoraAiService
import com.example.data.ai.StudioAiConfig
import com.example.data.audio.LampSoundEngine
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.NexoraRepository
import com.example.domain.entitlement.EntitlementManager
import com.example.domain.model.AccentKey
import com.example.domain.model.AssetCategory
import com.example.domain.model.AssetItem
import com.example.domain.model.DailyTask
import com.example.domain.model.DecisionEntry
import com.example.domain.model.EffortLevel
import com.example.domain.model.FocusTimerState
import com.example.domain.model.HandoffSpecResult
import com.example.domain.model.JsonOutputPreset
import com.example.domain.model.PlaygroundSession
import com.example.domain.model.ProjectItem
import com.example.domain.model.SmartStackResult
import com.example.domain.model.SolveSource
import com.example.domain.model.StudioAttachment
import com.example.domain.model.StudioMessage
import com.example.domain.model.StudioModelOption
import com.example.domain.model.StudioRunSettings
import com.example.domain.model.StuckSolveEntry
import com.example.domain.model.StuckStepsResult
import com.example.domain.model.TimelineEvent
import com.example.domain.model.WorkflowTemplate
import com.example.domain.model.WorkspaceDraft
import com.example.domain.plugins.PluginCatalog
import com.google.firebase.firestore.FirebaseFirestoreException
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

enum class NexoraTab(val label: String) {
    LAB("Lab"),
    CRAFT("Craft"),
    FORGE("Forge"),
    HUB("Hub"),
    ME("Me")
}

@HiltViewModel
class WorkspaceViewModel @Inject constructor(
    private val repository: NexoraRepository,
    private val aiService: NexoraAiService,
    private val agentForgeEngine: com.example.data.ai.AgentForgeEngine,
    val entitlementManager: EntitlementManager,
    private val lampSoundEngine: LampSoundEngine,
    private val preferencesRepository: UserPreferencesRepository,
    val androidWorkspaceManager: com.example.data.workshop.AndroidWorkspaceManager
) : ViewModel() {
    val preferences = preferencesRepository.preferences

    private fun <T> Flow<List<T>>.toUiStateFlow(fallbackError: String): StateFlow<UiState<List<T>>> =
        this.map<List<T>, UiState<List<T>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(UiState.Error((firestoreError ?: error).friendlyFirestoreMessage(fallbackError)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000L),
                initialValue = UiState.Loading
            )

    val projectsState: StateFlow<UiState<List<ProjectItem>>> =
        repository.observeProjects().toUiStateFlow("Failed to load projects.")

    val dailyTasksState: StateFlow<UiState<List<DailyTask>>> =
        repository.observeDailyTasks().toUiStateFlow("Failed to load Daily Top 3.")

    val draftsState: StateFlow<UiState<List<WorkspaceDraft>>> =
        repository.observeDrafts().toUiStateFlow("Failed to load drafts.")

    val assetsState: StateFlow<UiState<List<AssetItem>>> =
        repository.observeAssets().toUiStateFlow("Failed to load assets.")

    val decisionsState: StateFlow<UiState<List<DecisionEntry>>> =
        repository.observeDecisions().toUiStateFlow("Failed to load decisions.")

    val stuckSolvesState: StateFlow<UiState<List<StuckSolveEntry>>> =
        repository.observeStuckSolves().toUiStateFlow("Failed to load solver history.")

    val timelineState: StateFlow<UiState<List<TimelineEvent>>> =
        repository.observeTimeline().toUiStateFlow("Failed to load timeline.")

    val playgroundSessionsState: StateFlow<UiState<List<PlaygroundSession>>> =
        repository.observePlaygroundSessions().toUiStateFlow("Failed to load Studio chats.")

    // --- Studio Playground & Project System State ---
    private val _activeProjectId = MutableStateFlow<String?>(null)
    val activeProjectId: StateFlow<String?> = _activeProjectId.asStateFlow()

    private val _activeSessionId = MutableStateFlow<String?>(null)
    val activeSessionId: StateFlow<String?> = _activeSessionId.asStateFlow()

    private val _activeSessionTitle = MutableStateFlow("New Chat")
    val activeSessionTitle: StateFlow<String> = _activeSessionTitle.asStateFlow()

    private val _studioSettings = MutableStateFlow(
        StudioRunSettings(
            model = StudioModelOption.HYDROGEN,
            effort = EffortLevel.LOW,
            systemInstruction = StudioAiConfig.systemPresets.first().instruction
        )
    )
    val studioSettings: StateFlow<StudioRunSettings> = _studioSettings.asStateFlow()

    private val _studioMessages = MutableStateFlow<List<StudioMessage>>(emptyList())
    val studioMessages: StateFlow<List<StudioMessage>> = _studioMessages.asStateFlow()

    val isGuestMode: Boolean
        get() = repository.isGuestMode

    private val _creatorVibe = MutableStateFlow(com.example.ui.components.CreatorVibe.HYPER_FOCUS)
    val creatorVibe: StateFlow<com.example.ui.components.CreatorVibe> = _creatorVibe.asStateFlow()

    fun setCreatorVibe(vibe: com.example.ui.components.CreatorVibe) {
        _creatorVibe.value = vibe
    }

    fun playGongStrike() {
        lampSoundEngine.playGongStrike()
    }

    fun playOrbChime(semitone: Int) {
        lampSoundEngine.playOrbChime(semitone)
    }

    fun playMechanicalClick() {
        lampSoundEngine.playMechanicalClick()
    }

    private val _studioAttachments = MutableStateFlow<List<StudioAttachment>>(emptyList())
    val studioAttachments: StateFlow<List<StudioAttachment>> = _studioAttachments.asStateFlow()

    private val _isStudioStreaming = MutableStateFlow(false)
    val isStudioStreaming: StateFlow<Boolean> = _isStudioStreaming.asStateFlow()

    private var studioStreamJob: Job? = null

    // --- UI Feedback ---
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _confettiBurst = MutableStateFlow(0)
    val confettiBurst: StateFlow<Int> = _confettiBurst.asStateFlow()

    // --- Focus Timer Plugin ---
    private val _focusTimer = MutableStateFlow(FocusTimerState())
    val focusTimer: StateFlow<FocusTimerState> = _focusTimer.asStateFlow()
    private var focusTickerJob: Job? = null

    // --- AI Tool States ---
    private val _commandStackState = MutableStateFlow<UiState<SmartStackResult>>(UiState.Idle)
    val commandStackState: StateFlow<UiState<SmartStackResult>> = _commandStackState.asStateFlow()

    private val _stuckSolverState = MutableStateFlow<UiState<StuckStepsResult>>(UiState.Idle)
    val stuckSolverState: StateFlow<UiState<StuckStepsResult>> = _stuckSolverState.asStateFlow()

    private val _handoffState = MutableStateFlow<UiState<HandoffSpecResult>>(UiState.Idle)
    val handoffState: StateFlow<UiState<HandoffSpecResult>> = _handoffState.asStateFlow()

    private val _decisionAiState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val decisionAiState: StateFlow<UiState<String>> = _decisionAiState.asStateFlow()

    private val _streamingProgressChars = MutableStateFlow(0)
    val streamingProgressChars: StateFlow<Int> = _streamingProgressChars.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    // --- Focus Timer Controls ---
    fun setFocusPreset(minutes: Int, label: String, projectId: String? = null) {
        focusTickerJob?.cancel()
        val secs = (minutes.coerceIn(1, 120)) * 60
        _focusTimer.value = _focusTimer.value.copy(
            label = label.ifBlank { "Deep Focus" },
            linkedProjectId = projectId,
            totalSeconds = secs,
            remainingSeconds = secs,
            isRunning = false
        )
    }

    fun startFocusTimer() {
        val current = _focusTimer.value
        if (current.isRunning) return
        val startRemaining = if (current.remainingSeconds <= 0) current.totalSeconds else current.remainingSeconds
        _focusTimer.value = current.copy(remainingSeconds = startRemaining, isRunning = true)

        focusTickerJob?.cancel()
        focusTickerJob = viewModelScope.launch {
            while (_focusTimer.value.isRunning && _focusTimer.value.remainingSeconds > 0) {
                delay(1_000L)
                val next = _focusTimer.value.remainingSeconds - 1
                if (next <= 0) {
                    finishFocusSessionLocked()
                    break
                } else {
                    _focusTimer.value = _focusTimer.value.copy(remainingSeconds = next)
                }
            }
        }
    }

    fun pauseFocusTimer() {
        focusTickerJob?.cancel()
        _focusTimer.value = _focusTimer.value.copy(isRunning = false)
    }

    fun resetFocusTimer() {
        focusTickerJob?.cancel()
        val cur = _focusTimer.value
        _focusTimer.value = cur.copy(
            remainingSeconds = cur.totalSeconds,
            isRunning = false
        )
    }

    fun completeFocusSessionNow() {
        focusTickerJob?.cancel()
        viewModelScope.launch { finishFocusSessionLocked() }
    }

    private suspend fun finishFocusSessionLocked() {
        val cur = _focusTimer.value
        val mins = (cur.totalSeconds / 60).coerceAtLeast(1)
        _focusTimer.value = cur.copy(
            remainingSeconds = cur.totalSeconds,
            isRunning = false,
            completedSessions = cur.completedSessions + 1
        )
        _confettiBurst.value += 1
        val soundEnabled = runCatching { preferencesRepository.preferences.first().isSoundEnabled }.getOrDefault(true)
        if (soundEnabled) {
            lampSoundEngine.playFocusComplete()
        }
        repository.logFocusCompleted(cur.label, mins)
        _messages.tryEmit("Focus done: ${cur.label} (${mins}m)")
    }

    override fun onCleared() {
        focusTickerJob?.cancel()
        studioStreamJob?.cancel()
        super.onCleared()
    }

    // --- Studio Playground Actions ---
    fun selectActiveProject(projectId: String?) {
        _activeProjectId.value = projectId?.takeIf { it.isNotBlank() }
    }

    fun updateStudioSettings(transform: (StudioRunSettings) -> StudioRunSettings) {
        _studioSettings.value = transform(_studioSettings.value)
    }

    fun selectStudioModel(model: StudioModelOption) {
        _studioSettings.value = _studioSettings.value.copy(model = model)
        _messages.tryEmit("Switched to ${model.displayName}")
    }

    fun selectEffort(effort: EffortLevel) {
        _studioSettings.value = _studioSettings.value.copy(effort = effort)
    }

    fun addStudioAttachment(attachment: StudioAttachment) {
        val current = _studioAttachments.value
        if (current.size >= 6) {
            _messages.tryEmit("Max 6 attachments per prompt")
            return
        }
        _studioAttachments.value = current + attachment
    }

    fun removeStudioAttachment(attachmentId: String) {
        _studioAttachments.value = _studioAttachments.value.filterNot { it.id == attachmentId }
    }

    fun clearStudioAttachments() {
        _studioAttachments.value = emptyList()
    }

    fun startNewStudioSession(keepProject: Boolean = true) {
        studioStreamJob?.cancel()
        _isStudioStreaming.value = false
        _activeSessionId.value = null
        _activeSessionTitle.value = "New Chat"
        _studioMessages.value = emptyList()
        _studioAttachments.value = emptyList()
        if (!keepProject) _activeProjectId.value = null
    }

    fun loadStudioSession(session: PlaygroundSession) {
        studioStreamJob?.cancel()
        _isStudioStreaming.value = false
        _activeSessionId.value = session.id.takeIf { it.isNotBlank() }
        _activeSessionTitle.value = session.title.ifBlank { "Untitled Chat" }
        _activeProjectId.value = session.projectId?.takeIf { it.isNotBlank() }

        val toolSet = session.toolsEnabled.toSet()
        val jsonPreset = JsonOutputPreset.entries.firstOrNull { "JSON_${it.name}" in toolSet }
            ?: JsonOutputPreset.OFF

        _studioSettings.value = _studioSettings.value.copy(
            model = StudioModelOption.fromId(session.modelId),
            effort = EffortLevel.fromRaw(session.effortKey),
            systemInstruction = session.systemInstruction.ifBlank {
                StudioAiConfig.systemPresets.first().instruction
            },
            temperature = session.temperature.toFloat().coerceIn(0f, 2f),
            topP = session.topP.toFloat().coerceIn(0.05f, 1f),
            maxOutputTokens = session.maxOutputTokens.toInt().coerceIn(512, 16384),
            enableGoogleSearch = "SEARCH" in toolSet,
            enableUrlContext = "URL" in toolSet,
            enableCodeExecution = "CODE" in toolSet,
            jsonPreset = jsonPreset
        )
        _studioMessages.value = StudioAiConfig.decodeMessagesJson(session.messagesJson)
        _studioAttachments.value = emptyList()
    }

    fun deleteStudioSession(sessionId: String) {
        viewModelScope.launch {
            repository.deletePlaygroundSession(sessionId)
                .onSuccess {
                    if (_activeSessionId.value == sessionId) {
                        startNewStudioSession(keepProject = true)
                    }
                    _messages.tryEmit("Chat deleted")
                }
                .onFailure { _messages.tryEmit(it.friendlyFirestoreMessage("Could not delete chat.")) }
        }
    }

    fun deleteStudioMessage(messageId: String) {
        _studioMessages.value = _studioMessages.value.filterNot { it.id == messageId }
    }

    fun stopStudioGeneration() {
        studioStreamJob?.cancel()
        studioStreamJob = null
        _isStudioStreaming.value = false
        _messages.tryEmit("Generation stopped")
    }

    fun sendStudioPrompt(
        rawPrompt: String,
        overrideSearch: Boolean? = null,
        overrideCode: Boolean? = null
    ) {
        if (_isStudioStreaming.value) return
        val prompt = rawPrompt.trim()
        val attachments = _studioAttachments.value
        if (prompt.isEmpty() && attachments.isEmpty()) {
            _messages.tryEmit("Type a prompt or attach a file first")
            return
        }

        if (overrideSearch != null || overrideCode != null) {
            _studioSettings.value = _studioSettings.value.copy(
                enableGoogleSearch = overrideSearch ?: _studioSettings.value.enableGoogleSearch,
                enableCodeExecution = overrideCode ?: _studioSettings.value.enableCodeExecution
            )
        }

        val currentHistory = _studioMessages.value.filter { !it.isError }
        val settings = _studioSettings.value
        val activeProject = (projectsState.value as? UiState.Success)?.data
            ?.firstOrNull { it.id == _activeProjectId.value }

        val userMsg = StudioMessage(
            id = UUID.randomUUID().toString(),
            role = "user",
            text = prompt.ifBlank { "Analyze the attached ${if (attachments.size == 1) "file" else "files"}." },
            modelId = settings.model.modelId,
            effortKey = settings.effort.name,
            attachmentLabels = attachments.map { "${it.kind.label}: ${it.displayName}" },
            attachmentPreviewUris = attachments.mapNotNull { it.previewUri }
        )
        val modelMsgId = UUID.randomUUID().toString()
        val placeholderModelMsg = StudioMessage(
            id = modelMsgId,
            role = "model",
            text = "",
            modelId = settings.model.modelId,
            effortKey = settings.effort.name
        )

        if (_studioMessages.value.isEmpty()) {
            _activeSessionTitle.value = prompt
                .replace(Regex("\\s+"), " ")
                .ifBlank { attachments.firstOrNull()?.displayName ?: "New Chat" }
                .take(48)
        }

        _studioMessages.value = _studioMessages.value + userMsg + placeholderModelMsg
        _studioAttachments.value = emptyList()
        _isStudioStreaming.value = true

        val effectiveSystem = buildEffectiveSystemInstruction(settings, activeProject)

        studioStreamJob = viewModelScope.launch {
            val userPrefs = preferences.first()
            val apiKeyOverride = if (settings.model.provider.requiresKey) {
                userPrefs.apiKeyFor(settings.model.provider)
            } else null

            val result = aiService.streamPlaygroundReply(
                settings = settings,
                effectiveSystemInstruction = effectiveSystem,
                history = currentHistory,
                userPrompt = prompt,
                attachments = attachments,
                apiKeyOverride = apiKeyOverride
            ) { update ->
                _studioMessages.value = _studioMessages.value.map { msg ->
                    if (msg.id == modelMsgId) {
                        msg.copy(
                            text = update.text,
                            thoughtSummary = update.thoughtSummary,
                            modelId = update.activeModelId,
                            modelVersion = update.modelVersion,
                            wasFallback = update.wasFallback,
                            groundingSources = update.groundingSources,
                            promptTokens = update.promptTokens,
                            outputTokens = update.outputTokens,
                            thoughtTokens = update.thoughtTokens,
                            totalTokens = update.totalTokens,
                            latencyMs = update.latencyMs
                        )
                    } else msg
                }
            }

            result.onSuccess { finalUpdate ->
                _studioMessages.value = _studioMessages.value.map { msg ->
                    if (msg.id == modelMsgId) {
                        msg.copy(
                            text = finalUpdate.text,
                            thoughtSummary = finalUpdate.thoughtSummary,
                            modelId = finalUpdate.activeModelId,
                            modelVersion = finalUpdate.modelVersion,
                            wasFallback = finalUpdate.wasFallback,
                            groundingSources = finalUpdate.groundingSources,
                            promptTokens = finalUpdate.promptTokens,
                            outputTokens = finalUpdate.outputTokens,
                            thoughtTokens = finalUpdate.thoughtTokens,
                            totalTokens = finalUpdate.totalTokens,
                            latencyMs = finalUpdate.latencyMs,
                            isError = false
                        )
                    } else msg
                }
                _isStudioStreaming.value = false
                if (finalUpdate.wasFallback) {
                    _messages.tryEmit("Switched temporarily to Gemini 3.5 Flash-Lite due to demand")
                }
                saveCurrentSessionToCloudInternal(silent = true)
            }.onFailure { err ->
                val errorText = err.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Could not generate a response. Check connection and try again."
                _studioMessages.value = _studioMessages.value.map { msg ->
                    if (msg.id == modelMsgId) {
                        msg.copy(text = errorText, isError = true)
                    } else msg
                }
                _isStudioStreaming.value = false
            }
        }
    }

    fun regenerateLastTurn() {
        if (_isStudioStreaming.value) return
        val msgs = _studioMessages.value
        val lastUserIdx = msgs.indexOfLast { it.role == "user" }
        if (lastUserIdx < 0) return
        val lastUserPrompt = msgs[lastUserIdx].text
        // Drop the last user message and any trailing model response so sendStudioPrompt re-adds cleanly
        _studioMessages.value = msgs.subList(0, lastUserIdx)
        sendStudioPrompt(lastUserPrompt)
    }

    fun saveCurrentSessionToCloud() {
        viewModelScope.launch {
            saveCurrentSessionToCloudInternal(silent = false)
        }
    }

    private suspend fun saveCurrentSessionToCloudInternal(silent: Boolean) {
        val validMessages = _studioMessages.value.filter { !it.isError && it.text.isNotBlank() }
        if (validMessages.isEmpty()) {
            if (!silent) _messages.tryEmit("Send a prompt before saving")
            return
        }
        val settings = _studioSettings.value
        val encoded = StudioAiConfig.encodeMessagesJson(validMessages)
        repository.savePlaygroundSession(
            sessionId = _activeSessionId.value,
            title = _activeSessionTitle.value,
            projectId = _activeProjectId.value,
            modelId = settings.model.modelId,
            effortKey = settings.effort.name,
            systemInstruction = settings.systemInstruction,
            temperature = settings.temperature.toDouble(),
            topP = settings.topP.toDouble(),
            maxOutputTokens = settings.maxOutputTokens.toLong(),
            toolsEnabled = settings.enabledToolKeys(),
            messagesJson = encoded,
            messageCount = validMessages.size
        ).onSuccess { savedId ->
            _activeSessionId.value = savedId
            if (!silent) _messages.tryEmit("Session saved to cloud")
        }.onFailure { err ->
            if (!silent) _messages.tryEmit(err.friendlyFirestoreMessage("Failed to save session."))
        }
    }

    fun exportCurrentStudioMarkdown(): String {
        val projectTitle = (projectsState.value as? UiState.Success)?.data
            ?.firstOrNull { it.id == _activeProjectId.value }?.title
        return StudioAiConfig.exportSessionMarkdown(
            title = _activeSessionTitle.value,
            projectTitle = projectTitle,
            messages = _studioMessages.value
        )
    }

    // --- AgentForge Collaborative Multi-AI State & Actions ---
    private val _forgeState = MutableStateFlow(com.example.domain.model.ForgeSessionState())
    val forgeState: StateFlow<com.example.domain.model.ForgeSessionState> = _forgeState.asStateFlow()
    private var forgeJob: Job? = null

    fun startForgeSession(
        prompt: String,
        mode: com.example.domain.model.ForgeMode = com.example.domain.model.ForgeMode.FULL_ARCHITECT
    ) {
        val clean = prompt.trim()
        if (clean.isBlank()) {
            _messages.tryEmit("Please enter a challenge, app idea, or spec to forge.")
            return
        }
        forgeJob?.cancel()
        forgeJob = viewModelScope.launch {
            val userPrefs = preferences.first()
            val activeProject = (projectsState.value as? UiState.Success)?.data
                ?.firstOrNull { it.id == _activeProjectId.value }

            agentForgeEngine.runForgeSession(
                userPrompt = clean,
                mode = mode,
                project = activeProject,
                openRouterKey = userPrefs.apiKeyFor(com.example.domain.model.AiProvider.OPENROUTER),
                groqKey = userPrefs.apiKeyFor(com.example.domain.model.AiProvider.GROQ),
                onStateUpdate = { state ->
                    _forgeState.value = state
                }
            )
        }
    }

    fun cancelForgeSession() {
        forgeJob?.cancel()
        _forgeState.value = _forgeState.value.copy(
            isRunning = false,
            activeRole = null
        )
    }

    fun resetForgeSession() {
        forgeJob?.cancel()
        _forgeState.value = com.example.domain.model.ForgeSessionState()
    }

    fun saveForgeMasterAsAsset(title: String) {
        val solution = _forgeState.value.masterSolution
        if (solution.isBlank()) {
            _messages.tryEmit("No forged master solution to save.")
            return
        }
        viewModelScope.launch {
            repository.createAsset(
                title = title.ifBlank { "Forged Spec: ${_forgeState.value.mode.title}" },
                category = AssetCategory.SPEC,
                content = solution,
                projectId = _activeProjectId.value
            ).onSuccess { _messages.tryEmit("Saved Master Spec to Assets!") }
            .onFailure { _messages.tryEmit(it.friendlyFirestoreMessage("Failed to save asset.")) }
        }
    }

    fun saveForgeMasterAsDecision(title: String) {
        val state = _forgeState.value
        val solution = state.masterSolution
        if (solution.isBlank()) {
            _messages.tryEmit("No forged solution to log.")
            return
        }
        viewModelScope.launch {
            repository.createDecision(
                title = title.ifBlank { "Forge Consensus: ${state.mode.title}" },
                decisionMade = "Adopted Multi-AI Consensus Architecture (${state.consensusScore}% alignment)",
                rationale = "Harmonized by Chief Architect, Speed Challenger & Deep Reasoner in AgentForge",
                alternatives = "Individual agent blueprints before master synthesis",
                projectId = _activeProjectId.value,
                aiSummary = solution.take(1200)
            ).onSuccess { _messages.tryEmit("Logged Forge Master Solution to Decision Log!") }
            .onFailure { _messages.tryEmit(it.friendlyFirestoreMessage("Failed to log decision.")) }
        }
    }

    fun exportForgeToPlayground(): String {
        val state = _forgeState.value
        val solution = state.masterSolution
        if (solution.isBlank()) {
            _messages.tryEmit("No forged solution to export.")
            return ""
        }
        _studioMessages.value = listOf(
            StudioMessage(
                role = "user",
                text = "Here is the master architecture forged by the AgentForge Council for:\n${state.prompt}"
            ),
            StudioMessage(
                role = "model",
                text = solution,
                modelId = StudioModelOption.HYDROGEN.modelId,
                thoughtSummary = "Multi-agent consensus synthesized across Chief Architect, Speed Challenger, and Deep Reasoner."
            )
        )
        _activeSessionTitle.value = "Forge: ${state.mode.title}"
        _messages.tryEmit("Loaded forged architecture into Studio!")
        return solution
    }

    fun setProviderApiKey(provider: com.example.domain.model.AiProvider, key: String) {
        viewModelScope.launch {
            preferencesRepository.setProviderApiKey(provider, key)
            _messages.tryEmit(
                if (key.isBlank()) "${provider.displayName} API key removed"
                else "${provider.displayName} API key saved"
            )
        }
    }

    fun setOpenRouterApiKey(key: String) =
        setProviderApiKey(com.example.domain.model.AiProvider.OPENROUTER, key)

    fun setGroqApiKey(key: String) =
        setProviderApiKey(com.example.domain.model.AiProvider.GROQ, key)

    /**
     * Runs a single prompt directly against the specified model (Gemini, OpenRouter, or Groq),
     * measuring wall-clock latency in milliseconds. Used by Model Compare, Custom Agent Builder,
     * Live Voice summarization, and Vibe Canvas generation.
     */
    suspend fun runSingleModelPrompt(
        model: StudioModelOption,
        prompt: String,
        systemInstruction: String? = null
    ): Result<Pair<String, Long>> {
        val clean = prompt.trim()
        if (clean.isEmpty()) {
            return Result.failure(IllegalArgumentException("Prompt cannot be empty."))
        }
        val userPrefs = preferences.first()
        val apiKeyOverride = if (model.provider.requiresKey) {
            userPrefs.apiKeyFor(model.provider)
        } else null
        val baseSettings = _studioSettings.value.copy(
            model = model,
            enableGoogleSearch = false,
            enableUrlContext = false,
            enableCodeExecution = false,
            jsonPreset = JsonOutputPreset.OFF,
            includeThoughts = false
        )
        val effectiveSys = systemInstruction?.takeIf { it.isNotBlank() }
            ?: "You are NEXORA, a concise and practical engineering assistant."
        val startMs = System.currentTimeMillis()
        val result = aiService.streamPlaygroundReply(
            settings = baseSettings,
            effectiveSystemInstruction = effectiveSys,
            history = emptyList(),
            userPrompt = clean,
            attachments = emptyList(),
            apiKeyOverride = apiKeyOverride,
            onStreamUpdate = { }
        )
        val elapsedMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
        return result.map { update ->
            Pair(update.text, if (update.latencyMs > 0L) update.latencyMs else elapsedMs)
        }
    }

    fun generateVibeCode(prompt: String, onResult: (String) -> Unit) {
        val clean = prompt.trim()
        if (clean.isEmpty()) {
            _messages.tryEmit("Describe the UI change you want first.")
            return
        }
        viewModelScope.launch {
            _isStudioStreaming.value = true
            val model = _studioSettings.value.model
            val sys = "You are a senior Jetpack Compose Material 3 engineer. Output clean, idiomatic Kotlin Compose code wrapped in no extra commentary."
            runSingleModelPrompt(model, clean, sys)
                .onSuccess { (text, _) ->
                    onResult(text)
                    _messages.tryEmit("Updated Compose draft with ${model.shortName}")
                }
                .onFailure { err ->
                    _messages.tryEmit(err.localizedMessage ?: "Vibe generation failed.")
                }
            _isStudioStreaming.value = false
        }
    }

    private fun buildEffectiveSystemInstruction(
        settings: StudioRunSettings,
        activeProject: ProjectItem?
    ): String = buildString {
        val base = settings.systemInstruction.trim()
        if (base.isNotEmpty()) {
            appendLine(base)
        }
        if (settings.injectProjectContext && activeProject != null) {
            appendLine()
            appendLine("## Active NEXORA Project Context")
            appendLine("- Name: ${activeProject.title} (${activeProject.progress}% done)")
            if (activeProject.summary.isNotBlank()) {
                appendLine("- Summary: ${activeProject.summary}")
            }
            if (activeProject.stackApps.isNotEmpty()) {
                appendLine("- Tools/Stack: ${activeProject.stackApps.joinToString(", ")}")
            }
            if (activeProject.notes.isNotBlank()) {
                appendLine("- Notes: ${activeProject.notes.take(800)}")
            }
        }
        if (settings.injectTasksAndAssets) {
            val tasks = (dailyTasksState.value as? UiState.Success)?.data.orEmpty().take(5)
            val assets = (assetsState.value as? UiState.Success)?.data.orEmpty()
                .filter { activeProject == null || it.projectId == activeProject.id }
                .take(4)
            if (tasks.isNotEmpty()) {
                appendLine()
                appendLine("## Today's Top Tasks")
                tasks.forEach { t ->
                    appendLine("- [${if (t.completed) "x" else " "}] ${t.title}")
                }
            }
            if (assets.isNotEmpty()) {
                appendLine()
                appendLine("## Relevant Workspace Assets")
                assets.forEach { a ->
                    appendLine("- ${a.title} (${AssetCategory.fromRaw(a.category).label}): ${a.content.take(220).replace("\n", " ")}")
                }
            }
        }
    }.trim()

    // --- Workspace Actions ---
    fun loadStarterWorkspace() {
        viewModelScope.launch {
            _isBusy.value = true
            repository.loadStarterWorkspace()
                .onSuccess { _messages.tryEmit("Starter workspace loaded!") }
                .onFailure { _messages.tryEmit(it.friendlyFirestoreMessage("Could not load starter workspace.")) }
            _isBusy.value = false
        }
    }

    fun launchTemplate(template: WorkflowTemplate, onLaunched: ((String) -> Unit)? = null) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.launchTemplate(template)
                .onSuccess { newId ->
                    _confettiBurst.value += 1
                    _activeProjectId.value = newId
                    onLaunched?.invoke(newId)
                    _messages.tryEmit("Launched ${template.title}!")
                }
                .onFailure { _messages.tryEmit(it.friendlyFirestoreMessage("Could not launch template.")) }
            _isBusy.value = false
        }
    }

    fun createProject(
        title: String,
        accent: AccentKey,
        summary: String,
        stackAppsCsv: String,
        notes: String = "",
        progress: Int = 0,
        selectAsActive: Boolean = false
    ) {
        val apps = stackAppsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        viewModelScope.launch {
            _isBusy.value = true
            repository.createProject(title, accent, summary, apps, notes, progress)
                .onSuccess { newId ->
                    if (selectAsActive) _activeProjectId.value = newId
                    _messages.tryEmit("Project \"$title\" created")
                }
                .onFailure { _messages.tryEmit(it.friendlyFirestoreMessage("Failed to create project.")) }
            _isBusy.value = false
        }
    }

    fun updateProject(
        projectId: String,
        title: String,
        accent: AccentKey,
        progress: Int,
        summary: String,
        stackAppsCsv: String,
        notes: String
    ) {
        val apps = stackAppsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateProject(projectId, title, accent, progress, summary, apps, notes)
                .onSuccess { _messages.tryEmit("Saved & draft updated") }
                .onFailure { _messages.tryEmit(it.friendlyFirestoreMessage("Failed to update project.")) }
            _isBusy.value = false
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            repository.deleteProject(projectId)
                .onSuccess {
                    if (_activeProjectId.value == projectId) _activeProjectId.value = null
                    _messages.tryEmit("Project removed")
                }
                .onFailure { _messages.tryEmit(it.friendlyFirestoreMessage("Failed to delete project.")) }
        }
    }

    fun toggleDailyTask(task: DailyTask) {
        val next = !task.completed
        if (next) _confettiBurst.value += 1
        viewModelScope.launch {
            repository.toggleDailyTask(task, next)
                .onFailure { _messages.tryEmit(it.friendlyFirestoreMessage("Could not update task.")) }
        }
    }

    fun addDailyTask(title: String, projectId: String? = null) {
        val currentCount = (dailyTasksState.value as? UiState.Success)?.data?.size ?: 0
        viewModelScope.launch {
            repository.addDailyTask(title, sortOrder = currentCount, projectId = projectId)
                .onSuccess { _messages.tryEmit("Added to Daily Top 3") }
                .onFailure { _messages.tryEmit(it.friendlyFirestoreMessage("Could not add task.")) }
        }
    }

    fun updateDailyTaskTitle(taskId: String, title: String) {
        viewModelScope.launch {
            repository.updateDailyTaskTitle(taskId, title)
                .onSuccess { _messages.tryEmit("Task updated") }
                .onFailure { _messages.tryEmit(it.friendlyFirestoreMessage("Could not update task.")) }
        }
    }

    fun clearCompletedTasks() {
        val current = (dailyTasksState.value as? UiState.Success)?.data.orEmpty()
        viewModelScope.launch {
            repository.clearCompletedDailyTasks(current)
                .onSuccess { removed ->
                    if (removed > 0) _messages.tryEmit("Cleared $removed done task${if (removed == 1) "" else "s"}")
                }
                .onFailure { _messages.tryEmit(it.friendlyFirestoreMessage("Could not clear tasks.")) }
        }
    }

    fun deleteDailyTask(taskId: String) {
        viewModelScope.launch {
            repository.deleteDailyTask(taskId)
                .onFailure { _messages.tryEmit(it.friendlyFirestoreMessage("Could not remove task.")) }
        }
    }

    fun markDraftRestored(draft: WorkspaceDraft) {
        viewModelScope.launch {
            repository.logDraftRestored(draft)
                .onSuccess { _messages.tryEmit("Restored ${draft.title}") }
                .onFailure { _messages.tryEmit(it.friendlyFirestoreMessage("Could not restore draft.")) }
        }
    }

    fun deleteDraft(draftId: String) {
        viewModelScope.launch {
            repository.deleteDraft(draftId)
                .onSuccess { _messages.tryEmit("Draft removed") }
                .onFailure { _messages.tryEmit(it.friendlyFirestoreMessage("Could not delete draft.")) }
        }
    }

    fun deleteTimelineEvent(eventId: String) {
        viewModelScope.launch {
            repository.deleteTimelineEvent(eventId)
                .onFailure { _messages.tryEmit(it.friendlyFirestoreMessage("Could not delete timeline event.")) }
        }
    }

    fun createAsset(
        title: String,
        category: AssetCategory,
        content: String,
        projectId: String? = null,
        imageUri: String? = null
    ) {
        viewModelScope.launch {
            repository.createAsset(title, category, content, projectId, imageUri)
                .onSuccess { _messages.tryEmit("Saved to Assets") }
                .onFailure { _messages.tryEmit(it.friendlyFirestoreMessage("Failed to save asset.")) }
        }
    }

    fun updateAsset(
        assetId: String,
        title: String,
        category: AssetCategory,
        content: String,
        projectId: String? = null,
        imageUri: String? = null
    ) {
        viewModelScope.launch {
            repository.updateAsset(assetId, title, category, content, projectId, imageUri)
                .onSuccess { _messages.tryEmit("Asset updated") }
                .onFailure { _messages.tryEmit(it.friendlyFirestoreMessage("Failed to update asset.")) }
        }
    }

    fun deleteAsset(assetId: String) {
        viewModelScope.launch {
            repository.deleteAsset(assetId)
                .onSuccess { _messages.tryEmit("Asset deleted") }
                .onFailure { _messages.tryEmit(it.friendlyFirestoreMessage("Failed to delete asset.")) }
        }
    }

    fun createDecision(
        title: String,
        decisionMade: String,
        rationale: String,
        alternatives: String,
        projectId: String? = null,
        aiSummary: String? = null
    ) {
        viewModelScope.launch {
            repository.createDecision(title, decisionMade, rationale, alternatives, projectId, aiSummary)
                .onSuccess {
                    _decisionAiState.value = UiState.Idle
                    _messages.tryEmit("Decision logged")
                }
                .onFailure { _messages.tryEmit(it.friendlyFirestoreMessage("Failed to save decision.")) }
        }
    }

    fun updateDecision(
        decisionId: String,
        title: String,
        decisionMade: String,
        rationale: String,
        alternatives: String,
        projectId: String? = null,
        aiSummary: String? = null
    ) {
        viewModelScope.launch {
            repository.updateDecision(decisionId, title, decisionMade, rationale, alternatives, projectId, aiSummary)
                .onSuccess {
                    _decisionAiState.value = UiState.Idle
                    _messages.tryEmit("Decision updated")
                }
                .onFailure { _messages.tryEmit(it.friendlyFirestoreMessage("Failed to update decision.")) }
        }
    }

    fun deleteDecision(decisionId: String) {
        viewModelScope.launch {
            repository.deleteDecision(decisionId)
                .onSuccess { _messages.tryEmit("Decision deleted") }
                .onFailure { _messages.tryEmit(it.friendlyFirestoreMessage("Failed to delete decision.")) }
        }
    }

    fun deleteStuckSolve(solveId: String) {
        viewModelScope.launch {
            repository.deleteStuckSolve(solveId)
                .onFailure { _messages.tryEmit(it.friendlyFirestoreMessage("Failed to delete entry.")) }
        }
    }

    // --- Markdown Export Helpers ---
    fun exportWorkspaceMarkdown(): String {
        val projects = (projectsState.value as? UiState.Success)?.data.orEmpty()
        val tasks = (dailyTasksState.value as? UiState.Success)?.data.orEmpty()
        val decisions = (decisionsState.value as? UiState.Success)?.data.orEmpty()
        val assets = (assetsState.value as? UiState.Success)?.data.orEmpty()
        return PluginCatalog.exportWorkspaceMarkdown(projects, tasks, decisions, assets)
    }

    fun exportProjectMarkdown(project: ProjectItem): String =
        PluginCatalog.exportProjectMarkdown(project)

    fun exportDecisionMarkdown(decision: DecisionEntry): String =
        PluginCatalog.exportDecisionMarkdown(decision)

    // --- Live Gemini AI Actions ---
    fun runCommandStack(prompt: String) {
        val clean = prompt.trim()
        if (clean.isEmpty()) {
            _commandStackState.value = UiState.Error("Type what you want to build or cook first.")
            return
        }
        viewModelScope.launch {
            _streamingProgressChars.value = 0
            _commandStackState.value = UiState.Loading
            aiService.generateSmartStack(clean) { len -> _streamingProgressChars.value = len }
                .onSuccess { result ->
                    _commandStackState.value = UiState.Success(result)
                    repository.saveStuckSolve(
                        blocker = clean,
                        steps = result.steps,
                        source = SolveSource.COMMAND_STACK,
                        stackTitle = result.stackTitle,
                        tools = result.tools
                    )
                }
                .onFailure { e ->
                    _commandStackState.value = UiState.Error(
                        e.localizedMessage ?: "Smart Stack generation failed. Check connection and try again."
                    )
                }
        }
    }

    fun clearCommandStackState() {
        _commandStackState.value = UiState.Idle
    }

    fun runStuckSolver(blocker: String, projectContext: String? = null) {
        val clean = blocker.trim()
        if (clean.isEmpty()) {
            _stuckSolverState.value = UiState.Error("Describe what's blocking you to get 3 unblock steps.")
            return
        }
        viewModelScope.launch {
            _streamingProgressChars.value = 0
            _stuckSolverState.value = UiState.Loading
            aiService.generateStuckSteps(clean, projectContext) { len -> _streamingProgressChars.value = len }
                .onSuccess { result ->
                    _stuckSolverState.value = UiState.Success(result)
                    repository.saveStuckSolve(
                        blocker = clean,
                        steps = result.steps,
                        source = SolveSource.STUCK_SOLVER
                    )
                }
                .onFailure { e ->
                    _stuckSolverState.value = UiState.Error(
                        e.localizedMessage ?: "Stuck Solver failed. Please try again."
                    )
                }
        }
    }

    fun clearStuckSolverState() {
        _stuckSolverState.value = UiState.Idle
    }

    fun runHandoffBridge(designBrief: String, attachedBitmap: Bitmap?) {
        val clean = designBrief.trim()
        if (clean.isEmpty() && attachedBitmap == null) {
            _handoffState.value = UiState.Error("Describe your UI or attach a screenshot first.")
            return
        }
        viewModelScope.launch {
            _streamingProgressChars.value = 0
            _handoffState.value = UiState.Loading
            val prompt = clean.ifBlank { "Convert the attached UI screenshot into Jetpack Compose specs and code." }
            aiService.generateHandoffSpec(prompt, attachedBitmap) { len -> _streamingProgressChars.value = len }
                .onSuccess { result -> _handoffState.value = UiState.Success(result) }
                .onFailure { e ->
                    _handoffState.value = UiState.Error(
                        e.localizedMessage ?: "Handoff Bridge failed. Please try again."
                    )
                }
        }
    }

    fun clearHandoffState() {
        _handoffState.value = UiState.Idle
    }

    fun summarizeDecision(title: String, decisionMade: String, rationale: String, alternatives: String) {
        if (title.isBlank() || decisionMade.isBlank()) {
            _decisionAiState.value = UiState.Error("Add a title and decision before asking AI for a critique.")
            return
        }
        viewModelScope.launch {
            _decisionAiState.value = UiState.Loading
            aiService.summarizeDecision(title, decisionMade, rationale, alternatives)
                .onSuccess { summary -> _decisionAiState.value = UiState.Success(summary) }
                .onFailure { e ->
                    _decisionAiState.value = UiState.Error(e.localizedMessage ?: "Could not summarize trade-offs.")
                }
        }
    }

    fun clearDecisionAiState() {
        _decisionAiState.value = UiState.Idle
    }

    fun notifyMessage(msg: String) {
        _messages.tryEmit(msg)
    }
}
