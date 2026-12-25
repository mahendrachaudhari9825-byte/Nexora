package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.UiState
import com.example.core.persistPickedImage
import com.example.core.shareTextContent
import com.example.domain.model.AssetCategory
import com.example.domain.model.AssetItem
import com.example.ui.components.ErrorBanner
import com.example.ui.components.NeoButton
import com.example.ui.components.NeoCard
import com.example.ui.components.NexoraHeader
import com.example.ui.components.formatRelativeTimestamp
import com.example.ui.theme.NexoraThemeTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AssetsScreen(
    isDarkMode: Boolean,
    isCalmMode: Boolean,
    accessBadgeText: String,
    assetsState: UiState<List<AssetItem>>,
    onToggleLamp: () -> Unit,
    onToggleCalm: () -> Unit,
    onCreateAsset: (title: String, category: AssetCategory, content: String, imageUri: String?) -> Unit,
    onUpdateAsset: (id: String, title: String, category: AssetCategory, content: String, imageUri: String?) -> Unit,
    onDeleteAsset: (String) -> Unit,
    onCopyMessage: (String) -> Unit
) {
    val colors = NexoraThemeTokens.colors
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<AssetCategory?>(null) }
    var showEditorSheet by remember { mutableStateOf(false) }
    var editingAsset by remember { mutableStateOf<AssetItem?>(null) }
    var previewAsset by remember { mutableStateOf<AssetItem?>(null) }

    val allAssets = (assetsState as? UiState.Success)?.data.orEmpty()
    val filtered = remember(allAssets, search, selectedCategory) {
        allAssets.filter { asset ->
            val catOk = selectedCategory == null || AssetCategory.fromRaw(asset.category) == selectedCategory
            val q = search.trim()
            val qOk = q.isEmpty() || asset.title.contains(q, true) || asset.content.contains(q, true)
            catOk && qOk
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 180.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            NexoraHeader(isDarkMode, isCalmMode, accessBadgeText, onToggleLamp, onToggleCalm)
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Assets", style = MaterialTheme.typography.headlineLarge, color = colors.ink)
                        if (allAssets.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.violet)
                                    .border(2.dp, colors.ink, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    "${filtered.size}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.onAccent
                                )
                            }
                        }
                    }
                    Text("Stacks, specs, snippets & visuals", style = MaterialTheme.typography.bodySmall, color = colors.mute)
                }
                NeoButton(
                    text = "+ Add",
                    onClick = {
                        editingAsset = null
                        showEditorSheet = true
                    },
                    containerColor = colors.amber,
                    shadowOffset = 2.dp,
                    testTag = "add_asset_button"
                )
            }
        }
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search assets...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(18.dp)
            )
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterPill(
                        label = "All",
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null }
                    )
                }
                items(AssetCategory.entries) { cat ->
                    FilterPill(
                        label = cat.label,
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat }
                    )
                }
            }
        }

        when (assetsState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = colors.violet)
                }
            }
            is UiState.Error -> item { ErrorBanner(message = assetsState.message) }
            else -> {
                if (filtered.isEmpty()) {
                    item {
                        NeoCard(contentPadding = 22.dp) {
                            Icon(Icons.Rounded.FolderOpen, null, tint = colors.violet, modifier = Modifier.size(34.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("No assets yet", style = MaterialTheme.typography.titleLarge, color = colors.ink)
                            Text(
                                "Save Handoff Bridge specs, code snippets, Color Token palettes, or visuals picked from your device.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mute
                            )
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { asset ->
                        val cat = AssetCategory.fromRaw(asset.category)
                        val badgeColor = when (cat) {
                            AssetCategory.STACK -> colors.violet
                            AssetCategory.SPEC -> colors.amber
                            AssetCategory.CODE -> colors.mint
                            AssetCategory.LINK -> colors.sky
                            AssetCategory.IMAGE -> colors.coral
                        }
                        NeoCard(
                            contentPadding = 14.dp,
                            onClick = { previewAsset = asset }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(badgeColor)
                                        .border(2.dp, colors.ink, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(cat.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = colors.onAccent)
                                }
                                Text(
                                    formatRelativeTimestamp(asset.updatedAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.mute
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(asset.title, style = MaterialTheme.typography.titleMedium, color = colors.ink)
                            if (!asset.imageUri.isNullOrBlank()) {
                                Spacer(Modifier.height(8.dp))
                                AsyncImage(
                                    model = Uri.parse(asset.imageUri),
                                    contentDescription = asset.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(140.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .border(2.5.dp, colors.ink, RoundedCornerShape(14.dp))
                                )
                            }
                            if (asset.content.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    asset.content,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.mute,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                if (asset.content.isNotBlank()) {
                                    IconButton(onClick = {
                                        clipboard.setText(AnnotatedString(asset.content))
                                        onCopyMessage("Asset content copied")
                                    }) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy asset", tint = colors.ink)
                                    }
                                    IconButton(onClick = {
                                        shareTextContent(context, asset.title, asset.content)
                                    }) {
                                        Icon(Icons.Rounded.IosShare, contentDescription = "Share asset", tint = colors.ink)
                                    }
                                }
                                IconButton(onClick = {
                                    editingAsset = asset
                                    showEditorSheet = true
                                }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit asset", tint = colors.ink)
                                }
                                IconButton(onClick = { onDeleteAsset(asset.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete asset", tint = colors.coral)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditorSheet) {
        val current = editingAsset
        var title by remember(current) { mutableStateOf(current?.title.orEmpty()) }
        var content by remember(current) { mutableStateOf(current?.content.orEmpty()) }
        var category by remember(current) { mutableStateOf(current?.let { AssetCategory.fromRaw(it.category) } ?: AssetCategory.STACK) }
        var imageUri by remember(current) { mutableStateOf(current?.imageUri) }
        var isCopyingImage by remember { mutableStateOf(false) }

        val picker = rememberLauncherForActivityResult(
            ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) {
                isCopyingImage = true
                scope.launch {
                    val persisted = withContext(Dispatchers.IO) {
                        persistPickedImage(context, uri)
                    }
                    imageUri = persisted
                    isCopyingImage = false
                    if (persisted == null) onCopyMessage("Could not save image copy.")
                }
            }
        }

        NexoraBottomSheet(onDismiss = { showEditorSheet = false }) {
            Text(
                if (current == null) "Add Asset" else "Edit Asset",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.ink
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(120) },
                label = { Text("Asset title") },
                modifier = Modifier.fillMaxWidth()
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssetCategory.entries.forEach { cat ->
                    FilterPill(
                        label = cat.label,
                        selected = category == cat,
                        onClick = { category = cat }
                    )
                }
            }
            if (category == AssetCategory.IMAGE) {
                NeoButton(
                    text = when {
                        isCopyingImage -> "Saving image..."
                        imageUri == null -> "Pick image"
                        else -> "Image saved locally"
                    },
                    enabled = !isCopyingImage,
                    onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    containerColor = colors.sky,
                    leadingIcon = { Icon(Icons.Rounded.Image, null, modifier = Modifier.size(18.dp)) }
                )
            }
            OutlinedTextField(
                value = content,
                onValueChange = { content = it.take(12000) },
                label = { Text("Notes, code, or link") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            NeoButton(
                text = if (current == null) "Save Asset" else "Update Asset",
                enabled = title.isNotBlank() && !isCopyingImage,
                onClick = {
                    if (current == null) {
                        onCreateAsset(title, category, content, imageUri)
                    } else {
                        onUpdateAsset(current.id, title, category, content, imageUri)
                    }
                    showEditorSheet = false
                },
                containerColor = colors.mint,
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = { Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp)) }
            )
        }
    }

    previewAsset?.let { asset ->
        val cat = AssetCategory.fromRaw(asset.category)
        NexoraBottomSheet(onDismiss = { previewAsset = null }) {
            Text(asset.title, style = MaterialTheme.typography.headlineMedium, color = colors.ink)
            Text("${cat.label} · ${formatRelativeTimestamp(asset.updatedAt)}", style = MaterialTheme.typography.labelSmall, color = colors.mute)
            if (!asset.imageUri.isNullOrBlank()) {
                AsyncImage(
                    model = Uri.parse(asset.imageUri),
                    contentDescription = asset.title,
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .border(2.5.dp, colors.ink, RoundedCornerShape(16.dp))
                )
            }
            if (asset.content.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (cat == AssetCategory.CODE || cat == AssetCategory.SPEC) colors.ink else colors.bg)
                        .border(2.dp, colors.ink, RoundedCornerShape(14.dp))
                        .padding(14.dp)
                ) {
                    Text(
                        text = asset.content,
                        fontFamily = if (cat == AssetCategory.CODE || cat == AssetCategory.SPEC) FontFamily.Monospace else FontFamily.Default,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = if (cat == AssetCategory.CODE || cat == AssetCategory.SPEC) colors.bg else colors.ink
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (asset.content.isNotBlank()) {
                    NeoButton(
                        text = "Copy",
                        onClick = {
                            clipboard.setText(AnnotatedString(asset.content))
                            onCopyMessage("Copied!")
                        },
                        containerColor = colors.amber,
                        modifier = Modifier.weight(1f)
                    )
                    NeoButton(
                        text = "Share",
                        onClick = { shareTextContent(context, asset.title, asset.content) },
                        containerColor = colors.mint,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = NexoraThemeTokens.colors
    Box(
        modifier = Modifier
            .height(40.dp)
            .clip(RoundedCornerShape(99.dp))
            .background(if (selected) colors.violet else colors.card)
            .border(2.5.dp, colors.ink, RoundedCornerShape(99.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = if (selected) colors.onAccent else colors.ink
        )
    }
}
