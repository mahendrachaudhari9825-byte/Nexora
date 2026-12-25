package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.TabletAndroid
import androidx.compose.material.icons.rounded.ViewQuilt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import com.example.ui.theme.StudioElectricBlue
import com.example.ui.theme.StudioIndigo
import com.example.ui.theme.StudioPeriwinkle
import com.example.ui.theme.StudioEmerald
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.core.shareTextContent
import com.example.data.workshop.AndroidWorkspaceManager
import com.example.data.workshop.GradleAuditResult
import com.example.data.workshop.WorkshopFileNode
import com.example.data.workshop.WorkshopProjectMeta
import com.example.ui.components.NeoButton
import com.example.ui.components.NexoraHeader
import com.example.ui.components.highlightSourceCode
import com.example.ui.theme.GoogleBlue
import com.example.ui.theme.GoogleGreen
import com.example.ui.theme.GoogleRed
import com.example.ui.theme.GoogleYellow
import com.example.ui.theme.NexoraThemeTokens
import com.example.ui.theme.RefBrandCoral
import com.example.ui.theme.RefHairlineDark
import com.example.ui.theme.RefHairlineLight
import com.example.ui.theme.SpaceGroteskFontFamily

private enum class CraftMode(val label: String) {
    VIBE("Vibe Studio"),
    WORKSHOP("Workshop")
}

private enum class VibeTool(val label: String) {
    PREVIEW("Preview"),
    DESIGN("Design"),
    ANNOTATE("Annotate"),
    CODE("Code")
}

private enum class PreviewDevice(val label: String) {
    PHONE("Phone"),
    TABLET("Tablet")
}

private enum class WorkshopPane(val label: String) {
    EDITOR("Editor"),
    FILES("Files"),
    GRADLE("Gradle"),
    DIFF("Diff")
}

private data class VibeUiState(
    val accentColor: Color = StudioIndigo,
    val cornerRadiusDp: Float = 20f,
    val paddingDp: Float = 20f,
    val darkPreview: Boolean = true,
    val headline: String = "Studio Preview",
    val subtitle: String = "Minimal workspace preview with live design controls.",
    val ctaLabel: String = "Launch Flow"
)

private data class AnnotationStroke(val points: List<Offset>, val color: Color)

