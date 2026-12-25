package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.StudioModelOption
import com.example.ui.components.NeoButton
import com.example.ui.components.NeoCard
import com.example.ui.theme.GoogleBlue
import com.example.ui.theme.GoogleGreen
import com.example.ui.theme.GoogleRed
import com.example.ui.theme.GoogleYellow
import com.example.ui.theme.NexoraThemeTokens
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.async
import kotlinx.coroutines.launch

data class ModelEvalResult(
    val model: StudioModelOption,
    val output: String = "",
    val latencyMs: Long = 0L,
    val isRunning: Boolean = false,
    val error: String? = null
)

data class CustomAgentProfile(
    val id: String,
    val name: String,
    val role: String,
    val model: StudioModelOption,
    val instructions: String,
    val tools: List<String>
)

enum class ForgeTaskStatus(val label: String, val color: Color) {
    NOT_STARTED("Queued", Color(0xFF60646C)),
    PLANNING("Planning", GoogleBlue),
    RUNNING("Running", GoogleYellow),
    COMPLETED("Done", GoogleGreen),
    FAILED("Failed", GoogleRed),
    CANCELLED("Cancelled", Color(0xFF8C929C))
}

data class ForgeWorkTask(
    val id: String,
    val title: String,
    val priority: String,
    val assignedAgent: String,
    val status: ForgeTaskStatus,
    val detail: String = ""
)

@Composable
fun ModelComparePanel(
    onRunSingleModel: suspend (StudioModelOption, String, String?) -> Result<Pair<String, Long>>,
    onNotify: (String) -> Unit
) {
    val colors = NexoraThemeTokens.colors
    val scope = rememberCoroutineScope()
    var prompt by remember { mutableStateOf("") }
    var isComparing by remember { mutableStateOf(false) }
    var selectedModels by remember {
        mutableStateOf(
            listOf(
                StudioModelOption.HYDROGEN,
                StudioModelOption.FLASH_38,
                StudioModelOption.FLASH_LITE
            )
        )
    }
    val results = remember { mutableStateListOf<ModelEvalResult>() }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        NeoCard(contentPadding = 14.dp) {
            Text(
                "Model Evaluation & Side-by-Side Compare",
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = colors.ink
            )
            Text(
                "Runs the exact same prompt in parallel against real connected models and measures actual latency and token estimate.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.mute
            )
            Spacer(Modifier.height(10.dp))

            // Toggleable model chips across all connected providers
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StudioModelOption.entries.forEach { option ->
                    val active = option in selectedModels
                    Box(
                        modifier = Modifier
                            .height(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) GoogleBlue.copy(alpha = 0.16f) else colors.bg)
                            .border(1.dp, if (active) GoogleBlue else colors.ink.copy(alpha = 0.1f), RoundedCornerShape(10.dp))
                            .clickable {
                                selectedModels = if (active && selectedModels.size > 1) {
                                    selectedModels - option
                                } else if (!active && selectedModels.size < 4) {
                                    selectedModels + option
                                } else selectedModels
                            }
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(option.shortName, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.ink)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                placeholder = { Text("Enter prompt to benchmark across ${selectedModels.size} models...") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )
            Spacer(Modifier.height(10.dp))
            NeoButton(
                text = if (isComparing) "Evaluating..." else "Run Parallel Compare",
                onClick = {
                    val clean = prompt.trim()
                    if (clean.isEmpty()) {
                        onNotify("Enter a prompt first.")
                        return@NeoButton
                    }
                    isComparing = true
                    results.clear()
                    selectedModels.forEach { results.add(ModelEvalResult(model = it, isRunning = true)) }
                    scope.launch {
                        val deferred = selectedModels.mapIndexed { idx, model ->
                            async {
                                val res = onRunSingleModel(model, clean, null)
                                idx to res
                            }
                        }
                        deferred.forEach { job ->
                            val (idx, res) = job.await()
                            if (idx in results.indices) {
                                res.onSuccess { (text, latency) ->
                                    results[idx] = results[idx].copy(
                                        output = text,
                                        latencyMs = latency,
                                        isRunning = false,
                                        error = null
                                    )
                                }.onFailure { err ->
                                    results[idx] = results[idx].copy(
                                        isRunning = false,
                                        error = err.message ?: "Request failed"
                                    )
                                }
                            }
                        }
                        isComparing = false
                    }
                },
                enabled = !isComparing,
                containerColor = GoogleBlue,
                contentColor = Color.White,
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = {
                    if (isComparing) CircularProgressIndicator(Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                    else Icon(Icons.Rounded.CompareArrows, null, modifier = Modifier.size(18.dp), tint = Color.White)
                }
            )
        }

        if (results.isNotEmpty()) {
            val fastestLatency = results
                .filter { !it.isRunning && it.error == null && it.latencyMs > 0L }
                .minOfOrNull { it.latencyMs }
            results.forEach { r ->
                val estTokens = (r.output.length / 4).coerceAtLeast(0)
                val isFastest = fastestLatency != null && !r.isRunning && r.error == null && r.latencyMs == fastestLatency
                NeoCard(
                    contentPadding = 14.dp,
                    borderColor = if (isFastest) GoogleGreen.copy(alpha = 0.6f) else colors.ink.copy(alpha = 0.12f),
                    borderWidth = 1.dp,
                    shadowOffset = 0.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(r.model.displayName, fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = colors.ink)
                                if (isFastest) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(GoogleGreen.copy(alpha = 0.16f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text("Fastest", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = GoogleGreen)
                                    }
                                }
                            }
                            Text(r.model.provider.displayName, fontSize = 10.sp, color = colors.mute)
                        }
                        if (r.isRunning) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = GoogleBlue)
                        } else if (r.error == null) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(GoogleGreen.copy(alpha = 0.14f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text("${r.latencyMs} ms · ~$estTokens tok", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = GoogleGreen, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (r.error != null) {
                        Text("Error: ${r.error}", fontSize = 12.sp, color = GoogleRed)
                    } else if (r.output.isNotBlank()) {
                        Text(r.output, style = MaterialTheme.typography.bodySmall, color = colors.ink)
                    } else if (r.isRunning) {
                        Text("Streaming inference...", fontSize = 11.sp, color = colors.mute)
                    }
                }
            }
        }
    }
}

