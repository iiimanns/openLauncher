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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.AppInfo
import io.github.bonfiglioalessio.openlauncher.ui.theme.HomeTextColor

const val MAX_DOCK_APPS = 3
const val MAX_GREETING_LENGTH = 24

/** How an icon frame in the grid drawer is painted. */
enum class DrawerFrameStyle(val labelRes: Int) {
    SOFT(R.string.frame_soft),
    OUTLINE(R.string.frame_outline),
    GLASS(R.string.frame_glass),
    BLACK(R.string.frame_black),
}

const val MIN_DRAWER_ICON_DP = 36
const val MAX_DRAWER_ICON_DP = 64

/** Length of the Google search pill beside the clock. */
enum class SearchPillSize(val labelRes: Int, val widthDp: Int) {
    OFF(R.string.option_off, 0),
    SHORT(R.string.pill_short, 92),
    MEDIUM(R.string.pill_medium, 128),
    LONG(R.string.pill_long, 176),
}

/** Outline used by the dock frames and the Quick button. */
enum class FrameShape(val labelRes: Int, val shape: Shape) {
    CIRCLE(R.string.shape_circle, RoundedCornerShape(percent = 50)),
    ROUNDED(R.string.shape_rounded, RoundedCornerShape(16.dp)),
    SQUARE(R.string.shape_square, RoundedCornerShape(6.dp)),
    LEAF(R.string.shape_leaf, RoundedCornerShape(topStart = 24.dp, topEnd = 6.dp, bottomEnd = 24.dp, bottomStart = 6.dp)),
}

/** The apps pinned to the bottom dock, kept as app keys in their own preferences file. */
object DockStore {
    private const val FILE = "favorite_dock"
    private const val KEY = "apps"

    var appKeys by mutableStateOf(emptyList<String>())
        private set
    private var loaded = false
    var frameShape by mutableStateOf(FrameShape.ROUNDED)
        private set
    var greeting by mutableStateOf("")
        private set

    var greetingAtStart by mutableStateOf(false)
        private set
    var searchPill by mutableStateOf(SearchPillSize.MEDIUM)
        private set

    fun chooseGreetingPosition(context: Context, atStart: Boolean) {
        load(context)
        greetingAtStart = atStart
        prefs(context).edit().putBoolean("greeting_at_start", atStart).apply()
    }

    fun chooseSearchPill(context: Context, value: SearchPillSize) {
        load(context)
        searchPill = value
        prefs(context).edit().putString("search_pill", value.name).apply()
    }

    var drawerGrid by mutableStateOf(false)
        private set
    var drawerBlurPercent by mutableStateOf(60)
        private set

    fun updateDrawerGrid(context: Context, enabled: Boolean) {
        load(context)
        drawerGrid = enabled
        prefs(context).edit().putBoolean("drawer_grid", enabled).apply()
    }

    fun updateDrawerBlur(context: Context, percent: Int) {
        load(context)
        drawerBlurPercent = percent.coerceIn(0, 100)
        prefs(context).edit().putInt("drawer_blur", drawerBlurPercent).apply()
    }

    var drawerIconDp by mutableStateOf(48)
        private set
    var drawerLabels by mutableStateOf(true)
        private set
    /** Null draws the icons without a frame. */
    var drawerFrame by mutableStateOf<FrameShape?>(null)
        private set
    var drawerFrameStyle by mutableStateOf(DrawerFrameStyle.SOFT)
        private set

    fun updateDrawerIconDp(context: Context, dp: Int) {
        load(context)
        drawerIconDp = dp.coerceIn(MIN_DRAWER_ICON_DP, MAX_DRAWER_ICON_DP)
        prefs(context).edit().putInt("drawer_icon_dp", drawerIconDp).apply()
    }

    fun updateDrawerLabels(context: Context, show: Boolean) {
        load(context)
        drawerLabels = show
        prefs(context).edit().putBoolean("drawer_labels", show).apply()
    }

    fun chooseDrawerFrame(context: Context, value: FrameShape?) {
        load(context)
        drawerFrame = value
        prefs(context).edit().putString("drawer_frame", value?.name).apply()
    }

    fun chooseDrawerFrameStyle(context: Context, value: DrawerFrameStyle) {
        load(context)
        drawerFrameStyle = value
        prefs(context).edit().putString("drawer_frame_style", value.name).apply()
    }

    var backgroundBlur by mutableStateOf(true)
        private set

    fun updateBackgroundBlur(context: Context, enabled: Boolean) {
        load(context)
        backgroundBlur = enabled
        prefs(context).edit().putBoolean("background_blur", enabled).apply()
    }

    private fun prefs(context: Context) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun chooseFrameShape(context: Context, value: FrameShape) {
        load(context)
        frameShape = value
        prefs(context).edit().putString("frame_shape", value.name).apply()
    }

    fun updateGreeting(context: Context, value: String) {
        load(context)
        greeting = value.replace('\n', ' ').trim().take(MAX_GREETING_LENGTH)
        prefs(context).edit().putString("greeting", greeting).apply()
    }

    fun load(context: Context) {
        if (loaded) return
        loaded = true
        val savedShape = prefs(context).getString("frame_shape", null)
        frameShape = FrameShape.entries.firstOrNull { it.name == savedShape } ?: FrameShape.ROUNDED
        greeting = prefs(context).getString("greeting", null).orEmpty()
        drawerGrid = prefs(context).getBoolean("drawer_grid", false)
        drawerBlurPercent = prefs(context).getInt("drawer_blur", 60)
        drawerIconDp = prefs(context).getInt("drawer_icon_dp", 48)
        drawerLabels = prefs(context).getBoolean("drawer_labels", true)
        val savedDrawerFrame = prefs(context).getString("drawer_frame", null)
        drawerFrame = FrameShape.entries.firstOrNull { it.name == savedDrawerFrame }
        val savedFrameStyle = prefs(context).getString("drawer_frame_style", null)
        drawerFrameStyle = DrawerFrameStyle.entries.firstOrNull { it.name == savedFrameStyle } ?: DrawerFrameStyle.SOFT
        backgroundBlur = prefs(context).getBoolean("background_blur", true)
        greetingAtStart = prefs(context).getBoolean("greeting_at_start", false)
        val savedPill = prefs(context).getString("search_pill", null)
        searchPill = SearchPillSize.entries.firstOrNull { it.name == savedPill } ?: SearchPillSize.MEDIUM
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
    val shape = DockStore.frameShape.shape
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        apps.forEach { app ->
            val interaction = remember(app.appKey) { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .pressScale(interaction)
                    .clip(shape)
                    .background(ButtonFill)
                    .border(1.dp, HomeTextColor.copy(alpha = 0.22f), shape)
                    .combinedClickable(
                        interactionSource = interaction,
                        indication = null,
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
