package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.ListAlt
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ai.StudioAiConfig
import com.example.domain.model.AiProvider
import com.example.domain.model.EffortLevel
import com.example.domain.model.FocusTimerState
import com.example.domain.model.JsonOutputPreset
import com.example.domain.model.StudioAttachment
import com.example.domain.model.StudioModelOption
import com.example.domain.model.StudioRunSettings
import com.example.ui.components.LiquidGlassEffortBar
import com.example.ui.components.highlightSourceCode
import com.example.ui.theme.GoogleBlue
import com.example.ui.theme.NexoraThemeTokens
import com.example.ui.theme.RefBrandCoral
import com.example.ui.theme.RefBrandCoralSoft
import com.example.ui.theme.RefHairlineDark
import com.example.ui.theme.RefHairlineLight
import com.example.ui.theme.RefLavenderCardDark
import com.example.ui.theme.RefLavenderCardLight
import com.example.ui.theme.RefLavenderIcon
import com.example.ui.theme.RefMintCardDark
import com.example.ui.theme.RefMintCardLight
import com.example.ui.theme.RefMintIcon
import com.example.ui.theme.RefOnlineGreen
import com.example.ui.theme.RefPeachCardDark
import com.example.ui.theme.RefPeachCardLight
import com.example.ui.theme.RefPeachIcon
import com.example.ui.theme.RefSelectionBlue
import com.example.ui.theme.RefSelectionBlueBgDark
import com.example.ui.theme.RefSelectionBlueBgLight
import com.example.ui.theme.RefSkyCardDark
import com.example.ui.theme.RefSkyCardLight
import com.example.ui.theme.RefSkyIcon
import com.example.ui.theme.RefTileAmber
import com.example.ui.theme.SpaceGroteskFontFamily

enum class PlaygroundInputMode(val label: String, val ctaLabel: String, val icon: ImageVector) {
    PROMPT("Prompt", "Generate App", Icons.Outlined.ChatBubbleOutline),
    MULTI_MODEL("Multi-Model", "Compare Models", Icons.Rounded.Layers),
    AGENT_MODE("Agent Mode", "Run Agents", Icons.Outlined.SmartToy)
}

enum class PreviewPaneTab(val label: String, val icon: ImageVector) {
    PREVIEW("Preview", Icons.Rounded.DesktopWindows),
    CODE("Code", Icons.Outlined.Code),
    LOGS("Logs", Icons.Rounded.ListAlt)
}

data class QuickTemplatePreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val previewTitle: String,
    val previewTagline: String,
    val prompt: String,
    val icon: ImageVector,
    val accentColor: Color,
    val lightBg: Color,
    val darkBg: Color
)

val ReferenceQuickTemplates: List<QuickTemplatePreset> = listOf(
    QuickTemplatePreset(
        id = "study_planner",
        title = "Study Planner",
        subtitle = "Plan. Learn. Achieve.",
        previewTitle = "Study Planner",
        previewTagline = "Plan. Learn. Achieve.",
        prompt = "Create a modern student app with a clean dashboard, study planner, exam countdown, Pomodoro focus timer, and daily goal tracker using Material 3.",
        icon = Icons.Rounded.School,
        accentColor = RefPeachIcon,
        lightBg = RefPeachCardLight,
        darkBg = RefPeachCardDark
    ),
    QuickTemplatePreset(
        id = "mini_game",
        title = "Mini Game",
        subtitle = "Play & Enjoy",
        previewTitle = "Arcade Pulse",
        previewTagline = "Play. Score. Compete.",
        prompt = "Build a sleek, tactile Jetpack Compose mini game with smooth 60fps animations, score streak tracking, haptic feedback, and a high-contrast minimal arcade UI.",
        icon = Icons.Rounded.SportsEsports,
        accentColor = RefMintIcon,
        lightBg = RefMintCardLight,
        darkBg = RefMintCardDark
    ),
    QuickTemplatePreset(
        id = "task_manager",
        title = "Task Manager",
        subtitle = "Organize Life",
        previewTitle = "Focus Tasks",
        previewTagline = "Plan. Prioritize. Ship.",
        prompt = "Design a minimal high-contrast task manager app with Top 3 daily priorities, smart tags, quick-add composer, progress rings, and dark/light theme support.",
        icon = Icons.Rounded.CheckBox,
        accentColor = RefSkyIcon,
        lightBg = RefSkyCardLight,
        darkBg = RefSkyCardDark
    ),
    QuickTemplatePreset(
        id = "kirana_billing",
        title = "Kirana Billing",
        subtitle = "Retail OS Style",
        previewTitle = "Smart Billing",
        previewTagline = "Bill. Track. Grow.",
        prompt = "Create a fast retail billing & inventory app with quick item search, instant GST invoice summary, daily sales dashboard, low-stock alerts, and receipt sharing.",
        icon = Icons.Rounded.ShoppingBag,
        accentColor = RefLavenderIcon,
        lightBg = RefLavenderCardLight,
        darkBg = RefLavenderCardDark
    )
)

