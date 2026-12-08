package app.untitlednotes.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import android.graphics.Matrix
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.SweepGradientShader
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The colors that run round the glow: the theme's, with a faint stretch for the turn to read. */
@Composable
fun glowColors(): List<Color> {
    val c = MaterialTheme.colorScheme
    return listOf(c.primary, c.tertiary, c.secondary, c.primary.copy(alpha = 0.2f), c.primary)
}

/**
 * The app's glow: a soft halo under a crisp line, both in [colors] turning round the border.
 * The quick task wears it while focused, a task while it is swiped away. [glow] (0 to 1) and
 * [spin] (degrees) are read at draw time, so they animate without recomposing. [corner] null
 * draws a pill.
 */
fun Modifier.glow(colors: List<Color>, glow: () -> Float, spin: () -> Float, corner: Dp? = null): Modifier = drawWithCache {
    val mid = size.center
    val shader = SweepGradientShader(mid, colors)
    val brush = ShaderBrush(shader)
    val turn = Matrix()
    val radius = CornerRadius(corner?.toPx() ?: (size.height / 2))
    val thin = 2.dp.toPx()
    val wide = 7.dp.toPx()
    onDrawWithContent {
        drawContent()
        val g = glow()
        if (g > 0f) {
            turn.setRotate(spin(), mid.x, mid.y)
            shader.setLocalMatrix(turn)
            drawRoundRect(brush, Offset(wide / 2, wide / 2), Size(size.width - wide, size.height - wide), radius, alpha = g * 0.22f, style = Stroke(wide))
            drawRoundRect(brush, Offset(thin / 2, thin / 2), Size(size.width - thin, size.height - thin), radius, alpha = g, style = Stroke(thin))
        }
    }
}
