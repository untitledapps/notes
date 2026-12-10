package app.untitlednotes.ui.settings

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import app.untitlednotes.R
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandVertically
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import app.untitlednotes.system.Sounds
import kotlin.math.roundToInt
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.material3.LocalTextStyle
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.unit.dp
import app.untitlednotes.ui.components.PredictiveBackPage
import app.untitlednotes.ui.components.followBounce
import app.untitlednotes.ui.components.pullBounce
import app.untitlednotes.ui.components.rememberEdgeBounce
import app.untitlednotes.ui.components.SectionHeader
import app.untitlednotes.ui.components.rememberHaptics
import app.untitlednotes.ui.components.segmentShape
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Slider

/** Full-screen sub page with a back arrow, predictive back and a lazy body. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsPage(
    title: String,
    onBack: () -> Unit,
    state: LazyListState = rememberLazyListState(),
    actions: @Composable RowScope.() -> Unit = {},
    floating: @Composable () -> Unit = {},
    content: LazyListScope.() -> Unit,
) {
    // Pulling a settings page to the right bounces it back (nothing to swipe to).
    val bounce = rememberEdgeBounce(canPullRight = { true })
    PredictiveBackPage(onBack) { pageModifier ->
        Surface(pageModifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            Column {
                TopAppBar(
                    title = { Text(title) },
                    navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) } },
                    actions = actions,
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        scrolledContainerColor = MaterialTheme.colorScheme.surface,
                    ),
                )
                Box(Modifier.fillMaxSize().pullBounce(bounce).followBounce(bounce)) {
                    LazyColumn(
                        Modifier.fillMaxSize(),
                        state = state,
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 120.dp),
                        content = content,
                    )
                    Box(
                        Modifier.align(Alignment.BottomEnd).windowInsetsPadding(WindowInsets.navigationBars).padding(16.dp),
                    ) { floating() }
                }
            }
        }
    }
}

/**
 * Drop-down settings sections: each one is a header card (icon, title, short
 * summary, rotating chevron) that unfolds its rows below. Open sections are
 * remembered while the screen lives.
 */
@Stable
class SettingsSections(open: List<String>) {
    val open = mutableStateListOf<String>().apply { addAll(open) }
    /** Icon per section title. */
    var meta: Map<String, ImageVector> = emptyMap()
    /** The list the sections live in: an opened section scrolls into the middle of it. */
    var list: LazyListState? = null

    /**
     * Brings an opened section into view once its rows are laid out: centered when the whole
     * card fits on screen, else its header near the top.
     */
    private suspend fun focus(title: String, rows: Int, margin: Int) {
        val state = list ?: return
        // The rows appear on the next frames (and another section may fold above it).
        repeat(2) { withFrameNanos { } }
        val info = state.layoutInfo
        val card = info.visibleItemsInfo.filter { it.key == "s-$title" || (it.key as? String)?.startsWith("s-$title-") == true }
        val header = card.firstOrNull { it.key == "s-$title" } ?: return
        val viewport = info.viewportEndOffset - info.viewportStartOffset
        val height = card.last().let { it.offset + it.size } - header.offset
        val top = if (card.size == rows + 1 && height < viewport) (viewport - height) / 2 else margin
        state.animateScrollBy((header.offset - info.viewportStartOffset - top).toFloat(), MotionSpring)
    }

    /** A section to open and bring into view as soon as it's drawn (asked from another screen). */
    private var reveal by mutableStateOf<String?>(null)

    /** Opens [title] alone and scrolls to it. */
    fun openAndReveal(title: String) {
        open.clear()
        open.add(title)
        reveal = title
    }

    /** Opening a section folds the one open before: one at a time. */
    fun toggle(title: String) {
        if (!open.remove(title)) {
            open.clear()
            open.add(title)
        }
    }

