package com.aajli.pdfreader.features.library

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import com.aajli.pdfreader.core.PdfItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Finds every PDF on the device via MediaStore (fast, no folder walking). */
object PdfScanner {

    fun hasAccess(ctx: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Environment.isExternalStorageManager()
        else ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_EXTERNAL_STORAGE) ==
            PackageManager.PERMISSION_GRANTED

    suspend fun scan(ctx: Context): Result<List<PdfItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val base = MediaStore.Files.getContentUri("external")
            val cols = arrayOf(
                MediaStore.Files.FileColumns._ID,
                MediaStore.Files.FileColumns.DISPLAY_NAME,
                MediaStore.Files.FileColumns.SIZE,
                MediaStore.Files.FileColumns.DATE_MODIFIED,
            )
            val out = ArrayList<PdfItem>()
            ctx.contentResolver.query(
                base, cols,
                "${MediaStore.Files.FileColumns.MIME_TYPE}=?", arrayOf("application/pdf"),
                "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC",
            )?.use { c ->
                while (c.moveToNext()) {
                    out += PdfItem(
                        uri = ContentUris.withAppendedId(base, c.getLong(0)),
                        name = c.getString(1) ?: "document.pdf",
                        size = c.getLong(2),
                        modifiedMs = c.getLong(3) * 1000,
                    )
                }
            }
            out
        }
    }
}
