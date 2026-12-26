package app.untitlednotes.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.untitlednotes.R
import app.untitlednotes.app
import app.untitlednotes.data.AppStore
import app.untitlednotes.system.Reliability
import io.github.untitledapps.kit.welcome.Welcome
import io.github.untitledapps.kit.welcome.WelcomeCard
import io.github.untitledapps.kit.welcome.WelcomeScreen

/**
 * First launch: what the app is, then the two things Android needs for
 * reminders to arrive on time (notifications, no battery restriction).
 */
@Composable
fun Onboarding(store: AppStore, welcome: Welcome) {
    val context = LocalContext.current
    var notifications by remember { mutableStateOf(Reliability.notificationsAllowed(context)) }
    var battery by remember { mutableStateOf(Reliability.batteryUnrestricted(context)) }
    LifecycleResumeEffect(Unit) {
        notifications = Reliability.notificationsAllowed(context)
        battery = Reliability.batteryUnrestricted(context)
        onPauseOrDispose { }
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { notifications = it }
    WelcomeScreen(
        welcome,
        logo = R.drawable.ic_launcher_foreground,
        name = stringResource(R.string.app_name),
        tagline = stringResource(R.string.tagline),
        cards = listOf(
            WelcomeCard(Icons.Outlined.Notifications, stringResource(R.string.notifications), stringResource(R.string.onboarding_notifications), notifications) {
                if (Reliability.canAskForNotifications) ask.launch(Reliability.NOTIFICATION_PERMISSION)
                else Reliability.openNotificationSettings(context)
            },
            WelcomeCard(Icons.Outlined.BatteryChargingFull, stringResource(R.string.battery), stringResource(R.string.onboarding_battery), battery) {
                Reliability.openBattery(context)
            },
        ),
        later = stringResource(R.string.onboarding_later),
        // A new install has nothing new to show: "What's new" waits for the next version.
        onContinue = { store.updateSettings { it.copy(onboarded = true, lastSeenVersion = context.app.versionName) } },
    )
}
