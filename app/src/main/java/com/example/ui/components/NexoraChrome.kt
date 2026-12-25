package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.MenuOpen
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.GoogleBlue
import com.example.ui.theme.GoogleGreen
import com.example.ui.theme.GoogleRed
import com.example.ui.theme.GoogleYellow
import com.example.ui.theme.NexoraThemeTokens
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.viewmodel.NexoraTab
import com.google.firebase.Timestamp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private fun iconForTab(tab: NexoraTab, selected: Boolean): ImageVector = when (tab) {
    NexoraTab.LAB -> if (selected) Icons.Rounded.AutoAwesome else Icons.Outlined.AutoAwesome
    NexoraTab.CRAFT -> if (selected) Icons.Rounded.Code else Icons.Outlined.Code
    NexoraTab.FORGE -> if (selected) Icons.Rounded.Hub else Icons.Outlined.Hub
    NexoraTab.HUB -> if (selected) Icons.Rounded.Explore else Icons.Outlined.Explore
    NexoraTab.ME -> if (selected) Icons.Rounded.Dashboard else Icons.Outlined.Dashboard
}

private fun googleColorForIndex(index: Int): Color = when (index % 4) {
    0 -> com.example.ui.theme.StudioPeriwinkle
    1 -> com.example.ui.theme.StudioElectricBlue
    2 -> com.example.ui.theme.StudioEmerald
    else -> com.example.ui.theme.StudioChampagne
}

/**
 * Geometric purple-indigo gradient "N" ribbon mark inspired by the Studio reference header.
 */
@Composable
fun NexoraRibbonMark(
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val gradMain = Brush.linearGradient(
            colors = listOf(
                com.example.ui.theme.StudioIndigo,
                com.example.ui.theme.StudioPeriwinkle,
                com.example.ui.theme.StudioElectricBlue
            ),
            start = Offset(0f, 0f),
            end = Offset(w, h)
        )
        val leftBar = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.12f, h * 0.88f)
            lineTo(w * 0.12f, h * 0.14f)
            lineTo(w * 0.32f, h * 0.14f)
            lineTo(w * 0.32f, h * 0.88f)
            close()
        }
        val rightBar = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.68f, h * 0.88f)
            lineTo(w * 0.68f, h * 0.14f)
            lineTo(w * 0.88f, h * 0.14f)
            lineTo(w * 0.88f, h * 0.88f)
            close()
        }
        val diagRibbon = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.12f, h * 0.14f)
            lineTo(w * 0.34f, h * 0.14f)
            lineTo(w * 0.88f, h * 0.88f)
            lineTo(w * 0.66f, h * 0.88f)
            close()
        }
        drawPath(leftBar, brush = gradMain)
        drawPath(rightBar, brush = gradMain)
        drawPath(
            diagRibbon,
            brush = Brush.linearGradient(
                colors = listOf(
                    com.example.ui.theme.StudioLavenderSoft,
                    com.example.ui.theme.StudioIndigo
                ),
                start = Offset(w * 0.15f, h * 0.1f),
                end = Offset(w * 0.85f, h * 0.9f)
            )
        )
    }
}

