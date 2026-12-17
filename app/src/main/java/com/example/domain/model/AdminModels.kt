package com.example.domain.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AdminRoleType(val wire: String, val label: String) {
    SUPER_ADMIN("super_admin", "Super Admin"),
    ADMIN("admin", "Admin"),
    CONTENT_MANAGER("content_manager", "Content Manager"),
    MODERATOR("moderator", "Moderator"),
    SUPPORT_MANAGER("support_manager", "Support Manager"),
    ANALYST("analyst", "Analyst"),
    CUSTOM("custom", "Custom Role");

    companion object {
        fun fromWire(value: String?): AdminRoleType =
            entries.firstOrNull { it.wire == value } ?: CUSTOM
    }
}

enum class AdminPermission(val key: String, val label: String, val group: String) {
    VIEW_DASHBOARD("view_dashboard", "View Dashboard", "Core"),
    MANAGE_MOVIES("manage_movies", "Manage Movies", "Catalog"),
    MANAGE_SERIES("manage_series", "Manage Series", "Catalog"),
    MANAGE_ANIME("manage_anime", "Manage Anime", "Catalog"),
    MANAGE_STREAMING("manage_streaming", "Manage Streaming", "Catalog"),
    MANAGE_USERS("manage_users", "Manage Users", "Community"),
    MANAGE_POSTS("manage_posts", "Manage Posts", "Community"),
    MANAGE_COMMENTS("manage_comments", "Manage Comments", "Community"),
    MANAGE_REPORTS("manage_reports", "Manage Reports", "Community"),
    MANAGE_NOTIFICATIONS("manage_notifications", "Manage Notifications", "Discovery"),
    VIEW_ANALYTICS("view_analytics", "View Analytics", "Analytics"),
    MANAGE_SETTINGS("manage_settings", "Manage Settings", "Platform"),
    MANAGE_DATABASE("manage_database", "Manage Database", "Platform"),
    MANAGE_ADMINS("manage_admins", "Manage Admins", "Governance"),
    MANAGE_SECURITY("manage_security", "Manage Security", "Governance")
}

@Keep
@IgnoreExtraProperties
data class AdminUser(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val avatarUrl: String = "",
    val role: String = AdminRoleType.ADMIN.wire,
    val customRoleName: String = "",
    val status: String = "active",
    val permissions: List<String> = emptyList(),
    val twoFactorEnabled: Boolean = false,
    @ServerTimestamp val lastLoginAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun hasPermission(permKey: String?): Boolean {
        if (permKey == null) return true
        if (role == AdminRoleType.SUPER_ADMIN.wire) return true
        return permissions.contains(permKey)
    }
}

