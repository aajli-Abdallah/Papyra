package com.aajli.pdfreader.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aajli.pdfreader.core.AppState
import com.aajli.pdfreader.core.Feature
import com.aajli.pdfreader.core.FeatureRegistry
import com.aajli.pdfreader.core.Guarded
import com.aajli.pdfreader.features.reader.ReaderScreen

@Composable
fun Root(app: AppState) {
    val tabs = remember { FeatureRegistry.tabs() }
    var selected by rememberSaveable { mutableIntStateOf(0) }
    val opened = app.opened
    val ctx = LocalContext.current

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        if (opened != null) {
            key(opened.uri) {   // a different file (e.g. a freshly saved copy) = a brand-new reader
                Guarded("reader") {
                    ReaderScreen(opened, onClose = { app.opened = null }, onOpen = { app.open(ctx, it) })
                }
            }
        } else {
            tabs.getOrNull(selected)?.let { f -> Guarded(f.id) { f.Content(app) } }
            FloatingNav(
                tabs, selected, { selected = it },
                Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 12.dp),
            )
        }
    }
}

/** Floating pill navigation: the selected tab expands and shows its label. */
@Composable
private fun FloatingNav(tabs: List<Feature>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 14.dp,
    ) {
        Row(Modifier.padding(6.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)) {
            tabs.forEachIndexed { i, f ->
                val sel = i == selected
                Row(
                    Modifier
                        .clip(CircleShape)
                        .then(if (sel) Modifier.background(Brand.Gradient) else Modifier)
                        .clickable(role = Role.Tab) { onSelect(i) }
                        .animateContentSize()
                        .padding(horizontal = if (sel) 20.dp else 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                ) {
                    Icon(f.icon, contentDescription = f.title, tint = if (sel) Color.White else MaterialTheme.colorScheme.outline)
                    if (sel) Text(f.title, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
