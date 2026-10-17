package com.aajli.pdfreader.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class BtnStyle { Primary, Accent, Ghost }

/** Pill-shaped button: gradient (Primary), amber (Accent) or outlined (Ghost). */
@Composable
fun PapyraButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: BtnStyle = BtnStyle.Primary,
    compact: Boolean = false,
) {
    val bg = modifier.clip(CircleShape)
    val styled = when (style) {
        BtnStyle.Primary -> bg.background(Brand.Gradient)
        BtnStyle.Accent -> bg.background(Brand.Amber)
        BtnStyle.Ghost -> bg.border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
    }
    val fg = when (style) {
        BtnStyle.Primary -> Color.White
        BtnStyle.Accent -> Brand.Indigo
        BtnStyle.Ghost -> MaterialTheme.colorScheme.primary
    }
    Box(
        styled
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = if (compact) 16.dp else 26.dp, vertical = if (compact) 9.dp else 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = fg, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

/** Small translucent round button for gradient headers. [active] turns it amber (e.g. a toggled mode). */
@Composable
fun CircleIconButton(glyph: String, description: String, active: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(if (active) Brand.Amber else Color.White.copy(alpha = 0.18f))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) { Text(glyph, color = if (active) Brand.Indigo else Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
}

/** Gradient header with a curved bottom edge; draws under the status bar. */
@Composable
fun AppHeader(content: @Composable ColumnScope.() -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(CurvedBottomShape(22.dp))
            .background(Brand.HeaderGradient)
    ) {
        Column(
            Modifier.statusBarsPadding().padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 40.dp),
            content = content,
        )
    }
}

@Composable
fun SearchPill(value: String, onChange: (String) -> Unit, hint: String = "Search your PDFs") {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.16f))
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("🔍", fontSize = 14.sp)
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text(hint, color = Color.White.copy(alpha = 0.6f))
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = TextStyle(color = Color.White, fontSize = 16.sp),
                cursorBrush = SolidColor(Color.White),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (value.isNotEmpty()) {
            Text("✕", color = Color.White, modifier = Modifier.clickable { onChange("") }.padding(start = 8.dp))
        }
    }
}

/** Friendly empty / permission / error state. */
@Composable
fun Illustration(
    emoji: String,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    action: @Composable (() -> Unit)? = null,
) {
    Column(
        modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(112.dp).clip(CircleShape).background(Brand.Gradient)
                .border(3.dp, Brand.Amber, CircleShape),
            contentAlignment = Alignment.Center,
        ) { Text(emoji, fontSize = 46.sp) }
        Spacer(Modifier.height(20.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(body, color = MaterialTheme.colorScheme.outline, textAlign = TextAlign.Center)
        if (action != null) {
            Spacer(Modifier.height(20.dp))
            action()
        }
    }
}

/**
 * Big friendly tile for the reader's bottom bar: glyph over label, leaf-shaped corners.
 * [active] fills it with the brand gradient (e.g. night mode switched on).
 */
@Composable
fun ActionTile(
    glyph: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
) {
    val fg = if (active) Color.White else MaterialTheme.colorScheme.onSurface
    val shape = RoundedCornerShape(topStart = 20.dp, topEnd = 8.dp, bottomEnd = 20.dp, bottomStart = 8.dp)
    Column(
        modifier
            .clip(shape)
            .then(
                if (active) Modifier.background(Brand.Gradient)
                else Modifier.background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f))
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 10.dp)
            .semantics { contentDescription = label },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(glyph, color = fg, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(label, color = fg, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
