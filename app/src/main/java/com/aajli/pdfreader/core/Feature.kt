package com.aajli.pdfreader.core

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector

/** A "block" shown as a bottom tab. Add a feature = implement this + register it. */
interface Feature {
    val id: String
    val title: String
    val icon: ImageVector
    /** Critical features can never be auto-disabled (e.g. About). */
    val critical: Boolean get() = false

    @Composable
    fun Content(app: AppState)
}
