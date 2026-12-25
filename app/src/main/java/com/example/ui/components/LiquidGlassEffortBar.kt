package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.EffortLevel
import com.example.ui.theme.GoogleBlue
import com.example.ui.theme.GoogleGreen
import com.example.ui.theme.GoogleRed
import com.example.ui.theme.GoogleYellow
import com.example.ui.theme.NexoraThemeTokens
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlin.math.roundToInt

/**
 * Translucent Liquid Glass minimal sliding control for Gemini thinking effort (Low · High · Max).
 * Supports both tap-to-select and smooth horizontal drag with haptic detents, specular top
 * highlights, subtle lens stretch while dragging, and dynamic tint shifting per effort level.
 */
@Composable
fun LiquidGlassEffortBar(
    selectedEffort: EffortLevel,
    onSelectEffort: (EffortLevel) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    showTagline: Boolean = true
) {
    val colors = NexoraThemeTokens.colors
    val isDark = colors.isDark
    val isCalm = NexoraThemeTokens.isCalm
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current

    val levels = EffortLevel.entries
    val selectedIndex = levels.indexOf(selectedEffort).coerceAtLeast(0)
    val latestOnSelect by rememberUpdatedState(onSelectEffort)
    val latestSelected by rememberUpdatedState(selectedEffort)

    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(selectedIndex.toFloat()) }

    val targetTint = when (selectedEffort) {
        EffortLevel.LOW -> GoogleGreen
        EffortLevel.HIGH -> GoogleBlue
        EffortLevel.MAX -> GoogleRed
    }
    val activeTint by animateColorAsState(
        targetValue = targetTint,
        animationSpec = if (isCalm) tween(0) else tween(260),
        label = "effort_tint"
    )

    val displayFraction by animateFloatAsState(
        targetValue = if (isDragging) dragFraction else selectedIndex.toFloat(),
        animationSpec = if (isCalm || isDragging) {
            tween(0)
        } else {
            spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium)
        },
        label = "effort_fraction"
    )

    val extraStretchDp by animateDpAsState(
        targetValue = if (isDragging && !isCalm) 8.dp else 0.dp,
        animationSpec = if (isCalm) tween(0) else spring(stiffness = Spring.StiffnessMediumLow),
        label = "effort_thumb_stretch"
    )

    val trackHeight = if (compact) 48.dp else 54.dp
    val trackPadding = 4.dp
    val pillRadius = 99.dp

    val trackBaseBrush = if (isDark) {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.14f),
                Color.White.copy(alpha = 0.06f)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.82f),
                colors.bg.copy(alpha = 0.65f)
            )
        )
    }

    val trackBorderColor = if (isDark) {
        Color.White.copy(alpha = 0.24f)
    } else {
        colors.ink.copy(alpha = 0.18f)
    }

    val ambientGlowBrush = Brush.horizontalGradient(
        colors = listOf(
            activeTint.copy(alpha = if (isDark) 0.18f else 0.14f),
            Color.Transparent,
            activeTint.copy(alpha = if (isDark) 0.22f else 0.16f)
        )
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackHeight)
                .testTag("effort_bar_liquid_glass")
                .clip(RoundedCornerShape(pillRadius))
                .background(trackBaseBrush)
                .background(ambientGlowBrush)
                .border(
                    width = 1.2.dp,
                    brush = Brush.horizontalGradient(
                        listOf(
                            GoogleBlue.copy(alpha = if (isDark) 0.55f else 0.42f),
                            GoogleRed.copy(alpha = if (isDark) 0.45f else 0.35f),
                            GoogleYellow.copy(alpha = if (isDark) 0.45f else 0.35f),
                            GoogleGreen.copy(alpha = if (isDark) 0.55f else 0.42f)
                        )
                    ),
                    shape = RoundedCornerShape(pillRadius)
                )
                .drawWithContent {
                    drawContent()
                    // Subtle glass top specular rim
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (isDark) 0.22f else 0.65f),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = size.height * 0.45f
                        ),
                        topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                        size = Size(size.width - 2.dp.toPx(), size.height * 0.42f),
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                    )
                }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val stepWidth = size.width / levels.size.toFloat()
                        val idx = (offset.x / stepWidth).toInt().coerceIn(0, levels.lastIndex)
                        val picked = levels[idx]
                        if (picked != latestSelected) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            latestOnSelect(picked)
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            val padPx = with(density) { trackPadding.toPx() }
                            val usable = (size.width - padPx * 2f).coerceAtLeast(1f)
                            val segWidth = usable / levels.size.toFloat()
                            dragFraction = ((offset.x - padPx - segWidth / 2f) / segWidth)
                                .coerceIn(0f, levels.lastIndex.toFloat())
                            val idx = dragFraction.roundToInt().coerceIn(0, levels.lastIndex)
                            val picked = levels[idx]
                            if (picked != latestSelected) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                latestOnSelect(picked)
                            }
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val padPx = with(density) { trackPadding.toPx() }
                            val usable = (size.width - padPx * 2f).coerceAtLeast(1f)
                            val segWidth = usable / levels.size.toFloat()
                            dragFraction = ((change.position.x - padPx - segWidth / 2f) / segWidth)
                                .coerceIn(0f, levels.lastIndex.toFloat())
                            val idx = dragFraction.roundToInt().coerceIn(0, levels.lastIndex)
                            val picked = levels[idx]
                            if (picked != latestSelected) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                latestOnSelect(picked)
                            }
                        },
                        onDragEnd = {
                            isDragging = false
                        },
                        onDragCancel = {
                            isDragging = false
                        }
                    )
                }
                .padding(trackPadding)
        ) {
            val segmentWidth = maxWidth / levels.size
            val thumbWidth = (segmentWidth + extraStretchDp).coerceAtMost(maxWidth)
            val maxOffset = (maxWidth - thumbWidth).coerceAtLeast(0.dp)
            val progressNorm = (displayFraction / levels.lastIndex.toFloat()).coerceIn(0f, 1f)
            val thumbOffsetX = maxOffset * progressNorm

            // Gliding Liquid Glass lens pill
            Box(
                modifier = Modifier
                    .offset(x = thumbOffsetX)
                    .width(thumbWidth)
                    .fillMaxHeight()
                    .shadow(
                        elevation = if (isDragging) 10.dp else 5.dp,
                        shape = RoundedCornerShape(pillRadius),
                        ambientColor = activeTint.copy(alpha = 0.45f),
                        spotColor = activeTint.copy(alpha = 0.50f)
                    )
                    .clip(RoundedCornerShape(pillRadius))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                activeTint.copy(alpha = if (isDark) 0.52f else 0.72f),
                                activeTint.copy(alpha = if (isDark) 0.30f else 0.46f)
                            )
                        )
                    )
                    .border(
                        width = 1.5.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (isDark) 0.75f else 0.92f),
                                activeTint.copy(alpha = 0.65f)
                            )
                        ),
                        shape = RoundedCornerShape(pillRadius)
                    )
                    .drawWithContent {
                        drawContent()
                        // Specular droplet glint on top half of lens
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = if (isDark) 0.38f else 0.60f),
                                    Color.Transparent
                                ),
                                startY = 0f,
                                endY = size.height * 0.55f
                            ),
                            topLeft = Offset(4.dp.toPx(), 1.5.dp.toPx()),
                            size = Size(
                                (size.width - 8.dp.toPx()).coerceAtLeast(0f),
                                size.height * 0.45f
                            ),
                            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                        )
                    }
            )

            // Stop Labels + minimal icons
            Row(modifier = Modifier.fillMaxSize()) {
                levels.forEach { level ->
                    val isSelected = level == selectedEffort
                    val labelColor = when {
                        isSelected && isDark -> Color.White
                        isSelected && !isDark -> colors.ink
                        else -> colors.mute
                    }
                    val icon = when (level) {
                        EffortLevel.LOW -> Icons.Rounded.Bolt
                        EffortLevel.HIGH -> Icons.Rounded.Psychology
                        EffortLevel.MAX -> Icons.Rounded.LocalFireDepartment
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("effort_option_${level.name.lowercase()}")
                            .semantics {
                                role = Role.RadioButton
                                selected = isSelected
                                contentDescription = "${level.label} effort: ${level.tagline}"
                            },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = labelColor,
                            modifier = Modifier.size(if (compact) 15.dp else 16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = level.label,
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            fontSize = if (compact) 12.sp else 13.sp,
                            color = labelColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (showTagline) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(activeTint, CircleShape)
                )
                Text(
                    text = "Power · ${selectedEffort.label} — ${selectedEffort.tagline}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.mute,
                    maxLines = 1
                )
            }
        }
    }
}
