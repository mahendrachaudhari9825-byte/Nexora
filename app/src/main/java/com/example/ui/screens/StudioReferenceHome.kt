package com.example.ui.screens

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.model.EffortLevel
import com.example.domain.model.StudioAttachment
import com.example.domain.model.StudioRunSettings
import com.example.ui.components.NexoraRibbonMark
import com.example.ui.theme.NexoraThemeTokens
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.StudioChampagne
import com.example.ui.theme.StudioElectricBlue
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioIndigo
import com.example.ui.theme.StudioLavenderSoft
import com.example.ui.theme.StudioPeriwinkle
import com.example.ui.theme.StudioRose
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val studioStarterPrompts = listOf(
    "Review my code before I ship it",
    "Architect an offline-first sync engine",
    "Should my next app use Compose or XML",
    "Spot the edge cases in my API schema"
)

@Composable
fun StudioReferenceTopBar(
    isDarkMode: Boolean,
    isCalmMode: Boolean,
    sessionsCount: Int,
    controlsActive: Boolean,
    onOpenQuickMenu: () -> Unit,
    onNewChat: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenProjects: () -> Unit,
    onOpenAiKeys: () -> Unit,
    onToggleLamp: () -> Unit,
    onToggleCalm: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NexoraThemeTokens.colors
    val isDark = colors.isDark
    val pillBg = if (isDark) Color(0xFF212126) else Color(0xFFECECF2)
    val pillBorder = if (isDark) Color(0xFF2E2E36) else Color(0xFFDCDCE6)
    var moreExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left rounded menu button
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(role = Role.Button, onClick = onOpenQuickMenu)
                .testTag("studio_menu_btn"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(pillBg)
                    .border(1.dp, pillBorder, RoundedCornerShape(11.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Menu,
                    contentDescription = "Open workspace menu",
                    tint = colors.ink,
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        Spacer(Modifier.width(8.dp))

        // Crisp title ("Studio" — replacing "Playground")
        Text(
            text = "Studio",
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 19.sp,
            letterSpacing = (-0.2).sp,
            color = colors.ink,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        // New chat (+)
        IconButton(
            onClick = onNewChat,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("studio_new_chat_btn")
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "New session",
                tint = colors.mute,
                modifier = Modifier.size(22.dp)
            )
        }

        // Overflow menu (⋮)
        Box {
            IconButton(
                onClick = { moreExpanded = true },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("studio_more_menu_btn")
            ) {
                Icon(
                    imageVector = Icons.Outlined.MoreVert,
                    contentDescription = "More options",
                    tint = colors.ink,
                    modifier = Modifier.size(21.dp)
                )
            }
            DropdownMenu(
                expanded = moreExpanded,
                onDismissRequest = { moreExpanded = false },
                containerColor = if (isDark) Color(0xFF1F1F26) else Color.White
            ) {
                DropdownMenuItem(
                    text = { Text("History ($sessionsCount)", color = colors.ink) },
                    leadingIcon = { Icon(Icons.Rounded.History, null, tint = colors.mute) },
                    onClick = { moreExpanded = false; onOpenHistory() }
                )
                DropdownMenuItem(
                    text = { Text("Projects", color = colors.ink) },
                    leadingIcon = { Icon(Icons.Rounded.AutoAwesome, null, tint = StudioPeriwinkle) },
                    onClick = { moreExpanded = false; onOpenProjects() }
                )
                DropdownMenuItem(
                    text = { Text("API Keys (12 Providers)", color = colors.ink) },
                    leadingIcon = { Icon(Icons.Outlined.Key, null, tint = StudioChampagne) },
                    onClick = { moreExpanded = false; onOpenAiKeys() }
                )
                DropdownMenuItem(
                    text = { Text(if (isDarkMode) "Switch to Light Mode" else "Switch to Dark Mode", color = colors.ink) },
                    leadingIcon = {
                        Icon(
                            if (isDarkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            null,
                            tint = colors.ink
                        )
                    },
                    onClick = { moreExpanded = false; onToggleLamp() }
                )
                DropdownMenuItem(
                    text = { Text(if (isCalmMode) "Enable Motion" else "Reduce Motion", color = colors.ink) },
                    onClick = { moreExpanded = false; onToggleCalm() }
                )
            }
        }

        // Right rounded sliders control button
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(role = Role.Button, onClick = onOpenSettings)
                .testTag("studio_run_settings_pill"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (controlsActive) StudioIndigo.copy(alpha = 0.25f) else pillBg)
                    .border(
                        1.dp,
                        if (controlsActive) StudioPeriwinkle else pillBorder,
                        RoundedCornerShape(11.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Tune,
                    contentDescription = "Model & run settings",
                    tint = if (controlsActive) StudioLavenderSoft else colors.ink,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun StudioReferenceHeroContent(
    settings: StudioRunSettings,
    isCalmMode: Boolean,
    onOpenModelPicker: () -> Unit,
    onCycleEffort: () -> Unit,
    onPickStarter: (String) -> Unit,
    onLearnMore: () -> Unit,
    onSelectTemplate: (title: String, prompt: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NexoraThemeTokens.colors
    val isDark = colors.isDark
    val pillBg = if (isDark) Color(0xFF1D1D22) else Color(0xFFF0F0F5)
    val pillBorder = if (isDark) Color(0xFF2D2D35) else Color(0xFFDCDCE6)
    val speedChipBg = if (isDark) Color(0xFF29253B) else Color(0xFFEBE7FB)
    val speedLabel = when (settings.effort) {
        EffortLevel.LOW -> "Fast"
        EffortLevel.HIGH -> "High"
        EffortLevel.MAX -> "Max"
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Spacer(Modifier.height(2.dp))

        // Brand mark + Wordmark (1/1 reference lockup)
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NexoraRibbonMark(modifier = Modifier.size(28.dp))
                Text(
                    text = "NEXORA",
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    letterSpacing = 0.8.sp,
                    color = colors.ink
                )
            }

            // Editorial display headline
            Text(
                text = "Build with\nNEXORA",
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 35.sp,
                lineHeight = 39.sp,
                letterSpacing = (-0.8).sp,
                color = colors.ink
            )
        }

        // Unified Model + Speed Pill (EXACT match to reference!)
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(pillBg)
                    .border(1.dp, pillBorder, RoundedCornerShape(999.dp))
                    .padding(start = 16.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clickable(role = Role.Button, onClick = onOpenModelPicker)
                        .testTag("studio_model_pill"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = StudioLavenderSoft,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = settings.model.shortName,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.5.sp,
                        color = colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Choose model",
                        tint = colors.mute,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .width(1.dp)
                        .height(22.dp)
                        .background(pillBorder)
                )

                // Speed / Effort cycle chip
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(34.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(speedChipBg)
                        .clickable(role = Role.Button, onClick = onCycleEffort)
                        .padding(horizontal = 12.dp)
                        .testTag("studio_speed_cycle_pill"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = StudioPeriwinkle,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = speedLabel,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = if (isDark) Color(0xFFE7E2FF) else StudioIndigo
                    )
                }
            }

            // Editorial description paragraph
            Text(
                text = "Cutting-edge intelligence, with speed and precision for everyday coding, synthesis, and multi-agent workflows.",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.5.sp,
                    lineHeight = 21.sp
                ),
                color = colors.mute
            )
        }

        // 4 clean borderless text starter prompts
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            studioStarterPrompts.forEach { prompt ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onPickStarter(prompt) }
                        .padding(vertical = 8.dp, horizontal = 2.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = prompt,
                        fontFamily = SpaceGroteskFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Normal,
                        color = colors.ink.copy(alpha = 0.88f)
                    )
                }
            }
        }

        // Outline Pill Button: Learn more ↗
        Row(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .height(44.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(if (isDark) Color(0xFF18181D) else Color.White)
                .border(1.dp, pillBorder, RoundedCornerShape(999.dp))
                .clickable(role = Role.Button, onClick = onLearnMore)
                .padding(horizontal = 20.dp)
                .testTag("studio_learn_more_btn"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Learn more",
                fontFamily = SpaceGroteskFontFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = colors.ink
            )
            Icon(
                imageVector = Icons.Rounded.NorthEast,
                contentDescription = null,
                tint = colors.mute,
                modifier = Modifier.size(15.dp)
            )
        }

        // Signature Glowing Featured Showcase Card (real generated editorial artwork!)
        val infinite = rememberInfiniteTransition(label = "showcase_glow")
        val glowPhase by if (!isCalmMode) {
            infinite.animateFloat(
                initialValue = 0f,
                targetValue = (2f * PI).toFloat(),
                animationSpec = infiniteRepeatable(
                    animation = tween(9000, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "glow_phase"
            )
        } else {
            remember { mutableFloatStateOf(0.4f) }
        }

        val dashboardPreview = if (LocalInspectionMode.current) {
            painterResource(R.drawable.img_template_dashboard_1798201195317)
        } else null
        val productPreview = if (LocalInspectionMode.current) {
            painterResource(R.drawable.img_template_product3d_1798201195333)
        } else null
        val eventPreview = if (LocalInspectionMode.current) {
            painterResource(R.drawable.img_template_event_1798201196033)
        } else null

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
                .drawBehind {
                    val w = size.width
                    val h = size.height
                    val haloAlpha = if (isDark) 0.34f else 0.22f
                    // Top-left soft indigo/electric blue glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(StudioElectricBlue.copy(alpha = haloAlpha), Color.Transparent),
                            center = Offset(w * (0.20f + 0.05f * cos(glowPhase)), h * 0.24f),
                            radius = w * 0.54f
                        ),
                        radius = w * 0.54f,
                        center = Offset(w * (0.20f + 0.05f * cos(glowPhase)), h * 0.24f)
                    )
                    // Top-right warm champagne glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(StudioChampagne.copy(alpha = haloAlpha * 0.92f), Color.Transparent),
                            center = Offset(w * (0.82f - 0.05f * sin(glowPhase)), h * 0.28f),
                            radius = w * 0.50f
                        ),
                        radius = w * 0.50f,
                        center = Offset(w * (0.82f - 0.05f * sin(glowPhase)), h * 0.28f)
                    )
                    // Bottom subtle emerald glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(StudioEmerald.copy(alpha = haloAlpha * 0.72f), Color.Transparent),
                            center = Offset(w * 0.65f, h * 0.92f),
                            radius = w * 0.50f
                        ),
                        radius = w * 0.50f,
                        center = Offset(w * 0.65f, h * 0.92f)
                    )
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color.White)
                    .border(1.dp, if (isDark) Color.White.copy(alpha = 0.22f) else pillBorder, RoundedCornerShape(22.dp))
                    .clickable {
                        onSelectTemplate(
                            "Interactive Data Dashboard",
                            "Design and build an interactive minimalist data dashboard in Jetpack Compose with a matrix activity grid, oversized key metric KPI card, dot heatmap, and crisp animated bar charts."
                        )
                    }
                    .testTag("showcase_dashboard_card")
            ) {
                AsyncImage(
                    model = R.drawable.img_template_dashboard_1798201195317,
                    contentDescription = "Interactive Data Dashboard Template",
                    placeholder = dashboardPreview,
                    error = dashboardPreview,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xD91A1A20))
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "Interactive Data Dashboard Template",
                        fontFamily = SpaceGroteskFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFF3F3F6),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 2 Side-by-Side Showcase Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ShowcaseMiniCard(
                imageRes = R.drawable.img_template_product3d_1798201195333,
                previewPainter = productPreview,
                label = "3D Product\nLanding Page",
                onClick = {
                    onSelectTemplate(
                        "3D Product Landing Page",
                        "Create a minimalist luxury product showcase screen with hero studio lighting, crisp typography, feature specs strip, and interactive purchase CTA."
                    )
                },
                modifier = Modifier.weight(1f)
            )
            ShowcaseMiniCard(
                imageRes = R.drawable.img_template_event_1798201196033,
                previewPainter = eventPreview,
                label = "Event &\nConference App",
                onClick = {
                    onSelectTemplate(
                        "Event & Conference App",
                        "Build a sleek tech conference schedule app with modular day tabs, keynote cards, speaker bios, and bookmarkable session reminders."
                    )
                },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun ShowcaseMiniCard(
    imageRes: Int,
    previewPainter: androidx.compose.ui.graphics.painter.Painter?,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = NexoraThemeTokens.colors.isDark
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White)
            .border(1.dp, if (isDark) Color.White.copy(alpha = 0.16f) else Color(0xFFDCDCE6), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = imageRes,
            contentDescription = label,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 3f)
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xDC18181E))
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text(
                text = label,
                fontFamily = SpaceGroteskFontFamily,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFFF3F3F6),
                maxLines = 2
            )
        }
    }
}

