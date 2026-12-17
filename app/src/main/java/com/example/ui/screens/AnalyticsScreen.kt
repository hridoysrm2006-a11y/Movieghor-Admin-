package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddChart
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.DateRangeFilter
import com.example.domain.model.AnimeItem
import com.example.domain.model.CommunityPost
import com.example.domain.model.EndUserRecord
import com.example.domain.model.ManagedRecord
import com.example.domain.model.Movie
import com.example.domain.model.SeriesItem
import com.example.domain.model.StreamSource
import com.example.ui.components.AdminSectionHeader
import com.example.ui.components.BarBreakdownChart
import com.example.ui.components.ChartDataPoint
import com.example.ui.components.DonutDistributionChart
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.EnterpriseCard
import com.example.ui.components.KpiMetricTile
import com.example.ui.components.SmoothAreaLineChart
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseError
import com.example.ui.theme.VioletPrimary

@Composable
fun AnalyticsScreen(
    movies: List<Movie>,
    series: List<SeriesItem>,
    anime: List<AnimeItem>,
    users: List<EndUserRecord>,
    posts: List<CommunityPost>,
    streams: List<StreamSource>,
    analyticsEvents: List<ManagedRecord>,
    onLogEvent: (ManagedRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var dateRange by remember { mutableStateOf(DateRangeFilter.LAST_30) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showLogEventDialog by remember { mutableStateOf(false) }

    val cutoffSeconds = remember(dateRange) {
        (System.currentTimeMillis() / 1000L) - (dateRange.days * 86400L)
    }

    val activeMovies = movies.filter { it.status != "deleted" }
    val filteredEvents = analyticsEvents.filter { (it.createdAt?.seconds ?: Long.MAX_VALUE) >= cutoffSeconds }

    val totalViews = activeMovies.sumOf { it.viewsCount } + series.sumOf { it.viewsCount }
    val totalDownloads = activeMovies.sumOf { it.downloadsCount } + users.sumOf { it.downloadCount.toLong() }
    val dauCount = users.count { (it.lastActiveAt?.seconds ?: 0L) >= ((System.currentTimeMillis() / 1000L) - 86400L) }
    val mauCount = users.count { (it.lastActiveAt?.seconds ?: 0L) >= ((System.currentTimeMillis() / 1000L) - 30L * 86400L) }
    val activeUsers = users.count { it.accountStatus == "active" }
    val avgRuntimeMin = if (activeMovies.isEmpty()) 0 else activeMovies.map { it.runtimeMinutes }.average().toInt()
    val retentionPct = if (users.isEmpty()) 0 else ((activeUsers.toDouble() / users.size) * 100).toInt()
    val brokenPlaybackCount = streams.count { it.healthStatus == "broken" } +
        filteredEvents.count { it.kind == "playback_failure" }

    val genreBreakdown = remember(activeMovies) {
        activeMovies.flatMap { it.genres }
            .groupingBy { it.trim() }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(5)
    }

    val csvReport = remember(movies, users, streams, filteredEvents, dateRange) {
        buildAnalyticsCsv(
            dateRange = dateRange,
            activeMovies = activeMovies,
            users = users,
            streams = streams,
            events = filteredEvents
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            AdminSectionHeader(
                title = "Analytics & Telemetry",
                subtitle = "Audience growth, watch behavior, playback quality & CSV export",
                actionLabel = "Export CSV",
                actionIcon = Icons.Default.FileDownload,
                onActionClick = { showExportDialog = true }
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LazyRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(DateRangeFilter.entries) { filter ->
                        FilterChip(
                            selected = filter == dateRange,
                            onClick = { dateRange = filter },
                            label = { Text(filter.label) }
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                OutlinedButton(
                    onClick = { showLogEventDialog = true },
                    modifier = Modifier.testTag("log_analytics_event_button")
                ) {
                    Icon(Icons.Default.AddChart, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Log Event")
                }
            }
        }

        // KPI Grid
        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val cols = if (maxWidth > 720.dp) 4 else 2
                val tiles = listOf(
                    Triple("DAU / MAU", "$dauCount / $mauCount", "$activeUsers active accounts") to Icons.Default.People,
                    Triple("Watch Views", totalViews.toString(), "Avg runtime ${avgRuntimeMin}m") to Icons.Default.PlayCircle,
                    Triple("Downloads", totalDownloads.toString(), "${activeMovies.size} active titles") to Icons.Default.Download,
                    Triple("Playback & Errors", "${streams.count { it.healthStatus == "healthy" }} OK", "$brokenPlaybackCount issues • $retentionPct% standing") to Icons.Default.Speed
                )
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    tiles.chunked(cols).forEach { chunk ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            chunk.forEachIndexed { idx, (triple, icon) ->
                                val accent = when (idx % 4) {
                                    0 -> ElectricCyan
                                    1 -> VioletPrimary
                                    2 -> EmeraldSuccess
                                    else -> AmberWarning
                                }
                                KpiMetricTile(
                                    label = triple.first,
                                    value = triple.second,
                                    caption = triple.third,
                                    icon = icon,
                                    accentColor = accent,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(cols - chunk.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }

        // User & Engagement Curve
        item {
            val points = listOf(
                ChartDataPoint("Registered", users.size.toFloat(), VioletPrimary),
                ChartDataPoint("Active", activeUsers.toFloat(), EmeraldSuccess),
                ChartDataPoint("MAU", mauCount.toFloat(), ElectricCyan),
                ChartDataPoint("DAU", dauCount.toFloat(), AmberWarning),
                ChartDataPoint("Posts", posts.size.toFloat(), VioletPrimary)
            )
            SmoothAreaLineChart(
                title = "User Activity & Retention Funnel",
                subtitle = "Computed directly from /users & /community_posts timestamps",
                points = points,
                lineColor = ElectricCyan
            )
        }

        // Genre & Movie Popularity
        item {
            val palette = listOf(VioletPrimary, ElectricCyan, EmeraldSuccess, AmberWarning, RoseError)
            DonutDistributionChart(
                title = "Genre Popularity Breakdown",
                subtitle = "Distribution across published & draft movies",
                slices = genreBreakdown.mapIndexed { idx, entry ->
                    ChartDataPoint(entry.key, entry.value.toFloat(), palette[idx % palette.size])
                }
            )
        }

        // Country & Device Statistics from movies + analytics_events
        item {
            val countryBars = activeMovies
                .map { it.country.ifBlank { "Global" } }
                .groupingBy { it }
                .eachCount()
                .entries
                .sortedByDescending { it.value }
                .take(5)
                .map { ChartDataPoint(it.key.take(10), it.value.toFloat(), EmeraldSuccess) }
            BarBreakdownChart(
                title = "Catalog & Regional Distribution",
                subtitle = "Title concentration by production country (${anime.size} anime, ${series.size} series)",
                bars = countryBars
            )
        }

        // Playback Quality & Device Telemetry
        item {
            val qualityCounts = streams.groupBy { it.defaultQuality.ifBlank { "720p" } }
            val deviceEvents = filteredEvents.filter { it.str("device").isNotBlank() }
                .groupBy { it.str("device") }
            EnterpriseCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Devices, contentDescription = null, tint = ElectricCyan)
                    Spacer(Modifier.width(8.dp))
                    Text("Playback Quality, Buffering & Device Stats", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Default stream profiles: " + if (qualityCounts.isEmpty()) "No stream sources registered yet." else qualityCounts.entries.joinToString(" • ") { "${it.key}: ${it.value.size}" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Logged device telemetry (${dateRange.label}): " + if (deviceEvents.isEmpty()) "No device events logged in range." else deviceEvents.entries.joinToString(" • ") { "${it.key}: ${it.value.size}" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Recorded Analytics Events Stream
        item {
            Text(
                text = "Telemetry Event Log (${filteredEvents.size})",
                style = MaterialTheme.typography.titleMedium
            )
        }

        if (filteredEvents.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Telemetry Events in ${dateRange.label}",
                    description = "Client watch, buffering, device, and country events stored in /analytics_events appear here.",
                    icon = Icons.Default.Analytics,
                    actionLabel = "Log Diagnostic Event",
                    onAction = { showLogEventDialog = true }
                )
            }
        } else {
            items(filteredEvents.take(25), key = { it.id }) { ev ->
                EnterpriseCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ev.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${ev.kind} • ${ev.subtitle.ifBlank { ev.str("country", "Global") }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusBadge(ev.status)
                    }
                }
            }
        }
    }

    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = { Text("Analytics CSV Export (${dateRange.label})") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = csvReport,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/csv"
                        putExtra(Intent.EXTRA_SUBJECT, "MovieGhor Analytics (${dateRange.label})")
                        putExtra(Intent.EXTRA_TEXT, csvReport)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share Analytics CSV"))
                }) {
                    Icon(Icons.Default.Share, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Share CSV")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExportDialog = false }) { Text("Close") }
            }
        )
    }

    if (showLogEventDialog) {
        var title by remember { mutableStateOf("Watch Session Snapshot") }
        var kind by remember { mutableStateOf("playback_metric") }
        var country by remember { mutableStateOf("Bangladesh") }
        var device by remember { mutableStateOf("Android Mobile") }
        var bufferingMs by remember { mutableStateOf("240") }

        AlertDialog(
            onDismissRequest = { showLogEventDialog = false },
            title = { Text("Record Analytics Event") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Event Title") }, singleLine = true)
                    OutlinedTextField(value = kind, onValueChange = { kind = it }, label = { Text("Event Kind (playback_metric / playback_failure)") }, singleLine = true)
                    OutlinedTextField(value = country, onValueChange = { country = it }, label = { Text("Country") }, singleLine = true)
                    OutlinedTextField(value = device, onValueChange = { device = it }, label = { Text("Device Class") }, singleLine = true)
                    OutlinedTextField(value = bufferingMs, onValueChange = { bufferingMs = it.filter { c -> c.isDigit() } }, label = { Text("Buffering Avg (ms)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onLogEvent(
                        ManagedRecord(
                            kind = kind.ifBlank { "playback_metric" },
                            title = title.ifBlank { "Telemetry Event" },
                            subtitle = "$country • $device • ${bufferingMs.ifBlank { "0" }}ms buffer",
                            status = if (kind == "playback_failure") "error" else "ok",
                            payload = mapOf(
                                "country" to country,
                                "device" to device,
                                "bufferingMs" to (bufferingMs.toIntOrNull() ?: 0)
                            )
                        )
                    )
                    showLogEventDialog = false
                }) { Text("Save Event") }
            },
            dismissButton = {
                TextButton(onClick = { showLogEventDialog = false }) { Text("Cancel") }
            }
        )
    }
}

private fun buildAnalyticsCsv(
    dateRange: DateRangeFilter,
    activeMovies: List<Movie>,
    users: List<EndUserRecord>,
    streams: List<StreamSource>,
    events: List<ManagedRecord>
): String = buildString {
    appendLine("Section,Metric,Value,Detail")
    appendLine("Summary,DateRange,${dateRange.label},Live Firestore Export")
    appendLine("Summary,Movies,${activeMovies.size},${activeMovies.count { it.status == "published" }} published")
    appendLine("Summary,Users,${users.size},${users.count { it.accountStatus == "active" }} active")
    appendLine("Summary,StreamSources,${streams.size},${streams.count { it.healthStatus == "broken" }} broken")
    appendLine("Summary,EventsInRange,${events.size},Recorded telemetry events")
    appendLine()
    appendLine("TopMovies,Title,Views,Downloads")
    activeMovies.sortedByDescending { it.viewsCount }.take(15).forEach { m ->
        val safeTitle = m.title.replace(",", " ")
        appendLine("Movie,$safeTitle,${m.viewsCount},${m.downloadsCount}")
    }
}
