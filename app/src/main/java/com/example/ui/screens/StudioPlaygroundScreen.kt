package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PlaylistAdd
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.shareTextContent
import com.example.data.ai.StudioAiConfig
import com.example.domain.model.AccentKey
import com.example.domain.model.AssetCategory
import com.example.domain.model.EffortLevel
import com.example.domain.model.FocusTimerState
import com.example.domain.model.JsonOutputPreset
import com.example.domain.model.ProjectItem
import com.example.domain.model.StudioAttachment
import com.example.domain.model.StudioMessage
import com.example.domain.model.StudioModelOption
import com.example.domain.model.StudioRunSettings
import com.example.ui.components.LiquidGlassEffortBar
import com.example.ui.components.NexoraHeader
import com.example.ui.components.highlightSourceCode
import com.example.ui.theme.GoogleBlue
import com.example.ui.theme.GoogleGreen
import com.example.ui.theme.GoogleRed
import com.example.ui.theme.GoogleYellow
import com.example.ui.theme.NexoraThemeTokens
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun StudioPlaygroundScreen(
    isDarkMode: Boolean,
    isCalmMode: Boolean,
    accessBadgeText: String,
    activeProject: ProjectItem?,
    projectsCount: Int,
    sessionsCount: Int,
    dailyTasksDone: Int,
    dailyTasksTotal: Int,
    focusTimer: FocusTimerState,
    settings: StudioRunSettings,
    messages: List<StudioMessage>,
    attachments: List<StudioAttachment>,
    isStreaming: Boolean,
    onToggleLamp: () -> Unit,
    onToggleCalm: () -> Unit,
    onOpenProjectSystem: () -> Unit,
    onOpenModelPicker: () -> Unit,
    onOpenRunSettings: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenAttachments: () -> Unit,
    onOpenDailyTasks: () -> Unit,
    onOpenHandoffBridge: () -> Unit,
    onOpenDecisionLog: () -> Unit,
    onOpenPlugins: () -> Unit,
    onOpenFocusTimer: () -> Unit,
    onOpenAiKeys: () -> Unit = {},
    onOpenTemplates: () -> Unit = {},
    onOpenCraftStudio: () -> Unit = {},
    onOpenAgentForge: () -> Unit = {},
    onNewChat: () -> Unit,
    onSelectEffort: (EffortLevel) -> Unit,
    onUpdateSettings: ((StudioRunSettings) -> StudioRunSettings) -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onSendPrompt: (String, Boolean?, Boolean?) -> Unit,
    onStopGeneration: () -> Unit,
    onRegenerateLast: () -> Unit,
    onDeleteMessage: (String) -> Unit,
    onSaveMessageToAsset: (String, AssetCategory, String) -> Unit,
    onAddMessageToTop3: (String) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NexoraThemeTokens.colors
    val isDark = colors.isDark
    val context = LocalContext.current
    val listState = rememberLazyListState()

    var promptDraft by rememberSaveable { mutableStateOf("") }
    var controlsExpanded by remember { mutableStateOf(false) }
    var systemExpanded by remember { mutableStateOf(false) }
    var inputMode by remember { mutableStateOf(PlaygroundInputMode.PROMPT) }
    var selectedTemplateId by remember { mutableStateOf<String?>(null) }

    val voiceLauncher = rememberVoiceDictationLauncher(
        prompt = "Speak your Studio prompt",
        onResult = { spoken ->
            promptDraft = if (promptDraft.isBlank()) spoken else "${promptDraft.trim()} $spoken"
        },
        onUnavailable = onNotify
    )

    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val jsonActive = settings.jsonPreset != JsonOutputPreset.OFF
    val modelColor = when (settings.model.accent) {
        AccentKey.VIOLET -> GoogleBlue
        AccentKey.CORAL -> GoogleRed
        AccentKey.AMBER -> GoogleYellow
        AccentKey.MINT -> GoogleGreen
        else -> GoogleBlue
    }

    var showQuickHubMenu by remember { mutableStateOf(false) }

    val cycleEffortAction: () -> Unit = {
        val next = when (settings.effort) {
            EffortLevel.LOW -> EffortLevel.HIGH
            EffortLevel.HIGH -> EffortLevel.MAX
            EffortLevel.MAX -> EffortLevel.LOW
        }
        onSelectEffort(next)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(bottom = 66.dp), // Clean clearance flush above bottom liquid glass nav
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        // 1. Exact 1/1 reference top app bar ("Studio" instead of "Playground")
        StudioReferenceTopBar(
            isDarkMode = isDarkMode,
            isCalmMode = isCalmMode,
            sessionsCount = sessionsCount,
            controlsActive = controlsExpanded,
            onOpenQuickMenu = { showQuickHubMenu = !showQuickHubMenu },
            onNewChat = {
                promptDraft = ""
                onNewChat()
            },
            onOpenHistory = onOpenHistory,
            onOpenProjects = onOpenProjectSystem,
            onOpenAiKeys = onOpenAiKeys,
            onToggleLamp = onToggleLamp,
            onToggleCalm = onToggleCalm,
            onOpenSettings = { controlsExpanded = !controlsExpanded },
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        // Expandable quick workspace drawer triggered by [ ≡ ] or [ 4-grid ]
        AnimatedVisibility(
            visible = showQuickHubMenu,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MinimalDrawerChip(Icons.Outlined.Key, "API Keys", false, { showQuickHubMenu = false; onOpenAiKeys() })
                MinimalDrawerChip(Icons.Rounded.AutoAwesome, "Templates", false, { showQuickHubMenu = false; onOpenTemplates() })
                MinimalDrawerChip(Icons.Rounded.Layers, "Craft", false, { showQuickHubMenu = false; onOpenCraftStudio() })
                MinimalDrawerChip(Icons.Rounded.Bolt, "Forge", false, { showQuickHubMenu = false; onOpenAgentForge() })
                MinimalDrawerChip(Icons.Rounded.CheckCircle, "Top 3 $dailyTasksDone/$dailyTasksTotal", false, { showQuickHubMenu = false; onOpenDailyTasks() })
                MinimalDrawerChip(Icons.Outlined.Extension, "Plugins", false, { showQuickHubMenu = false; onOpenPlugins() })
                MinimalDrawerChip(
                    Icons.Rounded.Timer,
                    if (focusTimer.isActiveOrPaused) focusTimer.formattedTime() else "Focus",
                    focusTimer.isActiveOrPaused,
                    { showQuickHubMenu = false; onOpenFocusTimer() }
                )
            }
        }

        // 2. Collapsible Run & Effort Settings Drawer triggered by top-right sliders icon
        AnimatedVisibility(
            visible = controlsExpanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (isDark) Color(0xFF1A1A20) else Color(0xFFFFFFFF))
                    .border(
                        width = 1.dp,
                        color = if (isDark) Color(0xFF2B2B34) else Color(0xFFE0E0E8),
                        shape = RoundedCornerShape(20.dp)
                    )
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LiquidGlassEffortBar(
                    selectedEffort = settings.effort,
                    onSelectEffort = onSelectEffort,
                    compact = true,
                    showTagline = true
                )

                // System Persona accordion
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.bg)
                        .border(1.dp, if (isDark) Color(0xFF2B2B34) else Color(0xFFE0E0E8), RoundedCornerShape(14.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 42.dp)
                            .clickable { systemExpanded = !systemExpanded }
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "SYSTEM",
                            fontFamily = SpaceGroteskFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = com.example.ui.theme.StudioPeriwinkle
                        )
                        Text(
                            text = settings.systemInstruction.ifBlank { "Add persona & rules..." }.replace("\n", " "),
                            fontSize = 11.sp,
                            color = colors.mute,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            if (systemExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = "Toggle system instructions",
                            tint = colors.mute,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    AnimatedVisibility(visible = systemExpanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .padding(bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                StudioAiConfig.systemPresets.forEach { preset ->
                                    val selected = settings.systemInstruction.trim() == preset.instruction.trim()
                                    MinimalDrawerChip(
                                        icon = null,
                                        label = preset.label,
                                        active = selected,
                                        onClick = { onUpdateSettings { it.copy(systemInstruction = preset.instruction) } }
                                    )
                                }
                            }
                            BasicTextField(
                                value = settings.systemInstruction,
                                onValueChange = { txt -> onUpdateSettings { it.copy(systemInstruction = txt.take(6000)) } },
                                textStyle = TextStyle(color = colors.ink, fontSize = 12.sp, lineHeight = 17.sp),
                                cursorBrush = SolidColor(com.example.ui.theme.StudioPeriwinkle),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.card)
                                    .border(1.dp, if (isDark) Color(0xFF2B2B34) else Color(0xFFE0E0E8), RoundedCornerShape(10.dp))
                                    .padding(10.dp),
                                maxLines = 4
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MinimalDrawerChip(Icons.Outlined.Tune, "${"%.1f".format(settings.temperature)} · ${settings.maxOutputTokens / 1024}k", false, onOpenRunSettings)
                    MinimalDrawerChip(Icons.Rounded.EditNote, "Decisions", false, onOpenDecisionLog)
                    MinimalDrawerChip(Icons.Rounded.Layers, "Handoff", false, onOpenHandoffBridge)
                    MinimalDrawerChip(Icons.Outlined.History, "History ($sessionsCount)", false, onOpenHistory)
                    MinimalDrawerChip(Icons.Outlined.Key, "API Keys", false, onOpenAiKeys)
                }
            }
        }

        // 3. Scrollable center canvas (1/1 Reference Hero when empty, clean streaming thread when active)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            if (messages.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(top = 6.dp, bottom = 8.dp)
                ) {
                    StudioReferenceHeroContent(
                        settings = settings,
                        isCalmMode = isCalmMode,
                        onOpenModelPicker = onOpenModelPicker,
                        onCycleEffort = cycleEffortAction,
                        onPickStarter = { starter ->
                            promptDraft = ""
                            onSendPrompt(starter, null, null)
                        },
                        onLearnMore = onOpenTemplates,
                        onSelectTemplate = { title, tplPrompt ->
                            promptDraft = tplPrompt
                            onNotify("Loaded $title")
                        }
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    itemsIndexed(messages, key = { _, m -> m.id }) { index, msg ->
                        if (msg.role == "user") {
                            UserMessageBubble(
                                message = msg,
                                onCopy = {
                                    copyToClipboard(context, "Prompt", msg.text)
                                    onNotify("Copied prompt")
                                },
                                onDelete = { onDeleteMessage(msg.id) }
                            )
                        } else {
                            val isLast = index == messages.lastIndex
                            ModelResponseStreamItem(
                                message = msg,
                                isStreamingHere = isStreaming && isLast,
                                isCalmMode = isCalmMode,
                                showRegenerate = isLast && !isStreaming,
                                onCopy = {
                                    copyToClipboard(context, "NEXORA Lab", msg.text)
                                    onNotify("Copied response")
                                },
                                onShare = {
                                    shareTextContent(context, "NEXORA Lab Output", msg.text)
                                },
                                onSaveToAssets = {
                                    val title = msg.text.lineSequence()
                                        .firstOrNull { it.isNotBlank() }
                                        ?.replace("#", "")
                                        ?.trim()
                                        ?.take(60)
                                        .orEmpty()
                                        .ifBlank { "Lab Output" }
                                    onSaveMessageToAsset(title, AssetCategory.SPEC, msg.text)
                                },
                                onAddToTop3 = {
                                    val firstLine = msg.text.lineSequence()
                                        .map { it.replace(Regex("^[#*\\-\\d.]+\\s*"), "").trim() }
                                        .firstOrNull { it.length >= 4 }
                                        ?.take(100)
                                        ?: msg.text.take(100)
                                    onAddMessageToTop3(firstLine)
                                },
                                onRegenerate = onRegenerateLast,
                                onDelete = { onDeleteMessage(msg.id) }
                            )
                        }
                    }
                }
            }
        }

        // 5. 1/1 Reference bottom prompt composer (always visible above docked liquid glass nav)
        StudioReferenceBottomComposer(
            draft = promptDraft,
            attachments = attachments,
            searchEnabled = settings.enableGoogleSearch && !jsonActive,
            isStreaming = isStreaming,
            onDraftChange = { promptDraft = it },
            onRemoveAttachment = onRemoveAttachment,
            onOpenAttachments = onOpenAttachments,
            onToggleSearch = {
                onUpdateSettings {
                    it.copy(
                        enableGoogleSearch = !it.enableGoogleSearch,
                        jsonPreset = if (!it.enableGoogleSearch) JsonOutputPreset.OFF else it.jsonPreset
                    )
                }
            },
            onOpenQuickHub = { showQuickHubMenu = !showQuickHubMenu },
            onVoicePrompt = voiceLauncher,
            onRunOrStop = {
                if (isStreaming) {
                    onStopGeneration()
                } else if (promptDraft.isNotBlank() || attachments.isNotEmpty()) {
                    val outgoing = promptDraft
                    promptDraft = ""
                    onSendPrompt(outgoing, null, null)
                }
            },
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
        )
    }
}

