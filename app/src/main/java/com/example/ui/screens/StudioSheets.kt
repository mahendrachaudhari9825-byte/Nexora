package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.readStudioAttachment
import com.example.data.ai.StudioAiConfig
import com.example.domain.model.AccentKey
import com.example.domain.model.AiProvider
import com.example.domain.model.AssetCategory
import com.example.domain.model.AssetItem
import com.example.domain.model.AttachmentKind
import com.example.domain.model.DailyTask
import com.example.domain.model.EffortLevel
import com.example.domain.model.JsonOutputPreset
import com.example.domain.model.PlaygroundSession
import com.example.domain.model.ProjectItem
import com.example.domain.model.SafetyPreset
import com.example.domain.model.StudioAttachment
import com.example.domain.model.StudioModelOption
import com.example.domain.model.StudioRunSettings
import com.example.ui.components.LiquidGlassEffortBar
import com.example.ui.components.NeoButton
import com.example.ui.components.NeoCard
import com.example.ui.components.formatRelativeTimestamp
import com.example.ui.theme.NexoraThemeTokens
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelSwitcherSheet(
    selectedModel: StudioModelOption,
    currentEffort: EffortLevel,
    onSelectModel: (StudioModelOption) -> Unit,
    onOpenAiKeys: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val colors = NexoraThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedProviderFilter by remember { mutableStateOf<com.example.domain.model.AiProvider?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.bg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "AI Studio Model Catalog",
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = colors.ink
                    )
                    Text(
                        text = "${AiProvider.entries.size} Free-Tier AI APIs · ${StudioModelOption.entries.size} Models",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mute
                    )
                }
                if (onOpenAiKeys != null) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.card)
                            .border(
                                1.dp,
                                if (colors.isDark) com.example.ui.theme.RefHairlineDark else com.example.ui.theme.RefHairlineLight,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                onDismiss()
                                onOpenAiKeys()
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Outlined.Key, contentDescription = null, tint = colors.ink, modifier = Modifier.size(16.dp))
                            Text("Keys", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = colors.ink)
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close", tint = colors.ink)
                }
            }

            // Provider filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val filters = listOf<AiProvider?>(null) + AiProvider.entries
                filters.forEach { provider ->
                    val isSelected = provider == selectedProviderFilter
                    val count = if (provider == null) {
                        StudioModelOption.entries.size
                    } else {
                        StudioModelOption.entries.count { it.provider == provider }
                    }
                    val label = if (provider == null) "All ($count)" else "${provider.shortName} ($count)"
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(99.dp))
                            .background(if (isSelected) colors.ink else colors.card)
                            .border(
                                1.dp,
                                if (isSelected) colors.ink else if (colors.isDark) com.example.ui.theme.RefHairlineDark else com.example.ui.theme.RefHairlineLight,
                                RoundedCornerShape(99.dp)
                            )
                            .clickable { selectedProviderFilter = provider }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) colors.card else colors.ink
                        )
                    }
                }
            }

            val displayedModels = StudioModelOption.entries.filter { model ->
                selectedProviderFilter == null || model.provider == selectedProviderFilter
            }

            displayedModels.forEach { model ->
                val isSelected = model == selectedModel
                val accent = colors.accentFor(model.accent)
                val thinkingLevel = StudioAiConfig.thinkingLevelName(model, currentEffort)

                NeoCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("model_option_${model.name.lowercase()}"),
                    backgroundColor = if (isSelected) accent.copy(alpha = if (colors.isDark) 0.24f else 0.16f) else colors.card,
                    borderColor = if (isSelected) accent else colors.ink,
                    borderWidth = if (isSelected) 3.dp else 2.5.dp,
                    shadowOffset = if (isSelected) 4.dp else 3.dp,
                    cornerRadius = 20.dp,
                    contentPadding = 14.dp,
                    onClick = {
                        onSelectModel(model)
                        onDismiss()
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(accent.copy(alpha = if (colors.isDark) 0.24f else 0.14f))
                                .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = providerIcon(model.provider),
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = model.displayName,
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = colors.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CompactTag(text = model.provider.shortName, bg = accent, fg = colors.onAccent)
                                CompactTag(text = model.badge, bg = colors.card, fg = colors.ink)
                                Text(
                                    text = model.modelId,
                                    fontSize = 10.sp,
                                    color = colors.mute,
                                    maxLines = 1
                                )
                            }
                        }
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(colors.ink),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = colors.bg,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = model.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.ink.copy(alpha = 0.85f)
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ScoreDots(label = "Speed", score = model.speedScore, color = colors.mint)
                        ScoreDots(label = "Depth", score = model.reasoningScore, color = colors.violet)
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = if (model.provider == com.example.domain.model.AiProvider.GEMINI) {
                                "${currentEffort.label}→$thinkingLevel"
                            } else {
                                model.provider.badge
                            },
                            fontFamily = SpaceGroteskFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.mute
                        )
                    }
                }
            }
        }
    }
}

