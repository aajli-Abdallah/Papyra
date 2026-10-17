package com.aajli.pdfreader.core

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Shares a PDF through the system share sheet (WhatsApp, Gmail, Drive, Bluetooth...).
 * The file is copied to the app cache and exposed through FileProvider, so every
 * receiving app can read it whatever the original location was.
 */
object PdfSharer {

    suspend fun share(ctx: Context, item: PdfItem): Result<Unit> {
        val uri = withContext(Dispatchers.IO) { runCatching { prepare(ctx, item) } }
            .getOrElse { return Result.failure(it) }
        return runCatching {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, item.name)
                clipData = ClipData.newRawUri(item.name, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(send, "Share ${item.name}")
            if (ctx !is Activity) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(chooser)
        }
    }

    private fun prepare(ctx: Context, item: PdfItem): Uri {
        val dir = File(ctx.cacheDir, "shared").apply {
            mkdirs()
            listFiles()?.forEach { it.delete() }          // keep the cache tiny
        }
        var name = item.name.replace(Regex("[\\\\/:*?\"<>|]"), "_")
        if (!name.endsWith(".pdf", ignoreCase = true)) name += ".pdf"
        val out = File(dir, name)
        ctx.contentResolver.openInputStream(item.uri)?.use { input ->
            out.outputStream().use { input.copyTo(it) }
        } ?: error("Cannot read this file")
        return FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", out)
    }
}
