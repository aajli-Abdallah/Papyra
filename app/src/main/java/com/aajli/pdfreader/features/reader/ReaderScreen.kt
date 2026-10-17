package com.aajli.pdfreader.features.reader

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aajli.pdfreader.core.FeatureGuard
import com.aajli.pdfreader.core.Jump
import com.aajli.pdfreader.core.Guarded
import com.aajli.pdfreader.core.PdfDoc
import com.aajli.pdfreader.core.PdfItem
import com.aajli.pdfreader.core.PdfSharer
import com.aajli.pdfreader.core.ReadingProgress
import com.aajli.pdfreader.features.annotate.AnnotationOverlay
import com.aajli.pdfreader.features.annotate.AnnotationState
import com.aajli.pdfreader.features.annotate.AnnotationToolbar
import com.aajli.pdfreader.features.annotate.SaveCopyFlow
import com.aajli.pdfreader.ui.Brand
import com.aajli.pdfreader.features.gotopage.GoToPageTile
import com.aajli.pdfreader.features.nightmode.NightModeTile
import com.aajli.pdfreader.features.nightmode.NightPrefs
import com.aajli.pdfreader.features.nightmode.invertColors
import com.aajli.pdfreader.features.search.SearchBar
import com.aajli.pdfreader.features.search.SearchEffects
import com.aajli.pdfreader.features.search.SearchHighlights
import com.aajli.pdfreader.features.search.SearchState
import com.aajli.pdfreader.features.search.TextIndex
import com.aajli.pdfreader.ui.ActionTile
import com.aajli.pdfreader.ui.CircleIconButton
import com.aajli.pdfreader.ui.BtnStyle
import com.aajli.pdfreader.ui.LeafShape
import com.aajli.pdfreader.ui.PapyraButton
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun ReaderScreen(item: PdfItem, onClose: () -> Unit, onOpen: (PdfItem) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var doc by remember { mutableStateOf<PdfDoc?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var mode by remember { mutableStateOf(ReaderPrefs.scrollMode(ctx)) }
    var page by remember { mutableIntStateOf(0) }

    // Optional blocks: if one was auto-disabled after crashes, the reader simply runs without it.
    val annotateOn = remember { FeatureGuard.isEnabled("annotate") }
    val searchOn = remember { FeatureGuard.isEnabled("search") }
    val gotoOn = remember { FeatureGuard.isEnabled("gotopage") }
    val nightOn = remember { FeatureGuard.isEnabled("night") }

    // Drawings live in memory only. They are NEVER written into the original PDF and never reappear on it.
    val annotations = remember(item.uri) { AnnotationState() }
    var drawMode by remember { mutableStateOf(false) }
    var showSave by remember { mutableStateOf(false) }
    var showLeave by remember { mutableStateOf(false) }
    var leaveAfterSave by remember { mutableStateOf(false) }

    val search = remember(item.uri) { SearchState() }
    val textIndex = remember(item.uri) { TextIndex(ctx, item.uri) }
    var searchMode by remember { mutableStateOf(false) }

    var night by remember { mutableStateOf(NightPrefs.enabled(ctx)) }
    var jump by remember { mutableStateOf<Jump?>(null) }                 // one scroll request, from search or go-to-page
    LaunchedEffect(search.jump) { search.jump?.let { jump = it } }

    fun requestLeave() {
        if (annotateOn && annotations.hasStrokes) showLeave = true else onClose()
    }
    fun closeSearch() { searchMode = false; search.reset() }

    BackHandler { requestLeave() }
    BackHandler(enabled = searchMode) { closeSearch() }
    BackHandler(enabled = drawMode) { drawMode = false }

    LaunchedEffect(item.uri) {
        PdfDoc.open(ctx, item.uri).fold(
            onSuccess = { d ->
                // v1.2.0 Resume: jump back to the last page read
                page = ReadingProgress.get(ctx, item.uri).coerceIn(0, (d.pageCount - 1).coerceAtLeast(0))
                doc = d
            },
            onFailure = { error = it.localizedMessage ?: "Cannot open this PDF" },
        )
    }
    LaunchedEffect(page, doc) {
        if (doc != null) ReadingProgress.set(ctx, item.uri, page)
    }
    DisposableEffect(doc) {
        val d = doc
        onDispose { d?.close() }
    }
    DisposableEffect(textIndex) { onDispose { textIndex.close() } }

    // search runs only while the search bar is open
    if (searchOn && searchMode) {
        doc?.let { d -> Guarded("search") { SearchEffects(search, textIndex, d.pageCount) } }
    }

    Column(Modifier.fillMaxSize().background(Color(0xFF14152B))) {
        // ---- top: gradient header with rounded bottom corners ----
        Box(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                .background(Brand.HeaderGradient)
        ) {
            Row(
                Modifier.statusBarsPadding().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CircleIconButton("←", "Back", onClick = { requestLeave() })
                Column(Modifier.weight(1f)) {
                    Text(
                        item.name, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        color = Color.White, fontWeight = FontWeight.SemiBold,
                    )
                    doc?.let { d ->
                        val unsaved = annotateOn && annotations.hasStrokes
                        Text(
                            "Page ${page + 1} / ${d.pageCount}" + if (unsaved) "  ·  ✎ unsaved drawing" else "",
                            fontSize = 12.sp, maxLines = 1,
                            color = if (unsaved) Brand.Amber else Color.White.copy(alpha = 0.75f),
                        )
                    }
                }
                if (searchOn && doc != null) {
                    CircleIconButton("🔍", if (searchMode) "Close search" else "Search in this PDF", active = searchMode) {
                        if (searchMode) closeSearch() else { searchMode = true; drawMode = false }
                    }
                }
                if (annotateOn && doc != null) {
                    CircleIconButton(
                        glyph = "✎",
                        description = if (drawMode) "Stop drawing" else "Draw on this PDF",
                        active = drawMode,
                    ) {
                        drawMode = !drawMode
                        if (drawMode) closeSearch()
                    }
                }
                CircleIconButton("↗", "Share") {
                    scope.launch {
                        PdfSharer.share(ctx, item).onFailure {
                            Toast.makeText(ctx, "Cannot share this file", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }

        // ---- middle: the pages ----
        Box(Modifier.weight(1f).fillMaxWidth()) {
            val d = doc
            when {
                error != null -> Text("Error: $error", Modifier.align(Alignment.Center).padding(24.dp), color = Color.White)
                d == null -> CircularProgressIndicator(Modifier.align(Alignment.Center), color = Brand.Amber)
                else -> PdfPages(
                    doc = d,
                    mode = mode,
                    startPage = page,
                    annotations = if (annotateOn) annotations else null,
                    drawing = drawMode,
                    search = if (searchOn && searchMode) search else null,
                    jump = jump,
                    night = nightOn && night && !drawMode,   // night view pauses while drawing: what you draw is what you get
                ) { page = it }
            }
        }

        // ---- bottom: drawing tools OR progress + reading-direction switch ----
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Column(Modifier.navigationBarsPadding().imePadding().padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 12.dp)) {
                if (searchMode && searchOn) {
                    Guarded("search") { SearchBar(search, onClose = { closeSearch() }) }
                } else if (drawMode && annotateOn) {
                    Guarded("annotate") {
                        AnnotationToolbar(annotations, onSave = {
                            if (annotations.hasStrokes) showSave = true
                            else Toast.makeText(ctx, "Draw something first", Toast.LENGTH_SHORT).show()
                        })
                    }
                } else {
                    doc?.let { d ->
                        LinearProgressIndicator(
                            progress = { (page + 1f) / d.pageCount.coerceAtLeast(1) },
                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                            color = Brand.Amber,
                            trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                        )
                        Spacer(Modifier.height(12.dp))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        val tile = Modifier.weight(1f)
                        // one button cycles: vertical -> left to right -> right to left
                        ActionTile(
                            glyph = mode.glyph,
                            label = mode.label,
                            onClick = {
                                val next = mode.next()
                                mode = next
                                ReaderPrefs.setScrollMode(ctx, next)
                            },
                            modifier = tile,
                        )
                        doc?.let { d ->
                            if (gotoOn) Guarded("gotopage") {
                                GoToPageTile(d.pageCount, page, { jump = Jump(it, 0f) }, tile)
                            }
                        }
                        if (nightOn) Guarded("night") {
                            NightModeTile(night, { night = !night; NightPrefs.set(ctx, night) }, tile)
                        }
                    }
                }
            }
        }
    }

    // ---- saving a copy ----
    if (showSave) {
        doc?.let { d ->
            Guarded("annotate") {
                SaveCopyFlow(
                    item = item,
                    doc = d,
                    state = annotations,
                    onDismiss = { showSave = false; leaveAfterSave = false },
                    onSaved = { copy, openCopy ->
                        showSave = false
                        annotations.clear()                 // the drawing now lives in the copy; the original view is clean again
                        if (openCopy) onOpen(PdfItem.fromUri(ctx, copy))
                        else if (leaveAfterSave) onClose()
                        leaveAfterSave = false
                    },
                )
            }
        }
    }

    // ---- leaving with a drawing that is not saved yet ----
    if (showLeave) {
        AlertDialog(
            onDismissRequest = { showLeave = false },
            shape = LeafShape,
            title = { Text("Unsaved drawing") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Your drawing is not saved yet. Your original PDF has not been changed.")
                    Spacer(Modifier.height(4.dp))
                    PapyraButton("Save as a new file", modifier = Modifier.fillMaxWidth(), onClick = {
                        showLeave = false
                        leaveAfterSave = true
                        showSave = true
                    })
                    PapyraButton("Discard the drawing", style = BtnStyle.Ghost, modifier = Modifier.fillMaxWidth(), onClick = {
                        showLeave = false
                        annotations.clear()
                        onClose()
                    })
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showLeave = false }) { Text("Keep editing") } },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PdfPages(
    doc: PdfDoc,
    mode: ScrollMode,
    startPage: Int,
    annotations: AnnotationState?,
    drawing: Boolean,
    search: SearchState?,
    jump: Jump?,
    night: Boolean,
    onPage: (Int) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds()) {
        val w = constraints.maxWidth
        val h = constraints.maxHeight
        // key(mode) rebuilds list + zoom on mode change, restarting at the current page at 1x.
        key(mode) {
            val vertical = mode == ScrollMode.VERTICAL
            val zoom = remember { ZoomState(vertical) }
            zoom.width = w.toFloat()
            zoom.height = h.toFloat()
            zoom.drawing = drawing

            val state = rememberLazyListState(
                initialFirstVisibleItemIndex = startPage.coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0))
            )
            zoom.scrollBy = { state.dispatchRawDelta(it) }
            LaunchedEffect(state) { snapshotFlow { state.firstVisibleItemIndex }.collect(onPage) }

            // search result navigation: go to the page, then (vertical mode) down to the hit
            LaunchedEffect(jump) {
                val j = jump ?: return@LaunchedEffect
                if (!vertical && zoom.isZoomed) zoom.toggle(Offset(w / 2f, h / 2f))   // new page = back to 1x
                state.animateScrollToItem(j.page.coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0)))
                if (vertical) {
                    val info = state.layoutInfo
                    val item = info.visibleItemsInfo.firstOrNull { it.index == j.page }
                    if (item != null) {
                        val target = j.y * item.size - info.viewportSize.height / 3f
                        if (target > 0f) state.animateScrollBy(target)
                    }
                }
            }

            // Pages are re-rendered sharper once zoomed in (capped at 2x width to protect memory).
            val q by remember { derivedStateOf { if (zoom.scale > 1.25f) 2 else 1 } }

            Box(Modifier.fillMaxSize().zoomable(zoom)) {
                if (vertical) {
                    LazyColumn(
                        state = state,
                        userScrollEnabled = !drawing,       // while drawing: 1 finger draws, 2 fingers scroll/zoom
                        contentPadding = PaddingValues(vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            // make the list (height / scale) tall so that, once scaled, it exactly fills the screen
                            .layout { measurable, c ->
                                val s = zoom.scale
                                val p = measurable.measure(
                                    Constraints.fixed(c.maxWidth, (c.maxHeight / s).roundToInt().coerceAtLeast(1))
                                )
                                layout(c.maxWidth, c.maxHeight) { p.place(0, 0) }
                            }
                            .graphicsLayer {
                                scaleX = zoom.scale
                                scaleY = zoom.scale
                                translationX = zoom.tx
                                transformOrigin = TransformOrigin(0f, 0f)
                            },
                    ) {
                        items(doc.pageCount) { PdfPage(doc, it, w * q, Int.MAX_VALUE, true, annotations, drawing, search, night) }
                    }
                } else {
                    val dir = if (mode == ScrollMode.HORIZONTAL_RTL) LayoutDirection.Rtl else LayoutDirection.Ltr
                    CompositionLocalProvider(LocalLayoutDirection provides dir) {
                        LazyRow(
                            state = state,
                            userScrollEnabled = !drawing,
                            flingBehavior = rememberSnapFlingBehavior(state),
                            modifier = Modifier.fillMaxSize().graphicsLayer {
                                scaleX = zoom.scale
                                scaleY = zoom.scale
                                translationX = zoom.tx
                                translationY = zoom.ty
                            },
                        ) {
                            items(doc.pageCount) {
                                Box(Modifier.fillParentMaxSize().padding(12.dp), contentAlignment = Alignment.Center) {
                                    PdfPage(doc, it, w * q, h * q, false, annotations, drawing, search, night)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfPage(
    doc: PdfDoc,
    index: Int,
    renderW: Int,
    renderH: Int,
    vertical: Boolean,
    annotations: AnnotationState?,
    drawing: Boolean,
    search: SearchState?,
    night: Boolean,
) {
    val bmp by produceState<Bitmap?>(null, doc, index, renderW, renderH) { value = doc.render(index, renderW, renderH) }
    val b = bmp
    if (b != null) {
        // The page box has exactly the page's aspect ratio, so the drawing layer (normalised 0..1 coordinates)
        // lines up with the page in every reading direction.
        val aspect = b.width.toFloat() / b.height.toFloat()
        val pageModifier = if (vertical)
            Modifier.padding(horizontal = 12.dp).fillMaxWidth().aspectRatio(aspect).shadow(6.dp, RoundedCornerShape(8.dp), clip = true)
        else Modifier.aspectRatio(aspect)
        Box(pageModifier.invertColors(night)) {
            Image(
                bitmap = b.asImageBitmap(),
                contentDescription = "Page ${index + 1}",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.FillBounds,
            )
            if (search != null) {
                Guarded("search") { SearchHighlights(index, search) }
            }
            if (annotations != null) {
                Guarded("annotate") { AnnotationOverlay(index, annotations, drawing) }
            }
        }
    } else {
        Box(
            if (vertical) Modifier.fillMaxWidth().aspectRatio(0.707f) else Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) { CircularProgressIndicator(color = Brand.Amber) }
    }
}
