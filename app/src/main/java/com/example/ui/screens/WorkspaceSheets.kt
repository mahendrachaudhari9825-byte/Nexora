package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.UiState
import com.example.core.decodeScaledBitmap
import com.example.core.shareTextContent
import com.example.domain.model.AccentKey
import com.example.domain.model.DailyTask
import com.example.domain.model.DecisionEntry
import com.example.domain.model.HandoffSpecResult
import com.example.domain.model.ProjectItem
import com.example.domain.model.SmartStackResult
import com.example.domain.model.StuckStepsResult
import com.example.domain.plugins.PluginCatalog
import com.example.ui.components.ErrorBanner
import com.example.ui.components.NeoButton
import com.example.ui.components.NeoCard
import com.example.ui.theme.NexoraThemeTokens
import com.example.ui.theme.SpaceGroteskFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NexoraBottomSheet(
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    val colors = NexoraThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.card,
        contentColor = colors.ink,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            content()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CommandStackSheet(
    initialPrompt: String,
    state: UiState<SmartStackResult>,
    streamChars: Int,
    onRunPrompt: (String) -> Unit,
    onSaveAsProject: (SmartStackResult) -> Unit,
    onAddStepToTop3: (String) -> Unit,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = NexoraThemeTokens.colors
    var prompt by remember { mutableStateOf(initialPrompt) }
    val voiceLaunch = rememberVoiceDictationLauncher(
        prompt = "Speak what you want to build",
        onResult = { spoken -> prompt = if (prompt.isBlank()) spoken else "$prompt $spoken" },
        onUnavailable = onNotify
    )
    val quickPrompts = listOf(
        "make a stack for my YouTube edit",
        "turn this Figma into code",
        "plan a product launch sprint"
    )

    NexoraBottomSheet(onDismiss = onDismiss) {
        Text("Command NEXORA", style = MaterialTheme.typography.headlineMedium, color = colors.ink)
        Text(
            "Ask or speak to Gemini to build a Smart Stack of tools and steps you can save straight to Projects.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.mute
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            quickPrompts.forEach { suggestion ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.bg)
                        .border(2.dp, colors.ink, RoundedCornerShape(14.dp))
                        .clickable {
                            prompt = suggestion
                            onRunPrompt(suggestion)
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(suggestion, style = MaterialTheme.typography.labelMedium, color = colors.ink)
                }
            }
        }
        OutlinedTextField(
            value = prompt,
            onValueChange = { prompt = it },
            label = { Text("What are we cooking?") },
            trailingIcon = {
                IconButton(onClick = voiceLaunch) {
                    Icon(Icons.Rounded.Mic, contentDescription = "Dictate prompt", tint = colors.violet)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("command_prompt_input"),
            minLines = 2
        )
        NeoButton(
            text = if (state is UiState.Loading) "Building stack..." else "Generate Smart Stack",
            enabled = state !is UiState.Loading,
            onClick = { onRunPrompt(prompt) },
            containerColor = colors.violet,
            modifier = Modifier.fillMaxWidth(),
            testTag = "generate_stack_button",
            leadingIcon = if (state is UiState.Loading) {
                { CircularProgressIndicator(Modifier.size(18.dp), colors.onAccent, strokeWidth = 2.dp) }
            } else {
                { Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp)) }
            }
        )

        when (state) {
            is UiState.Loading -> {
                Text(
                    "Streaming from Gemini${if (streamChars > 0) " · $streamChars chars" else "..."}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mute
                )
            }
            is UiState.Error -> ErrorBanner(message = state.message, onRetry = { onRunPrompt(prompt) })
            is UiState.Success -> {
                val stack = state.data
                NeoCard(backgroundColor = colors.bg, shadowOffset = 3.dp) {
                    Text(stack.stackTitle, style = MaterialTheme.typography.titleLarge, color = colors.ink)
                    Text(stack.summary, style = MaterialTheme.typography.bodySmall, color = colors.mute)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        stack.tools.forEach { tool ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.amber)
                                    .border(2.dp, colors.ink, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(tool, style = MaterialTheme.typography.labelSmall, color = colors.onAccent)
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    stack.steps.forEachIndexed { idx, step ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(colors.sky)
                                    .border(2.dp, colors.ink, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("${idx + 1}", fontWeight = FontWeight.Bold, color = colors.onAccent, fontSize = 13.sp)
                            }
                            Text(step, style = MaterialTheme.typography.bodySmall, color = colors.ink, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onAddStepToTop3(step) }) {
                                Icon(Icons.Rounded.Add, contentDescription = "Add to Daily Top 3", tint = colors.ink)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    NeoButton(
                        text = "Save as Project (~${stack.estimatedMinutes}m)",
                        onClick = { onSaveAsProject(stack) },
                        containerColor = colors.mint,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            else -> Unit
        }
    }
}

@Composable
fun StuckSolverSheet(
    projects: List<ProjectItem>,
    state: UiState<StuckStepsResult>,
    streamChars: Int,
    onSolve: (blocker: String, projectContext: String?) -> Unit,
    onPushToTop3: (String) -> Unit,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = NexoraThemeTokens.colors
    val context = LocalContext.current
    var blocker by remember { mutableStateOf("") }
    var selectedProject by remember { mutableStateOf<ProjectItem?>(null) }
    val voiceLaunch = rememberVoiceDictationLauncher(
        prompt = "Describe your blocker",
        onResult = { spoken -> blocker = if (blocker.isBlank()) spoken else "$blocker $spoken" },
        onUnavailable = onNotify
    )

    NexoraBottomSheet(onDismiss = onDismiss) {
        Text("Stuck? Try these 3", style = MaterialTheme.typography.headlineMedium, color = colors.ink)
        if (projects.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(projects.take(6), key = { it.id }) { proj ->
                    FilterPill(
                        label = proj.title,
                        selected = selectedProject?.id == proj.id,
                        onClick = { selectedProject = if (selectedProject?.id == proj.id) null else proj }
                    )
                }
            }
        }
        OutlinedTextField(
            value = blocker,
            onValueChange = { blocker = it },
            label = { Text("What's blocking your flow?") },
            placeholder = { Text("e.g. Export looks washed out in Premiere") },
            trailingIcon = {
                IconButton(onClick = voiceLaunch) {
                    Icon(Icons.Rounded.Mic, contentDescription = "Dictate blocker", tint = colors.coral)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("stuck_blocker_input"),
            minLines = 2
        )
        NeoButton(
            text = if (state is UiState.Loading) "Thinking..." else "Unblock me",
            enabled = state !is UiState.Loading,
            onClick = { onSolve(blocker, selectedProject?.title) },
            containerColor = colors.coral,
            modifier = Modifier.fillMaxWidth(),
            testTag = "unblock_me_button"
        )

        when (state) {
            is UiState.Loading -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(Modifier.size(20.dp), color = colors.coral, strokeWidth = 3.dp)
                    Text(
                        "Crafting 3 quick steps${if (streamChars > 0) " ($streamChars chars)" else "..."}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mute
                    )
                }
            }
            is UiState.Error -> ErrorBanner(message = state.message, onRetry = { onSolve(blocker, selectedProject?.title) })
            is UiState.Success -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(state.data.headline, style = MaterialTheme.typography.titleMedium, color = colors.ink, modifier = Modifier.weight(1f))
                    IconButton(onClick = {
                        val body = buildString {
                            appendLine(state.data.headline)
                            state.data.steps.forEachIndexed { i, s -> appendLine("${i + 1}. $s") }
                        }.trim()
                        shareTextContent(context, "NEXORA Unblock Steps", body)
                    }) {
                        Icon(Icons.Rounded.IosShare, contentDescription = "Share steps", tint = colors.ink)
                    }
                }
                state.data.steps.forEachIndexed { idx, step ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(colors.sky)
                                .border(3.dp, colors.ink, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "${idx + 1}",
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = colors.onAccent
                            )
                        }
                        Text(step, style = MaterialTheme.typography.bodyLarge, color = colors.ink, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onPushToTop3(step) }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add step to Daily Top 3", tint = colors.ink)
                        }
                    }
                }
            }
            else -> Unit
        }
        NeoButton(
            text = "Got it",
            onClick = onDismiss,
            containerColor = colors.amber,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun AddDailyTaskSheet(
    editingTask: DailyTask? = null,
    onSave: (title: String) -> Unit,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = NexoraThemeTokens.colors
    var title by remember(editingTask) { mutableStateOf(editingTask?.title.orEmpty()) }
    val voiceLaunch = rememberVoiceDictationLauncher(
        prompt = "Speak your focus task",
        onResult = { spoken -> title = if (title.isBlank()) spoken.take(120) else "$title $spoken".take(120) },
        onUnavailable = onNotify
    )
    NexoraBottomSheet(onDismiss = onDismiss) {
        Text(
            if (editingTask == null) "Add Focus Task" else "Edit Focus Task",
            style = MaterialTheme.typography.headlineMedium,
            color = colors.ink
        )
        OutlinedTextField(
            value = title,
            onValueChange = { title = it.take(120) },
            label = { Text("Task title") },
            placeholder = { Text("e.g. Ship beta build to testers") },
            trailingIcon = {
                IconButton(onClick = voiceLaunch) {
                    Icon(Icons.Rounded.Mic, contentDescription = "Dictate task", tint = colors.mint)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("new_task_input")
        )
        NeoButton(
            text = if (editingTask == null) "Add to Daily Top 3" else "Save Task",
            enabled = title.isNotBlank(),
            onClick = {
                onSave(title)
                onDismiss()
            },
            containerColor = colors.mint,
            modifier = Modifier.fillMaxWidth(),
            testTag = "confirm_add_task_button"
        )
    }
}

@Composable
fun ProjectEditorSheet(
    existing: ProjectItem?,
    linkedAssetCount: Int = 0,
    onSave: (title: String, accent: AccentKey, progress: Int, summary: String, appsCsv: String, notes: String) -> Unit,
    onDelete: (() -> Unit)?,
    onStartFocus: ((ProjectItem) -> Unit)? = null,
    onSolveBlocker: ((ProjectItem) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val colors = NexoraThemeTokens.colors
    val context = LocalContext.current
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var summary by remember(existing) { mutableStateOf(existing?.summary.orEmpty()) }
    var appsCsv by remember(existing) { mutableStateOf(existing?.stackApps?.joinToString(", ").orEmpty()) }
    var notes by remember(existing) { mutableStateOf(existing?.notes.orEmpty()) }
    var progress by remember(existing) { mutableFloatStateOf((existing?.progress ?: 0L).toFloat()) }
    var accent by remember(existing) { mutableStateOf(AccentKey.fromRaw(existing?.accentKey)) }

    NexoraBottomSheet(onDismiss = onDismiss) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    if (existing == null) "New Project" else "Edit Project",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.ink
                )
                if (existing != null && linkedAssetCount > 0) {
                    Text(
                        "$linkedAssetCount linked asset${if (linkedAssetCount == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.mute
                    )
                }
            }
            if (existing != null) {
                Row {
                    IconButton(onClick = {
                        val md = PluginCatalog.exportProjectMarkdown(
                            existing.copy(
                                title = title.ifBlank { existing.title },
                                progress = progress.toLong(),
                                summary = summary,
                                stackApps = appsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                                notes = notes
                            )
                        )
                        shareTextContent(context, title.ifBlank { existing.title }, md)
                    }) {
                        Icon(Icons.Rounded.IosShare, contentDescription = "Share brief", tint = colors.ink)
                    }
                    if (onDelete != null) {
                        IconButton(onClick = {
                            onDelete()
                            onDismiss()
                        }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete project", tint = colors.coral)
                        }
                    }
                }
            }
        }
        if (existing != null && (onStartFocus != null || onSolveBlocker != null)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (onStartFocus != null) {
                    NeoButton(
                        text = "Focus 25m",
                        onClick = {
                            onStartFocus(existing)
                            onDismiss()
                        },
                        containerColor = colors.coral,
                        shadowOffset = 2.dp,
                        modifier = Modifier.weight(1f),
                        leadingIcon = { Icon(Icons.Rounded.Timer, null, modifier = Modifier.size(16.dp)) }
                    )
                }
                if (onSolveBlocker != null) {
                    NeoButton(
                        text = "Unblock",
                        onClick = {
                            onSolveBlocker(existing)
                            onDismiss()
                        },
                        containerColor = colors.sky,
                        shadowOffset = 2.dp,
                        modifier = Modifier.weight(1f),
                        leadingIcon = { Icon(Icons.Rounded.Psychology, null, modifier = Modifier.size(16.dp)) }
                    )
                }
            }
        }
        OutlinedTextField(
            value = title,
            onValueChange = { title = it.take(80) },
            label = { Text("Project name") },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("project_title_input")
        )
        Text("Accent color", style = MaterialTheme.typography.labelMedium, color = colors.mute)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AccentKey.entries.forEach { key ->
                val selected = key == accent
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.accentFor(key))
                        .border(if (selected) 4.dp else 2.dp, colors.ink, RoundedCornerShape(14.dp))
                        .clickable { accent = key }
                )
            }
        }
        Text("Progress: ${progress.toInt()}%", style = MaterialTheme.typography.labelLarge, color = colors.ink)
        Slider(
            value = progress,
            onValueChange = { progress = it },
            valueRange = 0f..100f
        )
        OutlinedTextField(
            value = summary,
            onValueChange = { summary = it.take(300) },
            label = { Text("Summary") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = appsCsv,
            onValueChange = { appsCsv = it },
            label = { Text("Stack apps (comma separated)") },
            placeholder = { Text("Figma, Android Studio, GitHub") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it.take(4000) },
            label = { Text("Working notes") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
        NeoButton(
            text = if (existing == null) "Create Project" else "Save & Auto-Draft",
            enabled = title.isNotBlank(),
            onClick = {
                onSave(title, accent, progress.toInt(), summary, appsCsv, notes)
                onDismiss()
            },
            containerColor = colors.amber,
            modifier = Modifier.fillMaxWidth(),
            testTag = "save_project_button"
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HandoffBridgeSheet(
    state: UiState<HandoffSpecResult>,
    streamChars: Int,
    onGenerate: (String, Bitmap?) -> Unit,
    onSaveSpecAsset: (HandoffSpecResult) -> Unit,
    onCopyMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = NexoraThemeTokens.colors
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var brief by remember { mutableStateOf("") }
    var attachedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var attachedUri by remember { mutableStateOf<Uri?>(null) }

    val voiceLaunch = rememberVoiceDictationLauncher(
        prompt = "Describe the UI screen or component",
        onResult = { spoken -> brief = if (brief.isBlank()) spoken else "$brief $spoken" },
        onUnavailable = onCopyMessage
    )

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        attachedUri = uri
        attachedBitmap = uri?.let { decodeScaledBitmap(context.contentResolver, it) }
    }

    NexoraBottomSheet(onDismiss = onDismiss) {
        Text("Handoff Bridge", style = MaterialTheme.typography.headlineMedium, color = colors.ink)
        Text(
            "Describe a screen, speak it, or attach a screenshot — Gemini turns it into tokens, components, and Compose code.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.mute
        )
        OutlinedTextField(
            value = brief,
            onValueChange = { brief = it },
            label = { Text("Design brief") },
            placeholder = { Text("e.g. Neo-brutalist podcast player card with waveform") },
            trailingIcon = {
                IconButton(onClick = voiceLaunch) {
                    Icon(Icons.Rounded.Mic, contentDescription = "Dictate brief", tint = colors.violet)
                }
            },
            minLines = 2,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("handoff_brief_input")
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            NeoButton(
                text = if (attachedUri == null) "Attach image" else "Image ready",
                onClick = {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                containerColor = colors.sky,
                shadowOffset = 2.dp,
                leadingIcon = { Icon(Icons.Rounded.Image, null, modifier = Modifier.size(18.dp)) }
            )
            NeoButton(
                text = if (state is UiState.Loading) "Working..." else "Generate Spec",
                enabled = state !is UiState.Loading,
                onClick = { onGenerate(brief, attachedBitmap) },
                containerColor = colors.violet,
                shadowOffset = 2.dp,
                modifier = Modifier.weight(1f),
                testTag = "generate_handoff_button"
            )
        }

        when (state) {
            is UiState.Loading -> {
                Text(
                    "Translating design to specs${if (streamChars > 0) " · $streamChars chars" else "..."}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mute
                )
            }
            is UiState.Error -> ErrorBanner(message = state.message, onRetry = { onGenerate(brief, attachedBitmap) })
            is UiState.Success -> {
                val spec = state.data
                val fullSpecText = remember(spec) {
                    buildString {
                        appendLine("# ${spec.title}")
                        appendLine(spec.overview)
                        appendLine()
                        appendLine("## Tokens")
                        spec.designTokens.forEach { appendLine("- $it") }
                        appendLine()
                        appendLine("## Components")
                        spec.components.forEach { appendLine("- $it") }
                        appendLine()
                        appendLine("## Compose Starter")
                        appendLine(spec.codeSnippet)
                    }.trim()
                }
                NeoCard(backgroundColor = colors.bg, shadowOffset = 3.dp) {
                    Text(spec.title, style = MaterialTheme.typography.titleLarge, color = colors.ink)
                    Text(spec.overview, style = MaterialTheme.typography.bodySmall, color = colors.mute)
                    Spacer(Modifier.height(8.dp))
                    Text("Tokens", style = MaterialTheme.typography.labelLarge, color = colors.ink)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        spec.designTokens.forEach { token ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.amber)
                                    .border(2.dp, colors.ink, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(token, style = MaterialTheme.typography.labelSmall, color = colors.onAccent)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Components", style = MaterialTheme.typography.labelLarge, color = colors.ink)
                    spec.components.forEach { comp ->
                        Text("• $comp", style = MaterialTheme.typography.bodySmall, color = colors.ink)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Compose Starter", style = MaterialTheme.typography.labelLarge, color = colors.ink)
                        Row {
                            IconButton(onClick = {
                                clipboard.setText(AnnotatedString(spec.codeSnippet))
                                onCopyMessage("Code copied to clipboard")
                            }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy code", tint = colors.ink)
                            }
                            IconButton(onClick = { shareTextContent(context, spec.title, fullSpecText) }) {
                                Icon(Icons.Rounded.IosShare, contentDescription = "Share spec", tint = colors.ink)
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.ink)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = spec.codeSnippet,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            color = colors.bg
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    NeoButton(
                        text = "Save Spec to Assets",
                        onClick = { onSaveSpecAsset(spec) },
                        containerColor = colors.mint,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            else -> Unit
        }
    }
}

@Composable
fun DecisionLogSheet(
    projects: List<ProjectItem>,
    decisionsState: UiState<List<DecisionEntry>>,
    aiSummaryState: UiState<String>,
    onAskAiCritique: (title: String, decision: String, rationale: String, alternatives: String) -> Unit,
    onCreateDecision: (title: String, decision: String, rationale: String, alternatives: String, projectId: String?, aiSummary: String?) -> Unit,
    onUpdateDecision: (id: String, title: String, decision: String, rationale: String, alternatives: String, projectId: String?, aiSummary: String?) -> Unit,
    onDeleteDecision: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = NexoraThemeTokens.colors
    val context = LocalContext.current
    var editingId by remember { mutableStateOf<String?>(null) }
    var title by remember { mutableStateOf("") }
    var decisionMade by remember { mutableStateOf("") }
    var rationale by remember { mutableStateOf("") }
    var alternatives by remember { mutableStateOf("") }
    var selectedProjectId by remember { mutableStateOf<String?>(null) }
    var search by remember { mutableStateOf("") }

    val latestSummary = (aiSummaryState as? UiState.Success)?.data
    val decisions = (decisionsState as? UiState.Success)?.data.orEmpty()
    val filtered = remember(decisions, search) {
        val q = search.trim()
        if (q.isEmpty()) decisions
        else decisions.filter {
            it.title.contains(q, true) || it.decisionMade.contains(q, true) || it.rationale.contains(q, true)
        }
    }

    NexoraBottomSheet(onDismiss = onDismiss) {
        Text(
            if (editingId == null) "Decision Log" else "Edit Decision",
            style = MaterialTheme.typography.headlineMedium,
            color = colors.ink
        )
        Text(
            "Fully unlocked · Record why key choices were made so future you never wonders.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.mute
        )

        OutlinedTextField(
            value = title,
            onValueChange = { title = it.take(120) },
            label = { Text("Decision title") },
            placeholder = { Text("e.g. Color palette for launch site") },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("decision_title_input")
        )
        OutlinedTextField(
            value = decisionMade,
            onValueChange = { decisionMade = it.take(2000) },
            label = { Text("What we decided") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = rationale,
            onValueChange = { rationale = it.take(4000) },
            label = { Text("Why it won") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = alternatives,
            onValueChange = { alternatives = it.take(2000) },
            label = { Text("Alternatives considered (optional)") },
            modifier = Modifier.fillMaxWidth()
        )

        if (projects.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(projects.take(6), key = { it.id }) { proj ->
                    FilterPill(
                        label = proj.title,
                        selected = selectedProjectId == proj.id,
                        onClick = { selectedProjectId = if (selectedProjectId == proj.id) null else proj.id }
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            NeoButton(
                text = if (aiSummaryState is UiState.Loading) "..." else "AI Critique",
                enabled = aiSummaryState !is UiState.Loading,
                onClick = { onAskAiCritique(title, decisionMade, rationale, alternatives) },
                containerColor = colors.violet,
                shadowOffset = 2.dp
            )
            NeoButton(
                text = if (editingId == null) "Log Decision" else "Update",
                enabled = title.isNotBlank() && decisionMade.isNotBlank() && rationale.isNotBlank(),
                onClick = {
                    val targetId = editingId
                    if (targetId == null) {
                        onCreateDecision(title, decisionMade, rationale, alternatives, selectedProjectId, latestSummary)
                    } else {
                        onUpdateDecision(targetId, title, decisionMade, rationale, alternatives, selectedProjectId, latestSummary)
                    }
                    editingId = null
                    title = ""
                    decisionMade = ""
                    rationale = ""
                    alternatives = ""
                    selectedProjectId = null
                },
                containerColor = colors.mint,
                shadowOffset = 2.dp,
                modifier = Modifier.weight(1f),
                testTag = "save_decision_button"
            )
        }

        if (aiSummaryState is UiState.Success) {
            NeoCard(backgroundColor = colors.violet.copy(alpha = 0.16f), shadowOffset = 2.dp, contentPadding = 12.dp) {
                Text("AI Trade-off Check", style = MaterialTheme.typography.labelLarge, color = colors.ink)
                Text(aiSummaryState.data, style = MaterialTheme.typography.bodySmall, color = colors.ink)
            }
        } else if (aiSummaryState is UiState.Error) {
            ErrorBanner(message = aiSummaryState.message)
        }

        Spacer(Modifier.height(4.dp))
        Text("History (${filtered.size})", style = MaterialTheme.typography.titleMedium, color = colors.ink)
        if (decisions.size > 1) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search decisions...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (filtered.isEmpty()) {
            Text("No decisions found.", style = MaterialTheme.typography.bodySmall, color = colors.mute)
        } else {
            filtered.forEach { entry ->
                NeoCard(backgroundColor = colors.bg, shadowOffset = 2.dp, contentPadding = 12.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(entry.title, style = MaterialTheme.typography.titleMedium, color = colors.ink, modifier = Modifier.weight(1f))
                        Row {
                            IconButton(onClick = {
                                shareTextContent(context, entry.title, PluginCatalog.exportDecisionMarkdown(entry))
                            }) {
                                Icon(Icons.Rounded.IosShare, contentDescription = "Share decision", tint = colors.ink, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = {
                                editingId = entry.id
                                title = entry.title
                                decisionMade = entry.decisionMade
                                rationale = entry.rationale
                                alternatives = entry.alternatives
                                selectedProjectId = entry.projectId
                            }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit decision", tint = colors.ink, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDeleteDecision(entry.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete decision", tint = colors.mute, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    Text("Choice: ${entry.decisionMade}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = colors.ink)
                    Text("Why: ${entry.rationale}", style = MaterialTheme.typography.bodySmall, color = colors.mute)
                    if (!entry.aiSummary.isNullOrBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text("AI note: ${entry.aiSummary}", style = MaterialTheme.typography.bodySmall, color = colors.violet)
                    }
                }
            }
        }
    }
}
