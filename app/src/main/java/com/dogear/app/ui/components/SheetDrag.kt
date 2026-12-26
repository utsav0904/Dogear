package com.dogear.app.ui.components

import androidx.compose.animation.core.animate
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import com.dogear.app.ui.theme.DogearMotion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Keep pointer deltas synchronous. Only the return spring needs a coroutine. */
internal class SheetDrag(private val density: Float, private val scope: CoroutineScope) {
    var offset by mutableFloatStateOf(0f)
        private set
    val fraction get() = offset / (160f * density)
    private var settling: Job? = null

    fun move(delta: Float) {
        settling?.cancel()
        settling = null
        offset = (offset + delta).coerceIn(0f, 160f * density)
    }

    fun release(velocity: Float, dismiss: () -> Unit) {
        val pastThreshold = offset >= 64f * density && velocity > -400f * density
        val flickedDown = offset >= 14f * density && velocity > 650f * density
        if (pastThreshold || flickedDown) {
            dismiss()
        } else if (offset > 0f && settling?.isActive != true) {
            settling = scope.launch {
                animate(offset, 0f, animationSpec = DogearMotion.smoothSpring()) { value, _ ->
                    offset = value.coerceAtLeast(0f)
                }
            }
        }
    }
}

@Composable
internal fun rememberSheetDrag(key: Any? = null): SheetDrag {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current.density
    return remember(key, density) { SheetDrag(density, scope) }
}

@Composable
internal fun Modifier.sheetHandle(drag: SheetDrag, enabled: Boolean, dismiss: () -> Unit): Modifier =
    draggable(
        state = rememberDraggableState { drag.move(it) },
        orientation = Orientation.Vertical,
        enabled = enabled,
        onDragStopped = { velocity -> drag.release(velocity, dismiss) }
    )
