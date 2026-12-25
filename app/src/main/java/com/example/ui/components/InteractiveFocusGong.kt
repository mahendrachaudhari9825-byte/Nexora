package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.NexoraThemeTokens
import kotlinx.coroutines.launch
import kotlin.math.sin

/**
 * Interactive suspended brass desk gong with a physics-based mallet striker.
 * Tapping or pulling the striker triggers an authentic resonant acoustic gong strike,
 * concentric soundwave ripple animations, spring wobble recoil, and haptic feedback.
 */
@Composable
fun InteractiveFocusGong(
    onGongStrike: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 68.dp,
    tint: Color = Color(0xFFFFC24D) // Radiant Brass
) {
    val colors = NexoraThemeTokens.colors
    val isCalm = NexoraThemeTokens.isCalm
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val gongSway = remember { Animatable(0f) }
    val strikerAngle = remember { Animatable(0f) }
    val shockwaveProgress = remember { Animatable(0f) }
    val shockwaveAlpha = remember { Animatable(0f) }

    fun triggerStrike() {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        onGongStrike()

        if (!isCalm) {
            scope.launch {
                // Striker strikes forward then bounces back with recoil spring
                strikerAngle.snapTo(-35f)
                strikerAngle.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
            scope.launch {
                // Gong body vibration & pendulum swing
                gongSway.snapTo(12f)
                gongSway.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = 140f
                    )
                )
            }
            scope.launch {
                shockwaveAlpha.snapTo(1f)
                shockwaveProgress.snapTo(0f)
                launch { shockwaveProgress.animateTo(1f, tween(850)) }
                shockwaveAlpha.animateTo(0f, tween(850))
            }
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .testTag("interactive_focus_gong")
            .semantics {
                contentDescription = "Interactive brass focus gong. Tap to strike for resonant sound and focus chime."
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = { triggerStrike() }
            )
            .pointerInput(Unit) {
                detectTapGestures { triggerStrike() }
            }
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = this.size.width
            val h = this.size.height

            // 1. Suspension Frame (wood / steel beam at top)
            val beamY = 6.dp.toPx()
            drawLine(
                color = colors.ink,
                start = Offset(4.dp.toPx(), beamY),
                end = Offset(w - 4.dp.toPx(), beamY),
                strokeWidth = 3.5.dp.toPx(),
                cap = StrokeCap.Round
            )

            // 2. Hanging Cords
            val gongCenter = Offset(w * 0.44f, h * 0.54f)
            val cordLeft = Offset(w * 0.30f, beamY)
            val cordRight = Offset(w * 0.58f, beamY)

            drawLine(
                color = colors.ink,
                start = cordLeft,
                end = Offset(gongCenter.x - 14.dp.toPx(), gongCenter.y - 12.dp.toPx()),
                strokeWidth = 1.8.dp.toPx()
            )
            drawLine(
                color = colors.ink,
                start = cordRight,
                end = Offset(gongCenter.x + 14.dp.toPx(), gongCenter.y - 12.dp.toPx()),
                strokeWidth = 1.8.dp.toPx()
            )

            // 3. Shockwave sound rings on strike
            if (shockwaveAlpha.value > 0.01f) {
                val ringRadius = (w * 0.28f) + (shockwaveProgress.value * w * 0.35f)
                drawCircle(
                    color = tint.copy(alpha = shockwaveAlpha.value * 0.65f),
                    center = gongCenter,
                    radius = ringRadius,
                    style = Stroke(width = 2.5.dp.toPx())
                )
                drawCircle(
                    color = colors.mint.copy(alpha = shockwaveAlpha.value * 0.35f),
                    center = gongCenter,
                    radius = ringRadius * 0.8f,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }

            // 4. Brass Gong Disc (with sway)
            rotate(gongSway.value, pivot = Offset(w * 0.44f, beamY)) {
                val gongRadius = w * 0.28f

                // Drop shadow
                drawCircle(
                    color = colors.shadow,
                    center = Offset(gongCenter.x + 2.5.dp.toPx(), gongCenter.y + 2.5.dp.toPx()),
                    radius = gongRadius
                )

                // Brass face gradient
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.9f),
                            tint,
                            Color(0xFFE5A118),
                            Color(0xFF8A5A00)
                        ),
                        center = Offset(gongCenter.x - 4.dp.toPx(), gongCenter.y - 4.dp.toPx()),
                        radius = gongRadius * 1.1f
                    ),
                    center = gongCenter,
                    radius = gongRadius
                )

                // Neo-Brutalist border
                drawCircle(
                    color = colors.ink,
                    center = gongCenter,
                    radius = gongRadius,
                    style = Stroke(width = 2.8.dp.toPx())
                )

                // Concentric hammered brass tone rings
                drawCircle(
                    color = Color(0xFF6B4500).copy(alpha = 0.55f),
                    center = gongCenter,
                    radius = gongRadius * 0.62f,
                    style = Stroke(width = 1.6.dp.toPx())
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.6f),
                    center = gongCenter,
                    radius = gongRadius * 0.28f,
                    style = Stroke(width = 1.4.dp.toPx())
                )

                // Central gong boss (raised center node)
                drawCircle(
                    color = Color(0xFFFFD54F),
                    center = gongCenter,
                    radius = gongRadius * 0.16f
                )
                drawCircle(
                    color = colors.ink,
                    center = gongCenter,
                    radius = gongRadius * 0.16f,
                    style = Stroke(width = 2.dp.toPx())
                )
            }

            // 5. Mallet Striker (hanging on right, swings into gong on strike)
            val strikerPivot = Offset(w * 0.84f, beamY + 4.dp.toPx())
            rotate(strikerAngle.value, pivot = strikerPivot) {
                val handleEnd = Offset(w * 0.72f, h * 0.72f)

                // Mallet handle
                drawLine(
                    color = colors.ink,
                    start = strikerPivot,
                    end = handleEnd,
                    strokeWidth = 2.6.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Mallet padded head
                drawCircle(
                    color = colors.coral,
                    center = handleEnd,
                    radius = 6.5.dp.toPx()
                )
                drawCircle(
                    color = colors.ink,
                    center = handleEnd,
                    radius = 6.5.dp.toPx(),
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }
    }
}
