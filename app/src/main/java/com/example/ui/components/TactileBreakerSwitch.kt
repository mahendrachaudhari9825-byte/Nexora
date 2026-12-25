package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.NexoraThemeTokens
import kotlinx.coroutines.launch

/**
 * Mechanical tactile industrial toggle switch with metal lever snap physics,
 * spring-loaded latch animation, haptic click, and sound synthesis.
 */
@Composable
fun TactileBreakerSwitch(
    isToggled: Boolean,
    onToggle: () -> Unit,
    onPlayClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    activeColor: Color = Color(0xFF00E5A3),
    inactiveColor: Color = Color(0xFFFF5252)
) {
    val colors = NexoraThemeTokens.colors
    val isCalm = NexoraThemeTokens.isCalm
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val leverPos = remember { Animatable(if (isToggled) 1f else 0f) }
    val housingShake = remember { Animatable(0f) }

    LaunchedEffect(isToggled) {
        if (!isCalm) {
            leverPos.animateTo(
                targetValue = if (isToggled) 1f else 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        } else {
            leverPos.snapTo(if (isToggled) 1f else 0f)
        }
    }

    fun triggerSnap() {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        onPlayClick()
        onToggle()

        if (!isCalm) {
            scope.launch {
                housingShake.snapTo(3f)
                housingShake.animateTo(0f, tween(120))
            }
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .testTag("tactile_breaker_switch")
            .semantics {
                contentDescription = "Mechanical breaker toggle. Currently ${if (isToggled) "ON" else "OFF"}. Tap to switch."
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Switch,
                onClick = { triggerSnap() }
            )
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = this.size.width
            val h = this.size.height

            // Base plate with drop shadow
            val plateCorner = 8.dp.toPx()
            drawRoundRect(
                color = colors.shadow,
                topLeft = Offset(2.5.dp.toPx(), 2.5.dp.toPx() + housingShake.value),
                size = Size(w, h),
                cornerRadius = CornerRadius(plateCorner, plateCorner)
            )
            drawRoundRect(
                color = colors.card,
                topLeft = Offset(0f, housingShake.value),
                size = Size(w, h),
                cornerRadius = CornerRadius(plateCorner, plateCorner)
            )
            drawRoundRect(
                color = colors.ink,
                topLeft = Offset(0f, housingShake.value),
                size = Size(w, h),
                cornerRadius = CornerRadius(plateCorner, plateCorner),
                style = Stroke(width = 2.5.dp.toPx())
            )

            // Switch slot / track
            val slotW = w * 0.32f
            val slotH = h * 0.68f
            val slotLeft = (w - slotW) / 2f
            val slotTop = (h - slotH) / 2f + housingShake.value

            drawRoundRect(
                color = colors.bg,
                topLeft = Offset(slotLeft, slotTop),
                size = Size(slotW, slotH),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
            )
            drawRoundRect(
                color = colors.ink,
                topLeft = Offset(slotLeft, slotTop),
                size = Size(slotW, slotH),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                style = Stroke(width = 1.8.dp.toPx())
            )

            // Status LED dot above lever
            val ledColor = if (isToggled) activeColor else inactiveColor
            drawCircle(
                color = ledColor,
                center = Offset(w / 2f, slotTop - 5.dp.toPx() + housingShake.value),
                radius = 3.dp.toPx()
            )
            drawCircle(
                color = colors.ink,
                center = Offset(w / 2f, slotTop - 5.dp.toPx() + housingShake.value),
                radius = 3.dp.toPx(),
                style = Stroke(width = 1.2.dp.toPx())
            )

            // Metal lever handle sliding between top (ON, 1.0) and bottom (OFF, 0.0)
            val leverTravel = slotH - 18.dp.toPx()
            val leverY = slotTop + 9.dp.toPx() + ((1f - leverPos.value) * leverTravel)
            val leverCenter = Offset(w / 2f, leverY)

            // Lever knob
            drawCircle(
                color = colors.shadow,
                center = Offset(leverCenter.x + 1.5.dp.toPx(), leverCenter.y + 1.5.dp.toPx()),
                radius = 8.dp.toPx()
            )
            drawCircle(
                color = if (isToggled) activeColor else Color(0xFFE0E0E0),
                center = leverCenter,
                radius = 8.dp.toPx()
            )
            drawCircle(
                color = colors.ink,
                center = leverCenter,
                radius = 8.dp.toPx(),
                style = Stroke(width = 2.2.dp.toPx())
            )

            // Center metallic notch
            drawLine(
                color = colors.ink,
                start = Offset(leverCenter.x - 3.dp.toPx(), leverCenter.y),
                end = Offset(leverCenter.x + 3.dp.toPx(), leverCenter.y),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}
