package app.untitlednotes.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import app.untitlednotes.app
import app.untitlednotes.ui.theme.systemColorScheme
import app.untitlednotes.ui.theme.LocalIsDark
import androidx.compose.runtime.DisposableEffect
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.activity.ComponentActivity
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.graphics.shapes.Morph
import app.untitlednotes.R
import app.untitlednotes.system.Sounds
import app.untitlednotes.ui.components.PredictiveBackPage
import app.untitlednotes.ui.components.rememberHaptics
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/*
 * The hidden screen (tap the version card in About five times).
 *
 * A night sky: stars drift out from the center in a slow spiral. One after the other, some
 * of them slow down and stop at their place in the Untitled mark: the ring, then the sun cap,
 * then the bands from the bottom up. Each star is picked on the same line as its place and
 * still inside it, so it just keeps going and stops: no star appears from nowhere and none
 * flies over one already placed. A soft note per landing, a small chord per finished part.
 * Tap the sky: the stars scatter back into it, then gather again.
 *
 * Colors come from the wallpaper in dark tones (Material You), whatever the app theme.
 */

/** The sky is simulated in a space 300 units wide, scaled to the screen. */
private const val SKY_W = 300f
/** Units of the 108-unit mark (see ic_launcher_foreground) to sky units. */
private const val U = 4.6f
private const val FLOW = 240
private const val STEP_MS = 50L
private const val TRAVEL_MS = 1300f
private const val TAU = (2 * PI).toFloat()
/** Each part's root note in Hz: the ring, the sun cap, then the bands. */
private val partRoots = floatArrayOf(440f, 523.25f, 587.33f, 659.25f, 698.46f, 783.99f)
private val pentatonic = intArrayOf(0, 2, 4, 7, 9)

private fun ease(t: Float) = if (t <= 0f) 0f else if (t >= 1f) 1f else t * t * (3 - 2 * t)
private fun easeOut(t: Float) = if (t <= 0f) 0f else if (t >= 1f) 1f else 1 - (1 - t).pow(3)
/** Settles with one small overshoot, like the app's expressive springs. */
private fun springy(t: Float) = if (t <= 0f) 0f else if (t >= 1f) 1f else 1 - exp(-6 * t) * cos(6 * t) * (1 - t)
/** Shortest signed angle from [b] to [a]. */
private fun angle(a: Float, b: Float): Float = ((a - b + 3 * PI.toFloat()) % TAU) - PI.toFloat()

internal class Star(var a: Float, var r: Float, var v: Float, val s: Float, val tw: Float, val w: Float, val tint: Int) {
    var slot = -1
    /** Thrown back into the sky by a tap: fast at first, slowing down. */
    var free = false
    var a0 = 0f; var r0 = 0f; var da = 0f; var size0 = 0f; var alpha0 = 0f
    var x = 0f; var y = 0f; var k = 0f; var landed = false
}

internal class Slot(val index: Int, val dx: Float, val dy: Float, val part: Int, val kind: Int) {
    val ta = atan2(dy, dx)
    val tr = hypot(dx, dy)
    var star: Star? = null
    var at = 0L
}

internal class Link(val a: Int, val b: Int, val kind: Int)

internal class Sky(val height: Float) {
    val cx = SKY_W / 2
    val cy = height * 0.43f
    private val maxR = hypot(SKY_W, height) / 2 * 1.35f
    private val rnd = Random(System.nanoTime())
    val slots = ArrayList<Slot>()
    val links = ArrayList<Link>()
    private val partEnds = ArrayList<Int>()
    val flow = ArrayList<Star>()

    var start = -1L
    var next = 0
    var doneAt = 0L
    var squishAt = -10_000L
    private var scatterAt = 0L
    private var tapped = false

