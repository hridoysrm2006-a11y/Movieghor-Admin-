package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.AdminModule
import com.example.core.NavigationGroup
import com.example.core.UiState
import com.example.domain.model.AdminRoleType
import com.example.domain.model.AdminUser
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.DeepCharcoal
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.VioletPrimary
import com.example.ui.viewmodel.AdminSessionViewModel
import com.example.ui.viewmodel.CatalogViewModel
import com.example.ui.viewmodel.CommunityUsersViewModel
import com.example.ui.viewmodel.OperationsViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminShell(
    currentAdmin: AdminUser,
    sessionVM: AdminSessionViewModel,
    catalogVM: CatalogViewModel,
    communityUsersVM: CommunityUsersViewModel,
    opsVM: OperationsViewModel,
    modifier: Modifier = Modifier
) {
    var currentModule by remember { mutableStateOf(AdminModule.DASHBOARD) }
    var showGlobalSearch by remember { mutableStateOf(false) }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    // Collect shared live states
    val prefs by sessionVM.localPreferences.collectAsStateWithLifecycle()
    val allAdminsState by sessionVM.allAdminsState.collectAsStateWithLifecycle()
    val rolesState by sessionVM.rolesState.collectAsStateWithLifecycle()
    val auditLogsState by sessionVM.auditLogsState.collectAsStateWithLifecycle()

    val moviesState by catalogVM.moviesState.collectAsStateWithLifecycle()
    val seriesState by catalogVM.seriesState.collectAsStateWithLifecycle()
    val seasonsState by catalogVM.seasonsState.collectAsStateWithLifecycle()
    val episodesState by catalogVM.episodesState.collectAsStateWithLifecycle()
    val animeState by catalogVM.animeState.collectAsStateWithLifecycle()
    val streamsState by catalogVM.streamsState.collectAsStateWithLifecycle()
    val movieExportJson by catalogVM.exportedJson.collectAsStateWithLifecycle()
    val lastStreamCheck by catalogVM.streamCheckResult.collectAsStateWithLifecycle()

    val usersState by communityUsersVM.usersState.collectAsStateWithLifecycle()
    val postsState by communityUsersVM.postsState.collectAsStateWithLifecycle()
    val commentsState by communityUsersVM.commentsState.collectAsStateWithLifecycle()
    val reportsState by communityUsersVM.reportsState.collectAsStateWithLifecycle()

    val homepageState by opsVM.homepageSectionsState.collectAsStateWithLifecycle()
    val categoriesState by opsVM.categoriesState.collectAsStateWithLifecycle()
    val notificationsState by opsVM.notificationsState.collectAsStateWithLifecycle()
    val requestsState by opsVM.movieRequestsState.collectAsStateWithLifecycle()
    val supportState by opsVM.supportTicketsState.collectAsStateWithLifecycle()
    val analyticsEventsState by opsVM.analyticsEventsState.collectAsStateWithLifecycle()
    val appConfigState by opsVM.appConfigState.collectAsStateWithLifecycle()
    val adminTasksState by opsVM.adminTasksState.collectAsStateWithLifecycle()
    val dbCountsState by opsVM.dbCountsState.collectAsStateWithLifecycle()
    val exportedColJson by opsVM.exportedCollectionJson.collectAsStateWithLifecycle()
    val apiPingResult by opsVM.apiPingResult.collectAsStateWithLifecycle()
    val chatMessages by opsVM.chatMessages.collectAsStateWithLifecycle()
    val chatState by opsVM.chatState.collectAsStateWithLifecycle()
    val insightsState by opsVM.insightsState.collectAsStateWithLifecycle()

    val sessionMsg by sessionVM.actionMessage.collectAsStateWithLifecycle()
    val catalogMsg by catalogVM.feedback.collectAsStateWithLifecycle()
    val communityMsg by communityUsersVM.feedback.collectAsStateWithLifecycle()
    val opsMsg by opsVM.feedback.collectAsStateWithLifecycle()

    LaunchedEffect(sessionMsg) {
        sessionMsg?.let {
            snackbarHostState.showSnackbar(it)
            sessionVM.clearActionMessage()
        }
    }
    LaunchedEffect(catalogMsg) {
        catalogMsg?.let {
            snackbarHostState.showSnackbar(it)
            catalogVM.clearFeedback()
        }
    }
    LaunchedEffect(communityMsg) {
        communityMsg?.let {
            snackbarHostState.showSnackbar(it)
            communityUsersVM.clearFeedback()
        }
    }
    LaunchedEffect(opsMsg) {
        opsMsg?.let {
            snackbarHostState.showSnackbar(it)
            opsVM.clearFeedback()
        }
    }

    BackHandler(enabled = currentModule != AdminModule.DASHBOARD) {
        currentModule = AdminModule.DASHBOARD
    }

    val movies = (moviesState as? UiState.Success)?.data ?: emptyList()
    val series = (seriesState as? UiState.Success)?.data ?: emptyList()
    val episodes = (episodesState as? UiState.Success)?.data ?: emptyList()
    val anime = (animeState as? UiState.Success)?.data ?: emptyList()
    val streams = (streamsState as? UiState.Success)?.data ?: emptyList()
    val users = (usersState as? UiState.Success)?.data ?: emptyList()
    val posts = (postsState as? UiState.Success)?.data ?: emptyList()
    val comments = (commentsState as? UiState.Success)?.data ?: emptyList()
    val reports = (reportsState as? UiState.Success)?.data ?: emptyList()
    val admins = (allAdminsState as? UiState.Success)?.data ?: emptyList()
    val roles = (rolesState as? UiState.Success)?.data ?: emptyList()
    val auditLogs = (auditLogsState as? UiState.Success)?.data ?: emptyList()
    val appConfigRecords = (appConfigState as? UiState.Success)?.data ?: emptyList()
    val analyticsEvents = (analyticsEventsState as? UiState.Success)?.data ?: emptyList()
    val movieRequests = (requestsState as? UiState.Success)?.data ?: emptyList()
    val adminTasks = (adminTasksState as? UiState.Success)?.data ?: emptyList()

    val alertBadgeCount = reports.count { it.status == "open" } +
        adminTasks.count { it.status == "pending" } +
        streams.count { it.healthStatus == "broken" }

    val isSuperAdmin = currentAdmin.role == AdminRoleType.SUPER_ADMIN.wire

    val expandedGroups = remember {
        mutableStateMapOf(
            NavigationGroup.COMMAND to true,
            NavigationGroup.CATALOG to true,
            NavigationGroup.COMMUNITY to false,
            NavigationGroup.DISCOVERY to false,
            NavigationGroup.PLATFORM to false,
            NavigationGroup.GOVERNANCE to false
        )
    }

    val drawerContent: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AdminPanelSettings,
                    contentDescription = "MovieGhor Admin",
                    tint = VioletPrimary,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("MOVIEGHOR ADMIN", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = currentAdmin.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            StatusBadge(
                label = currentAdmin.role,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = GlassBorder)
            Spacer(Modifier.height(8.dp))

            NavigationGroup.entries.forEach { group ->
                val isExpanded = expandedGroups[group] ?: false
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expandedGroups[group] = !isExpanded }
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = group.title.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = VioletPrimary
                    )
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (isExpanded) "Collapse ${group.title}" else "Expand ${group.title}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                if (isExpanded) {
                    AdminModule.entries.filter { it.group == group }.forEach { module ->
                        val allowed = currentAdmin.hasPermission(module.requiredPermission)
                        NavigationDrawerItem(
                            selected = currentModule == module,
                            onClick = {
                                currentModule = module
                                scope.launch { drawerState.close() }
                            },
                            label = {
                                Text(
                                    text = if (allowed) module.title else "${module.title} (Restricted)",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = VioletPrimary.copy(alpha = 0.22f),
                                selectedTextColor = MaterialTheme.colorScheme.onBackground,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier
                                .padding(vertical = 2.dp)
                                .testTag("nav_${module.route}")
                        )
                    }
                }
            }
        }
    }

    val platformSnapshot = remember(movies, series, anime, users, reports, streams) {
        "Movies=${movies.size} (published=${movies.count { it.status == "published" }}), " +
            "Series=${series.size}, Episodes=${episodes.size}, Anime=${anime.size}, " +
            "Users=${users.size} (active=${users.count { it.accountStatus == "active" }}), " +
            "OpenReports=${reports.count { it.status == "open" }}, " +
            "Streams=${streams.size} (broken=${streams.count { it.healthStatus == "broken" }})."
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val usePermanentDrawer = maxWidth >= 900.dp

        val mainScaffold: @Composable () -> Unit = {
            Scaffold(
                containerColor = ObsidianBlack,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = DeepCharcoal,
                            titleContentColor = MaterialTheme.colorScheme.onBackground
                        ),
                        navigationIcon = {
                            if (!usePermanentDrawer) {
                                IconButton(
                                    onClick = { scope.launch { drawerState.open() } },
                                    modifier = Modifier.testTag("open_drawer_button")
                                ) {
                                    Icon(Icons.Default.Menu, contentDescription = "Open Navigation Menu")
                                }
                            }
                        },
                        title = {
                            Column {
                                Text(
                                    text = currentModule.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = currentModule.group.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricCyan,
                                    maxLines = 1
                                )
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { showGlobalSearch = true },
                                modifier = Modifier.testTag("global_search_button")
                            ) {
                                Icon(Icons.Default.Search, contentDescription = "Global Command Search")
                            }
                            IconButton(
                                onClick = { currentModule = AdminModule.ADMIN_TASKS },
                                modifier = Modifier.testTag("alerts_tasks_button")
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (alertBadgeCount > 0) {
                                            Badge { Text(alertBadgeCount.toString()) }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Default.Notifications, contentDescription = "Tasks and Alerts")
                                }
                            }
                            IconButton(
                                onClick = { currentModule = AdminModule.ADMIN_PROFILE },
                                modifier = Modifier.testTag("admin_profile_button")
                            ) {
                                Icon(Icons.Default.AccountCircle, contentDescription = "Admin Profile")
                            }
                        }
                    )
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (!currentAdmin.hasPermission(currentModule.requiredPermission)) {
                        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            EmptyStateCard(
                                title = "Permission Required",
                                description = "Your role '${currentAdmin.role}' does not include '${currentModule.requiredPermission}'. Request access from a Super Admin.",
                                actionLabel = "Return to Dashboard",
                                onAction = { currentModule = AdminModule.DASHBOARD }
                            )
                        }
                    } else {
                        when (currentModule) {
                            AdminModule.DASHBOARD -> DashboardScreen(
                                movies = movies,
                                series = series,
                                episodes = episodes,
                                anime = anime,
                                users = users,
                                posts = posts,
                                comments = comments,
                                reports = reports,
                                streams = streams,
                                auditLogs = auditLogs,
                                analyticsEvents = analyticsEvents,
                                prefs = prefs,
                                onUpdateWidgets = sessionVM::updateWidgetVisibility,
                                onNavigate = { currentModule = it }
                            )
                            AdminModule.ANALYTICS -> AnalyticsScreen(
                                movies = movies,
                                series = series,
                                anime = anime,
                                users = users,
                                posts = posts,
                                streams = streams,
                                analyticsEvents = analyticsEvents,
                                onLogEvent = { opsVM.saveManagedRecord("analytics_events", it) }
                            )
                            AdminModule.AI_ASSISTANT -> AiAssistantScreen(
                                messages = chatMessages,
                                chatState = chatState,
                                insightsState = insightsState,
                                platformSnapshotText = platformSnapshot,
                                onSendPrompt = { prompt -> opsVM.sendAiPrompt(prompt, platformSnapshot) },
                                onGenerateInsights = { opsVM.generateSmartInsights(platformSnapshot) }
                            )
                            AdminModule.ADMIN_TASKS -> AdminTasksScreen(
                                tasks = adminTasks,
                                reports = reports,
                                movieRequests = movieRequests,
                                streams = streams,
                                currentAdminUid = currentAdmin.uid,
                                onSaveTask = { opsVM.saveManagedRecord("admin_tasks", it) },
                                onDeleteTask = { id, label -> opsVM.deleteManagedRecord("admin_tasks", id, label) },
                                onNavigate = { currentModule = it }
                            )
                            AdminModule.MOVIES -> MoviesScreen(
                                moviesState = moviesState,
                                exportedJson = movieExportJson,
                                onSaveMovie = catalogVM::saveMovie,
                                onUpdateStatus = catalogVM::updateMovieStatus,
                                onBulkUpdate = catalogVM::bulkUpdateMovies,
                                onImportJson = catalogVM::importMoviesJson,
                                onExportMovies = catalogVM::exportMovies,
                                onClearExport = catalogVM::clearExport,
                                onDeletePermanent = catalogVM::deleteMoviePermanently
                            )
                            AdminModule.SERIES -> SeriesScreen(
                                seriesState = seriesState,
                                seasonsState = seasonsState,
                                episodesState = episodesState,
                                onSaveSeries = catalogVM::saveSeries,
                                onSaveSeason = catalogVM::saveSeason,
                                onSaveEpisode = catalogVM::saveEpisode,
                                onDeleteDoc = catalogVM::deleteCatalogDoc
                            )
                            AdminModule.ANIME -> AnimeScreen(
                                animeState = animeState,
                                onSaveAnime = catalogVM::saveAnime,
                                onDeleteAnime = { id -> catalogVM.deleteCatalogDoc("anime", id) }
                            )
                            AdminModule.STREAMING -> StreamingScreen(
                                streamsState = streamsState,
                                lastCheck = lastStreamCheck,
                                onSaveSource = catalogVM::saveStreamSource,
                                onDeleteSource = catalogVM::deleteStreamSource,
                                onCheckHealth = catalogVM::checkStreamHealth
                            )
                            AdminModule.CONTENT_QUALITY -> ContentQualityScreen(
                                movies = movies,
                                series = series,
                                episodes = episodes,
                                anime = anime,
                                streams = streams,
                                issues = catalogVM.computeQualityIssues(movies, series, episodes, anime, streams)
                            )
                            AdminModule.USERS -> UsersScreen(
                                usersState = usersState,
                                onSaveUser = communityUsersVM::saveUser,
                                onUserAction = communityUsersVM::performUserAction,
                                onDeleteUser = communityUsersVM::deleteUser
                            )
                            AdminModule.COMMUNITY -> CommunityScreen(
                                postsState = postsState,
                                commentsState = commentsState,
                                configRecords = appConfigRecords,
                                onSavePost = communityUsersVM::savePost,
                                onModerateComment = communityUsersVM::moderateComment,
                                onSaveModerationConfig = { opsVM.saveManagedRecord("app_config", it) }
                            )
                            AdminModule.COMMUNITY_ENGAGEMENT -> CommunityEngagementScreen(
                                recordsState = homepageState,
                                onSaveRecord = { opsVM.saveManagedRecord("homepage_config", it) },
                                onDeleteRecord = { id -> opsVM.deleteManagedRecord("homepage_config", id, "ENGAGEMENT") }
                            )
                            AdminModule.REPORTS -> ReportsScreen(
                                reportsState = reportsState,
                                onSaveReport = communityUsersVM::saveReport
                            )
                            AdminModule.MOVIE_REQUESTS -> MovieRequestsScreen(
                                requestsState = requestsState,
                                onSaveRequest = { opsVM.saveManagedRecord("movie_requests", it) },
                                onDeleteRequest = { id -> opsVM.deleteManagedRecord("movie_requests", id, "REQUEST") }
                            )
                            AdminModule.HOMEPAGE -> HomepageConfigScreen(
                                sections = (homepageState as? UiState.Success)?.data ?: emptyList(),
                                onSaveSection = { opsVM.saveManagedRecord("homepage_config", it) },
                                onDeleteSection = { id, label -> opsVM.deleteManagedRecord("homepage_config", id, label) },
                                onSwapOrder = { a, b -> opsVM.swapOrder("homepage_config", a, b) }
                            )
                            AdminModule.CATEGORIES -> CategoriesAndSearchScreen(
                                records = (categoriesState as? UiState.Success)?.data ?: emptyList(),
                                onSaveRecord = { opsVM.saveManagedRecord("categories", it) },
                                onDeleteRecord = { id, label -> opsVM.deleteManagedRecord("categories", id, label) }
                            )
                            AdminModule.NOTIFICATIONS -> NotificationsScreen(
                                notifications = (notificationsState as? UiState.Success)?.data ?: emptyList(),
                                onSendNotification = { opsVM.saveManagedRecord("notifications", it) },
                                onDeleteNotification = { id, label -> opsVM.deleteManagedRecord("notifications", id, label) }
                            )
                            AdminModule.ADVERTISEMENTS -> AdvertisementsScreen(
                                appConfigRecords = appConfigRecords,
                                onSaveConfig = { opsVM.saveManagedRecord("app_config", it) },
                                onDeleteConfig = { id, label -> opsVM.deleteManagedRecord("app_config", id, label) }
                            )
                            AdminModule.MARKETING -> MarketingScreen(
                                appConfigRecords = appConfigRecords,
                                onSaveConfig = { opsVM.saveManagedRecord("app_config", it) },
                                onDeleteConfig = { id, label -> opsVM.deleteManagedRecord("app_config", id, label) }
                            )
                            AdminModule.SUPPORT -> SupportScreen(
                                records = (supportState as? UiState.Success)?.data ?: emptyList(),
                                currentAdminUid = currentAdmin.uid,
                                onSaveRecord = { opsVM.saveManagedRecord("support_tickets", it) },
                                onDeleteRecord = { id, label -> opsVM.deleteManagedRecord("support_tickets", id, label) }
                            )
                            AdminModule.APP_SETTINGS -> AppSettingsScreen(
                                appConfigRecords = appConfigRecords,
                                onSaveExplicitConfig = { id, rec -> opsVM.saveManagedRecord("app_config", rec, id) }
                            )
                            AdminModule.VERSION_CONTROL -> VersionControlScreen(
                                appConfigRecords = appConfigRecords,
                                onSaveExplicitConfig = { id, rec -> opsVM.saveManagedRecord("app_config", rec, id) }
                            )
                            AdminModule.DOWNLOADS -> DownloadsScreen(
                                movies = movies,
                                users = users,
                                appConfigRecords = appConfigRecords,
                                onSaveExplicitConfig = { id, rec -> opsVM.saveManagedRecord("app_config", rec, id) }
                            )
                            AdminModule.DATABASE -> DatabaseManagerScreen(
                                dbCountsState = dbCountsState,
                                exportedJson = exportedColJson,
                                movies = movies,
                                series = series,
                                episodes = episodes,
                                streams = streams,
                                appConfigRecords = appConfigRecords,
                                isSuperAdmin = isSuperAdmin,
                                onRefreshCounts = opsVM::refreshDatabaseCounts,
                                onExportCollection = opsVM::exportCollection,
                                onClearExport = opsVM::clearExport,
                                onSaveBackupRecord = { opsVM.saveManagedRecord("app_config", it) }
                            )
                            AdminModule.API_MANAGEMENT -> ApiManagementScreen(
                                appConfigRecords = appConfigRecords,
                                pingResult = apiPingResult,
                                onSaveConfig = { opsVM.saveManagedRecord("app_config", it) },
                                onDeleteConfig = { id, label -> opsVM.deleteManagedRecord("app_config", id, label) },
                                onTestEndpoint = opsVM::testEndpointConnection
                            )
                            AdminModule.STORAGE -> StorageManagerScreen(
                                movies = movies,
                                series = series,
                                anime = anime,
                                episodes = episodes,
                                appConfigRecords = appConfigRecords,
                                onSaveConfig = { opsVM.saveManagedRecord("app_config", it) },
                                onDeleteConfig = { id, label -> opsVM.deleteManagedRecord("app_config", id, label) }
                            )
                            AdminModule.AUTOMATION -> AutomationCenterScreen(
                                appConfigRecords = appConfigRecords,
                                onSaveConfig = { opsVM.saveManagedRecord("app_config", it) },
                                onDeleteConfig = { id, label -> opsVM.deleteManagedRecord("app_config", id, label) }
                            )
                            AdminModule.PERFORMANCE -> CachePerformanceScreen(
                                appConfigRecords = appConfigRecords,
                                analyticsEvents = analyticsEvents,
                                onSaveExplicitConfig = { id, rec -> opsVM.saveManagedRecord("app_config", rec, id) },
                                onClearImageCache = opsVM::clearAppImageCache
                            )
                            AdminModule.SECURITY -> SecurityCenterScreen(
                                admins = admins,
                                auditLogs = auditLogs,
                                appConfigRecords = appConfigRecords,
                                isSuperAdmin = isSuperAdmin,
                                onSaveExplicitConfig = { id, rec -> opsVM.saveManagedRecord("app_config", rec, id) }
                            )
                            AdminModule.ROLES_PERMISSIONS -> RolesPermissionsScreen(
                                roles = roles,
                                admins = admins,
                                isSuperAdmin = isSuperAdmin,
                                onSaveRole = sessionVM::saveRole,
                                onDeleteRole = sessionVM::deleteRole
                            )
                            AdminModule.AUDIT_LOGS -> AuditLogsScreen(auditLogs = auditLogs)
                            AdminModule.LEGAL -> LegalComplianceScreen(
                                appConfigRecords = appConfigRecords,
                                onSaveConfig = { opsVM.saveManagedRecord("app_config", it) },
                                onDeleteConfig = { id, label -> opsVM.deleteManagedRecord("app_config", id, label) }
                            )
                            AdminModule.SYSTEM_HEALTH -> SystemHealthScreen(
                                streams = streams,
                                reports = reports,
                                appConfigRecords = appConfigRecords,
                                apiPingResult = apiPingResult,
                                isSuperAdmin = isSuperAdmin,
                                onSaveExplicitConfig = { id, rec -> opsVM.saveManagedRecord("app_config", rec, id) }
                            )
                            AdminModule.SUPER_ADMIN -> SuperAdminControlScreen(
                                currentAdmin = currentAdmin,
                                admins = admins,
                                onSaveAdmin = sessionVM::saveAdmin,
                                onDeleteAdmin = sessionVM::deleteAdmin,
                                onNavigate = { currentModule = it }
                            )
                            AdminModule.ADMIN_PROFILE -> AdminProfileScreen(
                                currentAdmin = currentAdmin,
                                prefs = prefs,
                                auditLogs = auditLogs,
                                onUpdateOwnProfile = sessionVM::updateOwnProfile,
                                onUpdatePrefs = sessionVM::updateAdminPrefs
                            )
                        }
                    }
                }
            }
        }

        if (usePermanentDrawer) {
            PermanentNavigationDrawer(
                drawerContent = {
                    PermanentDrawerSheet(
                        drawerContainerColor = DeepCharcoal,
                        modifier = Modifier.width(290.dp)
                    ) { drawerContent() }
                },
                content = mainScaffold
            )
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = DeepCharcoal,
                        modifier = Modifier.width(300.dp)
                    ) { drawerContent() }
                },
                content = mainScaffold
            )
        }
    }

    if (showGlobalSearch) {
        GlobalSearchDialog(
            movies = movies,
            series = series,
            anime = anime,
            users = users,
            reports = reports,
            onSelectModule = { currentModule = it },
            onDismiss = { showGlobalSearch = false }
        )
    }
}