@Composable
fun NexoraHeader(
    isDarkMode: Boolean,
    isCalmMode: Boolean,
    accessBadgeText: String,
    onToggleLamp: () -> Unit,
    onToggleCalm: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NexoraThemeTokens.colors
    val isDark = colors.isDark
    val logoScale = remember { Animatable(if (isCalmMode) 1f else 0.72f) }

    LaunchedEffect(Unit) {
        if (!isCalmMode) {
            logoScale.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 240f))
        } else {
            logoScale.snapTo(1f)
        }
    }

    val infinite = rememberInfiniteTransition(label = "google_ring")
    val ringPhase by if (!isCalmMode) {
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(7500, easing = LinearEasing)),
            label = "ring_phase"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Clean purple-indigo geometric "N" ribbon mark matching the reference design
        Box(
            modifier = Modifier
                .size(34.dp)
                .scale(logoScale.value),
            contentAlignment = Alignment.Center
        ) {
            NexoraRibbonMark(modifier = Modifier.size(26.dp))
        }

        Spacer(Modifier.width(8.dp))

        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "NEXORA",
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.5.sp,
                    letterSpacing = 0.6.sp,
                    color = colors.ink,
                    maxLines = 1
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (isDark) com.example.ui.theme.StudioIndigo.copy(alpha = 0.24f)
                            else com.example.ui.theme.RefSelectionBlueBgLight
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = accessBadgeText.ifBlank { "Studio" }.take(10),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) com.example.ui.theme.StudioLavenderSoft else com.example.ui.theme.StudioIndigo,
                        maxLines = 1
                    )
                }
            }
            Text(
                text = "Command Workspace",
                fontSize = 10.5.sp,
                color = colors.mute,
                maxLines = 1
            )
        }

        Spacer(Modifier.weight(1f))

        // Signature animated hanging pull-cord lamp dark/light mode switch
        HangingLampToggle(
            isDarkMode = isDarkMode,
            onToggle = onToggleLamp
        )

        Spacer(Modifier.width(2.dp))

        // Reduce motion toggle (>=48dp touch target)
        Box(
            modifier = Modifier
                .size(48.dp)
                .testTag("reduce_motion_button")
                .semantics {
                    contentDescription = if (isCalmMode) "Resume animations" else "Pause animations"
                }
                .clip(CircleShape)
                .clickable(role = Role.Switch, onClick = onToggleCalm),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(if (isCalmMode) GoogleGreen.copy(alpha = 0.2f) else colors.card.copy(alpha = 0.85f))
                    .border(
                        width = 1.dp,
                        color = if (isCalmMode) GoogleGreen else colors.ink.copy(alpha = if (isDark) 0.16f else 0.12f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isCalmMode) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                    contentDescription = null,
                    tint = if (isCalmMode) GoogleGreen else colors.ink,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Non-floating, edge-to-edge bottom-docked Minimal Liquid Glass Navigation Bar with continuously
 * flowing Google Blue (#4285F4), Red (#EA4335), Yellow (#FBBC05), and Green (#34A853) spectrum
 * aura, crisp upper refraction hairline, specular shimmer sweep, spring-sliding active capsule,
 * and smooth horizontal drag scrubbing.
 */
@Composable
fun NexoraBottomNav(
    activeTab: NexoraTab,
    onSelectTab: (NexoraTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NexoraThemeTokens.colors
    val isDark = colors.isDark
    val isCalm = NexoraThemeTokens.isCalm
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val tabs = NexoraTab.entries
    val selectedIndex = tabs.indexOf(activeTab).coerceAtLeast(0)

    val latestOnSelect by rememberUpdatedState(onSelectTab)
    val latestActive by rememberUpdatedState(activeTab)
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(selectedIndex.toFloat()) }

    val infinite = rememberInfiniteTransition(label = "google_liquid_glass")
    val flowPhase by if (!isCalm) {
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 6200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "google_flow"
        )
    } else {
        remember { mutableFloatStateOf(0.15f) }
    }

    val shimmerX by if (!isCalm) {
        infinite.animateFloat(
            initialValue = -0.35f,
            targetValue = 1.35f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "glass_shimmer"
        )
    } else {
        remember { mutableFloatStateOf(-1f) }
    }

    val displayFraction by animateFloatAsState(
        targetValue = if (isDragging) dragFraction else selectedIndex.toFloat(),
        animationSpec = if (isCalm || isDragging) {
            tween(0)
        } else {
            spring(dampingRatio = 0.66f, stiffness = Spring.StiffnessMediumLow)
        },
        label = "nav_glass_slide"
    )

    val pillStretchDp by animateDpAsState(
        targetValue = if (isDragging && !isCalm) 10.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium),
        label = "nav_pill_stretch"
    )

    val activeAccent by animateColorAsState(
        targetValue = googleColorForIndex(selectedIndex),
        animationSpec = if (isCalm) tween(0) else tween(300),
        label = "nav_active_accent"
    )

    // Flush full-width liquid glass sheet touching the bottom edge of the screen
    Box(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                val w = size.width
                val h = size.height

                // Frosted obsidian/alabaster base extending cleanly to screen bottom
                drawRect(
                    color = if (isDark) Color(0xF2121216) else Color(0xF5FFFFFF),
                    size = size
                )

                // Refined flowing Indigo -> Periwinkle -> Electric Blue -> Emerald sheen
                val shift = flowPhase * w * 2f
                val spectrumColors = listOf(
                    com.example.ui.theme.StudioIndigo,
                    com.example.ui.theme.StudioPeriwinkle,
                    com.example.ui.theme.StudioElectricBlue,
                    com.example.ui.theme.StudioEmerald,
                    com.example.ui.theme.StudioIndigo,
                    com.example.ui.theme.StudioPeriwinkle,
                    com.example.ui.theme.StudioElectricBlue,
                    com.example.ui.theme.StudioEmerald
                )
                drawRect(
                    brush = Brush.linearGradient(
                        colors = spectrumColors.map { it.copy(alpha = if (isDark) 0.11f else 0.06f) },
                        start = Offset(-shift, 0f),
                        end = Offset(w * 2f - shift, h)
                    ),
                    size = size
                )

                // Subtle moving liquid pools
                val theta = flowPhase * 2f * PI.toFloat()
                val poolAlpha = if (isDark) 0.12f else 0.07f
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(com.example.ui.theme.StudioIndigo.copy(alpha = poolAlpha), Color.Transparent),
                        center = Offset(w * (0.22f + 0.14f * cos(theta)), h * 0.45f),
                        radius = w * 0.34f
                    ),
                    radius = w * 0.34f,
                    center = Offset(w * (0.22f + 0.14f * cos(theta)), h * 0.45f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(com.example.ui.theme.StudioElectricBlue.copy(alpha = poolAlpha * 0.9f), Color.Transparent),
                        center = Offset(w * (0.58f + 0.12f * sin(theta)), h * 0.42f),
                        radius = w * 0.30f
                    ),
                    radius = w * 0.30f,
                    center = Offset(w * (0.58f + 0.12f * sin(theta)), h * 0.42f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(com.example.ui.theme.StudioEmerald.copy(alpha = poolAlpha * 0.7f), Color.Transparent),
                        center = Offset(w * (0.84f - 0.10f * cos(theta)), h * 0.46f),
                        radius = w * 0.28f
                    ),
                    radius = w * 0.28f,
                    center = Offset(w * (0.84f - 0.10f * cos(theta)), h * 0.46f)
                )

                // Delicate diagonal specular sweep
                if (!isCalm && shimmerX in -0.35f..1.35f) {
                    val sx = shimmerX * w
                    drawRect(
                        brush = Brush.linearGradient(
                            listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = if (isDark) 0.06f else 0.26f),
                                Color.Transparent
                            ),
                            start = Offset(sx - 68.dp.toPx(), 0f),
                            end = Offset(sx + 68.dp.toPx(), h)
                        ),
                        size = size
                    )
                }

                // Crisp top edge hairline border
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            com.example.ui.theme.StudioIndigo.copy(alpha = 0.45f),
                            com.example.ui.theme.StudioPeriwinkle.copy(alpha = 0.42f),
                            com.example.ui.theme.StudioElectricBlue.copy(alpha = 0.38f),
                            com.example.ui.theme.StudioEmerald.copy(alpha = 0.32f),
                            com.example.ui.theme.StudioIndigo.copy(alpha = 0.45f)
                        ),
                        startX = -w * flowPhase,
                        endX = w * (2f - flowPhase)
                    ),
                    start = Offset(0f, 0.5.dp.toPx()),
                    end = Offset(w, 0.5.dp.toPx()),
                    strokeWidth = 1.dp.toPx()
                )

                // Ultra-clean white upper refraction highlight
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = if (isDark) 0.32f else 0.90f),
                            Color.Transparent
                        )
                    ),
                    start = Offset(w * 0.12f, 2.dp.toPx()),
                    end = Offset(w * 0.88f, 2.dp.toPx()),
                    strokeWidth = 0.8.dp.toPx()
                )
            }
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .height(54.dp)
                .pointerInput(tabs.size) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            val slotW = (size.width / tabs.size.toFloat()).coerceAtLeast(1f)
                            dragFraction = ((offset.x / slotW) - 0.5f).coerceIn(0f, (tabs.size - 1).toFloat())
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val slotW = (size.width / tabs.size.toFloat()).coerceAtLeast(1f)
                            val nextFraction = ((change.position.x / slotW) - 0.5f).coerceIn(0f, (tabs.size - 1).toFloat())
                            val prevRounded = dragFraction.roundToInt().coerceIn(0, tabs.size - 1)
                            val nextRounded = nextFraction.roundToInt().coerceIn(0, tabs.size - 1)
                            dragFraction = nextFraction
                            if (nextRounded != prevRounded) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (tabs[nextRounded] != latestActive) {
                                    latestOnSelect(tabs[nextRounded])
                                }
                            }
                        },
                        onDragEnd = {
                            val idx = dragFraction.roundToInt().coerceIn(0, tabs.size - 1)
                            isDragging = false
                            if (tabs[idx] != latestActive) {
                                latestOnSelect(tabs[idx])
                            }
                        },
                        onDragCancel = { isDragging = false }
                    )
                }
        ) {
            val pillWidth = maxWidth / tabs.size
            val clampedOffsetDp = with(density) {
                (pillWidth.toPx() * displayFraction - (pillStretchDp.toPx() / 2f))
                    .coerceIn(0f, (maxWidth.toPx() - pillWidth.toPx()).coerceAtLeast(0f))
                    .toDp()
            }

            // Spring-sliding liquid glass frosted indicator capsule
            Box(
                modifier = Modifier
                    .offset(x = clampedOffsetDp)
                    .width((pillWidth + pillStretchDp).coerceAtMost(maxWidth))
                    .fillMaxHeight()
                    .padding(horizontal = 3.dp, vertical = 2.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .drawBehind {
                        val r = CornerRadius(18.dp.toPx(), 18.dp.toPx())
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = if (isDark) {
                                    listOf(
                                        Color.White.copy(alpha = 0.22f),
                                        Color.White.copy(alpha = 0.09f)
                                    )
                                } else {
                                    listOf(
                                        Color.White.copy(alpha = 0.94f),
                                        Color.White.copy(alpha = 0.68f)
                                    )
                                }
                            ),
                            cornerRadius = r
                        )
                        drawRoundRect(
                            color = activeAccent.copy(alpha = if (isDark) 0.56f else 0.44f),
                            style = Stroke(width = 1.dp.toPx()),
                            cornerRadius = r
                        )
                        // Tiny glowing top active accent bar
                        drawLine(
                            color = activeAccent.copy(alpha = 0.95f),
                            start = Offset(size.width * 0.28f, 1.5.dp.toPx()),
                            end = Offset(size.width * 0.72f, 1.5.dp.toPx()),
                            strokeWidth = 2.dp.toPx()
                        )
                    }
            )

            Row(modifier = Modifier.fillMaxSize()) {
                tabs.forEachIndexed { idx, tab ->
                    val selected = tab == activeTab
                    val icon = iconForTab(tab, selected)
                    val tabAccent = googleColorForIndex(idx)
                    val tint by animateColorAsState(
                        targetValue = when {
                            selected && isDark -> Color.White
                            selected && !isDark -> Color(0xFF101216)
                            isDark -> Color.White.copy(alpha = 0.68f)
                            else -> Color(0xFF282B33).copy(alpha = 0.76f)
                        },
                        animationSpec = tween(if (isCalm) 0 else 200),
                        label = "tab_tint"
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.14f else 0.96f,
                        animationSpec = spring(dampingRatio = 0.58f, stiffness = 380f),
                        label = "tab_scale"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("nav_tab_${tab.name.lowercase()}")
                            .semantics {
                                this.selected = selected
                                this.contentDescription = "${tab.label} tab"
                            }
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Tab,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectTab(tab)
                                }
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) tabAccent else tint,
                            modifier = Modifier
                                .size(21.dp)
                                .scale(iconScale)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 10.sp,
                                letterSpacing = 0.25.sp
                            ),
                            color = tint,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Collapsible Left Navigation Rail for tablet / foldable / wide landscape multi-pane workbench.
 */
