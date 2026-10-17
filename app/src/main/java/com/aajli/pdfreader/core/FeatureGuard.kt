package com.aajli.pdfreader.core

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect

/**
 * Crash isolation. Compose cannot try/catch a crashing screen, so instead:
 * - we remember which feature was on screen when the app crashed,
 * - after MAX_CRASHES crashes that feature is disabled on next launch,
 * - the rest of the app keeps working. The user can re-enable it in About.
 */
object FeatureGuard {
    private const val MAX_CRASHES = 2
    private lateinit var prefs: SharedPreferences
    private val active = ArrayList<String>()

    fun init(context: Context) {
        prefs = context.applicationContext.getSharedPreferences("feature_guard", Context.MODE_PRIVATE)
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            current()?.let { prefs.edit().putInt(key(it), crashes(it) + 1).commit() }
            previous?.uncaughtException(t, e)
        }
    }

    private fun key(id: String) = "crash_$id"
    private fun crashes(id: String) = prefs.getInt(key(id), 0)

    fun isEnabled(id: String) = !::prefs.isInitialized || crashes(id) < MAX_CRASHES
    fun reset(id: String) { prefs.edit().remove(key(id)).apply() }
    private fun current(): String? = synchronized(active) { active.lastOrNull() }
    fun enter(id: String) { synchronized(active) { active.add(id) } }
    fun leave(id: String) { synchronized(active) { val i = active.lastIndexOf(id); if (i >= 0) active.removeAt(i) } }
}

/** Wrap any feature screen so the guard knows what was running. */
@Composable
fun Guarded(id: String, content: @Composable () -> Unit) {
    DisposableEffect(id) {
        FeatureGuard.enter(id)
        onDispose { FeatureGuard.leave(id) }
    }
    content()
}