@Composable
fun CraftStudioScreen(
    isDarkMode: Boolean,
    isCalmMode: Boolean,
    accessBadgeText: String,
    workspaceManager: AndroidWorkspaceManager,
    isAiStreaming: Boolean,
    onToggleLamp: () -> Unit,
    onToggleCalm: () -> Unit,
    onGenerateVibeCode: (String, (String) -> Unit) -> Unit,
    onNotify: (String) -> Unit
) {
    val colors = NexoraThemeTokens.colors
    val hairline = if (colors.isDark) RefHairlineDark else RefHairlineLight
    val context = LocalContext.current

    var mode by remember { mutableStateOf(CraftMode.VIBE) }
    var projects by remember { mutableStateOf(workspaceManager.listProjects()) }
    var activeProject by remember { mutableStateOf(projects.firstOrNull()) }

    fun refreshProjects(selectId: String? = null) {
        val list = workspaceManager.listProjects()
        projects = list
        activeProject = if (selectId != null) {
            list.firstOrNull { it.id == selectId } ?: list.firstOrNull()
        } else {
            list.firstOrNull { it.id == activeProject?.id } ?: list.firstOrNull()
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            NexoraHeader(isDarkMode, isCalmMode, accessBadgeText, onToggleLamp, onToggleCalm)
        }

        // Extra-minimal page header + segmented switch
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text(
                            text = if (mode == CraftMode.VIBE) "Craft Studio" else "Android Workshop",
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp,
                            letterSpacing = (-0.5).sp,
                            color = colors.ink
                        )
                        Text(
                            text = if (mode == CraftMode.VIBE) {
                                "Design, annotate, and export Compose UI"
                            } else {
                                "${projects.size} local project${if (projects.size == 1) "" else "s"} · Live Gradle workspace"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mute
                        )
                    }
                    if (activeProject != null) {
                        Text(
                            text = activeProject?.language.orEmpty(),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = RefBrandCoral,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(RefBrandCoral.copy(alpha = if (colors.isDark) 0.16f else 0.10f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                // Hairline mode switcher
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.card)
                        .border(1.dp, hairline, RoundedCornerShape(14.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CraftMode.entries.forEach { target ->
                        val selected = mode == target
                        val bg by animateColorAsState(
                            if (selected) colors.ink else Color.Transparent,
                            label = "craft_mode_bg"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(bg)
                                .testTag("craft_mode_${target.name.lowercase()}")
                                .clickable { mode = target },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Icon(
                                    imageVector = if (target == CraftMode.VIBE) Icons.Rounded.ViewQuilt else Icons.Rounded.Build,
                                    contentDescription = null,
                                    tint = if (selected) colors.card else colors.mute,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = target.label,
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.5.sp,
                                    color = if (selected) colors.card else colors.mute
                                )
                            }
                        }
                    }
                }
            }
        }

        if (mode == CraftMode.VIBE) {
            item {
                VibeCanvasSection(
                    isDarkMode = isDarkMode,
                    isAiStreaming = isAiStreaming,
                    activeProject = activeProject,
                    workspaceManager = workspaceManager,
                    onGenerateVibeCode = onGenerateVibeCode,
                    onOpenInWorkshop = {
                        refreshProjects()
                        mode = CraftMode.WORKSHOP
                    },
                    onNotify = onNotify
                )
            }
        } else {
            item {
                AndroidWorkshopSection(
                    projects = projects,
                    activeProject = activeProject,
                    workspaceManager = workspaceManager,
                    onSelectProject = { activeProject = it },
                    onProjectsChanged = { refreshProjects(it) },
                    onShareZip = { file ->
                        runCatching {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "application/zip"
                                putExtra(Intent.EXTRA_SUBJECT, "${activeProject?.name ?: "NEXORA"} Android Project ZIP")
                                val uri = runCatching {
                                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                }.getOrNull()
                                if (uri != null) {
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                } else {
                                    putExtra(Intent.EXTRA_TEXT, "Project ZIP saved at: ${file.absolutePath} (${file.length()} bytes)")
                                    type = "text/plain"
                                }
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Export Android Project"))
                        }.onFailure {
                            onNotify("ZIP created: ${file.name} (${file.length() / 1024} KB)")
                        }
                    },
                    onNotify = onNotify
                )
            }
        }
    }
}

@Composable
private fun VibeCanvasSection(
    isDarkMode: Boolean,
    isAiStreaming: Boolean,
    activeProject: WorkshopProjectMeta?,
    workspaceManager: AndroidWorkspaceManager,
    onGenerateVibeCode: (String, (String) -> Unit) -> Unit,
    onOpenInWorkshop: () -> Unit,
    onNotify: (String) -> Unit
) {
    val colors = NexoraThemeTokens.colors
    val hairline = if (colors.isDark) RefHairlineDark else RefHairlineLight
    val context = LocalContext.current

    var tool by remember { mutableStateOf(VibeTool.PREVIEW) }
    var device by remember { mutableStateOf(PreviewDevice.PHONE) }
    var vibeState by remember { mutableStateOf(VibeUiState(darkPreview = isDarkMode)) }
    var prompt by remember { mutableStateOf("") }
    var aiReply by remember { mutableStateOf("") }
    var tapCounter by remember { mutableIntStateOf(0) }

    val strokes = remember { mutableStateListOf<AnnotationStroke>() }
    var activeStrokePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    val accentPalette = listOf(StudioIndigo, StudioPeriwinkle, StudioElectricBlue, StudioEmerald, Color(0xFFE5B567), Color(0xFFEF6B73))

    fun generatedComposeSource(): String {
        val hex = String.format("%06X", 0xFFFFFF and vibeState.accentColor.toArgb())
        return """
            package ${activeProject?.packageName ?: "com.example.vibestudio"}

            import androidx.compose.foundation.layout.Arrangement
            import androidx.compose.foundation.layout.Column
            import androidx.compose.foundation.layout.fillMaxSize
            import androidx.compose.foundation.layout.fillMaxWidth
            import androidx.compose.foundation.layout.padding
            import androidx.compose.foundation.shape.RoundedCornerShape
            import androidx.compose.material3.Button
            import androidx.compose.material3.ButtonDefaults
            import androidx.compose.material3.MaterialTheme
            import androidx.compose.material3.Surface
            import androidx.compose.material3.Text
            import androidx.compose.runtime.Composable
            import androidx.compose.runtime.getValue
            import androidx.compose.runtime.mutableIntStateOf
            import androidx.compose.runtime.remember
            import androidx.compose.runtime.setValue
            import androidx.compose.ui.Modifier
            import androidx.compose.ui.graphics.Color
            import androidx.compose.ui.unit.dp

            @Composable
            fun VibePreviewScreen() {
                var count by remember { mutableIntStateOf(0) }
                val accent = Color(0xFF$hex)
                Surface(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier.padding(${vibeState.paddingDp.toInt()}.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text("${vibeState.headline}", style = MaterialTheme.typography.headlineMedium)
                        Text("${vibeState.subtitle}", style = MaterialTheme.typography.bodyMedium)
                        Button(
                            onClick = { count++ },
                            shape = RoundedCornerShape(${vibeState.cornerRadiusDp.toInt()}.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("${vibeState.ctaLabel} (${'$'}count)")
                        }
                    }
                }
            }
        """.trimIndent()
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Minimal tool strip + device toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                VibeTool.entries.forEach { item ->
                    val selected = tool == item
                    val icon = when (item) {
                        VibeTool.PREVIEW -> Icons.Rounded.PhoneAndroid
                        VibeTool.DESIGN -> Icons.Rounded.Palette
                        VibeTool.ANNOTATE -> Icons.Outlined.Brush
                        VibeTool.CODE -> Icons.Outlined.Code
                    }
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(38.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (selected) colors.ink else colors.card)
                            .border(1.dp, if (selected) colors.ink else hairline, RoundedCornerShape(999.dp))
                            .clickable { tool = item }
                            .padding(horizontal = 12.dp)
                            .testTag("vibe_tool_${item.name.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(icon, contentDescription = null, tint = if (selected) colors.card else colors.mute, modifier = Modifier.size(14.dp))
                        Text(
                            item.label,
                            fontFamily = SpaceGroteskFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (selected) colors.card else colors.ink
                        )
                    }
                }
            }
            Row {
                IconButton(
                    onClick = { vibeState = vibeState.copy(darkPreview = !vibeState.darkPreview) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        if (vibeState.darkPreview) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = "Toggle preview theme",
                        tint = colors.ink,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = { device = if (device == PreviewDevice.PHONE) PreviewDevice.TABLET else PreviewDevice.PHONE },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        if (device == PreviewDevice.PHONE) Icons.Rounded.Smartphone else Icons.Rounded.TabletAndroid,
                        contentDescription = "Toggle device frame",
                        tint = colors.ink,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Main preview / code card
        if (tool == VibeTool.CODE) {
            val code = generatedComposeSource()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.card)
                    .border(1.dp, hairline, RoundedCornerShape(20.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "VibePreviewScreen.kt",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.ink
                    )
                    IconButton(onClick = {
                        shareTextContent(context, code, "VibePreviewScreen.kt")
                    }) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = "Share code", tint = colors.ink, modifier = Modifier.size(17.dp))
                    }
                }
                HorizontalDivider(color = hairline)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (colors.isDark) Color(0xFF0F0F13) else Color(0xFFF6F7FA))
                        .horizontalScroll(rememberScrollState())
                        .padding(12.dp)
                ) {
                    Text(
                        text = highlightSourceCode(code, "kt", colors.isDark),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 17.sp
                    )
                }
                NeoButton(
                    text = "Save to Workshop Project",
                    onClick = {
                        val proj = activeProject
                        if (proj != null) {
                            val pkgPath = proj.packageName.replace('.', '/')
                            val ok = workspaceManager.writeFile(
                                proj.id,
                                "app/src/main/kotlin/$pkgPath/VibePreviewScreen.kt",
                                code
                            )
                            if (ok) {
                                onNotify("Saved VibePreviewScreen.kt to ${proj.name}")
                                onOpenInWorkshop()
                            } else {
                                onNotify("Could not write file to workspace.")
                            }
                        } else {
                            onNotify("Create a Workshop project first.")
                        }
                    },
                    containerColor = colors.ink,
                    contentColor = colors.card,
                    shadowOffset = 0.dp,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "vibe_push_to_workshop_button"
                )
            }
        } else {
            val previewBg = if (vibeState.darkPreview) Color(0xFF121216) else Color(0xFFFFFFFF)
            val previewInk = if (vibeState.darkPreview) Color(0xFFF3F3F6) else Color(0xFF141418)
            val previewMute = if (vibeState.darkPreview) Color(0xFF9A9AA5) else Color(0xFF6B7280)
            val previewSurface = if (vibeState.darkPreview) Color(0xFF1A1A20) else Color(0xFFF4F4F8)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(colors.card)
                    .border(1.dp, hairline, RoundedCornerShape(22.dp))
                    .drawBehind {
                        val w = size.width
                        val h = size.height
                        val alpha = if (colors.isDark) 0.22f else 0.12f
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(StudioIndigo.copy(alpha = alpha), Color.Transparent),
                                center = Offset(w * 0.28f, h * 0.30f),
                                radius = w * 0.56f
                            ),
                            radius = w * 0.56f,
                            center = Offset(w * 0.28f, h * 0.30f)
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(StudioElectricBlue.copy(alpha = alpha * 0.85f), Color.Transparent),
                                center = Offset(w * 0.78f, h * 0.74f),
                                radius = w * 0.52f
                            ),
                            radius = w * 0.52f,
                            center = Offset(w * 0.78f, h * 0.74f)
                        )
                    }
                    .padding(vertical = 22.dp, horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                val frameModifier = if (device == PreviewDevice.PHONE) {
                    Modifier.widthIn(max = 310.dp).fillMaxWidth()
                } else {
                    Modifier.fillMaxWidth()
                }
                Box(
                    modifier = frameModifier
                        .clip(RoundedCornerShape(28.dp))
                        .background(previewBg)
                        .border(1.dp, if (vibeState.darkPreview) Color(0xFF2B2B34) else Color(0xFFE0E0E8), RoundedCornerShape(28.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vibeState.paddingDp.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Subtle status pill
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("9:41", fontFamily = SpaceGroteskFontFamily, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = previewMute)
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(vibeState.accentColor.copy(alpha = 0.14f))
                                    .padding(horizontal = 10.dp, vertical = 3.dp)
                            ) {
                                Text("LIVE", fontFamily = FontFamily.Monospace, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = vibeState.accentColor)
                            }
                        }

                        // Hero preview surface
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(vibeState.cornerRadiusDp.dp))
                                .background(previewSurface)
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(vibeState.accentColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                            Text(
                                vibeState.headline,
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp,
                                color = previewInk
                            )
                            Text(
                                vibeState.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = previewMute,
                                lineHeight = 18.sp
                            )
                        }

                        // Primary CTA interactive preview button
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(vibeState.cornerRadiusDp.dp))
                                .background(vibeState.accentColor)
                                .clickable { tapCounter++ },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (tapCounter == 0) vibeState.ctaLabel else "${vibeState.ctaLabel} · $tapCounter",
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = Color.White
                            )
                        }
                    }

                    // Freehand annotation overlay
                    if (tool == VibeTool.ANNOTATE || strokes.isNotEmpty()) {
                        Canvas(
                            modifier = Modifier
                                .matchParentSize()
                                .pointerInput(tool) {
                                    if (tool != VibeTool.ANNOTATE) return@pointerInput
                                    detectDragGestures(
                                        onDragStart = { start -> activeStrokePoints = listOf(start) },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            activeStrokePoints = activeStrokePoints + change.position
                                        },
                                        onDragEnd = {
                                            if (activeStrokePoints.size > 1) {
                                                strokes.add(AnnotationStroke(activeStrokePoints, RefBrandCoral))
                                            }
                                            activeStrokePoints = emptyList()
                                        }
                                    )
                                }
                        ) {
                            fun drawStroke(pts: List<Offset>, color: Color) {
                                if (pts.size < 2) return
                                val path = Path().apply {
                                    moveTo(pts.first().x, pts.first().y)
                                    for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
                                }
                                drawPath(
                                    path = path,
                                    color = color,
                                    style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            }
                            strokes.forEach { drawStroke(it.points, it.color) }
                            drawStroke(activeStrokePoints, RefBrandCoral)
                        }
                    }
                }
            }

            // Contextual Design Inspector
            if (tool == VibeTool.DESIGN) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.card)
                        .border(1.dp, hairline, RoundedCornerShape(18.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Accent", style = MaterialTheme.typography.labelMedium, color = colors.ink)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        accentPalette.forEach { swatch ->
                            val selected = vibeState.accentColor == swatch
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) colors.ink else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable { vibeState = vibeState.copy(accentColor = swatch) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = vibeState.headline,
                        onValueChange = { vibeState = vibeState.copy(headline = it) },
                        label = { Text("Headline") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = vibeState.ctaLabel,
                        onValueChange = { vibeState = vibeState.copy(ctaLabel = it) },
                        label = { Text("Button Label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Column {
                        Text("Corner Radius · ${vibeState.cornerRadiusDp.toInt()} dp", style = MaterialTheme.typography.labelSmall, color = colors.mute)
                        Slider(
                            value = vibeState.cornerRadiusDp,
                            onValueChange = { vibeState = vibeState.copy(cornerRadiusDp = it) },
                            valueRange = 6f..32f
                        )
                    }
                    Column {
                        Text("Padding · ${vibeState.paddingDp.toInt()} dp", style = MaterialTheme.typography.labelSmall, color = colors.mute)
                        Slider(
                            value = vibeState.paddingDp,
                            onValueChange = { vibeState = vibeState.copy(paddingDp = it) },
                            valueRange = 12f..32f
                        )
                    }
                }
            }

            if (tool == VibeTool.ANNOTATE) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (strokes.isEmpty()) "Draw directly on the preview frame." else "${strokes.size} annotation stroke${if (strokes.size == 1) "" else "s"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mute
                    )
                    Row {
                        TextButton(onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) }) { Text("Undo") }
                        TextButton(onClick = { strokes.clear() }) { Text("Clear") }
                    }
                }
            }
        }

        // Minimal AI refinement composer
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(colors.card)
                .border(1.dp, hairline, RoundedCornerShape(18.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    placeholder = { Text("Describe a UI tweak or Compose screen…", fontSize = 13.sp) },
                    maxLines = 3,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("vibe_prompt_input")
                )
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (prompt.isNotBlank() && !isAiStreaming) colors.ink else colors.bg)
                        .clickable(enabled = prompt.isNotBlank() && !isAiStreaming) {
                            val req = if (strokes.isNotEmpty()) {
                                "${prompt.trim()} (Note: ${strokes.size} visual markup annotation(s) added on the canvas.)"
                            } else prompt.trim()
                            prompt = ""
                            onGenerateVibeCode(req) { reply -> aiReply = reply }
                        }
                        .testTag("vibe_prompt_send"),
                    contentAlignment = Alignment.Center
                ) {
                    if (isAiStreaming) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = GoogleBlue)
                    } else {
                        Icon(
                            Icons.Rounded.Send,
                            contentDescription = "Send prompt",
                            tint = if (prompt.isNotBlank()) colors.card else colors.mute,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            if (aiReply.isNotBlank()) {
                HorizontalDivider(color = hairline)
                Text(
                    aiReply.take(700),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.ink,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

@Composable
private fun AndroidWorkshopSection(
    projects: List<WorkshopProjectMeta>,
    activeProject: WorkshopProjectMeta?,
    workspaceManager: AndroidWorkspaceManager,
    onSelectProject: (WorkshopProjectMeta) -> Unit,
    onProjectsChanged: (selectId: String?) -> Unit,
    onShareZip: (java.io.File) -> Unit,
    onNotify: (String) -> Unit
) {
    val colors = NexoraThemeTokens.colors
    val hairline = if (colors.isDark) RefHairlineDark else RefHairlineLight
    val context = LocalContext.current

    var pane by remember { mutableStateOf(WorkshopPane.EDITOR) }
    var fileTree by remember { mutableStateOf<List<WorkshopFileNode>>(emptyList()) }
    var openTabs by remember { mutableStateOf<List<String>>(emptyList()) }
    var activeFilePath by remember { mutableStateOf("") }
    var editorValue by remember { mutableStateOf(TextFieldValue("")) }
    var savedSnapshot by remember { mutableStateOf("") }
    val undoStack = remember { mutableStateListOf<String>() }
    val redoStack = remember { mutableStateListOf<String>() }

    var auditResult by remember { mutableStateOf<GradleAuditResult?>(null) }
    var gradleVersionTick by remember { mutableIntStateOf(0) }

    var showWizard by remember { mutableStateOf(false) }
    var showNewFileDialog by remember { mutableStateOf(false) }
    var newFilePath by remember { mutableStateOf("app/src/main/kotlin/NewScreen.kt") }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var newFolderPath by remember { mutableStateOf("app/src/main/kotlin/components") }
    var renameTarget by remember { mutableStateOf<String?>(null) }
    var renameValue by remember { mutableStateOf("") }
    var confirmDeleteProject by remember { mutableStateOf(false) }

    val dirty = activeFilePath.isNotBlank() && editorValue.text != savedSnapshot

    fun refreshTreeAndGradle() {
        val pid = activeProject?.id ?: return
        fileTree = workspaceManager.listFileTree(pid)
        gradleVersionTick++
    }

    fun openFile(relPath: String) {
        val pid = activeProject?.id ?: return
        val content = workspaceManager.readFile(pid, relPath)
        activeFilePath = relPath
        editorValue = TextFieldValue(content)
        savedSnapshot = content
        undoStack.clear()
        redoStack.clear()
        if (relPath !in openTabs) openTabs = openTabs + relPath
        pane = WorkshopPane.EDITOR
    }

    fun closeTab(relPath: String) {
        val remaining = openTabs.filterNot { it == relPath }
        openTabs = remaining
        if (activeFilePath == relPath) {
            val next = remaining.lastOrNull()
            if (next != null) {
                openFile(next)
            } else {
                activeFilePath = ""
                editorValue = TextFieldValue("")
                savedSnapshot = ""
            }
        }
    }

    fun saveActiveFile() {
        val pid = activeProject?.id ?: return
        if (activeFilePath.isBlank()) return
        val ok = workspaceManager.writeFile(pid, activeFilePath, editorValue.text)
        if (ok) {
            savedSnapshot = editorValue.text
            refreshTreeAndGradle()
            onNotify("Saved ${activeFilePath.substringAfterLast('/')}")
        } else {
            onNotify("Could not save file.")
        }
    }

    LaunchedEffect(activeProject?.id) {
        val pid = activeProject?.id ?: return@LaunchedEffect
        val tree = workspaceManager.listFileTree(pid)
        fileTree = tree
        auditResult = null
        val preferred = tree.firstOrNull { !it.isDirectory && it.name.startsWith("MainActivity.") }
            ?: tree.firstOrNull { !it.isDirectory && it.name == "build.gradle.kts" }
            ?: tree.firstOrNull { !it.isDirectory }
        if (preferred != null) {
            val text = workspaceManager.readFile(pid, preferred.relativePath)
            openTabs = listOf(preferred.relativePath)
            activeFilePath = preferred.relativePath
            editorValue = TextFieldValue(text)
            savedSnapshot = text
            undoStack.clear()
            redoStack.clear()
        } else {
            openTabs = emptyList()
            activeFilePath = ""
            editorValue = TextFieldValue("")
            savedSnapshot = ""
        }
        gradleVersionTick++
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Minimal Project Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(colors.card)
                .border(1.dp, hairline, RoundedCornerShape(18.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                projects.forEach { proj ->
                    val selected = proj.id == activeProject?.id
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) colors.ink else colors.bg)
                            .border(1.dp, if (selected) colors.ink else hairline, RoundedCornerShape(10.dp))
                            .clickable { onSelectProject(proj) }
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            proj.name,
                            fontFamily = SpaceGroteskFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) colors.card else colors.ink
                        )
                    }
                }
            }

            if (activeProject != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            activeProject.packageName,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.5.sp,
                            color = colors.mute,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${activeProject.template} · API ${activeProject.minSdk}–${activeProject.targetSdk} · ${activeProject.fileCount} files",
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 11.sp,
                            color = colors.mute
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { showWizard = true },
                            modifier = Modifier.testTag("workshop_new_project_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "New Android project", tint = colors.ink, modifier = Modifier.size(20.dp))
                        }
                        IconButton(
                            onClick = {
                                val zip = workspaceManager.exportProjectZip(activeProject.id)
                                if (zip != null) onShareZip(zip) else onNotify("Could not create ZIP export.")
                            },
                            modifier = Modifier.testTag("workshop_export_zip_button")
                        ) {
                            Icon(Icons.Rounded.FolderZip, contentDescription = "Export project ZIP", tint = colors.ink, modifier = Modifier.size(19.dp))
                        }
                        if (projects.size > 1) {
                            IconButton(
                                onClick = { confirmDeleteProject = true },
                                modifier = Modifier.testTag("workshop_delete_project_button")
                            ) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Delete project", tint = colors.mute, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // One-tap Command Strip (Cursor / Bolt.new inspired)
        if (activeProject != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WorkshopCommandPill(
                    label = "Format",
                    accent = StudioPeriwinkle,
                    enabled = activeFilePath.isNotBlank(),
                    onClick = {
                        undoStack.add(editorValue.text)
                        editorValue = TextFieldValue(AndroidWorkspaceManager.formatCodeBasic(editorValue.text))
                        onNotify("Formatted indentation")
                    }
                )
                WorkshopCommandPill(
                    label = "Audit",
                    accent = StudioEmerald,
                    enabled = true,
                    onClick = {
                        if (dirty) saveActiveFile()
                        auditResult = workspaceManager.runGradleAudit(activeProject.id, "lintDebug")
                        pane = WorkshopPane.GRADLE
                        onNotify("Audit complete")
                    }
                )
                WorkshopCommandPill(
                    label = "Add CI",
                    accent = StudioElectricBlue,
                    enabled = true,
                    onClick = {
                        if (workspaceManager.writeCiWorkflow(activeProject.id)) {
                            refreshTreeAndGradle()
                            onNotify("Generated .github/workflows/android.yml")
                        }
                    }
                )
                WorkshopCommandPill(
                    label = "Export ZIP",
                    accent = colors.ink,
                    enabled = true,
                    onClick = {
                        val zip = workspaceManager.exportProjectZip(activeProject.id)
                        if (zip != null) onShareZip(zip) else onNotify("Could not create ZIP.")
                    }
                )
            }
        }

        // Sleek 4-pane switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(colors.card)
                .border(1.dp, hairline, RoundedCornerShape(12.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            WorkshopPane.entries.forEach { target ->
                val selected = pane == target
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (selected) colors.ink else Color.Transparent)
                        .clickable { pane = target }
                        .testTag("workshop_pane_${target.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        target.label,
                        fontFamily = SpaceGroteskFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) colors.card else colors.mute
                    )
                }
            }
        }

        val currentProject = activeProject
        if (currentProject != null) {
            val sdkConfig = remember(currentProject.id, gradleVersionTick) {
                workspaceManager.readGradleSdkConfig(currentProject.id)
            }
            val dependencies = remember(currentProject.id, gradleVersionTick) {
                workspaceManager.listGradleDependencies(currentProject.id)
            }

            // Adaptive layout: side-by-side Explorer + Active Panel on wide screens
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isWide = maxWidth >= 760.dp

                val explorerCard: @Composable (Modifier) -> Unit = { mod ->
                    Column(
                        modifier = mod
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(colors.card)
                            .border(1.dp, hairline, RoundedCornerShape(18.dp))
                            .padding(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Explorer",
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = colors.ink,
                                modifier = Modifier.padding(start = 6.dp)
                            )
                            Row {
                                IconButton(
                                    onClick = { showNewFolderDialog = true },
                                    modifier = Modifier.testTag("workshop_new_folder_button")
                                ) {
                                    Icon(Icons.Outlined.CreateNewFolder, contentDescription = "New folder", tint = colors.ink, modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { showNewFileDialog = true },
                                    modifier = Modifier.testTag("workshop_new_file_button")
                                ) {
                                    Icon(Icons.Rounded.NoteAdd, contentDescription = "New file", tint = colors.ink, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        HorizontalDivider(color = hairline)
                        Spacer(Modifier.height(6.dp))
                        fileTree.forEach { node ->
                            val isActiveFile = node.relativePath == activeFilePath
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(
                                        if (isActiveFile) GoogleBlue.copy(alpha = if (colors.isDark) 0.16f else 0.09f)
                                        else Color.Transparent
                                    )
                                    .clickable(enabled = !node.isDirectory) { openFile(node.relativePath) }
                                    .padding(
                                        start = (8 + node.depth * 12).dp,
                                        end = 2.dp
                                    ),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (node.isDirectory) Icons.Outlined.Folder else Icons.Outlined.InsertDriveFile,
                                    contentDescription = null,
                                    tint = when {
                                        node.isDirectory -> GoogleYellow
                                        node.name.endsWith(".kts") -> GoogleGreen
                                        node.name.endsWith(".xml") -> RefBrandCoral
                                        else -> GoogleBlue
                                    },
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = node.name,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isActiveFile) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (isActiveFile) GoogleBlue else colors.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (!node.isDirectory) {
                                    IconButton(
                                        onClick = {
                                            renameTarget = node.relativePath
                                            renameValue = node.name
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Outlined.DriveFileRenameOutline, contentDescription = "Rename ${node.name}", tint = colors.mute, modifier = Modifier.size(15.dp))
                                    }
                                    IconButton(
                                        onClick = {
                                            val deleted = workspaceManager.deleteFile(currentProject.id, node.relativePath)
                                            if (deleted) {
                                                closeTab(node.relativePath)
                                                refreshTreeAndGradle()
                                                onNotify("Deleted ${node.name}")
                                            }
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Outlined.Delete, contentDescription = "Delete ${node.name}", tint = colors.mute, modifier = Modifier.size(15.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                val editorCard: @Composable () -> Unit = {
                    WorkshopCodeEditor(
                        openTabs = openTabs,
                        activeFilePath = activeFilePath,
                        textFieldValue = editorValue,
                        dirty = dirty,
                        canUndo = undoStack.isNotEmpty(),
                        canRedo = redoStack.isNotEmpty(),
                        onSelectTab = { openFile(it) },
                        onCloseTab = { closeTab(it) },
                        onValueChange = { next ->
                            if (next.text != editorValue.text) {
                                if (undoStack.lastOrNull() != editorValue.text) {
                                    undoStack.add(editorValue.text)
                                    if (undoStack.size > 30) undoStack.removeAt(0)
                                }
                                redoStack.clear()
                            }
                            editorValue = next
                        },
                        onUndo = {
                            if (undoStack.isNotEmpty()) {
                                redoStack.add(editorValue.text)
                                val prev = undoStack.removeAt(undoStack.lastIndex)
                                editorValue = TextFieldValue(prev)
                            }
                        },
                        onRedo = {
                            if (redoStack.isNotEmpty()) {
                                undoStack.add(editorValue.text)
                                val next = redoStack.removeAt(redoStack.lastIndex)
                                editorValue = TextFieldValue(next)
                            }
                        },
                        onFormat = {
                            undoStack.add(editorValue.text)
                            editorValue = TextFieldValue(AndroidWorkspaceManager.formatCodeBasic(editorValue.text))
                            onNotify("Formatted indentation")
                        },
                        onCopy = {
                            if (editorValue.text.isNotBlank()) {
                                shareTextContent(context, editorValue.text, activeFilePath.substringAfterLast('/'))
                            }
                        },
                        onSave = { saveActiveFile() },
                        onReplaceAll = { find, replace ->
                            val regex = Regex(Regex.escape(find), RegexOption.IGNORE_CASE)
                            val matches = regex.findAll(editorValue.text).count()
                            if (matches > 0) {
                                undoStack.add(editorValue.text)
                                editorValue = TextFieldValue(regex.replace(editorValue.text, replace))
                            }
                            matches
                        }
                    )
                }

                val gradleCard: @Composable () -> Unit = {
                    GradleBuildPanel(
                        sdkConfig = sdkConfig,
                        dependencies = dependencies,
                        auditResult = auditResult,
                        onUpdateSdk = { minS, targetS, compileS ->
                            if (workspaceManager.updateGradleSdk(currentProject.id, minS, targetS, compileS)) {
                                refreshTreeAndGradle()
                                onProjectsChanged(currentProject.id)
                                if (activeFilePath == "app/build.gradle.kts") {
                                    openFile("app/build.gradle.kts")
                                }
                            }
                        },
                        onAddDependency = { cfg, coord ->
                            val err = workspaceManager.addGradleDependency(currentProject.id, cfg, coord)
                            if (err == null) {
                                refreshTreeAndGradle()
                                if (activeFilePath == "app/build.gradle.kts") {
                                    val fresh = workspaceManager.readFile(currentProject.id, "app/build.gradle.kts")
                                    editorValue = TextFieldValue(fresh)
                                    savedSnapshot = fresh
                                }
                                onNotify("Added dependency to app/build.gradle.kts")
                            }
                            err
                        },
                        onRemoveDependency = { coord ->
                            if (workspaceManager.removeGradleDependency(currentProject.id, coord)) {
                                refreshTreeAndGradle()
                                if (activeFilePath == "app/build.gradle.kts") {
                                    val fresh = workspaceManager.readFile(currentProject.id, "app/build.gradle.kts")
                                    editorValue = TextFieldValue(fresh)
                                    savedSnapshot = fresh
                                }
                                onNotify("Removed dependency")
                            }
                        },
                        onRunTask = { taskName ->
                            if (dirty) saveActiveFile()
                            auditResult = workspaceManager.runGradleAudit(currentProject.id, taskName)
                        },
                        onGenerateCi = {
                            if (workspaceManager.writeCiWorkflow(currentProject.id)) {
                                refreshTreeAndGradle()
                                onNotify("Generated .github/workflows/android.yml")
                            }
                        },
                        onExportZip = {
                            val zip = workspaceManager.exportProjectZip(currentProject.id)
                            if (zip != null) onShareZip(zip) else onNotify("Could not create ZIP.")
                        }
                    )
                }

                val diffCard: @Composable () -> Unit = {
                    val latestCp = workspaceManager.getCheckpoints(currentProject.id, activeFilePath).firstOrNull()
                    WorkshopDiffPanel(
                        checkpoint = latestCp,
                        currentText = editorValue.text,
                        onRestore = { cp ->
                            undoStack.add(editorValue.text)
                            editorValue = TextFieldValue(cp.content)
                            onNotify("Restored checkpoint to editor buffer")
                            pane = WorkshopPane.EDITOR
                        }
                    )
                }

                if (isWide && pane != WorkshopPane.FILES) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        explorerCard(Modifier.weight(0.36f))
                        Box(Modifier.weight(0.64f)) {
                            when (pane) {
                                WorkshopPane.EDITOR, WorkshopPane.FILES -> editorCard()
                                WorkshopPane.GRADLE -> gradleCard()
                                WorkshopPane.DIFF -> diffCard()
                            }
                        }
                    }
                } else {
                    when (pane) {
                        WorkshopPane.FILES -> explorerCard(Modifier)
                        WorkshopPane.EDITOR -> editorCard()
                        WorkshopPane.GRADLE -> gradleCard()
                        WorkshopPane.DIFF -> diffCard()
                    }
                }
            }
        }
    }

    // 3-step Project Creation Wizard
    if (showWizard) {
        WorkshopCreationWizardSheet(
            onDismiss = { showWizard = false },
            onCreate = { name, pkg, lang, minS, targetS, tpl, tests, ci ->
                val created = workspaceManager.createProject(
                    name = name,
                    packageName = pkg,
                    language = lang,
                    minSdk = minS,
                    targetSdk = targetS,
                    template = tpl,
                    includeUnitTests = tests,
                    includeCiWorkflow = ci
                )
                showWizard = false
                onProjectsChanged(created.id)
                onNotify("Created ${created.name} (${tpl.displayName})")
            }
        )
    }

    // New File dialog
    if (showNewFileDialog && activeProject != null) {
        AlertDialog(
            onDismissRequest = { showNewFileDialog = false },
            title = { Text("New File") },
            text = {
                OutlinedTextField(
                    value = newFilePath,
                    onValueChange = { newFilePath = it },
                    label = { Text("Relative path") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val path = newFilePath.trim()
                    if (path.isNotBlank()) {
                        val starter = when {
                            path.endsWith(".kt") -> "package ${activeProject.packageName}\n\n"
                            path.endsWith(".java") -> "package ${activeProject.packageName};\n\n"
                            path.endsWith(".xml") -> "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<resources>\n</resources>\n"
                            else -> ""
                        }
                        if (workspaceManager.writeFile(activeProject.id, path, starter, saveCheckpoint = false)) {
                            showNewFileDialog = false
                            refreshTreeAndGradle()
                            openFile(path)
                        } else {
                            onNotify("Invalid file path.")
                        }
                    }
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showNewFileDialog = false }) { Text("Cancel") } }
        )
    }

    // New Folder dialog
    if (showNewFolderDialog && activeProject != null) {
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            title = { Text("New Folder") },
            text = {
                OutlinedTextField(
                    value = newFolderPath,
                    onValueChange = { newFolderPath = it },
                    label = { Text("Relative folder path") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val ok = workspaceManager.createDirectory(activeProject.id, newFolderPath.trim())
                    showNewFolderDialog = false
                    if (ok) {
                        refreshTreeAndGradle()
                        onNotify("Created folder")
                    } else {
                        onNotify("Invalid folder path.")
                    }
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showNewFolderDialog = false }) { Text("Cancel") } }
        )
    }

    // Rename File dialog
    if (renameTarget != null && activeProject != null) {
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename File") },
            text = {
                OutlinedTextField(
                    value = renameValue,
                    onValueChange = { renameValue = it },
                    label = { Text("New filename") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val oldPath = renameTarget ?: return@TextButton
                    val renamed = workspaceManager.renameFile(activeProject.id, oldPath, renameValue)
                    renameTarget = null
                    if (renamed != null) {
                        openTabs = openTabs.map { if (it == oldPath) renamed else it }
                        if (activeFilePath == oldPath) activeFilePath = renamed
                        refreshTreeAndGradle()
                        onNotify("Renamed to ${renamed.substringAfterLast('/')}")
                    } else {
                        onNotify("Invalid filename or name already exists.")
                    }
                }) { Text("Rename") }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Cancel") } }
        )
    }

    // Delete Project confirmation
    if (confirmDeleteProject && activeProject != null) {
        AlertDialog(
            onDismissRequest = { confirmDeleteProject = false },
            title = { Text("Delete ${activeProject.name}?") },
            text = { Text("This removes all project files from local device storage. Export a ZIP first if you want a backup.") },
            confirmButton = {
                TextButton(onClick = {
                    val name = activeProject.name
                    workspaceManager.deleteProject(activeProject.id)
                    confirmDeleteProject = false
                    onProjectsChanged(null)
                    onNotify("Deleted $name")
                }) { Text("Delete", color = GoogleRed) }
            },
            dismissButton = { TextButton(onClick = { confirmDeleteProject = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun WorkshopCommandPill(
    label: String,
    accent: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val colors = NexoraThemeTokens.colors
    val hairline = if (colors.isDark) RefHairlineDark else RefHairlineLight
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(34.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(if (enabled) colors.card else colors.bg)
            .border(1.dp, if (enabled) accent.copy(alpha = 0.42f) else hairline, RoundedCornerShape(999.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(if (enabled) accent else colors.mute.copy(alpha = 0.4f))
        )
        Text(
            text = label,
            fontFamily = SpaceGroteskFontFamily,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (enabled) colors.ink else colors.mute
        )
    }
}