    init {
        fun path(points: List<Pair<Float, Float>>, closed: Boolean, kind: Int) {
            val first = slots.size
            val part = partEnds.size
            points.forEach { (x, y) -> slots += Slot(slots.size, (x - 54f) * U, (y - 54f) * U, part, kind) }
            for (i in first until slots.size - 1) links += Link(i, i + 1, kind)
            if (closed) links += Link(slots.size - 1, first, kind)
            partEnds += slots.size - 1
        }
        path(List(28) { val a = it / 28f * TAU - TAU / 4; 54f + cos(a) * 23f to 54f + sin(a) * 23f }, true, 0)
        val r = 17.4f
        val a0 = asin((51.9f - 54f) / r)
        path(List(15) { val a = PI.toFloat() - a0 + it / 14f * (PI.toFloat() + 2 * a0); 54f + cos(a) * r to 54f + sin(a) * r }, true, 1)
        // Bands from the bottom up, so the stars of an upper band never fly over a lower one.
        listOf(71.1f, 66f, 60.9f, 55.8f).forEachIndexed { i, y ->
            val half = sqrt(r * r - (y - 54f) * (y - 54f))
            val n = max(3, (half / 3.2f).roundToInt())
            path(List(n + 1) { k -> 54f - half + 2 * half * k / n to y }, false, 5 - i)
        }
        repeat(FLOW) { flow += spawn(true) }
    }

    private fun spawn(anywhere: Boolean) = Star(
        a = rnd.nextFloat() * TAU,
        r = if (anywhere) rnd.nextFloat() * 360f else 2f + rnd.nextFloat() * 8f,
        v = 10f + rnd.nextFloat() * 22f,
        s = 0.4f + rnd.nextFloat(),
        tw = rnd.nextFloat() * 6f,
        w = (if (rnd.nextBoolean()) -1f else 1f) * (0.06f + rnd.nextFloat() * 0.1f),
        tint = rnd.nextInt(5),
    )

    fun tap() { tapped = true }

    private fun capture(t: Long) {
        val slot = slots[next]
        // A star on the same line, still inside its place: it keeps going outward and stops.
        var best: Star? = null
        var score = Float.MAX_VALUE
        flow.forEach { f ->
            if (f.slot >= 0 || f.free || f.r > slot.tr - 6f) return@forEach
            val d = abs(angle(f.a, slot.ta)) * 300f + abs(f.r - slot.tr * 0.55f) * 0.25f
            if (d < score) { score = d; best = f }
        }
        if (best == null) flow.forEach { f ->
            if (f.slot >= 0) return@forEach
            val d = abs(angle(f.a, slot.ta)) * 300f + abs(f.r - slot.tr)
            if (d < score) { score = d; best = f }
        }
        val star = best ?: return
        star.slot = slot.index
        star.a0 = star.a; star.r0 = star.r
        star.da = angle(slot.ta, star.a)
        star.size0 = star.s * (0.6f + star.r / 320f)
        star.alpha0 = min(1f, star.r / 70f) * 0.8f
        star.landed = false
        slot.star = star
        slot.at = t
        next++
    }

    private fun scatter() {
        slots.forEach { s ->
            val f = s.star ?: return@forEach
            f.slot = -1
            f.a = atan2(f.y, f.x); f.r = hypot(f.x, f.y)
            f.v = 60f + rnd.nextFloat() * 60f
            f.free = true; f.landed = false
            s.star = null
        }
        next = 0
        doneAt = 0L
    }

