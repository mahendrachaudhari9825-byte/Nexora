package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.NexoraThemeTokens
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun NeoCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = NexoraThemeTokens.colors.card,
    borderColor: Color = NexoraThemeTokens.colors.ink.copy(alpha = 0.12f),
    shadowColor: Color = NexoraThemeTokens.colors.shadow,
    borderWidth: Dp = 1.dp,
    shadowOffset: Dp = 2.dp,
    cornerRadius: Dp = 20.dp,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = NexoraThemeTokens.colors.isDark
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.985f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "card_scale"
    )
    val shape: Shape = RoundedCornerShape(cornerRadius)
    val hairline = if (isDark) com.example.ui.theme.RefHairlineDark else com.example.ui.theme.RefHairlineLight
    val refinedBorder = if (borderWidth >= 2.dp && borderColor == NexoraThemeTokens.colors.ink) {
        hairline
    } else if (borderWidth >= 2.dp) {
        borderColor.copy(alpha = 0.65f)
    } else {
        borderColor
    }
    val refinedWidth = if (borderWidth >= 2.dp) 1.dp else borderWidth

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .drawBehind {
                if (shadowOffset > 0.dp && !isDark) {
                    val radiusPx = cornerRadius.toPx()
                    drawRoundRect(
                        color = shadowColor.copy(alpha = 0.045f),
                        topLeft = Offset(0f, shadowOffset.coerceAtMost(2.dp).toPx()),
                        size = size,
                        cornerRadius = CornerRadius(radiusPx, radiusPx)
                    )
                }
            }
            .clip(shape)
            .background(backgroundColor, shape)
            .border(refinedWidth, refinedBorder, shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = ripple(),
                        role = Role.Button,
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun NeoButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = NexoraThemeTokens.colors.ink,
    contentColor: Color = NexoraThemeTokens.colors.card,
    shadowOffset: Dp = 2.dp,
    cornerRadius: Dp = 14.dp,
    enabled: Boolean = true,
    testTag: String? = null,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val colors = NexoraThemeTokens.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.965f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 460f),
        label = "btn_scale"
    )
    val shape = RoundedCornerShape(cornerRadius)
    val effectiveBg = if (enabled) containerColor else containerColor.copy(alpha = 0.42f)
    val effectiveFg = if (enabled) contentColor else contentColor.copy(alpha = 0.65f)
    val hairline = if (colors.isDark) com.example.ui.theme.RefHairlineDark else com.example.ui.theme.RefHairlineLight
    val useHairline = containerColor == colors.card || containerColor == colors.bg

    Box(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .defaultMinSize(minHeight = 48.dp, minWidth = 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(effectiveBg, shape)
            .then(
                if (useHairline) Modifier.border(1.dp, hairline, shape) else Modifier
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(),
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides effectiveFg) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                leadingIcon?.invoke()
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = effectiveFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun NeoFoilCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = NexoraThemeTokens.colors
    val isCalm = NexoraThemeTokens.isCalm
    val infinite = rememberInfiniteTransition(label = "foil_anim")
    val angle by if (!isCalm) {
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing)),
            label = "foil_angle"
        )
    } else {
        remember { androidx.compose.runtime.mutableFloatStateOf(35f) }
    }
    val shimmer by if (!isCalm) {
        infinite.animateFloat(
            initialValue = -0.6f,
            targetValue = 1.6f,
            animationSpec = infiniteRepeatable(tween(3500, easing = FastOutSlowInEasing)),
            label = "foil_shimmer"
        )
    } else {
        remember { androidx.compose.runtime.mutableFloatStateOf(-1f) }
    }

    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = modifier
            .drawBehind {
                val shadowPx = 5.dp.toPx()
                drawRoundRect(
                    color = colors.shadow,
                    topLeft = Offset(shadowPx, shadowPx),
                    size = size,
                    cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx())
                )
            }
            .clip(shape)
            .background(
                brush = Brush.sweepGradient(
                    colors = listOf(colors.gold, colors.coral, colors.violet, colors.mint, colors.gold)
                ),
                shape = shape
            )
            .padding(3.dp)
            .clip(RoundedCornerShape(21.dp))
            .background(colors.card)
            .drawWithContent {
                drawContent()
                if (!isCalm) {
                    val x = size.width * shimmer
                    val stripeW = size.width * 0.42f
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = if (colors.isDark) 0.14f else 0.34f),
                                Color.Transparent
                            ),
                            start = Offset(x, 0f),
                            end = Offset(x + stripeW, size.height)
                        )
                    )
                }
                // Animated rotating border sheen
                rotate(degrees = angle) {
                    drawRoundRect(
                        brush = Brush.sweepGradient(
                            listOf(colors.gold, colors.coral, colors.violet, colors.mint, colors.gold)
                        ),
                        style = Stroke(width = 3.dp.toPx()),
                        cornerRadius = CornerRadius(21.dp.toPx(), 21.dp.toPx())
                    )
                }
            }
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            content = content
        )
    }
}

