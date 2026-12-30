package io.github.bonfiglioalessio.openlauncher.ui.components

import androidx.compose.runtime.withFrameNanos
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Velocity
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalOverlayText
import io.github.bonfiglioalessio.openlauncher.ui.theme.LocalSheetColors
import io.github.bonfiglioalessio.openlauncher.ui.theme.OverlayTextColors
import io.github.bonfiglioalessio.openlauncher.ui.theme.WallpaperOverlayText
import kotlinx.coroutines.launch

private val EnterEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
private val ExitEasing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)
private val PopupEnterEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
private const val ENTER_MS = 340
private const val EXIT_MS = 200
private const val SETTLE_MS = 180
private const val DISMISS_FRACTION = 0.25f
private const val DISMISS_VELOCITY = 1_400f

/**
 * Bottom sheet drawn inside the caller's window, styled like [NiagaraBottomSheet].
 *
 * [NiagaraBottomSheet] wraps Material3 `ModalBottomSheet`, which adds a new
 * window on every open: a synchronous WindowManager Binder call (~50 ms on a
 * folder open) plus a fresh composition, layout and surface for that window.
 * This sheet stays in the caller's window, so opening it only composes its content.
 *
 * Shown while [item] is non-null; the last item stays on screen during the exit
 * animation. Place it as a full-size child of a root `Box`. Scrim alpha and sheet
 * offset are read only inside `graphicsLayer`, so the slide and the drag never
 * recompose. Dismiss: scrim tap, Back, or a downward drag or fling (also when an
 * inner list is pulled down past its top).
 */
@Composable
fun <T : Any> BoxScope.InWindowBottomSheet(
    item: T?,
    onDismiss: () -> Unit,
    containerAlpha: Float = 1f,
    scrimAlpha: Float = 0.50f,
    content: @Composable ColumnScope.(T) -> Unit,
) {
    val visible = item != null
    // Plain holder, not state: only read while composing [item] or the exit frames.
    val lastItem = remember { arrayOfNulls<Any>(1) }
    if (item != null) lastItem[0] = item
    var mounted by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }
    val dragOffset = remember { mutableFloatStateOf(0f) }
    val sheetHeight = remember { IntArray(1) }
    val scope = rememberCoroutineScope()
    val currentOnDismiss by rememberUpdatedState(onDismiss)

    LaunchedEffect(visible) {
        if (visible) {
            mounted = true
            dragOffset.floatValue = 0f
            // Let the content compose and lay out first, so that work does not eat the animation.
            withFrameNanos { }
            withFrameNanos { }
            progress.animateTo(1f, tween(ENTER_MS, easing = PopupEnterEasing))
        } else {
            progress.animateTo(0f, tween(EXIT_MS, easing = ExitEasing))
            mounted = false
            lastItem[0] = null
        }
    }

    if (!visible && !mounted) return
    @Suppress("UNCHECKED_CAST")
    val shown = (item ?: lastItem[0]) as T? ?: return

    BackHandler(enabled = visible) { currentOnDismiss() }

    fun settle(velocity: Float) {
        val height = sheetHeight[0].toFloat()
        val pulled = dragOffset.floatValue
        if (height > 0f && (pulled > height * DISMISS_FRACTION || (pulled > 0f && velocity > DISMISS_VELOCITY))) {
            currentOnDismiss()
        } else if (pulled > 0f) {
            scope.launch {
                animate(pulled, 0f, animationSpec = tween(SETTLE_MS, easing = EnterEasing)) { value, _ ->
                    dragOffset.floatValue = value
                }
            }
        }
    }

    val dragState = rememberDraggableState { delta ->
        dragOffset.floatValue = (dragOffset.floatValue + delta).coerceAtLeast(0f)
    }
    val nestedScroll = remember {
        object : NestedScrollConnection {
            // Pushing up while the sheet is pulled down: lift the sheet back first.
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val pulled = dragOffset.floatValue
                if (available.y < 0f && pulled > 0f) {
                    val used = maxOf(available.y, -pulled)
                    dragOffset.floatValue = pulled + used
                    return Offset(0f, used)
                }
                return Offset.Zero
            }

            // A list already at its top hands the leftover downward drag to the sheet.
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0f) {
                    dragOffset.floatValue += available.y
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (dragOffset.floatValue > 0f) {
                    settle(available.y)
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    val colors = LocalSheetColors.current
    val closeLabel = stringResource(R.string.sheet_close_cd)

    Box(
        modifier = Modifier
            .matchParentSize()
            .graphicsLayer { alpha = progress.value }
            .background(Color.Black.copy(alpha = scrimAlpha))
            .pointerInput(Unit) { detectTapGestures { currentOnDismiss() } }
            .semantics {
                contentDescription = closeLabel
                onClick { currentOnDismiss(); true }
            },
    )

    Column(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .widthIn(max = 640.dp)
            .fillMaxWidth()
            .onSizeChanged { sheetHeight[0] = it.height }
            .graphicsLayer {
                translationY = size.height * (1f - progress.value) + dragOffset.floatValue
            }
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(colors.container.copy(alpha = containerAlpha))
            .nestedScroll(nestedScroll)
            .draggable(
                state = dragState,
                orientation = Orientation.Vertical,
                enabled = visible,
                onDragStopped = { velocity -> settle(velocity) },
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .padding(top = 12.dp, bottom = 6.dp)
                .width(36.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(colors.ink.copy(alpha = 0.28f)),
        )
        val overlayText = if (colors.isLight) {
            OverlayTextColors(
                text = colors.ink,
                textDim = colors.ink.copy(alpha = 0.74f),
                shadow = null,
                isDarkText = true,
            )
        } else {
            WallpaperOverlayText
        }
        CompositionLocalProvider(
            LocalInvertOutlineIcons provides colors.isLight,
            LocalOverlayText provides overlayText,
            LocalContentColor provides colors.ink,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 12.dp),
            ) {
                content(shown)
            }
        }
    }
}

