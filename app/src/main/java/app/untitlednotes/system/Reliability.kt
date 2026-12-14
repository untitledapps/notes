package app.untitlednotes.system

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.app.NotificationManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.net.toUri

/**
 * What reminders need to arrive on time on any phone: notifications allowed and
 * no battery restriction (some Android skins delay background apps aggressively).
 */
object Reliability {
    /** Works on every version (the runtime permission only exists from Android 13). */
    fun notificationsAllowed(context: Context) =
        context.getSystemService(NotificationManager::class.java).areNotificationsEnabled()

    /** Android 13+ can ask with a system dialog; older versions only have the settings screen. */
    val canAskForNotifications: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    /** The permission to request on Android 13+. */
    @SuppressLint("InlinedApi")
    const val NOTIFICATION_PERMISSION = Manifest.permission.POST_NOTIFICATIONS

    fun batteryUnrestricted(context: Context) =
        context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName)

    /** The app's notification settings (never crashes on a phone that lacks the screen). */
    fun openNotificationSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        runCatching { context.startActivity(intent) }
    }

    /** Direct "allow" dialog when possible, otherwise the battery settings list. */
    @SuppressLint("BatteryLife")
    /** The app's page in the system settings (permissions: location "Allow all the time"). */
    fun openAppSettings(context: Context) {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun openBattery(context: Context) {
        val direct = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, "package:${context.packageName}".toUri())
        runCatching { context.startActivity(direct) }
            .onFailure { runCatching { context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) } }
    }
}
