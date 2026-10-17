package com.aajli.pdfreader.features.search

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive

object SearchEngine {
    /** Scans the document page by page; results (and highlights) appear while it works. */
    suspend fun run(state: SearchState, index: TextIndex, pageCount: Int) {
        state.clearResults()
        val needle = foldQuery(state.query)
        if (needle.isEmpty()) return
        state.total = pageCount
        state.searching = true
        try {
            var anyText = false
            for (p in 0 until pageCount) {
                currentCoroutineContext().ensureActive()
                state.progress = p + 1
                val pt = index.page(p)
                if (pt == null) {
                    state.status = index.error ?: "Search is unavailable for this PDF."
                    return
                }
                if (pt.hasText) anyText = true
                var from = 0
                while (true) {
                    val i = pt.folded.indexOf(needle, from)
                    if (i < 0) break
                    state.add(Match(p, pt.rectsFor(i, i + needle.length)))
                    if (state.current < 0) { state.current = 0; state.jumpToCurrent() }
                    from = i + needle.length
                }
            }
            state.status = when {
                !anyText -> "No text found. This PDF may be made of scanned images."
                state.matches.isEmpty() -> "No results"
                else -> null
            }
        } finally {
            state.searching = false
        }
    }
}

/** Invisible: re-runs the search 350 ms after the user stops typing. */
@Composable
fun SearchEffects(state: SearchState, index: TextIndex, pageCount: Int) {
    LaunchedEffect(state.query) {
        delay(350)
        SearchEngine.run(state, index, pageCount)
    }
}
