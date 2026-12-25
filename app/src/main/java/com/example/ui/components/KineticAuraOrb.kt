package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.NexoraThemeTokens
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class CreatorVibe(
    val label: String,
    val title: String,
    val description: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val glowColor: Color,
    val semitone: Int
) {
    HYPER_FOCUS(
        label = "HYPER FOCUS",
        title = "Speed & Output",
        description = "High-energy mental acceleration",
        primaryColor = Color(0xFF8B7CFF), // Violet
        secondaryColor = Color(0xFF00E5FF), // Cyan
        glowColor = Color(0xFF8B7CFF),
        semitone = 0
    ),
    ZEN_FLOW(
        label = "ZEN FLOW",
        title = "Deep Synthesis",
        description = "Calm clarity & clean architecture",
        primaryColor = Color(0xFF00E5A3), // Mint
        secondaryColor = Color(0xFF26A69A), // Teal
        glowColor = Color(0xFF00E5A3),
        semitone = 2
    ),
    CHAOS_SOLVER(
        label = "CHAOS SOLVER",
        title = "Bold & Disruptive",
        description = "Unsticking tough edge cases & blockers",
        primaryColor = Color(0xFFFF5252), // Coral
        secondaryColor = Color(0xFFFFC24D), // Amber
        glowColor = Color(0xFFFF5252),
        semitone = 4
    ),
    TITAN_POWER(
        label = "TITAN POWER",
        title = "Multi-Agent Forge",
        description = "All AI models operating in council",
        primaryColor = Color(0xFFFFC24D), // Gold
        secondaryColor = Color(0xFFFF8A00), // Orange
        glowColor = Color(0xFFFFC24D),
        semitone = 7
    ),
    MIDNIGHT_AURA(
        label = "MIDNIGHT AURA",
        title = "Late Night Flow",
        description = "Low stimulus, pure deep code",
        primaryColor = Color(0xFF3D5AFE), // Indigo
        secondaryColor = Color(0xFF9C27B0), // Purple
        glowColor = Color(0xFF7C4DFF),
        semitone = 9
    );

    fun next(): CreatorVibe {
        val nextIdx = (ordinal + 1) % entries.size
        return entries[nextIdx]
    }
}

/**
 * Tactile desktop kinetic mood orb with physics-based drag rotation,
 * animated liquid plasma swirls, tap shockwaves, and custom harmonic chime synthesis.
 */
@Composable
fun KineticAuraOrb(
    currentVibe: CreatorVibe,
    onVibeChange: (CreatorVibe) -> Unit,
    onPlayChime: (Int) -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    showLabel: Boolean = false
) {
    val colors = NexoraThemeTokens.colors
    val isCalm = NexoraThemeTokens.isCalm
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var rotationAngle by remember { mutableFloatStateOf(0f) }
    val tapScale = remember { Animatable(1f) }
    val rippleAlpha = remember { Animatable(0f) }

    val infiniteTransition = rememberInfiniteTransition(label = "orb_pulse")
    val idlePulse by if (!isCalm) {
        infiniteTransition.animateFloat(
            initialValue = 0.94f,
            targetValue = 1.06f,
            animationSpec = infiniteRepeatable(
                animation = tween(1400, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse_scale"
        )
    } else {
        remember { mutableFloatStateOf(1f) }
    }

    val animatedPrimary by animateColorAsState(
        targetValue = currentVibe.primaryColor,
        animationSpec = tween(if (isCalm) 0 else 350),
        label = "vibe_primary"
    )
    val animatedSecondary by animateColorAsState(
        targetValue = currentVibe.secondaryColor,
        animationSpec = tween(if (isCalm) 0 else 350),
        label = "vibe_secondary"
    )

    fun triggerOrbCycle() {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val nextVibe = currentVibe.next()
        onVibeChange(nextVibe)
        onPlayChime(nextVibe.semitone)

        if (!isCalm) {
            scope.launch {
                tapScale.snapTo(0.82f)
                tapScale.animateTo(
                    1f,
                    spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
                )
            }
            scope.launch {
                rippleAlpha.snapTo(1f)
                rippleAlpha.animateTo(0f, tween(450))
            }
        }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .testTag("kinetic_aura_orb")
                .semantics {
                    contentDescription = "Tactile mood orb. Current vibe: ${currentVibe.label}. Tap or spin to switch energy aura."
                }
                .scale(tapScale.value * idlePulse)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClick = { triggerOrbCycle() }
                )
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDrag = { change, dragAmount ->
                            change.consume()
                            rotationAngle = (rotationAngle + dragAmount.x * 0.75f) % 360f
                        },
                        onDragEnd = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            triggerOrbCycle()
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                val radius = (this.size.minDimension / 2f) - 4.dp.toPx()

                // Tap ripple ring
                if (rippleAlpha.value > 0.01f) {
                    drawCircle(
                        color = animatedPrimary.copy(alpha = rippleAlpha.value * 0.45f),
                        radius = radius * (1f + (1f - rippleAlpha.value) * 0.5f),
                        style = Stroke(width = 3.dp.toPx())
                    )
                }

                // Outer glass refraction aura
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            animatedPrimary.copy(alpha = 0.55f),
                            animatedSecondary.copy(alpha = 0.25f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = radius * 1.25f
                    ),
                    radius = radius * 1.2f
                )

                // Main orb body
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.95f),
                            animatedPrimary,
                            animatedSecondary,
                            colors.ink.copy(alpha = 0.85f)
                        ),
                        center = Offset(center.x - radius * 0.35f, center.y - radius * 0.35f),
                        radius = radius * 1.1f
                    ),
                    radius = radius
                )

                // Neo-Brutalist sharp boundary ring
                drawCircle(
                    color = colors.ink,
                    radius = radius,
                    style = Stroke(width = 2.5.dp.toPx())
                )

                // Internal rotating plasma swirl arcs
                rotate(rotationAngle, pivot = center) {
                    for (i in 0 until 3) {
                        val angleDeg = i * 120f
                        val rad = angleDeg * (PI / 180.0)
                        val swirlOffset = Offset(
                            x = center.x + (radius * 0.4f * cos(rad)).toFloat(),
                            y = center.y + (radius * 0.4f * sin(rad)).toFloat()
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.4f),
                            radius = radius * 0.22f,
                            center = swirlOffset
                        )
                    }

                    // Dynamic orbital ring
                    drawArc(
                        brush = Brush.sweepGradient(
                            listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.8f),
                                animatedPrimary,
                                Color.Transparent
                            )
                        ),
                        startAngle = 30f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = Offset(center.x - radius * 0.7f, center.y - radius * 0.7f),
                        size = androidx.compose.ui.geometry.Size(radius * 1.4f, radius * 1.4f),
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Glossy glass specular glint
                drawCircle(
                    color = Color.White.copy(alpha = 0.75f),
                    radius = radius * 0.25f,
                    center = Offset(center.x - radius * 0.35f, center.y - radius * 0.35f)
                )
            }
        }

        if (showLabel) {
            Text(
                text = currentVibe.label,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                color = animatedPrimary,
                letterSpacing = 0.5.sp
            )
        }
    }
}
