package io.github.bonfiglioalessio.openlauncher.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.AlphabetListRow
import io.github.bonfiglioalessio.openlauncher.data.model.AppIndex
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.data.model.FolderIconStyle
import io.github.bonfiglioalessio.openlauncher.data.model.HomeEntry
import io.github.bonfiglioalessio.openlauncher.data.model.RailEntry
import io.github.bonfiglioalessio.openlauncher.data.model.aggregateFolderNotifications
import io.github.bonfiglioalessio.openlauncher.data.notification.AppNotificationPreview
import io.github.bonfiglioalessio.openlauncher.ui.components.AppIcon
import io.github.bonfiglioalessio.openlauncher.ui.components.DockStore
import io.github.bonfiglioalessio.openlauncher.ui.components.DrawerFrameStyle
import io.github.bonfiglioalessio.openlauncher.ui.components.FolderPreviewIcon
import io.github.bonfiglioalessio.openlauncher.ui.components.ShortcutIcon
import io.github.bonfiglioalessio.openlauncher.ui.components.pressScale
import io.github.bonfiglioalessio.openlauncher.ui.components.LocalInvertOutlineIcons
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalOverlayText
import io.github.bonfiglioalessio.openlauncher.ui.theme.WallpaperOverlayText
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

private const val GRID_COLUMNS = 4

