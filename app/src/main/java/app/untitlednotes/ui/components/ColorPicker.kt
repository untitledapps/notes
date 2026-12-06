package app.untitlednotes.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.FormatColorReset
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import app.untitlednotes.R
import app.untitlednotes.ui.theme.Accent
import app.untitlednotes.ui.theme.colors
import app.untitlednotes.ui.theme.swatch

/** The color wheel's hues, every 30°, back to red at the end. */
private fun hues(lightness: Float) = (0..12).map { Color.hsl(it * 30f % 360f, 0.75f, lightness) }

private val rainbow = Brush.sweepGradient(hues(0.6f))
private val hueTrack = Brush.horizontalGradient(hues(0.55f))

/** Base colors first, custom color picker at the end of the row. */
@Composable
fun AccentPicker(selected: Accent, onSelect: (Accent) -> Unit, modifier: Modifier = Modifier) {
    val haptic = rememberHaptics()
    var showCustom by remember { mutableStateOf(false) }
    LazyRow(modifier, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(Accent.presets) { accent ->
            Swatch(
                selected = accent == selected,
                label = accentName(accent),
                background = if (accent.isNone) MaterialTheme.colorScheme.surfaceContainerHighest else accent.swatch(),
                onClick = { haptic(HapticFeedbackType.SegmentTick); onSelect(accent) },
            ) { isSel ->
                when {
                    isSel -> Icon(Icons.Rounded.Check, null, tint = if (accent.isNone) MaterialTheme.colorScheme.onSurface else Color.White)
                    accent.isNone -> Icon(Icons.Rounded.FormatColorReset, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                }
            }
        }
        item {
            val custom = !selected.isPreset
            Swatch(
                selected = custom,
                label = stringResource(R.string.custom_color),
                background = if (custom) selected.swatch() else Color.Transparent,
                brush = if (custom) null else rainbow,
                onClick = { haptic(HapticFeedbackType.SegmentTick); showCustom = true },
            ) {
                Icon(Icons.Rounded.Colorize, null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
    }
    if (showCustom) {
        ColorPickerDialog(
            initial = if (selected.isNone) Accent(200f) else selected,
            onDismiss = { showCustom = false },
            onPick = { onSelect(it); showCustom = false },
        )
    }
}

@Composable
private fun Swatch(
    selected: Boolean,
    label: String,
    background: Color,
    onClick: () -> Unit,
    brush: Brush? = null,
    content: @Composable (Boolean) -> Unit,
) {
    val ring by animateDpAsState(if (selected) 3.dp else 0.dp, MaterialTheme.motionScheme.fastSpatialSpec(), label = "ring")
    val scale by animateFloatAsState(if (selected) 1f else 0.84f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "scale")
    Box(
        Modifier
            .size(46.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .then(if (brush != null) Modifier.background(brush) else Modifier.background(background))
            .border(ring, MaterialTheme.colorScheme.onSurface, CircleShape)
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { content(selected) }
}

/** Hue + vividness picker. Tones for light/dark are derived automatically. */
@Composable
fun ColorPickerDialog(initial: Accent, onDismiss: () -> Unit, onPick: (Accent) -> Unit) {
    var hue by remember { mutableFloatStateOf(initial.hue) }
    var vivid by remember { mutableFloatStateOf(initial.vivid) }
    val accent = Accent(hue, vivid)
    val c = accent.colors()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.custom_color)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                // Live preview of how a card looks with this color.
                Surface(shape = RoundedCornerShape(20.dp), color = c.container, contentColor = c.onContainer, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(stringResource(R.string.preview), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.accent_text), style = MaterialTheme.typography.labelLarge, color = c.strong)
                    }
                }
                Text(stringResource(R.string.hue), style = MaterialTheme.typography.labelLarge)
                GradientSlider(
                    label = stringResource(R.string.hue),
                    value = hue / 360f,
                    onValueChange = { hue = it * 360f },
                    brush = hueTrack,
                    thumb = accent.swatch(),
                )
                Text(stringResource(R.string.vividness), style = MaterialTheme.typography.labelLarge)
                GradientSlider(
                    label = stringResource(R.string.vividness),
                    value = (vivid - 0.15f) / 0.85f,
                    onValueChange = { vivid = 0.15f + it * 0.85f },
                    brush = Brush.horizontalGradient(listOf(Color.hsl(hue, 0.1f, 0.55f), Color.hsl(hue, 0.75f, 0.55f))),
                    thumb = accent.swatch(),
                )
            }
        },
        confirmButton = { TextButton(onClick = { onPick(accent) }) { Text(stringResource(R.string.apply)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun GradientSlider(label: String, value: Float, onValueChange: (Float) -> Unit, brush: Brush, thumb: Color) {
    val haptic = rememberHaptics()
    BoxWithConstraints(Modifier.fillMaxWidth().height(36.dp)) {
        val width = constraints.maxWidth.toFloat()
        fun set(x: Float) = onValueChange((x / width).coerceIn(0f, 1f))
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(36.dp)
                // Screen readers see a slider moved in steps of 5%.
                .semantics {
                    contentDescription = label
                    progressBarRangeInfo = ProgressBarRangeInfo(value.coerceIn(0f, 1f), 0f..1f, steps = 19)
                    setProgress { onValueChange(it.coerceIn(0f, 1f)); true }
                }
                .clip(CircleShape)
                .pointerInput(width) { detectTapGestures { set(it.x); haptic(HapticFeedbackType.SegmentTick) } }
                .pointerInput(width) { detectDragGestures(onDragStart = { set(it.x) }) { change, _ -> change.consume(); set(change.position.x) } },
        ) { drawRect(brush) }
        val thumbSize = 28.dp
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .offset(x = (maxWidth - thumbSize) * value.coerceIn(0f, 1f))
                .size(thumbSize)
                .shadow(4.dp, CircleShape)
                .background(thumb, CircleShape)
                .border(3.dp, Color.White, CircleShape),
        )
    }
}

/** Small colored dot button (used in toolbars to show/change the current accent). */
@Composable
fun AccentDot(accent: Accent, onClick: () -> Unit) {
    val name = stringResource(R.string.color_named, accentName(accent))
    Box(
        Modifier.size(48.dp).clip(CircleShape).clickable(onClickLabel = stringResource(R.string.change_color), role = Role.Button, onClick = onClick)
            .semantics { contentDescription = name },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(22.dp).clip(CircleShape)
                .then(if (accent.isNone) Modifier.border(2.dp, MaterialTheme.colorScheme.outline, CircleShape) else Modifier.background(accent.swatch())),
        )
    }
}

/** What a screen reader calls a color. */
@Composable
fun accentName(accent: Accent): String = when (accent) {
    Accent.None -> stringResource(R.string.color_default)
    Accent.Red -> stringResource(R.string.color_red)
    Accent.Orange -> stringResource(R.string.color_orange)
    Accent.Yellow -> stringResource(R.string.color_yellow)
    Accent.Green -> stringResource(R.string.color_green)
    Accent.Teal -> stringResource(R.string.color_teal)
    Accent.Blue -> stringResource(R.string.color_blue)
    Accent.Purple -> stringResource(R.string.color_purple)
    Accent.Pink -> stringResource(R.string.color_pink)
    else -> stringResource(R.string.custom_color)
}