    /** A drop-down section: header card, then its rows when open. */
    fun LazyListScope.section(title: String, vararg rows: @Composable () -> Unit) {
        val expanded = title in open
        val icon = meta[title] ?: Icons.AutoMirrored.Rounded.KeyboardArrowRight
        item(key = "s-$title") {
            val haptic = rememberHaptics()
            val scope = rememberCoroutineScope()
            val margin = with(LocalDensity.current) { 8.dp.roundToPx() }
            val rotation by animateFloatAsState(if (expanded) 180f else 0f, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "chevron")
            // Cleared once in view: clearing it first would stop this effect before it scrolls.
            LaunchedEffect(reveal) { if (reveal == title) { focus(title, rows.size, margin); reveal = null } }
            val bottom by animateDpAsState(if (expanded) 4.dp else 24.dp, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "corner")
            Surface(
                onClick = {
                    haptic(HapticFeedbackType.SegmentTick)
                    toggle(title)
                    if (title in open) scope.launch { focus(title, rows.size, margin) }
                },
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = bottom, bottomEnd = bottom),
                color = if (expanded) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.animateItem().fillMaxWidth().padding(top = 10.dp, bottom = 2.dp),
            ) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.size(40.dp)) {
                        Icon(icon, null, Modifier.padding(9.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                    Spacer(Modifier.width(16.dp))
                    Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Icon(Icons.Rounded.ExpandMore, if (expanded) stringResource(R.string.collapse) else stringResource(R.string.expand), Modifier.rotate(rotation), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (expanded) {
            rows.forEachIndexed { i, row ->
                item(key = "s-$title-$i") {
                    Surface(
                        shape = segmentShape(i + 1, rows.size + 1),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.animateItem().fillMaxWidth().padding(bottom = 2.dp),
                    ) { row() }
                }
            }
        }
    }

    companion object {
        val Saver = listSaver<SettingsSections, String>(save = { it.open.toList() }, restore = { SettingsSections(it) })
    }
}

private val MotionSpring = androidx.compose.animation.core.spring<Float>(dampingRatio = 0.9f, stiffness = 300f)

@Composable
fun rememberSettingsSections(meta: Map<String, ImageVector>): SettingsSections =
    rememberSaveable(saver = SettingsSections.Saver) { SettingsSections(emptyList()) }.also { it.meta = meta }

/** A titled group of rows drawn as one segmented card. */
fun LazyListScope.settingsGroup(title: String, vararg rows: @Composable () -> Unit) {
    item(key = "g-$title") { SectionHeader(title, Modifier.animateItem()) }
    rows.forEachIndexed { i, row ->
        item(key = "g-$title-$i") {
            Surface(
                shape = segmentShape(i, rows.size),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.animateItem().fillMaxWidth().padding(bottom = 2.dp),
            ) { row() }
        }
    }
}

/**
 * Rows of a module turned off: still shown, so you see what the module offers, but greyed and
 * not usable until the module is turned back on. The list still scrolls over them; a tap only
 * gives a short "no" buzz.
 */
@Composable
fun DisabledWhen(off: Boolean, content: @Composable () -> Unit) {
    val alpha by animateFloatAsState(if (off) 0.38f else 1f, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "dim")
    val haptic by rememberUpdatedState(rememberHaptics())
    Box(
        Modifier
            .graphicsLayer { this.alpha = alpha }
            .then(
                if (!off) Modifier
                else Modifier
                    .semantics { disabled() }
                    // Only the lift of a tap is taken (moves are left alone, so the list scrolls):
                    // without it no switch, button or chip of the row reacts.
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            var tap = true
                            while (true) {
                                val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                                if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) tap = false
                                if (!change.pressed) {
                                    change.consume()
                                    if (tap) haptic(HapticFeedbackType.Reject)
                                    break
                                }
                            }
                        }
                    },
            ),
    ) { content() }
}

/**
 * A row's title, with a small "?" after it when the option needs explaining ([help]): tapping
 * it unfolds the explanation under the title, tapping again folds it. Rows stay short to read.
 */
@Composable
fun HelpTitle(title: String, help: String?, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onSurface) {
    var open by rememberSaveable(title) { mutableStateOf(false) }
    val haptic = rememberHaptics()
    val aboutTitle = stringResource(R.string.about_setting, title)
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = color, modifier = Modifier.weight(1f, fill = false))
            if (help != null) {
                Box(
                    Modifier
                        .padding(start = 4.dp)
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable(onClickLabel = if (open) stringResource(R.string.hide_explanation) else stringResource(R.string.explain), role = Role.Button) {
                            haptic(HapticFeedbackType.SegmentTick)
                            open = !open
                        }
                        .semantics { contentDescription = aboutTitle },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.AutoMirrored.Outlined.HelpOutline, null, Modifier.size(18.dp),
                        tint = if (open) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (help != null) {
            AnimatedVisibility(
                open,
                enter = expandVertically(MaterialTheme.motionScheme.fastSpatialSpec()) + fadeIn(),
                exit = shrinkVertically(MaterialTheme.motionScheme.fastSpatialSpec()) + fadeOut(),
            ) {
                Text(
                    help, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp, bottom = 4.dp),
                )
            }
        }
    }
}