@Composable
fun CustomAgentBuilderPanel(
    onRunSingleModel: suspend (StudioModelOption, String, String?) -> Result<Pair<String, Long>>,
    onNotify: (String) -> Unit
) {
    val colors = NexoraThemeTokens.colors
    val scope = rememberCoroutineScope()
    val agents = remember {
        mutableStateListOf(
            CustomAgentProfile(
                id = "a_arch",
                name = "Architect Agent",
                role = "System Design",
                model = StudioModelOption.HYDROGEN,
                instructions = "Produce concise Kotlin Clean Architecture specs with clear module boundaries.",
                tools = listOf("Project Files", "Diff", "Docs")
            ),
            CustomAgentProfile(
                id = "a_debug",
                name = "Debugging Agent",
                role = "Root Cause Analysis",
                model = StudioModelOption.FLASH_38,
                instructions = "Diagnose real compiler/runtime errors and propose minimal targeted fixes.",
                tools = listOf("Build Check", "Logs")
            )
        )
    }

    var name by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("") }
    var instructions by remember { mutableStateOf("") }
    var pickedModel by remember { mutableStateOf(StudioModelOption.HYDROGEN) }
    var testPrompt by remember { mutableStateOf("") }
    var testOutput by remember { mutableStateOf<String?>(null) }
    var testingAgentId by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        NeoCard(contentPadding = 14.dp) {
            Text("Custom Agent Builder", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = colors.ink)
            Text("Configure specialized agents with custom personas, model routing, and tool permissions.", style = MaterialTheme.typography.bodySmall, color = colors.mute)
            Spacer(Modifier.height(10.dp))
            // Quick starter persona presets
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    Triple("Security Auditor", "Security", "Review code for OWASP risks, auth leaks, input validation gaps, and unsafe defaults."),
                    Triple("Compose Architect", "UI / Compose", "Design accessible, adaptive Material 3 Jetpack Compose screens with clean state hoisting."),
                    Triple("QA Reviewer", "Quality", "List critical edge cases, regression risks, and focused unit tests before shipping.")
                ).forEach { (presetName, presetRole, presetInstr) ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(colors.bg)
                            .border(1.dp, colors.ink.copy(alpha = 0.12f), RoundedCornerShape(999.dp))
                            .clickable {
                                name = presetName
                                role = presetRole
                                instructions = presetInstr
                            }
                            .padding(horizontal = 11.dp, vertical = 6.dp)
                    ) {
                        Text(presetName, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = colors.ink)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Agent Name") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = role, onValueChange = { role = it }, label = { Text("Specialty") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = instructions, onValueChange = { instructions = it }, label = { Text("System Instructions") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StudioModelOption.entries.take(5).forEach { m ->
                    val sel = m == pickedModel
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (sel) GoogleBlue else colors.bg)
                            .clickable { pickedModel = m }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(m.shortName, fontSize = 11.sp, color = if (sel) Color.White else colors.ink)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            NeoButton(
                text = "Create Agent",
                onClick = {
                    if (name.isBlank()) {
                        onNotify("Give your agent a name.")
                        return@NeoButton
                    }
                    agents.add(
                        0,
                        CustomAgentProfile(
                            id = "a_${System.currentTimeMillis()}",
                            name = name.trim(),
                            role = role.trim().ifBlank { "Specialist" },
                            model = pickedModel,
                            instructions = instructions.trim().ifBlank { "Be precise, accurate, and concise." },
                            tools = listOf("Project Context", "Search")
                        )
                    )
                    name = ""
                    role = ""
                    instructions = ""
                    onNotify("Custom agent added")
                },
                containerColor = GoogleGreen,
                contentColor = Color.White,
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = { Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp), tint = Color.White) }
            )
        }

        OutlinedTextField(
            value = testPrompt,
            onValueChange = { testPrompt = it },
            placeholder = { Text("Optional test input for any agent below...") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        agents.forEach { agent ->
            NeoCard(contentPadding = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.SmartToy, null, tint = GoogleBlue, modifier = Modifier.size(20.dp))
                        Column {
                            Text(agent.name, fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = colors.ink)
                            Text("${agent.role} · ${agent.model.shortName}", fontSize = 10.sp, color = colors.mute)
                        }
                    }
                    Row {
                        IconButton(
                            onClick = {
                                testingAgentId = agent.id
                                scope.launch {
                                    val q = testPrompt.ifBlank { "Introduce yourself in 2 concise sentences and list how you help." }
                                    val res = onRunSingleModel(agent.model, q, agent.instructions)
                                    res.onSuccess { (txt, ms) ->
                                        testOutput = "[${agent.name} · ${ms}ms]\n$txt"
                                    }.onFailure { err ->
                                        testOutput = "[${agent.name} ERROR] ${err.message}"
                                    }
                                    testingAgentId = null
                                }
                            }
                        ) {
                            if (testingAgentId == agent.id) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                            else Icon(Icons.Rounded.PlayArrow, contentDescription = "Test agent", tint = GoogleGreen)
                        }
                        IconButton(onClick = { agents.remove(agent) }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Delete agent", tint = GoogleRed, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(agent.instructions, style = MaterialTheme.typography.bodySmall, color = colors.mute)
            }
        }

        if (testOutput != null) {
            NeoCard(contentPadding = 12.dp, backgroundColor = colors.bg) {
                Text(testOutput.orEmpty(), fontSize = 12.sp, color = colors.ink)
            }
        }
    }
}

