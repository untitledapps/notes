package app.untitlednotes.ui

import app.untitlednotes.app

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.untitlednotes.R
import app.untitlednotes.data.AppStore
import app.untitlednotes.system.Reliability
import app.untitlednotes.ui.components.enterStagger

/**
 * First launch: what the app is, then the two things Android needs for
 * reminders to arrive on time (notifications, no battery restriction).
 */
@Composable
fun Onboarding(store: AppStore) {
    val context = LocalContext.current
    var notifications by remember { mutableStateOf(Reliability.notificationsAllowed(context)) }
    var battery by remember { mutableStateOf(Reliability.batteryUnrestricted(context)) }
    LifecycleResumeEffect(Unit) {
        notifications = Reliability.notificationsAllowed(context)
        battery = Reliability.batteryUnrestricted(context)
        onPauseOrDispose { }
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { notifications = it }
    val logo = remember { Animatable(0.4f) }
    LaunchedEffect(Unit) { logo.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 220f)) }

    Column(
        Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(24.dp))
        Image(
            painterResource(R.drawable.ic_launcher_foreground), null,
            Modifier
                .graphicsLayer { scaleX = logo.value; scaleY = logo.value; alpha = logo.value.coerceIn(0f, 1f) }
                .size(200.dp),
            // The bare mark, in the text color of the current theme.
            colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurface),
        )
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.displaySmall, modifier = Modifier.enterStagger(1))
        Text(
            stringResource(R.string.tagline),
            style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center, modifier = Modifier.padding(top = 12.dp).enterStagger(2),
        )
        Spacer(Modifier.height(36.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Step(
                Icons.Outlined.Notifications, stringResource(R.string.notifications),
                stringResource(R.string.onboarding_notifications),
                done = notifications, modifier = Modifier.enterStagger(3),
            ) {
                if (Reliability.canAskForNotifications) ask.launch(Reliability.NOTIFICATION_PERMISSION)
                else Reliability.openNotificationSettings(context)
            }
            Step(
                Icons.Outlined.BatteryChargingFull, stringResource(R.string.battery),
                stringResource(R.string.onboarding_battery),
                done = battery, modifier = Modifier.enterStagger(4),
            ) { Reliability.openBattery(context) }
        }
        Spacer(Modifier.height(36.dp))
        Button(
            // A new install has nothing new to show: "What's new" waits for the next version.
            onClick = { store.updateSettings { it.copy(onboarded = true, lastSeenVersion = context.app.versionName) } },
            modifier = Modifier.fillMaxWidth().height(56.dp).enterStagger(5),
        ) { Text(if (notifications && battery) stringResource(R.string.get_started) else stringResource(R.string.continue_anyway), style = MaterialTheme.typography.titleMedium) }
        Text(
            stringResource(R.string.onboarding_later),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center, modifier = Modifier.padding(top = 12.dp),
        )
    }
}

@Composable
private fun Step(icon: ImageVector, title: String, body: String, done: Boolean, modifier: Modifier = Modifier, onAllow: () -> Unit) {
    Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = modifier.fillMaxWidth()) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.Top) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.size(48.dp)) {
                Icon(icon, null, Modifier.padding(12.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
                AnimatedContent(
                    done,
                    transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.8f)) togetherWith fadeOut() },
                    modifier = Modifier.padding(top = 12.dp),
                    label = "step",
                ) { ok ->
                    if (ok) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.task_done), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                    } else {
                        FilledTonalButton(onClick = onAllow) { Text(stringResource(R.string.allow)) }
                    }
                }
            }
        }
    }
}