    /** Moves everything to [t]; [onLand] gets each star that just stopped and whether it finished its part. */
    fun step(t: Long, dt: Float, onLand: (Slot, Boolean) -> Unit) {
        if (start < 0) start = t + 400
        if (tapped) {
            tapped = false
            squishAt = t
            scatterAt = t + 160
        }
        if (scatterAt in 1..t) {
            scatterAt = 0L
            scatter()
            start = t + 800
        }
        while (next < slots.size && t - start >= next * STEP_MS) capture(t)
        if (next == slots.size && doneAt == 0L) doneAt = t + TRAVEL_MS.toLong()

        flow.forEach { f ->
            if (f.slot >= 0) {
                val slot = slots[f.slot]
                val q = ((t - slot.at) / TRAVEL_MS).coerceIn(0f, 1f)
                val k = easeOut(q)
                val a = f.a0 + f.da * k
                val r = f.r0 + (slot.tr - f.r0) * k
                f.x = cos(a) * r; f.y = sin(a) * r; f.k = k
                if (q >= 1f && !f.landed) {
                    f.landed = true
                    onLand(slot, slot.index == partEnds[slot.part])
                }
                return@forEach
            }
            if (f.free) f.v = max(10f, f.v - 80f * dt)
            f.r += f.v * dt * (1 + f.r / 140f)
            f.a += f.w * dt
            f.x = cos(f.a) * f.r; f.y = sin(f.a) * f.r
        }
        flow.removeAll { it.slot < 0 && it.r > maxR }
        var inSky = flow.count { it.slot < 0 }
        while (inSky < FLOW) { flow += spawn(false); inSky++ }
    }
}

private class SkyColors(val background: Color, val halo: Color, val bloom: Color, val stars: List<Color>, val parts: List<Color>)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private val bloomShapes = listOf(MaterialShapes.Cookie9Sided, MaterialShapes.Flower, MaterialShapes.Sunny, MaterialShapes.Clover4Leaf)

