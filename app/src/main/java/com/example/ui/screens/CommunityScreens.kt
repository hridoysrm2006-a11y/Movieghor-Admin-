package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.domain.model.CommentRecord
import com.example.domain.model.CommunityPost
import com.example.domain.model.ManagedRecord
import com.example.ui.components.AdminSectionHeader
import com.example.ui.components.BarBreakdownChart
import com.example.ui.components.ChartDataPoint
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.EnterpriseCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateView
import com.example.ui.components.SearchAndFilterBar
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseError
import com.example.ui.theme.VioletPrimary

@Composable
fun CommunityScreen(
    postsState: UiState<List<CommunityPost>>,
    commentsState: UiState<List<CommentRecord>>,
    configRecords: List<ManagedRecord>,
    onSavePost: (CommunityPost) -> Unit,
    onModerateComment: (String, String) -> Unit,
    onSaveModerationConfig: (ManagedRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    var postFilter by remember { mutableStateOf("all") }
    var creatingPost by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Posts") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Comments & Reactions") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Rules & Banned Words") })
        }

        when (selectedTab) {
            0 -> when (postsState) {
                is UiState.Loading -> LoadingStateView("Loading community posts…")
                is UiState.Error -> ErrorStateCard(postsState.message)
                is UiState.Success -> {
                    val filtered = postsState.data.filter { p ->
                        val matchesQ = query.isBlank() || p.body.contains(query, true) || p.title.contains(query, true) || p.authorName.contains(query, true)
                        val matchesF = when (postFilter) {
                            "all" -> true
                            "anonymous" -> p.anonymous
                            "pinned" -> p.pinned
                            else -> p.moderationStatus == postFilter
                        }
                        matchesQ && matchesF
                    }
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            AdminSectionHeader(
                                title = "Community Moderation",
                                subtitle = "Approval queue, anonymous posts, pin/feature, lock comments & reaction controls",
                                actionLabel = "New Post",
                                actionIcon = Icons.Default.Add,
                                onActionClick = { creatingPost = true }
                            )
                        }
                        item {
                            SearchAndFilterBar(
                                query = query,
                                onQueryChange = { query = it },
                                placeholder = "Search posts or authors…",
                                filterOptions = listOf("all", "pending", "approved", "flagged", "hidden", "anonymous", "pinned", "deleted"),
                                selectedFilter = postFilter,
                                onFilterSelected = { postFilter = it }
                            )
                        }
                        if (filtered.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "No Community Posts",
                                    description = "Posts awaiting approval or published in MovieGhor appear here.",
                                    icon = Icons.Default.Forum
                                )
                            }
                        } else {
                            items(filtered, key = { it.id }) { p ->
                                EnterpriseCard {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(p.title.ifBlank { "Community Post" }, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                text = "By ${if (p.anonymous) "Anonymous (${p.authorUid.take(6)})" else p.authorName}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ElectricCyan
                                            )
                                        }
                                        StatusBadge(p.moderationStatus)
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(p.body, style = MaterialTheme.typography.bodyMedium)
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "👍 ${p.likesCount}  🤗 ${p.careCount}  ❤️ ${p.loveCount}  😂 ${p.hahaCount}  😠 ${p.angryCount}",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        OutlinedButton(onClick = {
                                            val next = if (p.moderationStatus == "approved") "hidden" else "approved"
                                            onSavePost(p.copy(moderationStatus = next))
                                        }) {
                                            Text(if (p.moderationStatus == "approved") "Hide" else "Approve")
                                        }
                                        IconButton(onClick = { onSavePost(p.copy(pinned = !p.pinned)) }) {
                                            Icon(Icons.Default.PushPin, contentDescription = "Pin post", tint = if (p.pinned) VioletPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        IconButton(onClick = { onSavePost(p.copy(featured = !p.featured)) }) {
                                            Icon(Icons.Default.Star, contentDescription = "Feature post", tint = if (p.featured) AmberWarning else MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        IconButton(onClick = { onSavePost(p.copy(commentsLocked = !p.commentsLocked)) }) {
                                            Icon(Icons.Default.Lock, contentDescription = "Lock comments", tint = if (p.commentsLocked) RoseError else MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                val posts = (postsState as? UiState.Success)?.data ?: emptyList()
                val reactionBars = listOf(
                    ChartDataPoint("Like", posts.sumOf { it.likesCount }.toFloat(), VioletPrimary),
                    ChartDataPoint("Care", posts.sumOf { it.careCount }.toFloat(), ElectricCyan),
                    ChartDataPoint("Love", posts.sumOf { it.loveCount }.toFloat(), RoseError),
                    ChartDataPoint("Haha", posts.sumOf { it.hahaCount }.toFloat(), AmberWarning),
                    ChartDataPoint("Angry", posts.sumOf { it.angryCount }.toFloat(), EmeraldSuccess)
                )
                when (commentsState) {
                    is UiState.Loading -> LoadingStateView("Loading comments…")
                    is UiState.Error -> ErrorStateCard(commentsState.message)
                    is UiState.Success -> {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                BarBreakdownChart(
                                    title = "Reaction Analytics & Anomaly Watch",
                                    subtitle = "Like / Care / Love / Haha / Angry totals across community posts",
                                    bars = reactionBars
                                )
                            }
                            if (commentsState.data.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        title = "No Comments Recorded",
                                        description = "Comments from MovieGhor threads will populate here for spam/abuse moderation."
                                    )
                                }
                            } else {
                                items(commentsState.data, key = { it.id }) { c ->
                                    EnterpriseCard {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(c.authorName, style = MaterialTheme.typography.titleSmall)
                                            StatusBadge(c.moderationStatus)
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(c.body, style = MaterialTheme.typography.bodyMedium)
                                        Spacer(Modifier.height(8.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(onClick = { onModerateComment(c.id, "visible") }) { Text("Restore") }
                                            OutlinedButton(onClick = { onModerateComment(c.id, "hidden") }) { Text("Hide") }
                                            OutlinedButton(onClick = { onModerateComment(c.id, "spam") }) { Text("Mark Spam") }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                val existingRule = configRecords.firstOrNull { it.kind == "community_moderation_settings" }
                var bannedWords by remember(existingRule) { mutableStateOf(existingRule?.str("bannedWords", "spam, scam, pirated") ?: "") }
                var guidelines by remember(existingRule) { mutableStateOf(existingRule?.str("guidelines", "Respect all members. No spoilers without tags.") ?: "") }
                var autoApprove by remember(existingRule) { mutableStateOf(existingRule?.bool("autoApprove", true) ?: true) }

                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        EnterpriseCard {
                            Text("Community Rules & Banned Words", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(value = bannedWords, onValueChange = { bannedWords = it }, label = { Text("Banned Words (comma-separated)") }, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(value = guidelines, onValueChange = { guidelines = it }, label = { Text("Community Rules") }, modifier = Modifier.fillMaxWidth().height(120.dp))
                            Spacer(Modifier.height(8.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Auto-Approve Verified Users")
                                Switch(checked = autoApprove, onCheckedChange = { autoApprove = it })
                            }
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    onSaveModerationConfig(
                                        (existingRule ?: ManagedRecord(kind = "community_moderation_settings", title = "Community Moderation Policy")).copy(
                                            payload = mapOf(
                                                "bannedWords" to bannedWords,
                                                "guidelines" to guidelines,
                                                "autoApprove" to autoApprove
                                            )
                                        )
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Save Moderation Settings") }
                        }
                    }
                }
            }
        }
    }

    if (creatingPost) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var pinned by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { creatingPost = false },
            title = { Text("Publish Official Community Post") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") })
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Body *") }, modifier = Modifier.height(120.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Pin to Top")
                        Switch(checked = pinned, onCheckedChange = { pinned = it })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (body.isNotBlank()) {
                        onSavePost(CommunityPost(title = title.trim(), body = body.trim(), moderationStatus = "approved", pinned = pinned))
                        creatingPost = false
                    }
                }) { Text("Publish") }
            },
            dismissButton = { TextButton(onClick = { creatingPost = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun CommunityEngagementScreen(
    recordsState: UiState<List<ManagedRecord>>,
    onSaveRecord: (ManagedRecord) -> Unit,
    onDeleteRecord: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var creatingType by remember { mutableStateOf<String?>(null) }

    when (recordsState) {
        is UiState.Loading -> LoadingStateView("Loading engagement campaigns…")
        is UiState.Error -> ErrorStateCard(recordsState.message)
        is UiState.Success -> {
            val items = recordsState.data.filter {
                it.kind in listOf("daily_poll", "movie_quiz", "community_challenge", "user_badge", "featured_discussion")
            }
            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    AdminSectionHeader(
                        title = "Community Engagement",
                        subtitle = "Daily polls, movie quizzes, challenges, leaderboards, badges & event scheduling",
                        actionLabel = "Create Poll",
                        actionIcon = Icons.Default.Add,
                        onActionClick = { creatingType = "daily_poll" }
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { creatingType = "movie_quiz" }) { Text("+ Movie Quiz") }
                        OutlinedButton(onClick = { creatingType = "community_challenge" }) { Text("+ Challenge") }
                        OutlinedButton(onClick = { creatingType = "user_badge" }) { Text("+ Badge") }
                    }
                }
                if (items.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "No Engagement Events Yet",
                            description = "Launch a daily poll, movie trivia quiz, or badge achievement to boost MovieGhor retention.",
                            icon = Icons.Default.Campaign,
                            actionLabel = "Launch Daily Poll",
                            onAction = { creatingType = "daily_poll" }
                        )
                    }
                } else {
                    items(items, key = { it.id }) { item ->
                        EnterpriseCard {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.titleMedium)
                                    Text("${item.kind.replace('_', ' ').uppercase()} • ${item.subtitle}", style = MaterialTheme.typography.bodySmall, color = ElectricCyan)
                                }
                                StatusBadge(item.status)
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = {
                                    onSaveRecord(item.copy(status = if (item.status == "active") "ended" else "active"))
                                }) { Text(if (item.status == "active") "End Event" else "Activate") }
                                TextButton(onClick = { onDeleteRecord(item.id) }) { Text("Delete", color = RoseError) }
                            }
                        }
                    }
                }
            }
        }
    }

    creatingType?.let { type ->
        var title by remember { mutableStateOf("") }
        var details by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { creatingType = null },
            title = { Text("Create ${type.replace('_', ' ')}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title / Question *") })
                    OutlinedTextField(value = details, onValueChange = { details = it }, label = { Text("Options / Criteria / Schedule") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        onSaveRecord(ManagedRecord(kind = type, title = title.trim(), subtitle = details.trim(), status = "active"))
                        creatingType = null
                    }
                }) { Text("Publish") }
            },
            dismissButton = { TextButton(onClick = { creatingType = null }) { Text("Cancel") } }
        )
    }
}
