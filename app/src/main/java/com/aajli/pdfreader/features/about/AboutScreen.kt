package com.aajli.pdfreader.features.about

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aajli.pdfreader.R
import com.aajli.pdfreader.core.AppInfo
import com.aajli.pdfreader.core.FeatureGuard
import com.aajli.pdfreader.ui.AppHeader
import com.aajli.pdfreader.ui.BtnStyle
import com.aajli.pdfreader.ui.Brand
import com.aajli.pdfreader.ui.LeafShape
import com.aajli.pdfreader.ui.PapyraButton

private fun launch(ctx: Context, intent: Intent) {
    runCatching { ctx.startActivity(intent) }
}

@Composable
fun AboutScreen() {
    val ctx = LocalContext.current
    val version = remember {
        runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "1.0.0"
    }
    var refresh by remember { mutableIntStateOf(0) }   // forces recomposition after "Re-enable"

    Column(Modifier.fillMaxSize()) {
        AppHeader {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(
                    Modifier.size(84.dp).clip(RoundedCornerShape(26.dp)).background(Brand.Indigo)
                        .border(2.dp, Brand.Amber, RoundedCornerShape(26.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(painterResource(R.drawable.ic_launcher_foreground), contentDescription = "Papyra logo", modifier = Modifier.size(84.dp))
                }
                Column {
                    Text("Papyra", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = Color.White)
                    Text("Read every page, your way.", color = Color.White.copy(alpha = 0.8f))
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.clip(CircleShape).background(Brand.Amber).padding(horizontal = 12.dp, vertical = 4.dp)) {
                        Text("v$version", color = Brand.Indigo, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(shape = LeafShape, color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp)) {
                    Text(AppInfo.COPYRIGHT_LINE, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text("Designed & developed by ${AppInfo.AUTHOR}", color = MaterialTheme.colorScheme.outline)
                }
            }

            LinkRow("✉", "Email", AppInfo.EMAIL) {
                launch(ctx, Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${AppInfo.EMAIL}")))
            }
            LinkRow("</>", "GitHub", AppInfo.GITHUB.removePrefix("https://")) {
                launch(ctx, Intent(Intent.ACTION_VIEW, Uri.parse(AppInfo.GITHUB)))
            }
            LinkRow("🌐", "Website", AppInfo.WEBSITE.removePrefix("https://")) {
                launch(ctx, Intent(Intent.ACTION_VIEW, Uri.parse(AppInfo.WEBSITE)))
            }

            Surface(shape = LeafShape, color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Modules", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    listOf("library" to "Library (PDF scan)", "reader" to "Reader", "annotate" to "Drawing & save copy", "search" to "Search in PDF", "gotopage" to "Go to page", "night" to "Night mode").forEach { (id, label) ->
                        val on = remember(refresh) { FeatureGuard.isEnabled(id) }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(Modifier.size(10.dp).clip(CircleShape).background(if (on) Color(0xFF2E7D32) else Color(0xFFC62828)))
                            Text("$label — ${if (on) "active" else "disabled after crashes"}", Modifier.weight(1f))
                            if (!on) PapyraButton("Re-enable", onClick = { FeatureGuard.reset(id); refresh++ }, style = BtnStyle.Ghost, compact = true)
                        }
                    }
                    Text(
                        "A re-enabled module comes back after restarting the app.",
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline,
                    )
                }
            }
        }
    }
}

@Composable
private fun LinkRow(glyph: String, label: String, value: String, onClick: () -> Unit) {
    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.clickable(onClick = onClick).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                Modifier.size(42.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) { Text(glyph, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) }
            Column(Modifier.weight(1f)) {
                Text(label, fontWeight = FontWeight.Bold)
                Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
            }
            Text("›", fontSize = 24.sp, color = Brand.Amber)
        }
    }
}
