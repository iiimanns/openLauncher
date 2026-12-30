package io.github.bonfiglioalessio.openlauncher.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toBitmap

const val BUILTIN_OUTLINE_COLOR_ICON_PACK = "builtin:outline_color"

fun isBuiltInIconPack(id: String?): Boolean =
    id == BUILTIN_OUTLINE_ICON_PACK || id == BUILTIN_OUTLINE_COLOR_ICON_PACK

private const val SAMPLE_PX = 48
private const val HUE_BINS = 24

/**
 * Main brand color of an app icon: the most common vivid hue among its pixels, brightened enough to
 * read on a dark wallpaper. White for icons that are only black, white or gray.
 */
internal fun dominantIconColor(pixels: IntArray): Int {
    val weight = FloatArray(HUE_BINS)
    val red = FloatArray(HUE_BINS)
    val green = FloatArray(HUE_BINS)
    val blue = FloatArray(HUE_BINS)
    val hsv = FloatArray(3)
    var opaque = 0
    var vivid = 0
    for (c in pixels) {
        if (Color.alpha(c) < 128) continue
        opaque++
        Color.colorToHSV(c, hsv)
        if (hsv[1] < 0.35f || hsv[2] < 0.25f) continue
        vivid++
        val bin = (hsv[0] / 360f * HUE_BINS).toInt().coerceIn(0, HUE_BINS - 1)
        val w = hsv[1] * hsv[2]
        weight[bin] += w
        red[bin] += Color.red(c) * w
        green[bin] += Color.green(c) * w
        blue[bin] += Color.blue(c) * w
    }
    // A few colored pixels (a dot, a badge) do not make a colored brand.
    if (opaque == 0 || vivid < opaque * 0.04f) return Color.WHITE

    // Neighboring bins count too, so one hue split across a bin edge is not beaten.
    fun around(i: Int) = intArrayOf((i + HUE_BINS - 1) % HUE_BINS, i, (i + 1) % HUE_BINS)
    val best = (0 until HUE_BINS).maxByOrNull { i -> around(i).sumOf { weight[it].toDouble() } } ?: 0
    val bins = around(best)
    val total = bins.sumOf { weight[it].toDouble() }.toFloat()
    Color.RGBToHSV(
        (bins.sumOf { red[it].toDouble() } / total).toInt(),
        (bins.sumOf { green[it].toDouble() } / total).toInt(),
        (bins.sumOf { blue[it].toDouble() } / total).toInt(),
        hsv,
    )
    hsv[1] = hsv[1].coerceAtMost(0.82f)
    hsv[2] = hsv[2].coerceAtLeast(0.88f)
    return Color.HSVToColor(hsv)
}

fun iconBrandColor(drawable: Drawable?): Int = runCatching {
    if (drawable == null) return Color.WHITE
    val bitmap = drawable.toBitmap(SAMPLE_PX, SAMPLE_PX, Bitmap.Config.ARGB_8888)
    val pixels = IntArray(bitmap.width * bitmap.height)
    bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
    dominantIconColor(pixels)
}.getOrDefault(Color.WHITE)

/** Recolors a white outline icon; its dark drop shadow stays dark. */
fun tintOutlineBitmap(source: ImageBitmap, color: Int): ImageBitmap {
    if (color == Color.WHITE) return source
    val white = source.asAndroidBitmap()
    val result = createBitmap(white.width, white.height, Bitmap.Config.ARGB_8888)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        colorFilter = ColorMatrixColorFilter(
            ColorMatrix().apply {
                setScale(Color.red(color) / 255f, Color.green(color) / 255f, Color.blue(color) / 255f, 1f)
            },
        )
    }
    Canvas(result).drawBitmap(white, 0f, 0f, paint)
    return result.asImageBitmap()
}
