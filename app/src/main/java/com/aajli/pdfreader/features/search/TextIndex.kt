package com.aajli.pdfreader.features.search

import android.content.Context
import android.net.Uri
import androidx.compose.ui.geometry.Rect
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.text.Normalizer
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Lower-case, accent-free, compatibility-folded version of one character ("É" -> "e", "ﬁ" -> "fi"). */
internal fun foldChar(c: Char): String {
    if (c.code < 128) return c.lowercaseChar().toString()
    val n = Normalizer.normalize(c.toString(), Normalizer.Form.NFKD)
    val sb = StringBuilder()
    for (ch in n) if (Character.getType(ch) != Character.NON_SPACING_MARK.toInt()) sb.append(ch)
    return if (sb.isEmpty()) c.lowercaseChar().toString() else sb.toString().lowercase()
}

internal fun foldQuery(q: String): String {
    val sb = StringBuilder()
    for (c in q.trim().replace(Regex("\\s+"), " ")) sb.append(foldChar(c))
    return sb.toString()
}

/** Text of one page, folded for matching, with the position of every original character. */
class PageText(
    val folded: String,
    private val origIdx: IntArray,   // folded index -> original character index
    private val boxes: FloatArray,   // 4 floats (x0,y0,x1,y1, normalised) per original character; NaN = no box
) {
    val hasText: Boolean get() = folded.isNotBlank()

    fun rectsFor(fs: Int, fe: Int): List<Rect> {
        if (fs >= fe || fe > origIdx.size) return emptyList()
        val out = ArrayList<Rect>()
        var l = 0f; var t = 0f; var r = 0f; var b = 0f
        var has = false
        for (o in origIdx[fs]..origIdx[fe - 1]) {
            val x0 = boxes[o * 4]
            if (x0.isNaN()) continue
            val y0 = boxes[o * 4 + 1]; val x1 = boxes[o * 4 + 2]; val y1 = boxes[o * 4 + 3]
            if (y1 <= y0 || x1 <= x0) continue
            if (has && abs((t + b) / 2f - (y0 + y1) / 2f) < 0.6f * (b - t)) {      // same line: grow the box
                l = min(l, x0); r = max(r, x1); t = min(t, y0); b = max(b, y1)
            } else {
                if (has) out += Rect(l - 0.001f, t - 0.002f, r + 0.001f, b + 0.002f)
                l = x0; t = y0; r = x1; b = y1; has = true
            }
        }
        if (has) out += Rect(l - 0.001f, t - 0.002f, r + 0.001f, b + 0.002f)
        return out
    }
}

/** Collects every character of a page together with its position. */
private class Collector : PDFTextStripper() {
    val chars = StringBuilder()
    val boxes = ArrayList<Float>()

    override fun writeString(text: String, textPositions: MutableList<TextPosition>) {
        for (tp in textPositions) {
            val u = tp.unicode ?: continue
            val pw = tp.pageWidth
            val ph = tp.pageHeight
            if (pw <= 0f || ph <= 0f) continue
            val x0 = tp.xDirAdj / pw
            val x1 = (tp.xDirAdj + tp.widthDirAdj) / pw
            val y1 = tp.yDirAdj / ph
            val y0 = (tp.yDirAdj - tp.heightDir) / ph
            for (ch in u) {
                chars.append(ch)
                boxes.add(x0); boxes.add(y0); boxes.add(x1); boxes.add(y1)
            }
        }
    }

    private fun separator() {
        chars.append(' ')
        repeat(4) { boxes.add(Float.NaN) }
    }

    override fun writeWordSeparator() = separator()
    override fun writeLineSeparator() = separator()

    fun toPageText(): PageText {
        val folded = StringBuilder()
        val idx = ArrayList<Int>()
        for (i in chars.indices) {
            for (fc in foldChar(chars[i])) { folded.append(fc); idx.add(i) }
        }
        return PageText(folded.toString(), idx.toIntArray(), boxes.toFloatArray())
    }
}

/**
 * Lazy, cached text extraction for one PDF (PdfBox-Android). Pages are read only when a search needs them.
 * Every failure is caught and turned into [error]: search can break, the reader cannot.
 */
class TextIndex(private val ctx: Context, private val uri: Uri) {
    private val mutex = Mutex()
    private var pdf: PDDocument? = null
    private val cache = HashMap<Int, PageText>()

    @Volatile
    var error: String? = null
        private set

    suspend fun page(index: Int): PageText? = withContext(Dispatchers.IO) {
        mutex.withLock {
            cache[index]?.let { return@withLock it }
            try {
                val doc = pdf ?: open().also { pdf = it }
                val stripper = Collector()
                stripper.startPage = index + 1
                stripper.endPage = index + 1
                stripper.getText(doc)
                stripper.toPageText().also { cache[index] = it }
            } catch (t: Throwable) {
                error = if (t is InvalidPasswordException) "This PDF is password-protected: search is unavailable."
                else "Search is unavailable for this PDF."
                null
            }
        }
    }

    private fun open(): PDDocument {
        PDFBoxResourceLoader.init(ctx.applicationContext)
        val stream = ctx.contentResolver.openInputStream(uri) ?: error("Cannot read this file")
        return stream.use { PDDocument.load(it, MemoryUsageSetting.setupMixed(16L * 1024 * 1024)) }
    }

    fun close() {
        val d = pdf
        pdf = null
        cache.clear()
        if (d != null) Thread { runCatching { d.close() } }.start()
    }
}
