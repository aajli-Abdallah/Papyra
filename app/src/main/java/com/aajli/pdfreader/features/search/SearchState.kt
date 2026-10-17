package com.aajli.pdfreader.features.search

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import com.aajli.pdfreader.core.Jump

/** One hit: the page and its highlight rectangles (normalised 0..1 on the page). */
class Match(val page: Int, val rects: List<Rect>)

@Stable
class SearchState {
    var query by mutableStateOf("")
    val matches = mutableStateListOf<Match>()
    /** page -> indexes in [matches]; lets each page find its own highlights quickly. */
    val pageMatches = mutableStateMapOf<Int, List<Int>>()
    var current by mutableIntStateOf(-1)
    var searching by mutableStateOf(false)
    var progress by mutableIntStateOf(0)
    var total by mutableIntStateOf(1)
    var status by mutableStateOf<String?>(null)
    var jump by mutableStateOf<Jump?>(null)

    fun clearResults() {
        matches.clear()
        pageMatches.clear()
        current = -1
        status = null
        progress = 0
    }

    fun reset() {
        query = ""
        clearResults()
        searching = false
        jump = null
    }

    fun add(m: Match) {
        matches.add(m)
        pageMatches[m.page] = (pageMatches[m.page] ?: emptyList()) + (matches.size - 1)
    }

    fun move(delta: Int) {
        if (matches.isEmpty()) return
        current = (current + delta).mod(matches.size)
        jumpToCurrent()
    }

    fun jumpToCurrent() {
        val m = matches.getOrNull(current) ?: return
        jump = Jump(m.page, m.rects.firstOrNull()?.top ?: 0f)
    }
}
