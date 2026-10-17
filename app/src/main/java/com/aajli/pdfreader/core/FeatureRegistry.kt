package com.aajli.pdfreader.core

import com.aajli.pdfreader.features.about.AboutFeature
import com.aajli.pdfreader.features.library.LibraryFeature

/**
 * THE place to plug / unplug blocks. Each feature is built inside runCatching,
 * so a feature that fails to even initialise is skipped instead of killing the app.
 */
object FeatureRegistry {
    private val factories: List<() -> Feature> = listOf(
        { LibraryFeature() },
        // { BookmarksFeature() },   <- future blocks go here
        // { SettingsFeature() },
        { AboutFeature() },
    )

    fun tabs(): List<Feature> = factories.mapNotNull { make ->
        runCatching(make).getOrNull()
    }.filter { it.critical || FeatureGuard.isEnabled(it.id) }
}
