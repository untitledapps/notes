package app.untitlednotes.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private const val DURATION_MS = 1300
private const val PIECES = 34

/** One burst: [origin] in the drawing area's coordinates, [colors] picked at random per piece. */
data class Burst(val id: Int, val origin: Offset, val colors: List<Color>)

private class Piece(
    val vx: Float, // px/s
    val vy: Float, // px/s (negative = up)
    val spin: Float, // degrees/s
    val size: Float, // dp
    val round: Boolean,
    val color: Color,
)

/**
 * A small confetti burst from [Burst.origin] (the check box of the task just
 * completed), mostly upwards, falling back with gravity. Pure drawing on a
 * Canvas: it never takes touches.
 */
@Composable
fun ConfettiBurst(burst: Burst?, modifier: Modifier = Modifier) {
    if (burst == null || burst.colors.isEmpty()) return
    val progress = remember { Animatable(1f) }
    val pieces = remember(burst.id) {
        val r = Random(burst.id * 31 + 7)
        List(PIECES) {
            // Angles between up-left and up-right, a few straight sideways.
            val angle = Math.toRadians(200.0 + r.nextDouble() * 140.0)
            val speed = 700f + r.nextFloat() * 900f
            Piece(
                vx = (cos(angle) * speed).toFloat(),
                vy = (sin(angle) * speed).toFloat(),
                spin = r.nextFloat() * 900f - 450f,
                size = 5f + r.nextFloat() * 6f,
                round = r.nextFloat() < 0.35f,
                color = burst.colors[r.nextInt(burst.colors.size)],
            )
        }
    }
    LaunchedEffect(burst.id) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(DURATION_MS, easing = LinearEasing))
    }
    // Read in a derived state: the burst recomposes once when it ends, not on every frame
    // (the frames only redraw the Canvas, which reads the progress itself).
    val over by remember { derivedStateOf { progress.value >= 1f } }
    if (over) return

    Canvas(modifier.fillMaxSize()) {
        val t = progress.value * DURATION_MS / 1000f
        val gravity = 2400f
        val fade = ((1f - progress.value) / 0.35f).coerceIn(0f, 1f)
        for (p in pieces) {
            // Air drag slows the flight a little over time.
            val drag = 1f - 0.35f * t
            val x = burst.origin.x + p.vx * t * drag
            val y = burst.origin.y + p.vy * t * drag + 0.5f * gravity * t * t
            val s = p.size * density
            rotate(p.spin * t, Offset(x, y)) {
                if (p.round) {
                    drawCircle(p.color.copy(alpha = fade), s / 2f, Offset(x, y))
                } else {
                    drawRoundRect(p.color.copy(alpha = fade), Offset(x - s / 2f, y - s / 4f), Size(s, s / 2f), CornerRadius(s * 0.1f))
                }
            }
        }
    }
}
