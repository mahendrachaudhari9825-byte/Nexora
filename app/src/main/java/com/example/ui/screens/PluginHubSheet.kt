package com.example.ui.screens

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.shareTextContent
import com.example.domain.model.AssetCategory
import com.example.domain.model.DecisionEntry
import com.example.domain.model.FocusTimerState
import com.example.domain.model.NexoraPluginId
import com.example.domain.model.ProjectItem
import com.example.domain.model.WorkflowTemplate
import com.example.domain.plugins.PluginCatalog
import com.example.ui.components.NeoButton
import com.example.ui.components.NeoCard
import com.example.ui.components.ProgressRing
import com.example.ui.theme.NexoraThemeTokens
import com.example.ui.theme.SpaceGroteskFontFamily
import java.util.Locale
import kotlin.random.Random

/**
 * Zero-permission speech-to-text launcher backed by Android's built-in RecognizerIntent.
 */
@Composable
fun rememberVoiceDictationLauncher(
    prompt: String = "Speak your idea for NEXORA",
    onResult: (String) -> Unit,
    onUnavailable: (String) -> Unit
): () -> Unit {
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val text = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!text.isNullOrBlank()) {
                onResult(text)
            }
        }
    }

    return remember(launcher, prompt, onResult, onUnavailable) {
        {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
            }
            try {
                launcher.launch(intent)
            } catch (_: ActivityNotFoundException) {
                onUnavailable("Voice dictation isn't available on this device.")
            } catch (_: Exception) {
                onUnavailable("Could not start voice dictation.")
            }
        }
    }
}

