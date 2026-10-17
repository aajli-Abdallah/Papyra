package com.aajli.pdfreader.features.library

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

/** First-page covers for the list. Cached, limited to 2 at a time, and any failure just means "no cover". */
object Thumbnails {
    private val cache = object : LruCache<String, Bitmap>(8 * 1024) {   // ~8 MB
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount / 1024
    }
    private val gate = Semaphore(2)

    suspend fun get(ctx: Context, uri: Uri): Bitmap? {
        val key = uri.toString()
        cache.get(key)?.let { return it }
        return gate.withPermit {
            withContext(Dispatchers.IO) {
                runCatching {
                    ctx.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                        PdfRenderer(pfd).use { r ->
                            if (r.pageCount == 0) null
                            else r.openPage(0).use { p ->
                                val w = 160
                                val h = (w.toFloat() * p.height / p.width).toInt().coerceAtLeast(1)
                                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                                bmp.eraseColor(Color.WHITE)
                                p.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                cache.put(key, bmp)
                                bmp
                            }
                        }
                    }
                }.getOrNull()
            }
        }
    }
}
