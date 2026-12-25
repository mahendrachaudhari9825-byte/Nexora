package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.data.audio.LampSoundEngine
import com.example.ui.auth.attemptAutoSignIn
import com.example.ui.auth.launchGoogleSignIn
import com.example.ui.components.AmbientBlobs
import com.example.ui.components.CreatorVibe
import com.example.ui.components.ErrorBanner
import com.example.ui.components.HangingLampToggle
import com.example.ui.components.InteractiveFocusGong
import com.example.ui.components.KineticAuraOrb
import com.example.ui.components.MarqueeTape
import com.example.ui.components.NeoButton
import com.example.ui.components.NeoCard
import com.example.ui.theme.NexoraThemeTokens
import com.example.ui.theme.SpaceGroteskFontFamily

@Composable
fun AuthScreen(
    isDarkMode: Boolean,
    onToggleLamp: () -> Unit,
    onContinueAsGuest: () -> Unit,
    onAuthSuccess: () -> Unit
) {
    val colors = NexoraThemeTokens.colors
    val isCalm = NexoraThemeTokens.isCalm
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val soundEngine = remember { LampSoundEngine() }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var previewVibe by remember { mutableStateOf(CreatorVibe.HYPER_FOCUS) }

    val badgeSpin = remember { Animatable(if (isCalm) 0f else -180f) }
    LaunchedEffect(Unit) {
        if (!isCalm) {
            badgeSpin.animateTo(0f, spring(dampingRatio = 0.55f, stiffness = 170f))
        }
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = { }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
    ) {
        AmbientBlobs()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top bar with spinning N logo, Guest Ready badge & animated hanging lamp toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(
                                if (colors.isDark) com.example.ui.theme.RefBrandCoral.copy(alpha = 0.16f)
                                else com.example.ui.theme.RefPeachCardLight
                            )
                            .border(
                                1.dp,
                                if (colors.isDark) com.example.ui.theme.RefHairlineDark else com.example.ui.theme.RefHairlineLight,
                                RoundedCornerShape(13.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.foundation.Canvas(modifier = Modifier.size(26.dp)) {
                            val w = size.width
                            val h = size.height
                            val leftLeg = androidx.compose.ui.graphics.Path().apply {
                                moveTo(w * 0.12f, h * 0.88f)
                                lineTo(w * 0.46f, h * 0.12f)
                                lineTo(w * 0.54f, h * 0.12f)
                                lineTo(w * 0.34f, h * 0.88f)
                                close()
                            }
                            val rightLeg = androidx.compose.ui.graphics.Path().apply {
                                moveTo(w * 0.50f, h * 0.12f)
                                lineTo(w * 0.88f, h * 0.88f)
                                lineTo(w * 0.66f, h * 0.88f)
                                lineTo(w * 0.48f, h * 0.46f)
                                close()
                            }
                            drawPath(leftLeg, color = com.example.ui.theme.RefBrandCoral)
                            drawPath(rightLeg, color = com.example.ui.theme.RefBrandCoral.copy(alpha = 0.86f))
                            drawCircle(
                                color = com.example.ui.theme.RefBrandCoralSoft,
                                radius = w * 0.10f,
                                center = Offset(w * 0.50f, h * 0.72f)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(colors.mint.copy(alpha = if (colors.isDark) 0.18f else 0.12f))
                            .border(1.dp, colors.mint.copy(alpha = 0.45f), RoundedCornerShape(99.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "SANDBOX READY",
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = colors.mint
                        )
                    }
                }

                HangingLampToggle(
                    isDarkMode = isDarkMode,
                    onToggle = onToggleLamp
                )
            }

            // Hero Brand Title & Subheading
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "NEXORA",
                    style = MaterialTheme.typography.labelLarge.copy(
                        letterSpacing = 1.8.sp,
                        color = colors.violet
                    )
                )
                Text(
                    text = "your creative chaos, sorted.",
                    style = MaterialTheme.typography.displayLarge,
                    color = colors.ink
                )
                Text(
                    text = "High-velocity workspace with Multi-AI Studio & AgentForge Council.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.mute
                )
            }

            // Feature Highlights NeoCard
            NeoCard(contentPadding = 16.dp) {
                FeatureRow(
                    icon = Icons.Rounded.Hub,
                    tint = colors.violet,
                    title = "AgentForge Council",
                    text = "Gemini, Groq & OpenRouter working together on your projects"
                )
                Spacer(Modifier.height(10.dp))
                FeatureRow(
                    icon = Icons.Rounded.AutoAwesome,
                    tint = colors.amber,
                    title = "11 Studio AI Models",
                    text = "Gemini 4, Helium, Groq Llama 3.3, and DeepSeek with liquid glass effort slider"
                )
                Spacer(Modifier.height(10.dp))
                FeatureRow(
                    icon = Icons.Rounded.Shield,
                    tint = colors.mint,
                    title = "No Forced Login",
                    text = "Jump right in as Guest with full in-memory tools. Sign in anytime to sync to cloud"
                )
            }

            // Interactive Tactile Desk Toys Bar (Physical fidget experience on login screen!)
            NeoCard(
                backgroundColor = colors.card,
                contentPadding = 12.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "TACTILE TOYS",
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = colors.ink,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            text = "Tap the hanging lamp, strike the brass gong, or roll the mood orb.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mute
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InteractiveFocusGong(
                            size = 50.dp,
                            onGongStrike = { soundEngine.playGongStrike() }
                        )
                        KineticAuraOrb(
                            size = 46.dp,
                            currentVibe = previewVibe,
                            onVibeChange = { previewVibe = it },
                            onPlayChime = { semitone -> soundEngine.playOrbChime(semitone) }
                        )
                    }
                }
            }

            if (errorMessage != null) {
                ErrorBanner(
                    message = errorMessage.orEmpty(),
                    onRetry = {
                        errorMessage = null
                        isLoading = true
                        launchGoogleSignIn(
                            context = context,
                            credentialManager = credentialManager,
                            scope = scope,
                            onAuthSuccess = {
                                isLoading = false
                                onAuthSuccess()
                            },
                            onAuthCancelled = { isLoading = false },
                            onAuthError = { msg ->
                                isLoading = false
                                errorMessage = msg
                            }
                        )
                    }
                )
            }

            // Action Buttons Dock: "Continue as Guest" + "Sign in with Google"
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                MarqueeTape()

                // Primary 1: Continue as Guest (instant frictionless access!)
                NeoButton(
                    text = "Continue as Guest",
                    onClick = onContinueAsGuest,
                    containerColor = colors.mint,
                    contentColor = colors.onAccent,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "continue_as_guest_button",
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = colors.onAccent
                        )
                    }
                )

                Text(
                    text = "Sandbox mode · In-memory exploration · No account required",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mute
                )

                // Primary 2: Sign in with Google (durable cloud persistence)
                NeoButton(
                    text = if (isLoading) "Connecting Google..." else "Sign in with Google to Sync",
                    onClick = {
                        errorMessage = null
                        isLoading = true
                        launchGoogleSignIn(
                            context = context,
                            credentialManager = credentialManager,
                            scope = scope,
                            onAuthSuccess = {
                                isLoading = false
                                onAuthSuccess()
                            },
                            onAuthCancelled = { isLoading = false },
                            onAuthError = { msg ->
                                isLoading = false
                                errorMessage = msg
                            }
                        )
                    },
                    enabled = !isLoading,
                    containerColor = colors.amber,
                    contentColor = colors.onAccent,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "google_sign_in_button",
                    leadingIcon = if (isLoading) {
                        {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = colors.onAccent,
                                strokeWidth = 2.5.dp
                            )
                        }
                    } else {
                        {
                            Icon(
                                imageVector = Icons.Rounded.CloudDone,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = colors.onAccent
                            )
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun FeatureRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: androidx.compose.ui.graphics.Color,
    title: String,
    text: String
) {
    val colors = NexoraThemeTokens.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tint.copy(alpha = if (colors.isDark) 0.22f else 0.14f))
                .border(1.dp, tint.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = colors.ink
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = colors.mute
            )
        }
    }
}