/**
 * Extra-minimal, flagship hero empty state with a rich 60fps procedural AI Core Orb
 * and compact hairline prompt chips — zero cluttered card grids.
 */
@Composable
private fun MinimalHeroEmptyState(
    activeModel: StudioModelOption,
    activeEffort: EffortLevel,
    activeProjectTitle: String?,
    isCalmMode: Boolean,
    onStarterClick: (com.example.data.ai.StudioStarterPrompt) -> Unit
) {
    val colors = NexoraThemeTokens.colors
    var luckyOffset by remember { mutableIntStateOf(0) }
    val starters = StudioAiConfig.starterPrompts

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        StudioHeroOrb(isCalmMode = isCalmMode)

        Spacer(Modifier.height(14.dp))

        Text(
            text = "NEXORA Lab",
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 28.sp,
            letterSpacing = (-0.5).sp,
            color = colors.ink,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "${activeModel.displayName}  ·  ${activeEffort.label}  ·  ${activeProjectTitle ?: "Sandbox"}",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = colors.mute,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(22.dp))

        // Ultra-minimal single horizontal suggestion ribbon + "I'm feeling lucky" shuffle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Shuffle/Lucky pill
            Row(
                modifier = Modifier
                    .defaultMinSize(minHeight = 40.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(colors.card.copy(alpha = if (colors.isDark) 0.72f else 0.92f))
                    .border(
                        width = 1.dp,
                        brush = Brush.horizontalGradient(listOf(GoogleBlue, GoogleRed, GoogleYellow, GoogleGreen)),
                        shape = RoundedCornerShape(99.dp)
                    )
                    .clickable {
                        luckyOffset = (luckyOffset + 1) % starters.size.coerceAtLeast(1)
                        starters.getOrNull(luckyOffset)?.let(onStarterClick)
                    }
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.Casino, contentDescription = "I'm feeling lucky", tint = GoogleBlue, modifier = Modifier.size(15.dp))
                Text(
                    text = "Lucky",
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = colors.ink
                )
            }

            starters.forEach { starter ->
                Row(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 40.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(colors.card.copy(alpha = if (colors.isDark) 0.62f else 0.85f))
                        .border(1.dp, colors.ink.copy(alpha = if (colors.isDark) 0.14f else 0.09f), RoundedCornerShape(99.dp))
                        .clickable { onStarterClick(starter) }
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (starter.suggestedSearch) {
                        Box(Modifier.size(6.dp).clip(CircleShape).background(GoogleBlue))
                    } else if (starter.suggestedCode) {
                        Box(Modifier.size(6.dp).clip(CircleShape).background(GoogleGreen))
                    } else {
                        Box(Modifier.size(6.dp).clip(CircleShape).background(GoogleYellow))
                    }
                    Text(
                        text = starter.title,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        color = colors.ink,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Maxed-out 60fps procedural AI Core Orb with counter-rotating Google 4-color orbital rings,
 * precision concentric radar ticks, orbiting photon particles, iridescent sweeping core shell,
 * and specular glass highlights.
 */
@Composable
private fun StudioHeroOrb(isCalmMode: Boolean) {
    val colors = NexoraThemeTokens.colors
    val isDark = colors.isDark
    val infinite = rememberInfiniteTransition(label = "hero_orb")
    val spin by if (!isCalmMode) {
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(11000, easing = LinearEasing)),
            label = "orb_spin"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }
    val fastSpin by if (!isCalmMode) {
        infinite.animateFloat(
            initialValue = 360f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(tween(6500, easing = LinearEasing)),
            label = "orb_fast_spin"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }
    val pulse by if (!isCalmMode) {
        infinite.animateFloat(
            initialValue = 0.90f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(
                animation = tween(2800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "orb_pulse"
        )
    } else {
        remember { mutableFloatStateOf(1f) }
    }

    Box(
        modifier = Modifier.size(168.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val center = Offset(cx, cy)
            val maxR = size.minDimension / 2f

            // 1. Soft breathing 4-color outer halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        GoogleBlue.copy(alpha = if (isDark) 0.28f else 0.20f),
                        GoogleRed.copy(alpha = if (isDark) 0.14f else 0.10f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxR * pulse
                ),
                radius = maxR * pulse,
                center = center
            )

            // 2. Subtle precision radar ring + rotating ticks
            val tickR = maxR * 0.88f
            drawCircle(
                color = colors.ink.copy(alpha = if (isDark) 0.10f else 0.07f),
                radius = tickR,
                center = center,
                style = Stroke(width = 0.8.dp.toPx())
            )
            val tickCount = 36
            for (i in 0 until tickCount) {
                val deg = (i * (360f / tickCount) + spin * 0.3f) * (PI / 180.0)
                val isMajor = i % 9 == 0
                val inner = tickR - (if (isMajor) 5.dp.toPx() else 2.5.dp.toPx())
                drawLine(
                    color = if (isMajor) {
                        when ((i / 9) % 4) {
                            0 -> GoogleBlue.copy(alpha = 0.8f)
                            1 -> GoogleRed.copy(alpha = 0.8f)
                            2 -> GoogleYellow.copy(alpha = 0.8f)
                            else -> GoogleGreen.copy(alpha = 0.8f)
                        }
                    } else colors.ink.copy(alpha = if (isDark) 0.14f else 0.10f),
                    start = Offset(cx + (cos(deg) * inner).toFloat(), cy + (sin(deg) * inner).toFloat()),
                    end = Offset(cx + (cos(deg) * tickR).toFloat(), cy + (sin(deg) * tickR).toFloat()),
                    strokeWidth = if (isMajor) 1.8.dp.toPx() else 0.8.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // 3. Three tilted counter-rotating orbital rings with photon beads
            val orbitConfigs = listOf(
                Triple(0f, GoogleBlue, 0.72f),
                Triple(60f, GoogleRed, 0.66f),
                Triple(120f, GoogleGreen, 0.70f)
            )
            orbitConfigs.forEachIndexed { idx, (tilt, hue, scaleR) ->
                val ringW = maxR * 1.44f * scaleR
                val ringH = maxR * 0.56f * scaleR
                val rotDeg = tilt + (if (idx % 2 == 0) spin else fastSpin) * 0.45f
                rotate(degrees = rotDeg, pivot = center) {
                    drawOval(
                        brush = Brush.sweepGradient(
                            colors = listOf(hue.copy(alpha = 0.1f), hue.copy(alpha = 0.75f), Color.Transparent, hue.copy(alpha = 0.1f)),
                            center = center
                        ),
                        topLeft = Offset(cx - ringW / 2f, cy - ringH / 2f),
                        size = Size(ringW, ringH),
                        style = Stroke(width = 1.4.dp.toPx())
                    )
                    // Moving glowing photon bead on the orbit
                    val theta = ((spin * (1.2f + idx * 0.35f) + idx * 120f) * PI / 180.0)
                    val bx = cx + (cos(theta) * (ringW / 2f)).toFloat()
                    val by = cy + (sin(theta) * (ringH / 2f)).toFloat()
                    drawCircle(
                        color = hue.copy(alpha = 0.35f),
                        radius = 6.dp.toPx(),
                        center = Offset(bx, by)
                    )
                    drawCircle(
                        color = if (idx == 1) GoogleYellow else hue,
                        radius = 2.6.dp.toPx(),
                        center = Offset(bx, by)
                    )
                }
            }

            // 4. Central iridescent obsidian/pearl core sphere
            val coreR = maxR * 0.36f * (0.97f + (pulse - 1f) * 0.4f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (isDark) {
                        listOf(Color(0xFF282D3B), Color(0xFF101218), Color(0xFF07080B))
                    } else {
                        listOf(Color(0xFFFFFFFF), Color(0xFFECEFF4), Color(0xFFD8DEE8))
                    },
                    center = Offset(cx - coreR * 0.25f, cy - coreR * 0.25f),
                    radius = coreR * 1.3f
                ),
                radius = coreR,
                center = center
            )

            // Rotating sweeping 4-color rim around core
            rotate(degrees = spin, pivot = center) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(GoogleBlue, GoogleRed, GoogleYellow, GoogleGreen, GoogleBlue),
                        center = center
                    ),
                    radius = coreR,
                    center = center,
                    style = Stroke(width = 2.2.dp.toPx())
                )
            }

            // Top specular glass highlight droplet
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = if (isDark) 0.35f else 0.90f), Color.Transparent),
                    center = Offset(cx - coreR * 0.3f, cy - coreR * 0.35f),
                    radius = coreR * 0.55f
                ),
                radius = coreR * 0.55f,
                center = Offset(cx - coreR * 0.3f, cy - coreR * 0.35f)
            )
        }

        // Crisp center AI spark icon
        Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = colors.ink,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun UserMessageBubble(
    message: StudioMessage,
    onCopy: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = NexoraThemeTokens.colors
    val isDark = colors.isDark
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.End
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 310.dp)
                .clip(RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp))
                .background(if (isDark) Color(0xFF1F2430) else colors.ink)
                .border(
                    width = 1.dp,
                    color = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Transparent,
                    shape = RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp)
                )
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (message.attachmentPreviewUris.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    message.attachmentPreviewUris.forEach { uriStr ->
                        AsyncImage(
                            model = Uri.parse(uriStr),
                            contentDescription = "Attached image",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    }
                }
            }
            if (message.attachmentLabels.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    message.attachmentLabels.forEach { lbl ->
                        CompactTag(text = lbl, bg = Color.White.copy(alpha = 0.16f), fg = Color.White)
                    }
                }
            }
            SelectionContainer {
                Text(
                    text = message.text,
                    color = if (isDark) colors.ink else Color.White,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Normal
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
            IconButton(onClick = onCopy, modifier = Modifier.size(36.dp).minimumInteractiveComponentSize()) {
                Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy prompt", tint = colors.mute, modifier = Modifier.size(14.dp))
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp).minimumInteractiveComponentSize()) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete message", tint = colors.mute, modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
private fun ModelResponseStreamItem(
    message: StudioMessage,
    isStreamingHere: Boolean,
    isCalmMode: Boolean,
    showRegenerate: Boolean,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onSaveToAssets: () -> Unit,
    onAddToTop3: () -> Unit,
    onRegenerate: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = NexoraThemeTokens.colors
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val model = StudioModelOption.fromId(message.modelId)
    val accent = when {
        message.isError -> GoogleRed
        model.accent == AccentKey.MINT -> GoogleGreen
        model.accent == AccentKey.AMBER -> GoogleYellow
        model.accent == AccentKey.CORAL -> GoogleRed
        else -> GoogleBlue
    }
    var thoughtsExpanded by remember { mutableStateOf(false) }

    val infinite = rememberInfiniteTransition(label = "stream_bar")
    val barShift by if (isStreamingHere && !isCalmMode) {
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing)),
            label = "stream_shift"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                // Sleek vertical hairline accent rail — editorial, minimal, high-contrast
                drawLine(
                    brush = Brush.verticalGradient(
                        if (isStreamingHere) listOf(GoogleBlue, GoogleRed, GoogleYellow, GoogleGreen)
                        else listOf(accent.copy(alpha = 0.85f), accent.copy(alpha = 0.18f))
                    ),
                    start = Offset(1.dp.toPx(), 4.dp.toPx()),
                    end = Offset(1.dp.toPx(), size.height - 6.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            .padding(start = 12.dp, end = 2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(accent))
            Text(
                text = if (message.isError) "Error" else model.displayName,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = message.effortKey,
                fontFamily = SpaceGroteskFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = colors.mute,
                letterSpacing = 0.6.sp
            )
            if (message.wasFallback) {
                CompactTag(text = "FALLBACK", bg = GoogleYellow.copy(alpha = 0.2f), fg = colors.ink)
            }
        }

        // Animated 4-color streaming bar
        if (isStreamingHere) {
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .clip(CircleShape)
                    .drawBehind {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(GoogleBlue, GoogleRed, GoogleYellow, GoogleGreen, GoogleBlue),
                                startX = -size.width * barShift,
                                endX = size.width * (2f - barShift)
                            )
                        )
                    }
            )
        }

        if (message.thoughtSummary.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.card.copy(alpha = if (colors.isDark) 0.55f else 0.78f))
                    .border(1.dp, colors.ink.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 36.dp)
                        .clickable { thoughtsExpanded = !thoughtsExpanded }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Outlined.Psychology, contentDescription = null, tint = GoogleBlue, modifier = Modifier.size(15.dp))
                    Text(
                        text = if (thoughtsExpanded) "Hide thoughts" else "Reasoning trace",
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        color = GoogleBlue,
                        modifier = Modifier.weight(1f)
                    )
                    if (message.thoughtTokens > 0) {
                        Text("${message.thoughtTokens} tok", fontSize = 10.sp, color = colors.mute)
                    }
                    Icon(
                        if (thoughtsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = colors.mute,
                        modifier = Modifier.size(15.dp)
                    )
                }
                AnimatedVisibility(visible = thoughtsExpanded) {
                    Text(
                        text = message.thoughtSummary,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = colors.mute,
                        modifier = Modifier.padding(start = 10.dp, end = 10.dp, bottom = 10.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        if (message.text.isEmpty() && isStreamingHere) {
            Text(
                text = "Synthesizing with ${model.shortName}...",
                fontSize = 13.sp,
                color = colors.mute
            )
        } else {
            FormattedMessageBody(
                rawText = message.text,
                onCopyCode = { code -> copyToClipboard(context, "Code", code) }
            )
        }

        if (message.groundingSources.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                message.groundingSources.forEach { src ->
                    Row(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 32.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(GoogleBlue.copy(alpha = if (colors.isDark) 0.16f else 0.10f))
                            .border(1.dp, GoogleBlue.copy(alpha = 0.25f), RoundedCornerShape(99.dp))
                            .clickable { runCatching { uriHandler.openUri(src.url) } }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = src.domain.ifBlank { src.title }.take(24),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.ink,
                            maxLines = 1
                        )
                        Icon(Icons.Outlined.OpenInNew, contentDescription = "Open source", tint = GoogleBlue, modifier = Modifier.size(11.dp))
                    }
                }
            }
        }

        if (message.latencyMs > 0L || message.totalTokens > 0) {
            Spacer(Modifier.height(6.dp))
            val parts = buildList {
                if (message.latencyMs > 0L) add("${"%.1f".format(message.latencyMs / 1000.0)}s")
                if (message.promptTokens > 0 || message.outputTokens > 0) {
                    add("${message.promptTokens}→${message.outputTokens} tok")
                }
                if (message.modelVersion.isNotBlank() && message.modelVersion != message.modelId) {
                    add(message.modelVersion.take(22))
                }
            }
            Text(
                text = parts.joinToString(" · "),
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = colors.mute
            )
        }

        if (!isStreamingHere && message.text.isNotBlank()) {
            Spacer(Modifier.height(2.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onCopy, modifier = Modifier.size(40.dp).minimumInteractiveComponentSize()) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy", tint = colors.mute, modifier = Modifier.size(16.dp))
                }
                IconButton(onClick = onShare, modifier = Modifier.size(40.dp).minimumInteractiveComponentSize()) {
                    Icon(Icons.Outlined.Share, contentDescription = "Share", tint = colors.mute, modifier = Modifier.size(16.dp))
                }
                if (!message.isError) {
                    IconButton(onClick = onSaveToAssets, modifier = Modifier.size(40.dp).minimumInteractiveComponentSize()) {
                        Icon(Icons.Outlined.BookmarkAdd, contentDescription = "Save to Assets", tint = GoogleBlue, modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = onAddToTop3, modifier = Modifier.size(40.dp).minimumInteractiveComponentSize()) {
                        Icon(Icons.Outlined.PlaylistAdd, contentDescription = "Add to Daily Top 3", tint = GoogleGreen, modifier = Modifier.size(16.dp))
                    }
                }
                if (showRegenerate) {
                    IconButton(onClick = onRegenerate, modifier = Modifier.size(40.dp).minimumInteractiveComponentSize()) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Regenerate", tint = GoogleYellow, modifier = Modifier.size(16.dp))
                    }
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(40.dp).minimumInteractiveComponentSize()) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = GoogleRed, modifier = Modifier.size(16.dp))
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        HorizontalDivider(color = colors.ink.copy(alpha = 0.06f))
    }
}