private fun providerIcon(provider: AiProvider): ImageVector = when (provider) {
    AiProvider.GEMINI -> Icons.Rounded.AutoAwesome
    AiProvider.OPENROUTER -> Icons.Rounded.Public
    AiProvider.GROQ -> Icons.Rounded.RocketLaunch
    AiProvider.CEREBRAS -> Icons.Rounded.Speed
    AiProvider.MISTRAL -> Icons.Rounded.Bolt
    AiProvider.TOGETHER -> Icons.Rounded.Hub
    AiProvider.SAMBANOVA -> Icons.Rounded.Memory
    AiProvider.GITHUB_MODELS -> Icons.Rounded.Terminal
    AiProvider.COHERE -> Icons.Rounded.Psychology
    AiProvider.FIREWORKS -> Icons.Rounded.Cloud
    AiProvider.HUGGINGFACE -> Icons.Outlined.Code
    AiProvider.NVIDIA_NIM -> Icons.Rounded.DataObject
}

private fun providerAccent(provider: AiProvider, colors: com.example.ui.theme.NexoraColors): Color =
    when (provider) {
        AiProvider.GEMINI -> colors.mint
        AiProvider.OPENROUTER -> colors.violet
        AiProvider.GROQ -> colors.coral
        AiProvider.CEREBRAS -> colors.amber
        AiProvider.MISTRAL -> colors.sky
        AiProvider.TOGETHER -> colors.violet
        AiProvider.SAMBANOVA -> colors.coral
        AiProvider.GITHUB_MODELS -> colors.ink
        AiProvider.COHERE -> colors.mint
        AiProvider.FIREWORKS -> colors.amber
        AiProvider.HUGGINGFACE -> colors.amber
        AiProvider.NVIDIA_NIM -> colors.mint
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiKeysSheet(
    providerKeys: Map<String, String>,
    onSaveProviderKey: (AiProvider, String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = NexoraThemeTokens.colors
    val uriHandler = LocalUriHandler.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val externalProviders = remember { AiProvider.entries.filter { it.requiresKey } }
    val configuredCount = remember(providerKeys) {
        externalProviders.count { providerKeys[it.name].orEmpty().isNotBlank() }
    }
    var expandedProvider by remember {
        mutableStateOf<AiProvider?>(AiProvider.OPENROUTER)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.bg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "AI Keys & Providers",
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = colors.ink
                    )
                    Text(
                        text = "${AiProvider.entries.size} Free-Tier APIs · $configuredCount of ${externalProviders.size} external keys saved",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mute
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close", tint = colors.ink)
                }
            }

            // Google Gemini Notice (Keyless)
            NeoCard(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = colors.mint.copy(alpha = if (colors.isDark) 0.16f else 0.12f),
                borderColor = colors.mint,
                borderWidth = 2.dp,
                shadowOffset = 2.dp,
                cornerRadius = 16.dp,
                contentPadding = 12.dp
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.mint)
                            .border(1.5.dp, colors.ink, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = colors.onAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Google Gemini · 4 Models",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = colors.ink
                            )
                            CompactTag(text = "ACTIVE", bg = colors.mint, fg = colors.onAccent)
                        }
                        Text(
                            text = "Keyless via App Check. Ready for Hydrogen, Helium, Flash 3.8 & Flash Lite.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mute,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            // External Providers (11 OpenAI-compatible free-tier APIs)
            externalProviders.forEach { provider ->
                val savedKey = providerKeys[provider.name].orEmpty()
                val isConfigured = savedKey.isNotBlank()
                val isExpanded = expandedProvider == provider
                val providerModels = remember(provider) {
                    StudioModelOption.entries.filter { it.provider == provider }
                }
                val accent = providerAccent(provider, colors)
                var keyInput by remember(provider, savedKey) { mutableStateOf(savedKey) }
                var showKey by remember(provider) { mutableStateOf(false) }

                NeoCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("provider_key_card_${provider.name.lowercase()}"),
                    backgroundColor = colors.card,
                    borderColor = if (isConfigured) colors.mint else if (isExpanded) colors.ink else colors.ink.copy(alpha = 0.55f),
                    borderWidth = if (isExpanded) 2.5.dp else 1.5.dp,
                    shadowOffset = if (isExpanded) 3.dp else 1.dp,
                    cornerRadius = 18.dp,
                    contentPadding = 12.dp
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    expandedProvider = if (isExpanded) null else provider
                                },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(accent)
                                    .border(1.5.dp, colors.ink, RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = providerIcon(provider),
                                    contentDescription = null,
                                    tint = if (provider == AiProvider.GITHUB_MODELS) colors.bg else colors.onAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = provider.displayName,
                                        fontFamily = SpaceGroteskFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = colors.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isConfigured) {
                                        CompactTag(text = "SAVED", bg = colors.mint, fg = colors.onAccent)
                                    } else {
                                        CompactTag(text = provider.badge, bg = colors.bg, fg = colors.mute)
                                    }
                                }
                                Text(
                                    text = "${providerModels.size} ${if (providerModels.size == 1) "model" else "models"} · ${providerModels.joinToString(", ") { it.shortName }}",
                                    fontSize = 11.sp,
                                    color = colors.mute,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = if (isExpanded) "Collapse ${provider.displayName}" else "Expand ${provider.displayName}",
                                tint = colors.ink
                            )
                        }

                        AnimatedVisibility(visible = isExpanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                HorizontalDivider(color = colors.ink.copy(alpha = 0.1f))

                                Text(
                                    text = provider.defaultEndpoint,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    color = colors.mute,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                if (provider.keyPortalUrl.isNotBlank()) {
                                    Row(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(colors.bg)
                                            .border(1.5.dp, colors.ink.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                            .clickable {
                                                runCatching { uriHandler.openUri(provider.keyPortalUrl) }
                                            }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            Icons.Outlined.OpenInNew,
                                            contentDescription = null,
                                            tint = colors.ink,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "Get Free API Key",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.ink
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = keyInput,
                                    onValueChange = { keyInput = it },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("provider_key_input_${provider.name.lowercase()}"),
                                    placeholder = { Text(provider.keyHint, fontSize = 13.sp, color = colors.mute) },
                                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { showKey = !showKey },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (showKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                                contentDescription = if (showKey) "Hide key" else "Show key",
                                                tint = colors.ink
                                            )
                                        }
                                    },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = colors.ink,
                                        unfocusedBorderColor = colors.ink.copy(alpha = 0.35f),
                                        focusedContainerColor = colors.bg,
                                        unfocusedContainerColor = colors.bg
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    singleLine = true
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    NeoButton(
                                        text = "Save Key",
                                        onClick = { onSaveProviderKey(provider, keyInput.trim()) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("provider_key_save_${provider.name.lowercase()}"),
                                        containerColor = if (provider == AiProvider.GITHUB_MODELS) colors.violet else accent,
                                        contentColor = colors.onAccent
                                    )
                                    if (isConfigured || keyInput.isNotBlank()) {
                                        NeoButton(
                                            text = "Clear",
                                            onClick = {
                                                keyInput = ""
                                                onSaveProviderKey(provider, "")
                                            },
                                            modifier = Modifier.weight(0.8f),
                                            containerColor = colors.bg,
                                            contentColor = colors.ink
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Text(
                text = "Keys are stored locally on your device in DataStore and sent only over HTTPS to each provider's OpenAI-compatible endpoint.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.mute,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}



@Composable
private fun ScoreDots(label: String, score: Int, color: Color) {
    val colors = NexoraThemeTokens.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(text = label, fontSize = 10.sp, color = colors.mute, fontWeight = FontWeight.SemiBold)
        repeat(5) { idx ->
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (idx < score) color else colors.ink.copy(alpha = 0.14f))
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioRunSettingsSheet(
    settings: StudioRunSettings,
    hasActiveProject: Boolean,
    hasMessages: Boolean,
    onUpdateSettings: ((StudioRunSettings) -> StudioRunSettings) -> Unit,
    onOpenModelPicker: () -> Unit,
    onSavePromptToAssets: () -> Unit,
    onExportMarkdown: () -> Unit,
    onClearChat: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = NexoraThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var stopDraft by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.bg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Run Settings",
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = colors.ink
                    )
                    Text(
                        text = "Model, effort, system prompt, tools & safety",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mute
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close", tint = colors.ink)
                }
            }

            // Model Selector Card
            val modelAccent = colors.accentFor(settings.model.accent)
            NeoCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_model_picker_button"),
                backgroundColor = modelAccent.copy(alpha = if (colors.isDark) 0.22f else 0.16f),
                shadowOffset = 3.dp,
                cornerRadius = 18.dp,
                contentPadding = 14.dp,
                onClick = onOpenModelPicker
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "ACTIVE MODEL",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = colors.mute
                        )
                        Text(
                            text = settings.model.displayName,
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = colors.ink
                        )
                        Text(
                            text = "${settings.model.modelId} · thinking ${StudioAiConfig.thinkingLevelName(settings.model, settings.effort)}",
                            fontSize = 11.sp,
                            color = colors.mute
                        )
                    }
                    CompactTag(text = "Switch", bg = colors.ink, fg = colors.bg)
                }
            }

            // Liquid Glass Effort Bar
            Text(
                text = "Working Power",
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = colors.ink
            )
            LiquidGlassEffortBar(
                selectedEffort = settings.effort,
                onSelectEffort = { eff -> onUpdateSettings { it.copy(effort = eff) } }
            )

            HorizontalDivider(color = colors.ink.copy(alpha = 0.12f))

            // System Instructions + Presets
            Text(
                text = "System Instructions",
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = colors.ink
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudioAiConfig.systemPresets.forEach { preset ->
                    val active = settings.systemInstruction.trim() == preset.instruction.trim()
                    SelectablePill(
                        text = preset.label,
                        selected = active,
                        accent = colors.violet,
                        onClick = { onUpdateSettings { it.copy(systemInstruction = preset.instruction) } }
                    )
                }
            }
            OutlinedTextField(
                value = settings.systemInstruction,
                onValueChange = { txt -> onUpdateSettings { it.copy(systemInstruction = txt.take(6000)) } },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                maxLines = 5,
                label = { Text("Persona, tone, output rules") },
                shape = RoundedCornerShape(16.dp)
            )

            // Context Integrations
            NeoCard(
                backgroundColor = colors.card,
                shadowOffset = 3.dp,
                cornerRadius = 18.dp,
                contentPadding = 14.dp
            ) {
                Text(
                    text = "NEXORA Context Integration",
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = colors.ink
                )
                Spacer(Modifier.height(6.dp))
                ToggleRow(
                    title = "Include Thoughts",
                    subtitle = "Stream Gemini's reasoning summary accordion",
                    checked = settings.includeThoughts,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(includeThoughts = v) } }
                )
                ToggleRow(
                    title = "Active Project Context",
                    subtitle = if (hasActiveProject) "Injects project summary, stack & notes" else "Select a project in Studio to inject",
                    checked = settings.injectProjectContext,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(injectProjectContext = v) } }
                )
                ToggleRow(
                    title = "Daily Tasks & Linked Assets",
                    subtitle = "Ground answers in your Top 3 & saved specs",
                    checked = settings.injectTasksAndAssets,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(injectTasksAndAssets = v) } }
                )
            }

            // Tools & Grounding
            val jsonEnabled = settings.jsonPreset != JsonOutputPreset.OFF
            NeoCard(
                backgroundColor = colors.card,
                shadowOffset = 3.dp,
                cornerRadius = 18.dp,
                contentPadding = 14.dp
            ) {
                Text(
                    text = "Tools & Grounding",
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = colors.ink
                )
                Spacer(Modifier.height(4.dp))
                if (jsonEnabled) {
                    Text(
                        text = "Structured JSON is ON — Google Search, URL Context & Code Execution pause automatically while JSON schema is active.",
                        fontSize = 11.sp,
                        color = colors.coral
                    )
                    Spacer(Modifier.height(6.dp))
                }
                ToggleRow(
                    title = "Google Search Grounding",
                    subtitle = "Live web search with clickable source citations",
                    checked = settings.enableGoogleSearch,
                    enabled = !jsonEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(enableGoogleSearch = v) } }
                )
                ToggleRow(
                    title = "URL Context",
                    subtitle = "Read links pasted inside your prompt",
                    checked = settings.enableUrlContext,
                    enabled = !jsonEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(enableUrlContext = v) } }
                )
                ToggleRow(
                    title = "Code Execution",
                    subtitle = "Run Python sandbox to verify math & logic",
                    checked = settings.enableCodeExecution,
                    enabled = !jsonEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(enableCodeExecution = v) } }
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Structured Output (JSON Schema)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.ink
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    JsonOutputPreset.entries.forEach { preset ->
                        SelectablePill(
                            text = preset.label,
                            selected = settings.jsonPreset == preset,
                            accent = colors.amber,
                            onClick = { onUpdateSettings { it.copy(jsonPreset = preset) } }
                        )
                    }
                }
            }

            // Sampling Parameters
            NeoCard(
                backgroundColor = colors.card,
                shadowOffset = 3.dp,
                cornerRadius = 18.dp,
                contentPadding = 14.dp
            ) {
                Text(
                    text = "Generation Parameters",
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = colors.ink
                )
                Spacer(Modifier.height(8.dp))
                LabeledSlider(
                    label = "Temperature",
                    valueText = "%.2f".format(settings.temperature),
                    value = settings.temperature,
                    range = 0f..2f,
                    onValueChange = { v ->
                        val rounded = (v * 20f).roundToInt() / 20f
                        onUpdateSettings { it.copy(temperature = rounded) }
                    }
                )
                LabeledSlider(
                    label = "Top-P",
                    valueText = "%.2f".format(settings.topP),
                    value = settings.topP,
                    range = 0.05f..1f,
                    onValueChange = { v ->
                        val rounded = (v * 20f).roundToInt() / 20f
                        onUpdateSettings { it.copy(topP = rounded.coerceIn(0.05f, 1f)) }
                    }
                )
                LabeledSlider(
                    label = "Max Output Tokens",
                    valueText = "${settings.maxOutputTokens}",
                    value = settings.maxOutputTokens.toFloat(),
                    range = 512f..16384f,
                    onValueChange = { v ->
                        val snapped = ((v / 256f).roundToInt() * 256).coerceIn(512, 16384)
                        onUpdateSettings { it.copy(maxOutputTokens = snapped) }
                    }
                )

                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Stop Sequences (${settings.stopSequences.size}/5)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.ink
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = stopDraft,
                        onValueChange = { stopDraft = it.take(30) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        placeholder = { Text("e.g. END") },
                        shape = RoundedCornerShape(12.dp)
                    )
                    NeoButton(
                        text = "Add",
                        enabled = stopDraft.isNotBlank() && settings.stopSequences.size < 5,
                        containerColor = colors.sky,
                        shadowOffset = 2.dp,
                        onClick = {
                            val clean = stopDraft.trim()
                            if (clean.isNotEmpty() && clean !in settings.stopSequences) {
                                onUpdateSettings { it.copy(stopSequences = (it.stopSequences + clean).take(5)) }
                                stopDraft = ""
                            }
                        }
                    )
                }
                if (settings.stopSequences.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        settings.stopSequences.forEach { seq ->
                            Row(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 36.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(colors.bg)
                                    .border(2.dp, colors.ink, RoundedCornerShape(99.dp))
                                    .clickable {
                                        onUpdateSettings { s -> s.copy(stopSequences = s.stopSequences - seq) }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(seq, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.ink)
                                Icon(Icons.Outlined.Close, contentDescription = "Remove $seq", modifier = Modifier.size(14.dp), tint = colors.mute)
                            }
                        }
                    }
                }
            }

            // Safety Filter Preset
            NeoCard(
                backgroundColor = colors.card,
                shadowOffset = 3.dp,
                cornerRadius = 18.dp,
                contentPadding = 14.dp
            ) {
                Text(
                    text = "Safety Filter",
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = colors.ink
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SafetyPreset.entries.forEach { preset ->
                        SelectablePill(
                            text = preset.label,
                            selected = settings.safetyPreset == preset,
                            accent = colors.mint,
                            onClick = { onUpdateSettings { it.copy(safetyPreset = preset) } }
                        )
                    }
                }
            }

            // Quick Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NeoButton(
                    text = "Save Prompt",
                    containerColor = colors.mint,
                    shadowOffset = 2.dp,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onSavePromptToAssets()
                        onDismiss()
                    }
                )
                NeoButton(
                    text = "Export MD",
                    enabled = hasMessages,
                    containerColor = colors.sky,
                    shadowOffset = 2.dp,
                    modifier = Modifier.weight(1f),
                    leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    onClick = {
                        onExportMarkdown()
                        onDismiss()
                    }
                )
            }
            if (hasMessages) {
                NeoButton(
                    text = "Clear Conversation",
                    containerColor = colors.coral,
                    shadowOffset = 2.dp,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        onClearChat()
                        onDismiss()
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectSystemSheet(
    projects: List<ProjectItem>,
    sessions: List<PlaygroundSession>,
    assets: List<AssetItem>,
    activeProjectId: String?,
    onSelectProject: (String?) -> Unit,
    onCreateProject: () -> Unit,
    onEditProject: (ProjectItem) -> Unit,
    onDeleteProject: (String) -> Unit,
    onOpenTemplates: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = NexoraThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }

    val filtered = remember(projects, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) projects
        else projects.filter {
            it.title.lowercase().contains(q) ||
                it.summary.lowercase().contains(q) ||
                it.stackApps.any { app -> app.lowercase().contains(q) }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.bg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Project System",
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = colors.ink
                    )
                    Text(
                        text = "Switch workspace context for Studio & AI runs",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mute
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close", tint = colors.ink)
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("Search projects or stack tools...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                shape = RoundedCornerShape(16.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NeoButton(
                    text = "New Project",
                    containerColor = colors.violet,
                    shadowOffset = 3.dp,
                    modifier = Modifier.weight(1f),
                    testTag = "project_system_new_btn",
                    leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    onClick = {
                        onDismiss()
                        onCreateProject()
                    }
                )
                NeoButton(
                    text = "Templates",
                    containerColor = colors.amber,
                    shadowOffset = 3.dp,
                    leadingIcon = { Icon(Icons.Rounded.RocketLaunch, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    onClick = {
                        onDismiss()
                        onOpenTemplates()
                    }
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Quick Sandbox option (unscoped)
                item(key = "quick_sandbox") {
                    val selected = activeProjectId == null
                    NeoCard(
                        backgroundColor = if (selected) colors.mint.copy(alpha = if (colors.isDark) 0.25f else 0.18f) else colors.card,
                        borderColor = if (selected) colors.mint else colors.ink,
                        shadowOffset = 3.dp,
                        cornerRadius = 18.dp,
                        contentPadding = 14.dp,
                        onClick = {
                            onSelectProject(null)
                            onDismiss()
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.mint)
                                    .border(2.dp, colors.ink, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(18.dp))
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "Quick Sandbox",
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = colors.ink
                                )
                                Text(
                                    text = "General playground · no project injected",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.mute
                                )
                            }
                            if (selected) {
                                Icon(Icons.Rounded.Check, contentDescription = "Active", tint = colors.ink)
                            }
                        }
                    }
                }

                items(filtered, key = { it.id }) { proj ->
                    val selected = proj.id == activeProjectId
                    val accent = colors.accentFor(AccentKey.fromRaw(proj.accentKey))
                    val chatCount = sessions.count { it.projectId == proj.id }
                    val assetCount = assets.count { it.projectId == proj.id }

                    NeoCard(
                        backgroundColor = if (selected) accent.copy(alpha = if (colors.isDark) 0.24f else 0.16f) else colors.card,
                        borderColor = if (selected) accent else colors.ink,
                        shadowOffset = 3.dp,
                        cornerRadius = 18.dp,
                        contentPadding = 14.dp,
                        onClick = {
                            onSelectProject(proj.id)
                            onDismiss()
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(accent)
                                    .border(2.dp, colors.ink, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = proj.initials.ifBlank { proj.title.take(2).uppercase() },
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onAccent,
                                    fontSize = 14.sp
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = proj.title,
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = colors.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${proj.progress}% · $chatCount chats · $assetCount assets",
                                    fontSize = 11.sp,
                                    color = colors.mute
                                )
                            }
                            IconButton(
                                onClick = {
                                    onDismiss()
                                    onEditProject(proj)
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit ${proj.title}", tint = colors.ink, modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { onDeleteProject(proj.id) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete ${proj.title}", tint = colors.coral, modifier = Modifier.size(18.dp))
                            }
                        }
                        if (proj.summary.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = proj.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.ink.copy(alpha = 0.85f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item(key = "empty_projects") {
                        Text(
                            text = if (projects.isEmpty()) "No projects yet. Tap New Project or Templates to launch your first workspace!" else "No projects match \"$query\".",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mute,
                            modifier = Modifier.padding(vertical = 18.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionHistorySheet(
    sessions: List<PlaygroundSession>,
    projects: List<ProjectItem>,
    activeProjectId: String?,
    activeSessionId: String?,
    onLoadSession: (PlaygroundSession) -> Unit,
    onDeleteSession: (String) -> Unit,
    onNewSession: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = NexoraThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var onlyActiveProject by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }

    val filtered = remember(sessions, onlyActiveProject, activeProjectId, search) {
        val q = search.trim().lowercase()
        sessions.filter { sess ->
            val projectMatch = !onlyActiveProject || sess.projectId == activeProjectId
            val queryMatch = q.isEmpty() || sess.title.lowercase().contains(q)
            projectMatch && queryMatch
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.bg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Studio History",
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = colors.ink
                    )
                    Text(
                        text = "Cloud-synced playground sessions (${sessions.size})",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mute
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close", tint = colors.ink)
                }
            }

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("Search saved chats...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                shape = RoundedCornerShape(16.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SelectablePill(
                    text = "All Chats",
                    selected = !onlyActiveProject,
                    accent = colors.violet,
                    onClick = { onlyActiveProject = false }
                )
                if (activeProjectId != null) {
                    SelectablePill(
                        text = "This Project",
                        selected = onlyActiveProject,
                        accent = colors.sky,
                        onClick = { onlyActiveProject = true }
                    )
                }
                Spacer(Modifier.weight(1f))
                NeoButton(
                    text = "New",
                    containerColor = colors.amber,
                    shadowOffset = 2.dp,
                    onClick = {
                        onNewSession()
                        onDismiss()
                    }
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { sess ->
                    val model = StudioModelOption.fromId(sess.modelId)
                    val projectTitle = projects.firstOrNull { it.id == sess.projectId }?.title
                    val isCurrent = sess.id == activeSessionId

                    NeoCard(
                        backgroundColor = if (isCurrent) colors.violet.copy(alpha = if (colors.isDark) 0.24f else 0.14f) else colors.card,
                        borderColor = if (isCurrent) colors.violet else colors.ink,
                        shadowOffset = 3.dp,
                        cornerRadius = 18.dp,
                        contentPadding = 14.dp,
                        onClick = {
                            onLoadSession(sess)
                            onDismiss()
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = sess.title.ifBlank { "Untitled Chat" },
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = colors.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(4.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CompactTag(
                                        text = model.shortName,
                                        bg = colors.accentFor(model.accent),
                                        fg = colors.onAccent
                                    )
                                    CompactTag(
                                        text = sess.effortKey,
                                        bg = colors.bg,
                                        fg = colors.ink
                                    )
                                    Text(
                                        text = "${sess.messageCount} turns · ${formatRelativeTimestamp(sess.updatedAt)}",
                                        fontSize = 11.sp,
                                        color = colors.mute,
                                        maxLines = 1
                                    )
                                }
                                if (projectTitle != null) {
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = "Project: $projectTitle",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.mute
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onDeleteSession(sess.id) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete chat", tint = colors.coral)
                            }
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item(key = "empty_history") {
                        Text(
                            text = "No saved Studio sessions yet. Send a prompt to auto-save to Firestore!",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mute,
                            modifier = Modifier.padding(vertical = 20.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioAttachmentSheet(
    attachments: List<StudioAttachment>,
    assets: List<AssetItem>,
    onAddAttachment: (StudioAttachment) -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onVoiceResult: (String) -> Unit,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = NexoraThemeTokens.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showAssetsPicker by remember { mutableStateOf(false) }

    val ingestUris: (List<Uri>) -> Unit = { uris ->
        scope.launch {
            uris.take(4).forEach { uri ->
                val result = withContext(Dispatchers.IO) { readStudioAttachment(context, uri) }
                result.onSuccess { att ->
                    onAddAttachment(att)
                    onNotify("Attached ${att.displayName}")
                }.onFailure { err ->
                    onNotify(err.localizedMessage ?: "Could not attach file")
                }
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 4)
    ) { uris ->
        if (uris.isNotEmpty()) {
            ingestUris(uris)
            onDismiss()
        }
    }

    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            ingestUris(uris)
            onDismiss()
        }
    }

    val voiceLauncher = rememberVoiceDictationLauncher(
        prompt = "Speak your Studio prompt",
        onResult = { spoken ->
            onVoiceResult(spoken)
            onDismiss()
        },
        onUnavailable = onNotify
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.bg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Attach Context",
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = colors.ink
                    )
                    Text(
                        text = "Images, PDFs, code, audio, assets or voice · max 6",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mute
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close", tint = colors.ink)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AttachmentActionTile(
                    icon = Icons.Outlined.Image,
                    title = "Images",
                    subtitle = "Photo Picker",
                    accent = colors.violet,
                    modifier = Modifier.weight(1f),
                    testTag = "attach_images_btn",
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                )
                AttachmentActionTile(
                    icon = Icons.Outlined.PictureAsPdf,
                    title = "PDF / Docs",
                    subtitle = "Code, TXT, Audio",
                    accent = colors.amber,
                    modifier = Modifier.weight(1f),
                    testTag = "attach_docs_btn",
                    onClick = {
                        docPicker.launch(
                            arrayOf(
                                "application/pdf",
                                "text/*",
                                "application/json",
                                "audio/*"
                            )
                        )
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AttachmentActionTile(
                    icon = Icons.Outlined.Folder,
                    title = "From Assets",
                    subtitle = "${assets.size} saved",
                    accent = colors.sky,
                    modifier = Modifier.weight(1f),
                    testTag = "attach_assets_btn",
                    onClick = { showAssetsPicker = !showAssetsPicker }
                )
                AttachmentActionTile(
                    icon = Icons.Outlined.Mic,
                    title = "Voice Note",
                    subtitle = "Dictate prompt",
                    accent = colors.coral,
                    modifier = Modifier.weight(1f),
                    testTag = "attach_voice_btn",
                    onClick = voiceLauncher
                )
            }

            if (showAssetsPicker) {
                HorizontalDivider(color = colors.ink.copy(alpha = 0.12f))
                Text(
                    text = "Pick a Workspace Asset",
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = colors.ink
                )
                if (assets.isEmpty()) {
                    Text(
                        text = "No assets saved yet. Save a spec or snippet in Assets tab first.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mute
                    )
                } else {
                    assets.take(8).forEach { asset ->
                        NeoCard(
                            backgroundColor = colors.card,
                            shadowOffset = 2.dp,
                            cornerRadius = 14.dp,
                            contentPadding = 12.dp,
                            onClick = {
                                onAddAttachment(
                                    StudioAttachment(
                                        id = UUID.randomUUID().toString(),
                                        displayName = asset.title,
                                        mimeType = "text/plain",
                                        sizeBytes = asset.content.length.toLong(),
                                        kind = AttachmentKind.ASSET,
                                        textSnippet = asset.content.take(10_000)
                                    )
                                )
                                onNotify("Attached asset: ${asset.title}")
                                onDismiss()
                            }
                        ) {
                            Text(
                                text = asset.title,
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = colors.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${AssetCategory.fromRaw(asset.category).label} · ${asset.content.take(80).replace("\n", " ")}",
                                fontSize = 11.sp,
                                color = colors.mute,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (attachments.isNotEmpty()) {
                HorizontalDivider(color = colors.ink.copy(alpha = 0.12f))
                Text(
                    text = "Queued Attachments (${attachments.size}/6)",
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = colors.ink
                )
                attachments.forEach { att ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.card)
                            .border(2.dp, colors.ink, RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = attachmentIcon(att.kind),
                            contentDescription = null,
                            tint = colors.ink,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(Modifier.weight(1f)) {
                            Text(att.displayName, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${att.kind.label} · ${att.formattedSize()}", fontSize = 11.sp, color = colors.mute)
                        }
                        IconButton(onClick = { onRemoveAttachment(att.id) }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Outlined.Close, contentDescription = "Remove", tint = colors.coral, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyTop3Sheet(
    tasks: List<DailyTask>,
    onToggleTask: (DailyTask) -> Unit,
    onAddTask: () -> Unit,
    onEditTask: (DailyTask) -> Unit,
    onFocusTask: (DailyTask) -> Unit,
    onClearCompleted: () -> Unit,
    onDeleteTask: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = NexoraThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val doneCount = tasks.count { it.completed }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.bg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Daily Top 3",
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = colors.ink
                    )
                    Text(
                        text = "$doneCount of ${tasks.size} completed today",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mute
                    )
                }
                if (doneCount > 0) {
                    SelectablePill(
                        text = "Clear done",
                        selected = false,
                        accent = colors.coral,
                        onClick = onClearCompleted
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close", tint = colors.ink)
                }
            }

            NeoButton(
                text = "Add Task",
                containerColor = colors.mint,
                shadowOffset = 3.dp,
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp)) },
                onClick = {
                    onDismiss()
                    onAddTask()
                }
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(tasks, key = { it.id }) { task ->
                    NeoCard(
                        backgroundColor = if (task.completed) colors.mint.copy(alpha = if (colors.isDark) 0.16f else 0.14f) else colors.card,
                        shadowOffset = 2.dp,
                        cornerRadius = 16.dp,
                        contentPadding = 10.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(
                                onClick = { onToggleTask(task) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = if (task.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = if (task.completed) "Mark incomplete" else "Complete task",
                                    tint = if (task.completed) colors.mint else colors.ink
                                )
                            }
                            Text(
                                text = task.title,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        onDismiss()
                                        onEditTask(task)
                                    },
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                                color = if (task.completed) colors.mute else colors.ink,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            IconButton(
                                onClick = {
                                    onDismiss()
                                    onFocusTask(task)
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Outlined.Timer, contentDescription = "Focus on task", tint = colors.violet, modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { onDeleteTask(task.id) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete task", tint = colors.coral, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                if (tasks.isEmpty()) {
                    item {
                        Text(
                            text = "No daily tasks yet. Add up to 3 wins for today!",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mute,
                            modifier = Modifier.padding(vertical = 18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AttachmentActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier,
    testTag: String,
    onClick: () -> Unit
) {
    val colors = NexoraThemeTokens.colors
    NeoCard(
        modifier = modifier.testTag(testTag),
        backgroundColor = accent.copy(alpha = if (colors.isDark) 0.22f else 0.16f),
        shadowOffset = 3.dp,
        cornerRadius = 18.dp,
        contentPadding = 14.dp,
        onClick = onClick
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent)
                .border(2.dp, colors.ink, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(title, fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = colors.ink)
        Text(subtitle, fontSize = 11.sp, color = colors.mute)
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = NexoraThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = if (enabled) colors.ink else colors.mute
            )
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = colors.mute
            )
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onAccent,
                checkedTrackColor = colors.mint
            )
        )
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val colors = NexoraThemeTokens.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.ink)
            Text(valueText, fontFamily = SpaceGroteskFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.violet)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = colors.violet,
                activeTrackColor = colors.violet
            )
        )
    }
}

@Composable
internal fun CompactTag(text: String, bg: Color, fg: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            fontFamily = SpaceGroteskFontFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = fg,
            maxLines = 1
        )
    }
}

@Composable
internal fun SelectablePill(
    text: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    val colors = NexoraThemeTokens.colors
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .defaultMinSize(minHeight = 40.dp)
            .clip(RoundedCornerShape(99.dp))
            .background(if (selected) accent else colors.card)
            .border(2.dp, colors.ink, RoundedCornerShape(99.dp))
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = if (selected) colors.onAccent else colors.ink,
            maxLines = 1
        )
    }
}

internal fun attachmentIcon(kind: AttachmentKind): ImageVector = when (kind) {
    AttachmentKind.IMAGE -> Icons.Outlined.Image
    AttachmentKind.PDF -> Icons.Outlined.PictureAsPdf
    AttachmentKind.AUDIO -> Icons.Outlined.AudioFile
    AttachmentKind.DOCUMENT -> Icons.Outlined.Description
    AttachmentKind.ASSET -> Icons.Outlined.Folder
}