@Composable
fun EggScreen(version: String, onBack: () -> Unit) {
    val haptic by rememberUpdatedState(rememberHaptics())
    val context = LocalContext.current
    // Wallpaper colors in dark tones: they shine on the black sky even with a light app theme.
    val scheme = remember(context) { systemColorScheme(context, context.app.store.settings, dark = true) }
    // A night sky: light bar icons and no light scrim behind the three-button bar (Android 10+
    // puts one there for a light app theme). The app's own style comes back on the way out.
    val appDark = LocalIsDark.current
    DisposableEffect(context) {
        val activity = context as? ComponentActivity
        val night = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        activity?.enableEdgeToEdge(night, night)
        onDispose {
            val style = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT) { appDark }
            activity?.enableEdgeToEdge(style, style)
        }
    }
    val colors = remember(scheme) {
        SkyColors(
            background = lerp(Color.Black, scheme.primary, 0.012f),
            halo = scheme.primary,
            bloom = scheme.primaryContainer,
            stars = List(5) { lerp(Color(0xFFE6E6EE), scheme.primary, 0.1f + it * 0.05f) },
            parts = listOf(scheme.primary, scheme.tertiary) + List(4) { lerp(scheme.secondary, scheme.tertiary, it / 3f) },
        )
    }
    val morphs = remember { bloomShapes.indices.map { Morph(bloomShapes[it], bloomShapes[(it + 1) % bloomShapes.size]) } }
    val bloomPath = remember { Path() }

    var area by remember { mutableStateOf(Size.Zero) }
    val sky = remember(area) { if (area.width > 0f) Sky(area.height / area.width * SKY_W) else null }
    var now by remember { mutableLongStateOf(0L) }
    var titleShown by remember { mutableStateOf(false) }

    LaunchedEffect(sky) {
        val s = sky ?: return@LaunchedEffect
        var last = -1L
        while (isActive) withFrameMillis { t ->
            val dt = if (last < 0) 0f else min(0.05f, (t - last) / 1000f)
            last = t
            s.step(t, dt) { slot, partDone ->
                val root = partRoots[slot.part]
                // One note every other star: a tune, not a rattle.
                if (slot.index % 2 == 0) Sounds.play(Sounds.Effect.Star, root / 880f * 2f.pow(pentatonic[slot.index / 2 % 5] / 12f))
                if (partDone) {
                    Sounds.play(Sounds.Effect.StarChord, root / 440f)
                    haptic(HapticFeedbackType.SegmentTick)
                }
            }
            now = t
            val show = s.doneAt != 0L && t >= s.doneAt + 300
            if (show != titleShown) titleShown = show
        }
    }

    PredictiveBackPage(onBack) { page ->
        Box(
            page
                .fillMaxSize()
                .background(colors.background)
                .onSizeChanged { area = it.toSize() }
                .pointerInput(sky) {
                    detectTapGestures {
                        sky?.tap()
                        haptic(HapticFeedbackType.ContextClick)
                        Sounds.play(Sounds.Effect.Sparkle)
                    }
                },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val s = sky ?: return@Canvas
                drawSky(s, now, colors, morphs, bloomPath)
            }
            AnimatedVisibility(
                titleShown,
                Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 56.dp),
                enter = fadeIn(tween(700)) + slideInVertically(spring(dampingRatio = 0.6f, stiffness = 300f)) { it / 3 },
                exit = fadeOut(tween(200)),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = scheme.onSurface)
                    Spacer(Modifier.height(8.dp))
                    Surface(shape = CircleShape, color = scheme.secondaryContainer, contentColor = scheme.onSecondaryContainer) {
                        Text(version, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun DrawScope.drawSky(sky: Sky, t: Long, c: SkyColors, morphs: List<Morph>, bloom: Path) {
    val scale = size.width / SKY_W
    withTransform({ scale(scale, scale, Offset.Zero) }) {
        val center = Offset(sky.cx, sky.cy)
        drawCircle(Brush.radialGradient(listOf(c.halo.copy(alpha = 0.035f), Color.Transparent), center, SKY_W * 0.5f), SKY_W * 0.5f, center)

        // Once the mark is complete, a Material shape slowly morphing behind it.
        if (sky.doneAt != 0L && t >= sky.doneAt) {
            val p = (t - sky.doneAt) / 900f
            val squish = if (t - sky.squishAt < 160) 1f - 0.08f * sin((t - sky.squishAt) / 160f * PI.toFloat()) else 1f
            val radius = 138f * springy(min(1f, p)) * squish
            val m = (t - sky.doneAt) / 3200f
            bloom.rewind()
            morphs[floor(m).toInt() % morphs.size].toPath(ease(m - floor(m)), bloom)
            withTransform({
                translate(center.x, center.y)
                rotate((t - sky.doneAt) / 9000f * 57.3f, Offset.Zero)
                scale(radius * 2, radius * 2, Offset.Zero)
                translate(-0.5f, -0.5f)
            }) { drawPath(bloom, c.bloom, alpha = 0.09f * min(1f, p * 2)) }
        }

        sky.links.forEach { l ->
            val a = sky.slots[l.a]
            val b = sky.slots[l.b]
            if (a.star?.landed != true || b.star?.landed != true) return@forEach
            val grow = min(1f, (t - max(a.at, b.at) - TRAVEL_MS) / 350f)
            if (grow <= 0f) return@forEach
            val from = center + Offset(a.dx, a.dy)
            drawLine(c.parts[l.kind], from, from + Offset(b.dx - a.dx, b.dy - a.dy) * grow, strokeWidth = 1f, alpha = 0.5f)
        }

        sky.flow.forEach { f ->
            val twinkle = 0.55f + 0.45f * sin(t / 550f + f.tw)
            val at = center + Offset(f.x, f.y)
            if (f.slot >= 0) {
                // The same dot keeps going: size, brightness and color blend from sky star to logo star.
                val k = f.k
                val tw = twinkle + (0.85f + 0.15f * sin(t / 420f + f.tw) - twinkle) * k
                val color = lerp(c.stars[f.tint], c.parts[sky.slots[f.slot].kind], k)
                if (k > 0.3f) drawCircle(color, 3f, at, alpha = (k - 0.3f) / 0.7f * 0.07f * tw)
                drawCircle(color, f.size0 + (1.6f - f.size0) * k, at, alpha = ((f.alpha0 + (1 - f.alpha0) * k) * tw).coerceIn(0f, 1f))
            } else {
                drawCircle(c.stars[f.tint], f.s * (0.6f + f.r / 320f), at, alpha = (min(1f, f.r / 70f) * twinkle * 0.8f).coerceIn(0f, 1f))
            }
        }
    }
}
