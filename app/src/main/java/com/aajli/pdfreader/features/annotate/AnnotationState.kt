package com.aajli.pdfreader.features.annotate

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import kotlin.math.hypot

/** Everything drawn on one document (in memory only: the original PDF and its view are never altered)  + the current tool settings + undo history. */
@Stable
class AnnotationState {
    val strokes = mutableStateMapOf<Int, List<Ink>>()

    var tool by mutableStateOf(Tool.PEN)
    var color by mutableIntStateOf(PALETTE[1])
    var sizeLevel by mutableIntStateOf(1)

    /** Changes on every edit (used for autosave). */
    var version by mutableIntStateOf(0)
    var canUndo by mutableStateOf(false)

    // stroke being drawn right now
    val livePoints = mutableStateListOf<Offset>()
    var livePage by mutableIntStateOf(-1)
    var liveColor = 0
    var liveWidth = 0f
    var liveHighlighter = false

    private val undoStack = ArrayDeque<Pair<Int, List<Ink>>>()

    val hasStrokes: Boolean get() = strokes.values.any { it.isNotEmpty() }
    val annotatedPages: List<Int> get() = strokes.filter { it.value.isNotEmpty() }.keys.sorted()
    fun snapshot(): Map<Int, List<Ink>> = strokes.toMap()

    /** Forget every stroke (after saving a copy, or when the user discards the drawing). */
    fun clear() {
        cancelLive()
        strokes.clear()
        undoStack.clear()
        bump()
    }

    // ---- drawing ----
    fun begin(page: Int, p: Offset) {
        liveColor = color
        liveWidth = widthFor(tool, sizeLevel)
        liveHighlighter = tool == Tool.HIGHLIGHTER
        livePoints.clear()
        livePoints.add(p)
        livePage = page
    }

    fun extend(p: Offset) {
        if (livePage < 0 || livePoints.isEmpty()) return
        val last = livePoints.last()
        val dx = p.x - last.x
        val dy = p.y - last.y
        if (dx * dx + dy * dy > 1e-8f) livePoints.add(p)
    }

    fun commit() {
        if (livePage < 0) return
        val page = livePage
        val before = strokes[page] ?: emptyList()
        pushUndo(page, before)
        strokes[page] = before + Ink(liveColor, liveWidth, liveHighlighter, livePoints.toList())
        cancelLive()
        bump()
    }

    fun cancelLive() {
        livePoints.clear()
        livePage = -1
    }

    // ---- eraser: removes every stroke touched by the finger ----
    fun erase(page: Int, x: Float, y: Float, wPx: Float, hPx: Float, radiusPx: Float, firstInGesture: Boolean): Boolean {
        val list = strokes[page] ?: return false
        val keep = list.filterNot { hits(it, x, y, wPx, hPx, radiusPx) }
        if (keep.size == list.size) return false
        if (firstInGesture) pushUndo(page, list)
        if (keep.isEmpty()) strokes.remove(page) else strokes[page] = keep
        bump()
        return true
    }

    private fun hits(ink: Ink, x: Float, y: Float, wPx: Float, hPx: Float, r: Float): Boolean {
        val px = x * wPx
        val py = y * hPx
        val pts = ink.points
        if (pts.size == 1) return hypot(pts[0].x * wPx - px, pts[0].y * hPx - py) < r
        for (i in 1 until pts.size) {
            val ax = pts[i - 1].x * wPx; val ay = pts[i - 1].y * hPx
            val bx = pts[i].x * wPx;     val by = pts[i].y * hPx
            val dx = bx - ax; val dy = by - ay
            val len2 = dx * dx + dy * dy
            val t = if (len2 == 0f) 0f else (((px - ax) * dx + (py - ay) * dy) / len2).coerceIn(0f, 1f)
            if (hypot(ax + t * dx - px, ay + t * dy - py) < r) return true
        }
        return false
    }

    // ---- undo ----
    fun undo() {
        val (page, previous) = undoStack.removeLastOrNull() ?: return
        if (previous.isEmpty()) strokes.remove(page) else strokes[page] = previous
        bump()
    }

    private fun pushUndo(page: Int, list: List<Ink>) {
        undoStack.addLast(page to list)
        if (undoStack.size > 100) undoStack.removeFirst()
    }

    private fun bump() {
        version++
        canUndo = undoStack.isNotEmpty()
    }
}
