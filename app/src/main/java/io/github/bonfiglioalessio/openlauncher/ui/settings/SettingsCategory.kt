package io.github.bonfiglioalessio.openlauncher.ui.settings

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import io.github.bonfiglioalessio.openlauncher.R

internal enum class SettingsCategory(
    @param:StringRes val titleRes: Int,
    @param:StringRes val subtitleRes: Int,
    @param:DrawableRes val iconRes: Int,
) {
    APPEARANCE(
        titleRes = R.string.settings_section_appearance,
        subtitleRes = R.string.settings_category_appearance_desc,
        iconRes = R.drawable.ic_palette,
    ),
    HOME(
        titleRes = R.string.settings_category_home,
        subtitleRes = R.string.settings_category_home_desc,
        iconRes = R.drawable.ic_home,
    ),
    APPS(
        titleRes = R.string.settings_category_apps,
        subtitleRes = R.string.settings_category_apps_desc,
        iconRes = R.drawable.ic_apps,
    ),
    SEARCH(
        titleRes = R.string.settings_category_navigation_search,
        subtitleRes = R.string.settings_category_navigation_search_desc,
        iconRes = R.drawable.ic_search,
    ),
    NOTIFICATIONS(
        titleRes = R.string.settings_section_notifications,
        subtitleRes = R.string.settings_category_notifications_desc,
        iconRes = R.drawable.ic_notifications,
    ),
    SYSTEM(
        titleRes = R.string.settings_category_system_backup,
        subtitleRes = R.string.settings_category_system_backup_desc,
        iconRes = R.drawable.ic_settings,
    ),
}

internal fun SettingsCategory.needsAttention(
    notifAccessMissing: Boolean,
    accessibilityMissing: Boolean,
    contactsPermissionMissing: Boolean,
): Boolean = when (this) {
    SettingsCategory.NOTIFICATIONS -> notifAccessMissing
    SettingsCategory.SEARCH -> accessibilityMissing || contactsPermissionMissing
    SettingsCategory.APPEARANCE,
    SettingsCategory.HOME,
    SettingsCategory.APPS,
    SettingsCategory.SYSTEM,
    -> false
}
