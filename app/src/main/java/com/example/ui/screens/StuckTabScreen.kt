package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.core.shareTextContent
import com.example.domain.model.ProjectItem
import com.example.domain.model.SolveSource
import com.example.domain.model.StuckSolveEntry
import com.example.domain.model.StuckStepsResult
import com.example.ui.components.ErrorBanner
import com.example.ui.components.NeoButton
import com.example.ui.components.NeoCard
import com.example.ui.components.NexoraHeader
import com.example.ui.components.formatRelativeTimestamp
import com.example.ui.theme.NexoraThemeTokens
import com.example.ui.theme.SpaceGroteskFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StuckTabScreen(
    isDarkMode: Boolean,
    isCalmMode: Boolean,
    accessBadgeText: String,
    projects: List<ProjectItem>,
    solverState: UiState<StuckStepsResult>,
    historyState: UiState<List<StuckSolveEntry>>,
    streamChars: Int,
    onToggleLamp: () -> Unit,
    onToggleCalm: () -> Unit,
    onSolve: (blocker: String, projectContext: String?) -> Unit,
    onPushToTop3: (String) -> Unit,
    onDeleteSolve: (String) -> Unit,
    onNotify: (String) -> Unit
) {
    val colors = NexoraThemeTokens.colors
    val context = LocalContext.current
    var blocker by remember { mutableStateOf("") }
    var selectedProject by remember { mutableStateOf<ProjectItem?>(null) }

    val voiceLaunch = rememberVoiceDictationLauncher(
        prompt = "Describe what's blocking you",
        onResult = { spoken ->
            blocker = if (blocker.isBlank()) spoken else "$blocker $spoken"
        },
        onUnavailable = onNotify
    )

    val starters = listOf(
        "My layout feels cluttered",
        "Hilt build error blocking me",
        "Need a launch video outline"
    )
    val history = (historyState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 180.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            NexoraHeader(isDarkMode, isCalmMode, accessBadgeText, onToggleLamp, onToggleCalm)
        }
        item {
            Text("Stuck Solver", style = MaterialTheme.typography.headlineLarge, color = colors.ink)
            Text(
                "Drop or speak any blocker. Gemini returns 3 crisp momentum steps you can send to Daily Top 3.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.mute
            )
        }
        item {
            NeoCard(contentPadding = 16.dp) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    starters.forEach { chip ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.bg)
                                .border(2.dp, colors.ink, RoundedCornerShape(14.dp))
                                .clickable {
                                    blocker = chip
                                    onSolve(chip, selectedProject?.title)
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(chip, style = MaterialTheme.typography.labelMedium, color = colors.ink)
                        }
                    }
                }
                if (projects.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text("Context project (optional)", style = MaterialTheme.typography.labelSmall, color = colors.mute)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(projects.take(6), key = { it.id }) { proj ->
                            FilterPill(
                                label = proj.title,
                                selected = selectedProject?.id == proj.id,
                                onClick = {
                                    selectedProject = if (selectedProject?.id == proj.id) null else proj
                                }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = blocker,
                    onValueChange = { blocker = it },
                    label = { Text("Describe the blocker") },
                    trailingIcon = {
                        IconButton(onClick = voiceLaunch) {
                            Icon(Icons.Rounded.Mic, contentDescription = "Dictate blocker", tint = colors.coral)
                        }
                    },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stuck_tab_input")
                )
                Spacer(Modifier.height(10.dp))
                NeoButton(
                    text = if (solverState is UiState.Loading) "Solving..." else "Get 3 Unblock Steps",
                    enabled = solverState !is UiState.Loading,
                    onClick = { onSolve(blocker, selectedProject?.title) },
                    containerColor = colors.coral,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "stuck_tab_solve_button"
                )
            }
        }

        when (solverState) {
            is UiState.Loading -> item {
                NeoCard(contentPadding = 16.dp) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(Modifier.size(22.dp), color = colors.coral, strokeWidth = 3.dp)
                        Text(
                            "Generating unblock steps${if (streamChars > 0) " · $streamChars chars" else "..."}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mute
                        )
                    }
                }
            }
            is UiState.Error -> item {
                ErrorBanner(message = solverState.message, onRetry = { onSolve(blocker, selectedProject?.title) })
            }
            is UiState.Success -> item {
                NeoCard(backgroundColor = colors.sky.copy(alpha = if (colors.isDark) 0.16f else 0.22f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(solverState.data.headline, style = MaterialTheme.typography.titleLarge, color = colors.ink, modifier = Modifier.weight(1f))
                        IconButton(onClick = {
                            val body = buildString {
                                appendLine(solverState.data.headline)
                                solverState.data.steps.forEachIndexed { i, s -> appendLine("${i + 1}. $s") }
                            }.trim()
                            shareTextContent(context, "NEXORA Unblock Steps", body)
                        }) {
                            Icon(Icons.Rounded.IosShare, contentDescription = "Share steps", tint = colors.ink)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    solverState.data.steps.forEachIndexed { idx, step ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(colors.sky)
                                    .border(2.5.dp, colors.ink, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "${idx + 1}",
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onAccent
                                )
                            }
                            Text(step, style = MaterialTheme.typography.bodyMedium, color = colors.ink, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onPushToTop3(step) }) {
                                Icon(Icons.Rounded.Add, contentDescription = "Add to Daily Top 3", tint = colors.ink)
                            }
                        }
                    }
                }
            }
            else -> Unit
        }

        item {
            Text("Past Solves & Stacks", style = MaterialTheme.typography.titleLarge, color = colors.ink)
        }

        if (history.isEmpty()) {
            item {
                Text(
                    "Your solved blockers and command stacks will appear here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mute
                )
            }
        } else {
            items(history, key = { it.id }) { entry ->
                val isStack = SolveSource.fromRaw(entry.source) == SolveSource.COMMAND_STACK
                NeoCard(contentPadding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isStack) colors.violet else colors.coral)
                                .border(2.dp, colors.ink, RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                if (isStack) "SMART STACK" else "STUCK SOLVER",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onAccent
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(formatRelativeTimestamp(entry.createdAt), style = MaterialTheme.typography.labelSmall, color = colors.mute)
                            IconButton(onClick = {
                                val body = buildString {
                                    appendLine(entry.stackTitle ?: entry.blocker)
                                    entry.steps.forEachIndexed { i, s -> appendLine("${i + 1}. $s") }
                                }.trim()
                                shareTextContent(context, entry.stackTitle ?: "NEXORA Solve", body)
                            }) {
                                Icon(Icons.Rounded.IosShare, contentDescription = "Share solve", tint = colors.ink, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDeleteSolve(entry.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete solve", tint = colors.mute, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    Text(entry.stackTitle ?: entry.blocker, style = MaterialTheme.typography.titleMedium, color = colors.ink)
                    entry.steps.forEachIndexed { i, step ->
                        Text("${i + 1}. $step", style = MaterialTheme.typography.bodySmall, color = colors.mute)
                    }
                }
            }
        }
    }
}
