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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.example.domain.model.EndUserRecord
import com.example.domain.model.ManagedRecord
import com.example.domain.model.ModerationReport
import com.example.ui.components.AdminSectionHeader
import com.example.ui.components.ConfirmActionDialog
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

@Composable
fun UsersScreen(
    usersState: UiState<List<EndUserRecord>>,
    onSaveUser: (EndUserRecord) -> Unit,
    onUserAction: (String, String?, Boolean?, Boolean, String?) -> Unit,
    onDeleteUser: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("all") }
    var sortBy by remember { mutableStateOf("recent") }
    var page by remember { mutableIntStateOf(0) }
    var selectedUser by remember { mutableStateOf<EndUserRecord?>(null) }
    var addingUser by remember { mutableStateOf(false) }
    var confirmAction by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

    when (usersState) {
        is UiState.Loading -> LoadingStateView("Loading user directory…")
        is UiState.Error -> ErrorStateCard(usersState.message)
        is UiState.Success -> {
            val filtered = usersState.data
                .filter { u ->
                    val matchesQ = query.isBlank() || u.displayName.contains(query, true) || u.email.contains(query, true) || u.userId.contains(query, true)
                    val matchesF = when (filter) {
                        "all" -> true
                        "verified" -> u.verified
                        else -> u.accountStatus == filter
                    }
                    matchesQ && matchesF
                }
                .let { list ->
                    when (sortBy) {
                        "name" -> list.sortedBy { it.displayName.lowercase() }
                        "reports" -> list.sortedByDescending { it.reportsCount }
                        else -> list.sortedByDescending { it.updatedAt?.seconds ?: 0L }
                    }
                }
            val pageSize = 20
            val paged = filtered.drop(page * pageSize).take(pageSize)

            if (selectedUser != null) {
                val u = usersState.data.find { it.id == selectedUser!!.id } ?: selectedUser!!
                UserDetailScreen(
                    user = u,
                    onBack = { selectedUser = null },
                    onBlockToggle = {
                        val next = if (u.accountStatus == "blocked") "active" else "blocked"
                        confirmAction = "${if (next == "blocked") "Block" else "Unblock"} ${u.displayName}?" to {
                            onUserAction(u.id, next, null, false, null)
                        }
                    },
                    onSuspendToggle = {
                        val next = if (u.accountStatus == "suspended") "active" else "suspended"
                        confirmAction = "${if (next == "suspended") "Suspend" else "Restore"} ${u.displayName}?" to {
                            onUserAction(u.id, next, null, false, null)
                        }
                    },
                    onForceLogout = {
                        confirmAction = "Force Logout ${u.displayName}?" to {
                            onUserAction(u.id, null, null, true, null)
                        }
                    },
                    onVerifyToggle = { onUserAction(u.id, null, !u.verified, false, null) },
                    onSaveNotes = { notes -> onUserAction(u.id, null, null, false, notes) },
                    onDelete = {
                        confirmAction = "Delete ${u.displayName} permanently?" to {
                            onDeleteUser(u.id)
                            selectedUser = null
                        }
                    }
                )
            } else {
                LazyColumn(
                    modifier = modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        AdminSectionHeader(
                            title = "User Management",
                            subtitle = "${usersState.data.size} registered MovieGhor accounts • Moderation, sessions & notes",
                            actionLabel = "Add User",
                            actionIcon = Icons.Default.Add,
                            onActionClick = { addingUser = true }
                        )
                    }
                    item {
                        SearchAndFilterBar(
                            query = query,
                            onQueryChange = { query = it; page = 0 },
                            placeholder = "Search UID, name, or email…",
                            filterOptions = listOf("all", "active", "blocked", "suspended", "verified"),
                            selectedFilter = filter,
                            onFilterSelected = { filter = it; page = 0 }
                        )
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("recent" to "Recent", "name" to "Name A-Z", "reports" to "Most Reported").forEach { (k, label) ->
                                FilterChip(selected = sortBy == k, onClick = { sortBy = k }, label = { Text(label) })
                            }
                        }
                    }
                    if (paged.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "No Users Found",
                                description = "MovieGhor end-users appear here when registered in /users.",
                                icon = Icons.Default.People
                            )
                        }
                    } else {
                        items(paged, key = { it.id }) { u ->
                            EnterpriseCard(onClick = { selectedUser = u }) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(u.displayName, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = "${u.email.ifBlank { "No email" }} • UID: ${u.userId.take(12)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "Watches: ${u.watchCount} • Downloads: ${u.downloadCount} • Saved: ${u.savedCount} • Reports: ${u.reportsCount}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ElectricCyan
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        StatusBadge(u.accountStatus)
                                        if (u.verified) {
                                            Spacer(Modifier.height(4.dp))
                                            StatusBadge("verified")
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                OutlinedButton(onClick = { if (page > 0) page-- }, enabled = page > 0) { Text("Previous") }
                                Text("Page ${page + 1}", style = MaterialTheme.typography.labelLarge, modifier = Modifier.align(Alignment.CenterVertically))
                                OutlinedButton(
                                    onClick = { if ((page + 1) * pageSize < filtered.size) page++ },
                                    enabled = (page + 1) * pageSize < filtered.size
                                ) { Text("Next") }
                            }
                        }
                    }
                }
            }
        }
    }

    if (addingUser) {
        var uid by remember { mutableStateOf("") }
        var name by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { addingUser = false },
            title = { Text("Register / Link User Record") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = uid, onValueChange = { uid = it }, label = { Text("User ID (optional)") })
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Display Name *") })
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        onSaveUser(EndUserRecord(userId = uid.trim(), displayName = name.trim(), email = email.trim()))
                        addingUser = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { addingUser = false }) { Text("Cancel") } }
        )
    }

    confirmAction?.let { (title, action) ->
        ConfirmActionDialog(
            title = title,
            message = "This action updates the user record in Firestore and creates an immutable audit log entry.",
            isDestructive = true,
            onConfirm = {
                action()
                confirmAction = null
            },
            onDismiss = { confirmAction = null }
        )
    }
}

