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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.domain.model.AccentKey
import com.example.domain.model.TimelineEvent
import com.example.domain.model.TimelineEventType
import com.example.ui.components.ErrorBanner
import com.example.ui.components.NeoCard
import com.example.ui.components.NexoraHeader
import com.example.ui.components.formatRelativeTimestamp
import com.example.ui.theme.NexoraThemeTokens
import java.util.Calendar

private fun dayBucketLabel(event: TimelineEvent): String {
    val ts = event.createdAt?.toDate() ?: return "Today"
    val nowCal = Calendar.getInstance()
    val evCal = Calendar.getInstance().apply { time = ts }
    val sameYear = nowCal.get(Calendar.YEAR) == evCal.get(Calendar.YEAR)
    val dayDiff = nowCal.get(Calendar.DAY_OF_YEAR) - evCal.get(Calendar.DAY_OF_YEAR)
    return when {
        sameYear && dayDiff == 0 -> "Today"
        sameYear && dayDiff == 1 -> "Yesterday"
        else -> "Earlier"
    }
}

@Composable
fun TimelineScreen(
    isDarkMode: Boolean,
    isCalmMode: Boolean,
    accessBadgeText: String,
    timelineState: UiState<List<TimelineEvent>>,
    onToggleLamp: () -> Unit,
    onToggleCalm: () -> Unit,
    onDeleteEvent: (String) -> Unit
) {
    val colors = NexoraThemeTokens.colors
    var filter by remember { mutableStateOf<TimelineEventType?>(null) }

    val events = (timelineState as? UiState.Success)?.data.orEmpty()
    val filtered = remember(events, filter) {
        events.filter { filter == null || TimelineEventType.fromRaw(it.eventType) == filter }
    }
    val grouped = remember(filtered) {
        filtered.groupBy { dayBucketLabel(it) }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 180.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            NexoraHeader(isDarkMode, isCalmMode, accessBadgeText, onToggleLamp, onToggleCalm)
        }
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Timeline", style = MaterialTheme.typography.headlineLarge, color = colors.ink)
                if (events.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.mint)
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
            Text("Every check-off, focus session, draft restore, spec & decision in order.", style = MaterialTheme.typography.bodySmall, color = colors.mute)
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterPill(label = "All", selected = filter == null, onClick = { filter = null })
                }
                items(TimelineEventType.entries) { type ->
                    FilterPill(
                        label = type.label,
                        selected = filter == type,
                        onClick = { filter = if (filter == type) null else type }
                    )
                }
            }
        }

        when (timelineState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = colors.violet)
                }
            }
            is UiState.Error -> item { ErrorBanner(message = timelineState.message) }
            else -> {
                if (filtered.isEmpty()) {
                    item {
                        NeoCard(contentPadding = 22.dp) {
                            Icon(Icons.Rounded.AccessTime, null, tint = colors.mint, modifier = Modifier.size(32.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("Quiet timeline", style = MaterialTheme.typography.titleLarge, color = colors.ink)
                            Text(
                                "Check off a Daily Top 3 item, finish a Focus session, or run the Stuck Solver to populate your feed.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mute
                            )
                        }
                    }
                } else {
                    listOf("Today", "Yesterday", "Earlier").forEach { section ->
                        val sectionEvents = grouped[section].orEmpty()
                        if (sectionEvents.isNotEmpty()) {
                            item(key = "header_$section") {
                                Text(
                                    text = section.uppercase(),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colors.mute,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                            items(sectionEvents, key = { it.id }) { event ->
                                val accent = colors.accentFor(AccentKey.fromRaw(event.accentKey))
                                val type = TimelineEventType.fromRaw(event.eventType)
                                NeoCard(contentPadding = 14.dp, shadowOffset = 3.dp) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 3.dp)
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(accent)
                                                .border(2.5.dp, colors.ink, CircleShape)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    type.label.uppercase(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = accent
                                                )
                                                Text(
                                                    formatRelativeTimestamp(event.createdAt),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.mute
                                                )
                                            }
                                            Text(event.title, style = MaterialTheme.typography.titleMedium, color = colors.ink)
                                            if (event.detail.isNotBlank()) {
                                                Text(event.detail, style = MaterialTheme.typography.bodySmall, color = colors.mute)
                                            }
                                        }
                                        IconButton(onClick = { onDeleteEvent(event.id) }) {
                                            Icon(
                                                Icons.Rounded.Delete,
                                                contentDescription = "Delete timeline event",
                                                tint = colors.mute,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
