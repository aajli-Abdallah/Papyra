package com.aajli.pdfreader.features.library

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.aajli.pdfreader.core.AppState
import com.aajli.pdfreader.core.Feature

class LibraryFeature : Feature {
    override val id = "library"
    override val title = "Library"
    override val icon: ImageVector = Icons.Default.Home

    @Composable
    override fun Content(app: AppState) = LibraryScreen(app)
}