@Composable
fun AmbientBlobs(modifier: Modifier = Modifier) {
    val colors = NexoraThemeTokens.colors
    val isCalm = NexoraThemeTokens.isCalm
    val isDark = colors.isDark
    val infinite = rememberInfiniteTransition(label = "aurora_mesh")
    val phase by if (!isCalm) {
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = (Math.PI * 2).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(22000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "aurora_phase"
        )
    } else {
        remember { androidx.compose.runtime.mutableFloatStateOf(0.55f) }
    }
    val breath by if (!isCalm) {
        infinite.animateFloat(
            initialValue = 0.88f,
            targetValue = 1.12f,
            animationSpec = infiniteRepeatable(
                animation = tween(7200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "aurora_breath"
        )
    } else {
        remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // Ultra-subtle architectural dot grid in light mode only
        if (!isDark) {
            val dotStep = 34.dp.toPx()
            val dotColor = colors.ink.copy(alpha = 0.02f)
            val cols = (w / dotStep).toInt()
            val rows = (h / dotStep).toInt()
            if (cols in 1..36 && rows in 1..72) {
                for (r in 0..rows) {
                    val y = r * dotStep + dotStep * 0.5f
                    for (c in 0..cols) {
                        val x = c * dotStep + dotStep * 0.5f
                        drawCircle(color = dotColor, radius = 0.8.dp.toPx(), center = Offset(x, y))
                    }
                }
            }
        }

        // Whisper-soft studio indigo & electric blue depth washes
        val washAlpha = if (isDark) 0.075f else 0.045f
        val rLg = size.minDimension * 0.78f * breath

        val cx1 = w * (0.24f + 0.06f * cos(phase))
        val cy1 = h * (0.12f + 0.03f * sin(phase))
        val cx2 = w * (0.82f - 0.05f * sin(phase))
        val cy2 = h * (0.64f + 0.04f * cos(phase))

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(com.example.ui.theme.StudioIndigo.copy(alpha = washAlpha), Color.Transparent),
                center = Offset(cx1, cy1),
                radius = rLg
            ),
            radius = rLg,
            center = Offset(cx1, cy1)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(com.example.ui.theme.StudioElectricBlue.copy(alpha = washAlpha * 0.7f), Color.Transparent),
                center = Offset(cx2, cy2),
                radius = rLg * 0.9f
            ),
            radius = rLg * 0.9f,
            center = Offset(cx2, cy2)
        )
    }
}

@Composable
fun MarqueeTape(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val colors = NexoraThemeTokens.colors
    val isCalm = NexoraThemeTokens.isCalm
    val items = listOf("400 apps", "Smart Stacks", "Auto-Draft", "Plugins Hub", "All Access")
    val infinite = rememberInfiniteTransition(label = "marquee")
    val scrollFraction by if (!isCalm) {
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(15000, easing = LinearEasing)),
            label = "marquee_scroll"
        )
    } else {
        remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .rotate(-2f)
            .background(colors.ink)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 10.dp)
            .clip(RoundedCornerShape(0.dp))
    ) {
        Row(
            modifier = Modifier
                .wrapContentWidth(unbounded = true)
                .graphicsLayer {
                    translationX = -scrollFraction * 460.dp.toPx()
                },
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(4) {
                items.forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = SpaceGroteskFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = colors.bg,
                        maxLines = 1
                    )
                    Spacer(Modifier.width(16.dp))
                    Text(
                        text = "✦",
                        color = colors.amber,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(16.dp))
                }
            }
        }
    }
}

