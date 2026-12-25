package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PrecisionManufacturing
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.StudioModelOption
import com.example.ui.components.NeoButton
import com.example.ui.components.NeoCard
import com.example.ui.components.NexoraHeader
import com.example.ui.theme.GoogleBlue
import com.example.ui.theme.GoogleGreen
import com.example.ui.theme.GoogleRed
import com.example.ui.theme.GoogleYellow
import com.example.ui.theme.NexoraThemeTokens
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.StudioElectricBlue
import com.example.ui.theme.StudioIndigo
import com.example.ui.theme.StudioPeriwinkle

data class HubModelCard(
    val name: String,
    val category: String,
    val description: String,
    val modalities: String,
    val status: String, // "LIVE" | "VOICE" | "API REQ" | "RESEARCH"
    val linkedModel: StudioModelOption? = null,
    val docUrl: String? = null
)

private data class ResearchNote(
    val id: String,
    val title: String,
    val tag: String,
    val content: String
)

private val hubCatalog = listOf(
    HubModelCard("Gemini 4 Hydrogen", "Frontier", "Flagship reasoning, coding & multimodal synthesis in NEXORA Studio.", "Text · Image · Audio · Code", "LIVE", StudioModelOption.HYDROGEN, "https://deepmind.google/technologies/gemini/"),
    HubModelCard("Gemini Helium", "Frontier", "Deep multi-step reasoning tuned for architecture & debugging.", "Text · Code · Reasoning", "LIVE", StudioModelOption.HELIUM, "https://ai.google.dev/gemini-api/docs"),
    HubModelCard("Gemini 3.8 Flash", "Frontier", "Low-latency high-throughput multimodal model with search grounding.", "Text · Image · Search", "LIVE", StudioModelOption.FLASH_38, "https://ai.google.dev/gemini-api/docs"),
    HubModelCard("Gemini 3.5 Flash Lite", "Frontier", "Ultra-fast compact model ideal for quick iteration & summaries.", "Text · Code", "LIVE", StudioModelOption.FLASH_LITE, "https://ai.google.dev/gemini-api/docs"),
    HubModelCard("Nano Banana / Imagen", "Image", "Image understanding & visual prompt workflows. Full generation requires Imagen API.", "Text ↔ Image", "API REQ", null, "https://deepmind.google/technologies/imagen-3/"),
    HubModelCard("Veo", "Video", "Text-to-video and image-to-video generation model documentation.", "Text · Image → Video", "API REQ", null, "https://deepmind.google/technologies/veo/"),
    HubModelCard("Gemini Audio & Live Voice", "Audio", "Hands-free speech recognition, live waveform visualizer, TTS & Gemini summarization.", "Speech ↔ Text · Audio", "VOICE", null, "https://ai.google.dev/gemini-api/docs/live"),
    HubModelCard("Lyria", "Music", "Text-to-music & instrumental generation research overview.", "Text → Music", "RESEARCH", null, "https://deepmind.google/discover/blog/"),
    HubModelCard("Genie", "Worlds", "Interactive world model research for scene simulation.", "Prompt · Image → World", "RESEARCH", null, "https://deepmind.google/discover/blog/"),
    HubModelCard("Gemini Robotics", "Robotics", "Simulator-first multimodal perception and task planning. Physical hardware locked.", "Vision · Language → Action", "RESEARCH", null, "https://deepmind.google/technologies/gemini-robotics/"),
    HubModelCard("Gemma", "Open Models", "Open-weight model family for local, edge, and hosted deployment.", "Text · Vision", "RESEARCH", null, "https://ai.google.dev/gemma"),
    HubModelCard("AlphaFold 3", "Science", "Biomolecular structure prediction for proteins, DNA & ligands.", "Sequence → 3D Structure", "RESEARCH", null, "https://alphafoldserver.com/"),
    HubModelCard("AlphaGenome", "Science", "Long-range DNA sequence modeling and variant effect research.", "DNA → Regulation", "RESEARCH", null, "https://deepmind.google/science/"),
    HubModelCard("WeatherNext", "Science", "Global medium-range atmospheric forecasting research.", "Grid Telemetry → Forecast", "RESEARCH", null, "https://deepmind.google/science/"),
    HubModelCard("AlphaEarth", "Science", "Planetary satellite embedding & environmental observation.", "Earth Observation → Map", "RESEARCH", null, "https://deepmind.google/science/"),
    HubModelCard("AlphaEvolve", "Science", "Evolutionary coding agent for algorithmic discovery.", "Code · Eval → Algorithm", "RESEARCH", null, "https://deepmind.google/science/"),
    HubModelCard("SIMA & AlphaGo", "Science", "Generalist interactive environment agents and strategic search.", "Environment → Policy", "RESEARCH", null, "https://deepmind.google/science/")
)