@Composable
fun NexoraNavigationRail(
    activeTab: NexoraTab,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onSelectTab: (NexoraTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NexoraThemeTokens.colors
    val isDark = colors.isDark
    val railWidth by animateDpAsState(
        targetValue = if (expanded) 168.dp else 72.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 340f),
        label = "rail_width"
    )

    Column(
        modifier = modifier
            .width(railWidth)
            .fillMaxHeight()
            .background(if (isDark) Color(0xFF0E1015) else Color(0xFFF0F2F5))
            .border(
                width = 1.dp,
                color = colors.ink.copy(alpha = if (isDark) 0.12f else 0.08f),
                shape = RoundedCornerShape(0.dp)
            )
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = if (expanded) Alignment.Start else Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onToggleExpand),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (expanded) Icons.Outlined.MenuOpen else Icons.Rounded.Menu,
                contentDescription = if (expanded) "Collapse rail" else "Expand rail",
                tint = colors.ink,
                modifier = Modifier.size(22.dp)
            )
        }

        Spacer(Modifier.height(4.dp))

        NexoraTab.entries.forEachIndexed { idx, tab ->
            val selected = tab == activeTab
            val accent = googleColorForIndex(idx)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (selected) accent.copy(alpha = if (isDark) 0.22f else 0.14f) else Color.Transparent)
                    .clickable(role = Role.Tab, onClick = { onSelectTab(tab) })
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (expanded) Arrangement.Start else Arrangement.Center
            ) {
                Icon(
                    imageVector = iconForTab(tab, selected),
                    contentDescription = tab.label,
                    tint = if (selected) accent else colors.mute,
                    modifier = Modifier.size(21.dp)
                )
                if (expanded) {
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = tab.label,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 13.sp,
                        color = if (selected) colors.ink else colors.mute,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

fun formatRelativeTimestamp(ts: Timestamp?): String {
    if (ts == null) return "just now"
    val diffSec = ((System.currentTimeMillis() - ts.toDate().time) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "just now"
        diffSec < 3600L -> "${diffSec / 60L}m ago"
        diffSec < 86_400L -> "${diffSec / 3600L}h ago"
        diffSec < 172_800L -> "yesterday"
        else -> "${diffSec / 86_400L}d ago"
    }
}