@Composable
private fun UserDetailScreen(
    user: EndUserRecord,
    onBack: () -> Unit,
    onBlockToggle: () -> Unit,
    onSuspendToggle: () -> Unit,
    onForceLogout: () -> Unit,
    onVerifyToggle: () -> Unit,
    onSaveNotes: (String) -> Unit,
    onDelete: () -> Unit
) {
    var notes by remember(user.id) { mutableStateOf(user.adminNotes) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to users")
            }
            Text("User Profile & Moderation", style = MaterialTheme.typography.headlineSmall)
        }
        EnterpriseCard {
            Text(user.displayName, style = MaterialTheme.typography.titleLarge)
            Text("UID: ${user.userId} • Email: ${user.email.ifBlank { "N/A" }}", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusBadge(user.accountStatus)
                if (user.verified) StatusBadge("verified")
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "Watch History Count: ${user.watchCount} • Downloads: ${user.downloadCount} • Saved Movies: ${user.savedCount} • Reports Against User: ${user.reportsCount}",
                style = MaterialTheme.typography.bodyMedium
            )
        }
        EnterpriseCard {
            Text("Moderation & Session Actions", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = onBlockToggle, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Block, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text(if (user.accountStatus == "blocked") "Unblock" else "Block")
                }
                OutlinedButton(onClick = onSuspendToggle, modifier = Modifier.weight(1f)) {
                    Text(if (user.accountStatus == "suspended") "Restore" else "Suspend")
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onVerifyToggle, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.VerifiedUser, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text(if (user.verified) "Unverify" else "Verify")
                }
                OutlinedButton(onClick = onForceLogout, modifier = Modifier.weight(1f)) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Force Logout")
                }
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onDelete,
                colors = ButtonDefaults.buttonColors(containerColor = RoseError),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Delete, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Delete Account (Super Admin)")
            }
        }
        EnterpriseCard {
            Text("Internal Admin Notes", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                modifier = Modifier.fillMaxWidth().height(120.dp),
                label = { Text("Moderator investigation notes") }
            )
            Spacer(Modifier.height(8.dp))
            Button(onClick = { onSaveNotes(notes) }) { Text("Save Notes") }
        }
    }
}

