package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ui.theme.NexoraLampGlowWarm
import com.example.ui.theme.NexoraLampShadeDark
import com.example.ui.theme.NexoraLampShadeLight
import com.example.ui.theme.NexoraThemeTokens
import kotlinx.coroutines.launch

/**
 * Signature animated hanging pull-cord lamp in the top header.
 * Users can tap or pull the beaded cord downward to switch light/dark mode
 * with spring sway physics, warm filament glow cone, haptics, and custom PCM sound.
 */
@Composable
fun HangingLampToggle(
    isDarkMode: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NexoraThemeTokens.colors
    val isCalm = NexoraThemeTokens.isCalm
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val isLit = !isDarkMode
    val currentOnToggle by androidx.compose.runtime.rememberUpdatedState(onToggle)
    val currentIsCalm by androidx.compose.runtime.rememberUpdatedState(isCalm)
    var dragPullPx by remember { mutableFloatStateOf(0f) }
    val pullStretch = remember { Animatable(0f) }
    val swayAngle = remember { Animatable(0f) }

    val glowAlpha by animateFloatAsState(
        targetValue = if (isLit) 1f else 0f,
        animationSpec = tween(durationMillis = if (isCalm) 0 else 280),
        label = "lamp_glow"
    )
    val shadeColor by animateColorAsState(
        targetValue = if (isLit) NexoraLampShadeLight else NexoraLampShadeDark,
        animationSpec = tween(durationMillis = if (isCalm) 0 else 240),
        label = "lamp_shade_color"
    )
    val bulbColor by animateColorAsState(
        targetValue = if (isLit) NexoraLampGlowWarm else colors.mute.copy(alpha = 0.45f),
        animationSpec = tween(durationMillis = if (isCalm) 0 else 200),
        label = "lamp_bulb_color"
    )

    fun triggerPullBounce() {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        currentOnToggle()
        if (!currentIsCalm) {
            scope.launch {
                pullStretch.snapTo(1f)
                pullStretch.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
            scope.launch {
                swayAngle.animateTo(11f, tween(95))
                swayAngle.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = 190f
                    )
                )
            }
        }
    }

    LaunchedEffect(isDarkMode) {
        if (!isCalm) {
            swayAngle.animateTo(if (isDarkMode) -7f else 7f, tween(80))
            swayAngle.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = 180f
                )
            )
        }
    }

    val cd = if (isLit) {
        "Hanging lamp is on, light mode active. Pull or tap to switch to dark mode."
    } else {
        "Hanging lamp is off, dark mode active. Pull or tap to switch to light mode."
    }

    Box(
        modifier = modifier
            .size(width = 58.dp, height = 66.dp)
            .testTag("lamp_theme_toggle")
            .semantics { contentDescription = cd }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Switch,
                onClick = { triggerPullBounce() }
            )
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { dragPullPx = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        dragPullPx = (dragPullPx + dragAmount).coerceIn(0f, 34f)
                    },
                    onDragEnd = {
                        if (dragPullPx > 10f) {
                            triggerPullBounce()
                        }
                        dragPullPx = 0f
                    },
                    onDragCancel = { dragPullPx = 0f }
                )
            }
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val pivot = Offset(size.width * 0.48f, 2.dp.toPx())
            val strokeW = 2.4.dp.toPx()
            val extraCord = (dragPullPx * 0.42f).coerceAtMost(14f) + (pullStretch.value * 11.dp.toPx())

            rotate(degrees = swayAngle.value, pivot = pivot) {
                val centerX = pivot.x
                val shadeTopY = 17.dp.toPx()
                val shadeBottomY = 34.dp.toPx()
                val shadeHalfTop = 6.dp.toPx()
                val shadeHalfBottom = 17.dp.toPx()

                // 1. Soft radial warm light cone when ON (Light Mode)
                if (glowAlpha > 0.01f) {
                    val conePath = Path().apply {
                        moveTo(centerX - shadeHalfBottom + 2.dp.toPx(), shadeBottomY)
                        lineTo(centerX + shadeHalfBottom - 2.dp.toPx(), shadeBottomY)
                        lineTo(centerX + 28.dp.toPx(), size.height + 6.dp.toPx())
                        lineTo(centerX - 28.dp.toPx(), size.height + 6.dp.toPx())
                        close()
                    }
                    drawPath(
                        path = conePath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                NexoraLampGlowWarm.copy(alpha = 0.55f * glowAlpha),
                                colors.amber.copy(alpha = 0.16f * glowAlpha),
                                Color.Transparent
                            ),
                            startY = shadeBottomY,
                            endY = size.height + 4.dp.toPx()
                        )
                    )
                    // Ambient halo behind bulb
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                NexoraLampGlowWarm.copy(alpha = 0.65f * glowAlpha),
                                Color.Transparent
                            ),
                            center = Offset(centerX, shadeBottomY + 4.dp.toPx()),
                            radius = 24.dp.toPx()
                        ),
                        radius = 24.dp.toPx(),
                        center = Offset(centerX, shadeBottomY + 4.dp.toPx())
                    )
                }

                // 2. Ceiling cap + hanging wire
                drawRoundRect(
                    color = colors.ink,
                    topLeft = Offset(centerX - 8.dp.toPx(), 0f),
                    size = Size(16.dp.toPx(), 4.dp.toPx())
                )
                drawLine(
                    color = colors.ink,
                    start = Offset(centerX, 3.dp.toPx()),
                    end = Offset(centerX, shadeTopY),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )

                // 3. Beaded pull-cord (hangs on right side inside shade)
                val cordX = centerX + 9.dp.toPx()
                val cordStartY = shadeBottomY - 1.dp.toPx()
                val cordEndY = 48.dp.toPx() + extraCord
                drawLine(
                    color = colors.ink,
                    start = Offset(cordX, cordStartY),
                    end = Offset(cordX, cordEndY),
                    strokeWidth = 1.9.dp.toPx(),
                    cap = StrokeCap.Round
                )
                // Little beads along the cord
                listOf(0.35f, 0.68f).forEach { frac ->
                    val beadY = cordStartY + (cordEndY - cordStartY) * frac
                    drawCircle(
                        color = if (isLit) colors.amber else colors.violet,
                        radius = 2.dp.toPx(),
                        center = Offset(cordX, beadY)
                    )
                }
                // Pull-knob handle
                drawCircle(
                    color = if (isLit) colors.amber else colors.violet,
                    radius = 4.6.dp.toPx(),
                    center = Offset(cordX, cordEndY + 2.dp.toPx())
                )
                drawCircle(
                    color = colors.ink,
                    radius = 4.6.dp.toPx(),
                    center = Offset(cordX, cordEndY + 2.dp.toPx()),
                    style = Stroke(width = 2.dp.toPx())
                )

                // 4. Glowing bulb peeking beneath dome
                drawCircle(
                    color = bulbColor,
                    radius = 6.2.dp.toPx(),
                    center = Offset(centerX, shadeBottomY + 1.5.dp.toPx())
                )
                drawCircle(
                    color = colors.ink,
                    radius = 6.2.dp.toPx(),
                    center = Offset(centerX, shadeBottomY + 1.5.dp.toPx()),
                    style = Stroke(width = 2.dp.toPx())
                )

                // 5. Neo-Brutalist dome shade with hard shadow offset
                val shadePath = Path().apply {
                    moveTo(centerX - shadeHalfTop, shadeTopY)
                    lineTo(centerX + shadeHalfTop, shadeTopY)
                    quadraticTo(
                        centerX + shadeHalfBottom * 0.9f,
                        shadeTopY + 3.dp.toPx(),
                        centerX + shadeHalfBottom,
                        shadeBottomY
                    )
                    lineTo(centerX - shadeHalfBottom, shadeBottomY)
                    quadraticTo(
                        centerX - shadeHalfBottom * 0.9f,
                        shadeTopY + 3.dp.toPx(),
                        centerX - shadeHalfTop,
                        shadeTopY
                    )
                    close()
                }
                // Shade fill
                drawPath(path = shadePath, color = shadeColor)
                // Gloss strip
                drawLine(
                    color = Color.White.copy(alpha = if (isLit) 0.7f else 0.16f),
                    start = Offset(centerX - 6.dp.toPx(), shadeTopY + 5.dp.toPx()),
                    end = Offset(centerX - 10.dp.toPx(), shadeBottomY - 4.dp.toPx()),
                    strokeWidth = 2.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
                // Thick ink outline
                drawPath(
                    path = shadePath,
                    color = colors.ink,
                    style = Stroke(width = strokeW, join = StrokeJoin.Round)
                )

                // Tiny filament sparkle lines when lit
                if (glowAlpha > 0.3f) {
                    val sparkColor = colors.ink.copy(alpha = 0.75f * glowAlpha)
                    val rayStart = 9.dp.toPx()
                    val rayEnd = 12.5.dp.toPx()
                    listOf(
                        Offset(-0.6f, 0.8f),
                        Offset(0f, 1f),
                        Offset(0.55f, 0.84f)
                    ).forEach { dir ->
                        val c = Offset(centerX, shadeBottomY + 2.dp.toPx())
                        drawLine(
                            color = sparkColor,
                            start = c + dir * rayStart,
                            end = c + dir * rayEnd,
                            strokeWidth = 1.6.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }
    }
}
