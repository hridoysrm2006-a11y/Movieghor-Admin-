package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.data.repository.StreamCheckResult
import com.example.domain.model.StreamSource
import com.example.ui.components.AdminSectionHeader
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.EnterpriseCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateView
import com.example.ui.components.SearchAndFilterBar
import com.example.ui.components.StatusBadge
import com.example.ui.components.StreamTestPlayer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.RoseError

@Composable
fun StreamingScreen(
    streamsState: UiState<List<StreamSource>>,
    lastCheck: Pair<String, StreamCheckResult>?,
    onSaveSource: (StreamSource) -> Unit,
    onDeleteSource: (String) -> Unit,
    onCheckHealth: (StreamSource) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("all") }
    var testingSource by remember { mutableStateOf<StreamSource?>(null) }
    var editingSource by remember { mutableStateOf<StreamSource?>(null) }
    var playbackLog by remember { mutableStateOf<String?>(null) }

    when (streamsState) {
        is UiState.Loading -> LoadingStateView("Loading streaming sources…")
        is UiState.Error -> ErrorStateCard(streamsState.message)
        is UiState.Success -> {
            val filtered = streamsState.data.filter { s ->
                val matchesQ = query.isBlank() || s.contentTitle.contains(query, true) || s.label.contains(query, true)
                val matchesF = filter == "all" || s.protocol.equals(filter, true) || s.healthStatus == filter
                matchesQ && matchesF
            }

            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    AdminSectionHeader(
                        title = "Streaming Control Center",
                        subtitle = "Multi-source HLS/DASH/MP4, 360p-4K, DRM, Geo & real Media3 ExoPlayer verification",
                        actionLabel = "Add Source",
                        actionIcon = Icons.Default.Add,
                        onActionClick = { editingSource = StreamSource() }
                    )
                }

                testingSource?.let { activeTest ->
                    item {
                        StreamTestPlayer(
                            streamUrl = activeTest.url,
                            protocol = activeTest.protocol,
                            onPlaybackDiagnostic = { msg -> playbackLog = "${activeTest.label}: $msg" }
                        )
                    }
                }

                playbackLog?.let { log ->
                    item {
                        EnterpriseCard(borderColor = ElectricCyan) {
                            Text("Latest Player Diagnostic", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                            Text(log, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                item {
                    SearchAndFilterBar(
                        query = query,
                        onQueryChange = { query = it },
                        placeholder = "Search content or source label…",
                        filterOptions = listOf("all", "HLS", "DASH", "MP4", "healthy", "degraded", "broken", "untested"),
                        selectedFilter = filter,
                        onFilterSelected = { filter = it }
                    )
                }

                if (filtered.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "No Stream Sources",
                            description = "Add an HLS (.m3u8), DASH (.mpd), or MP4 source to run real HTTP health checks and ExoPlayer playback tests.",
                            actionLabel = "Add Stream Source",
                            onAction = { editingSource = StreamSource() }
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { src ->
                        EnterpriseCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${src.contentTitle} — ${src.label}", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "${src.protocol} • Default ${src.defaultQuality} • Priority #${src.priority} • DRM: ${if (src.drmEnabled) "Yes" else "No"} • Regions: ${src.allowedRegions.joinToString()}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(src.url, style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                                    Spacer(Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        StatusBadge(src.healthStatus)
                                        if (src.primarySource) StatusBadge("primary")
                                    }
                                    if (lastCheck?.first == src.id) {
                                        Spacer(Modifier.height(4.dp))
                                        Text("Probe: ${lastCheck.second.message}", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { testingSource = src }) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = "Test playback", modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Test Play")
                                }
                                OutlinedButton(onClick = { onCheckHealth(src) }) {
                                    Icon(Icons.Default.NetworkCheck, contentDescription = "Check HTTP health", modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Probe")
                                }
                                IconButton(onClick = { editingSource = src }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit source")
                                }
                                IconButton(onClick = { onDeleteSource(src.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete source", tint = RoseError)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingSource?.let { src ->
        var contentId by remember { mutableStateOf(src.contentId.ifBlank { "global_demo" }) }
        var contentTitle by remember { mutableStateOf(src.contentTitle) }
        var label by remember { mutableStateOf(src.label) }
        var url by remember { mutableStateOf(src.url) }
        var protocol by remember { mutableStateOf(src.protocol) }
        var defaultQuality by remember { mutableStateOf(src.defaultQuality) }
        var priority by remember { mutableStateOf(src.priority.toString()) }
        var audioTracks by remember { mutableStateOf(src.audioTracks.joinToString(", ")) }
        var subtitleTracks by remember { mutableStateOf(src.subtitleTracks.joinToString(", ")) }
        var regions by remember { mutableStateOf(src.allowedRegions.joinToString(", ")) }
        var primary by remember { mutableStateOf(src.primarySource) }
        var drm by remember { mutableStateOf(src.drmEnabled) }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { editingSource = null },
            title = { Text(if (src.id.isBlank()) "Add Stream Source" else "Replace / Edit Source") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = contentId, onValueChange = { contentId = it }, label = { Text("Content ID *") })
                    OutlinedTextField(value = contentTitle, onValueChange = { contentTitle = it }, label = { Text("Content Title *") })
                    OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Source Label (e.g. CDN Primary) *") })
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("Stream URL (https://...) *") })
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("HLS", "DASH", "MP4").forEach { p ->
                            FilterChip(selected = protocol == p, onClick = { protocol = p }, label = { Text(p) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("360p", "480p", "720p", "1080p", "4K").forEach { q ->
                            FilterChip(selected = defaultQuality == q, onClick = { defaultQuality = q }, label = { Text(q) })
                        }
                    }
                    OutlinedTextField(value = priority, onValueChange = { priority = it }, label = { Text("Priority (1 = Primary)") })
                    OutlinedTextField(value = audioTracks, onValueChange = { audioTracks = it }, label = { Text("Audio Tracks") })
                    OutlinedTextField(value = subtitleTracks, onValueChange = { subtitleTracks = it }, label = { Text("Subtitle Tracks") })
                    OutlinedTextField(value = regions, onValueChange = { regions = it }, label = { Text("Geo Regions (e.g. GLOBAL, BD, US)") })
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Primary Source")
                        Switch(checked = primary, onCheckedChange = { primary = it })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("DRM Protected")
                        Switch(checked = drm, onCheckedChange = { drm = it })
                    }
                    err?.let { Text(it, color = RoseError, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (contentTitle.isBlank() || label.isBlank() || (!url.startsWith("http://") && !url.startsWith("https://"))) {
                        err = "Valid title, label, and http(s) URL are required."
                        return@Button
                    }
                    onSaveSource(
                        src.copy(
                            contentId = contentId.trim(),
                            contentTitle = contentTitle.trim(),
                            label = label.trim(),
                            url = url.trim(),
                            protocol = protocol,
                            defaultQuality = defaultQuality,
                            priority = priority.toIntOrNull()?.coerceIn(1, 100) ?: 1,
                            primarySource = primary,
                            drmEnabled = drm,
                            audioTracks = audioTracks.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                            subtitleTracks = subtitleTracks.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                            allowedRegions = regions.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                        )
                    )
                    editingSource = null
                }) { Text("Save Source") }
            },
            dismissButton = { TextButton(onClick = { editingSource = null }) { Text("Cancel") } }
        )
    }
}