private sealed class TextBlock {
    data class Prose(val text: String) : TextBlock()
    data class Code(val lang: String, val code: String) : TextBlock()
}

private fun parseMessageBlocks(raw: String): List<TextBlock> {
    val result = mutableListOf<TextBlock>()
    val regex = Regex("```([a-zA-Z0-9_+#.-]*)\\s*\\n([\\s\\S]*?)```")
    var lastEnd = 0
    for (match in regex.findAll(raw)) {
        if (match.range.first > lastEnd) {
            val prose = raw.substring(lastEnd, match.range.first).trim()
            if (prose.isNotEmpty()) result.add(TextBlock.Prose(prose))
        }
        result.add(TextBlock.Code(match.groupValues[1], match.groupValues[2].trimEnd()))
        lastEnd = match.range.last + 1
    }
    if (lastEnd < raw.length) {
        val tail = raw.substring(lastEnd).trim()
        if (tail.isNotEmpty()) result.add(TextBlock.Prose(tail))
    }
    return if (result.isEmpty()) listOf(TextBlock.Prose(raw)) else result
}

@Composable
private fun FormattedMessageBody(
    rawText: String,
    onCopyCode: (String) -> Unit
) {
    val colors = NexoraThemeTokens.colors
    val blocks = remember(rawText) { parseMessageBlocks(rawText) }

    SelectionContainer {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            blocks.forEach { block ->
                when (block) {
                    is TextBlock.Prose -> Text(
                        text = block.text,
                        color = colors.ink,
                        fontSize = 14.sp,
                        lineHeight = 21.sp
                    )
                    is TextBlock.Code -> {
                        val highlighted = remember(block.code, block.lang) {
                            highlightSourceCode(block.code, "file.${block.lang.ifBlank { "kt" }}", isDark = true)
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF0E1117))
                                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = block.lang.uppercase().ifBlank { "CODE" },
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GoogleGreen,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "Copy",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = GoogleBlue,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable { onCopyCode(block.code) }
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = highlighted,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MinimalDrawerChip(
    icon: ImageVector?,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val colors = NexoraThemeTokens.colors
    Row(
        modifier = Modifier
            .defaultMinSize(minHeight = 36.dp)
            .clip(RoundedCornerShape(99.dp))
            .background(if (active) GoogleBlue.copy(alpha = if (colors.isDark) 0.24f else 0.14f) else colors.bg)
            .border(
                1.dp,
                if (active) GoogleBlue.copy(alpha = 0.5f) else colors.ink.copy(alpha = 0.1f),
                RoundedCornerShape(99.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = if (active) GoogleBlue else colors.ink, modifier = Modifier.size(14.dp))
        }
        Text(
            text = label,
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            fontSize = 11.sp,
            color = if (active) GoogleBlue else colors.ink,
            maxLines = 1
        )
    }
}

@Composable
private fun ToolChip(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color = GoogleBlue,
    onClick: () -> Unit
) {
    val colors = NexoraThemeTokens.colors
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(30.dp)
            .clip(RoundedCornerShape(99.dp))
            .background(if (active) activeColor.copy(alpha = if (colors.isDark) 0.22f else 0.12f) else Color.Transparent)
            .border(
                1.dp,
                if (active) activeColor.copy(alpha = 0.45f) else colors.ink.copy(alpha = 0.10f),
                RoundedCornerShape(99.dp)
            )
            .clickable(role = Role.Switch, onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) activeColor else colors.mute,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = label,
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            fontSize = 11.sp,
            color = if (active) activeColor else colors.mute,
            maxLines = 1
        )
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}
