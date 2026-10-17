package com.aajli.pdfreader.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.Closeable

/** One page rendered for export: [widthPt] x [heightPt] are the PDF page size in points (1/72 inch). */
class ExportPage(val bitmap: Bitmap, val widthPt: Int, val heightPt: Int)

/** Thin wrapper around Android's PdfRenderer (one page at a time, so we serialise with a Mutex). */
class PdfDoc private constructor(
    private val pfd: ParcelFileDescriptor,
    private val renderer: PdfRenderer,
) : Closeable {

    val pageCount: Int = renderer.pageCount
    private val mutex = Mutex()
    private val cache = object : LruCache<String, Bitmap>((Runtime.getRuntime().maxMemory() / 8 / 1024).toInt()) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount / 1024
    }

    /** Renders [index] so it fits in maxW x maxH (keeps aspect ratio). */
    suspend fun render(index: Int, maxW: Int, maxH: Int): Bitmap? {
        val key = "$index-$maxW-$maxH"
        cache.get(key)?.let { return it }
        return withContext(Dispatchers.IO) {
            mutex.withLock {
                runCatching {
                    renderer.openPage(index).use { p ->
                        val scale = minOf(maxW.toFloat() / p.width, maxH.toFloat() / p.height)
                        val w = (p.width * scale).toInt().coerceAtLeast(1)
                        val h = (p.height * scale).toInt().coerceAtLeast(1)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(Color.WHITE)
                        p.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        cache.put(key, bmp)
                        bmp
                    }
                }.getOrNull()
            }
        }
    }

    /** Renders a page at about [dpi] (capped so the longest side stays under [maxSide] px) for saving a copy. */
    suspend fun renderForExport(index: Int, dpi: Float = 130f, maxSide: Int = 2200): ExportPage? =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                runCatching {
                    renderer.openPage(index).use { p ->
                        val wPt = p.width
                        val hPt = p.height
                        var scale = dpi / 72f
                        val longest = maxOf(wPt, hPt) * scale
                        if (longest > maxSide) scale = maxSide / maxOf(wPt, hPt).toFloat()
                        val bmp = Bitmap.createBitmap(
                            (wPt * scale).toInt().coerceAtLeast(1),
                            (hPt * scale).toInt().coerceAtLeast(1),
                            Bitmap.Config.ARGB_8888,
                        )
                        bmp.eraseColor(Color.WHITE)
                        p.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                        ExportPage(bmp, wPt, hPt)
                    }
                }.getOrNull()
            }
        }

    override fun close() {
        runCatching { renderer.close() }
        runCatching { pfd.close() }
    }

    companion object {
        suspend fun open(ctx: Context, uri: Uri): Result<PdfDoc> = withContext(Dispatchers.IO) {
            runCatching {
                val pfd = ctx.contentResolver.openFileDescriptor(uri, "r") ?: error("Cannot open this file")
                try {
                    PdfDoc(pfd, PdfRenderer(pfd))
                } catch (e: Throwable) {   // password-protected / corrupt PDF
                    pfd.close()
                    throw e
                }
            }
        }
    }
}
