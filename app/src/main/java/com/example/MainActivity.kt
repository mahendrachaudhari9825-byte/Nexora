package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.UiState
import com.example.core.configureAppCheck
import com.example.core.shareTextContent
import com.example.domain.model.AccentKey
import com.example.domain.model.AssetCategory
import com.example.domain.model.DailyTask
import com.example.domain.model.NexoraPluginId
import com.example.domain.model.ProjectItem
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.ui.auth.launchGoogleSignIn
import com.example.ui.auth.performSignOut
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.components.AmbientBlobs
import com.example.ui.components.ConfettiBurstOverlay
import com.example.ui.components.NexoraBottomNav
import com.example.ui.components.NexoraNavigationRail
import com.example.ui.screens.AddDailyTaskSheet
import com.example.ui.screens.AgentForgeScreen
import com.example.ui.screens.AiKeysSheet
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ColorTokenLabSheet
import com.example.ui.screens.CommandStackSheet
import com.example.ui.screens.CraftStudioScreen
import com.example.ui.screens.DailyTop3Sheet
import com.example.ui.screens.DecisionLogSheet
import com.example.ui.screens.DeepMindHubScreen
import com.example.ui.screens.ExportHubSheet
import com.example.ui.screens.FocusTimerSheet
import com.example.ui.screens.HandoffBridgeSheet
import com.example.ui.screens.MeScreen
import com.example.ui.screens.ModelSwitcherSheet
import com.example.ui.screens.PluginHubSheet
import com.example.ui.screens.ProjectEditorSheet
import com.example.ui.screens.ProjectSystemSheet
import com.example.ui.screens.SessionHistorySheet
import com.example.ui.screens.StuckSolverSheet
import com.example.ui.screens.StudioAttachmentSheet
import com.example.ui.screens.StudioPlaygroundScreen
import com.example.ui.screens.StudioRunSettingsSheet
import com.example.ui.screens.TemplateVaultSheet
import com.example.ui.theme.NexoraTheme
import com.example.ui.theme.NexoraThemeTokens
import com.example.ui.viewmodel.NexoraTab
import com.example.ui.viewmodel.ThemeViewModel
import com.example.ui.viewmodel.WorkspaceViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // CRITICAL: Configure App Check with launch intent BEFORE Compose UI, ViewModels, or Firebase calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            val themeViewModel: ThemeViewModel = hiltViewModel()
            val prefs by themeViewModel.preferences.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val effectiveDark = if (prefs.hasExplicitThemeChoice) prefs.isDarkMode else true

            NexoraTheme(
                darkTheme = effectiveDark,
                calmMode = prefs.isCalmMode
            ) {
                NexoraAppRoot(
                    isDarkMode = effectiveDark,
                    isCalmMode = prefs.isCalmMode,
                    isSoundEnabled = prefs.isSoundEnabled,
                    onToggleLamp = { themeViewModel.toggleDarkModeWithLamp(effectiveDark) },
                    onToggleCalm = { themeViewModel.toggleCalmMode() },
                    onToggleSound = { themeViewModel.toggleSoundEnabled() },
                    onTestChime = { themeViewModel.playTestChime() }
                )
            }
        }
    }
}

@Composable
private fun NexoraAppRoot(
    isDarkMode: Boolean,
    isCalmMode: Boolean,
    isSoundEnabled: Boolean,
    onToggleLamp: () -> Unit,
    onToggleCalm: () -> Unit,
    onToggleSound: () -> Unit,
    onTestChime: () -> Unit
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isGuestMode by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                isGuestMode = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null && !isGuestMode) {
        AuthScreen(
            isDarkMode = isDarkMode,
            onToggleLamp = onToggleLamp,
            onContinueAsGuest = { isGuestMode = true },
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
                isGuestMode = false
            }
        )
    } else {
        val sessionKey = currentUser?.uid ?: "guest_sandbox"
        key(sessionKey) {
            val workspaceViewModel: WorkspaceViewModel = hiltViewModel(key = sessionKey)
            NexoraWorkspaceShell(
                user = currentUser,
                isGuest = currentUser == null,
                onPromptSignIn = { isGuestMode = false },
                viewModel = workspaceViewModel,
                isDarkMode = isDarkMode,
                isCalmMode = isCalmMode,
                isSoundEnabled = isSoundEnabled,
                onToggleLamp = onToggleLamp,
                onToggleCalm = onToggleCalm,
                onToggleSound = onToggleSound,
                onTestChime = onTestChime
            )
        }
    }
}

