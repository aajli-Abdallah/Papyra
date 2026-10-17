package com.aajli.pdfreader.features.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aajli.pdfreader.ui.Brand

@Composable
fun SearchBar(state: SearchState, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    val onSurface = MaterialTheme.colorScheme.onSurface

    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (state.searching) {
            LinearProgressIndicator(
                progress = { state.progress.toFloat() / state.total.coerceAtLeast(1) },
                modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                color = Brand.Amber,
                trackColor = onSurface.copy(alpha = 0.12f),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                Modifier.weight(1f).clip(CircleShape).background(onSurface.copy(alpha = 0.07f))
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f)) {
                    if (state.query.isEmpty()) Text("Search in this PDF", color = onSurface.copy(alpha = 0.5f))
                    BasicTextField(
                        value = state.query,
                        onValueChange = { state.query = it },
                        singleLine = true,
                        textStyle = TextStyle(color = onSurface, fontSize = 16.sp),
                        cursorBrush = SolidColor(onSurface),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { state.move(1) }),
                        modifier = Modifier.fillMaxWidth().focusRequester(focus),
                    )
                }
                if (state.query.isNotEmpty()) {
                    Text("✕", color = onSurface, modifier = Modifier.clickable { state.query = "" }.padding(start = 8.dp))
                }
            }
            val counter = when {
                state.matches.isEmpty() -> if (state.searching) "…" else if (state.query.isBlank()) "" else "0"
                else -> "${state.current + 1}/${state.matches.size}" + if (state.searching) "+" else ""
            }
            Text(counter, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = onSurface)
            NavButton("▲", "Previous result", state.matches.isNotEmpty()) { state.move(-1) }
            NavButton("▼", "Next result", state.matches.isNotEmpty()) { state.move(1) }
            TextButton(onClick = onClose) { Text("Done") }
        }
        state.status?.let {
            Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.outline)
        }
    }
}

@Composable
private fun NavButton(glyph: String, description: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(36.dp).clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
            .alpha(if (enabled) 1f else 0.35f)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) { Text(glyph, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary) }
}