@Composable
fun PlaygroundModeSwitcher(
    selectedMode: PlaygroundInputMode,
    onSelectMode: (PlaygroundInputMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NexoraThemeTokens.colors
    val hairline = if (colors.isDark) RefHairlineDark else RefHairlineLight

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PlaygroundInputMode.entries.forEach { mode ->
            val active = mode == selectedMode
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(40.dp)
                    .testTag("playground_mode_${mode.name.lowercase()}")
                    .clip(RoundedCornerShape(99.dp))
                    .background(if (active) colors.ink else colors.card)
                    .border(
                        width = 1.dp,
                        color = if (active) colors.ink else hairline,
                        shape = RoundedCornerShape(99.dp)
                    )
                    .clickable(role = Role.Tab) { onSelectMode(mode) }
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = mode.icon,
                    contentDescription = null,
                    tint = if (active) colors.card else colors.ink.copy(alpha = 0.8f),
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = mode.label,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 13.sp,
                    color = if (active) colors.card else colors.ink,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun ReferenceComposerCard(
    draft: String,
    mode: PlaygroundInputMode,
    settings: StudioRunSettings,
    attachments: List<StudioAttachment>,
    isStreaming: Boolean,
    onDraftChange: (String) -> Unit,
    onToggleSearch: () -> Unit,
    onToggleCode: () -> Unit,
    onOpenAttachments: () -> Unit,
    onVoicePrompt: () -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onPrimaryAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NexoraThemeTokens.colors
    val hairline = if (colors.isDark) RefHairlineDark else RefHairlineLight
    val jsonActive = settings.jsonPreset != JsonOutputPreset.OFF
    val canSubmit = draft.isNotBlank() || attachments.isNotEmpty() || mode != PlaygroundInputMode.PROMPT

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.card)
            .border(1.dp, hairline, RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Multi-line roomy input matching reference design
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 112.dp)
        ) {
            if (draft.isEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = when (mode) {
                            PlaygroundInputMode.PROMPT -> "Describe what you want to build..."
                            PlaygroundInputMode.MULTI_MODEL -> "Compare outputs across free AI models..."
                            PlaygroundInputMode.AGENT_MODE -> "Give your AI council a mission to solve..."
                        },
                        color = colors.mute.copy(alpha = 0.85f),
                        fontSize = 15.sp,
                        lineHeight = 22.sp
                    )
                    Text(
                        text = "For example:\n\"Create a modern student app with a dashboard, study planner and daily goals.\"",
                        color = colors.mute.copy(alpha = 0.65f),
                        fontSize = 13.5.sp,
                        lineHeight = 20.sp
                    )
                }
            }
            BasicTextField(
                value = draft,
                onValueChange = { onDraftChange(it.take(8000)) },
                textStyle = TextStyle(
                    color = colors.ink,
                    fontSize = 15.sp,
                    lineHeight = 22.sp
                ),
                cursorBrush = SolidColor(RefBrandCoral),
                maxLines = 8,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 108.dp)
                    .testTag("studio_prompt_input")
            )
        }

        // Attachment chips when added
        if (attachments.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                attachments.forEach { att ->
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.bg)
                            .border(1.dp, hairline, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Description,
                            contentDescription = null,
                            tint = colors.ink,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = att.displayName.take(18),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.ink,
                            maxLines = 1
                        )
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Remove ${att.displayName}",
                            tint = RefBrandCoral,
                            modifier = Modifier
                                .size(14.dp)
                                .clickable { onRemoveAttachment(att.id) }
                        )
                    }
                }
            }
        }

        // Character count
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Text(
                text = "${draft.length} / 8000",
                fontSize = 11.sp,
                color = colors.mute.copy(alpha = 0.8f),
                fontFamily = FontFamily.Monospace
            )
        }

        // Action pills + high-contrast primary Generate App > button
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isWide = maxWidth >= 500.dp
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ComposerOutlinePill(Icons.Outlined.Public, "Web Search", settings.enableGoogleSearch && !jsonActive, onToggleSearch)
                    ComposerOutlinePill(Icons.Outlined.Code, "Code", settings.enableCodeExecution && !jsonActive, onToggleCode)
                    ComposerOutlinePill(Icons.Outlined.Image, "Image", false, onOpenAttachments)
                    ComposerOutlinePill(Icons.Outlined.AttachFile, "File", false, onOpenAttachments)
                    Spacer(Modifier.weight(1f))
                    IconButton(
                        onClick = onVoicePrompt,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("studio_mic_btn")
                    ) {
                        Icon(Icons.Outlined.Mic, contentDescription = "Voice prompt", tint = colors.mute, modifier = Modifier.size(19.dp))
                    }
                    GenerateAppCtaButton(
                        label = mode.ctaLabel,
                        isStreaming = isStreaming,
                        enabled = canSubmit,
                        onClick = onPrimaryAction
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ComposerOutlinePill(Icons.Outlined.Public, "Web Search", settings.enableGoogleSearch && !jsonActive, onToggleSearch)
                        ComposerOutlinePill(Icons.Outlined.Code, "Code", settings.enableCodeExecution && !jsonActive, onToggleCode)
                        ComposerOutlinePill(Icons.Outlined.Image, "Image", false, onOpenAttachments)
                        ComposerOutlinePill(Icons.Outlined.AttachFile, "File", false, onOpenAttachments)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = onVoicePrompt,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(colors.bg)
                                .border(1.dp, hairline, CircleShape)
                                .testTag("studio_mic_btn")
                        ) {
                            Icon(Icons.Outlined.Mic, contentDescription = "Voice prompt", tint = colors.ink, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.weight(1f))
                        GenerateAppCtaButton(
                            label = mode.ctaLabel,
                            isStreaming = isStreaming,
                            enabled = canSubmit,
                            onClick = onPrimaryAction
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ComposerOutlinePill(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val colors = NexoraThemeTokens.colors
    val hairline = if (colors.isDark) RefHairlineDark else RefHairlineLight
    val activeBg = if (colors.isDark) RefSelectionBlueBgDark else RefSelectionBlueBgLight
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) activeBg else colors.card)
            .border(
                width = 1.dp,
                color = if (active) RefSelectionBlue.copy(alpha = 0.55f) else hairline,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) RefSelectionBlue else colors.ink.copy(alpha = 0.8f),
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            color = if (active) RefSelectionBlue else colors.ink,
            maxLines = 1
        )
    }
}

