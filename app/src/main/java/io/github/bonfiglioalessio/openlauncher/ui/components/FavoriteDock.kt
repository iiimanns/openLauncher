package io.github.bonfiglioalessio.openlauncher.ui.components

import android.content.Context
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeTextColor

const val MAX_DOCK_APPS = 3

/** The apps pinned to the bottom dock, kept as app keys in their own preferences file. */
object DockStore {
    private const val FILE = "favorite_dock"
    private const val KEY = "apps"

    var appKeys by mutableStateOf(emptyList<String>())
        private set
    private var loaded = false

    fun load(context: Context) {
        if (loaded) return
        loaded = true
        appKeys = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .getString(KEY, null)
            ?.split('\n')
            ?.filter { it.isNotBlank() }
            ?.take(MAX_DOCK_APPS)
            .orEmpty()
    }

    /** Adds or removes [appKey]. Returns false when the dock is already full. */
    fun toggle(context: Context, appKey: String): Boolean {
        load(context)
        val next = when {
            appKey in appKeys -> appKeys - appKey
            appKeys.size < MAX_DOCK_APPS -> appKeys + appKey
            else -> return false
        }
        appKeys = next
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, next.joinToString("\n"))
            .apply()
        return true
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FavoriteDock(
    apps: List<AppInfo>,
    onClick: (AppInfo) -> Unit,
    onLongClick: (AppInfo) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(16.dp)
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        apps.forEach { app ->
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(shape)
                    .background(ButtonFill)
                    .border(1.dp, HomeTextColor.copy(alpha = 0.22f), shape)
                    .combinedClickable(
                        onClick = { onClick(app) },
                        onLongClick = { onLongClick(app) },
                    )
                    .semantics { contentDescription = app.appLabel },
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(app = app, size = 30.dp)
            }
        }
    }
}
