package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.components.HangingLampToggle
import com.example.ui.components.NeoButton
import com.example.ui.components.NeoCard
import com.example.ui.components.NexoraHeader
import com.example.ui.theme.NexoraThemeTokens
import com.example.ui.theme.SpaceGroteskFontFamily

@Composable
fun MeScreen(
    displayName: String,
    email: String,
    photoUrl: String?,
    isDarkMode: Boolean,
    isCalmMode: Boolean,
    isSoundEnabled: Boolean,
    accessBadgeText: String,
    projectCount: Int,
    tasksDoneCount: Int,
    assetCount: Int,
    decisionCount: Int,
    onToggleLamp: () -> Unit,
    onToggleCalm: () -> Unit,
    onToggleSound: () -> Unit,
    onTestChime: () -> Unit,
    isGuest: Boolean = false,
    sessionCount: Int = 0,
    estimatedTokens: Int = 0,
    workshopProjectsCount: Int = 0,
    onSignInGoogle: () -> Unit = {},
    onOpenPlugins: () -> Unit,
    onOpenApiKeys: () -> Unit = {},
    onExportDigest: () -> Unit,
    onSignOut: () -> Unit
) {
    val colors = NexoraThemeTokens.colors
    val initials = displayName.split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifBlank { "NX" }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 180.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            NexoraHeader(isDarkMode, isCalmMode, accessBadgeText, onToggleLamp, onToggleCalm)
        }
        if (isGuest) {
            item {
                NeoCard(
                    backgroundColor = colors.card,
                    borderColor = com.example.ui.theme.GoogleBlue.copy(alpha = if (colors.isDark) 0.45f else 0.30f),
                    shadowOffset = 2.dp,
                    contentPadding = 18.dp
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(com.example.ui.theme.GoogleBlue.copy(alpha = if (colors.isDark) 0.18f else 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.CloudDone, null, tint = com.example.ui.theme.GoogleBlue, modifier = Modifier.size(18.dp))
                            }
                            Column(Modifier.weight(1f)) {
                                Text("Guest Sandbox Active", style = MaterialTheme.typography.titleMedium, color = colors.ink)
                                Text("In-memory workspace · sign in to persist", style = MaterialTheme.typography.bodySmall, color = colors.mute)
                            }
                        }
                        NeoButton(
                            text = "Sign in with Google to Sync",
                            onClick = onSignInGoogle,
                            containerColor = colors.ink,
                            contentColor = colors.card,
                            shadowOffset = 0.dp,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "me_guest_sign_in_button",
                            leadingIcon = { Icon(Icons.Rounded.CloudDone, null, tint = colors.card, modifier = Modifier.size(17.dp)) }
                        )
                    }
                }
            }
        }
        item {
            NeoCard(contentPadding = 18.dp, shadowOffset = 2.dp) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (!photoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = photoUrl,
                            contentDescription = "Profile photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, colors.ink.copy(alpha = 0.18f), CircleShape)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(colors.ink),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                initials,
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = colors.card
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(displayName.ifBlank { "Creator" }, style = MaterialTheme.typography.titleLarge, color = colors.ink)
                        Text(email, style = MaterialTheme.typography.bodySmall, color = colors.mute)
                    }
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("PROJECTS", projectCount.toString(), "Active workspaces", com.example.ui.theme.GoogleBlue, Modifier.weight(1f))
                StatCard("DONE TOP 3", tasksDoneCount.toString(), "Completed today", com.example.ui.theme.GoogleGreen, Modifier.weight(1f))
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("ASSETS", assetCount.toString(), "Saved specs & kits", com.example.ui.theme.GoogleYellow, Modifier.weight(1f))
                StatCard("DECISIONS", decisionCount.toString(), "Architecture log", com.example.ui.theme.GoogleRed, Modifier.weight(1f))
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("STUDIO CHATS", sessionCount.toString(), "Studio sessions", com.example.ui.theme.GoogleBlue, Modifier.weight(1f))
                StatCard(
                    "EST. TOKENS",
                    if (estimatedTokens >= 1000) "${"%.1f".format(estimatedTokens / 1000f)}k" else estimatedTokens.toString(),
                    "Context footprint",
                    com.example.ui.theme.GoogleGreen,
                    Modifier.weight(1f)
                )
            }
        }
        item {
            NeoCard(
                backgroundColor = colors.card,
                contentPadding = 16.dp,
                shadowOffset = 2.dp,
                onClick = onOpenApiKeys,
                modifier = Modifier.testTag("me_api_keys_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                            .background(com.example.ui.theme.GoogleBlue.copy(alpha = if (colors.isDark) 0.16f else 0.10f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.VpnKey, contentDescription = "API Keys", tint = com.example.ui.theme.GoogleBlue, modifier = Modifier.size(20.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("AI Providers & API Keys", style = MaterialTheme.typography.titleMedium, color = colors.ink)
                        Text(
                            "12 AI providers & keys · $workshopProjectsCount Workshop project${if (workshopProjectsCount == 1) "" else "s"} on disk",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mute
                        )
                    }
                }
            }
        }
        item {
            NeoCard(
                backgroundColor = colors.card,
                contentPadding = 16.dp,
                shadowOffset = 2.dp,
                onClick = onOpenPlugins,
                modifier = Modifier.testTag("me_plugins_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                            .background(com.example.ui.theme.GoogleYellow.copy(alpha = if (colors.isDark) 0.18f else 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Extension, contentDescription = "Plugins Hub", tint = com.example.ui.theme.GoogleYellow, modifier = Modifier.size(20.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Plugins Hub (5 Ready)", style = MaterialTheme.typography.titleMedium, color = colors.ink)
                        Text("Focus Timer, Voice, Templates, Color Lab & Share", style = MaterialTheme.typography.bodySmall, color = colors.mute)
                    }
                }
            }
        }
        item {
            NeoCard(contentPadding = 16.dp, shadowOffset = 2.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Theme Lamp", style = MaterialTheme.typography.titleMedium, color = colors.ink)
                        Text(
                            if (isDarkMode) "Dark mode · pull lamp to brighten" else "Light mode · pull lamp to dim",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mute
                        )
                    }
                    HangingLampToggle(isDarkMode = isDarkMode, onToggle = onToggleLamp)
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (isSoundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                            contentDescription = null,
                            tint = colors.ink
                        )
                        Column {
                            Text("Lamp Sound Effect", style = MaterialTheme.typography.titleMedium, color = colors.ink)
                            Text("Custom pull-chain click & chime", style = MaterialTheme.typography.bodySmall, color = colors.mute)
                        }
                    }
                    Switch(
                        checked = isSoundEnabled,
                        onCheckedChange = { onToggleSound() },
                        modifier = Modifier.testTag("sound_effects_switch")
                    )
                }
                Spacer(Modifier.height(8.dp))
                NeoButton(
                    text = "Test Lamp Chime",
                    onClick = onTestChime,
                    containerColor = colors.bg,
                    contentColor = colors.ink,
                    shadowOffset = 0.dp,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "test_chime_button",
                    leadingIcon = { Icon(Icons.Rounded.GraphicEq, null, tint = com.example.ui.theme.GoogleBlue, modifier = Modifier.size(18.dp)) }
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Reduce Motion", style = MaterialTheme.typography.titleMedium, color = colors.ink)
                        Text("Pause aurora, ripples & shimmer", style = MaterialTheme.typography.bodySmall, color = colors.mute)
                    }
                    Switch(
                        checked = isCalmMode,
                        onCheckedChange = { onToggleCalm() },
                        modifier = Modifier.testTag("calm_mode_switch")
                    )
                }
            }
        }
        item {
            NeoButton(
                text = "Export Workspace Digest",
                onClick = onExportDigest,
                containerColor = colors.ink,
                contentColor = colors.card,
                shadowOffset = 0.dp,
                modifier = Modifier.fillMaxWidth(),
                testTag = "me_export_digest_button",
                leadingIcon = { Icon(Icons.Rounded.IosShare, null, tint = colors.card, modifier = Modifier.size(17.dp)) }
            )
        }
        item {
            NeoCard(
                backgroundColor = colors.card,
                borderColor = com.example.ui.theme.GoogleGreen.copy(alpha = if (colors.isDark) 0.42f else 0.28f),
                shadowOffset = 2.dp,
                contentPadding = 16.dp
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                            .background(com.example.ui.theme.GoogleGreen.copy(alpha = if (colors.isDark) 0.16f else 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.LockOpen, contentDescription = null, tint = com.example.ui.theme.GoogleGreen, modifier = Modifier.size(18.dp))
                    }
                    Column {
                        Text("Plan: All Access", style = MaterialTheme.typography.titleMedium, color = colors.ink)
                        Text(
                            "Every model, plugin, and Forge workflow unlocked without subscription.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mute
                        )
                    }
                }
            }
        }
        item {
            NeoButton(
                text = if (isGuest) "Exit Guest Sandbox" else "Sign Out",
                onClick = onSignOut,
                containerColor = com.example.ui.theme.GoogleRed.copy(alpha = if (colors.isDark) 0.16f else 0.10f),
                contentColor = com.example.ui.theme.GoogleRed,
                shadowOffset = 0.dp,
                modifier = Modifier.fillMaxWidth(),
                testTag = "sign_out_button",
                leadingIcon = { Icon(Icons.Rounded.Logout, null, tint = com.example.ui.theme.GoogleRed, modifier = Modifier.size(17.dp)) }
            )
        }
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    subtitle: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    val colors = NexoraThemeTokens.colors
    NeoCard(
        modifier = modifier,
        backgroundColor = colors.card,
        borderColor = colors.ink.copy(alpha = if (colors.isDark) 0.14f else 0.09f),
        shadowOffset = 2.dp,
        cornerRadius = 18.dp,
        contentPadding = 16.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp,
                    fontSize = 10.sp
                ),
                color = colors.mute
            )
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            value,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 30.sp,
                fontFeatureSettings = "tnum"
            ),
            color = colors.ink
        )
        Spacer(Modifier.height(4.dp))
        Text(
            subtitle,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
            color = colors.mute,
            maxLines = 1
        )
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .clip(CircleShape)
                .background(colors.ink.copy(alpha = 0.06f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.45f)
                    .height(2.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.85f))
            )
        }
    }
}