@Composable
fun ProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    ringColor: Color = NexoraThemeTokens.colors.mint
) {
    val colors = NexoraThemeTokens.colors
    val animated by androidx.compose.animation.core.animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 200f),
        label = "ring_progress"
    )

    Canvas(modifier = modifier) {
        val stroke = 8.dp.toPx()
        val inset = stroke / 2f
        val arcSize = Size(size.width - stroke, size.height - stroke)
        drawArc(
            color = colors.ink.copy(alpha = 0.15f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        drawArc(
            color = ringColor,
            startAngle = -90f,
            sweepAngle = 360f * animated,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
    }
}

private data class ConfettiParticle(
    val color: Color,
    val angleRad: Float,
    val speed: Float,
    val spin: Float,
    val startXFraction: Float
)

@Composable
fun ConfettiBurstOverlay(
    burstTrigger: Int,
    modifier: Modifier = Modifier
) {
    val colors = NexoraThemeTokens.colors
    val isCalm = NexoraThemeTokens.isCalm
    val anim = remember { Animatable(1f) }
    val particles = remember(burstTrigger) {
        val palette = listOf(colors.violet, colors.coral, colors.mint, colors.amber, colors.sky)
        val rng = Random(burstTrigger * 97 + 13)
        List(18) { i ->
            ConfettiParticle(
                color = palette[i % palette.size],
                angleRad = (-150 + rng.nextFloat() * 120) * (Math.PI.toFloat() / 180f),
                speed = 110f + rng.nextFloat() * 150f,
                spin = (rng.nextFloat() - 0.5f) * 720f,
                startXFraction = 0.25f + rng.nextFloat() * 0.5f
            )
        }
    }

    LaunchedEffect(burstTrigger) {
        if (burstTrigger > 0 && !isCalm) {
            anim.snapTo(0f)
            anim.animateTo(1f, animationSpec = tween(880, easing = FastOutSlowInEasing))
        }
    }

    if (burstTrigger > 0 && !isCalm && anim.value < 1f) {
        val t = anim.value
        Canvas(modifier = modifier.fillMaxSize()) {
            val originY = size.height * 0.42f
            particles.forEach { p ->
                val x = size.width * p.startXFraction + cos(p.angleRad) * p.speed * t * 1.4f
                val y = originY + sin(p.angleRad) * p.speed * t + (t * t * 280f)
                val alpha = (1f - t).coerceIn(0f, 1f)
                rotate(degrees = p.spin * t, pivot = Offset(x, y)) {
                    drawRoundRect(
                        color = p.color.copy(alpha = alpha),
                        topLeft = Offset(x - 4.dp.toPx(), y - 6.dp.toPx()),
                        size = Size(8.dp.toPx(), 12.dp.toPx()),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                }
            }
        }
    }
}

@Composable
fun ErrorBanner(
    message: String,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = NexoraThemeTokens.colors
    NeoCard(
        modifier = modifier.fillMaxWidth(),
        backgroundColor = colors.coral.copy(alpha = if (colors.isDark) 0.24f else 0.18f),
        shadowOffset = 3.dp,
        cornerRadius = 18.dp,
        contentPadding = 14.dp
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = colors.ink
        )
        if (onRetry != null) {
            Spacer(Modifier.height(10.dp))
            NeoButton(
                text = "Retry",
                onClick = onRetry,
                containerColor = colors.amber,
                shadowOffset = 2.dp,
                testTag = "error_retry_button"
            )
        }
    }
}
