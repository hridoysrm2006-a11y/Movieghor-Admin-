package com.example.ui.screens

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.ManagedRecord
import com.example.ui.components.AdminSectionHeader
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.EnterpriseCard
import com.example.ui.components.SearchAndFilterBar
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseError
import com.example.ui.theme.VioletPrimary

@Composable
fun HomepageConfigScreen(
    sections: List<ManagedRecord>,
    onSaveSection: (ManagedRecord) -> Unit,
    onDeleteSection: (String, String) -> Unit,
    onSwapOrder: (ManagedRecord, ManagedRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    var editing by remember { mutableStateOf<ManagedRecord?>(null) }
    var deleteTarget by remember { mutableStateOf<ManagedRecord?>(null) }

    val sorted = remember(sections) { sections.sortedBy { it.orderIndex } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AdminSectionHeader(
                title = "Homepage Configuration",
                subtitle = "Hero sliders, featured rows, ordering, layouts & live app preview",
                actionLabel = "Add Section",
                actionIcon = Icons.Default.Add,
                onActionClick = {
                    editing = ManagedRecord(
                        kind = "featured_row",
                        title = "",
                        subtitle = "",
                        status = "active",
                        orderIndex = (sorted.maxOfOrNull { it.orderIndex } ?: 0) + 1,
                        enabled = true,
                        payload = mapOf("layout" to "portrait_cards", "region" to "GLOBAL", "schedule" to "Always")
                    )
                }
            )
        }

        // Visual Preview Card
        item {
            val activeSections = sorted.filter { it.enabled }
            EnterpriseCard(borderColor = VioletPrimary.copy(alpha = 0.45f)) {
                Text("MovieGhor Mobile Homepage Preview", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                if (activeSections.isEmpty()) {
                    Text(
                        text = "No active homepage sections configured yet. Add Hero Slider, Trending, or Featured rows below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    activeSections.forEachIndexed { idx, sec ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${idx + 1}. ${sec.title} (${sec.str("layout", "portrait_cards")})",
                                style = MaterialTheme.typography.labelLarge,
                                color = ElectricCyan
                            )
                            Text(sec.str("region", "GLOBAL"), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        if (sorted.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Homepage Sections",
                    description = "Configure hero banners, trending rails, continue watching, or genre shelves for MovieGhor.",
                    icon = Icons.Default.ViewCarousel,
                    actionLabel = "Create Hero Banner",
                    onAction = {
                        editing = ManagedRecord(
                            kind = "hero_slider",
                            title = "Main Hero Slider",
                            subtitle = "Spotlight 5 flagship releases",
                            status = "active",
                            orderIndex = 1,
                            enabled = true,
                            payload = mapOf("layout" to "hero_banner", "region" to "GLOBAL", "schedule" to "Always")
                        )
                    }
                )
            }
        } else {
            itemsIndexed(sorted, key = { _, it -> it.id }) { index, sec ->
                EnterpriseCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("#${sec.orderIndex} ${sec.title}", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${sec.kind.replace('_', ' ')} • ${sec.str("layout", "portrait")} • ${sec.str("region", "GLOBAL")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (sec.subtitle.isNotBlank()) {
                                Text(sec.subtitle, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Switch(
                            checked = sec.enabled,
                            onCheckedChange = { enabled ->
                                onSaveSection(sec.copy(enabled = enabled, status = if (enabled) "active" else "hidden"))
                            }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusBadge(if (sec.enabled) "active" else "hidden")
                        Spacer(Modifier.weight(1f))
                        if (index > 0) {
                            IconButton(onClick = { onSwapOrder(sec, sorted[index - 1]) }) {
                                Icon(Icons.Default.ArrowUpward, contentDescription = "Move Up")
                            }
                        }
                        if (index < sorted.lastIndex) {
                            IconButton(onClick = { onSwapOrder(sec, sorted[index + 1]) }) {
                                Icon(Icons.Default.ArrowDownward, contentDescription = "Move Down")
                            }
                        }
                        IconButton(onClick = { editing = sec }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit section")
                        }
                        IconButton(onClick = { deleteTarget = sec }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete section", tint = RoseError)
                        }
                    }
                }
            }
        }
    }

    editing?.let { current ->
        var title by remember(current) { mutableStateOf(current.title) }
        var subtitle by remember(current) { mutableStateOf(current.subtitle) }
        var kind by remember(current) { mutableStateOf(current.kind) }
        var layout by remember(current) { mutableStateOf(current.str("layout", "portrait_cards")) }
        var region by remember(current) { mutableStateOf(current.str("region", "GLOBAL")) }
        var schedule by remember(current) { mutableStateOf(current.str("schedule", "Always")) }

        val kinds = listOf(
            "hero_slider", "home_banner", "featured_row", "trending_row",
            "popular_row", "latest_row", "top_rated_row", "continue_watching", "recommended_row", "genre_section"
        )
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(if (current.id.isBlank()) "Add Homepage Section" else "Edit Homepage Section") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(kinds) { k ->
                            FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(k.replace('_', ' ')) })
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Section Title *") }, singleLine = true)
                    OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text("Description / Subtitle") }, singleLine = true)
                    OutlinedTextField(value = layout, onValueChange = { layout = it }, label = { Text("Poster Layout (hero_banner / portrait_cards / landscape)") }, singleLine = true)
                    OutlinedTextField(value = region, onValueChange = { region = it }, label = { Text("Region Scope (GLOBAL / BD / US)") }, singleLine = true)
                    OutlinedTextField(value = schedule, onValueChange = { schedule = it }, label = { Text("Schedule Window") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    enabled = title.isNotBlank(),
                    onClick = {
                        onSaveSection(
                            current.copy(
                                kind = kind,
                                title = title.trim(),
                                subtitle = subtitle.trim(),
                                payload = mapOf("layout" to layout, "region" to region, "schedule" to schedule)
                            )
                        )
                        editing = null
                    }
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } }
        )
    }

    deleteTarget?.let { target ->
        ConfirmActionDialog(
            title = "Delete Homepage Section?",
            message = "Remove '${target.title}' from /homepage_config?",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = {
                onDeleteSection(target.id, target.title)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
fun CategoriesAndSearchScreen(
    records: List<ManagedRecord>,
    onSaveRecord: (ManagedRecord) -> Unit,
    onDeleteRecord: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var tabIndex by remember { mutableIntStateOf(0) }
    var search by remember { mutableStateOf("") }
    var kindFilter by remember { mutableStateOf("all") }
    var editing by remember { mutableStateOf<ManagedRecord?>(null) }

    val catalogKinds = listOf("genre", "language", "country", "decade", "collection", "tag")
    val searchKinds = listOf("trending_search", "search_synonym", "featured_keyword", "hidden_term", "zero_result_track")

    val currentGroupRecords = records.filter { rec ->
        if (tabIndex == 0) rec.kind in catalogKinds || rec.kind !in searchKinds
        else rec.kind in searchKinds
    }.filter { rec ->
        (kindFilter == "all" || rec.kind == kindFilter) &&
            (search.isBlank() || rec.title.contains(search, true) || rec.subtitle.contains(search, true))
    }

    Column(modifier = modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = tabIndex) {
            Tab(selected = tabIndex == 0, onClick = { tabIndex = 0; kindFilter = "all" }, text = { Text("Categories & Tags") })
            Tab(selected = tabIndex == 1, onClick = { tabIndex = 1; kindFilter = "all" }, text = { Text("Search Management") })
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                AdminSectionHeader(
                    title = if (tabIndex == 0) "Categories, Genres & Collections" else "Search Ranking & Synonyms",
                    subtitle = if (tabIndex == 0) "Manage genres, languages, countries, decades & curated collections" else "Control trending queries, autocomplete, synonyms & hidden terms",
                    actionLabel = if (tabIndex == 0) "Add Category" else "Add Rule",
                    actionIcon = Icons.Default.Add,
                    onActionClick = {
                        editing = ManagedRecord(
                            kind = if (tabIndex == 0) "genre" else "trending_search",
                            title = "",
                            subtitle = "",
                            status = "active",
                            orderIndex = currentGroupRecords.size + 1,
                            enabled = true,
                            payload = mapOf("weight" to 10, "synonyms" to "")
                        )
                    }
                )
            }

            if (tabIndex == 1) {
                item {
                    EnterpriseCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Search Index Control", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${records.count { it.kind in searchKinds }} active search directives",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(onClick = {
                                onSaveRecord(
                                    ManagedRecord(
                                        kind = "trending_search",
                                        title = "Search Index Synced",
                                        subtitle = "Manual admin index refresh checkpoint",
                                        status = "active",
                                        enabled = true,
                                        payload = mapOf("weight" to 100)
                                    )
                                )
                            }) {
                                Text("Refresh Index")
                            }
                        }
                    }
                }
            }

            item {
                SearchAndFilterBar(
                    query = search,
                    onQueryChange = { search = it },
                    placeholder = "Search items…",
                    filterOptions = listOf("all") + if (tabIndex == 0) catalogKinds else searchKinds,
                    selectedFilter = kindFilter,
                    onFilterSelected = { kindFilter = it }
                )
            }

            if (currentGroupRecords.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "No Items Found",
                        description = "Add entries to /categories to organize discovery and search.",
                        icon = Icons.Default.Category
                    )
                }
            } else {
                items(currentGroupRecords, key = { it.id }) { item ->
                    EnterpriseCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${item.kind.replace('_', ' ')} • Weight ${item.numInt("weight", 1)} • ${item.subtitle}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row {
                                IconButton(onClick = { editing = item }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit")
                                }
                                IconButton(onClick = { onDeleteRecord(item.id, item.title) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = RoseError)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editing?.let { current ->
        var title by remember(current) { mutableStateOf(current.title) }
        var subtitle by remember(current) { mutableStateOf(current.subtitle) }
        var kind by remember(current) { mutableStateOf(current.kind) }
        var weight by remember(current) { mutableStateOf(current.numInt("weight", 10).toString()) }
        var synonyms by remember(current) { mutableStateOf(current.str("synonyms")) }
        val kinds = if (tabIndex == 0) catalogKinds else searchKinds

        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(if (current.id.isBlank()) "Create Entry" else "Edit Entry") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(kinds) { k ->
                            FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(k.replace('_', ' ')) })
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Name / Term *") }, singleLine = true)
                    OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text("Details / Scope") }, singleLine = true)
                    OutlinedTextField(value = weight, onValueChange = { weight = it.filter { c -> c.isDigit() } }, label = { Text("Ranking Weight") }, singleLine = true)
                    OutlinedTextField(value = synonyms, onValueChange = { synonyms = it }, label = { Text("Synonyms / Keywords (comma separated)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    enabled = title.isNotBlank(),
                    onClick = {
                        onSaveRecord(
                            current.copy(
                                kind = kind,
                                title = title.trim(),
                                subtitle = subtitle.trim(),
                                payload = mapOf("weight" to (weight.toIntOrNull() ?: 1), "synonyms" to synonyms)
                            )
                        )
                        editing = null
                    }
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun NotificationsScreen(
    notifications: List<ManagedRecord>,
    onSendNotification: (ManagedRecord) -> Unit,
    onDeleteNotification: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showComposer by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AdminSectionHeader(
                title = "Push Notifications & FCM",
                subtitle = "Compose targeted announcements, release alerts & scheduled dispatches",
                actionLabel = "Compose Push",
                actionIcon = Icons.Default.NotificationsActive,
                onActionClick = { showComposer = true }
            )
        }

        item {
            EnterpriseCard(borderColor = ElectricCyan.copy(alpha = 0.45f)) {
                Text("FCM Dispatch Architecture", style = MaterialTheme.typography.titleSmall, color = ElectricCyan)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Campaign records saved to /notifications are queued for Cloud Functions FCM topic/token fan-out so server keys are never exposed in the client APK.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (notifications.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Push Campaigns Sent",
                    description = "Compose your first new release alert or system announcement.",
                    icon = Icons.Default.NotificationsActive,
                    actionLabel = "Create Notification",
                    onAction = { showComposer = true }
                )
            }
        } else {
            items(notifications, key = { it.id }) { notif ->
                EnterpriseCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(notif.title, style = MaterialTheme.typography.titleSmall)
                            Text(notif.subtitle, style = MaterialTheme.typography.bodySmall)
                            Text(
                                text = "Template: ${notif.str("template", "custom")} • Target: ${notif.str("audience", "all_users")} • Deep link: ${notif.str("deepLink", "movieghor://home")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            StatusBadge(notif.status)
                            IconButton(onClick = { onDeleteNotification(notif.id, notif.title) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = RoseError)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showComposer) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var template by remember { mutableStateOf("new_movie") }
        var audience by remember { mutableStateOf("all_users") }
        var deepLink by remember { mutableStateOf("movieghor://home") }
        var schedule by remember { mutableStateOf("Immediate") }

        AlertDialog(
            onDismissRequest = { showComposer = false },
            title = { Text("Compose Notification") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("new_movie", "new_episode", "announcement", "maintenance")) { t ->
                            FilterChip(selected = template == t, onClick = { template = t }, label = { Text(t.replace('_', ' ')) })
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Notification Title *") }, singleLine = true)
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Message Body *") }, minLines = 2)
                    OutlinedTextField(value = audience, onValueChange = { audience = it }, label = { Text("Target (all_users / group / uid)") }, singleLine = true)
                    OutlinedTextField(value = deepLink, onValueChange = { deepLink = it }, label = { Text("Deep Link URI") }, singleLine = true)
                    OutlinedTextField(value = schedule, onValueChange = { schedule = it }, label = { Text("Schedule (Immediate / ISO timestamp)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    enabled = title.isNotBlank() && body.isNotBlank(),
                    onClick = {
                        onSendNotification(
                            ManagedRecord(
                                kind = "push_campaign",
                                title = title.trim(),
                                subtitle = body.trim(),
                                status = if (schedule.equals("Immediate", true)) "scheduled" else "pending",
                                payload = mapOf(
                                    "template" to template,
                                    "audience" to audience,
                                    "deepLink" to deepLink,
                                    "schedule" to schedule
                                )
                            )
                        )
                        showComposer = false
                    }
                ) { Text("Queue Dispatch") }
            },
            dismissButton = { TextButton(onClick = { showComposer = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AdvertisementsScreen(
    appConfigRecords: List<ManagedRecord>,
    onSaveConfig: (ManagedRecord) -> Unit,
    onDeleteConfig: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ads = appConfigRecords.filter { it.kind == "ad_placement" }
    var editing by remember { mutableStateOf<ManagedRecord?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AdminSectionHeader(
                title = "Advertisement Management",
                subtitle = "Banner, native & video placements, frequency caps & age safety",
                actionLabel = "Add Placement",
                actionIcon = Icons.Default.Add,
                onActionClick = {
                    editing = ManagedRecord(
                        kind = "ad_placement",
                        title = "",
                        subtitle = "AdMob Banner",
                        status = "active",
                        enabled = true,
                        payload = mapOf(
                            "adType" to "banner",
                            "placement" to "home_bottom",
                            "frequencyPerSession" to 3,
                            "provider" to "AdMob",
                            "ageAppropriateOnly" to true
                        )
                    )
                }
            )
        }

        if (ads.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Ad Placements Configured",
                    description = "Configure banner, native, or video ad slots without shipping hardcoded unit IDs.",
                    icon = Icons.Default.Campaign
                )
            }
        } else {
            items(ads, key = { it.id }) { ad ->
                EnterpriseCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ad.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${ad.str("adType", "banner")} • Slot: ${ad.str("placement")} • Cap: ${ad.numInt("frequencyPerSession", 3)}/session • Age-safe: ${ad.bool("ageAppropriateOnly", true)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = ad.enabled, onCheckedChange = { onSaveConfig(ad.copy(enabled = it)) })
                    }
                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                        IconButton(onClick = { editing = ad }) { Icon(Icons.Default.Edit, contentDescription = "Edit") }
                        IconButton(onClick = { onDeleteConfig(ad.id, ad.title) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = RoseError)
                        }
                    }
                }
            }
        }
    }

    editing?.let { current ->
        var title by remember(current) { mutableStateOf(current.title) }
        var adType by remember(current) { mutableStateOf(current.str("adType", "banner")) }
        var placement by remember(current) { mutableStateOf(current.str("placement", "home_bottom")) }
        var provider by remember(current) { mutableStateOf(current.str("provider", "AdMob")) }
        var freq by remember(current) { mutableStateOf(current.numInt("frequencyPerSession", 3).toString()) }
        var ageSafe by remember(current) { mutableStateOf(current.bool("ageAppropriateOnly", true)) }

        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("Configure Ad Placement") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Placement Label *") }, singleLine = true)
                    OutlinedTextField(value = adType, onValueChange = { adType = it }, label = { Text("Type (banner / native / video)") }, singleLine = true)
                    OutlinedTextField(value = placement, onValueChange = { placement = it }, label = { Text("Screen Location (home / details / player)") }, singleLine = true)
                    OutlinedTextField(value = provider, onValueChange = { provider = it }, label = { Text("Provider") }, singleLine = true)
                    OutlinedTextField(value = freq, onValueChange = { freq = it.filter { c -> c.isDigit() } }, label = { Text("Frequency Cap / Session") }, singleLine = true)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Enforce Age-Appropriate Filter")
                        Switch(checked = ageSafe, onCheckedChange = { ageSafe = it })
                    }
                }
            },
            confirmButton = {
                Button(enabled = title.isNotBlank(), onClick = {
                    onSaveConfig(
                        current.copy(
                            title = title.trim(),
                            subtitle = "$provider • $adType",
                            payload = mapOf(
                                "adType" to adType,
                                "placement" to placement,
                                "provider" to provider,
                                "frequencyPerSession" to (freq.toIntOrNull() ?: 3),
                                "ageAppropriateOnly" to ageSafe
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
fun MarketingScreen(
    appConfigRecords: List<ManagedRecord>,
    onSaveConfig: (ManagedRecord) -> Unit,
    onDeleteConfig: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val items = appConfigRecords.filter { it.kind in listOf("marketing_campaign", "promo_code", "referral_config") }
    var editing by remember { mutableStateOf<ManagedRecord?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AdminSectionHeader(
                title = "Marketing, Growth & Referrals",
                subtitle = "Promotional campaigns, promo codes, invite links & social sharing",
                actionLabel = "New Campaign",
                actionIcon = Icons.Default.Add,
                onActionClick = {
                    editing = ManagedRecord(
                        kind = "marketing_campaign",
                        title = "",
                        subtitle = "",
                        status = "active",
                        enabled = true,
                        payload = mapOf("code" to "", "inviteUrl" to "https://movieghor.app/invite", "channel" to "Push + Banner")
                    )
                }
            )
        }

        if (items.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Active Growth Campaigns",
                    description = "Launch new-release spotlights, referral rewards, or promo campaigns.",
                    icon = Icons.Default.Campaign
                )
            }
        } else {
            items(items, key = { it.id }) { item ->
                EnterpriseCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${item.kind.replace('_', ' ')} • ${item.str("channel")} • Code: ${item.str("code").ifBlank { "N/A" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ElectricCyan
                            )
                            if (item.subtitle.isNotBlank()) Text(item.subtitle, style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(checked = item.enabled, onCheckedChange = { onSaveConfig(item.copy(enabled = it)) })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        IconButton(onClick = { editing = item }) { Icon(Icons.Default.Edit, contentDescription = "Edit") }
                        IconButton(onClick = { onDeleteConfig(item.id, item.title) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = RoseError)
                        }
                    }
                }
            }
        }
    }

    editing?.let { current ->
        var kind by remember(current) { mutableStateOf(current.kind) }
        var title by remember(current) { mutableStateOf(current.title) }
        var subtitle by remember(current) { mutableStateOf(current.subtitle) }
        var code by remember(current) { mutableStateOf(current.str("code")) }
        var channel by remember(current) { mutableStateOf(current.str("channel", "In-App Banner")) }

        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("Marketing & Growth Item") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("marketing_campaign", "promo_code", "referral_config")) { k ->
                            FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(k.replace('_', ' ')) })
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Campaign Title *") }, singleLine = true)
                    OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text("Details / Offer Summary") }, singleLine = true)
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Promo / Referral Code") }, singleLine = true)
                    OutlinedTextField(value = channel, onValueChange = { channel = it }, label = { Text("Distribution Channel") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(enabled = title.isNotBlank(), onClick = {
                    onSaveConfig(
                        current.copy(
                            kind = kind,
                            title = title.trim(),
                            subtitle = subtitle.trim(),
                            payload = mapOf("code" to code.trim(), "channel" to channel.trim())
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
fun SupportScreen(
    records: List<ManagedRecord>,
    currentAdminUid: String,
    onSaveRecord: (ManagedRecord) -> Unit,
    onDeleteRecord: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var tabIndex by remember { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf<ManagedRecord?>(null) }

    val tickets = records.filter { it.kind == "ticket" }
    val faqs = records.filter { it.kind == "faq" }
    val feedbackList = records.filter { it.kind == "feedback" }

    Column(modifier = modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = tabIndex) {
            Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Tickets (${tickets.size})") })
            Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("FAQs (${faqs.size})") })
            Tab(selected = tabIndex == 2, onClick = { tabIndex = 2 }, text = { Text("Feedback (${feedbackList.size})") })
        }

        val visible = when (tabIndex) {
            0 -> tickets
            1 -> faqs
            else -> feedbackList
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                AdminSectionHeader(
                    title = when (tabIndex) {
                        0 -> "Support Ticket Queue"
                        1 -> "Help Center & FAQ Articles"
                        else -> "User Feedback & Feature Requests"
                    },
                    subtitle = "Respond to users, assign priority, maintain FAQs & track satisfaction",
                    actionLabel = when (tabIndex) {
                        0 -> "Log Ticket"
                        1 -> "Add FAQ"
                        else -> "Add Feedback"
                    },
                    actionIcon = Icons.Default.Add,
                    onActionClick = {
                        editing = ManagedRecord(
                            kind = when (tabIndex) {
                                0 -> "ticket"
                                1 -> "faq"
                                else -> "feedback"
                            },
                            title = "",
                            subtitle = "",
                            status = if (tabIndex == 0) "open" else "active",
                            payload = mapOf("priority" to "medium", "reply" to "", "assignedTo" to currentAdminUid, "rating" to 5)
                        )
                    }
                )
            }

            if (visible.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "Queue Clear",
                        description = "No records found in this support category.",
                        icon = Icons.Default.SupportAgent
                    )
                }
            } else {
                items(visible, key = { it.id }) { rec ->
                    EnterpriseCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rec.title, style = MaterialTheme.typography.titleSmall)
                                Text(rec.subtitle, style = MaterialTheme.typography.bodySmall)
                                if (rec.str("reply").isNotBlank()) {
                                    Text(
                                        text = "Admin Reply: ${rec.str("reply")}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = EmeraldSuccess
                                    )
                                }
                            }
                            StatusBadge(rec.status)
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (tabIndex == 0 && rec.status != "resolved") {
                                OutlinedButton(onClick = {
                                    onSaveRecord(rec.copy(status = "resolved"))
                                }) {
                                    Text("Resolve")
                                }
                            }
                            OutlinedButton(onClick = { editing = rec }) {
                                Text(if (tabIndex == 0) "Reply / Assign" else "Edit")
                            }
                            IconButton(onClick = { onDeleteRecord(rec.id, rec.title) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = RoseError)
                            }
                        }
                    }
                }
            }
        }
    }

    editing?.let { current ->
        var title by remember(current) { mutableStateOf(current.title) }
        var subtitle by remember(current) { mutableStateOf(current.subtitle) }
        var reply by remember(current) { mutableStateOf(current.str("reply")) }
        var priority by remember(current) { mutableStateOf(current.str("priority", "medium")) }
        var status by remember(current) { mutableStateOf(current.status) }

        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("Manage ${current.kind.replaceFirstChar { it.uppercase() }}") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Subject / Question *") }, singleLine = true)
                    OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text("Details / Answer *") }, minLines = 2)
                    if (current.kind == "ticket") {
                        OutlinedTextField(value = reply, onValueChange = { reply = it }, label = { Text("Support Reply") }, minLines = 2)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf("open", "investigating", "resolved")) { st ->
                                FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf("low", "medium", "high", "critical")) { p ->
                                FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p) })
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(enabled = title.isNotBlank(), onClick = {
                    onSaveRecord(
                        current.copy(
                            title = title.trim(),
                            subtitle = subtitle.trim(),
                            status = status,
                            payload = mapOf(
                                "reply" to reply.trim(),
                                "priority" to priority,
                                "assignedTo" to currentAdminUid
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
