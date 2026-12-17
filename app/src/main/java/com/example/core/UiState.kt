package com.example.core

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class NavigationGroup(val title: String) {
    COMMAND("Command & Intelligence"),
    CATALOG("Catalog & Streaming"),
    COMMUNITY("Users & Community"),
    DISCOVERY("Discovery & Growth"),
    PLATFORM("Platform & Ops"),
    GOVERNANCE("Governance & Security")
}

enum class AdminModule(
    val route: String,
    val title: String,
    val group: NavigationGroup,
    val requiredPermission: String? = null
) {
    // Group 1: Command & Intelligence
    DASHBOARD("dashboard", "Dashboard", NavigationGroup.COMMAND, "view_dashboard"),
    ANALYTICS("analytics", "Analytics", NavigationGroup.COMMAND, "view_analytics"),
    AI_ASSISTANT("ai_assistant", "AI Admin Assistant", NavigationGroup.COMMAND, "view_dashboard"),
    ADMIN_TASKS("admin_tasks", "Tasks & Approvals", NavigationGroup.COMMAND, "view_dashboard"),

    // Group 2: Catalog & Streaming
    MOVIES("movies", "Movies", NavigationGroup.CATALOG, "manage_movies"),
    SERIES("series", "Series", NavigationGroup.CATALOG, "manage_series"),
    ANIME("anime", "Anime", NavigationGroup.CATALOG, "manage_anime"),
    STREAMING("streaming", "Streaming Control", NavigationGroup.CATALOG, "manage_streaming"),
    CONTENT_QUALITY("content_quality", "Content Quality", NavigationGroup.CATALOG, "manage_movies"),

    // Group 3: Users & Community
    USERS("users", "Users", NavigationGroup.COMMUNITY, "manage_users"),
    COMMUNITY("community", "Community & Comments", NavigationGroup.COMMUNITY, "manage_posts"),
    COMMUNITY_ENGAGEMENT("community_engagement", "Community Engagement", NavigationGroup.COMMUNITY, "manage_posts"),
    REPORTS("reports", "Reports", NavigationGroup.COMMUNITY, "manage_reports"),
    MOVIE_REQUESTS("movie_requests", "Movie Requests", NavigationGroup.COMMUNITY, "manage_movies"),

    // Group 4: Discovery & Growth
    HOMEPAGE("homepage", "Homepage Layout", NavigationGroup.DISCOVERY, "manage_settings"),
    CATEGORIES("categories", "Categories & Search", NavigationGroup.DISCOVERY, "manage_movies"),
    NOTIFICATIONS("notifications", "Notifications", NavigationGroup.DISCOVERY, "manage_notifications"),
    ADVERTISEMENTS("advertisements", "Advertisements", NavigationGroup.DISCOVERY, "manage_settings"),
    MARKETING("marketing", "Marketing & Growth", NavigationGroup.DISCOVERY, "manage_settings"),
    SUPPORT("support", "Support & FAQs", NavigationGroup.DISCOVERY, "manage_reports"),

    // Group 5: Platform & Ops
    APP_SETTINGS("app_settings", "App Settings", NavigationGroup.PLATFORM, "manage_settings"),
    VERSION_CONTROL("version_control", "Version Control", NavigationGroup.PLATFORM, "manage_settings"),
    DOWNLOADS("downloads", "Downloads", NavigationGroup.PLATFORM, "manage_settings"),
    DATABASE("database", "Database Manager", NavigationGroup.PLATFORM, "manage_database"),
    API_MANAGEMENT("api_management", "API Management", NavigationGroup.PLATFORM, "manage_settings"),
    STORAGE("storage", "Storage Manager", NavigationGroup.PLATFORM, "manage_database"),
    AUTOMATION("automation", "Automation Center", NavigationGroup.PLATFORM, "manage_settings"),
    PERFORMANCE("performance", "Cache & Performance", NavigationGroup.PLATFORM, "manage_settings"),

    // Group 6: Governance & Security
    SECURITY("security", "Security Center", NavigationGroup.GOVERNANCE, "manage_security"),
    ROLES_PERMISSIONS("roles_permissions", "Roles & Permissions", NavigationGroup.GOVERNANCE, "manage_admins"),
    AUDIT_LOGS("audit_logs", "Audit Logs", NavigationGroup.GOVERNANCE, "manage_security"),
    LEGAL("legal", "Legal & Compliance", NavigationGroup.GOVERNANCE, "manage_settings"),
    SYSTEM_HEALTH("system_health", "System Health & Control", NavigationGroup.GOVERNANCE, "manage_security"),
    SUPER_ADMIN("super_admin", "Super Admin Control", NavigationGroup.GOVERNANCE, "manage_admins"),
    ADMIN_PROFILE("admin_profile", "Admin Profile", NavigationGroup.GOVERNANCE, null)
}

enum class DateRangeFilter(val label: String, val days: Int) {
    TODAY("Today", 1),
    LAST_7("7 Days", 7),
    LAST_30("30 Days", 30),
    LAST_90("90 Days", 90),
    CUSTOM("Custom", 365)
}