@Composable
fun SettingRow(
    title: String,
    subtitle: String? = null,
    enabled: Boolean = true,
    help: String? = null,
    onClick: (() -> Unit)? = null,
    /** Set for rows ending in a switch: the whole row is then read and toggled as that switch. */
    checked: Boolean? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(
                when {
                    onClick == null || !enabled -> Modifier
                    checked != null -> Modifier.toggleable(checked, role = Role.Switch) { onClick() }
                    else -> Modifier.clickable(onClick = onClick)
                },
            )
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val alpha = if (enabled) 1f else 0.38f
        Column(Modifier.weight(1f)) {
            HelpTitle(title, help, color = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha))
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha))
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(12.dp))
            trailing()
        }
    }
}

@Composable
fun SwitchRow(title: String, subtitle: String? = null, checked: Boolean, enabled: Boolean = true, help: String? = null, onChange: (Boolean) -> Unit) {
    val haptic = rememberHaptics()
    val set = { v: Boolean -> haptic(if (v) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff); onChange(v) }
    SettingRow(title, subtitle, enabled, help, onClick = { set(!checked) }, checked = checked) {
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

@Composable
fun NavRow(title: String, subtitle: String? = null, enabled: Boolean = true, onClick: () -> Unit) {
    SettingRow(title, subtitle, enabled, onClick = onClick) {
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Title on top, segmented choices below (for 2 to 4 options). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> ChoiceRow(title: String, options: List<T>, selected: T, label: @Composable (T) -> String, help: String? = null, onSelect: (T) -> Unit) {
    val haptic = rememberHaptics()
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp)) {
        HelpTitle(title, help)
        BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 12.dp)) {
            // Narrow buttons (small screen, large text): no check mark, its room goes to the label.
            val roomy = maxWidth / options.size >= 150.dp
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                options.forEachIndexed { i, option ->
                    SegmentedButton(
                        selected = option == selected,
                        onClick = { haptic(HapticFeedbackType.SegmentTick); onSelect(option) },
                        shape = SegmentedButtonDefaults.itemShape(i, options.size),
                        icon = { if (roomy) SegmentedButtonDefaults.Icon(option == selected) },
                    ) {
                        // On a narrow screen or with large text, the label shrinks a little before it is cut.
                        Text(
                            label(option), maxLines = 1, overflow = TextOverflow.Ellipsis,
                            autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = LocalTextStyle.current.fontSize),
                        )
                    }
                }
            }
        }
    }
}

/** Title + slider (0…1 range by default); [onRelease] runs when the finger lifts. */
@Composable
fun SliderRow(
    title: String,
    value: Float,
    help: String? = null,
    range: ClosedFloatingPointRange<Float> = 0f..1f,
    /** Number of stops between the ends (0 = continuous). */
    steps: Int = 0,
    label: @Composable (Float) -> String,
    onRelease: () -> Unit = {},
    onChange: (Float) -> Unit,
) {
    val haptic = rememberHaptics()
    // Stepped sliders tick (sound + haptic) each time they land on a new stop.
    fun stop(v: Float) = if (steps > 0) ((v - range.start) / (range.endInclusive - range.start) * (steps + 1)).roundToInt() else 0
    var lastStop by remember { mutableIntStateOf(stop(value)) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            HelpTitle(title, help, Modifier.weight(1f))
            Text(label(value), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
        Slider(
            value = value,
            onValueChange = { v ->
                val s = stop(v)
                if (steps > 0 && s != lastStop) {
                    lastStop = s
                    haptic(HapticFeedbackType.SegmentFrequentTick)
                    Sounds.play(Sounds.Effect.Tick)
                }
                onChange(v)
            },
            valueRange = range,
            steps = steps,
            onValueChangeFinished = onRelease,
        )
    }
}
