package com.aajli.pdfreader.features.search

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color

/** Non-interactive layer drawn on top of one page: every hit in yellow, the selected one in orange. */
@Composable
fun SearchHighlights(page: Int, state: SearchState, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxSize()) {
        val ids = state.pageMatches[page]
        if (ids != null) {
            val cur = state.current
            for (id in ids) {
                val m = state.matches.getOrNull(id) ?: continue
                val color = if (id == cur) Color(0xFFFF8F00).copy(alpha = 0.55f) else Color(0xFFFFD600).copy(alpha = 0.40f)
                for (r in m.rects) {
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(r.left * size.width, r.top * size.height),
                        size = Size(r.width * size.width, r.height * size.height),
                        cornerRadius = CornerRadius(4f, 4f),
                    )
                }
            }
        }
    }
}
