package com.aajli.pdfreader.features.reader

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged

/**
 * Pinch / double-tap zoom state.
 *
 * vertical = true : the whole list is scaled from its top-left corner. One finger still scrolls the list
 *                   (and pans sideways when zoomed); two fingers zoom and pan.
 * vertical = false: the current page is scaled from the center; when zoomed, one finger pans the page
 *                   (page flipping is blocked until zoom returns to 1x).
 */
@Stable
class ZoomState(val vertical: Boolean) {
    var scale by mutableFloatStateOf(1f)
    var tx by mutableFloatStateOf(0f)
    var ty by mutableFloatStateOf(0f)

    /** Viewport size in px, set by the screen. */
    var width = 0f
    var height = 0f

    /** True while the pen is active: one finger draws, two fingers zoom/pan. */
    var drawing = false

    /** Scrolls the vertical list by [it] layout px. Set by the screen. */
    var scrollBy: (Float) -> Unit = {}

    val isZoomed: Boolean get() = scale > 1.01f

    fun transform(zoomChange: Float, pan: Offset, centroid: Offset, multiTouch: Boolean) {
        val s = scale
        val s2 = (s * zoomChange).coerceIn(1f, MAX)
        if (vertical) {
            tx = (centroid.x - (centroid.x - tx) * s2 / s + pan.x).coerceIn(-(s2 - 1f) * width, 0f)
            if (s2 != s) scrollBy(centroid.y / s - centroid.y / s2)   // keep the point under the fingers fixed
            if (multiTouch) scrollBy(-pan.y / s2)
        } else {
            val cx = width / 2f
            val cy = height / 2f
            val lx = (s2 - 1f) * width / 2f
            val ly = (s2 - 1f) * height / 2f
            tx = ((centroid.x - cx) - (centroid.x - cx - tx) * s2 / s + pan.x).coerceIn(-lx, lx)
            ty = ((centroid.y - cy) - (centroid.y - cy - ty) * s2 / s + pan.y).coerceIn(-ly, ly)
        }
        scale = s2
        if (s2 <= 1f) { tx = 0f; ty = 0f }
    }

    fun toggle(at: Offset) {
        if (isZoomed) transform(1f / scale, Offset.Zero, Offset(width / 2f, height / 2f), false)
        else transform(DOUBLE_TAP_ZOOM, Offset.Zero, at, false)
    }

    companion object {
        const val MAX = 4f
        const val DOUBLE_TAP_ZOOM = 2.5f
    }
}

fun Modifier.zoomable(z: ZoomState): Modifier = this
    .pointerInput(z) {
        awaitEachGesture {
            // Initial pass: we see touches before the list/pager does, and may keep them for ourselves.
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val multi = event.changes.count { it.pressed } > 1
                if (multi || (z.isZoomed && !z.drawing)) {
                    val zoomChange = event.calculateZoom()
                    val pan = event.calculatePan()
                    if (zoomChange != 1f || pan != Offset.Zero) {
                        z.transform(zoomChange, pan, event.calculateCentroid(), multi)
                        if (multi || !z.vertical) {
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    }
                }
            } while (event.changes.any { it.pressed })
        }
    }
    .pointerInput(z) { detectTapGestures(onDoubleTap = { if (!z.drawing) z.toggle(it) }) }