@Composable
fun PluginHubSheet(
    completedFocusSessions: Int,
    onOpenPlugin: (NexoraPluginId) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = NexoraThemeTokens.colors
    NexoraBottomSheet(onDismiss = onDismiss) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.amber.copy(alpha = if (colors.isDark) 0.22f else 0.14f))
                    .border(1.dp, colors.amber.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Extension, contentDescription = null, tint = colors.amber)
            }
            Column {
                Text("Plugins Hub", style = MaterialTheme.typography.headlineMedium, color = colors.ink)
                Text(
                    "5 built-in power plugins · All Access unlocked",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mute
                )
            }
        }

        PluginCatalog.builtInPlugins.forEach { plugin ->
            val accent = colors.accentFor(plugin.accent)
            val icon = when (plugin.id) {
                NexoraPluginId.FOCUS_TIMER -> Icons.Rounded.Timer
                NexoraPluginId.VOICE_CAPTURE -> Icons.Rounded.Mic
                NexoraPluginId.TEMPLATE_VAULT -> Icons.Rounded.AutoAwesome
                NexoraPluginId.COLOR_TOKEN_LAB -> Icons.Rounded.Palette
                NexoraPluginId.EXPORT_HUB -> Icons.Rounded.IosShare
            }
            NeoCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("plugin_card_${plugin.id.name.lowercase()}"),
                backgroundColor = colors.bg,
                shadowOffset = 3.dp,
                contentPadding = 14.dp,
                onClick = { onOpenPlugin(plugin.id) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent.copy(alpha = if (colors.isDark) 0.22f else 0.14f))
                            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = plugin.title, tint = accent)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(plugin.title, style = MaterialTheme.typography.titleMedium, color = colors.ink)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(accent.copy(alpha = if (colors.isDark) 0.22f else 0.12f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    if (plugin.id == NexoraPluginId.FOCUS_TIMER && completedFocusSessions > 0) {
                                        "$completedFocusSessions DONE"
                                    } else plugin.badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.ink
                                )
                            }
                        }
                        Text(plugin.tagline, style = MaterialTheme.typography.bodySmall, color = colors.mute)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FocusTimerSheet(
    timerState: FocusTimerState,
    projects: List<ProjectItem>,
    onSelectPreset: (minutes: Int, label: String, projectId: String?) -> Unit,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onReset: () -> Unit,
    onCompleteNow: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = NexoraThemeTokens.colors
    val presets = listOf(25 to "Deep Focus", 15 to "Quick Sprint", 5 to "Reset Break")

    NexoraBottomSheet(onDismiss = onDismiss) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Focus Timer", style = MaterialTheme.typography.headlineMedium, color = colors.ink)
                Text(timerState.label, style = MaterialTheme.typography.bodySmall, color = colors.mute)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.mint)
                    .border(2.dp, colors.ink, RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    "${timerState.completedSessions} done",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.onAccent
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            ProgressRing(
                progress = timerState.progress,
                modifier = Modifier.size(168.dp),
                ringColor = if (timerState.isRunning) colors.coral else colors.violet
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = timerState.formattedTime(),
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 36.sp,
                    color = colors.ink,
                    modifier = Modifier.testTag("focus_timer_readout")
                )
                Text(
                    text = if (timerState.isRunning) "LOCKED IN" else "READY",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                    color = colors.mute
                )
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            presets.forEach { (mins, label) ->
                FilterPill(
                    label = "${mins}m $label",
                    selected = timerState.totalSeconds == mins * 60,
                    onClick = { onSelectPreset(mins, label, timerState.linkedProjectId) }
                )
            }
        }

        if (projects.isNotEmpty()) {
            Text("Link to project (optional)", style = MaterialTheme.typography.labelMedium, color = colors.mute)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                projects.take(6).forEach { project ->
                    val selected = timerState.linkedProjectId == project.id
                    FilterPill(
                        label = project.title,
                        selected = selected,
                        onClick = {
                            onSelectPreset(
                                (timerState.totalSeconds / 60).coerceAtLeast(1),
                                project.title,
                                if (selected) null else project.id
                            )
                        }
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NeoButton(
                text = if (timerState.isRunning) "Pause" else "Start",
                onClick = if (timerState.isRunning) onPause else onStart,
                containerColor = if (timerState.isRunning) colors.amber else colors.coral,
                modifier = Modifier.weight(1f),
                testTag = "focus_start_pause_button",
                leadingIcon = {
                    Icon(
                        if (timerState.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            )
            NeoButton(
                text = "Reset",
                onClick = onReset,
                containerColor = colors.sky,
                testTag = "focus_reset_button",
                leadingIcon = {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            )
        }

        NeoButton(
            text = "Finish & Log Session",
            onClick = onCompleteNow,
            containerColor = colors.mint,
            modifier = Modifier.fillMaxWidth(),
            testTag = "focus_complete_button",
            leadingIcon = {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TemplateVaultSheet(
    isBusy: Boolean,
    onLaunchTemplate: (WorkflowTemplate) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = NexoraThemeTokens.colors
    NexoraBottomSheet(onDismiss = onDismiss) {
        Text("Template Vault", style = MaterialTheme.typography.headlineMedium, color = colors.ink)
        Text(
            "Launch a curated creative sprint — adds the project, 3 Daily Top 3 tasks, and an auto-draft in one tap.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.mute
        )

        PluginCatalog.workflowTemplates.forEach { template ->
            val accent = colors.accentFor(template.accent)
            NeoCard(
                backgroundColor = colors.bg,
                shadowOffset = 3.dp,
                contentPadding = 14.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(template.title, style = MaterialTheme.typography.titleMedium, color = colors.ink)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(accent)
                            .border(2.dp, colors.ink, RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            "${template.stackApps.size} apps",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onAccent
                        )
                    }
                }
                Text(template.summary, style = MaterialTheme.typography.bodySmall, color = colors.mute)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    template.stackApps.forEach { app ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.card)
                                .border(1.5.dp, colors.ink, RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(app, style = MaterialTheme.typography.labelSmall, color = colors.ink)
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                template.starterTasks.forEach { task ->
                    Text("• $task", style = MaterialTheme.typography.bodySmall, color = colors.ink)
                }
                Spacer(Modifier.height(10.dp))
                NeoButton(
                    text = if (isBusy) "Launching..." else "Launch Recipe",
                    enabled = !isBusy,
                    onClick = {
                        onLaunchTemplate(template)
                        onDismiss()
                    },
                    containerColor = accent,
                    shadowOffset = 2.dp,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "launch_template_${template.id}"
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorTokenLabSheet(
    onSavePaletteAsset: (title: String, category: AssetCategory, content: String) -> Unit,
    onCopyMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = NexoraThemeTokens.colors
    val clipboard = LocalClipboardManager.current
    val swatches = remember {
        listOf(
            "Ink" to 0x14121A,
            "Cream" to 0xF7F1E8,
            "Violet" to 0x8B7CFF,
            "Coral" to 0xFF6B57,
            "Mint" to 0x4EDEA3,
            "Amber" to 0xFFC24D,
            "Sky" to 0x5CC8FF,
            "White" to 0xFFFFFF,
            "Slate" to 0x262133,
            "Berry" to 0xD946EF
        )
    }

    var fgIndex by remember { mutableIntStateOf(0) }
    var bgIndex by remember { mutableIntStateOf(5) }

    val fg = swatches[fgIndex]
    val bg = swatches[bgIndex]
    val ratio = remember(fg.second, bg.second) { PluginCatalog.contrastRatio(fg.second, bg.second) }
    val badge = remember(ratio) { PluginCatalog.wcagBadge(ratio) }
    val snippet = remember(fg, bg) {
        "${PluginCatalog.composeColorKotlin("TokenFg", fg.second)}\n${PluginCatalog.composeColorKotlin("TokenBg", bg.second)}"
    }

    NexoraBottomSheet(onDismiss = onDismiss) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Color Token Lab", style = MaterialTheme.typography.headlineMedium, color = colors.ink)
                Text("Real WCAG 2.1 contrast & Compose export", style = MaterialTheme.typography.bodySmall, color = colors.mute)
            }
            IconButton(
                onClick = {
                    val rng = Random(System.currentTimeMillis())
                    fgIndex = rng.nextInt(swatches.size)
                    bgIndex = rng.nextInt(swatches.size)
                }
            ) {
                Icon(Icons.Rounded.Shuffle, contentDescription = "Randomize palette", tint = colors.ink)
            }
        }

        // Live preview card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF000000L or bg.second.toLong()))
                .border(3.dp, colors.ink, RoundedCornerShape(20.dp))
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Aa  NEXORA Token",
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    color = Color(0xFF000000L or fg.second.toLong())
                )
                Text(
                    text = "Contrast: ${"%.2f".format(ratio)}:1  ·  WCAG $badge",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFF000000L or fg.second.toLong())
                )
            }
        }

        Text("Foreground: ${fg.first}", style = MaterialTheme.typography.labelLarge, color = colors.ink)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            swatches.forEachIndexed { idx, (_, rgb) ->
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF000000L or rgb.toLong()))
                        .border(if (idx == fgIndex) 4.dp else 2.dp, colors.ink, RoundedCornerShape(12.dp))
                        .clickable { fgIndex = idx }
                )
            }
        }

        Text("Background: ${bg.first}", style = MaterialTheme.typography.labelLarge, color = colors.ink)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            swatches.forEachIndexed { idx, (_, rgb) ->
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF000000L or rgb.toLong()))
                        .border(if (idx == bgIndex) 4.dp else 2.dp, colors.ink, RoundedCornerShape(12.dp))
                        .clickable { bgIndex = idx }
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(colors.ink)
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = snippet,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = colors.bg,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(snippet))
                        onCopyMessage("Compose Color() tokens copied")
                    }
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy tokens", tint = colors.bg)
                }
            }
        }

        NeoButton(
            text = "Save Palette to Assets",
            onClick = {
                onSavePaletteAsset(
                    "${fg.first} on ${bg.first} ($badge)",
                    AssetCategory.CODE,
                    "// Contrast ${"%.2f".format(ratio)}:1 ($badge)\n$snippet"
                )
                onDismiss()
            },
            containerColor = colors.mint,
            modifier = Modifier.fillMaxWidth(),
            testTag = "save_palette_asset_button"
        )
    }
}