@Composable
private fun NexoraWorkspaceShell(
    user: FirebaseUser?,
    isGuest: Boolean,
    onPromptSignIn: () -> Unit,
    viewModel: WorkspaceViewModel,
    isDarkMode: Boolean,
    isCalmMode: Boolean,
    isSoundEnabled: Boolean,
    onToggleLamp: () -> Unit,
    onToggleCalm: () -> Unit,
    onToggleSound: () -> Unit,
    onTestChime: () -> Unit
) {
    val colors = NexoraThemeTokens.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val projectsState by viewModel.projectsState.collectAsStateWithLifecycle()
    val dailyTasksState by viewModel.dailyTasksState.collectAsStateWithLifecycle()
    val draftsState by viewModel.draftsState.collectAsStateWithLifecycle()
    val assetsState by viewModel.assetsState.collectAsStateWithLifecycle()
    val decisionsState by viewModel.decisionsState.collectAsStateWithLifecycle()
    val stuckSolvesState by viewModel.stuckSolvesState.collectAsStateWithLifecycle()
    val timelineState by viewModel.timelineState.collectAsStateWithLifecycle()
    val playgroundSessionsState by viewModel.playgroundSessionsState.collectAsStateWithLifecycle()
    val activeProjectId by viewModel.activeProjectId.collectAsStateWithLifecycle()
    val activeSessionId by viewModel.activeSessionId.collectAsStateWithLifecycle()
    val studioSettings by viewModel.studioSettings.collectAsStateWithLifecycle()
    val studioMessages by viewModel.studioMessages.collectAsStateWithLifecycle()
    val studioAttachments by viewModel.studioAttachments.collectAsStateWithLifecycle()
    val isStudioStreaming by viewModel.isStudioStreaming.collectAsStateWithLifecycle()
    val focusTimer by viewModel.focusTimer.collectAsStateWithLifecycle()

    val commandStackState by viewModel.commandStackState.collectAsStateWithLifecycle()
    val stuckSolverState by viewModel.stuckSolverState.collectAsStateWithLifecycle()
    val handoffState by viewModel.handoffState.collectAsStateWithLifecycle()
    val decisionAiState by viewModel.decisionAiState.collectAsStateWithLifecycle()
    val streamChars by viewModel.streamingProgressChars.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val confettiBurst by viewModel.confettiBurst.collectAsStateWithLifecycle()

    val badgeText = if (isGuest) "SANDBOX" else viewModel.entitlementManager.badgeLabel()
    val projectsList = (projectsState as? UiState.Success)?.data.orEmpty()
    val dailyTasksList = (dailyTasksState as? UiState.Success)?.data.orEmpty()
    val assetsList = (assetsState as? UiState.Success)?.data.orEmpty()
    val decisionsList = (decisionsState as? UiState.Success)?.data.orEmpty()
    val sessionsList = (playgroundSessionsState as? UiState.Success)?.data.orEmpty()
    val activeProject = projectsList.firstOrNull { it.id == activeProjectId }

    val forgeState by viewModel.forgeState.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle(initialValue = com.example.domain.model.UserPreferences())

    var activeTab by remember { mutableStateOf(NexoraTab.LAB) }
    var isRailExpanded by remember { mutableStateOf(false) }
    var showAiKeysSheet by remember { mutableStateOf(false) }
    var showCommandSheet by remember { mutableStateOf(false) }
    var commandInitialPrompt by remember { mutableStateOf("") }
    var showStuckSheet by remember { mutableStateOf(false) }
    var showTaskSheet by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<DailyTask?>(null) }
    var showProjectEditor by remember { mutableStateOf(false) }
    var editingProject by remember { mutableStateOf<ProjectItem?>(null) }
    var showHandoffSheet by remember { mutableStateOf(false) }
    var showDecisionSheet by remember { mutableStateOf(false) }

    // Studio Playground sheets
    var showProjectSystem by remember { mutableStateOf(false) }
    var showModelPicker by remember { mutableStateOf(false) }
    var showRunSettings by remember { mutableStateOf(false) }
    var showSessionHistory by remember { mutableStateOf(false) }
    var showAttachmentSheet by remember { mutableStateOf(false) }
    var showDailyTasksSheet by remember { mutableStateOf(false) }

    // Plugin sheets
    var showPluginHub by remember { mutableStateOf(false) }
    var showFocusSheet by remember { mutableStateOf(false) }
    var showTemplateVault by remember { mutableStateOf(false) }
    var showColorLab by remember { mutableStateOf(false) }
    var showExportHub by remember { mutableStateOf(false) }

    BackHandler(enabled = activeTab != NexoraTab.LAB) {
        activeTab = NexoraTab.LAB
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg),
        containerColor = colors.bg,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = 96.dp)
            )
        }
    ) { innerPadding ->
        val estimatedTokens = remember(studioMessages, sessionsList) {
            val activeMsgsChars = studioMessages.sumOf { it.text.length }
            val sessionChars = sessionsList.sumOf { it.messagesJson.length }
            ((activeMsgsChars + sessionChars) / 4).coerceAtLeast(0)
        }
        val workshopProjectsCount = remember(activeTab) {
            viewModel.androidWorkspaceManager.listProjects().size
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
        ) {
            val useRail = maxWidth >= 700.dp
            AmbientBlobs()

            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail) {
                    NexoraNavigationRail(
                        activeTab = activeTab,
                        expanded = isRailExpanded,
                        onToggleExpand = { isRailExpanded = !isRailExpanded },
                        onSelectTab = { activeTab = it }
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = if (useRail) 960.dp else 560.dp)
                            .align(Alignment.TopCenter)
                    ) {
                        when (activeTab) {
                            NexoraTab.LAB -> StudioPlaygroundScreen(
                                isDarkMode = isDarkMode,
                                isCalmMode = isCalmMode,
                                accessBadgeText = badgeText,
                                activeProject = activeProject,
                                projectsCount = projectsList.size,
                                sessionsCount = sessionsList.size,
                                dailyTasksDone = dailyTasksList.count { it.completed },
                                dailyTasksTotal = dailyTasksList.size,
                                focusTimer = focusTimer,
                                settings = studioSettings,
                                messages = studioMessages,
                                attachments = studioAttachments,
                                isStreaming = isStudioStreaming,
                                onToggleLamp = onToggleLamp,
                                onToggleCalm = onToggleCalm,
                                onOpenProjectSystem = { showProjectSystem = true },
                                onOpenModelPicker = { showModelPicker = true },
                                onOpenRunSettings = { showRunSettings = true },
                                onOpenHistory = { showSessionHistory = true },
                                onOpenAttachments = { showAttachmentSheet = true },
                                onOpenDailyTasks = { showDailyTasksSheet = true },
                                onOpenHandoffBridge = {
                                    viewModel.clearHandoffState()
                                    showHandoffSheet = true
                                },
                                onOpenDecisionLog = {
                                    viewModel.clearDecisionAiState()
                                    showDecisionSheet = true
                                },
                                onOpenPlugins = { showPluginHub = true },
                                onOpenFocusTimer = { showFocusSheet = true },
                                onNewChat = { viewModel.startNewStudioSession(keepProject = true) },
                                onSelectEffort = { viewModel.selectEffort(it) },
                                onUpdateSettings = { viewModel.updateStudioSettings(it) },
                                onRemoveAttachment = { viewModel.removeStudioAttachment(it) },
                                onSendPrompt = { prompt, searchOverride, codeOverride ->
                                    viewModel.sendStudioPrompt(prompt, searchOverride, codeOverride)
                                },
                                onStopGeneration = { viewModel.stopStudioGeneration() },
                                onRegenerateLast = { viewModel.regenerateLastTurn() },
                                onDeleteMessage = { viewModel.deleteStudioMessage(it) },
                                onSaveMessageToAsset = { title, cat, content ->
                                    viewModel.createAsset(title, cat, content, projectId = activeProjectId)
                                },
                                onAddMessageToTop3 = { title ->
                                    viewModel.addDailyTask(title, projectId = activeProjectId)
                                },
                                onOpenAiKeys = { showAiKeysSheet = true },
                                onOpenTemplates = { showTemplateVault = true },
                                onOpenCraftStudio = { activeTab = NexoraTab.CRAFT },
                                onOpenAgentForge = { activeTab = NexoraTab.FORGE },
                                onNotify = { viewModel.notifyMessage(it) }
                            )

                            NexoraTab.CRAFT -> CraftStudioScreen(
                                isDarkMode = isDarkMode,
                                isCalmMode = isCalmMode,
                                accessBadgeText = badgeText,
                                workspaceManager = viewModel.androidWorkspaceManager,
                                isAiStreaming = isStudioStreaming,
                                onToggleLamp = onToggleLamp,
                                onToggleCalm = onToggleCalm,
                                onGenerateVibeCode = { prompt, cb ->
                                    viewModel.generateVibeCode(prompt, cb)
                                },
                                onNotify = { viewModel.notifyMessage(it) }
                            )

                            NexoraTab.FORGE -> AgentForgeScreen(
                                isDarkMode = isDarkMode,
                                isCalmMode = isCalmMode,
                                accessBadgeText = badgeText,
                                activeProject = activeProject,
                                forgeState = forgeState,
                                onToggleLamp = onToggleLamp,
                                onToggleCalm = onToggleCalm,
                                onStartForge = { prompt, mode -> viewModel.startForgeSession(prompt, mode) },
                                onCancelForge = { viewModel.cancelForgeSession() },
                                onResetForge = { viewModel.resetForgeSession() },
                                onSaveAsAsset = { title -> viewModel.saveForgeMasterAsAsset(title) },
                                onSaveAsDecision = { title -> viewModel.saveForgeMasterAsDecision(title) },
                                onExportToPlayground = {
                                    viewModel.exportForgeToPlayground()
                                    activeTab = NexoraTab.LAB
                                },
                                onOpenAiKeys = { showAiKeysSheet = true },
                                onOpenProjectSystem = { showProjectSystem = true },
                                onRunSingleModel = { model, prompt, sys ->
                                    viewModel.runSingleModelPrompt(model, prompt, sys)
                                },
                                onNotify = { viewModel.notifyMessage(it) }
                            )

                            NexoraTab.HUB -> DeepMindHubScreen(
                                isDarkMode = isDarkMode,
                                isCalmMode = isCalmMode,
                                accessBadgeText = badgeText,
                                onToggleLamp = onToggleLamp,
                                onToggleCalm = onToggleCalm,
                                onOpenModelInLab = { model ->
                                    viewModel.selectStudioModel(model)
                                    activeTab = NexoraTab.LAB
                                },
                                onRunSingleModel = { model, prompt, sys ->
                                    viewModel.runSingleModelPrompt(model, prompt, sys)
                                },
                                onNotify = { viewModel.notifyMessage(it) }
                            )

                            NexoraTab.ME -> MeScreen(
                                displayName = user?.displayName.orEmpty().ifBlank { if (isGuest) "Guest Creator" else "Creator" },
                                email = user?.email.orEmpty().ifBlank { if (isGuest) "Sandbox Mode (In-Memory)" else "Signed In" },
                                photoUrl = user?.photoUrl?.toString(),
                                isDarkMode = isDarkMode,
                                isCalmMode = isCalmMode,
                                isSoundEnabled = isSoundEnabled,
                                accessBadgeText = badgeText,
                                projectCount = projectsList.size,
                                tasksDoneCount = (dailyTasksState as? UiState.Success)?.data?.count { it.completed } ?: 0,
                                assetCount = assetsList.size,
                                decisionCount = decisionsList.size,
                                isGuest = isGuest,
                                sessionCount = sessionsList.size,
                                estimatedTokens = estimatedTokens,
                                workshopProjectsCount = workshopProjectsCount,
                                onSignInGoogle = {
                                    launchGoogleSignIn(
                                        context = context,
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        onAuthSuccess = {
                                            viewModel.notifyMessage("Signed in with Google! Cloud sync active.")
                                        },
                                        onAuthCancelled = { },
                                        onAuthError = { msg -> viewModel.notifyMessage(msg) }
                                    )
                                },
                                onToggleLamp = onToggleLamp,
                                onToggleCalm = onToggleCalm,
                                onToggleSound = onToggleSound,
                                onTestChime = onTestChime,
                                onOpenPlugins = { showPluginHub = true },
                                onOpenApiKeys = { showAiKeysSheet = true },
                                onExportDigest = {
                                    shareTextContent(context, "NEXORA Workspace Digest", viewModel.exportWorkspaceMarkdown())
                                },
                                onSignOut = {
                                    if (isGuest) {
                                        onPromptSignIn()
                                    } else {
                                        performSignOut(
                                            credentialManager = credentialManager,
                                            scope = scope,
                                            onComplete = { onPromptSignIn() }
                                        )
                                    }
                                }
                            )
                        }
                    }

                    // Non-floating flush bottom-docked liquid glass Google 4-color bar (compact screens)
                    if (!useRail) {
                        NexoraBottomNav(
                            activeTab = activeTab,
                            onSelectTab = { activeTab = it },
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }
            }

            // Confetti burst overlay for Daily Top 3 & Focus completions
            ConfettiBurstOverlay(burstTrigger = confettiBurst)
        }
    }

    // --- Interactive Modal Sheets ---
    if (showCommandSheet) {
        CommandStackSheet(
            initialPrompt = commandInitialPrompt,
            state = commandStackState,
            streamChars = streamChars,
            onRunPrompt = { viewModel.runCommandStack(it) },
            onSaveAsProject = { stack ->
                viewModel.createProject(
                    title = stack.stackTitle,
                    accent = AccentKey.VIOLET,
                    summary = stack.summary,
                    stackAppsCsv = stack.tools.joinToString(", "),
                    notes = stack.steps.mapIndexed { i, s -> "${i + 1}. $s" }.joinToString("\n"),
                    progress = 0
                )
                showCommandSheet = false
            },
            onAddStepToTop3 = { viewModel.addDailyTask(it) },
            onNotify = { viewModel.notifyMessage(it) },
            onDismiss = { showCommandSheet = false }
        )
    }

    if (showStuckSheet) {
        StuckSolverSheet(
            projects = projectsList,
            state = stuckSolverState,
            streamChars = streamChars,
            onSolve = { blocker, ctx -> viewModel.runStuckSolver(blocker, ctx) },
            onPushToTop3 = { step -> viewModel.addDailyTask(step) },
            onNotify = { viewModel.notifyMessage(it) },
            onDismiss = { showStuckSheet = false }
        )
    }

    if (showTaskSheet) {
        AddDailyTaskSheet(
            editingTask = editingTask,
            onSave = { title ->
                val target = editingTask
                if (target == null) viewModel.addDailyTask(title)
                else viewModel.updateDailyTaskTitle(target.id, title)
            },
            onNotify = { viewModel.notifyMessage(it) },
            onDismiss = { showTaskSheet = false }
        )
    }

    if (showProjectEditor) {
        val currentProject = editingProject
        val linkedCount = currentProject?.let { p -> assetsList.count { it.projectId == p.id } } ?: 0
        ProjectEditorSheet(
            existing = currentProject,
            linkedAssetCount = linkedCount,
            onSave = { title, accent, progress, summary, appsCsv, notes ->
                val target = editingProject
                if (target == null) {
                    viewModel.createProject(title, accent, summary, appsCsv, notes, progress, selectAsActive = true)
                } else {
                    viewModel.updateProject(target.id, title, accent, progress, summary, appsCsv, notes)
                }
            },
            onDelete = currentProject?.let { target -> { viewModel.deleteProject(target.id) } },
            onStartFocus = { proj ->
                viewModel.setFocusPreset(25, proj.title, proj.id)
                viewModel.startFocusTimer()
                showFocusSheet = true
            },
            onSolveBlocker = {
                viewModel.clearStuckSolverState()
                showStuckSheet = true
            },
            onDismiss = { showProjectEditor = false }
        )
    }

    if (showHandoffSheet) {
        HandoffBridgeSheet(
            state = handoffState,
            streamChars = streamChars,
            onGenerate = { brief, bmp -> viewModel.runHandoffBridge(brief, bmp) },
            onSaveSpecAsset = { spec ->
                val body = buildString {
                    appendLine(spec.overview)
                    appendLine()
                    appendLine("Tokens:")
                    spec.designTokens.forEach { appendLine("- $it") }
                    appendLine()
                    appendLine("Components:")
                    spec.components.forEach { appendLine("- $it") }
                    appendLine()
                    appendLine("Compose Snippet:")
                    appendLine(spec.codeSnippet)
                }
                viewModel.createAsset(
                    title = spec.title,
                    category = AssetCategory.SPEC,
                    content = body
                )
                showHandoffSheet = false
            },
            onCopyMessage = { viewModel.notifyMessage(it) },
            onDismiss = { showHandoffSheet = false }
        )
    }

    if (showDecisionSheet) {
        DecisionLogSheet(
            projects = projectsList,
            decisionsState = decisionsState,
            aiSummaryState = decisionAiState,
            onAskAiCritique = { t, d, r, a -> viewModel.summarizeDecision(t, d, r, a) },
            onCreateDecision = { t, d, r, a, pid, s -> viewModel.createDecision(t, d, r, a, projectId = pid, aiSummary = s) },
            onUpdateDecision = { id, t, d, r, a, pid, s -> viewModel.updateDecision(id, t, d, r, a, projectId = pid, aiSummary = s) },
            onDeleteDecision = { viewModel.deleteDecision(it) },
            onDismiss = { showDecisionSheet = false }
        )
    }

    // --- Plugin Modal Sheets ---
    if (showPluginHub) {
        PluginHubSheet(
            completedFocusSessions = focusTimer.completedSessions,
            onOpenPlugin = { id ->
                showPluginHub = false
                when (id) {
                    NexoraPluginId.FOCUS_TIMER -> showFocusSheet = true
                    NexoraPluginId.VOICE_CAPTURE -> {
                        commandInitialPrompt = ""
                        viewModel.clearCommandStackState()
                        showCommandSheet = true
                    }
                    NexoraPluginId.TEMPLATE_VAULT -> showTemplateVault = true
                    NexoraPluginId.COLOR_TOKEN_LAB -> showColorLab = true
                    NexoraPluginId.EXPORT_HUB -> showExportHub = true
                }
            },
            onDismiss = { showPluginHub = false }
        )
    }

    if (showFocusSheet) {
        FocusTimerSheet(
            timerState = focusTimer,
            projects = projectsList,
            onSelectPreset = { mins, label, pid -> viewModel.setFocusPreset(mins, label, pid) },
            onStart = { viewModel.startFocusTimer() },
            onPause = { viewModel.pauseFocusTimer() },
            onReset = { viewModel.resetFocusTimer() },
            onCompleteNow = { viewModel.completeFocusSessionNow() },
            onDismiss = { showFocusSheet = false }
        )
    }

    if (showTemplateVault) {
        TemplateVaultSheet(
            isBusy = isBusy,
            onLaunchTemplate = { viewModel.launchTemplate(it) },
            onDismiss = { showTemplateVault = false }
        )
    }

    if (showColorLab) {
        ColorTokenLabSheet(
            onSavePaletteAsset = { title, cat, content ->
                viewModel.createAsset(title, cat, content)
            },
            onCopyMessage = { viewModel.notifyMessage(it) },
            onDismiss = { showColorLab = false }
        )
    }

    if (showExportHub) {
        ExportHubSheet(
            workspaceMarkdown = viewModel.exportWorkspaceMarkdown(),
            projects = projectsList,
            decisions = decisionsList,
            onCopyMessage = { viewModel.notifyMessage(it) },
            onDismiss = { showExportHub = false }
        )
    }

    // --- Studio Playground Modal Sheets ---
    if (showProjectSystem) {
        ProjectSystemSheet(
            projects = projectsList,
            sessions = sessionsList,
            assets = assetsList,
            activeProjectId = activeProjectId,
            onSelectProject = { viewModel.selectActiveProject(it) },
            onCreateProject = {
                editingProject = null
                showProjectEditor = true
            },
            onEditProject = { proj ->
                editingProject = proj
                showProjectEditor = true
            },
            onDeleteProject = { viewModel.deleteProject(it) },
            onOpenTemplates = { showTemplateVault = true },
            onDismiss = { showProjectSystem = false }
        )
    }

    if (showModelPicker) {
        ModelSwitcherSheet(
            selectedModel = studioSettings.model,
            currentEffort = studioSettings.effort,
            onSelectModel = { viewModel.selectStudioModel(it) },
            onOpenAiKeys = { showAiKeysSheet = true },
            onDismiss = { showModelPicker = false }
        )
    }

    if (showAiKeysSheet) {
        val resolvedProviderKeys = remember(preferences) {
            com.example.domain.model.AiProvider.entries.associate { provider ->
                provider.name to preferences.apiKeyFor(provider)
            }
        }
        AiKeysSheet(
            providerKeys = resolvedProviderKeys,
            onSaveProviderKey = { provider, key -> viewModel.setProviderApiKey(provider, key) },
            onDismiss = { showAiKeysSheet = false }
        )
    }

    if (showRunSettings) {
        StudioRunSettingsSheet(
            settings = studioSettings,
            hasActiveProject = activeProject != null,
            hasMessages = studioMessages.isNotEmpty(),
            onUpdateSettings = { viewModel.updateStudioSettings(it) },
            onOpenModelPicker = {
                showRunSettings = false
                showModelPicker = true
            },
            onSavePromptToAssets = {
                viewModel.createAsset(
                    title = "System Prompt · ${studioSettings.model.shortName}",
                    category = AssetCategory.SPEC,
                    content = studioSettings.systemInstruction.ifBlank { "(Default persona)" },
                    projectId = activeProjectId
                )
            },
            onExportMarkdown = {
                shareTextContent(context, "NEXORA Studio Chat", viewModel.exportCurrentStudioMarkdown())
            },
            onClearChat = { viewModel.startNewStudioSession(keepProject = true) },
            onDismiss = { showRunSettings = false }
        )
    }

    if (showSessionHistory) {
        SessionHistorySheet(
            sessions = sessionsList,
            projects = projectsList,
            activeProjectId = activeProjectId,
            activeSessionId = activeSessionId,
            onLoadSession = { viewModel.loadStudioSession(it) },
            onDeleteSession = { viewModel.deleteStudioSession(it) },
            onNewSession = { viewModel.startNewStudioSession(keepProject = true) },
            onDismiss = { showSessionHistory = false }
        )
    }

    if (showAttachmentSheet) {
        StudioAttachmentSheet(
            attachments = studioAttachments,
            assets = assetsList,
            onAddAttachment = { viewModel.addStudioAttachment(it) },
            onRemoveAttachment = { viewModel.removeStudioAttachment(it) },
            onVoiceResult = { spoken -> viewModel.sendStudioPrompt(spoken) },
            onNotify = { viewModel.notifyMessage(it) },
            onDismiss = { showAttachmentSheet = false }
        )
    }

    if (showDailyTasksSheet) {
        DailyTop3Sheet(
            tasks = dailyTasksList,
            onToggleTask = { viewModel.toggleDailyTask(it) },
            onAddTask = {
                editingTask = null
                showTaskSheet = true
            },
            onEditTask = { task ->
                editingTask = task
                showTaskSheet = true
            },
            onFocusTask = { task ->
                viewModel.setFocusPreset(25, task.title, task.projectId)
                viewModel.startFocusTimer()
                showFocusSheet = true
            },
            onClearCompleted = { viewModel.clearCompletedTasks() },
            onDeleteTask = { viewModel.deleteDailyTask(it) },
            onDismiss = { showDailyTasksSheet = false }
        )
    }
}
