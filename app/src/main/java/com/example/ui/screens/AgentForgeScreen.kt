package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.HistoryEdu
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.AgentContribution
import com.example.domain.model.AgentRole
import com.example.domain.model.AgentStatus
import com.example.domain.model.ForgeMode
import com.example.domain.model.ForgeSessionState
import com.example.domain.model.ProjectItem
import com.example.ui.components.NeoButton
import com.example.ui.components.NeoCard
import com.example.ui.components.NexoraHeader
import com.example.ui.theme.NexoraThemeTokens
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.launch

@Composable
fun AgentForgeScreen(
    isDarkMode: Boolean,
    isCalmMode: Boolean,
    accessBadgeText: String,
    activeProject: ProjectItem?,
    forgeState: ForgeSessionState,
    onToggleLamp: () -> Unit,
    onToggleCalm: () -> Unit,
    onStartForge: (prompt: String, mode: ForgeMode) -> Unit,
    onCancelForge: () -> Unit,
    onResetForge: () -> Unit,
    onSaveAsAsset: (title: String) -> Unit,
    onSaveAsDecision: (title: String) -> Unit,
    onExportToPlayground: () -> Unit,
    onOpenAiKeys: () -> Unit,
    onOpenProjectSystem: () -> Unit,
    onRunSingleModel: suspend (com.example.domain.model.StudioModelOption, String, String?) -> Result<Pair<String, Long>> = { _, _, _ -> Result.failure(IllegalStateException("Not wired")) },
    onNotify: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = NexoraThemeTokens.colors
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var inputPrompt by remember { mutableStateOf(forgeState.prompt.ifBlank { "" }) }
    var selectedMode by remember { mutableStateOf(forgeState.mode) }
    var expandedRoles by remember { mutableStateOf(setOf<AgentRole>()) }
    var copiedFeedback by remember { mutableStateOf(false) }

    var subTab by remember { mutableStateOf("Council") }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "header") {
            NexoraHeader(
                isDarkMode = isDarkMode,
                isCalmMode = isCalmMode,
                accessBadgeText = accessBadgeText,
                onToggleLamp = onToggleLamp,
                onToggleCalm = onToggleCalm
            )
        }

        item(key = "forge_subtabs") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.card)
                    .border(1.dp, colors.ink.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("Council", "Compare", "Agents", "Tasks").forEach { tabName ->
                    val sel = subTab == tabName
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) colors.ink else Color.Transparent)
                            .clickable { subTab = tabName },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            tabName,
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.5.sp,
                            color = if (sel) colors.card else colors.mute
                        )
                    }
                }
            }
        }

        if (subTab == "Compare") {
            item(key = "forge_compare_panel") {
                ModelComparePanel(onRunSingleModel = onRunSingleModel, onNotify = onNotify)
            }
        } else if (subTab == "Agents") {
            item(key = "forge_agents_panel") {
                CustomAgentBuilderPanel(onRunSingleModel = onRunSingleModel, onNotify = onNotify)
            }
        } else if (subTab == "Tasks") {
            item(key = "forge_tasks_panel") {
                ForgeTaskCenterPanel(onNotify = onNotify)
            }
        } else {

        item(key = "forge_title_banner") {
            NeoCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("agent_forge_hero_card"),
                backgroundColor = colors.card,
                borderColor = if (colors.isDark) com.example.ui.theme.RefHairlineDark else com.example.ui.theme.RefHairlineLight,
                borderWidth = 1.dp,
                shadowOffset = 2.dp,
                cornerRadius = 20.dp,
                contentPadding = 16.dp
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.violet.copy(alpha = if (colors.isDark) 0.22f else 0.12f))
                                .border(1.dp, colors.violet.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Hub,
                                contentDescription = null,
                                tint = colors.violet,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "AgentForge",
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp,
                                    color = colors.ink
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(colors.coral.copy(alpha = if (colors.isDark) 0.22f else 0.12f))
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "MULTI-AI",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.5.sp,
                                        color = colors.coral
                                    )
                                }
                            }
                            Text(
                                text = "Autonomous Council · 12 Free AI APIs",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mute
                            )
                        }

                        // API Keys button
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.bg)
                                .border(
                                    1.dp,
                                    if (colors.isDark) com.example.ui.theme.RefHairlineDark else com.example.ui.theme.RefHairlineLight,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable(role = Role.Button, onClick = onOpenAiKeys)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Outlined.VpnKey, contentDescription = "AI Keys", tint = colors.ink, modifier = Modifier.size(16.dp))
                                Text("Keys", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = colors.ink)
                            }
                        }
                    }

                    // Project linkage bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.bg)
                            .border(1.dp, if (colors.isDark) com.example.ui.theme.RefHairlineDark else com.example.ui.theme.RefHairlineLight, RoundedCornerShape(12.dp))
                            .clickable(role = Role.Button, onClick = onOpenProjectSystem)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Outlined.Folder, contentDescription = null, tint = colors.violet, modifier = Modifier.size(16.dp))
                        Text(
                            text = if (activeProject != null) "Linked Project: ${activeProject.title}" else "Link a Project to auto-inject specs (Tap to select)",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.ink,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text("Change", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.violet)
                    }
                }
            }
        }

        // Forge Mode selector
        item(key = "forge_modes") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "1. CHOOSE COUNCIL FORGE MISSION",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp
                    ),
                    color = colors.mute
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ForgeMode.entries.forEach { mode ->
                        val isSelected = mode == selectedMode
                        val accent = colors.accentFor(mode.accent)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(if (isSelected) colors.ink else colors.card)
                                .border(
                                    1.dp,
                                    if (isSelected) colors.ink else if (colors.isDark) com.example.ui.theme.RefHairlineDark else com.example.ui.theme.RefHairlineLight,
                                    RoundedCornerShape(99.dp)
                                )
                                .clickable { selectedMode = mode }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = mode.title,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 13.sp
                                ),
                                color = if (isSelected) colors.card else colors.ink
                            )
                        }
                    }
                }
            }
        }

        // Input Terminal
        item(key = "forge_input_terminal") {
            NeoCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("forge_input_card"),
                backgroundColor = colors.card,
                borderColor = if (colors.isDark) com.example.ui.theme.RefHairlineDark else com.example.ui.theme.RefHairlineLight,
                borderWidth = 1.dp,
                shadowOffset = 2.dp,
                cornerRadius = 20.dp,
                contentPadding = 16.dp
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = selectedMode.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mute
                    )

                    OutlinedTextField(
                        value = inputPrompt,
                        onValueChange = { inputPrompt = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("forge_prompt_input"),
                        placeholder = {
                            Text(
                                text = "e.g. Real-time audio synthesizer app with DSP effects, low-latency AudioTrack and Jetpack Compose canvas visualizer...",
                                color = colors.mute.copy(alpha = 0.7f),
                                fontSize = 14.sp
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.ink,
                            unfocusedBorderColor = colors.ink.copy(alpha = 0.4f),
                            focusedContainerColor = colors.bg,
                            unfocusedContainerColor = colors.bg
                        ),
                        shape = RoundedCornerShape(14.dp),
                        minLines = 3,
                        maxLines = 6
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (inputPrompt.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.bg)
                                    .border(
                                        1.dp,
                                        if (colors.isDark) com.example.ui.theme.RefHairlineDark else com.example.ui.theme.RefHairlineLight,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { inputPrompt = "" },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.Close, contentDescription = "Clear", tint = colors.mute, modifier = Modifier.size(20.dp))
                            }
                        }

                        if (forgeState.isRunning) {
                            NeoButton(
                                text = "Cancel Council",
                                onClick = onCancelForge,
                                modifier = Modifier.weight(1f),
                                containerColor = colors.coral,
                                contentColor = Color.White,
                                leadingIcon = {
                                    Icon(Icons.Outlined.Stop, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            )
                        } else {
                            NeoButton(
                                text = "Forge Solution Together",
                                onClick = { onStartForge(inputPrompt, selectedMode) },
                                modifier = Modifier.weight(1f),
                                containerColor = colors.ink,
                                contentColor = colors.card,
                                leadingIcon = {
                                    Icon(Icons.Rounded.Bolt, contentDescription = null, tint = colors.card, modifier = Modifier.size(18.dp))
                                }
                            )
                        }

                        if (forgeState.masterSolution.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.bg)
                                    .border(
                                        1.dp,
                                        if (colors.isDark) com.example.ui.theme.RefHairlineDark else com.example.ui.theme.RefHairlineLight,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable(onClick = onResetForge),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.Refresh, contentDescription = "Reset", tint = colors.ink, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }

        // Active Status & Alignment Meter
        if (forgeState.isRunning || forgeState.consensusScore > 0) {
            item(key = "consensus_meter") {
                val score = forgeState.consensusScore
                NeoCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = if (score >= 90) colors.mint.copy(alpha = 0.14f) else colors.card,
                    borderColor = if (score >= 90) colors.mint.copy(alpha = 0.5f) else if (colors.isDark) com.example.ui.theme.RefHairlineDark else com.example.ui.theme.RefHairlineLight,
                    borderWidth = 1.dp,
                    shadowOffset = 1.dp,
                    cornerRadius = 18.dp,
                    contentPadding = 12.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(if (score >= 90) colors.mint else colors.amber),
                            contentAlignment = Alignment.Center
                        ) {
                            if (forgeState.isRunning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = colors.onAccent,
                                    strokeWidth = 2.5.dp
                                )
                            } else {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(22.dp))
                            }
                        }

                        Column(Modifier.weight(1f)) {
                            Text(
                                text = if (forgeState.isRunning) {
                                    val role = forgeState.activeRole?.displayName ?: "Council"
                                    "Council in Session: $role is synthesizing..."
                                } else {
                                    "Council Consensus Complete · $score% Agreement"
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = colors.ink
                            )
                            Text(
                                text = "Harmonized by Gemini 4 Hydrogen, Groq LPU & OpenRouter DeepSeek R1",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mute,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }

        // 4 Specialist Agents Round Table Header + Orchestration Pipeline Bar
        val roles = listOf(AgentRole.ARCHITECT, AgentRole.CHALLENGER, AgentRole.REASONER, AgentRole.SYNTHESIS)
        item(key = "agents_roundtable_header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "2. MULTI-AGENT ORCHESTRATION PIPELINE",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp
                    ),
                    color = colors.mute
                )
                ForgePipelineBar(
                    roles = roles,
                    forgeState = forgeState,
                    isCalmMode = isCalmMode
                )
            }
        }

        items(roles, key = { it.name }) { role ->
            val contribution = forgeState.contributions[role]
            val isCurrentActive = forgeState.activeRole == role
            val isExpanded = role in expandedRoles || isCurrentActive
            val accent = colors.accentFor(role.accent)
            val cardHairline = if (colors.isDark) com.example.ui.theme.RefHairlineDark else com.example.ui.theme.RefHairlineLight

            NeoCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("agent_card_${role.name.lowercase()}"),
                backgroundColor = if (isCurrentActive) accent.copy(alpha = if (colors.isDark) 0.14f else 0.08f) else colors.card,
                borderColor = if (isCurrentActive) accent.copy(alpha = 0.72f) else cardHairline,
                borderWidth = 1.dp,
                shadowOffset = 0.dp,
                cornerRadius = 18.dp,
                contentPadding = 14.dp,
                onClick = {
                    expandedRoles = if (role in expandedRoles) expandedRoles - role else expandedRoles + role
                }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(accent.copy(alpha = if (colors.isDark) 0.24f else 0.14f))
                                .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = role.avatarBadge,
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = accent
                            )
                        }

                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = role.displayName,
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = colors.ink
                                )
                                Text(
                                    text = "· ${role.defaultModel.shortName}",
                                    fontSize = 12.sp,
                                    color = colors.mute
                                )
                            }
                            Text(
                                text = role.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mute,
                                fontSize = 11.sp
                            )
                        }

                        // Status badge
                        val status = contribution?.status ?: AgentStatus.IDLE
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .background(
                                    when (status) {
                                        AgentStatus.IDLE -> colors.bg
                                        AgentStatus.THINKING, AgentStatus.STREAMING -> colors.amber.copy(alpha = 0.18f)
                                        AgentStatus.DONE -> colors.mint.copy(alpha = 0.18f)
                                        AgentStatus.ERROR -> colors.coral.copy(alpha = 0.18f)
                                    }
                                )
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = status.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = when (status) {
                                    AgentStatus.IDLE -> colors.mute
                                    AgentStatus.THINKING, AgentStatus.STREAMING -> colors.amber
                                    AgentStatus.DONE -> colors.mint
                                    AgentStatus.ERROR -> colors.coral
                                }
                            )
                        }

                        Icon(
                            imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (isExpanded) "Collapse" else "Expand",
                            tint = colors.ink,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Content preview / details
                    val content = contribution?.content.orEmpty()
                    if (isExpanded && content.isNotBlank()) {
                        HorizontalDivider(color = colors.ink.copy(alpha = 0.15f))
                        SelectionContainer {
                            Text(
                                text = content,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = if (role == AgentRole.ARCHITECT || role == AgentRole.SYNTHESIS) FontFamily.Default else FontFamily.Monospace,
                                    lineHeight = 18.sp
                                ),
                                color = colors.ink
                            )
                        }
                    } else if (!isExpanded && content.isNotBlank()) {
                        Text(
                            text = content.take(140) + "...",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mute,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Master Solution Section
        if (forgeState.masterSolution.isNotBlank()) {
            item(key = "master_solution_header") {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "3. DEFINITIVE MASTER SOLUTION",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.1.sp
                            ),
                            color = colors.mute
                        )
                        Text(
                            text = "Synthesized and validated across all specialists",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.ink
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(colors.mint.copy(alpha = if (colors.isDark) 0.22f else 0.14f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("PRODUCTION READY", fontWeight = FontWeight.Bold, fontSize = 10.sp, color = colors.mint)
                    }
                }
            }

            item(key = "master_solution_body") {
                NeoCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("forge_master_solution_card"),
                    backgroundColor = colors.card,
                    borderColor = if (colors.isDark) com.example.ui.theme.RefHairlineDark else com.example.ui.theme.RefHairlineLight,
                    borderWidth = 1.dp,
                    shadowOffset = 2.dp,
                    cornerRadius = 20.dp,
                    contentPadding = 16.dp
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        SelectionContainer {
                            Text(
                                text = forgeState.masterSolution,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    lineHeight = 22.sp,
                                    fontSize = 14.sp
                                ),
                                color = colors.ink
                            )
                        }

                        HorizontalDivider(color = colors.ink.copy(alpha = 0.2f))

                        // Action Bar
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                NeoButton(
                                    text = if (copiedFeedback) "Copied!" else "Copy Spec",
                                    onClick = {
                                        clipboardManager.setText(AnnotatedString(forgeState.masterSolution))
                                        copiedFeedback = true
                                    },
                                    modifier = Modifier.weight(1f),
                                    containerColor = if (copiedFeedback) colors.mint else colors.card,
                                    contentColor = if (copiedFeedback) colors.onAccent else colors.ink,
                                    leadingIcon = {
                                        Icon(
                                            if (copiedFeedback) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                                            contentDescription = null,
                                            tint = if (copiedFeedback) colors.onAccent else colors.ink,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                )

                                NeoButton(
                                    text = "Open in Studio",
                                    onClick = onExportToPlayground,
                                    modifier = Modifier.weight(1f),
                                    containerColor = colors.violet,
                                    contentColor = colors.onAccent,
                                    leadingIcon = {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(16.dp))
                                    }
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                NeoButton(
                                    text = "Save as Asset",
                                    onClick = { onSaveAsAsset("Forge Spec: ${forgeState.mode.title}") },
                                    modifier = Modifier.weight(1f),
                                    containerColor = colors.card,
                                    contentColor = colors.ink,
                                    leadingIcon = {
                                        Icon(Icons.Outlined.Folder, contentDescription = null, tint = colors.ink, modifier = Modifier.size(16.dp))
                                    }
                                )

                                NeoButton(
                                    text = "Log Decision",
                                    onClick = { onSaveAsDecision("Forge Architecture: ${forgeState.mode.title}") },
                                    modifier = Modifier.weight(1f),
                                    containerColor = colors.card,
                                    contentColor = colors.ink,
                                    leadingIcon = {
                                        Icon(Icons.Outlined.HistoryEdu, contentDescription = null, tint = colors.ink, modifier = Modifier.size(16.dp))
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        }

        item(key = "bottom_spacer") {
            Spacer(Modifier.height(100.dp))
        }
    }
}

@Composable
private fun ForgePipelineBar(
    roles: List<AgentRole>,
    forgeState: ForgeSessionState,
    isCalmMode: Boolean
) {
    val colors = NexoraThemeTokens.colors
    val hairline = if (colors.isDark) com.example.ui.theme.RefHairlineDark else com.example.ui.theme.RefHairlineLight
    val infinite = rememberInfiniteTransition(label = "forge_pipe")
    val pulseAlpha by if (!isCalmMode && forgeState.isRunning) {
        infinite.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(750, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pipe_alpha"
        )
    } else {
        remember { mutableStateOf(1f) }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.card)
            .border(1.dp, hairline, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        roles.forEachIndexed { idx, role ->
            val status = forgeState.contributions[role]?.status ?: AgentStatus.IDLE
            val isActive = forgeState.activeRole == role
            val nodeColor by animateColorAsState(
                targetValue = when {
                    status == AgentStatus.DONE -> com.example.ui.theme.StudioEmerald
                    status == AgentStatus.ERROR -> com.example.ui.theme.StudioRose
                    isActive || status == AgentStatus.THINKING || status == AgentStatus.STREAMING -> com.example.ui.theme.StudioPeriwinkle
                    else -> colors.mute.copy(alpha = 0.42f)
                },
                label = "pipe_node_color"
            )
            val shortLabel = when (role) {
                AgentRole.ARCHITECT -> "Arch"
                AgentRole.CHALLENGER -> "Crit"
                AgentRole.REASONER -> "Rsn"
                AgentRole.SYNTHESIS -> "Syn"
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(nodeColor.copy(alpha = if (isActive) pulseAlpha else 1f))
                )
                Text(
                    text = shortLabel,
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = if (isActive || status == AgentStatus.DONE) FontWeight.Bold else FontWeight.Medium,
                    color = if (isActive || status == AgentStatus.DONE) colors.ink else colors.mute
                )
            }

            if (idx < roles.lastIndex) {
                val railDone = status == AgentStatus.DONE
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                        .height(1.5.dp)
                        .background(
                            if (railDone) com.example.ui.theme.StudioEmerald.copy(alpha = 0.7f)
                            else hairline
                        )
                )
            }
        }
    }
}