@Composable
fun ReportsScreen(
    reportsState: UiState<List<ModerationReport>>,
    onSaveReport: (ModerationReport) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("all") }
    var selectedReport by remember { mutableStateOf<ModerationReport?>(null) }
    var creatingReport by remember { mutableStateOf(false) }

    when (reportsState) {
        is UiState.Loading -> LoadingStateView("Loading moderation reports…")
        is UiState.Error -> ErrorStateCard(reportsState.message)
        is UiState.Success -> {
            val filtered = reportsState.data.filter { r ->
                val matchesQ = query.isBlank() || r.targetTitle.contains(query, true) || r.reason.contains(query, true)
                val matchesF = filter == "all" || r.status == filter || r.reportType == filter
                matchesQ && matchesF
            }

            if (selectedReport != null) {
                val r = reportsState.data.find { it.id == selectedReport!!.id } ?: selectedReport!!
                var priority by remember(r.id) { mutableStateOf(r.priority) }
                var status by remember(r.id) { mutableStateOf(r.status) }
                var assignee by remember(r.id) { mutableStateOf(r.assignedModeratorUid) }
                var notes by remember(r.id) { mutableStateOf(r.investigationNotes) }
                var resolution by remember(r.id) { mutableStateOf(r.resolutionSummary) }

                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { selectedReport = null }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to reports")
                        }
                        Text("Report Investigation Details", style = MaterialTheme.typography.headlineSmall)
                    }
                    EnterpriseCard {
                        Text("${r.reportType.uppercase()} — ${r.targetTitle.ifBlank { r.targetId }}", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        Text("Reason: ${r.reason}", style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusBadge(r.status)
                            StatusBadge(r.priority)
                        }
                    }
                    EnterpriseCard {
                        Text("Priority", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("low", "medium", "high", "critical").forEach { p ->
                                FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p) })
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Status", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("open", "investigating", "resolved", "dismissed").forEach { st ->
                                FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = assignee, onValueChange = { assignee = it }, label = { Text("Assigned Moderator UID") }, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Investigation Notes") }, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = resolution, onValueChange = { resolution = it }, label = { Text("Resolution Summary") }, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                onSaveReport(
                                    r.copy(
                                        priority = priority,
                                        status = status,
                                        assignedModeratorUid = assignee.trim(),
                                        investigationNotes = notes.trim(),
                                        resolutionSummary = resolution.trim()
                                    )
                                )
                                selectedReport = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Update Report") }
                    }
                }
            } else {
                LazyColumn(
                    modifier = modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        AdminSectionHeader(
                            title = "Report Management",
                            subtitle = "User, movie, broken stream, copyright, spam & abuse investigation queue",
                            actionLabel = "Log Report",
                            actionIcon = Icons.Default.Add,
                            onActionClick = { creatingReport = true }
                        )
                    }
                    item {
                        SearchAndFilterBar(
                            query = query,
                            onQueryChange = { query = it },
                            placeholder = "Search report target or reason…",
                            filterOptions = listOf("all", "open", "investigating", "resolved", "broken_stream", "copyright", "abuse"),
                            selectedFilter = filter,
                            onFilterSelected = { filter = it }
                        )
                    }
                    if (filtered.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "No Moderation Reports",
                                description = "All user, stream, and copyright reports appear here in real time.",
                                icon = Icons.Default.Report
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { r ->
                            EnterpriseCard(onClick = { selectedReport = r }) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${r.reportType.replace('_', ' ').uppercase()}: ${r.targetTitle.ifBlank { r.targetId }}", style = MaterialTheme.typography.titleMedium)
                                        Text(r.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        StatusBadge(r.status)
                                        Spacer(Modifier.height(4.dp))
                                        StatusBadge(r.priority)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (creatingReport) {
        var type by remember { mutableStateOf("broken_stream") }
        var targetId by remember { mutableStateOf("") }
        var targetTitle by remember { mutableStateOf("") }
        var reason by remember { mutableStateOf("") }
        var priority by remember { mutableStateOf("high") }
        AlertDialog(
            onDismissRequest = { creatingReport = false },
            title = { Text("Create Moderation Report") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("broken_stream", "movie", "copyright", "user").forEach { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t) })
                        }
                    }
                    OutlinedTextField(value = targetId, onValueChange = { targetId = it }, label = { Text("Target ID *") })
                    OutlinedTextField(value = targetTitle, onValueChange = { targetTitle = it }, label = { Text("Target Title") })
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Reason *") })
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("low", "medium", "high", "critical").forEach { p ->
                            FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (targetId.isNotBlank() && reason.isNotBlank()) {
                        onSaveReport(ModerationReport(reportType = type, targetId = targetId.trim(), targetTitle = targetTitle.trim(), reason = reason.trim(), priority = priority))
                        creatingReport = false
                    }
                }) { Text("Submit") }
            },
            dismissButton = { TextButton(onClick = { creatingReport = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun MovieRequestsScreen(
    requestsState: UiState<List<ManagedRecord>>,
    onSaveRequest: (ManagedRecord) -> Unit,
    onDeleteRequest: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var filter by remember { mutableStateOf("all") }
    var creating by remember { mutableStateOf(false) }

    when (requestsState) {
        is UiState.Loading -> LoadingStateView("Loading movie requests…")
        is UiState.Error -> ErrorStateCard(requestsState.message)
        is UiState.Success -> {
            val dupes = requestsState.data.groupingBy { it.title.trim().lowercase() }.eachCount()
            val list = requestsState.data.filter { filter == "all" || it.status == filter }

            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    AdminSectionHeader(
                        title = "Movie Request Management",
                        subtitle = "Approve/reject user title requests, detect duplicates & notify requesters",
                        actionLabel = "Add Request",
                        actionIcon = Icons.Default.Add,
                        onActionClick = { creating = true }
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("all", "pending", "approved", "rejected").forEach { f ->
                            FilterChip(selected = filter == f, onClick = { filter = f }, label = { Text(f) })
                        }
                    }
                }
                if (list.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "No Movie Requests",
                            description = "User title requests from MovieGhor will appear here for prioritization."
                        )
                    }
                } else {
                    items(list, key = { it.id }) { req ->
                        val reqCount = dupes[req.title.trim().lowercase()] ?: 1
                        EnterpriseCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(req.title, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "${req.subtitle} • Requests: $reqCount • Priority: ${req.str("priority", "normal")}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusBadge(req.status)
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { onSaveRequest(req.copy(status = "approved")) }) { Text("Approve") }
                                OutlinedButton(onClick = { onSaveRequest(req.copy(status = "rejected")) }) { Text("Reject") }
                                TextButton(onClick = { onDeleteRequest(req.id) }) { Text("Remove", color = RoseError) }
                            }
                        }
                    }
                }
            }
        }
    }

    if (creating) {
        var title by remember { mutableStateOf("") }
        var requester by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { creating = false },
            title = { Text("Add Movie Request") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Requested Title *") })
                    OutlinedTextField(value = requester, onValueChange = { requester = it }, label = { Text("Requester Email / UID") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        onSaveRequest(
                            ManagedRecord(
                                kind = "movie_request",
                                title = title.trim(),
                                subtitle = requester.ifBlank { "Admin logged" },
                                status = "pending",
                                payload = mapOf("priority" to "high")
                            )
                        )
                        creating = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { creating = false }) { Text("Cancel") } }
        )
    }
}
