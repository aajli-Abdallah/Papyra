package com.aajli.pdfreader.features.annotate

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import com.aajli.pdfreader.core.PdfDoc
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException

/**
 * Saves a FLATTENED copy: every page is rendered as an image, the strokes are drawn on top, and the
 * result is written with Android's built-in PdfDocument (no extra library). The original is never touched.
 */
object PdfExporter {

    suspend fun export(
        ctx: Context,
        doc: PdfDoc,
        inks: Map<Int, List<Ink>>,
        pages: List<Int>,
        dest: Uri,
        onProgress: (done: Int, total: Int) -> Unit,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val pdf = PdfDocument()
        try {
            pages.forEachIndexed { n, index ->
                ensureActive()
                onProgress(n, pages.size)
                val ep = doc.renderForExport(index) ?: error("Cannot render page ${index + 1}")
                val w = ep.widthPt.toFloat()
                val h = ep.heightPt.toFloat()
                val page = pdf.startPage(PdfDocument.PageInfo.Builder(ep.widthPt, ep.heightPt, n + 1).create())
                page.canvas.drawBitmap(ep.bitmap, null, RectF(0f, 0f, w, h), Paint(Paint.FILTER_BITMAP_FLAG))
                inks[index]?.forEach { drawInk(page.canvas, it, w, h) }
                pdf.finishPage(page)
                ep.bitmap.recycle()
            }
            ensureActive()
            ctx.contentResolver.openOutputStream(dest, "w")?.use { pdf.writeTo(it) }
                ?: error("Cannot write to the chosen location")
            verify(ctx, dest, pages.size)        // re-open what we just wrote and check it
            onProgress(pages.size, pages.size)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {          // includes OutOfMemoryError
            Result.failure(t)
        } finally {
            pdf.close()
        }
    }

    /** Size in bytes of a file, -1 if unknown. Used to prove the original did not change. */
    fun fileSize(ctx: Context, uri: Uri): Long = try {
        ctx.contentResolver.openFileDescriptor(uri, "r")?.use { it.statSize } ?: -1L
    } catch (_: Throwable) { -1L }

    /** Opens the saved copy again and checks that it is a readable PDF with the expected page count. */
    private fun verify(ctx: Context, uri: Uri, expectedPages: Int) {
        val pfd = ctx.contentResolver.openFileDescriptor(uri, "r") ?: error("Cannot re-open the saved file")
        pfd.use {
            PdfRenderer(it).use { r ->
                check(r.pageCount == expectedPages) { "The saved file has ${r.pageCount} pages instead of $expectedPages" }
                r.openPage(0).use { p ->
                    val b = Bitmap.createBitmap(48, 64, Bitmap.Config.ARGB_8888)
                    p.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    b.recycle()
                }
            }
        }
    }

    private fun drawInk(canvas: Canvas, ink: Ink, w: Float, h: Float) {
        val pts = ink.points
        if (pts.isEmpty()) return
        val width = ink.width * w
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink.color
            if (ink.highlighter) alpha = 90          // ~35 %, same as on screen
        }
        if (pts.size == 1) {
            paint.style = Paint.Style.FILL
            canvas.drawCircle(pts[0].x * w, pts[0].y * h, width / 2f, paint)
            return
        }
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = width
        paint.strokeJoin = Paint.Join.ROUND
        paint.strokeCap = if (ink.highlighter) Paint.Cap.BUTT else Paint.Cap.ROUND
        val path = Path().apply {
            moveTo(pts[0].x * w, pts[0].y * h)
            for (i in 1 until pts.size - 1) {
                val a = pts[i]
                val b = pts[i + 1]
                quadTo(a.x * w, a.y * h, (a.x + b.x) / 2f * w, (a.y + b.y) / 2f * h)
            }
            lineTo(pts.last().x * w, pts.last().y * h)
        }
        canvas.drawPath(path, paint)
    }
}