@Composable
fun DeepMindHubScreen(
    isDarkMode: Boolean,
    isCalmMode: Boolean,
    accessBadgeText: String,
    onToggleLamp: () -> Unit,
    onToggleCalm: () -> Unit,
    onOpenModelInLab: (StudioModelOption) -> Unit,
    onRunSingleModel: suspend (StudioModelOption, String, String?) -> Result<Pair<String, Long>>,
    onNotify: (String) -> Unit
) {
    val colors = NexoraThemeTokens.colors
    val uriHandler = LocalUriHandler.current
    var subTab by remember { mutableStateOf("Catalog") }
    var selectedCategory by remember { mutableStateOf("All") }
    var selectedStatus by remember { mutableStateOf("All") }
    var selectedNoteTag by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }

    val categories = remember {
        listOf("All", "Frontier", "Image", "Video", "Audio", "Music", "Worlds", "Robotics", "Open Models", "Science")
    }
    val statusFilters = remember { listOf("All", "LIVE", "VOICE", "API REQ", "RESEARCH") }

    val filteredModels = remember(selectedCategory, selectedStatus, searchQuery) {
        hubCatalog.filter { card ->
            val catOk = selectedCategory == "All" || card.category == selectedCategory
            val statusOk = selectedStatus == "All" || card.status == selectedStatus
            val qOk = searchQuery.isBlank() ||
                card.name.contains(searchQuery, ignoreCase = true) ||
                card.description.contains(searchQuery, ignoreCase = true)
            catOk && statusOk && qOk
        }
    }

    val notes = remember {
        mutableStateListOf(
            ResearchNote("n1", "Gemini Multi-Agent Pattern", "Architecture", "Use Hydrogen as Architect, Flash as fast Critic, and synthesize final plan in one pass."),
            ResearchNote("n2", "AlphaFold 3 Reference", "Science", "Distinguish peer-reviewed benchmarks from experimental model interpretations.")
        )
    }
    var noteTitle by remember { mutableStateOf("") }
    var noteBody by remember { mutableStateOf("") }
    val filteredNotes = notes.filter { selectedNoteTag == "All" || it.tag == selectedNoteTag }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            NexoraHeader(isDarkMode, isCalmMode, accessBadgeText, onToggleLamp, onToggleCalm)
        }

        // Sub-tab switcher: Catalog | Live Voice | Library
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.card)
                    .border(1.dp, colors.ink.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("Catalog", "Live Voice", "Library").forEach { tabName ->
                    val sel = subTab == tabName
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) colors.ink else Color.Transparent)
                            .clickable { subTab = tabName },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            tabName,
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = if (sel) colors.card else colors.mute
                        )
                    }
                }
            }
        }

        if (subTab == "Live Voice") {
            item {
                LiveVoiceStudioPanel(
                    onRunSingleModel = onRunSingleModel,
                    onNotify = onNotify
                )
            }
        } else if (subTab == "Library") {
            item {
                NeoCard(contentPadding = 14.dp) {
                    Text("Research & Experiment Library", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = colors.ink)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = noteTitle, onValueChange = { noteTitle = it }, label = { Text("Note / Experiment Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(value = noteBody, onValueChange = { noteBody = it }, label = { Text("Findings, citations, or prompt config") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    NeoButton(
                        text = "Save Note",
                        onClick = {
                            if (noteTitle.isNotBlank()) {
                                notes.add(0, ResearchNote("n_${System.currentTimeMillis()}", noteTitle.trim(), "Experiment", noteBody.trim()))
                                noteTitle = ""
                                noteBody = ""
                                onNotify("Saved to Research Library")
                            }
                        },
                        containerColor = GoogleBlue,
                        contentColor = Color.White,
                        modifier = Modifier.fillMaxWidth(),
                        leadingIcon = { Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp), tint = Color.White) }
                    )
                }
            }
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("All", "Architecture", "Science", "Experiment").forEach { tag ->
                        val sel = tag == selectedNoteTag
                        Box(
                            modifier = Modifier
                                .height(34.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (sel) colors.ink else colors.card)
                                .border(1.dp, if (sel) colors.ink else colors.ink.copy(alpha = 0.12f), RoundedCornerShape(999.dp))
                                .clickable { selectedNoteTag = tag }
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(tag, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = if (sel) colors.card else colors.mute)
                        }
                    }
                }
            }
            items(filteredNotes, key = { it.id }) { note ->
                NeoCard(contentPadding = 14.dp, borderWidth = 1.dp, shadowOffset = 0.dp) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.LibraryBooks, null, tint = GoogleGreen, modifier = Modifier.size(18.dp))
                            Column {
                                Text(note.title, fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = colors.ink)
                                Text(note.tag, fontSize = 10.sp, color = colors.mute)
                            }
                        }
                        IconButton(onClick = { notes.remove(note) }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Delete note", tint = GoogleRed, modifier = Modifier.size(18.dp))
                        }
                    }
                    if (note.content.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(note.content, style = MaterialTheme.typography.bodySmall, color = colors.ink)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Text(
                            text = "Ask in Studio →",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = StudioPeriwinkle,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onNotify("Opened ${note.title} in Studio")
                                    onOpenModelInLab(StudioModelOption.HYDROGEN)
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        } else {
            // Obsidian Discovery Stats Strip + Spotlight Card
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.card)
                            .border(1.dp, colors.ink.copy(alpha = 0.1f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${hubCatalog.size} Models  ·  12 Free APIs  ·  ${hubCatalog.count { it.status == "LIVE" }} Live",
                            fontFamily = SpaceGroteskFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.ink
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(GoogleGreen.copy(alpha = 0.14f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text("ONLINE", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = GoogleGreen)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(colors.card)
                            .border(1.dp, StudioPeriwinkle.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                            .drawBehind {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        listOf(StudioIndigo.copy(alpha = if (colors.isDark) 0.28f else 0.14f), Color.Transparent),
                                        center = Offset(size.width * 0.85f, size.height * 0.2f),
                                        radius = size.width * 0.55f
                                    ),
                                    radius = size.width * 0.55f,
                                    center = Offset(size.width * 0.85f, size.height * 0.2f)
                                )
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        listOf(StudioElectricBlue.copy(alpha = if (colors.isDark) 0.2f else 0.1f), Color.Transparent),
                                        center = Offset(size.width * 0.15f, size.height * 0.9f),
                                        radius = size.width * 0.45f
                                    ),
                                    radius = size.width * 0.45f,
                                    center = Offset(size.width * 0.15f, size.height * 0.9f)
                                )
                            }
                            .clickable { onOpenModelInLab(StudioModelOption.HYDROGEN) }
                            .padding(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("SPOTLIGHT · FRONTIER", fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, color = StudioPeriwinkle)
                            Text("Gemini 4 Hydrogen", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = colors.ink)
                            Text(
                                "Flagship multimodal reasoning, architecture synthesis, and fast code generation.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mute
                            )
                            Spacer(Modifier.height(4.dp))
                            Text("Launch in Studio →", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = StudioPeriwinkle)
                        }
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search models & science...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        statusFilters.forEach { st ->
                            val sel = st == selectedStatus
                            Box(
                                modifier = Modifier
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (sel) colors.ink else colors.card)
                                    .border(1.dp, if (sel) colors.ink else colors.ink.copy(alpha = 0.1f), RoundedCornerShape(999.dp))
                                    .clickable { selectedStatus = st }
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(st, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = if (sel) colors.card else colors.mute)
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        categories.forEach { cat ->
                            val sel = cat == selectedCategory
                            Box(
                                modifier = Modifier
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (sel) StudioIndigo.copy(alpha = 0.2f) else colors.card)
                                    .border(1.dp, if (sel) StudioPeriwinkle else colors.ink.copy(alpha = 0.1f), RoundedCornerShape(10.dp))
                                    .clickable { selectedCategory = cat }
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(cat, fontSize = 11.5.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium, color = colors.ink)
                            }
                        }
                    }
                }
            }
            items(filteredModels, key = { it.name }) { card ->
                val statusColor = when (card.status) {
                    "LIVE" -> GoogleGreen
                    "VOICE" -> GoogleBlue
                    "API REQ" -> GoogleYellow
                    else -> colors.mute
                }
                val catIcon: ImageVector = when (card.category) {
                    "Frontier" -> Icons.Rounded.AutoAwesome
                    "Image" -> Icons.Rounded.Image
                    "Video" -> Icons.Rounded.Videocam
                    "Audio" -> Icons.Rounded.GraphicEq
                    "Music" -> Icons.Rounded.MusicNote
                    "Worlds" -> Icons.Rounded.Public
                    "Robotics" -> Icons.Rounded.PrecisionManufacturing
                    "Open Models" -> Icons.Rounded.Memory
                    else -> Icons.Rounded.Science
                }

                NeoCard(
                    contentPadding = 14.dp,
                    borderWidth = 1.dp,
                    shadowOffset = 0.dp,
                    onClick = {
                        when {
                            card.linkedModel != null -> onOpenModelInLab(card.linkedModel)
                            card.status == "VOICE" -> subTab = "Live Voice"
                            card.docUrl != null -> runCatching { uriHandler.openUri(card.docUrl) }
                        }
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(statusColor.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(catIcon, null, tint = statusColor, modifier = Modifier.size(20.dp))
                            }
                            Column {
                                Text(card.name, fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = colors.ink)
                                Text(card.category, fontSize = 10.sp, color = colors.mute)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(statusColor.copy(alpha = 0.14f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(card.status, fontFamily = SpaceGroteskFontFamily, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = statusColor)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(card.description, style = MaterialTheme.typography.bodySmall, color = colors.ink)
                    Spacer(Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(card.modalities, fontSize = 10.5.sp, color = colors.mute)
                        if (card.linkedModel != null) {
                            Text("Open in Studio →", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = StudioPeriwinkle)
                        } else if (card.status == "VOICE") {
                            Text("Launch Voice →", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = StudioPeriwinkle)
                        } else if (card.docUrl != null) {
                            Icon(Icons.Outlined.OpenInNew, null, tint = colors.mute, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }
    }
}
