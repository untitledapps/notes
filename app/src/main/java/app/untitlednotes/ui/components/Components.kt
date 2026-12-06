package app.untitlednotes.ui.components

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.untitlednotes.data.AppSettings
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.graphics.vector.ImageVector

val LocalAppSettings = staticCompositionLocalOf { AppSettings() }

/** Haptic feedback that respects the user's "Haptics" setting. */
@Composable
fun rememberHaptics(): (HapticFeedbackType) -> Unit {
    val haptics = LocalHapticFeedback.current
    val enabled = LocalAppSettings.current.haptics
    return remember(haptics, enabled) { { type -> if (enabled) haptics.performHapticFeedback(type) } }
}

// region Shared element plumbing

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedScope = compositionLocalOf<SharedTransitionScope?> { null }
val LocalScreenScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/** Container transform between two composables that share [key] (card -> editor). */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedContainer(key: Any, shape: Shape): Modifier {
    val shared = LocalSharedScope.current ?: return this
    val screen = LocalScreenScope.current ?: return this
    return with(shared) {
        this@sharedContainer.sharedBounds(
            sharedContentState = rememberSharedContentState(key),
            animatedVisibilityScope = screen,
            resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
            clipInOverlayDuringTransition = OverlayClip(shape),
        )
    }
}

/** Shared element that scales its content (used for the note title flying into the editor). */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedText(key: Any): Modifier {
    val shared = LocalSharedScope.current ?: return this
    val screen = LocalScreenScope.current ?: return this
    return with(shared) {
        this@sharedText.sharedBounds(
            sharedContentState = rememberSharedContentState(key),
            animatedVisibilityScope = screen,
            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(),
        )
    }
}
// endregion

/** Spring "squish" when pressed (the expressive touch feedback). */
@Composable
fun Modifier.pressScale(interaction: MutableInteractionSource, pressed: Float = 0.96f): Modifier {
    val isPressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (isPressed) pressed else 1f,
        MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "pressScale",
    )
    return graphicsLayer { scaleX = scale; scaleY = scale }
}

/** Round check used by tasks: outlined circle that fills with a popping check. */
@Composable
fun CheckCircle(checked: Boolean, color: Color, onToggle: () -> Unit, modifier: Modifier = Modifier, label: String? = null) {
    val haptic = rememberHaptics()
    val fill by animateColorAsState(
        if (checked) color else color.copy(alpha = 0f),
        MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "checkFill",
    )
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier
            .size(44.dp)
            .clip(CircleShape)
            .toggleable(checked, interaction, ripple(bounded = false, radius = 22.dp), role = Role.Checkbox) {
                haptic(if (checked) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
                onToggle()
            }
            .then(if (label != null) Modifier.semantics { contentDescription = label } else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .pressScale(interaction, 0.8f)
                .size(24.dp)
                .clip(CircleShape)
                .background(fill)
                .border(2.dp, color, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedVisibility(
                checked,
                enter = popIn(),
                exit = popOut(),
            ) {
                Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.surface, modifier = Modifier.size(16.dp))
            }
        }
    }
}

/**
 * Shape for an item inside a grouped (segmented) list, the Android 16
 * settings style: large outer corners, small inner corners.
 */
fun segmentShape(index: Int, count: Int, outer: Dp = 20.dp, inner: Dp = 4.dp): Shape {
    val top = if (index == 0) outer else inner
    val bottom = if (index == count - 1) outer else inner
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

@Composable
fun SectionHeader(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    icon: ImageVector? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth().padding(start = 8.dp, top = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, Modifier.size(18.dp).padding(end = 2.dp), tint = color)
            Spacer(Modifier.size(6.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, color = color, modifier = Modifier.weight(1f))
        trailing?.invoke()
    }
}
