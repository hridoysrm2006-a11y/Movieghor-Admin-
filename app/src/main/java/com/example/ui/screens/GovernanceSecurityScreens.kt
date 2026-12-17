package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.core.AdminLocalPreferences
import com.example.core.AdminModule
import com.example.core.performSignOut
import com.example.data.repository.ApiPingResult
import com.example.domain.model.AdminPermission
import com.example.domain.model.AdminRole
import com.example.domain.model.AdminRoleType
import com.example.domain.model.AdminUser
import com.example.domain.model.AnimeItem
import com.example.domain.model.AuditLog
import com.example.domain.model.EndUserRecord
import com.example.domain.model.ManagedRecord
import com.example.domain.model.ModerationReport
import com.example.domain.model.Movie
import com.example.domain.model.SeriesItem
import com.example.domain.model.StreamSource
import com.example.ui.components.AdminSectionHeader
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.EnterpriseCard
import com.example.ui.components.MultiStepCriticalDialog
import com.example.ui.components.SearchAndFilterBar
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseError
import com.example.ui.theme.VioletPrimary
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun SecurityCenterScreen(
    admins: List<AdminUser>,
    auditLogs: List<AuditLog>,
    appConfigRecords: List<ManagedRecord>,
    isSuperAdmin: Boolean,
    onSaveExplicitConfig: (String, ManagedRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    val existing = remember(appConfigRecords) {
        appConfigRecords.firstOrNull { it.id == "security_policy" || it.kind == "security_policy" }
    }
    var require2fa by remember(existing) { mutableStateOf(existing?.bool("require2fa", true) ?: true) }
    var sessionTimeoutMin by remember(existing) { mutableStateOf(existing?.numInt("sessionTimeoutMin", 60)?.toString() ?: "60") }
    var ipAllowlist by remember(existing) { mutableStateOf(existing?.str("ipAllowlist", "Any verified Google Workspace session") ?: "Any verified Google Workspace session") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AdminSectionHeader(
                title = "Security & Zero-Trust Center",
                subtitle = "Auth verification, App Check, RBAC posture & session policies",
                actionLabel = if (isSuperAdmin) "Save Policy" else null,
                actionIcon = if (isSuperAdmin) Icons.Default.Save else null,
                onActionClick = if (isSuperAdmin) {
                    {
                        onSaveExplicitConfig(
                            "security_policy",
                            ManagedRecord(
                                id = existing?.id ?: "",
                                kind = "security_policy",
                                title = "Admin Security Policy",
                                subtitle = "2FA=$require2fa • Timeout ${sessionTimeoutMin}m",
                                status = "active",
                                enabled = true,
                                payload = mapOf(
                                    "require2fa" to require2fa,
                                    "sessionTimeoutMin" to (sessionTimeoutMin.toIntOrNull() ?: 60),
                                    "ipAllowlist" to ipAllowlist
                                )
                            )
                        )
                    }
                } else null
            )
        }

        item {
            EnterpriseCard(borderColor = EmeraldSuccess.copy(alpha = 0.5f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = EmeraldSuccess)
                    Spacer(Modifier.width(8.dp))
                    Text("Zero-Trust Enforcement Active", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "• Authentication: Google Credential Manager (OAuth2 ID Token)\n• Authorization: Server-verified /admins/{uid} + Firestore Security Rules\n• App Integrity: Firebase App Check installed before app mount\n• Immutable Auditing: /admin_audit_logs cannot be updated or deleted",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            EnterpriseCard {
                Text("Security Policy Controls", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Enforce 2FA Flag on Admin Accounts", modifier = Modifier.weight(1f))
                    Switch(checked = require2fa, enabled = isSuperAdmin, onCheckedChange = { require2fa = it })
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = sessionTimeoutMin,
                    onValueChange = { sessionTimeoutMin = it.filter { c -> c.isDigit() } },
                    enabled = isSuperAdmin,
                    label = { Text("Idle Session Timeout (Minutes)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = ipAllowlist,
                    onValueChange = { ipAllowlist = it },
                    enabled = isSuperAdmin,
                    label = { Text("Network / Device Policy Notes") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item { Text("Active Administrator Sessions (${admins.size})", style = MaterialTheme.typography.titleMedium) }
        items(admins, key = { it.id }) { adm ->
            EnterpriseCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(adm.displayName, style = MaterialTheme.typography.titleSmall)
                        Text("${adm.email} • 2FA=${adm.twoFactorEnabled}", style = MaterialTheme.typography.bodySmall, color = ElectricCyan)
                    }
                    StatusBadge(adm.status)
                }
            }
        }

        item { Text("Recent Security Events (${auditLogs.take(5).size})", style = MaterialTheme.typography.titleMedium) }
        items(auditLogs.take(5), key = { it.id }) { log ->
            EnterpriseCard {
                Text("${log.action} • ${log.adminEmail}", style = MaterialTheme.typography.labelLarge, color = VioletPrimary)
                Text("${log.targetCollection}/${log.targetId}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun RolesPermissionsScreen(
    roles: List<AdminRole>,
    admins: List<AdminUser>,
    isSuperAdmin: Boolean,
    onSaveRole: (AdminRole) -> Unit,
    onDeleteRole: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var editingRole by remember { mutableStateOf<AdminRole?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AdminSectionHeader(
                title = "Roles & RBAC Permissions",
                subtitle = "Granular permission matrix across Super Admin, Moderator, Analyst & custom roles",
                actionLabel = if (isSuperAdmin) "Create Role" else null,
                actionIcon = if (isSuperAdmin) Icons.Default.Add else null,
                onActionClick = if (isSuperAdmin) {
                    { editingRole = AdminRole(permissions = listOf(AdminPermission.VIEW_DASHBOARD.key)) }
                } else null
            )
        }

        if (!isSuperAdmin) {
            item {
                EnterpriseCard(borderColor = AmberWarning) {
                    Text(
                        text = "Read-Only RBAC View: Only a Super Admin can create, modify, or delete roles in /admin_roles.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AmberWarning
                    )
                }
            }
        }

        item {
            EnterpriseCard {
                Text("Standard Role Tiers", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                AdminRoleType.entries.forEach { tier ->
                    val count = admins.count { it.role == tier.wire }
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(tier.label, style = MaterialTheme.typography.bodySmall)
                        Text("$count admins", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                    }
                }
            }
        }

        if (roles.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Custom Roles Defined",
                    description = "Create reusable permission bundles in /admin_roles for Content Managers, Moderators, or Analysts.",
                    icon = Icons.Default.AdminPanelSettings
                )
            }
        } else {
            items(roles, key = { it.id }) { role ->
                EnterpriseCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(role.name, style = MaterialTheme.typography.titleMedium)
                            Text(role.description.ifBlank { "Custom RBAC policy" }, style = MaterialTheme.typography.bodySmall)
                            Text("${role.permissions.size} permissions • ReadOnly=${role.readOnly}", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                        }
                        if (isSuperAdmin) {
                            Row {
                                IconButton(onClick = { editingRole = role }) { Icon(Icons.Default.Edit, contentDescription = "Edit role") }
                                IconButton(onClick = { onDeleteRole(role.id) }) { Icon(Icons.Default.DeleteOutline, contentDescription = "Delete role", tint = RoseError) }
                            }
                        }
                    }
                }
            }
        }
    }

    editingRole?.let { current ->
        var name by remember(current) { mutableStateOf(current.name) }
        var desc by remember(current) { mutableStateOf(current.description) }
        var readOnly by remember(current) { mutableStateOf(current.readOnly) }
        var selectedPerms by remember(current) { mutableStateOf(current.permissions.toSet()) }

        AlertDialog(
            onDismissRequest = { editingRole = null },
            title = { Text(if (current.id.isBlank()) "Create RBAC Role" else "Edit Role") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Role Name *") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, singleLine = true)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Read-Only Role")
                        Switch(checked = readOnly, onCheckedChange = { readOnly = it })
                    }
                    Text("Permissions", style = MaterialTheme.typography.labelLarge, color = VioletPrimary)
                    AdminPermission.entries.forEach { perm ->
                        val checked = perm.key in selectedPerms
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    selectedPerms = if (isChecked) selectedPerms + perm.key else selectedPerms - perm.key
                                }
                            )
                            Text("${perm.label} (${perm.group})", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = {
                Button(enabled = name.length >= 2, onClick = {
                    onSaveRole(current.copy(name = name.trim(), description = desc.trim(), readOnly = readOnly, permissions = selectedPerms.toList()))
                    editingRole = null
                }) { Text("Save Role") }
            },
            dismissButton = { TextButton(onClick = { editingRole = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AuditLogsScreen(
    auditLogs: List<AuditLog>,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var colFilter by remember { mutableStateOf("all") }

    val collections = remember(auditLogs) {
        listOf("all") + auditLogs.map { it.targetCollection }.distinct().take(8)
    }

    val filtered = remember(auditLogs, search, colFilter) {
        auditLogs.filter { log ->
            (colFilter == "all" || log.targetCollection == colFilter) &&
                (search.isBlank() || log.action.contains(search, true) || log.adminEmail.contains(search, true) || log.targetId.contains(search, true))
        }
    }

    val fmt = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            AdminSectionHeader(
                title = "Immutable Audit Trail",
                subtitle = "Append-only Firestore security ledger (${auditLogs.size} logs)",
                actionLabel = "Export CSV",
                actionIcon = Icons.Default.FileDownload,
                onActionClick = {
                    val csv = buildString {
                        appendLine("Timestamp,AdminEmail,Action,Collection,TargetId,NewSummary")
                        filtered.forEach { l ->
                            val ts = l.createdAt?.toDate()?.let { fmt.format(it) } ?: "pending"
                            appendLine("$ts,${l.adminEmail},${l.action},${l.targetCollection},${l.targetId},${l.newSummary.replace(",", " ")}")
                        }
                    }
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/csv"
                        putExtra(Intent.EXTRA_SUBJECT, "MovieGhor Audit Logs")
                        putExtra(Intent.EXTRA_TEXT, csv)
                    }
                    context.startActivity(Intent.createChooser(intent, "Export Audit Logs"))
                }
            )
        }

        item {
            SearchAndFilterBar(
                query = search,
                onQueryChange = { search = it },
                placeholder = "Search action, admin email, target ID…",
                filterOptions = collections,
                selectedFilter = colFilter,
                onFilterSelected = { colFilter = it }
            )
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Audit Entries Match",
                    description = "All create, update, moderation, and Super Admin actions are automatically logged here.",
                    icon = Icons.Default.History
                )
            }
        } else {
            items(filtered, key = { it.id }) { log ->
                val ts = log.createdAt?.toDate()?.let { fmt.format(it) } ?: "Syncing…"
                EnterpriseCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(log.action, style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                        Text(ts, style = MaterialTheme.typography.labelSmall)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("${log.adminEmail} → ${log.targetCollection}/${log.targetId}", style = MaterialTheme.typography.bodySmall)
                    if (log.previousSummary.isNotBlank() || log.newSummary.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = buildString {
                                if (log.previousSummary.isNotBlank()) append("Before: ${log.previousSummary}  ")
                                if (log.newSummary.isNotBlank()) append("After: ${log.newSummary}")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LegalComplianceScreen(
    appConfigRecords: List<ManagedRecord>,
    onSaveConfig: (ManagedRecord) -> Unit,
    onDeleteConfig: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val legalKinds = listOf("legal_policy", "takedown_request", "license_record", "data_deletion_request")
    val items = appConfigRecords.filter { it.kind in legalKinds }
    var editing by remember { mutableStateOf<ManagedRecord?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AdminSectionHeader(
                title = "Legal, DMCA & Privacy Compliance",
                subtitle = "Terms, privacy policy, copyright takedowns, licenses & deletion requests",
                actionLabel = "Add Record",
                actionIcon = Icons.Default.Add,
                onActionClick = {
                    editing = ManagedRecord(
                        kind = "legal_policy",
                        title = "",
                        subtitle = "",
                        status = "active",
                        payload = mapOf("effectiveDate" to "2026-01-01", "reference" to "")
                    )
                }
            )
        }

        if (items.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Legal / Compliance Records",
                    description = "Store Terms of Service, Privacy Policy, DMCA Takedown Requests, Licenses, or GDPR/Deletion requests.",
                    icon = Icons.Default.Gavel
                )
            }
        } else {
            items(items, key = { it.id }) { item ->
                EnterpriseCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleSmall)
                            Text("${item.kind.replace('_', ' ')} • ${item.str("effectiveDate")}", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                            if (item.subtitle.isNotBlank()) Text(item.subtitle, style = MaterialTheme.typography.bodySmall)
                        }
                        StatusBadge(item.status)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        IconButton(onClick = { editing = item }) { Icon(Icons.Default.Edit, contentDescription = "Edit") }
                        IconButton(onClick = { onDeleteConfig(item.id, item.title) }) { Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = RoseError) }
                    }
                }
            }
        }
    }

    editing?.let { current ->
        var kind by remember(current) { mutableStateOf(current.kind) }
        var title by remember(current) { mutableStateOf(current.title) }
        var subtitle by remember(current) { mutableStateOf(current.subtitle) }
        var status by remember(current) { mutableStateOf(current.status) }
        var effectiveDate by remember(current) { mutableStateOf(current.str("effectiveDate", "2026-01-01")) }

        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("Legal / Compliance Entry") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(legalKinds) { k ->
                            FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(k.replace('_', ' ')) })
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title / Policy / Claimant *") }, singleLine = true)
                    OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text("Details / Scope / URL") }, minLines = 2)
                    OutlinedTextField(value = effectiveDate, onValueChange = { effectiveDate = it }, label = { Text("Effective / Expiry Date") }, singleLine = true)
                    OutlinedTextField(value = status, onValueChange = { status = it }, label = { Text("Status (active / pending / resolved)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(enabled = title.isNotBlank(), onClick = {
                    onSaveConfig(
                        current.copy(
                            kind = kind,
                            title = title.trim(),
                            subtitle = subtitle.trim(),
                            status = status.ifBlank { "active" },
                            payload = mapOf("effectiveDate" to effectiveDate)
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
fun SystemHealthScreen(
    streams: List<StreamSource>,
    reports: List<ModerationReport>,
    appConfigRecords: List<ManagedRecord>,
    apiPingResult: ApiPingResult?,
    isSuperAdmin: Boolean,
    onSaveExplicitConfig: (String, ManagedRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    val emergency = remember(appConfigRecords) {
        appConfigRecords.firstOrNull { it.id == "system_emergency" || it.kind == "system_emergency" }
    }
    var readOnlyMode by remember(emergency) { mutableStateOf(emergency?.bool("readOnlyMode", false) ?: false) }
    var disableStreaming by remember(emergency) { mutableStateOf(emergency?.bool("disableStreaming", false) ?: false) }
    var disableCommunity by remember(emergency) { mutableStateOf(emergency?.bool("disableCommunity", false) ?: false) }
    var showEmergencyConfirm by remember { mutableStateOf(false) }

    val brokenStreams = streams.count { it.healthStatus == "broken" }
    val criticalReports = reports.count { it.priority == "critical" && it.status == "open" }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AdminSectionHeader(
                title = "System Health & Emergency Control",
                subtitle = "Live Firebase status, alert monitoring & Super Admin emergency kill-switches"
            )
        }

        item {
            EnterpriseCard(borderColor = if (readOnlyMode || disableStreaming) RoseError else EmeraldSuccess) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.HealthAndSafety, contentDescription = null, tint = if (readOnlyMode) RoseError else EmeraldSuccess)
                        Spacer(Modifier.width(8.dp))
                        Text("Platform Health Matrix", style = MaterialTheme.typography.titleMedium)
                    }
                    StatusBadge(if (brokenStreams > 0 || criticalReports > 0 || readOnlyMode) "degraded" else "healthy")
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "• Cloud Firestore: Real-time Snapshot Listeners Active\n• Firebase Auth + Credential Manager: Verified Session\n• App Check: Active\n• Broken Stream Sources: $brokenStreams / ${streams.size}\n• Open Critical Reports: $criticalReports\n• Last API Ping: ${apiPingResult?.detail ?: "Not run yet"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            EnterpriseCard(borderColor = RoseError.copy(alpha = 0.6f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.WarningAmber, contentDescription = null, tint = RoseError)
                    Spacer(Modifier.width(8.dp))
                    Text("Emergency Kill-Switches", style = MaterialTheme.typography.titleMedium, color = RoseError)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Emergency directives are enforced via /app_config/system_emergency and require Super Admin multi-step authorization.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Emergency Read-Only Mode", modifier = Modifier.weight(1f))
                    Switch(checked = readOnlyMode, enabled = isSuperAdmin, onCheckedChange = { readOnlyMode = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Emergency Disable Streaming Playback", modifier = Modifier.weight(1f))
                    Switch(checked = disableStreaming, enabled = isSuperAdmin, onCheckedChange = { disableStreaming = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Emergency Disable Community Posting", modifier = Modifier.weight(1f))
                    Switch(checked = disableCommunity, enabled = isSuperAdmin, onCheckedChange = { disableCommunity = it })
                }
                if (isSuperAdmin) {
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { showEmergencyConfirm = true },
                        colors = ButtonDefaults.buttonColors(containerColor = RoseError),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Commit Emergency State")
                    }
                }
            }
        }
    }

    if (showEmergencyConfirm) {
        MultiStepCriticalDialog(
            title = "Apply Emergency System State",
            warningMessage = "You are updating /app_config/system_emergency (readOnly=$readOnlyMode, disableStreaming=$disableStreaming, disableCommunity=$disableCommunity).",
            confirmLabel = "Apply Emergency Config",
            onConfirm = {
                onSaveExplicitConfig(
                    "system_emergency",
                    ManagedRecord(
                        id = emergency?.id ?: "",
                        kind = "system_emergency",
                        title = "Emergency Platform Controls",
                        subtitle = "readOnly=$readOnlyMode streamingOff=$disableStreaming communityOff=$disableCommunity",
                        status = if (readOnlyMode || disableStreaming) "critical" else "healthy",
                        enabled = true,
                        payload = mapOf(
                            "readOnlyMode" to readOnlyMode,
                            "disableStreaming" to disableStreaming,
                            "disableCommunity" to disableCommunity
                        )
                    )
                )
                showEmergencyConfirm = false
            },
            onDismiss = { showEmergencyConfirm = false }
        )
    }
}

@Composable
fun SuperAdminControlScreen(
    currentAdmin: AdminUser,
    admins: List<AdminUser>,
    onSaveAdmin: (AdminUser, Boolean) -> Unit,
    onDeleteAdmin: (String) -> Unit,
    onNavigate: (AdminModule) -> Unit,
    modifier: Modifier = Modifier
) {
    val isSuper = currentAdmin.role == AdminRoleType.SUPER_ADMIN.wire
    var editingAdmin by remember { mutableStateOf<Pair<AdminUser, Boolean>?>(null) }
    var deleteTarget by remember { mutableStateOf<AdminUser?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AdminSectionHeader(
                title = "Super Admin Command Console",
                subtitle = "Create, promote, suspend & remove administrators (server-verified)",
                actionLabel = if (isSuper) "Invite Admin" else null,
                actionIcon = if (isSuper) Icons.Default.Add else null,
                onActionClick = if (isSuper) {
                    {
                        editingAdmin = AdminUser(
                            role = AdminRoleType.ADMIN.wire,
                            status = "invited",
                            permissions = listOf(AdminPermission.VIEW_DASHBOARD.key)
                        ) to true
                    }
                } else null
            )
        }

        if (!isSuper) {
            item {
                EnterpriseCard(borderColor = RoseError) {
                    Text(
                        text = "Super Admin Privileges Required: Your role is '${currentAdmin.role}'. Write actions in /admins are blocked by Firestore Security Rules.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = RoseError
                    )
                }
            }
        } else {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onNavigate(AdminModule.ROLES_PERMISSIONS) }) { Text("RBAC Matrix") }
                    OutlinedButton(onClick = { onNavigate(AdminModule.SYSTEM_HEALTH) }) { Text("Emergency Switches") }
                    OutlinedButton(onClick = { onNavigate(AdminModule.AUDIT_LOGS) }) { Text("Audit Logs") }
                }
            }
        }

        items(admins, key = { it.id }) { adm ->
            EnterpriseCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(adm.displayName, style = MaterialTheme.typography.titleMedium)
                        Text(adm.email, style = MaterialTheme.typography.bodySmall, color = ElectricCyan)
                        Text("UID: ${adm.uid} • Role: ${adm.role} • ${adm.permissions.size} perms", style = MaterialTheme.typography.labelSmall)
                    }
                    StatusBadge(adm.status)
                }
                if (isSuper) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { editingAdmin = adm to false }) { Text("Edit Role & Perms") }
                        if (adm.id != currentAdmin.uid) {
                            OutlinedButton(onClick = {
                                val next = if (adm.status == "active") "suspended" else "active"
                                onSaveAdmin(adm.copy(status = next), false)
                            }) {
                                Text(if (adm.status == "active") "Suspend" else "Activate")
                            }
                            IconButton(onClick = { deleteTarget = adm }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Remove Admin", tint = RoseError)
                            }
                        }
                    }
                }
            }
        }
    }

    editingAdmin?.let { (admin, isNew) ->
        var uid by remember(admin) { mutableStateOf(admin.uid) }
        var email by remember(admin) { mutableStateOf(admin.email) }
        var name by remember(admin) { mutableStateOf(admin.displayName) }
        var role by remember(admin) { mutableStateOf(admin.role) }
        var status by remember(admin) { mutableStateOf(admin.status) }
        var perms by remember(admin) { mutableStateOf(admin.permissions.toSet()) }

        AlertDialog(
            onDismissRequest = { editingAdmin = null },
            title = { Text(if (isNew) "Provision Administrator" else "Edit Administrator") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isNew) {
                        OutlinedTextField(value = uid, onValueChange = { uid = it }, label = { Text("Firebase Auth UID (optional if inviting)") }, singleLine = true)
                    }
                    OutlinedTextField(value = email, onValueChange = { email = it }, enabled = isNew, label = { Text("Google Email *") }, singleLine = true)
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Display Name *") }, singleLine = true)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(AdminRoleType.entries) { r ->
                            FilterChip(selected = role == r.wire, onClick = { role = r.wire }, label = { Text(r.label) })
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("active", "invited", "suspended", "locked")) { st ->
                            FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                        }
                    }
                    Text("Permissions", style = MaterialTheme.typography.labelLarge)
                    AdminPermission.entries.forEach { perm ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = perm.key in perms,
                                onCheckedChange = { c -> perms = if (c) perms + perm.key else perms - perm.key }
                            )
                            Text(perm.label, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = {
                Button(enabled = email.isNotBlank() && name.isNotBlank(), onClick = {
                    onSaveAdmin(
                        admin.copy(
                            id = if (isNew) uid.trim() else admin.id,
                            uid = if (isNew) uid.trim() else admin.uid,
                            email = email.trim(),
                            displayName = name.trim(),
                            role = role,
                            status = status,
                            permissions = perms.toList()
                        ),
                        isNew
                    )
                    editingAdmin = null
                }) { Text("Save Admin") }
            },
            dismissButton = { TextButton(onClick = { editingAdmin = null }) { Text("Cancel") } }
        )
    }

    deleteTarget?.let { target ->
        MultiStepCriticalDialog(
            title = "Remove Administrator Account",
            warningMessage = "Permanently revoke '${target.email}' from /admins/${target.id}?",
            confirmLabel = "Revoke Access",
            onConfirm = {
                onDeleteAdmin(target.id)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
fun AdminProfileScreen(
    currentAdmin: AdminUser,
    prefs: AdminLocalPreferences,
    auditLogs: List<AuditLog>,
    onUpdateOwnProfile: (String, Boolean) -> Unit,
    onUpdatePrefs: (Boolean, String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var displayName by remember(currentAdmin) { mutableStateOf(currentAdmin.displayName) }
    var twoFactor by remember(currentAdmin) { mutableStateOf(currentAdmin.twoFactorEnabled) }
    var compact by remember(prefs) { mutableStateOf(prefs.compactMode) }
    var lang by remember(prefs) { mutableStateOf(prefs.preferredLanguage) }
    var alerts by remember(prefs) { mutableStateOf(prefs.alertsEnabled) }

    val myLogs = remember(auditLogs, currentAdmin) {
        auditLogs.filter { it.adminUid == currentAdmin.uid }.take(10)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AdminSectionHeader(
                title = "Admin Profile & Preferences",
                subtitle = "${currentAdmin.email} • UID ${currentAdmin.uid}"
            )
        }

        item {
            EnterpriseCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(currentAdmin.displayName, style = MaterialTheme.typography.titleMedium)
                        Text("Role: ${currentAdmin.role} • ${currentAdmin.permissions.size} active permissions", style = MaterialTheme.typography.bodySmall, color = ElectricCyan)
                    }
                    StatusBadge(currentAdmin.status)
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(value = displayName, onValueChange = { displayName = it }, label = { Text("Display Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("2FA Verified Status")
                    Switch(checked = twoFactor, onCheckedChange = { twoFactor = it })
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    enabled = displayName.isNotBlank(),
                    onClick = { onUpdateOwnProfile(displayName.trim(), twoFactor) }
                ) { Text("Update Profile") }
            }
        }

        item {
            EnterpriseCard {
                Text("Device Interface Preferences", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Compact List Density")
                    Switch(checked = compact, onCheckedChange = { compact = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("System Alert Banners")
                    Switch(checked = alerts, onCheckedChange = { alerts = it })
                }
                OutlinedTextField(value = lang, onValueChange = { lang = it }, label = { Text("Console Language") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { onUpdatePrefs(compact, lang.ifBlank { "English" }, alerts) }) {
                    Text("Save Device Preferences")
                }
            }
        }

        item {
            EnterpriseCard(borderColor = RoseError.copy(alpha = 0.5f)) {
                Button(
                    onClick = { performSignOut(credentialManager, scope) },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseError),
                    modifier = Modifier.fillMaxWidth().testTag("profile_sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Secure Sign Out")
                }
            }
        }

        item { Text("Your Recent Audit Actions (${myLogs.size})", style = MaterialTheme.typography.titleMedium) }
        items(myLogs, key = { it.id }) { l ->
            EnterpriseCard {
                Text(l.action, style = MaterialTheme.typography.labelLarge, color = VioletPrimary)
                Text("${l.targetCollection}/${l.targetId} ${l.newSummary}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun AdminTasksScreen(
    tasks: List<ManagedRecord>,
    reports: List<ModerationReport>,
    movieRequests: List<ManagedRecord>,
    streams: List<StreamSource>,
    currentAdminUid: String,
    onSaveTask: (ManagedRecord) -> Unit,
    onDeleteTask: (String, String) -> Unit,
    onNavigate: (AdminModule) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreate by remember { mutableStateOf(false) }

    val openReports = reports.count { it.status == "open" }
    val pendingRequests = movieRequests.count { it.status == "pending" }
    val brokenStreams = streams.count { it.healthStatus == "broken" }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AdminSectionHeader(
                title = "Tasks, Approvals & Alerts",
                subtitle = "Pending approvals, system alerts center & administrator task queue",
                actionLabel = "Add Task",
                actionIcon = Icons.Default.Add,
                onActionClick = { showCreate = true }
            )
        }

        item {
            EnterpriseCard(borderColor = if (brokenStreams > 0 || openReports > 0) AmberWarning else EmeraldSuccess) {
                Text("System Alerts & Approval Queue", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Text("• Open Moderation Reports: $openReports", style = MaterialTheme.typography.bodySmall)
                Text("• Pending Movie Requests: $pendingRequests", style = MaterialTheme.typography.bodySmall)
                Text("• Broken Stream Sources: $brokenStreams", style = MaterialTheme.typography.bodySmall, color = if (brokenStreams > 0) RoseError else EmeraldSuccess)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onNavigate(AdminModule.REPORTS) }) { Text("Reports") }
                    OutlinedButton(onClick = { onNavigate(AdminModule.MOVIE_REQUESTS) }) { Text("Requests") }
                    OutlinedButton(onClick = { onNavigate(AdminModule.STREAMING) }) { Text("Streams") }
                }
            }
        }

        if (tasks.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Admin Tasks Queued",
                    description = "Create operational tasks or approval checklists in /admin_tasks.",
                    icon = Icons.Default.TaskAlt
                )
            }
        } else {
            items(tasks, key = { it.id }) { task ->
                EnterpriseCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(task.title, style = MaterialTheme.typography.titleSmall)
                            Text(task.subtitle, style = MaterialTheme.typography.bodySmall)
                        }
                        StatusBadge(task.status)
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (task.status != "completed") {
                            OutlinedButton(onClick = { onSaveTask(task.copy(status = "completed")) }) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Complete")
                            }
                        }
                        IconButton(onClick = { onDeleteTask(task.id, task.title) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = RoseError)
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        var title by remember { mutableStateOf("") }
        var detail by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Create Admin Task") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Task Title *") }, singleLine = true)
                    OutlinedTextField(value = detail, onValueChange = { detail = it }, label = { Text("Instructions / Assignee") }, minLines = 2)
                }
            },
            confirmButton = {
                Button(enabled = title.isNotBlank(), onClick = {
                    onSaveTask(
                        ManagedRecord(
                            kind = "admin_task",
                            title = title.trim(),
                            subtitle = detail.trim(),
                            status = "pending",
                            payload = mapOf("assignee" to currentAdminUid)
                        )
                    )
                    showCreate = false
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun GlobalSearchDialog(
    movies: List<Movie>,
    series: List<SeriesItem>,
    anime: List<AnimeItem>,
    users: List<EndUserRecord>,
    reports: List<ModerationReport>,
    onSelectModule: (AdminModule) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val matchingModules = remember(query) {
        AdminModule.entries.filter {
            query.isBlank() || it.title.contains(query, true) || it.group.title.contains(query, true)
        }.take(8)
    }
    val matchingMovies = remember(query, movies) {
        if (query.isBlank()) emptyList() else movies.filter { it.title.contains(query, true) }.take(4)
    }
    val matchingSeries = remember(query, series) {
        if (query.isBlank()) emptyList() else series.filter { it.title.contains(query, true) }.take(3)
    }
    val matchingUsers = remember(query, users) {
        if (query.isBlank()) emptyList() else users.filter { it.displayName.contains(query, true) || it.email.contains(query, true) }.take(3)
    }
    val matchingReports = remember(query, reports) {
        if (query.isBlank()) emptyList() else reports.filter { it.reason.contains(query, true) || it.targetTitle.contains(query, true) }.take(3)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Global Command Search") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Jump to module, movie, user, report…") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("global_command_search_input")
                )
                Text("Modules", style = MaterialTheme.typography.labelLarge, color = VioletPrimary)
                matchingModules.forEach { mod ->
                    TextButton(onClick = { onSelectModule(mod); onDismiss() }) {
                        Text("${mod.title} • ${mod.group.title}")
                    }
                }
                if (matchingMovies.isNotEmpty()) {
                    Text("Movies (${anime.size} anime in catalog)", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                    matchingMovies.forEach { m ->
                        TextButton(onClick = { onSelectModule(AdminModule.MOVIES); onDismiss() }) {
                            Text("Movie: ${m.title} (${m.releaseYear})")
                        }
                    }
                }
                if (matchingSeries.isNotEmpty()) {
                    Text("Series", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                    matchingSeries.forEach { s ->
                        TextButton(onClick = { onSelectModule(AdminModule.SERIES); onDismiss() }) {
                            Text("Series: ${s.title}")
                        }
                    }
                }
                if (matchingUsers.isNotEmpty()) {
                    Text("Users", style = MaterialTheme.typography.labelLarge, color = EmeraldSuccess)
                    matchingUsers.forEach { u ->
                        TextButton(onClick = { onSelectModule(AdminModule.USERS); onDismiss() }) {
                            Text("User: ${u.displayName} (${u.email})")
                        }
                    }
                }
                if (matchingReports.isNotEmpty()) {
                    Text("Reports", style = MaterialTheme.typography.labelLarge, color = AmberWarning)
                    matchingReports.forEach { r ->
                        TextButton(onClick = { onSelectModule(AdminModule.REPORTS); onDismiss() }) {
                            Text("Report: ${r.targetTitle.ifBlank { r.targetId }}")
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
