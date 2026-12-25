package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.UiState
import com.example.domain.model.AccentKey
import com.example.domain.model.DailyTask
import com.example.domain.model.DecisionEntry
import com.example.domain.model.FocusTimerState
import com.example.domain.model.ProjectItem
import com.example.domain.model.WorkspaceDraft
import com.example.ui.components.ErrorBanner
import com.example.ui.components.MarqueeTape
import com.example.ui.components.NeoButton
import com.example.ui.components.NeoCard
import com.example.ui.components.NeoFoilCard
import com.example.ui.components.NexoraHeader
import com.example.ui.components.ProgressRing
import com.example.ui.components.formatRelativeTimestamp
import com.example.ui.theme.NexoraThemeTokens
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    isDarkMode: Boolean,
    isCalmMode: Boolean,
    accessBadgeText: String,
    projectsState: UiState<List<ProjectItem>>,
    dailyTasksState: UiState<List<DailyTask>>,
    draftsState: UiState<List<WorkspaceDraft>>,
    decisionsState: UiState<List<DecisionEntry>>,
    focusTimer: FocusTimerState,
    isBusy: Boolean,
    onToggleLamp: () -> Unit,
    onToggleCalm: () -> Unit,
    onOpenCommandBar: (String) -> Unit,
    onRestoreDraft: (WorkspaceDraft) -> Unit,
    onDeleteDraft: (String) -> Unit,
    onToggleTask: (DailyTask) -> Unit,
    onOpenAddTask: () -> Unit,
    onEditTask: (DailyTask) -> Unit,
    onClearCompletedTasks: () -> Unit,
    onDeleteTask: (String) -> Unit,
    onFocusTask: (DailyTask) -> Unit,
    onOpenProject: (ProjectItem) -> Unit,
    onOpenCreateProject: () -> Unit,
    onLoadStarter: () -> Unit,
    onOpenHandoffBridge: () -> Unit,
    onOpenDecisionLog: () -> Unit,
    onOpenPlugins: () -> Unit,
    onOpenFocusTimer: () -> Unit,
    onToggleFocusRunning: () -> Unit
) {
    val colors = NexoraThemeTokens.colors
    val rotatingWords = remember { listOf("cooking", "building", "editing", "shipping", "designing") }
    var wordIndex by remember { mutableIntStateOf(0) }
    var showDraftHistory by remember { mutableStateOf(false) }

    LaunchedEffect(isCalmMode) {
        if (!isCalmMode) {
            while (true) {
                delay(2600)
                wordIndex = (wordIndex + 1) % rotatingWords.size
            }
        }
    }

    val placeholders = remember {
        listOf(
            "make a stack for my YouTube edit",
            "turn this Figma into code",
            "why is my build failing?"
        )
    }
    var typedText by remember { mutableStateOf(placeholders[0]) }
    var showCaret by remember { mutableStateOf(true) }

    LaunchedEffect(isCalmMode) {
        if (isCalmMode) {
            typedText = placeholders[0]
            showCaret = false
            return@LaunchedEffect
        }
        var pIdx = 0
        var cIdx = 0
        var deleting = false
        while (true) {
            val target = placeholders[pIdx]
            typedText = target.take(cIdx)
            if (!deleting && cIdx == target.length) {
                deleting = true
                delay(1400)
            } else if (deleting && cIdx == 0) {
                deleting = false
                pIdx = (pIdx + 1) % placeholders.size
            }
            cIdx += if (deleting) -1 else 1
            delay(if (deleting) 22L else 48L)
        }
    }

    LaunchedEffect(isCalmMode) {
        if (!isCalmMode) {
            while (true) {
                delay(500)
                showCaret = !showCaret
            }
        }
    }

    val projects = (projectsState as? UiState.Success)?.data.orEmpty()
    val tasks = (dailyTasksState as? UiState.Success)?.data.orEmpty()
    val drafts = (draftsState as? UiState.Success)?.data.orEmpty()
    val latestDraft = drafts.firstOrNull()
    val decisionCount = (decisionsState as? UiState.Success)?.data?.size ?: 0

    LazyColumn(
        contentPadding = PaddingValues(top = 8.dp, bottom = 180.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. Header with logo, ALL ACCESS pill, Hanging Lamp & Reduce Motion
        item {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                NexoraHeader(
                    isDarkMode = isDarkMode,
                    isCalmMode = isCalmMode,
                    accessBadgeText = accessBadgeText,
                    onToggleLamp = onToggleLamp,
                    onToggleCalm = onToggleCalm
                )
            }
        }

        // 2. Hero Headline: "what are we [cooking] today?"
        item {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "what are we",
                    style = MaterialTheme.typography.displayLarge,
                    color = colors.ink
                )
                AnimatedContent(
                    targetState = rotatingWords[wordIndex],
                    transitionSpec = {
                        if (isCalmMode) {
                            fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                        } else {
                            (slideInVertically { -it / 2 } + scaleIn(initialScale = 0.72f) + fadeIn())
                                .togetherWith(fadeOut(tween(140)))
                        }
                    },
                    label = "hero_word"
                ) { word ->
                    Box(
                        modifier = Modifier
                            .rotate(-2f)
                            .drawBehind {
                                drawRoundRect(
                                    color = colors.shadow,
                                    topLeft = Offset(4.dp.toPx(), 4.dp.toPx()),
                                    size = size,
                                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                                )
                            }
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.violet)
                            .border(3.dp, colors.ink, RoundedCornerShape(14.dp))
                            .padding(horizontal = 10.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = word,
                            style = MaterialTheme.typography.displayLarge.copy(fontSize = 36.sp, lineHeight = 42.sp),
                            color = colors.onAccent
                        )
                    }
                }
                Text(
                    text = "today?",
                    style = MaterialTheme.typography.displayLarge,
                    color = colors.ink
                )
            }
        }

        // 3. Animated Typewriter Command Bar
        item {
            NeoCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("command_bar_button"),
                cornerRadius = 28.dp,
                contentPadding = 0.dp,
                onClick = { onOpenCommandBar("") }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Ask NEXORA AI",
                        tint = colors.ink,
                        modifier = Modifier.size(22.dp)
                    )
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = typedText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.mute,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (showCaret) {
                            Spacer(Modifier.width(2.dp))
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .height(20.dp)
                                    .background(colors.ink)
                            )
                        }
                    }
                }
            }
        }

        // 4. Tilted Marquee Tape (tappable -> opens Plugins Hub)
        item {
            MarqueeTape(
                modifier = Modifier.padding(vertical = 4.dp),
                onClick = onOpenPlugins
            )
        }

        // 4b. Live Focus Timer Banner (shown when active or paused)
        if (focusTimer.isActiveOrPaused) {
            item {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    NeoCard(
                        backgroundColor = if (focusTimer.isRunning) {
                            colors.coral.copy(alpha = if (colors.isDark) 0.28f else 0.22f)
                        } else colors.amber.copy(alpha = if (colors.isDark) 0.22f else 0.28f),
                        contentPadding = 12.dp,
                        shadowOffset = 3.dp,
                        onClick = onOpenFocusTimer,
                        modifier = Modifier.testTag("live_focus_banner")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                ProgressRing(
                                    progress = focusTimer.progress,
                                    modifier = Modifier.size(44.dp),
                                    ringColor = colors.coral
                                )
                                Icon(
                                    Icons.Rounded.Timer,
                                    contentDescription = "Focus timer",
                                    tint = colors.ink,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${focusTimer.formattedTime()} · ${focusTimer.label}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (focusTimer.isRunning) "Locked in · tap to open" else "Paused · tap to resume",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.mute
                                )
                            }
                            IconButton(onClick = onToggleFocusRunning) {
                                Icon(
                                    imageVector = if (focusTimer.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (focusTimer.isRunning) "Pause focus" else "Resume focus",
                                    tint = colors.ink
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Auto-Draft Card (+ optional expandable history)
        item {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                if (latestDraft != null) {
                    NeoCard(contentPadding = 14.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                ProgressRing(
                                    progress = latestDraft.progress / 100f,
                                    modifier = Modifier.size(56.dp),
                                    ringColor = colors.mint
                                )
                                Text(
                                    text = "${latestDraft.progress}%",
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = colors.ink
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable(enabled = drafts.size > 1) {
                                        showDraftHistory = !showDraftHistory
                                    }
                            ) {
                                Text(
                                    text = if (drafts.size > 1) "Draft saved (${drafts.size})" else "Draft saved",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.ink
                                )
                                Text(
                                    text = "${latestDraft.title} · ${latestDraft.appsCount} apps · ${latestDraft.hoursLeft}h left",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.mute,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            NeoButton(
                                text = "Restore",
                                onClick = { onRestoreDraft(latestDraft) },
                                containerColor = colors.amber,
                                testTag = "restore_draft_button"
                            )
                        }
                        if (showDraftHistory && drafts.size > 1) {
                            Spacer(Modifier.height(10.dp))
                            drafts.drop(1).take(4).forEach { draft ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.bg)
                                        .border(2.dp, colors.ink, RoundedCornerShape(12.dp))
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(draft.title, style = MaterialTheme.typography.labelLarge, color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${draft.progress}% · ${draft.appsCount} apps", style = MaterialTheme.typography.labelSmall, color = colors.mute)
                                    }
                                    Row {
                                        IconButton(onClick = { onRestoreDraft(draft) }) {
                                            Icon(Icons.Rounded.Restore, contentDescription = "Restore draft", tint = colors.mint, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onDeleteDraft(draft.id) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Delete draft", tint = colors.mute, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    NeoCard(contentPadding = 14.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ProgressRing(
                                progress = 0.08f,
                                modifier = Modifier.size(48.dp),
                                ringColor = colors.sky
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Auto-Draft ready",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.ink
                                )
                                Text(
                                    text = "Save a project or load the starter set.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.mute
                                )
                            }
                            NeoButton(
                                text = if (isBusy) "..." else "Starter",
                                enabled = !isBusy,
                                onClick = onLoadStarter,
                                containerColor = colors.mint,
                                testTag = "load_starter_button"
                            )
                        }
                    }
                }
            }
        }

        // 6. Daily Top 3 Checklist (+ Clear Done, Edit, Focus, 3/3 Celebration)
        item {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                NeoCard(contentPadding = 16.dp) {
                    val doneCount = tasks.count { it.completed }
                    val allCooked = tasks.isNotEmpty() && doneCount == tasks.size
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Daily Top 3",
                                style = MaterialTheme.typography.headlineMedium,
                                color = colors.ink
                            )
                            if (allCooked) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.mint)
                                        .border(2.dp, colors.ink, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        "$doneCount/$doneCount COOKED",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.onAccent
                                    )
                                }
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (doneCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.coral.copy(alpha = 0.22f))
                                        .border(1.5.dp, colors.ink, RoundedCornerShape(10.dp))
                                        .clickable(onClick = onClearCompletedTasks)
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                        .testTag("clear_done_tasks_button")
                                ) {
                                    Text(
                                        "Clear done",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.ink
                                    )
                                }
                            }
                            Text(
                                text = "$doneCount/${tasks.size.coerceAtLeast(3)}",
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = colors.ink,
                                modifier = Modifier.testTag("daily_top3_counter")
                            )
                            IconButton(
                                onClick = onOpenAddTask,
                                modifier = Modifier.testTag("add_daily_task_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Add daily task",
                                    tint = colors.ink
                                )
                            }
                        }
                    }

                    when (dailyTasksState) {
                        is UiState.Loading -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    color = colors.violet,
                                    strokeWidth = 3.dp
                                )
                            }
                        }
                        is UiState.Error -> {
                            ErrorBanner(message = dailyTasksState.message)
                        }
                        else -> {
                            if (tasks.isEmpty()) {
                                Text(
                                    text = "No focus tasks yet. Tap + to lock in your top 3 for today.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.mute,
                                    modifier = Modifier.padding(vertical = 6.dp)
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    tasks.forEach { task ->
                                        DailyTaskRow(
                                            task = task,
                                            isCalmMode = isCalmMode,
                                            onToggle = { onToggleTask(task) },
                                            onEdit = { onEditTask(task) },
                                            onFocus = { onFocusTask(task) },
                                            onDelete = { onDeleteTask(task.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 7. Projects Horizontal Snapping Carousel (+ Plugins & Focus quick buttons)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Projects",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.ink
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NeoButton(
                            text = "Plugins",
                            onClick = onOpenPlugins,
                            containerColor = colors.amber,
                            shadowOffset = 2.dp,
                            testTag = "home_plugins_button",
                            leadingIcon = { Icon(Icons.Rounded.Extension, null, modifier = Modifier.size(16.dp)) }
                        )
                        NeoButton(
                            text = "+ New",
                            onClick = onOpenCreateProject,
                            containerColor = colors.sky,
                            shadowOffset = 2.dp,
                            testTag = "new_project_button"
                        )
                    }
                }

                when (projectsState) {
                    is UiState.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = colors.violet)
                        }
                    }
                    is UiState.Error -> {
                        ErrorBanner(
                            message = projectsState.message,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                    else -> {
                        val rowState = rememberLazyListState()
                        val snapFling = rememberSnapFlingBehavior(rowState)
                        LazyRow(
                            state = rowState,
                            flingBehavior = snapFling,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            itemsIndexed(projects, key = { _, item -> item.id }) { idx, project ->
                                val tilt = if (idx % 2 == 0) -2.2f else 2f
                                ProjectCarouselCard(
                                    project = project,
                                    tiltDeg = tilt,
                                    onContinue = { onOpenProject(project) }
                                )
                            }
                            item(key = "add_project_card") {
                                NeoCard(
                                    modifier = Modifier
                                        .width(196.dp)
                                        .rotate(1.5f)
                                        .testTag("create_project_carousel_card"),
                                    backgroundColor = colors.card,
                                    onClick = onOpenCreateProject
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(colors.amber)
                                            .border(3.dp, colors.ink, RoundedCornerShape(16.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = "New project",
                                            tint = colors.onAccent,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                    Spacer(Modifier.height(12.dp))
                                    Text(
                                        text = if (projects.isEmpty()) "Start first project" else "Add project",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = colors.ink
                                    )
                                    Text(
                                        text = "Track progress, stack apps & auto-drafts",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.mute
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 8. Originals 2-Column Grid (BOTH fully unlocked — no paywall/lock!)
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Originals",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.ink
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    NeoFoilCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("handoff_bridge_card"),
                        onClick = onOpenHandoffBridge
                    ) {
                        Text(
                            text = "NEXORA ORIGINAL",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            ),
                            color = colors.goldLabel
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Handoff Bridge",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.ink
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Design becomes dev specs and code.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mute
                        )
                        Spacer(Modifier.height(12.dp))
                        NeoButton(
                            text = "Open",
                            onClick = onOpenHandoffBridge,
                            containerColor = colors.amber,
                            shadowOffset = 2.dp,
                            testTag = "open_handoff_button"
                        )
                    }

                    NeoCard(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("decision_log_card"),
                        onClick = onOpenDecisionLog
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LockOpen,
                                contentDescription = "Unlocked",
                                tint = colors.mint,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "ALL ACCESS",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                ),
                                color = colors.mint
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Decision Log",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.ink
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (decisionCount == 0) {
                                "Records why choices were made."
                            } else {
                                "$decisionCount decisions logged."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mute
                        )
                        Spacer(Modifier.height(12.dp))
                        NeoButton(
                            text = "Open",
                            onClick = onOpenDecisionLog,
                            containerColor = colors.mint,
                            shadowOffset = 2.dp,
                            testTag = "open_decision_log_button"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyTaskRow(
    task: DailyTask,
    isCalmMode: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onFocus: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = NexoraThemeTokens.colors
    val boxScale by animateFloatAsState(
        targetValue = if (task.completed) 1.12f else 1f,
        animationSpec = if (isCalmMode) tween(0) else spring(dampingRatio = 0.5f, stiffness = 360f),
        label = "check_scale"
    )
    val boxRot by animateFloatAsState(
        targetValue = if (task.completed) 6f else 0f,
        animationSpec = if (isCalmMode) tween(0) else spring(dampingRatio = 0.55f, stiffness = 300f),
        label = "check_rot"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onToggle),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .scale(boxScale)
                .rotate(boxRot)
                .clip(RoundedCornerShape(10.dp))
                .background(if (task.completed) colors.mint else Color.Transparent)
                .border(3.dp, colors.ink, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (task.completed) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Completed",
                    tint = colors.onAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Text(
            text = task.title,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = FontWeight.Medium,
                textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
            ),
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .alpha(if (task.completed) 0.5f else 1f)
        )
        if (!task.completed) {
            IconButton(onClick = onFocus) {
                Icon(
                    imageVector = Icons.Rounded.Timer,
                    contentDescription = "Focus on task",
                    tint = colors.coral,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        IconButton(onClick = onEdit) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = "Edit task",
                tint = colors.mute,
                modifier = Modifier.size(18.dp)
            )
        }
        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Remove task",
                tint = colors.mute,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun ProjectCarouselCard(
    project: ProjectItem,
    tiltDeg: Float,
    onContinue: () -> Unit
) {
    val colors = NexoraThemeTokens.colors
    val accent = colors.accentFor(AccentKey.fromRaw(project.accentKey))
    val progress = (project.progress.toInt()).coerceIn(0, 100)

    NeoCard(
        modifier = Modifier
            .width(208.dp)
            .rotate(tiltDeg)
            .testTag("project_card_${project.id}"),
        contentPadding = 16.dp
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(accent)
                .border(3.dp, colors.ink, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = project.initials.take(3),
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = colors.onAccent
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = project.title,
            style = MaterialTheme.typography.titleLarge,
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "edited ${formatRelativeTimestamp(project.updatedAt)}",
            style = MaterialTheme.typography.bodySmall,
            color = colors.mute
        )
        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(RoundedCornerShape(9.dp))
                .border(3.dp, colors.ink, RoundedCornerShape(9.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress / 100f)
                    .height(12.dp)
                    .background(accent)
            )
        }
        Spacer(Modifier.height(12.dp))
        NeoButton(
            text = "Continue",
            onClick = onContinue,
            containerColor = colors.amber,
            shadowOffset = 2.dp,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
