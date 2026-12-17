package com.example.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Api
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storage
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.data.repository.ApiPingResult
import com.example.domain.model.AnimeItem
import com.example.domain.model.EndUserRecord
import com.example.domain.model.EpisodeItem
import com.example.domain.model.ManagedRecord
import com.example.domain.model.Movie
import com.example.domain.model.SeriesItem
import com.example.domain.model.StreamSource
import com.example.ui.components.AdminSectionHeader
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.EnterpriseCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateView
import com.example.ui.components.MultiStepCriticalDialog
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseError
import com.example.ui.theme.VioletPrimary

@Composable
fun AppSettingsScreen(
    appConfigRecords: List<ManagedRecord>,
    onSaveExplicitConfig: (String, ManagedRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    val existing = remember(appConfigRecords) {
        appConfigRecords.firstOrNull { it.id == "general_settings" || it.kind == "general_settings" }
    }
    var appName by remember(existing) { mutableStateOf(existing?.str("appName", "MovieGhor") ?: "MovieGhor") }
    var logoUrl by remember(existing) { mutableStateOf(existing?.str("logoUrl") ?: "") }
    var splashUrl by remember(existing) { mutableStateOf(existing?.str("splashUrl") ?: "") }
    var primaryHex by remember(existing) { mutableStateOf(existing?.str("primaryHex", "#8B5CF6") ?: "#8B5CF6") }
    var accentHex by remember(existing) { mutableStateOf(existing?.str("accentHex", "#22D3EE") ?: "#22D3EE") }
    var themeMode by remember(existing) { mutableStateOf(existing?.str("themeMode", "dark") ?: "dark") }
    var defaultLang by remember(existing) { mutableStateOf(existing?.str("defaultLanguage", "English") ?: "English") }
    var supportedLangs by remember(existing) { mutableStateOf(existing?.str("supportedLanguages", "English, Bangla, Hindi") ?: "English, Bangla, Hindi") }
    var bottomNavTabs by remember(existing) { mutableStateOf(existing?.str("bottomNavTabs", "Home, Movies, Series, Anime, Community") ?: "Home, Movies, Series, Anime, Community") }
    var contactEmail by remember(existing) { mutableStateOf(existing?.str("contactEmail", "support@movieghor.app") ?: "support@movieghor.app") }
    var socialLinks by remember(existing) { mutableStateOf(existing?.str("socialLinks") ?: "") }
    var communityEnabled by remember(existing) { mutableStateOf(existing?.bool("communityEnabled", true) ?: true) }
    var downloadsEnabled by remember(existing) { mutableStateOf(existing?.bool("downloadsEnabled", true) ?: true) }
    var guestBrowseEnabled by remember(existing) { mutableStateOf(existing?.bool("guestBrowseEnabled", false) ?: false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AdminSectionHeader(
                title = "App Settings & Remote Config",
                subtitle = "Branding, theme defaults, localization, bottom navigation & feature flags",
                actionLabel = "Save Settings",
                actionIcon = Icons.Default.Save,
                onActionClick = {
                    onSaveExplicitConfig(
                        "general_settings",
                        ManagedRecord(
                            id = existing?.id ?: "",
                            kind = "general_settings",
                            title = "MovieGhor Client General Settings",
                            subtitle = "$appName • $themeMode • $defaultLang",
                            status = "active",
                            enabled = true,
                            payload = mapOf(
                                "appName" to appName,
                                "logoUrl" to logoUrl,
                                "splashUrl" to splashUrl,
                                "primaryHex" to primaryHex,
                                "accentHex" to accentHex,
                                "themeMode" to themeMode,
                                "defaultLanguage" to defaultLang,
                                "supportedLanguages" to supportedLangs,
                                "bottomNavTabs" to bottomNavTabs,
                                "contactEmail" to contactEmail,
                                "socialLinks" to socialLinks,
                                "communityEnabled" to communityEnabled,
                                "downloadsEnabled" to downloadsEnabled,
                                "guestBrowseEnabled" to guestBrowseEnabled
                            )
                        )
                    )
                }
            )
        }

        item {
            EnterpriseCard {
                Text("Brand & Theme Configuration", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = appName, onValueChange = { appName = it }, label = { Text("Client App Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = logoUrl, onValueChange = { logoUrl = it }, label = { Text("Logo URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = splashUrl, onValueChange = { splashUrl = it }, label = { Text("Splash Image URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = primaryHex, onValueChange = { primaryHex = it }, label = { Text("Primary Hex") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = accentHex, onValueChange = { accentHex = it }, label = { Text("Accent Hex") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("dark", "system", "light")) { mode ->
                            FilterChip(selected = themeMode == mode, onClick = { themeMode = mode }, label = { Text("Theme: $mode") })
                        }
                    }
                }
            }
        }

        item {
            EnterpriseCard {
                Text("Navigation, Localization & Feature Toggles", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = defaultLang, onValueChange = { defaultLang = it }, label = { Text("Default Language") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = supportedLangs, onValueChange = { supportedLangs = it }, label = { Text("Supported Languages") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = bottomNavTabs, onValueChange = { bottomNavTabs = it }, label = { Text("Bottom Navigation Tabs") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = contactEmail, onValueChange = { contactEmail = it }, label = { Text("Contact Support Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = socialLinks, onValueChange = { socialLinks = it }, label = { Text("Social Links (Telegram / Discord / YouTube)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    ConfigSwitchRow("Enable Community Feed", communityEnabled) { communityEnabled = it }
                    ConfigSwitchRow("Enable Offline Downloads", downloadsEnabled) { downloadsEnabled = it }
                    ConfigSwitchRow("Allow Guest Catalog Preview", guestBrowseEnabled) { guestBrowseEnabled = it }
                }
            }
        }
    }
}

@Composable
fun VersionControlScreen(
    appConfigRecords: List<ManagedRecord>,
    onSaveExplicitConfig: (String, ManagedRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    val existing = remember(appConfigRecords) {
        appConfigRecords.firstOrNull { it.id == "version_control" || it.kind == "version_control" }
    }
    var currentVersion by remember(existing) { mutableStateOf(existing?.str("currentVersion", "1.0.0") ?: "1.0.0") }
    var minVersion by remember(existing) { mutableStateOf(existing?.str("minSupportedVersion", "1.0.0") ?: "1.0.0") }
    var latestVersion by remember(existing) { mutableStateOf(existing?.str("latestVersion", "1.0.0") ?: "1.0.0") }
    var forceUpdate by remember(existing) { mutableStateOf(existing?.bool("forceUpdate", false) ?: false) }
    var optionalUpdate by remember(existing) { mutableStateOf(existing?.bool("optionalUpdate", true) ?: true) }
    var updateMessage by remember(existing) { mutableStateOf(existing?.str("updateMessage", "A new MovieGhor update is available.") ?: "A new MovieGhor update is available.") }
    var updateUrl by remember(existing) { mutableStateOf(existing?.str("updateUrl", "https://play.google.com/store") ?: "https://play.google.com/store") }
    var maintenanceMode by remember(existing) { mutableStateOf(existing?.bool("maintenanceMode", false) ?: false) }
    var maintenanceMessage by remember(existing) { mutableStateOf(existing?.str("maintenanceMessage", "Scheduled upgrades in progress.") ?: "Scheduled upgrades in progress.") }
    var plannedWindow by remember(existing) { mutableStateOf(existing?.str("plannedWindow", "None scheduled") ?: "None scheduled") }
    var releaseNotes by remember(existing) { mutableStateOf(existing?.str("releaseNotes") ?: "") }
    var deviceCompat by remember(existing) { mutableStateOf(existing?.str("deviceCompatibility", "Android 7.0+ (API 24+)") ?: "Android 7.0+ (API 24+)") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AdminSectionHeader(
                title = "Version Control & Maintenance",
                subtitle = "Force/optional updates, maintenance mode & release distribution",
                actionLabel = "Publish Version Config",
                actionIcon = Icons.Default.Save,
                onActionClick = {
                    onSaveExplicitConfig(
                        "version_control",
                        ManagedRecord(
                            id = existing?.id ?: "",
                            kind = "version_control",
                            title = "MovieGhor Release v$latestVersion",
                            subtitle = if (maintenanceMode) "MAINTENANCE ACTIVE" else "Min $minVersion • Force=$forceUpdate",
                            status = if (maintenanceMode) "degraded" else "active",
                            enabled = true,
                            payload = mapOf(
                                "currentVersion" to currentVersion,
                                "minSupportedVersion" to minVersion,
                                "latestVersion" to latestVersion,
                                "forceUpdate" to forceUpdate,
                                "optionalUpdate" to optionalUpdate,
                                "updateMessage" to updateMessage,
                                "updateUrl" to updateUrl,
                                "maintenanceMode" to maintenanceMode,
                                "maintenanceMessage" to maintenanceMessage,
                                "plannedWindow" to plannedWindow,
                                "releaseNotes" to releaseNotes,
                                "deviceCompatibility" to deviceCompat
                            )
                        )
                    )
                }
            )
        }

        item {
            EnterpriseCard(borderColor = if (maintenanceMode) AmberWarning else VioletPrimary.copy(alpha = 0.4f)) {
                Text("Release Gates", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = currentVersion, onValueChange = { currentVersion = it }, label = { Text("Current") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = minVersion, onValueChange = { minVersion = it }, label = { Text("Min Supported") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = latestVersion, onValueChange = { latestVersion = it }, label = { Text("Latest") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    ConfigSwitchRow("Force App Update (blocks older builds)", forceUpdate) { forceUpdate = it }
                    ConfigSwitchRow("Show Optional Update Prompt", optionalUpdate) { optionalUpdate = it }
                    OutlinedTextField(value = updateMessage, onValueChange = { updateMessage = it }, label = { Text("Update Dialog Message") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = updateUrl, onValueChange = { updateUrl = it }, label = { Text("Play Store / Download URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    ConfigSwitchRow("Enable Global Maintenance Mode", maintenanceMode) { maintenanceMode = it }
                    OutlinedTextField(value = maintenanceMessage, onValueChange = { maintenanceMessage = it }, label = { Text("Maintenance Banner Message") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = plannedWindow, onValueChange = { plannedWindow = it }, label = { Text("Planned Maintenance Schedule") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = releaseNotes, onValueChange = { releaseNotes = it }, label = { Text("Release Notes") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = deviceCompat, onValueChange = { deviceCompat = it }, label = { Text("Device Compatibility") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
fun DownloadsScreen(
    movies: List<Movie>,
    users: List<EndUserRecord>,
    appConfigRecords: List<ManagedRecord>,
    onSaveExplicitConfig: (String, ManagedRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    val existing = remember(appConfigRecords) {
        appConfigRecords.firstOrNull { it.id == "downloads_config" || it.kind == "downloads_config" }
    }
    var enabled by remember(existing) { mutableStateOf(existing?.enabled ?: true) }
    var qualities by remember(existing) { mutableStateOf(existing?.str("allowedQualities", "360p, 720p, 1080p") ?: "360p, 720p, 1080p") }
    var maxConcurrent by remember(existing) { mutableStateOf(existing?.numInt("maxConcurrent", 2)?.toString() ?: "2") }
    var expiryDays by remember(existing) { mutableStateOf(existing?.numInt("expiryDays", 30)?.toString() ?: "30") }
    var cdnServer by remember(existing) { mutableStateOf(existing?.str("serverUrl", "https://cdn.movieghor.app") ?: "https://cdn.movieghor.app") }

    val totalCatalogDownloads = movies.sumOf { it.downloadsCount }
    val totalUserDownloads = users.sumOf { it.downloadCount }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AdminSectionHeader(
                title = "Offline Downloads Control",
                subtitle = "Download limits, quality profiles, server routing & top titles",
                actionLabel = "Save Policy",
                actionIcon = Icons.Default.Save,
                onActionClick = {
                    onSaveExplicitConfig(
                        "downloads_config",
                        ManagedRecord(
                            id = existing?.id ?: "",
                            kind = "downloads_config",
                            title = "Offline Downloads Policy",
                            subtitle = "Qualities: $qualities • Max $maxConcurrent concurrent",
                            status = if (enabled) "active" else "disabled",
                            enabled = enabled,
                            payload = mapOf(
                                "allowedQualities" to qualities,
                                "maxConcurrent" to (maxConcurrent.toIntOrNull() ?: 2),
                                "expiryDays" to (expiryDays.toIntOrNull() ?: 30),
                                "serverUrl" to cdnServer
                            )
                        )
                    )
                }
            )
        }

        item {
            EnterpriseCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Total Downloads: ${totalCatalogDownloads + totalUserDownloads}", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Catalog tally: $totalCatalogDownloads • User logs: $totalUserDownloads",
                            style = MaterialTheme.typography.bodySmall,
                            color = ElectricCyan
                        )
                    }
                    Icon(Icons.Default.Download, contentDescription = null, tint = EmeraldSuccess)
                }
            }
        }

        item {
            EnterpriseCard {
                Text("Download Rules", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ConfigSwitchRow("Enable Offline Downloads Globally", enabled) { enabled = it }
                    OutlinedTextField(value = qualities, onValueChange = { qualities = it }, label = { Text("Allowed Download Qualities") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = maxConcurrent, onValueChange = { maxConcurrent = it.filter { c -> c.isDigit() } }, label = { Text("Max Concurrent") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = expiryDays, onValueChange = { expiryDays = it.filter { c -> c.isDigit() } }, label = { Text("Expiry (days)") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = cdnServer, onValueChange = { cdnServer = it }, label = { Text("Download Origin URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        item {
            Text("Most Downloaded Movies", style = MaterialTheme.typography.titleMedium)
        }

        items(movies.sortedByDescending { it.downloadsCount }.take(8), key = { it.id }) { m ->
            EnterpriseCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(m.title, style = MaterialTheme.typography.titleSmall)
                    Text("${m.downloadsCount} downloads", style = MaterialTheme.typography.labelLarge, color = EmeraldSuccess)
                }
            }
        }
    }
}

@Composable
fun DatabaseManagerScreen(
    dbCountsState: UiState<Map<String, Int>>,
    exportedJson: Pair<String, String>?,
    movies: List<Movie>,
    series: List<SeriesItem>,
    episodes: List<EpisodeItem>,
    streams: List<StreamSource>,
    appConfigRecords: List<ManagedRecord>,
    isSuperAdmin: Boolean,
    onRefreshCounts: () -> Unit,
    onExportCollection: (String) -> Unit,
    onClearExport: () -> Unit,
    onSaveBackupRecord: (ManagedRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showCriticalCleanup by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { onRefreshCounts() }

    val orphanStreams = remember(streams, movies, series) {
        val ids = movies.map { it.id }.toSet() + series.map { it.id }.toSet()
        streams.filter { it.contentId !in ids }
    }
    val orphanEpisodes = remember(episodes, series) {
        val sIds = series.map { it.id }.toSet()
        episodes.filter { it.parentId !in sIds }
    }
    val backups = appConfigRecords.filter { it.kind == "db_backup" }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AdminSectionHeader(
                title = "Database Manager & Integrity",
                subtitle = "Live Firestore collection counts, orphan validation, JSON export & backup registry",
                actionLabel = "Scan DB",
                actionIcon = Icons.Default.Refresh,
                onActionClick = onRefreshCounts
            )
        }

        // Integrity Scanner
        item {
            EnterpriseCard(borderColor = if (orphanStreams.isNotEmpty() || orphanEpisodes.isNotEmpty()) AmberWarning else EmeraldSuccess) {
                Text("Data Validation & Orphan Detection", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Orphan stream sources: ${orphanStreams.size} • Orphan episodes: ${orphanEpisodes.size}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ElectricCyan
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        onSaveBackupRecord(
                            ManagedRecord(
                                kind = "db_backup",
                                title = "Snapshot Checkpoint",
                                subtitle = "Verified ${movies.size} movies, ${series.size} series, ${streams.size} streams",
                                status = "completed",
                                payload = mapOf("type" to "manual_checkpoint")
                            )
                        )
                    }) {
                        Icon(Icons.Default.Backup, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Log Backup")
                    }
                    if (isSuperAdmin) {
                        OutlinedButton(onClick = { showCriticalCleanup = true }) {
                            Text("Cleanup Job")
                        }
                    }
                }
            }
        }

        // Live Collection Counts
        when (dbCountsState) {
            is UiState.Loading -> item { LoadingStateView("Counting Firestore collections…") }
            is UiState.Error -> item { ErrorStateCard(dbCountsState.message, onRetry = onRefreshCounts) }
            is UiState.Success -> {
                items(dbCountsState.data.entries.toList(), key = { it.key }) { (col, count) ->
                    EnterpriseCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("/$col", style = MaterialTheme.typography.titleSmall, color = ElectricCyan)
                                Text("$count documents", style = MaterialTheme.typography.bodySmall)
                            }
                            OutlinedButton(onClick = { onExportCollection(col) }) {
                                Icon(Icons.Default.FileDownload, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Export JSON")
                            }
                        }
                    }
                }
            }
        }

        if (backups.isNotEmpty()) {
            item { Text("Backup & Retention Checkpoints (${backups.size})", style = MaterialTheme.typography.titleMedium) }
            items(backups.take(8), key = { it.id }) { bk ->
                EnterpriseCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(bk.title, style = MaterialTheme.typography.titleSmall)
                            Text(bk.subtitle, style = MaterialTheme.typography.bodySmall)
                        }
                        StatusBadge(bk.status)
                    }
                }
            }
        }
    }

    exportedJson?.let { (colName, jsonStr) ->
        AlertDialog(
            onDismissRequest = onClearExport,
            title = { Text("Exported /$colName JSON") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(jsonStr, style = MaterialTheme.typography.labelSmall)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/json"
                        putExtra(Intent.EXTRA_SUBJECT, "MovieGhor $colName export")
                        putExtra(Intent.EXTRA_TEXT, jsonStr)
                    }
                    context.startActivity(Intent.createChooser(intent, "Share JSON Export"))
                }) {
                    Icon(Icons.Default.Share, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Share")
                }
            },
            dismissButton = { TextButton(onClick = onClearExport) { Text("Close") } }
        )
    }

    if (showCriticalCleanup) {
        MultiStepCriticalDialog(
            title = "Schedule Database Maintenance Job",
            warningMessage = "This logs an authorized Super Admin cleanup & retention directive for ${orphanStreams.size} orphan stream records.",
            confirmLabel = "Authorize Job",
            onConfirm = {
                onSaveBackupRecord(
                    ManagedRecord(
                        kind = "db_backup",
                        title = "Authorized Cleanup Job",
                        subtitle = "Flagged ${orphanStreams.size} orphan streams & ${orphanEpisodes.size} orphan episodes",
                        status = "scheduled"
                    )
                )
                showCriticalCleanup = false
            },
            onDismiss = { showCriticalCleanup = false }
        )
    }
}

@Composable
fun ApiManagementScreen(
    appConfigRecords: List<ManagedRecord>,
    pingResult: ApiPingResult?,
    onSaveConfig: (ManagedRecord) -> Unit,
    onDeleteConfig: (String, String) -> Unit,
    onTestEndpoint: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val integrations = appConfigRecords.filter { it.kind == "api_integration" }
    var editing by remember { mutableStateOf<ManagedRecord?>(null) }
    var testUrl by remember { mutableStateOf("https://api.themoviedb.org/3/configuration") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AdminSectionHeader(
                title = "API & Webhook Management",
                subtitle = "TMDB/IMDb metadata endpoints, live connection ping & rate limits",
                actionLabel = "Add Endpoint",
                actionIcon = Icons.Default.Add,
                onActionClick = {
                    editing = ManagedRecord(
                        kind = "api_integration",
                        title = "",
                        subtitle = "Metadata API",
                        status = "active",
                        enabled = true,
                        payload = mapOf("baseUrl" to "https://api.themoviedb.org/3", "rateLimitRpm" to 40, "webhookUrl" to "")
                    )
                }
            )
        }

        item {
            EnterpriseCard(borderColor = ElectricCyan.copy(alpha = 0.4f)) {
                Text("Live HTTP Endpoint Connectivity Tester", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "API secrets remain in server/Secrets configuration and are never stored in Firestore.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = testUrl,
                    onValueChange = { testUrl = it },
                    label = { Text("Endpoint URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { onTestEndpoint(testUrl.trim()) },
                    enabled = testUrl.startsWith("http"),
                    modifier = Modifier.testTag("test_api_endpoint_button")
                ) {
                    Icon(Icons.Default.NetworkCheck, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Ping Live Endpoint")
                }
                pingResult?.let { res ->
                    Spacer(Modifier.height(8.dp))
                    StatusBadge(if (res.ok) "online" else "error")
                    Spacer(Modifier.height(4.dp))
                    Text(res.detail, style = MaterialTheme.typography.bodySmall, color = if (res.ok) EmeraldSuccess else RoseError)
                }
            }
        }

        if (integrations.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No External API Integrations Registered",
                    description = "Register TMDB, IMDb proxy, or webhook endpoints for MovieGhor metadata sync.",
                    icon = Icons.Default.Api
                )
            }
        } else {
            items(integrations, key = { it.id }) { api ->
                EnterpriseCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(api.title, style = MaterialTheme.typography.titleSmall)
                            Text(api.str("baseUrl"), style = MaterialTheme.typography.bodySmall, color = ElectricCyan)
                            Text("Rate limit: ${api.numInt("rateLimitRpm", 40)} req/min", style = MaterialTheme.typography.labelSmall)
                        }
                        Switch(checked = api.enabled, onCheckedChange = { onSaveConfig(api.copy(enabled = it)) })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onTestEndpoint(api.str("baseUrl")) }) { Text("Ping") }
                        OutlinedButton(onClick = { editing = api }) { Text("Edit") }
                        IconButton(onClick = { onDeleteConfig(api.id, api.title) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = RoseError)
                        }
                    }
                }
            }
        }
    }

    editing?.let { current ->
        var title by remember(current) { mutableStateOf(current.title) }
        var baseUrl by remember(current) { mutableStateOf(current.str("baseUrl")) }
        var rateLimit by remember(current) { mutableStateOf(current.numInt("rateLimitRpm", 40).toString()) }
        var webhook by remember(current) { mutableStateOf(current.str("webhookUrl")) }

        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("API Integration") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Service Name (TMDB / Webhook) *") }, singleLine = true)
                    OutlinedTextField(value = baseUrl, onValueChange = { baseUrl = it }, label = { Text("Base URL *") }, singleLine = true)
                    OutlinedTextField(value = rateLimit, onValueChange = { rateLimit = it.filter { c -> c.isDigit() } }, label = { Text("Rate Limit (RPM)") }, singleLine = true)
                    OutlinedTextField(value = webhook, onValueChange = { webhook = it }, label = { Text("Webhook Callback URL") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(enabled = title.isNotBlank() && baseUrl.isNotBlank(), onClick = {
                    onSaveConfig(
                        current.copy(
                            title = title.trim(),
                            subtitle = baseUrl.trim(),
                            payload = mapOf(
                                "baseUrl" to baseUrl.trim(),
                                "rateLimitRpm" to (rateLimit.toIntOrNull() ?: 40),
                                "webhookUrl" to webhook.trim()
                            )
                        )
                    )
                    editing = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun StorageManagerScreen(
    movies: List<Movie>,
    series: List<SeriesItem>,
    anime: List<AnimeItem>,
    episodes: List<EpisodeItem>,
    appConfigRecords: List<ManagedRecord>,
    onSaveConfig: (ManagedRecord) -> Unit,
    onDeleteConfig: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val assets = appConfigRecords.filter { it.kind == "storage_asset" }
    val posterCount = movies.count { it.posterUrl.isNotBlank() } + series.count { it.posterUrl.isNotBlank() } + anime.count { it.posterUrl.isNotBlank() }
    val backdropCount = movies.count { it.backdropUrl.isNotBlank() } + series.count { it.backdropUrl.isNotBlank() }
    val thumbCount = movies.count { it.thumbnailUrl.isNotBlank() } + episodes.count { it.thumbnailUrl.isNotBlank() }
    val allUrls = movies.mapNotNull { it.posterUrl.takeIf { u -> u.isNotBlank() } } +
        series.mapNotNull { it.posterUrl.takeIf { u -> u.isNotBlank() } }
    val duplicateUrls = allUrls.groupingBy { it }.eachCount().count { it.value > 1 }
    var showRegisterDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AdminSectionHeader(
                title = "Storage & Media Asset Manager",
                subtitle = "Posters, backdrops, thumbnails, duplicate URL audit & storage registry",
                actionLabel = "Register Asset",
                actionIcon = Icons.Default.Add,
                onActionClick = { showRegisterDialog = true }
            )
        }

        item {
            EnterpriseCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Storage, contentDescription = null, tint = VioletPrimary)
                    Spacer(Modifier.width(8.dp))
                    Text("Live Catalog Media Inventory", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Posters: $posterCount • Backdrops: $backdropCount • Thumbnails: $thumbCount • Duplicate poster URLs: $duplicateUrls",
                    style = MaterialTheme.typography.bodySmall,
                    color = ElectricCyan
                )
            }
        }

        if (assets.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Managed Storage Bucket Records",
                    description = "Track uploaded Firebase Storage / CDN media objects and cleanup policies here.",
                    icon = Icons.Default.Storage
                )
            }
        } else {
            items(assets, key = { it.id }) { asset ->
                EnterpriseCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(asset.title, style = MaterialTheme.typography.titleSmall)
                            Text("${asset.str("bucketPath")} • ${asset.str("sizeMb", "0")} MB", style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { onDeleteConfig(asset.id, asset.title) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = RoseError)
                        }
                    }
                }
            }
        }
    }

    if (showRegisterDialog) {
        var title by remember { mutableStateOf("") }
        var bucketPath by remember { mutableStateOf("posters/") }
        var sizeMb by remember { mutableStateOf("2") }

        AlertDialog(
            onDismissRequest = { showRegisterDialog = false },
            title = { Text("Register Storage Asset") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Asset Label *") }, singleLine = true)
                    OutlinedTextField(value = bucketPath, onValueChange = { bucketPath = it }, label = { Text("Storage Bucket Path *") }, singleLine = true)
                    OutlinedTextField(value = sizeMb, onValueChange = { sizeMb = it.filter { c -> c.isDigit() } }, label = { Text("Size (MB)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(enabled = title.isNotBlank(), onClick = {
                    onSaveConfig(
                        ManagedRecord(
                            kind = "storage_asset",
                            title = title.trim(),
                            subtitle = bucketPath.trim(),
                            status = "active",
                            payload = mapOf("bucketPath" to bucketPath.trim(), "sizeMb" to (sizeMb.toIntOrNull() ?: 1))
                        )
                    )
                    showRegisterDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showRegisterDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AutomationCenterScreen(
    appConfigRecords: List<ManagedRecord>,
    onSaveConfig: (ManagedRecord) -> Unit,
    onDeleteConfig: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val rules = appConfigRecords.filter { it.kind == "automation_rule" }
    var editing by remember { mutableStateOf<ManagedRecord?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AdminSectionHeader(
                title = "Automation Center",
                subtitle = "Scheduled publishing, broken link alerts, backups & cache cleanup rules",
                actionLabel = "Add Rule",
                actionIcon = Icons.Default.Add,
                onActionClick = {
                    editing = ManagedRecord(
                        kind = "automation_rule",
                        title = "",
                        subtitle = "Runs every 6h via Cloud Scheduler",
                        status = "active",
                        enabled = true,
                        payload = mapOf("trigger" to "broken_stream_alert", "cron" to "0 */6 * * *")
                    )
                }
            )
        }

        if (rules.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Automation Rules",
                    description = "Define Cloud Function / Cloud Scheduler triggers for auto-publishing, alerts, and backups.",
                    icon = Icons.Default.Schedule
                )
            }
        } else {
            items(rules, key = { it.id }) { rule ->
                EnterpriseCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rule.title, style = MaterialTheme.typography.titleSmall)
                            Text("Trigger: ${rule.str("trigger")} • Cron: ${rule.str("cron")}", style = MaterialTheme.typography.bodySmall, color = ElectricCyan)
                        }
                        Switch(checked = rule.enabled, onCheckedChange = { onSaveConfig(rule.copy(enabled = it)) })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onSaveConfig(rule.copy(status = "active")) }) { Text("Queue Retry") }
                        IconButton(onClick = { editing = rule }) { Icon(Icons.Default.DeleteOutline, contentDescription = null) }
                        IconButton(onClick = { onDeleteConfig(rule.id, rule.title) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = RoseError)
                        }
                    }
                }
            }
        }
    }

    editing?.let { current ->
        var title by remember(current) { mutableStateOf(current.title) }
        var trigger by remember(current) { mutableStateOf(current.str("trigger", "scheduled_publish")) }
        var cron by remember(current) { mutableStateOf(current.str("cron", "0 2 * * *")) }

        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("Automation Rule") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("scheduled_publish", "broken_stream_alert", "auto_backup", "cache_cleanup", "daily_report")) { t ->
                            FilterChip(selected = trigger == t, onClick = { trigger = t }, label = { Text(t.replace('_', ' ')) })
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Rule Name *") }, singleLine = true)
                    OutlinedTextField(value = cron, onValueChange = { cron = it }, label = { Text("Cron Schedule") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(enabled = title.isNotBlank(), onClick = {
                    onSaveConfig(
                        current.copy(
                            title = title.trim(),
                            subtitle = "$trigger ($cron)",
                            payload = mapOf("trigger" to trigger, "cron" to cron)
                        )
                    )
                    editing = null
                }) { Text("Save Rule") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun CachePerformanceScreen(
    appConfigRecords: List<ManagedRecord>,
    analyticsEvents: List<ManagedRecord>,
    onSaveExplicitConfig: (String, ManagedRecord) -> Unit,
    onClearImageCache: (Context) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val existing = remember(appConfigRecords) {
        appConfigRecords.firstOrNull { it.id == "cache_perf_config" || it.kind == "cache_perf_config" }
    }
    var imageCacheMb by remember(existing) { mutableStateOf(existing?.numInt("imageCacheMb", 150)?.toString() ?: "150") }
    var apiCacheTtlSec by remember(existing) { mutableStateOf(existing?.numInt("apiCacheTtlSec", 300)?.toString() ?: "300") }
    var homepageCacheTtlSec by remember(existing) { mutableStateOf(existing?.numInt("homepageCacheTtlSec", 120)?.toString() ?: "120") }
    var alertThresholdMs by remember(existing) { mutableStateOf(existing?.numInt("alertThresholdMs", 1200)?.toString() ?: "1200") }

    val failureEvents = analyticsEvents.count { it.kind == "playback_failure" || it.status == "error" }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AdminSectionHeader(
                title = "Cache & Performance Tuning",
                subtitle = "Local Coil image cache control, client cache TTLs & latency thresholds",
                actionLabel = "Save Config",
                actionIcon = Icons.Default.Save,
                onActionClick = {
                    onSaveExplicitConfig(
                        "cache_perf_config",
                        ManagedRecord(
                            id = existing?.id ?: "",
                            kind = "cache_perf_config",
                            title = "Client Cache & Performance Config",
                            subtitle = "Image ${imageCacheMb}MB • API ${apiCacheTtlSec}s • Home ${homepageCacheTtlSec}s",
                            status = "active",
                            enabled = true,
                            payload = mapOf(
                                "imageCacheMb" to (imageCacheMb.toIntOrNull() ?: 150),
                                "apiCacheTtlSec" to (apiCacheTtlSec.toIntOrNull() ?: 300),
                                "homepageCacheTtlSec" to (homepageCacheTtlSec.toIntOrNull() ?: 120),
                                "alertThresholdMs" to (alertThresholdMs.toIntOrNull() ?: 1200)
                            )
                        )
                    )
                }
            )
        }

        item {
            EnterpriseCard {
                Text("Device Cache & Telemetry Summary", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Recorded failure/network events: $failureEvents • Image loader: Coil Disk+Memory",
                    style = MaterialTheme.typography.bodySmall,
                    color = ElectricCyan
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { onClearImageCache(context) },
                    modifier = Modifier.testTag("clear_image_cache_button")
                ) {
                    Icon(Icons.Default.CleaningServices, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Clear App Image Cache Now")
                }
            }
        }

        item {
            EnterpriseCard {
                Text("Remote TTL & Alert Thresholds", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = imageCacheMb, onValueChange = { imageCacheMb = it.filter { c -> c.isDigit() } }, label = { Text("Image Disk Cache Cap (MB)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = apiCacheTtlSec, onValueChange = { apiCacheTtlSec = it.filter { c -> c.isDigit() } }, label = { Text("API Response Cache TTL (sec)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = homepageCacheTtlSec, onValueChange = { homepageCacheTtlSec = it.filter { c -> c.isDigit() } }, label = { Text("Homepage Layout Cache TTL (sec)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = alertThresholdMs, onValueChange = { alertThresholdMs = it.filter { c -> c.isDigit() } }, label = { Text("Slow Response Alert Threshold (ms)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun ConfigSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