@Composable
private fun GenerateAppCtaButton(
    label: String,
    isStreaming: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val colors = NexoraThemeTokens.colors
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(44.dp)
            .testTag("studio_run_btn")
            .clip(RoundedCornerShape(14.dp))
            .background(
                when {
                    isStreaming -> RefBrandCoral
                    enabled -> colors.ink
                    else -> colors.ink.copy(alpha = 0.25f)
                }
            )
            .clickable(enabled = enabled || isStreaming, role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = if (isStreaming) Color.White else colors.card,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = if (isStreaming) "Generating..." else label,
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = if (isStreaming) Color.White else colors.card,
            maxLines = 1
        )
        if (!isStreaming) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = colors.card,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
fun QuickTemplatesSection(
    selectedTemplateId: String?,
    onSelectTemplate: (QuickTemplatePreset) -> Unit,
    onBrowseAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NexoraThemeTokens.colors
    val hairline = if (colors.isDark) RefHairlineDark else RefHairlineLight

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.card)
            .border(1.dp, hairline, RoundedCornerShape(20.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = RefTileAmber,
                modifier = Modifier.size(17.dp)
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = "Quick Templates",
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = colors.ink,
                modifier = Modifier.weight(1f)
            )
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(role = Role.Button, onClick = onBrowseAll)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Browse All",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.mute
                )
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Browse all templates",
                    tint = colors.mute,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val useFourColumns = maxWidth >= 520.dp
            if (useFourColumns) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ReferenceQuickTemplates.forEach { tpl ->
                        QuickTemplateCard(
                            template = tpl,
                            selected = tpl.id == selectedTemplateId,
                            onClick = { onSelectTemplate(tpl) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickTemplateCard(
                            template = ReferenceQuickTemplates[0],
                            selected = ReferenceQuickTemplates[0].id == selectedTemplateId,
                            onClick = { onSelectTemplate(ReferenceQuickTemplates[0]) },
                            modifier = Modifier.weight(1f)
                        )
                        QuickTemplateCard(
                            template = ReferenceQuickTemplates[1],
                            selected = ReferenceQuickTemplates[1].id == selectedTemplateId,
                            onClick = { onSelectTemplate(ReferenceQuickTemplates[1]) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickTemplateCard(
                            template = ReferenceQuickTemplates[2],
                            selected = ReferenceQuickTemplates[2].id == selectedTemplateId,
                            onClick = { onSelectTemplate(ReferenceQuickTemplates[2]) },
                            modifier = Modifier.weight(1f)
                        )
                        QuickTemplateCard(
                            template = ReferenceQuickTemplates[3],
                            selected = ReferenceQuickTemplates[3].id == selectedTemplateId,
                            onClick = { onSelectTemplate(ReferenceQuickTemplates[3]) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickTemplateCard(
    template: QuickTemplatePreset,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NexoraThemeTokens.colors
    val cardBg = if (colors.isDark) template.darkBg else template.lightBg
    val iconTint = if (colors.isDark && template.accentColor == RefPeachIcon) colors.ink else template.accentColor

    Column(
        modifier = modifier
            .testTag("quick_template_${template.id}")
            .clip(RoundedCornerShape(14.dp))
            .background(cardBg)
            .border(
                width = if (selected) 1.6.dp else 1.dp,
                color = if (selected) RefSelectionBlue else Color.Transparent,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = template.icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(26.dp)
        )
        Text(
            text = template.title,
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = template.subtitle,
            fontSize = 10.5.sp,
            color = colors.mute,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun AdvancedSettingsAccordion(
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    settings: StudioRunSettings,
    dailyTasksDone: Int,
    dailyTasksTotal: Int,
    focusTimer: FocusTimerState,
    onSelectEffort: (EffortLevel) -> Unit,
    onUpdateSettings: ((StudioRunSettings) -> StudioRunSettings) -> Unit,
    onOpenRunSettings: () -> Unit,
    onOpenAiKeys: () -> Unit,
    onOpenDailyTasks: () -> Unit,
    onOpenHandoffBridge: () -> Unit,
    onOpenDecisionLog: () -> Unit,
    onOpenPlugins: () -> Unit,
    onOpenFocusTimer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NexoraThemeTokens.colors
    val hairline = if (colors.isDark) RefHairlineDark else RefHairlineLight
    val chevronRot by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(stiffness = 380f),
        label = "adv_chevron"
    )
    var systemExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.card)
            .border(1.dp, hairline, RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp)
                .testTag("advanced_settings_toggle")
                .clickable(role = Role.Button, onClick = onToggleExpanded)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                Icons.Outlined.Tune,
                contentDescription = null,
                tint = colors.ink,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "Advanced Settings",
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = colors.ink,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${settings.effort.label} · ${"%.1f".format(settings.temperature)}",
                fontSize = 11.sp,
                color = colors.mute
            )
            Icon(
                Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "Collapse settings" else "Expand settings",
                tint = colors.ink,
                modifier = Modifier
                    .size(20.dp)
                    .rotate(chevronRot)
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .padding(bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HorizontalDivider(color = hairline)

                LiquidGlassEffortBar(
                    selectedEffort = settings.effort,
                    onSelectEffort = onSelectEffort,
                    compact = true,
                    showTagline = true
                )

                // System Persona
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.bg)
                        .border(1.dp, hairline, RoundedCornerShape(12.dp))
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
                            color = GoogleBlue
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
                            Icons.Rounded.ExpandMore,
                            contentDescription = "Toggle system prompt",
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
                                    RefShortcutChip(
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
                                cursorBrush = SolidColor(GoogleBlue),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.card)
                                    .border(1.dp, hairline, RoundedCornerShape(10.dp))
                                    .padding(10.dp),
                                maxLines = 4
                            )
                        }
                    }
                }

                // Quick workspace shortcuts row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RefShortcutChip(Icons.Outlined.Tune, "All Params", false, onOpenRunSettings)
                    RefShortcutChip(Icons.Outlined.Key, "API Keys (${AiProvider.entries.size})", false, onOpenAiKeys)
                    RefShortcutChip(Icons.Rounded.CheckCircle, "Top 3 $dailyTasksDone/$dailyTasksTotal", false, onOpenDailyTasks)
                    RefShortcutChip(Icons.Rounded.Layers, "Handoff", false, onOpenHandoffBridge)
                    RefShortcutChip(Icons.Rounded.EditNote, "Decisions", false, onOpenDecisionLog)
                    RefShortcutChip(Icons.Outlined.Extension, "Plugins", false, onOpenPlugins)
                    RefShortcutChip(
                        Icons.Rounded.Timer,
                        if (focusTimer.isActiveOrPaused) focusTimer.formattedTime() else "Focus",
                        focusTimer.isActiveOrPaused,
                        onOpenFocusTimer
                    )
                }
            }
        }
    }
}

@Composable
private fun RefShortcutChip(
    icon: ImageVector?,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val colors = NexoraThemeTokens.colors
    val hairline = if (colors.isDark) RefHairlineDark else RefHairlineLight
    val activeBg = if (colors.isDark) RefSelectionBlueBgDark else RefSelectionBlueBgLight
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(34.dp)
            .clip(RoundedCornerShape(99.dp))
            .background(if (active) activeBg else colors.bg)
            .border(1.dp, if (active) RefSelectionBlue.copy(alpha = 0.5f) else hairline, RoundedCornerShape(99.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = if (active) RefSelectionBlue else colors.ink, modifier = Modifier.size(14.dp))
        }
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            color = if (active) RefSelectionBlue else colors.ink,
            maxLines = 1
        )
    }
}