/**
 * 1/1 reference bottom prompt composer anchored right above the docked navigation bar.
 */
@Composable
fun StudioReferenceBottomComposer(
    draft: String,
    attachments: List<StudioAttachment>,
    searchEnabled: Boolean,
    isStreaming: Boolean,
    onDraftChange: (String) -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onOpenAttachments: () -> Unit,
    onToggleSearch: () -> Unit,
    onOpenQuickHub: () -> Unit,
    onVoicePrompt: () -> Unit,
    onRunOrStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NexoraThemeTokens.colors
    val isDark = colors.isDark
    val surfaceBg = if (isDark) Color(0xFF1A1A20) else Color.White
    val borderColor = if (isDark) Color(0xFF2B2B34) else Color(0xFFE0E0E8)
    val btnBg = if (isDark) Color(0xFF24242B) else Color(0xFFF1F1F6)
    val canSend = draft.isNotBlank() || attachments.isNotEmpty()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 18.dp, bottomEnd = 18.dp))
            .background(surfaceBg)
            .border(
                width = 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 18.dp, bottomEnd = 18.dp)
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Optional attachment chips
        AnimatedVisibility(visible = attachments.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                attachments.forEach { att ->
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(btnBg)
                            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (att.previewUri != null) {
                            AsyncImage(
                                model = Uri.parse(att.previewUri),
                                contentDescription = att.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(20.dp).clip(RoundedCornerShape(5.dp))
                            )
                        }
                        Text(
                            att.displayName.take(16),
                            fontSize = 11.sp,
                            color = colors.ink,
                            maxLines = 1
                        )
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(22.dp)
                                .clickable { onRemoveAttachment(att.id) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.Close, "Remove ${att.displayName}", tint = StudioRose, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }

        // Borderless prompt input area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 36.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (draft.isEmpty()) {
                Text(
                    text = "Start typing a prompt",
                    fontSize = 16.sp,
                    color = colors.mute.copy(alpha = 0.72f)
                )
            }
            BasicTextField(
                value = draft,
                onValueChange = onDraftChange,
                textStyle = TextStyle(
                    color = colors.ink,
                    fontSize = 16.sp,
                    lineHeight = 22.sp
                ),
                cursorBrush = SolidColor(StudioPeriwinkle),
                maxLines = 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("studio_prompt_input")
            )
        }

        // Bottom toolbar row: [+] [search] [grid] ···· [mic] [Run]
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                CircularComposerIcon(
                    icon = Icons.Rounded.Add,
                    contentDescription = "Attach file or image",
                    active = false,
                    bg = btnBg,
                    onClick = onOpenAttachments,
                    testTag = "studio_attach_btn"
                )
                CircularComposerIcon(
                    icon = if (searchEnabled) Icons.Rounded.Public else Icons.Outlined.SearchOff,
                    contentDescription = if (searchEnabled) "Disable web search" else "Enable web search",
                    active = searchEnabled,
                    bg = btnBg,
                    onClick = onToggleSearch,
                    testTag = "studio_search_toggle"
                )
                CircularComposerIcon(
                    icon = Icons.Outlined.GridView,
                    contentDescription = "Tools & templates",
                    active = false,
                    bg = btnBg,
                    onClick = onOpenQuickHub,
                    testTag = "studio_tools_grid_btn"
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onVoicePrompt,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("studio_mic_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Mic,
                        contentDescription = "Voice input",
                        tint = colors.mute,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(38.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            when {
                                isStreaming -> StudioRose
                                canSend -> StudioIndigo
                                else -> btnBg
                            }
                        )
                        .clickable(
                            enabled = isStreaming || canSend,
                            role = Role.Button,
                            onClick = onRunOrStop
                        )
                        .padding(horizontal = 20.dp)
                        .testTag(if (isStreaming) "studio_stop_btn" else "studio_run_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isStreaming) {
                            Icon(Icons.Rounded.Stop, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Text("Stop", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, color = Color.White)
                        } else {
                            Text(
                                "Run",
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp,
                                color = if (canSend) Color.White else colors.mute
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CircularComposerIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    active: Boolean,
    bg: Color,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = NexoraThemeTokens.colors
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(if (active) StudioIndigo.copy(alpha = 0.24f) else bg)
                .border(
                    width = if (active) 1.dp else 0.dp,
                    color = if (active) StudioPeriwinkle else Color.Transparent,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) StudioLavenderSoft else colors.ink.copy(alpha = 0.85f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
