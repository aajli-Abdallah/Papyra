package com.aajli.pdfreader.features.annotate

import androidx.compose.ui.geometry.Offset

enum class Tool { PEN, HIGHLIGHTER, ERASER }

/**
 * One drawn stroke. Points are NORMALISED to the page (0..1 on both axes) and [width] is a fraction of
 * the page width, so a stroke stays glued to the page at any zoom, screen size or export resolution.
 */
class Ink(val color: Int, val width: Float, val highlighter: Boolean, val points: List<Offset>)

/** Ink colours (ARGB). */
val PALETTE: List<Int> = listOf(
    0xFF111111.toInt(),  // black
    0xFF1E5BFF.toInt(),  // blue
    0xFFE53935.toInt(),  // red
    0xFF2E7D32.toInt(),  // green
    0xFFFFD600.toInt(),  // yellow (great for the highlighter)
)

private val PEN_WIDTHS = listOf(0.0022f, 0.0040f, 0.0080f)
private val MARKER_WIDTHS = listOf(0.014f, 0.022f, 0.034f)

fun widthFor(tool: Tool, level: Int): Float =
    (if (tool == Tool.HIGHLIGHTER) MARKER_WIDTHS else PEN_WIDTHS)[level.coerceIn(0, 2)]