@Composable
fun ExportHubSheet(
    workspaceMarkdown: String,
    projects: List<ProjectItem>,
    decisions: List<DecisionEntry>,
    onCopyMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = NexoraThemeTokens.colors
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val projectsDigest = remember(projects) {
        if (projects.isEmpty()) "No projects yet."
        else projects.joinToString("\n\n") { PluginCatalog.exportProjectMarkdown(it) }
    }
    val decisionsDigest = remember(decisions) {
        if (decisions.isEmpty()) "No decisions logged yet."
        else decisions.joinToString("\n\n") { PluginCatalog.exportDecisionMarkdown(it) }
    }

    NexoraBottomSheet(onDismiss = onDismiss) {
        Text("Export & Share Hub", style = MaterialTheme.typography.headlineMedium, color = colors.ink)
        Text(
            "Share clean Markdown briefs straight to Slack, GitHub, Notion, or email.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.mute
        )

        NeoButton(
            text = "Share Full Workspace Digest",
            onClick = { shareTextContent(context, "NEXORA Workspace Digest", workspaceMarkdown) },
            containerColor = colors.mint,
            modifier = Modifier.fillMaxWidth(),
            testTag = "share_workspace_digest_button",
            leadingIcon = { Icon(Icons.Rounded.IosShare, null, modifier = Modifier.size(18.dp)) }
        )

        NeoButton(
            text = "Share Projects (${projects.size})",
            onClick = { shareTextContent(context, "NEXORA Projects", projectsDigest) },
            containerColor = colors.violet,
            modifier = Modifier.fillMaxWidth(),
            leadingIcon = { Icon(Icons.Rounded.IosShare, null, modifier = Modifier.size(18.dp)) }
        )

        NeoButton(
            text = "Share Decision Log (${decisions.size})",
            onClick = { shareTextContent(context, "NEXORA Decision Log", decisionsDigest) },
            containerColor = colors.amber,
            modifier = Modifier.fillMaxWidth(),
            leadingIcon = { Icon(Icons.Rounded.IosShare, null, modifier = Modifier.size(18.dp)) }
        )

        NeoButton(
            text = "Copy Digest as Markdown",
            onClick = {
                clipboard.setText(AnnotatedString(workspaceMarkdown))
                onCopyMessage("Workspace Markdown copied")
            },
            containerColor = colors.sky,
            modifier = Modifier.fillMaxWidth(),
            leadingIcon = { Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(18.dp)) }
        )
    }
}