/** Where the latest touch went down, in the coordinates of the full-screen home box. */
object LastTouch {
    var position = Offset.Zero
}

/**
 * Popup card drawn inside the caller's window, styled like [InWindowBottomSheet].
 *
 * Uses GPU-only scale/alpha/translation animations in `graphicsLayer` with zero per-open
 * WindowManager Binder calls, making folder content easier to reach higher on screen.
 */
@Composable
fun <T : Any> BoxScope.InWindowPopup(
    item: T?,
    onDismiss: () -> Unit,
    containerAlpha: Float = 1f,
    scrimAlpha: Float = 0.50f,
    content: @Composable ColumnScope.(T) -> Unit,
) {
    val visible = item != null
    val lastItem = remember { arrayOfNulls<Any>(1) }
    if (item != null) lastItem[0] = item
    var mounted by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }
    val currentOnDismiss by rememberUpdatedState(onDismiss)

    LaunchedEffect(visible) {
        if (visible) {
            mounted = true
            withFrameNanos { }
            withFrameNanos { }
            // A spring keeps its speed if the folder is reopened halfway through closing.
            progress.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = 420f, visibilityThreshold = 0.001f))
        } else {
            progress.animateTo(0f, tween(EXIT_MS, easing = ExitEasing))
            mounted = false
            lastItem[0] = null
        }
    }

    // Taken when the popup opens; later touches inside it must not move it.
    val anchor = remember { arrayOf(Offset.Zero) }
    val wasVisible = remember { BooleanArray(1) }
    if (visible && !wasVisible[0]) anchor[0] = LastTouch.position
    wasVisible[0] = visible
    val origin = remember { arrayOf(TransformOrigin.Center) }
    val density = LocalDensity.current
    val topInset = WindowInsets.statusBars.getTop(density)
    val bottomInset = WindowInsets.navigationBars.getBottom(density)

    if (!visible && !mounted) return
    @Suppress("UNCHECKED_CAST")
    val shown = (item ?: lastItem[0]) as T? ?: return

    BackHandler(enabled = visible) { currentOnDismiss() }

    val colors = LocalSheetColors.current
    val closeLabel = stringResource(R.string.sheet_close_cd)
    val popupShape = RoundedCornerShape(28.dp)

    Box(
        modifier = Modifier
            .matchParentSize()
            .graphicsLayer { alpha = progress.value }
            .background(Color.Black.copy(alpha = scrimAlpha))
            .pointerInput(Unit) { detectTapGestures { currentOnDismiss() } }
            .semantics {
                contentDescription = closeLabel
                onClick { currentOnDismiss(); true }
            },
    )

    Column(
        modifier = Modifier
            .matchParentSize()
            // Beside the tapped folder: right of it for a tap on the left, else left of it.
            .layout { measurable, constraints ->
                val edge = 12.dp.roundToPx()
                val beside = 76.dp.roundToPx()
                val width = minOf(300.dp.roundToPx(), constraints.maxWidth - beside - edge)
                val top = topInset + edge
                val bottom = constraints.maxHeight - bottomInset - edge
                val card = measurable.measure(
                    Constraints(minWidth = width, maxWidth = width, maxHeight = (bottom - top).coerceAtLeast(0)),
                )
                val onLeft = anchor[0].x < constraints.maxWidth * 0.65f
                val x = if (onLeft) {
                    beside.coerceAtMost(constraints.maxWidth - width - edge)
                } else {
                    (constraints.maxWidth - beside - width).coerceAtLeast(edge)
                }
                val y = (anchor[0].y.toInt() - card.height / 2).coerceIn(top, maxOf(top, bottom - card.height))
                // Grow out of the side that faces the folder.
                val pivotY = ((anchor[0].y - y) / card.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                origin[0] = TransformOrigin(if (onLeft) 0f else 1f, pivotY)
                layout(constraints.maxWidth, constraints.maxHeight) { card.place(x, y) }
            }
            .graphicsLayer {
                val p = progress.value
                // Opacity finishes early; the spring's small overshoot is left to the scale.
                alpha = (p * 1.5f).coerceIn(0f, 1f)
                val scale = 0.80f + 0.20f * p
                scaleX = scale
                scaleY = scale
                transformOrigin = origin[0]
            }
            .clip(popupShape)
            .background(colors.container.copy(alpha = containerAlpha))
            .border(1.dp, colors.ink.copy(alpha = 0.10f), popupShape)
            .pointerInput(Unit) { detectTapGestures { } },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val overlayText = if (colors.isLight) {
            OverlayTextColors(
                text = colors.ink,
                textDim = colors.ink.copy(alpha = 0.74f),
                shadow = null,
                isDarkText = true,
            )
        } else {
            WallpaperOverlayText
        }
        CompositionLocalProvider(
            LocalInvertOutlineIcons provides colors.isLight,
            LocalOverlayText provides overlayText,
            LocalContentColor provides colors.ink,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
            ) {
                content(shown)
            }
        }
    }
}
