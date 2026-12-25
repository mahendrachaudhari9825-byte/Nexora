package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.domain.model.AccentKey

@Immutable
data class NexoraColors(
    val bg: Color,
    val card: Color,
    val ink: Color,
    val mute: Color,
    val shadow: Color,
    val onAccent: Color,
    val violet: Color,
    val coral: Color,
    val mint: Color,
    val amber: Color,
    val sky: Color,
    val gold: Color,
    val goldLabel: Color,
    val isDark: Boolean
) {
    fun accentFor(key: AccentKey): Color = when (key) {
        AccentKey.VIOLET -> violet
        AccentKey.CORAL -> coral
        AccentKey.MINT -> mint
        AccentKey.AMBER -> amber
        AccentKey.SKY -> sky
    }
}

val LightNexoraColors = NexoraColors(
    bg = NexoraLightBg,
    card = NexoraLightCard,
    ink = NexoraLightInk,
    mute = NexoraLightMute,
    shadow = NexoraLightShadow,
    onAccent = NexoraOnAccent,
    violet = NexoraViolet,
    coral = NexoraCoral,
    mint = NexoraMint,
    amber = NexoraAmber,
    sky = NexoraSky,
    gold = NexoraGold,
    goldLabel = NexoraGoldLabel,
    isDark = false
)

val DarkNexoraColors = NexoraColors(
    bg = NexoraDarkBg,
    card = NexoraDarkCard,
    ink = NexoraDarkInk,
    mute = NexoraDarkMute,
    shadow = NexoraDarkShadow,
    onAccent = NexoraOnAccent,
    violet = NexoraViolet,
    coral = NexoraCoral,
    mint = NexoraMint,
    amber = NexoraAmber,
    sky = NexoraSky,
    gold = NexoraGold,
    goldLabel = NexoraGold,
    isDark = true
)

val LocalNexoraColors = staticCompositionLocalOf { LightNexoraColors }
val LocalCalmMode = staticCompositionLocalOf { false }

private val NexoraLightColorScheme = lightColorScheme(
    primary = NexoraViolet,
    onPrimary = NexoraOnAccent,
    secondary = NexoraCoral,
    onSecondary = NexoraOnAccent,
    tertiary = NexoraMint,
    onTertiary = NexoraOnAccent,
    background = NexoraLightBg,
    onBackground = NexoraLightInk,
    surface = NexoraLightCard,
    onSurface = NexoraLightInk,
    surfaceVariant = NexoraLightBg,
    onSurfaceVariant = NexoraLightMute,
    outline = NexoraLightInk,
    error = NexoraCoral,
    onError = NexoraOnAccent
)

private val NexoraDarkColorScheme = darkColorScheme(
    primary = NexoraViolet,
    onPrimary = NexoraOnAccent,
    secondary = NexoraCoral,
    onSecondary = NexoraOnAccent,
    tertiary = NexoraMint,
    onTertiary = NexoraOnAccent,
    background = NexoraDarkBg,
    onBackground = NexoraDarkInk,
    surface = NexoraDarkCard,
    onSurface = NexoraDarkInk,
    surfaceVariant = Color(0xFF1C1F26),
    onSurfaceVariant = NexoraDarkMute,
    outline = Color(0xFF2E323C),
    error = NexoraCoral,
    onError = Color.White
)

private val NexoraShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NexoraTheme(
    darkTheme: Boolean = false,
    calmMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val nexoraColors = if (darkTheme) DarkNexoraColors else LightNexoraColors
    val colorScheme = if (darkTheme) NexoraDarkColorScheme else NexoraLightColorScheme

    CompositionLocalProvider(
        LocalNexoraColors provides nexoraColors,
        LocalCalmMode provides calmMode
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = NexoraShapes,
            content = content
        )
    }
}

object NexoraThemeTokens {
    val colors: NexoraColors
        @Composable get() = LocalNexoraColors.current

    val isCalm: Boolean
        @Composable get() = LocalCalmMode.current
}
