package com.example

import com.example.core.AdminModule
import com.example.domain.model.AdminPermission
import com.example.domain.model.AdminRoleType
import com.example.domain.model.AdminUser
import com.example.domain.model.AnimeItem
import com.example.domain.model.Movie
import com.example.domain.model.SeriesItem
import com.example.domain.model.StreamSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdminCoreUnitTest {

    @Test
    fun `super admin bypasses granular permission checks while regular admin is restricted`() {
        val superAdmin = AdminUser(
            uid = "su1",
            email = "owner@movieghor.app",
            role = AdminRoleType.SUPER_ADMIN.wire,
            permissions = emptyList()
        )
        assertTrue(superAdmin.hasPermission(AdminPermission.MANAGE_ADMINS.key))
        assertTrue(superAdmin.hasPermission(AdminPermission.MANAGE_DATABASE.key))

        val moderator = AdminUser(
            uid = "mod1",
            email = "mod@movieghor.app",
            role = AdminRoleType.MODERATOR.wire,
            permissions = listOf(AdminPermission.VIEW_DASHBOARD.key, AdminPermission.MANAGE_REPORTS.key)
        )
        assertTrue(moderator.hasPermission(AdminPermission.MANAGE_REPORTS.key))
        assertFalse(moderator.hasPermission(AdminPermission.MANAGE_ADMINS.key))
        assertFalse(moderator.hasPermission(AdminPermission.MANAGE_DATABASE.key))
        assertTrue(moderator.hasPermission(null))
    }

    @Test
    fun `all 35 admin modules have unique routes and belong to 6 navigation groups`() {
        assertEquals(35, AdminModule.entries.size)
        assertEquals(35, AdminModule.entries.map { it.route }.toSet().size)
        assertEquals(6, AdminModule.entries.map { it.group }.toSet().size)
    }

    @Test
    fun `catalog domain model defaults remain safe for firestore serialization`() {
        val movie = Movie(title = "Test Film")
        val series = SeriesItem(title = "Test Series")
        val anime = AnimeItem(title = "Test Anime")
        val stream = StreamSource(contentId = "m1", contentTitle = "Test Film", label = "Primary HLS", url = "https://example.com/a.m3u8")

        assertEquals("draft", movie.status)
        assertEquals("ongoing", series.completionStatus)
        assertEquals("subbed", anime.audioClassification)
        assertEquals("HLS", stream.protocol)
    }
}
