package com.aajli.pdfreader.features.library

import android.graphics.Bitmap
import android.text.format.Formatter
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aajli.pdfreader.core.PdfItem
import com.aajli.pdfreader.core.ReadingProgress
import com.aajli.pdfreader.ui.Brand
import com.aajli.pdfreader.ui.LeafShape
import java.text.DateFormat
import java.util.Date

@Composable
fun PdfCard(pdf: PdfItem, onOpen: () -> Unit, onShare: () -> Unit) {
    val ctx = LocalContext.current
    val title = pdf.name.replace(Regex("\\.pdf$", RegexOption.IGNORE_CASE), "")
    val meta = buildString {
        append(Formatter.formatShortFileSize(ctx, pdf.size))
        if (pdf.modifiedMs > 0) append("  •  ").append(DateFormat.getDateInstance().format(Date(pdf.modifiedMs)))
    }
    val resumePage = ReadingProgress.get(ctx, pdf.uri)

    Surface(
        shape = LeafShape,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.height(IntrinsicSize.Min).clickable(onClick = onOpen),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // amber "bookmark" edge, echoing the app icon
            Box(Modifier.width(5.dp).fillMaxHeight().background(Brand.Amber))
            Spacer(Modifier.width(12.dp))
            PdfThumb(pdf, Modifier.padding(vertical = 12.dp).size(width = 56.dp, height = 76.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f).padding(vertical = 12.dp)) {
                Text(
                    title, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(4.dp))
                Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                if (resumePage > 0) {
                    Spacer(Modifier.height(6.dp))
                    Box(Modifier.clip(CircleShape).background(Brand.Amber.copy(alpha = 0.28f)).padding(horizontal = 10.dp, vertical = 3.dp)) {
                        Text("▶ Resume · page ${resumePage + 1}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
            Box(
                Modifier.padding(horizontal = 10.dp).size(40.dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                    .clickable(role = Role.Button, onClick = onShare)
                    .semantics { contentDescription = "Share" },
                contentAlignment = Alignment.Center,
            ) { Text("↗", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) }
        }
    }
}

@Composable
private fun PdfThumb(pdf: PdfItem, modifier: Modifier) {
    val ctx = LocalContext.current
    val bmp by produceState<Bitmap?>(null, pdf.uri) { value = Thumbnails.get(ctx, pdf.uri) }
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier.clip(shape).background(Color.White).border(1.dp, Color(0x22000000), shape),
        contentAlignment = Alignment.Center,
    ) {
        val b = bmp
        if (b != null) {
            Image(b.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alignment = Alignment.TopCenter)
        } else {
            Text("PDF", color = Brand.Amber, fontWeight = FontWeight.Black, fontSize = 13.sp)
        }
    }
}
