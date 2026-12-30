package io.github.bonfiglioalessio.openlauncher.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

private val ContentBlurRadius = 18.dp
private const val BLUR_STEPS = 6
private val WallpaperBlurRadius = 28.dp

/** How see-through the folder panel and the dim behind it can be on this device. */
data class FolderGlass(val containerAlpha: Float, val scrimAlpha: Float)

@Composable
fun rememberFolderGlass(folderOpen: Boolean): FolderGlass {
    val context = LocalContext.current
    // Re-checked on every open: battery saver can switch cross-window blur off.
    val blur = DockStore.backgroundBlur
    return remember(folderOpen, blur) {
        when {
            !blur -> FolderGlass(0.96f, 0.50f)
            Build.VERSION.SDK_INT < Build.VERSION_CODES.S -> FolderGlass(1f, 0.50f)
            context.getSystemService(WindowManager::class.java)?.isCrossWindowBlurEnabled == true ->
                FolderGlass(0.55f, 0.25f)
            else -> FolderGlass(0.82f, 0.45f)
        }
    }
}

/** Blurs the launcher's own content (Android 12+). The progress is only read while drawing. */
fun Modifier.folderBackdropBlur(progress: State<Float>): Modifier {
    // A few cached steps: a new effect on every frame is the expensive part of an animated blur.
    val steps = arrayOfNulls<BlurEffect>(BLUR_STEPS + 1)
    return graphicsLayer {
        val step = (progress.value * BLUR_STEPS).roundToInt().coerceIn(0, BLUR_STEPS)
        renderEffect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && step > 0) {
            steps[step] ?: run {
                val radius = ContentBlurRadius.toPx() * step / BLUR_STEPS
                BlurEffect(radius, radius, TileMode.Clamp).also { steps[step] = it }
            }
        } else {
            null
        }
    }
}

/**
 * Asks the system to blur what is behind the launcher window, which is the wallpaper.
 * Set once per open to avoid a window relayout on every frame. Ignored by devices without support.
 */
@Composable
fun WallpaperBlurEffect(active: Boolean, radius: Dp = WallpaperBlurRadius) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val view = LocalView.current
    val radiusPx = with(LocalDensity.current) { radius.roundToPx() }
    DisposableEffect(active, view, radiusPx) {
        val window = view.context.findActivity()?.window
        if (active && window != null) {
            window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            window.attributes = window.attributes.apply { blurBehindRadius = radiusPx }
        }
        onDispose {
            if (active && window != null) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                window.attributes = window.attributes.apply { blurBehindRadius = 0 }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