@Composable
fun ForgeTaskCenterPanel(onNotify: (String) -> Unit) {
    val colors = NexoraThemeTokens.colors
    val tasks = remember {
        mutableStateListOf(
            ForgeWorkTask("t1", "Audit Gradle & Manifest config", "High", "Android Agent", ForgeTaskStatus.PLANNING, "Validate SDK versions and permissions"),
            ForgeWorkTask("t2", "Refine obsidian liquid glass navigation", "High", "UI Agent", ForgeTaskStatus.COMPLETED, "Verified smooth flowing spectrum glass"),
            ForgeWorkTask("t3", "Benchmark Gemini vs Flash Lite latency", "Medium", "Research Agent", ForgeTaskStatus.PLANNING, "Run parallel compare on 3 prompts")
        )
    }
    var newTitle by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("All") }

    val visibleTasks = tasks.filter { task ->
        when (statusFilter) {
            "Active" -> task.status != ForgeTaskStatus.COMPLETED && task.status != ForgeTaskStatus.CANCELLED
            "Done" -> task.status == ForgeTaskStatus.COMPLETED
            else -> true
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        NeoCard(contentPadding = 14.dp) {
            Text("Task Execution Center", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = colors.ink)
            Text("Track structured engineering tasks across Planning, Running, and Completion states.", style = MaterialTheme.typography.bodySmall, color = colors.mute)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(value = newTitle, onValueChange = { newTitle = it }, placeholder = { Text("New task title...") }, singleLine = true, modifier = Modifier.weight(1f))
                NeoButton(
                    text = "Add",
                    onClick = {
                        if (newTitle.isNotBlank()) {
                            tasks.add(0, ForgeWorkTask("t_${System.currentTimeMillis()}", newTitle.trim(), "Medium", "Architect Agent", ForgeTaskStatus.NOT_STARTED))
                            newTitle = ""
                            onNotify("Task added to queue")
                        }
                    },
                    containerColor = GoogleBlue,
                    contentColor = Color.White
                )
            }
        }

        // Linear-style status filter pills
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("All", "Active", "Done").forEach { filter ->
                val selected = statusFilter == filter
                Box(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (selected) colors.ink else colors.card)
                        .border(1.dp, if (selected) colors.ink else colors.ink.copy(alpha = 0.12f), RoundedCornerShape(999.dp))
                        .clickable { statusFilter = filter }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(filter, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = if (selected) colors.card else colors.mute)
                }
            }
        }

        visibleTasks.forEach { task ->
            val idx = tasks.indexOfFirst { it.id == task.id }
            val priorityColor = when (task.priority.lowercase()) {
                "high" -> GoogleRed
                "medium" -> GoogleYellow
                else -> colors.mute
            }
            NeoCard(contentPadding = 12.dp, borderWidth = 1.dp, shadowOffset = 0.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .border(2.dp, task.status.color, CircleShape)
                                .background(
                                    if (task.status == ForgeTaskStatus.COMPLETED) task.status.color else Color.Transparent
                                )
                        )
                        Column {
                            Text(task.title, fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = colors.ink)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(task.assignedAgent, fontSize = 10.sp, color = colors.mute)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(priorityColor.copy(alpha = 0.14f))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text(task.priority, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = priorityColor)
                                }
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(task.status.color.copy(alpha = 0.14f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(task.status.label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = task.status.color)
                    }
                }
                if (task.detail.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(task.detail, style = MaterialTheme.typography.bodySmall, color = colors.mute)
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = {
                            if (idx >= 0) {
                                val next = when (task.status) {
                                    ForgeTaskStatus.NOT_STARTED -> ForgeTaskStatus.PLANNING
                                    ForgeTaskStatus.PLANNING -> ForgeTaskStatus.RUNNING
                                    ForgeTaskStatus.RUNNING -> ForgeTaskStatus.COMPLETED
                                    ForgeTaskStatus.FAILED -> ForgeTaskStatus.RUNNING
                                    ForgeTaskStatus.CANCELLED -> ForgeTaskStatus.NOT_STARTED
                                    ForgeTaskStatus.COMPLETED -> ForgeTaskStatus.COMPLETED
                                }
                                tasks[idx] = task.copy(status = next)
                            }
                        }
                    ) { Text("Advance") }
                    TextButton(onClick = { if (idx >= 0) tasks[idx] = task.copy(status = ForgeTaskStatus.CANCELLED) }) {
                        Text("Cancel", color = GoogleRed)
                    }
                }
            }
        }
    }
}
