package com.aajli.pdfreader.features.library

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.aajli.pdfreader.core.AppInfo
import com.aajli.pdfreader.core.AppState
import com.aajli.pdfreader.core.PdfItem
import com.aajli.pdfreader.core.PdfSharer
import com.aajli.pdfreader.ui.AppHeader
import com.aajli.pdfreader.ui.BtnStyle
import com.aajli.pdfreader.ui.CircleIconButton
import com.aajli.pdfreader.ui.Illustration
import com.aajli.pdfreader.ui.PapyraButton
import com.aajli.pdfreader.ui.SearchPill
import kotlinx.coroutines.launch

@Composable
fun LibraryScreen(app: AppState) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var access by remember { mutableStateOf(PdfScanner.hasAccess(ctx)) }
    var items by remember { mutableStateOf<List<PdfItem>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }

    fun refresh() {
        scope.launch {
            loading = true
            PdfScanner.scan(ctx).fold(
                onSuccess = { items = it; error = null },
                onFailure = { error = it.localizedMessage ?: "Scan failed" },
            )
            loading = false
        }
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        access = ok
        if (ok) refresh()
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { app.open(ctx, PdfItem.fromUri(ctx, it)) }
    }

    // (Re)scan whenever the screen comes back, e.g. after the user granted access in Settings.
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_RESUME) {
                access = PdfScanner.hasAccess(ctx)
                if (access) refresh()
            }
        }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }

    fun requestAccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                ctx.startActivity(
                    Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:${ctx.packageName}"))
                )
            }
        } else permLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    Column(Modifier.fillMaxSize()) {
        AppHeader {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Papyra", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = Color.White)
                    Text(
                        if (access) "${items.size} PDF on your phone" else "Your PDF library",
                        color = Color.White.copy(alpha = 0.75f),
                    )
                }
                if (access) {
                    CircleIconButton("⟳", "Rescan", onClick = { refresh() })
                    Spacer(Modifier.width(8.dp))
                }
                PapyraButton("+ Open", onClick = { picker.launch(arrayOf("application/pdf")) }, style = BtnStyle.Accent, compact = true)
            }
            if (access) {
                Spacer(Modifier.height(16.dp))
                SearchPill(query, { query = it })
            }
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                !access -> Illustration(
                    "📂", "Let Papyra find your PDFs",
                    "Allow file access to list every PDF on your phone, or just use \"+ Open\" to pick one.",
                    Modifier.align(Alignment.Center),
                ) { PapyraButton("Allow access", onClick = { requestAccess() }) }

                error != null -> Illustration("⚠️", "Something went wrong", error ?: "", Modifier.align(Alignment.Center))

                loading && items.isEmpty() -> CircularProgressIndicator(Modifier.align(Alignment.Center))

                else -> {
                    val shown = items.filter { it.name.contains(query, ignoreCase = true) }
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 110.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (shown.isEmpty()) item {
                            Illustration("🔍", "No PDF found", "Try another word, or tap \"+ Open\".")
                        }
                        items(shown, key = { it.uri.toString() }) { pdf ->
                            PdfCard(
                                pdf,
                                onOpen = { app.open(ctx, pdf) },
                                onShare = {
                                    scope.launch {
                                        PdfSharer.share(ctx, pdf).onFailure {
                                            Toast.makeText(ctx, "Cannot share this file", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                            )
                        }
                        item {
                            Text(
                                AppInfo.COPYRIGHT_LINE,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
