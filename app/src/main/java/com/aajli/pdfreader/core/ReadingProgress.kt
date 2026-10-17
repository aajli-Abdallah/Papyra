package com.aajli.pdfreader.core

import android.content.Context
import android.net.Uri

/** v1.2.0 "Resume": remembers the last page read of every PDF. Pure storage, no UI. */
object ReadingProgress {
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("reading_progress", Context.MODE_PRIVATE)

    /** Zero-based page index, 0 if never opened. */
    fun get(ctx: Context, uri: Uri): Int =
        runCatching { prefs(ctx).getInt(uri.toString(), 0) }.getOrDefault(0)

    fun set(ctx: Context, uri: Uri, page: Int) {
        runCatching { prefs(ctx).edit().putInt(uri.toString(), page).apply() }
    }
}
