package com.aajli.pdfreader.features.annotate

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aajli.pdfreader.ui.BtnStyle
import com.aajli.pdfreader.ui.Brand
import com.aajli.pdfreader.ui.PapyraButton

@Composable
fun AnnotationToolbar(state: AnnotationState, onSave: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                Modifier.weight(1f).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f)).padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ToolButton("✎", "Pen", state.tool == Tool.PEN, Modifier.weight(1f)) { state.tool = Tool.PEN }
                ToolButton("🖍", "Highlighter", state.tool == Tool.HIGHLIGHTER, Modifier.weight(1f)) { state.tool = Tool.HIGHLIGHTER }
                ToolButton("⌫", "Eraser", state.tool == Tool.ERASER, Modifier.weight(1f)) { state.tool = Tool.ERASER }
            }
            Box(
                Modifier.size(40.dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f))
                    .alpha(if (state.canUndo) 1f else 0.35f)
                    .clickable(enabled = state.canUndo, role = Role.Button) { state.undo() }
                    .semantics { contentDescription = "Undo" },
                contentAlignment = Alignment.Center,
            ) { Text("↩", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface) }
            PapyraButton("Save", onClick = onSave, style = BtnStyle.Accent, compact = true)
        }

        if (state.tool == Tool.ERASER) {
            Text("Touch a stroke to erase it", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.outline)
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PALETTE.forEach { c ->
                        val sel = state.color == c
                        Box(
                            Modifier.size(28.dp).clip(CircleShape).background(Color(c))
                                .border(if (sel) 3.dp else 1.dp, if (sel) Brand.Amber else Color(0x33000000), CircleShape)
                                .clickable(role = Role.RadioButton) { state.color = c }
                                .semantics { contentDescription = "Color" },
                        )
                    }
                }
                Spacer(Modifier.width(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(8.dp, 14.dp, 20.dp).forEachIndexed { level, dot ->
                        val sel = state.sizeLevel == level
                        Box(
                            Modifier.size(32.dp).clip(CircleShape)
                                .background(if (sel) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else Color.Transparent)
                                .clickable(role = Role.RadioButton) { state.sizeLevel = level }
                                .semantics { contentDescription = "Size ${level + 1}" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(Modifier.size(dot).clip(CircleShape).background(Color(state.color).copy(alpha = if (state.tool == Tool.HIGHLIGHTER) 0.5f else 1f)))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolButton(glyph: String, label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.clip(CircleShape)
            .then(if (selected) Modifier.background(Brand.Gradient) else Modifier)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 9.dp)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Text(glyph, fontSize = 18.sp, color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface)
    }
}
