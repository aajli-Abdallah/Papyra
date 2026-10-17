package com.aajli.pdfreader.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/** Papyra's visual identity in one place. */
object Brand {
    val Indigo = Color(0xFF2B2F77)
    val Violet = Color(0xFF5B4FD6)
    val Amber = Color(0xFFFFB300)
    val Gradient = Brush.linearGradient(listOf(Indigo, Violet))
    val HeaderGradient = Brush.linearGradient(listOf(Color(0xFF1F2262), Color(0xFF5B4FD6)))
}

/** "Leaf" card: big rounded corners on two opposite sides, small on the others. */
val LeafShape = RoundedCornerShape(topStart = 28.dp, topEnd = 8.dp, bottomEnd = 28.dp, bottomStart = 8.dp)

/** Header whose bottom edge is a soft convex curve. */
class CurvedBottomShape(private val curve: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val c = with(density) { curve.toPx() }
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width, size.height - c)
            quadraticBezierTo(size.width / 2f, size.height + c, 0f, size.height - c)
            close()
        }
        return Outline.Generic(path)
    }
}

private val Light = lightColorScheme(
    primary = Brand.Indigo,
    secondary = Brand.Amber,
    background = Color(0xFFF5F4FF),
    surface = Color.White,
    onSurface = Color(0xFF1B1B33),
    outline = Color(0xFF7C7FA8),
)
private val Dark = darkColorScheme(
    primary = Color(0xFFB8BCFF),
    secondary = Brand.Amber,
    background = Color(0xFF0F1020),
    surface = Color(0xFF1A1B30),
    onSurface = Color(0xFFE6E6F5),
    outline = Color(0xFF9396BD),
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}
