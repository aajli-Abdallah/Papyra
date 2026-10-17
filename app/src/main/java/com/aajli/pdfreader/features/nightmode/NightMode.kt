package com.aajli.pdfreader.features.nightmode

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import com.aajli.pdfreader.ui.ActionTile

/** Night mode block: remembers the on/off choice. */
object NightPrefs {
    private const val FILE = "night_prefs"
    private const val KEY = "enabled"

    fun enabled(ctx: Context): Boolean =
        runCatching { ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY, false) }.getOrDefault(false)

    fun set(ctx: Context, on: Boolean) {
        runCatching { ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(KEY, on).apply() }
    }
}

/**
 * Soft invert: white paper becomes dark gray (~18), black text becomes light gray (~235).
 * Easier on the eyes than a pure 0/255 inversion.
 */
private val NightFilter = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            -0.851f, 0f, 0f, 0f, 235f,
            0f, -0.851f, 0f, 0f, 235f,
            0f, 0f, -0.851f, 0f, 235f,
            0f, 0f, 0f, 1f, 0f,
        )
    )
)

/** Draws this element and everything inside it (page image, drawing, highlights) with night colors. */
fun Modifier.invertColors(enabled: Boolean): Modifier =
    if (!enabled) this
    else drawWithContent {
        val paint = Paint().apply { colorFilter = NightFilter }
        drawIntoCanvas { canvas ->
            canvas.saveLayer(Rect(0f, 0f, size.width, size.height), paint)
            drawContent()
            canvas.restore()
        }
    }

@Composable
fun NightModeTile(on: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    ActionTile(
        glyph = "🌙",
        label = if (on) "Night: on" else "Night mode",
        onClick = onToggle,
        modifier = modifier,
        active = on,
    )
}
