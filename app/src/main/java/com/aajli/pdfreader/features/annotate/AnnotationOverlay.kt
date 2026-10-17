package com.aajli.pdfreader.features.annotate

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

/**
 * Transparent layer laid exactly on top of one rendered page.
 * Always shows the saved strokes; captures touches only while [drawing] is true.
 */
@Composable
fun AnnotationOverlay(page: Int, state: AnnotationState, drawing: Boolean, modifier: Modifier = Modifier) {
    Canvas(
        modifier.fillMaxSize().pointerInput(page, drawing, state) {
            if (drawing) drawGestures(page, state)
        }
    ) {
        state.strokes[page]?.forEach { drawInk(it, size.width, size.height) }
        if (state.livePage == page && state.livePoints.isNotEmpty()) {
            drawInk(
                Ink(state.liveColor, state.liveWidth, state.liveHighlighter, state.livePoints.toList()),
                size.width, size.height,
            )
        }
    }
}

private suspend fun PointerInputScope.drawGestures(page: Int, state: AnnotationState) {
    val eraseRadius = 22.dp.toPx()
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val w = size.width.toFloat()
        val h = size.height.toFloat()
        if (w <= 0f || h <= 0f) return@awaitEachGesture

        fun norm(o: Offset) = Offset((o.x / w).coerceIn(0f, 1f), (o.y / h).coerceIn(0f, 1f))

        val erasing = state.tool == Tool.ERASER
        var pushed = false
        val start = norm(down.position)
        if (erasing) {
            if (state.erase(page, start.x, start.y, w, h, eraseRadius, !pushed)) pushed = true
        } else {
            state.begin(page, start)
        }
        down.consume()

        var cancelled = false
        while (true) {
            val event = awaitPointerEvent()
            // a second finger = the user wants to zoom: drop the stroke
            if (event.changes.count { it.pressed } > 1) { cancelled = true; break }
            val c = event.changes.firstOrNull { it.id == down.id } ?: break
            if (!c.pressed) break
            if (c.isConsumed) { cancelled = true; break }
            val p = norm(c.position)
            if (erasing) {
                if (state.erase(page, p.x, p.y, w, h, eraseRadius, !pushed)) pushed = true
            } else {
                state.extend(p)
            }
            c.consume()
        }
        if (!erasing) { if (cancelled) state.cancelLive() else state.commit() }
    }
}

private fun DrawScope.drawInk(ink: Ink, w: Float, h: Float) {
    val pts = ink.points
    if (pts.isEmpty()) return
    val base = Color(ink.color)
    val color = if (ink.highlighter) base.copy(alpha = 0.35f) else base
    val width = ink.width * w
    if (pts.size == 1) {
        drawCircle(color, radius = width / 2f, center = Offset(pts[0].x * w, pts[0].y * h))
        return
    }
    val path = Path().apply {
        moveTo(pts[0].x * w, pts[0].y * h)
        for (i in 1 until pts.size - 1) {
            val a = pts[i]
            val b = pts[i + 1]
            quadraticBezierTo(a.x * w, a.y * h, (a.x + b.x) / 2f * w, (a.y + b.y) / 2f * h)
        }
        lineTo(pts.last().x * w, pts.last().y * h)
    }
    drawPath(
        path, color,
        style = Stroke(width, cap = if (ink.highlighter) StrokeCap.Butt else StrokeCap.Round, join = StrokeJoin.Round),
    )
}
