package io.github.bonfiglioalessio.openlauncher.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsCategoryTest {

    @Test
    fun `categories are ordered into six distinct groups with unique resources`() {
        val entries = SettingsCategory.entries
        assertEquals(
            listOf(
                SettingsCategory.APPEARANCE,
                SettingsCategory.HOME,
                SettingsCategory.APPS,
                SettingsCategory.SEARCH,
                SettingsCategory.NOTIFICATIONS,
                SettingsCategory.SYSTEM,
            ),
            entries,
        )
        assertEquals(entries.size, entries.map { it.titleRes }.toSet().size)
        assertEquals(entries.size, entries.map { it.subtitleRes }.toSet().size)
        assertEquals(entries.size, entries.map { it.iconRes }.toSet().size)
    }

    @Test
    fun `needsAttention is false for every category when no permissions are missing`() {
        SettingsCategory.entries.forEach { category ->
            assertFalse(
                category.needsAttention(
                    notifAccessMissing = false,
                    accessibilityMissing = false,
                    contactsPermissionMissing = false,
                ),
            )
        }
    }

    @Test
    fun `needsAttention flags only Notifications when notification access is missing`() {
        assertTrue(
            SettingsCategory.NOTIFICATIONS.needsAttention(
                notifAccessMissing = true,
                accessibilityMissing = false,
                contactsPermissionMissing = false,
            ),
        )
        assertFalse(
            SettingsCategory.APPEARANCE.needsAttention(
                notifAccessMissing = true,
                accessibilityMissing = true,
                contactsPermissionMissing = true,
            ),
        )
        assertFalse(
            SettingsCategory.SEARCH.needsAttention(
                notifAccessMissing = true,
                accessibilityMissing = false,
                contactsPermissionMissing = false,
            ),
        )
        assertFalse(
            SettingsCategory.SYSTEM.needsAttention(
                notifAccessMissing = true,
                accessibilityMissing = true,
                contactsPermissionMissing = true,
            ),
        )
    }

    @Test
    fun `needsAttention flags Search when accessibility or contacts permission is missing`() {
        assertTrue(
            SettingsCategory.SEARCH.needsAttention(
                notifAccessMissing = false,
                accessibilityMissing = true,
                contactsPermissionMissing = false,
            ),
        )
        assertTrue(
            SettingsCategory.SEARCH.needsAttention(
                notifAccessMissing = false,
                accessibilityMissing = false,
                contactsPermissionMissing = true,
            ),
        )
    }

    @Test
    fun `formatInlineNotificationsSummary returns Off when none enabled`() {
        assertEquals(
            "Off",
            formatInlineNotificationsSummary(
                favorites = false,
                folders = false,
                appList = false,
                favoritesLabel = "Favorites",
                foldersLabel = "Folders",
                appListLabel = "App list",
                offLabel = "Off",
            ),
        )
    }

    @Test
    fun `formatInlineNotificationsSummary joins enabled surfaces in order`() {
        assertEquals(
            "Folders",
            formatInlineNotificationsSummary(
                favorites = false,
                folders = true,
                appList = false,
                favoritesLabel = "Favorites",
                foldersLabel = "Folders",
                appListLabel = "App list",
                offLabel = "Off",
            ),
        )
        assertEquals(
            "Favorites, Folders, App list",
            formatInlineNotificationsSummary(
                favorites = true,
                folders = true,
                appList = true,
                favoritesLabel = "Favorites",
                foldersLabel = "Folders",
                appListLabel = "App list",
                offLabel = "Off",
            ),
        )
    }
}
