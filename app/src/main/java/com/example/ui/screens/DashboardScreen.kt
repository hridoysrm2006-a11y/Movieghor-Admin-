package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.core.AdminLocalPreferences
import com.example.core.AdminModule
import com.example.core.DateRangeFilter
import com.example.domain.model.AnimeItem
import com.example.domain.model.AuditLog
import com.example.domain.model.CommentRecord
import com.example.domain.model.CommunityPost
import com.example.domain.model.EndUserRecord
import com.example.domain.model.EpisodeItem
import com.example.domain.model.ManagedRecord
import com.example.domain.model.ModerationReport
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    movies: List<Movie>,
    series: List<SeriesItem>,
    episodes: List<EpisodeItem>,
    anime: List<AnimeItem>,
    users: List<EndUserRecord>,
    posts: List<CommunityPost>,
    comments: List<CommentRecord>,
    reports: List<ModerationReport>,
    streams: List<StreamSource>,
    auditLogs: List<AuditLog>,
    analyticsEvents: List<ManagedRecord>,
    prefs: AdminLocalPreferences,
    onUpdateWidgets: (Boolean, Boolean, Boolean, Boolean) -> Unit,
    onNavigate: (AdminModule) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedDateFilter by remember { mutableStateOf(DateRangeFilter.LAST_30) }
    var showCustomizeDialog by remember { mutableStateOf(false) }

    val cutoffSeconds = remember(selectedDateFilter) {
        (System.currentTimeMillis() / 1000L) - (selectedDateFilter.days * 86400L)
    }

    val activeMovies = movies.filter { it.status != "deleted" }
    val totalViews = activeMovies.sumOf { it.viewsCount } + series.sumOf { it.viewsCount }
    val totalDownloads = activeMovies.sumOf { it.downloadsCount } + users.sumOf { it.downloadCount.toLong() }
    val activeUsers = users.count { it.accountStatus == "active" }
    val newUsersInRange = users.count { (it.createdAt?.seconds ?: 0L) >= cutoffSeconds }
    val totalReactions = posts.sumOf { it.likesCount + it.careCount + it.loveCount + it.hahaCount + it.angryCount }
    val openReports = reports.count { it.status == "open" || it.status == "investigating" }
    val brokenStreams = streams.count { it.healthStatus == "broken" }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            AdminSectionHeader(
                title = "Executive Command Dashboard",
                subtitle = "Live Firestore telemetry across catalog, streaming & community",
                actionLabel = "Widgets",
                actionIcon = Icons.Default.Tune,
                onActionClick = { showCustomizeDialog = true }
            )
        }

        // Date Filters
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(DateRangeFilter.entries) { filter ->
                    FilterChip(
                        selected = filter == selectedDateFilter,
                        onClick = { selectedDateFilter = filter },
                        label = { Text(filter.label) }
                    )
                }
            }
        }

        // Quick Action Row
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    Button(onClick = { onNavigate(AdminModule.AI_ASSISTANT) }) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("AI Insights")
                    }
                }
                item {
                    OutlinedButton(onClick = { onNavigate(AdminModule.MOVIES) }) {
                        Text("+ Add Movie")
                    }
                }
                item {
                    OutlinedButton(onClick = { onNavigate(AdminModule.STREAMING) }) {
                        Text("Test Streams ($brokenStreams broken)")
                    }
                }
                item {
                    OutlinedButton(onClick = { onNavigate(AdminModule.REPORTS) }) {
                        Text("Open Reports ($openReports)")
                    }
                }
            }
        }

        // KPI Grid
        if (prefs.showRevenueKpis) {
            item {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val columns = if (maxWidth > 720.dp) 4 else 2
                    val rows = listOf(
                        Triple("Movies", activeMovies.size.toString(), "${activeMovies.count { it.status == "published" }} published") to Icons.Default.Movie,
                        Triple("Series & Anime", "${series.size} / ${anime.size}", "${episodes.size} episodes") to Icons.Default.Tv,
                        Triple("Users ($activeUsers active)", users.size.toString(), "+$newUsersInRange in ${selectedDateFilter.label}") to Icons.Default.People,
                        Triple("Total Views", totalViews.toString(), "${streams.size} stream sources") to Icons.Default.Visibility,
                        Triple("Downloads", totalDownloads.toString(), "Catalog + user logs") to Icons.Default.Download,
                        Triple("Community", "${posts.size} posts", "${comments.size} comments • $totalReactions reactions") to Icons.Default.Forum,
                        Triple("Stream Health", "${streams.count { it.healthStatus == "healthy" }}/${streams.size}", "$brokenStreams broken") to Icons.Default.PlayCircle,
                        Triple("System & Firebase", "Connected", "$openReports open reports") to Icons.Default.CloudDone
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        rows.chunked(columns).forEach { chunk ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                chunk.forEachIndexed { idx, (triple, icon) ->
                                    val accent = when (idx % 4) {
                                        0 -> VioletPrimary
                                        1 -> ElectricCyan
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
                                repeat(columns - chunk.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Charts
        if (prefs.showCharts) {
            item {
                val userGrowthPoints = listOf(
                    ChartDataPoint("Total", users.size.toFloat(), VioletPrimary),
                    ChartDataPoint("Active", activeUsers.toFloat(), EmeraldSuccess),
                    ChartDataPoint("Verified", users.count { it.verified }.toFloat(), ElectricCyan),
                    ChartDataPoint("New", newUsersInRange.toFloat(), AmberWarning)
                )
                SmoothAreaLineChart(
                    title = "User Growth & Account Standing",
                    subtitle = "Derived from live /users Firestore documents",
                    points = userGrowthPoints,
                    lineColor = ElectricCyan
                )
            }

            item {
                val viewBars = activeMovies
                    .sortedByDescending { it.viewsCount }
                    .take(5)
                    .map { ChartDataPoint(it.title.take(10), it.viewsCount.toFloat(), VioletPrimary) }
                BarBreakdownChart(
                    title = "Movie Views & Popularity",
                    subtitle = "Top watched titles from /movies",
                    bars = viewBars
                )
            }

            item {
                val downloadBars = activeMovies
                    .sortedByDescending { it.downloadsCount }
                    .take(5)
                    .map { ChartDataPoint(it.title.take(10), it.downloadsCount.toFloat(), EmeraldSuccess) }
                BarBreakdownChart(
                    title = "Download Statistics",
                    subtitle = "Top downloaded titles in MovieGhor",
                    bars = downloadBars
                )
            }

            item {
                val catalogSlices = listOf(
                    ChartDataPoint("Movies", activeMovies.size.toFloat(), VioletPrimary),
                    ChartDataPoint("Series", series.size.toFloat(), ElectricCyan),
                    ChartDataPoint("Anime", anime.size.toFloat(), EmeraldSuccess),
                    ChartDataPoint("Episodes", episodes.size.toFloat(), AmberWarning)
                )
                DonutDistributionChart(
                    title = "Content Popularity & Catalog Mix",
                    subtitle = "Real distribution across Firestore content collections",
                    slices = catalogSlices
                )
            }

            item {
                val communityBars = listOf(
                    ChartDataPoint("Posts", posts.size.toFloat(), VioletPrimary),
                    ChartDataPoint("Comments", comments.size.toFloat(), ElectricCyan),
                    ChartDataPoint("Reactions", totalReactions.toFloat(), EmeraldSuccess),
                    ChartDataPoint("Events", analyticsEvents.size.toFloat(), AmberWarning)
                )
                BarBreakdownChart(
                    title = "Community Activity",
                    subtitle = "Posts, comments, reactions & logged events",
                    bars = communityBars
                )
            }
        }

        // Recently Added, Most Watched, Top Rated
        item {
            EnterpriseCard {
                Text("Recently Added & Top Rated Content", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))
                if (activeMovies.isEmpty() && series.isEmpty() && anime.isEmpty()) {
                    EmptyStateCard(
                        title = "Catalog is Empty",
                        description = "Add movies, series, or anime to populate live dashboard rankings.",
                        actionLabel = "Add First Movie",
                        onAction = { onNavigate(AdminModule.MOVIES) }
                    )
                } else {
                    activeMovies.take(4).forEach { movie ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(movie.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${movie.releaseYear} • ${movie.viewsCount} views • ${movie.downloadsCount} downloads • ★ ${movie.imdbRating}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusBadge(movie.status)
                        }
                    }
                }
            }
        }

        // Recent Admin Activities
        if (prefs.showRecentActivity) {
            item {
                EnterpriseCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Recent Admin Activities", style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = { onNavigate(AdminModule.AUDIT_LOGS) }) {
                            Text("View All")
                        }
                    }
                    if (auditLogs.isEmpty()) {
                        Text(
                            text = "No immutable audit entries recorded yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val fmt = remember { SimpleDateFormat("MMM dd HH:mm", Locale.getDefault()) }
                        auditLogs.take(5).forEach { log ->
                            val timeStr = log.createdAt?.toDate()?.let { fmt.format(it) } ?: "Pending"
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(log.action, style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                                    Text(
                                        text = "${log.adminEmail} • ${log.targetCollection}/${log.targetId}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(timeStr, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }

        // System Health Summary
        if (prefs.showSystemHealth) {
            item {
                EnterpriseCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Firebase, Storage & API Status", style = MaterialTheme.typography.titleMedium)
                        StatusBadge(if (brokenStreams > 0) "degraded" else "healthy")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Firestore: Connected • Auth: Google Credential Manager Active • App Check: Enforced • Broken Streams: $brokenStreams • Open Reports: $openReports",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(onClick = { onNavigate(AdminModule.SYSTEM_HEALTH) }) {
                        Text("Open System Health & Emergency Control")
                    }
                }
            }
        }
    }

    if (showCustomizeDialog) {
        var kpis by remember { mutableStateOf(prefs.showRevenueKpis) }
        var charts by remember { mutableStateOf(prefs.showCharts) }
        var activity by remember { mutableStateOf(prefs.showRecentActivity) }
        var health by remember { mutableStateOf(prefs.showSystemHealth) }

        AlertDialog(
            onDismissRequest = { showCustomizeDialog = false },
            title = { Text("Customize Dashboard Widgets") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    WidgetToggleRow("KPI Summary Grid", kpis) { kpis = it }
                    WidgetToggleRow("Interactive Telemetry Charts", charts) { charts = it }
                    WidgetToggleRow("Recent Admin Activity Feed", activity) { activity = it }
                    WidgetToggleRow("System & Firebase Health", health) { health = it }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateWidgets(kpis, charts, activity, health)
                    showCustomizeDialog = false
                }) { Text("Save Layout") }
            },
            dismissButton = {
                TextButton(onClick = { showCustomizeDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun WidgetToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
