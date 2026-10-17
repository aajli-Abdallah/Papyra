package com.aajli.pdfreader.features.gotopage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.aajli.pdfreader.ui.ActionTile
import com.aajli.pdfreader.ui.BtnStyle
import com.aajli.pdfreader.ui.LeafShape
import com.aajli.pdfreader.ui.PapyraButton

/**
 * Go-to-page block: a tile for the reader's bottom bar + its own dialog.
 * It only reports a zero-based page index through [onGo]; it knows nothing about how the reader scrolls.
 */
@Composable
fun GoToPageTile(pageCount: Int, current: Int, onGo: (Int) -> Unit, modifier: Modifier = Modifier) {
    var show by remember { mutableStateOf(false) }
    ActionTile(glyph = "#", label = "Go to page", onClick = { show = true }, modifier = modifier)
    if (show) {
        GoToPageDialog(
            pageCount = pageCount,
            current = current,
            onDismiss = { show = false },
            onGo = { show = false; onGo(it) },
        )
    }
}

@Composable
private fun GoToPageDialog(pageCount: Int, current: Int, onDismiss: () -> Unit, onGo: (Int) -> Unit) {
    var text by remember { mutableStateOf("") }
    val target = text.toIntOrNull()
    val valid = target != null && target in 1..pageCount
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = LeafShape,
        title = { Text("Go to page") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("This PDF has $pageCount pages. You are on page ${current + 1}.")
                OutlinedTextField(
                    value = text,
                    onValueChange = { v -> if (v.length <= 6 && v.all { it.isDigit() }) text = v },
                    singleLine = true,
                    label = { Text("Page (1 – $pageCount)") },
                    isError = text.isNotEmpty() && !valid,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { if (valid) onGo(target!! - 1) }),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PapyraButton("First page", onClick = { onGo(0) }, style = BtnStyle.Ghost, compact = true)
                    PapyraButton("Last page", onClick = { onGo(pageCount - 1) }, style = BtnStyle.Ghost, compact = true)
                }
            }
        },
        confirmButton = { TextButton(onClick = { if (valid) onGo(target!! - 1) }, enabled = valid) { Text("Go") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