/** Vertical, black-and-white app grid with a search pill; the alphabet rail still jumps around in it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GridDrawer(
    mode: HomeUiMode,
    isActive: Boolean,
    appIndex: AppIndex,
    blurPercent: Int,
    leftHandMode: Boolean,
    notificationPreviews: Map<String, AppNotificationPreview>,
    showNotificationBadges: Boolean,
    folderIconStyle: FolderIconStyle,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    onFolderClick: (Long) -> Unit,
    onFolderLongClick: (Long) -> Unit,
    onShortcutClick: (HomeEntry.Shortcut) -> Unit,
    onShortcutLongClick: (HomeEntry.Shortcut) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenRecentInstalls: () -> Unit,
    onOpenSettings: () -> Unit,
    onReturnHome: () -> Unit,
    onSetPrivateSpaceLocked: (Boolean) -> Unit,
    onOpenPrivateSpaceSettings: (() -> Unit)?,
    onOpenDefaultLauncherSettings: () -> Unit,
    onScrollSectionChange: (RailEntry?) -> Unit,
) {
    BackHandler(enabled = isActive, onBack = onReturnHome)

    // The grid has no letter headers, so remember where each kept row sits in the full list.
    val cells = remember(appIndex) {
        appIndex.flatRows.withIndex().filter { it.value !is AlphabetListRow.Header }
    }
    fun cellOf(rowIndex: Int): Int =
        cells.indexOfFirst { it.index >= rowIndex }.coerceAtLeast(0)

    val targetRow: Int? = when (mode) {
        is HomeUiMode.AlphabetScrubbing -> when (val entry = mode.entry) {
            is RailEntry.Letter -> appIndex.sectionRowIndices[entry.char]
            RailEntry.Folders -> appIndex.foldersHeaderRowIndex
            RailEntry.Work -> appIndex.workHeaderRowIndex
            RailEntry.Private -> appIndex.privateHeaderRowIndex
            RailEntry.Launcher -> appIndex.launcherFooterRowIndex
            RailEntry.Favorites -> null
        }
        is HomeUiMode.AlphabetBrowse -> when {
            mode.scrollToLauncherFooter -> appIndex.launcherFooterRowIndex
            mode.scrollToFoldersSection -> appIndex.foldersHeaderRowIndex
            mode.scrollToWorkSection -> appIndex.workHeaderRowIndex
            mode.scrollToPrivateSection -> appIndex.privateHeaderRowIndex
            mode.targetSection != null -> appIndex.sectionRowIndices[mode.targetSection]
            else -> null
        }
        else -> null
    }

    val gridState = rememberLazyGridState()
    LaunchedEffect(targetRow, cells) {
        if (targetRow != null) gridState.scrollToItem(cellOf(targetRow))
    }

    val isScrubbing = mode is HomeUiMode.AlphabetScrubbing
    val currentOnSection by rememberUpdatedState(onScrollSectionChange)
    LaunchedEffect(gridState, cells, isScrubbing, isActive) {
        if (isScrubbing || !isActive) {
            currentOnSection(null)
            return@LaunchedEffect
        }
        snapshotFlow {
            if (!gridState.isScrollInProgress) {
                null
            } else {
                resolveDisplayedScrubEntry(
                    activeEntry = RailEntry.Launcher,
                    appIndex = appIndex,
                    visibleRows = listOf(VisibleRowInfo(index = -1, offset = 0)),
                    firstVisibleItemIndex = cells.getOrNull(gridState.firstVisibleItemIndex)?.index ?: 0,
                )
            }
        }.collectLatest { entry ->
            if (entry == null) delay(600)
            currentOnSection(entry)
        }
    }

    // Pulling down while already at the top closes the drawer, like the Pixel launcher.
    val closeDistancePx = with(LocalDensity.current) { 96.dp.toPx() }
    val returnHome by rememberUpdatedState(onReturnHome)
    val pullToClose = remember(closeDistancePx) {
        object : NestedScrollConnection {
            var pulled = 0f

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0f) {
                    pulled += available.y
                    if (pulled > closeDistancePx) {
                        pulled = Float.NEGATIVE_INFINITY
                        returnHome()
                    }
                } else if (consumed.y != 0f) {
                    pulled = 0f
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                pulled = 0f
                return Velocity.Zero
            }
        }
    }

    val (startPad, endPad) = listInsets(leftHandMode, railVisible = false)
    CompositionLocalProvider(
        LocalOverlayText provides WallpaperOverlayText,
        LocalInvertOutlineIcons provides false,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                // The dim grows with the blur, so the setting still works where blur is unsupported.
                .background(Color.Black.copy(alpha = 0.25f + 0.35f * blurPercent / 100f))
                .windowInsetsPadding(
                    WindowInsets.statusBarsIgnoringVisibility
                        .union(WindowInsets.displayCutout)
                        .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                )
                .padding(top = 8.dp),
        ) {
            SearchPill(onClick = { if (isActive) onOpenSearch() })
            LazyVerticalGrid(
                columns = GridCells.Fixed(GRID_COLUMNS),
                state = gridState,
                userScrollEnabled = !isScrubbing,
                contentPadding = PaddingValues(start = startPad, end = endPad, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(pullToClose),
            ) {
                itemsIndexed(
                    items = cells,
                    // Stable keys and types let the grid reuse cells instead of rebuilding them.
                    key = { _, cell -> gridKey(cell.value) },
                    contentType = { _, cell -> cell.value::class },
                    span = { _, cell ->
                        when (cell.value) {
                            is AlphabetListRow.App,
                            is AlphabetListRow.WorkApp,
                            is AlphabetListRow.PrivateApp,
                            is AlphabetListRow.Shortcut,
                            is AlphabetListRow.WorkShortcut,
                            is AlphabetListRow.Folder,
                            -> GridItemSpan(1)
                            else -> GridItemSpan(maxLineSpan)
                        }
                    },
                ) { _, cell ->
                    when (val row = cell.value) {
                        is AlphabetListRow.App -> AppCell(row.app, notificationPreviews, showNotificationBadges, onAppClick, onAppLongClick)
                        is AlphabetListRow.WorkApp -> AppCell(row.app, notificationPreviews, showNotificationBadges, onAppClick, onAppLongClick)
                        is AlphabetListRow.PrivateApp -> AppCell(row.app, notificationPreviews, showNotificationBadges, onAppClick, onAppLongClick)
                        is AlphabetListRow.Shortcut -> ShortcutCell(row.entry, onShortcutClick, onShortcutLongClick)
                        is AlphabetListRow.WorkShortcut -> ShortcutCell(row.entry, onShortcutClick, onShortcutLongClick)
                        is AlphabetListRow.Folder -> {
                            val folder = row.folder
                            GridCell(
                                label = folder.name,
                                badge = aggregateFolderNotifications(folder.apps, notificationPreviews, showNotificationBadges) > 0,
                                onClick = { onFolderClick(folder.id) },
                                onLongClick = { onFolderLongClick(folder.id) },
                            ) {
                                FolderPreviewIcon(
                                    apps = folder.apps,
                                    boxSize = DockStore.drawerIconDp.dp,
                                    iconSize = (DockStore.drawerIconDp * 0.375f).dp,
                                    cornerRadius = 14.dp,
                                    customIcon = folder.customIcon,
                                    // Inside a frame the folder's own backdrop would double up.
                                    iconStyle = if (DockStore.drawerFrame != null) FolderIconStyle.BARE else folderIconStyle,
                                    shortcuts = folder.shortcuts,
                                )
                            }
                        }
                        AlphabetListRow.FoldersHeader -> ProfileSectionHeader(
                            iconRes = R.drawable.ic_folder,
                            title = stringResource(R.string.drawer_folders_section_title),
                        )
                        AlphabetListRow.WorkHeader -> ProfileSectionHeader(
                            iconRes = R.drawable.ic_work,
                            title = stringResource(R.string.work_section_title),
                        )
                        is AlphabetListRow.PrivateHeader -> PrivateSpaceHeader(
                            isLocked = row.isLocked,
                            requiresDefaultHome = row.requiresDefaultHome,
                            onSetLocked = onSetPrivateSpaceLocked,
                            onOpenSettings = onOpenPrivateSpaceSettings,
                            onOpenDefaultLauncherSettings = onOpenDefaultLauncherSettings,
                        )
                        AlphabetListRow.PrivateLockAction -> FooterActionRow(
                            iconRes = R.drawable.ic_lock,
                            label = stringResource(R.string.private_lock_short),
                            onClick = { onSetPrivateSpaceLocked(true) },
                            onClickLabel = stringResource(R.string.private_lock),
                        )
                        AlphabetListRow.LauncherFooter -> Box(modifier = Modifier.padding(top = 24.dp)) {
                            LauncherFooterSection(
                                onOpenRecentInstalls = onOpenRecentInstalls,
                                onOpenSettings = onOpenSettings,
                            )
                        }
                        is AlphabetListRow.Header -> Unit
                    }
                }
            }
        }
    }
}

private fun gridKey(row: AlphabetListRow): String = when (row) {
    is AlphabetListRow.App -> "app_${row.app.appKey}"
    is AlphabetListRow.WorkApp -> "work_${row.app.appKey}"
    is AlphabetListRow.PrivateApp -> "private_${row.app.appKey}"
    is AlphabetListRow.Shortcut -> "shortcut_${row.entry.shortcut.shortcutKey}"
    is AlphabetListRow.WorkShortcut -> "work_shortcut_${row.entry.shortcut.shortcutKey}"
    is AlphabetListRow.Folder -> "folder_${row.folder.id}"
    is AlphabetListRow.Header -> "header_${row.char}"
    is AlphabetListRow.PrivateHeader -> "private_header"
    AlphabetListRow.FoldersHeader -> "folders_header"
    AlphabetListRow.WorkHeader -> "work_header"
    AlphabetListRow.PrivateLockAction -> "private_lock"
    AlphabetListRow.LauncherFooter -> "footer"
}

@Composable
private fun SearchPill(onClick: () -> Unit) {
    val shape = CircleShape
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp)
            .height(52.dp)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.12f))
            .border(1.dp, Color.White.copy(alpha = 0.18f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_search),
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.8f),
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = stringResource(R.string.drawer_search_hint),
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White.copy(alpha = 0.7f),
        )
    }
}

@Composable
private fun AppCell(
    app: AppInfo,
    previews: Map<String, AppNotificationPreview>,
    showBadges: Boolean,
    onClick: (AppInfo) -> Unit,
    onLongClick: (AppInfo) -> Unit,
) {
    GridCell(
        label = app.appLabel,
        badge = showBadges && (previews[app.appKey]?.count ?: 0) > 0,
        onClick = { onClick(app) },
        onLongClick = { onLongClick(app) },
    ) {
        AppIcon(app = app, size = DockStore.drawerIconDp.dp)
    }
}

@Composable
private fun ShortcutCell(
    entry: HomeEntry.Shortcut,
    onClick: (HomeEntry.Shortcut) -> Unit,
    onLongClick: (HomeEntry.Shortcut) -> Unit,
) {
    GridCell(
        label = entry.label,
        badge = false,
        onClick = { onClick(entry) },
        onLongClick = { onLongClick(entry) },
    ) {
        ShortcutIcon(
            app = entry.app,
            shortcutId = entry.shortcut.shortcutId,
            size = DockStore.drawerIconDp.dp,
            showAppBadge = true,
            customIcon = entry.shortcut.customIcon,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GridCell(
    label: String,
    badge: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interaction)
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(vertical = 8.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box {
            IconFrame(icon)
            if (badge) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(9.dp)
                        .background(Color.White, CircleShape),
                )
            }
        }
        if (DockStore.drawerLabels) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, shadow = LocalOverlayText.current.shadow),
                color = LocalOverlayText.current.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun IconFrame(icon: @Composable () -> Unit) {
    val frame = DockStore.drawerFrame
    if (frame == null) {
        icon()
        return
    }
    val style = DockStore.drawerFrameStyle
    val fill = when (style) {
        DrawerFrameStyle.SOFT -> Color.White.copy(alpha = 0.14f)
        DrawerFrameStyle.OUTLINE -> Color.Transparent
        DrawerFrameStyle.GLASS -> Color.White.copy(alpha = 0.08f)
        DrawerFrameStyle.BLACK -> Color.Black.copy(alpha = 0.85f)
    }
    val border = when (style) {
        DrawerFrameStyle.SOFT -> Color.Transparent
        DrawerFrameStyle.OUTLINE -> Color.White.copy(alpha = 0.75f)
        DrawerFrameStyle.GLASS -> Color.White.copy(alpha = 0.30f)
        DrawerFrameStyle.BLACK -> Color.White.copy(alpha = 0.10f)
    }
    Box(
        modifier = Modifier
            // A narrow cell shrinks the width, and the aspect ratio keeps the frame square.
            .width((DockStore.drawerIconDp + 22).dp)
            .aspectRatio(1f)
            .clip(frame.shape)
            .background(fill)
            .border(1.dp, border, frame.shape),
        contentAlignment = Alignment.Center,
    ) {
        icon()
    }
}
