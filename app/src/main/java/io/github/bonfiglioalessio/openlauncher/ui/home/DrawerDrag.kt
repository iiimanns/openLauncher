package io.github.bonfiglioalessio.openlauncher.ui.home

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.unit.IntSize
import kotlin.math.abs

/**
 * Takes over a mostly vertical drag (up when [direction] is -1, down when 1) before any
 * child sees it, and reports the distance travelled. It has to sit on a node that does not
 * move with the drag, or the reported distance would chase itself.
 */
@Composable
internal fun Modifier.drawerDrag(
    direction: Int,
    canStart: (position: Offset, size: IntSize) -> Boolean,
    onDrag: (distancePx: Float) -> Unit,
    onEnd: (distancePx: Float, velocityY: Float) -> Unit,
): Modifier {
    val currentCanStart by rememberUpdatedState(canStart)
    val currentOnDrag by rememberUpdatedState(onDrag)
    val currentOnEnd by rememberUpdatedState(onEnd)
    return pointerInput(direction) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            if (!currentCanStart(down.position, size)) return@awaitEachGesture
            val tracker = VelocityTracker()
            tracker.addPosition(down.uptimeMillis, down.position)
            var total = Offset.Zero
            var dragging = false
            var finished = false
            var distance = 0f
            try {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!dragging && event.changes.size > 1) break
                    tracker.addPosition(change.uptimeMillis, change.position)
                    if (!change.pressed) {
                        if (dragging) {
                            change.consume()
                            finished = true
                            currentOnEnd(distance, tracker.calculateVelocity().y)
                        }
                        break
                    }
                    total += change.positionChange()
                    if (!dragging && total.getDistance() > viewConfiguration.touchSlop) {
                        if (total.y * direction > 0f && abs(total.y) > abs(total.x)) dragging = true else break
                    }
                    if (dragging) {
                        change.consume()
                        distance = (total.y * direction - viewConfiguration.touchSlop).coerceAtLeast(0f)
                        currentOnDrag(distance)
                    }
                }
            } finally {
                // A cancelled gesture still has to let the drawer settle.
                if (dragging && !finished) currentOnEnd(distance, 0f)
            }
        }
    }
}