@Composable
fun LivePreviewPanel(
    previewTitle: String,
    previewTagline: String,
    activeModel: StudioModelOption,
    settings: StudioRunSettings,
    promptDraft: String,
    isCalmMode: Boolean,
    onCopyCode: (String) -> Unit,
    onOpenCraftStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NexoraThemeTokens.colors
    val hairline = if (colors.isDark) RefHairlineDark else RefHairlineLight
    val activeTabBg = if (colors.isDark) RefSelectionBlueBgDark else RefSelectionBlueBgLight
    var activeTab by remember { mutableStateOf(PreviewPaneTab.PREVIEW) }

    val generatedCode = remember(previewTitle, previewTagline, activeModel) {
        val safeName = previewTitle.replace(Regex("[^A-Za-z0-9]"), "").ifBlank { "MyAwesomeApp" }
        """
@Composable
fun ${safeName}Screen(onStart: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("$previewTitle", style = MaterialTheme.typography.headlineMedium)
            Text("$previewTagline", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(24.dp))
            Button(onClick = onStart) {
                Text("Get Started")
            }
        }
    }
}
// Model: ${activeModel.displayName} (${activeModel.provider.shortName})
        """.trimIndent()
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.card)
            .border(1.dp, hairline, RoundedCornerShape(20.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Preview / Code / Logs segmented switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
        ) {
            PreviewPaneTab.entries.forEach { tab ->
                val selected = tab == activeTab
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(36.dp)
                        .testTag("preview_tab_${tab.name.lowercase()}")
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) activeTabBg else colors.bg.copy(alpha = 0.65f))
                        .border(
                            1.dp,
                            if (selected) RefSelectionBlue.copy(alpha = 0.28f) else hairline,
                            RoundedCornerShape(10.dp)
                        )
                        .clickable(role = Role.Tab) { activeTab = tab }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = null,
                        tint = if (selected) RefSelectionBlue else colors.mute,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = tab.label,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) RefSelectionBlue else colors.mute,
                        maxLines = 1
                    )
                }
            }
        }

        AnimatedContent(
            targetState = activeTab,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
            label = "preview_pane_content"
        ) { tab ->
            when (tab) {
                PreviewPaneTab.PREVIEW -> PhoneMockupFrame(
                    title = previewTitle,
                    tagline = previewTagline,
                    isCalmMode = isCalmMode,
                    onGetStarted = onOpenCraftStudio
                )

                PreviewPaneTab.CODE -> {
                    val highlighted = remember(generatedCode, colors.isDark) {
                        highlightSourceCode(generatedCode, "kotlin", colors.isDark)
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.bg)
                            .border(1.dp, hairline, RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "KOTLIN · COMPOSE",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = RefOnlineGreen,
                                modifier = Modifier.weight(1f)
                            )
                            Row(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onCopyCode(generatedCode) }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy code", tint = RefSelectionBlue, modifier = Modifier.size(13.dp))
                                Text("Copy", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = RefSelectionBlue)
                            }
                        }
                        Text(
                            text = highlighted,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.5.sp,
                            lineHeight = 17.sp,
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        )
                    }
                }

                PreviewPaneTab.LOGS -> Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.bg)
                        .border(1.dp, hairline, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusLogLine("STATUS", "All Systems Online", RefOnlineGreen)
                    StatusLogLine("MODEL", "${activeModel.displayName} (${activeModel.provider.shortName})", colors.ink)
                    StatusLogLine("CATALOG", "${AiProvider.entries.size} Free APIs · ${StudioModelOption.entries.size} Models", RefSelectionBlue)
                    StatusLogLine("EFFORT", "${settings.effort.label} · Temp ${"%.2f".format(settings.temperature)}", colors.ink)
                    StatusLogLine("TOOLS", buildList {
                        if (settings.enableGoogleSearch) add("Web Search")
                        if (settings.enableCodeExecution) add("Code")
                        if (settings.enableUrlContext) add("URL")
                        if (settings.jsonPreset != JsonOutputPreset.OFF) add(settings.jsonPreset.label)
                    }.joinToString(", ").ifBlank { "Standard Chat" }, colors.mute)
                    StatusLogLine("PROMPT", "${promptDraft.length} chars staged", colors.mute)
                }
            }
        }
    }
}

