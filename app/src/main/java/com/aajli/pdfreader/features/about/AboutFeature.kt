package com.aajli.pdfreader.features.about

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.aajli.pdfreader.core.AppState
import com.aajli.pdfreader.core.Feature

class AboutFeature : Feature {
    override val id = "about"
    override val title = "About"
    override val icon: ImageVector = Icons.Default.Info
    override val critical = true   // can never be disabled: it holds the recovery switches

    @Composable
    override fun Content(app: AppState) = AboutScreen()
}
