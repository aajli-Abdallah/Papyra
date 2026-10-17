package com.aajli.pdfreader.features.reader

import android.content.Context

enum class ScrollMode(val glyph: String, val label: String) {
    VERTICAL("↕", "Vertical"),
    HORIZONTAL("→", "Left → Right"),
    HORIZONTAL_RTL("←", "Right → Left");

    /** One button cycles through the directions. */
    fun next(): ScrollMode = entries[(ordinal + 1) % entries.size]
}

/** Remembers the user's reading direction. */
object ReaderPrefs {
    private const val FILE = "reader_prefs"
    private const val KEY = "scroll_mode"

    fun scrollMode(ctx: Context): ScrollMode =
        runCatching {
            ScrollMode.valueOf(
                ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY, null) ?: ScrollMode.VERTICAL.name
            )
        }.getOrDefault(ScrollMode.VERTICAL)

    fun setScrollMode(ctx: Context, mode: ScrollMode) {
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString(KEY, mode.name).apply()
    }
}