@Composable
private fun StatusLogLine(tag: String, value: String, valueColor: Color) {
    val colors = NexoraThemeTokens.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = tag,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = colors.mute,
            modifier = Modifier.width(62.dp)
        )
        Text(
            text = value,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PhoneMockupFrame(
    title: String,
    tagline: String,
    isCalmMode: Boolean,
    onGetStarted: () -> Unit
) {
    val colors = NexoraThemeTokens.colors
    val infinite = rememberInfiniteTransition(label = "wave_motion")
    val waveShift by if (!isCalmMode) {
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 18f,
            animationSpec = infiniteRepeatable(tween(4200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "wave_shift"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    val screenBg = if (colors.isDark) Color(0xFF101319) else Color.White
    val bezelColor = if (colors.isDark) Color(0xFF2B303C) else Color(0xFF17191F)
    val hairline = if (colors.isDark) RefHairlineDark else RefHairlineLight

    Box(
        modifier = Modifier
            .widthIn(max = 264.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(30.dp))
            .background(screenBg)
            .border(3.dp, bezelColor, RoundedCornerShape(30.dp))
            .padding(bottom = 8.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Mini phone status bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("9:41", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = colors.ink)
                Spacer(Modifier.weight(1f))
                Icon(Icons.Rounded.SignalCellularAlt, contentDescription = null, tint = colors.ink, modifier = Modifier.size(12.dp))
                Spacer(Modifier.width(3.dp))
                Icon(Icons.Rounded.Wifi, contentDescription = null, tint = colors.ink, modifier = Modifier.size(12.dp))
            }

            Spacer(Modifier.height(6.dp))

            // Warm coral-orange geometric emblem ("A"-inspired ribbon)
            Canvas(modifier = Modifier.size(34.dp)) {
                val w = size.width
                val h = size.height
                val leftLeg = Path().apply {
                    moveTo(w * 0.14f, h * 0.88f)
                    lineTo(w * 0.46f, h * 0.14f)
                    lineTo(w * 0.54f, h * 0.14f)
                    lineTo(w * 0.36f, h * 0.88f)
                    close()
                }
                val rightLeg = Path().apply {
                    moveTo(w * 0.50f, h * 0.14f)
                    lineTo(w * 0.86f, h * 0.88f)
                    lineTo(w * 0.64f, h * 0.88f)
                    lineTo(w * 0.48f, h * 0.48f)
                    close()
                }
                drawPath(leftLeg, color = RefBrandCoral)
                drawPath(rightLeg, color = RefBrandCoral.copy(alpha = 0.85f))
                drawCircle(color = RefBrandCoralSoft, radius = w * 0.09f, center = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.72f))
            }

            Spacer(Modifier.height(8.dp))

            Text(
                text = title,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            Text(
                text = tagline,
                fontSize = 11.sp,
                color = colors.mute,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(10.dp))

            // Sweeping layered coral wave hero artwork + Get Started CTA
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val softWave = Path().apply {
                        moveTo(0f, h * 0.48f - waveShift * 0.4f)
                        cubicTo(w * 0.28f, h * 0.05f, w * 0.65f, h * 0.72f, w, h * 0.16f + waveShift * 0.4f)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    val boldWave = Path().apply {
                        moveTo(0f, h * 0.78f + waveShift * 0.3f)
                        cubicTo(w * 0.36f, h * 0.92f, w * 0.62f, h * 0.18f, w, h * 0.38f - waveShift * 0.3f)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(
                        path = softWave,
                        brush = Brush.horizontalGradient(
                            listOf(
                                RefBrandCoralSoft.copy(alpha = if (colors.isDark) 0.42f else 0.58f),
                                RefBrandCoral.copy(alpha = if (colors.isDark) 0.35f else 0.30f)
                            )
                        )
                    )
                    drawPath(
                        path = boldWave,
                        brush = Brush.horizontalGradient(
                            listOf(
                                RefBrandCoral.copy(alpha = if (colors.isDark) 0.72f else 0.86f),
                                RefBrandCoralSoft.copy(alpha = if (colors.isDark) 0.62f else 0.72f)
                            )
                        )
                    )
                }

                // Get Started Pill
                Row(
                    modifier = Modifier
                        .padding(bottom = 14.dp)
                        .minimumInteractiveComponentSize()
                        .height(36.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(colors.ink)
                        .clickable(role = Role.Button, onClick = onGetStarted)
                        .padding(horizontal = 22.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Get Started",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.card
                    )
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = colors.card,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }

            // 4 mini feature tiles inside the phone preview
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (colors.isDark) Color(0xFF171B24) else Color(0xFFF7F8FA))
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PreviewMiniTile(Icons.Rounded.School, "Study", RefPeachIcon, if (colors.isDark) RefPeachCardDark else RefPeachCardLight, Modifier.weight(1f))
                PreviewMiniTile(Icons.Rounded.SportsEsports, "Play", RefMintIcon, if (colors.isDark) RefMintCardDark else RefMintCardLight, Modifier.weight(1f))
                PreviewMiniTile(Icons.Rounded.CheckBox, "Tasks", RefTileAmber, if (colors.isDark) RefSkyCardDark else RefSkyCardLight, Modifier.weight(1f))
                PreviewMiniTile(Icons.Rounded.BarChart, "Stats", RefSkyIcon, if (colors.isDark) RefLavenderCardDark else RefLavenderCardLight, Modifier.weight(1f))
            }

            // Mini bottom nav bar inside mockup
            HorizontalDivider(color = hairline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                PreviewMiniNav(Icons.Rounded.Home, "Home", active = true)
                PreviewMiniNav(Icons.Rounded.GridView, "Explore", active = false)
                PreviewMiniNav(Icons.Outlined.Person, "Profile", active = false)
            }
        }
    }
}

@Composable
private fun PreviewMiniTile(
    icon: ImageVector,
    label: String,
    iconTint: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    val colors = NexoraThemeTokens.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (colors.isDark) colors.card else Color.White)
            .padding(vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(bg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (colors.isDark && iconTint == RefPeachIcon) colors.ink else iconTint,
                modifier = Modifier.size(14.dp)
            )
        }
        Text(label, fontSize = 9.5.sp, fontWeight = FontWeight.Medium, color = colors.ink, maxLines = 1)
    }
}

@Composable
private fun PreviewMiniNav(icon: ImageVector, label: String, active: Boolean) {
    val colors = NexoraThemeTokens.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, contentDescription = null, tint = if (active) colors.ink else colors.mute, modifier = Modifier.size(14.dp))
        Text(
            text = label,
            fontSize = 8.5.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
            color = if (active) colors.ink else colors.mute
        )
    }
}

@Composable
fun SystemOnlineStatusRow(modifier: Modifier = Modifier) {
    val colors = NexoraThemeTokens.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(RefOnlineGreen)
        )
        Text(
            text = "All Systems Online",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            color = RefOnlineGreen
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = "${AiProvider.entries.size} Free APIs · ${StudioModelOption.entries.size} Models",
            fontSize = 11.sp,
            color = colors.mute
        )
    }
}
