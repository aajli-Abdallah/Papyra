package com.aajli.pdfreader.core

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel

data class PdfItem(val uri: Uri, val name: String, val size: Long = 0, val modifiedMs: Long = 0) {
    companion object {
        fun fromUri(ctx: Context, uri: Uri): PdfItem {
            var name = uri.lastPathSegment ?: "document.pdf"
            var size = 0L
            runCatching {
                ctx.contentResolver.query(uri, null, null, null, null)?.use { c ->
                    if (c.moveToFirst()) {
                        c.getColumnIndex(OpenableColumns.DISPLAY_NAME).takeIf { it >= 0 }?.let { name = c.getString(it) }
                        c.getColumnIndex(OpenableColumns.SIZE).takeIf { it >= 0 }?.let { size = c.getLong(it) }
                    }
                }
            }
            return PdfItem(uri, name, size)
        }
    }
}

/** Tiny shared state; survives rotation. Features talk to each other only through this. */
class AppState : ViewModel() {
    var opened by mutableStateOf<PdfItem?>(null)

    fun open(ctx: Context, item: PdfItem) {
        if (FeatureGuard.isEnabled("reader")) opened = item
        else Toast.makeText(ctx, "Reader is disabled after repeated crashes. Re-enable it in About.", Toast.LENGTH_LONG).show()
    }
}