@Keep
@IgnoreExtraProperties
data class AdminRole(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val permissions: List<String> = emptyList(),
    val readOnly: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val adminUid: String = "",
    val adminEmail: String = "",
    val action: String = "",
    val targetCollection: String = "",
    val targetId: String = "",
    val previousSummary: String = "",
    val newSummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Movie(
    @DocumentId val id: String = "",
    val title: String = "",
    val originalTitle: String = "",
    val description: String = "",
    val posterUrl: String = "",
    val backdropUrl: String = "",
    val thumbnailUrl: String = "",
    val releaseYear: Int = 2025,
    val runtimeMinutes: Int = 120,
    val genres: List<String> = emptyList(),
    val language: String = "English",
    val country: String = "USA",
    val director: String = "",
    val producer: String = "",
    val cast: List<String> = emptyList(),
    val imdbId: String = "",
    val tmdbId: String = "",
    val imdbRating: Double = 0.0,
    val ageRating: String = "PG-13",
    val contentWarning: String = "",
    val status: String = "draft",
    val featured: Boolean = false,
    val trending: Boolean = false,
    val recommended: Boolean = false,
    val popular: Boolean = false,
    val hidden: Boolean = false,
    val tags: List<String> = emptyList(),
    val relatedMovieIds: List<String> = emptyList(),
    val viewsCount: Long = 0L,
    val downloadsCount: Long = 0L,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SeriesItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val posterUrl: String = "",
    val backdropUrl: String = "",
    val trailerUrl: String = "",
    val releaseYear: Int = 2025,
    val genres: List<String> = emptyList(),
    val language: String = "English",
    val completionStatus: String = "ongoing",
    val autoNextEpisode: Boolean = true,
    val nextEpisodePreviewSeconds: Int = 15,
    val status: String = "draft",
    val viewsCount: Long = 0L,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SeasonItem(
    @DocumentId val id: String = "",
    val parentId: String = "",
    val seasonNumber: Int = 1,
    val title: String = "",
    val posterUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EpisodeItem(
    @DocumentId val id: String = "",
    val parentId: String = "",
    val seasonNumber: Int = 1,
    val episodeNumber: Int = 1,
    val title: String = "",
    val description: String = "",
    val thumbnailUrl: String = "",
    val runtimeMinutes: Int = 45,
    val releaseDate: String = "",
    val streamUrl: String = "",
    val status: String = "draft",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AnimeItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val posterUrl: String = "",
    val animeType: String = "series",
    val audioClassification: String = "subbed",
    val audioLanguages: List<String> = listOf("Japanese"),
    val subtitleLanguages: List<String> = listOf("English", "Bangla"),
    val genres: List<String> = emptyList(),
    val episodeCount: Int = 12,
    val watchedProgressTracking: Boolean = true,
    val completionStatus: String = "ongoing",
    val status: String = "draft",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StreamSource(
    @DocumentId val id: String = "",
    val contentId: String = "",
    val contentTitle: String = "",
    val label: String = "",
    val url: String = "",
    val protocol: String = "HLS",
    val qualities: List<String> = listOf("360p", "480p", "720p", "1080p"),
    val defaultQuality: String = "720p",
    val priority: Int = 1,
    val primarySource: Boolean = true,
    val available: Boolean = true,
    val healthStatus: String = "untested",
    val audioTracks: List<String> = listOf("Original"),
    val subtitleTracks: List<String> = listOf("English"),
    val drmEnabled: Boolean = false,
    val allowedRegions: List<String> = listOf("GLOBAL"),
    @ServerTimestamp val lastCheckedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EndUserRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val accountStatus: String = "active",
    val verified: Boolean = false,
    val forceLogoutAt: Timestamp? = null,
    val watchCount: Int = 0,
    val downloadCount: Int = 0,
    val savedCount: Int = 0,
    val reportsCount: Int = 0,
    val adminNotes: String = "",
    @ServerTimestamp val lastActiveAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunityPost(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val anonymous: Boolean = false,
    val title: String = "",
    val body: String = "",
    val moderationStatus: String = "pending",
    val pinned: Boolean = false,
    val featured: Boolean = false,
    val commentsLocked: Boolean = false,
    val reactionsDisabled: Boolean = false,
    val likesCount: Long = 0L,
    val careCount: Long = 0L,
    val loveCount: Long = 0L,
    val hahaCount: Long = 0L,
    val angryCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommentRecord(
    @DocumentId val id: String = "",
    val postId: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val body: String = "",
    val moderationStatus: String = "visible",
    val reportsCount: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ModerationReport(
    @DocumentId val id: String = "",
    val reportType: String = "movie",
    val targetId: String = "",
    val targetTitle: String = "",
    val reporterUid: String = "",
    val reason: String = "",
    val priority: String = "medium",
    val status: String = "open",
    val assignedModeratorUid: String = "",
    val investigationNotes: String = "",
    val resolutionSummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ManagedRecord(
    @DocumentId val id: String = "",
    val kind: String = "",
    val title: String = "",
    val subtitle: String = "",
    val status: String = "active",
    val orderIndex: Int = 0,
    val enabled: Boolean = true,
    val payload: Map<String, Any?> = emptyMap(),
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun str(key: String, default: String = ""): String =
        payload[key]?.toString() ?: default

    fun bool(key: String, default: Boolean = false): Boolean =
        (payload[key] as? Boolean) ?: default

    fun numLong(key: String, default: Long = 0L): Long =
        (payload[key] as? Number)?.toLong() ?: default

    fun numInt(key: String, default: Int = 0): Int =
        (payload[key] as? Number)?.toInt() ?: default
}
