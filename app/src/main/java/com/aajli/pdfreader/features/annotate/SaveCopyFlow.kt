package com.aajli.pdfreader.features.annotate

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aajli.pdfreader.core.PdfDoc
import com.aajli.pdfreader.core.PdfItem
import com.aajli.pdfreader.core.PdfSharer
import com.aajli.pdfreader.ui.BtnStyle
import com.aajli.pdfreader.ui.LeafShape
import com.aajli.pdfreader.ui.PapyraButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class Stage { CHOOSE, PICKING, EXPORTING, DONE, ERROR }

private fun deleteQuietly(ctx: Context, uri: Uri) {
    runCatching { DocumentsContract.deleteDocument(ctx.contentResolver, uri) }
}

/**
 * choose pages -> system "Save as" (you pick folder + name) -> export with progress ->
 * verification report -> open / share the copy.
 *
 * The original PDF is only ever READ. [onSaved] is called when the flow ends after a successful save
 * (openCopy = the user asked to open the new file); [onDismiss] when it ends without saving.
 */
@Composable
fun SaveCopyFlow(
    item: PdfItem,
    doc: PdfDoc,
    state: AnnotationState,
    onDismiss: () -> Unit,
    onSaved: (copy: Uri, openCopy: Boolean) -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var stage by remember { mutableStateOf(Stage.CHOOSE) }
    var progress by remember { mutableStateOf(0 to 1) }
    var message by remember { mutableStateOf("") }
    var report by remember { mutableStateOf("") }
    var savedName by remember { mutableStateOf("") }
    var target by remember { mutableStateOf<Uri?>(null) }
    var pages by remember { mutableStateOf<List<Int>>(emptyList()) }
    var job by remember { mutableStateOf<Job?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri == null) {
            onDismiss()
        } else {
            target = uri
            progress = 0 to pages.size
            stage = Stage.EXPORTING
            job = scope.launch {
                val before = withContext(Dispatchers.IO) { PdfExporter.fileSize(ctx, item.uri) }
                val result = PdfExporter.export(ctx, doc, state.snapshot(), pages, uri) { d, t -> progress = d to t }
                if (result.isSuccess) {
                    val after = withContext(Dispatchers.IO) { PdfExporter.fileSize(ctx, item.uri) }
                    savedName = PdfItem.fromUri(ctx, uri).name
                    report = "✓ Verified: ${pages.size} page(s) saved and readable\n" +
                        if (before >= 0 && before == after) "✓ Your original file is unchanged"
                        else "⚠ Could not confirm that the original is unchanged"
                    stage = Stage.DONE
                } else {
                    val t = result.exceptionOrNull()
                    deleteQuietly(ctx, uri)
                    message = if (t is OutOfMemoryError)
                        "Not enough memory for this document. Try \"Annotated pages only\"."
                    else t?.localizedMessage ?: "Saving failed."
                    stage = Stage.ERROR
                }
            }
        }
    }

    fun start(selected: List<Int>) {
        pages = selected
        stage = Stage.PICKING
        val base = item.name.replace(Regex("\\.pdf$", RegexOption.IGNORE_CASE), "")
        picker.launch("$base-annotated.pdf")
    }

    val annotated = state.annotatedPages

    when (stage) {
        Stage.PICKING -> Unit

        Stage.CHOOSE -> AlertDialog(
            onDismissRequest = onDismiss,
            shape = LeafShape,
            title = { Text("Save as a new file") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("You will choose the folder and the name next. Your original PDF stays exactly as it is.")
                    if (doc.pageCount > 60) {
                        Text(
                            "Big document: saving the full file takes longer and needs more memory.",
                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.outline,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    PapyraButton("Whole document · ${doc.pageCount} pages", onClick = { start((0 until doc.pageCount).toList()) },
                        modifier = Modifier.fillMaxWidth())
                    PapyraButton("Annotated pages only · ${annotated.size}", onClick = { start(annotated) },
                        style = BtnStyle.Ghost, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        )

        Stage.EXPORTING -> AlertDialog(
            onDismissRequest = {},
            shape = LeafShape,
            title = { Text("Saving…") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Page ${(progress.first + 1).coerceAtMost(progress.second)} / ${progress.second}")
                    LinearProgressIndicator(
                        progress = { progress.first.toFloat() / progress.second.coerceAtLeast(1) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = {
                    job?.cancel()
                    target?.let { deleteQuietly(ctx, it) }
                    onDismiss()
                }) { Text("Cancel") }
            },
        )

        Stage.DONE -> AlertDialog(
            onDismissRequest = { target?.let { onSaved(it, false) } },
            shape = LeafShape,
            title = { Text("Copy saved ✓") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(savedName, fontWeight = FontWeight.Bold)
                    Text(report)
                    Spacer(Modifier.height(4.dp))
                    PapyraButton("Open the copy", onClick = { target?.let { onSaved(it, true) } }, modifier = Modifier.fillMaxWidth())
                    PapyraButton("Share the copy", style = BtnStyle.Ghost, modifier = Modifier.fillMaxWidth(), onClick = {
                        target?.let { uri -> scope.launch { PdfSharer.share(ctx, PdfItem.fromUri(ctx, uri)) } }
                    })
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { target?.let { onSaved(it, false) } }) { Text("Done") } },
        )

        Stage.ERROR -> AlertDialog(
            onDismissRequest = onDismiss,
            shape = LeafShape,
            title = { Text("Could not save") },
            text = { Text(message) },
            confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
        )
    }
}
