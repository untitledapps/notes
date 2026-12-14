package app.untitlednotes.system

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.Looper
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/** "I'm here": where the phone is, from the system's own location (no Google services). */
object Here {
    /** A fix less than 2 minutes old, or a fresh one (up to 20 s). Null without permission or signal. */
    @SuppressLint("MissingPermission")
    suspend fun locate(context: Context): Location? {
        if (!Geofences.canWatch(context)) return null
        val lm = context.getSystemService(LocationManager::class.java) ?: return null
        val providers = runCatching { lm.getProviders(true) }.getOrDefault(emptyList())
        runCatching { providers.mapNotNull { lm.getLastKnownLocation(it) } }.getOrDefault(emptyList())
            .filter { System.currentTimeMillis() - it.time < 2 * 60_000 }
            .minByOrNull { it.accuracy }
            ?.let { return it }
        // Network first (fast indoors), then GPS.
        val provider = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER).firstOrNull { it in providers } ?: return last(lm, providers)
        return withTimeoutOrNull(20_000) { fresh(context, lm, provider) } ?: last(lm, providers)
    }

    /** The last fix of any age: better than nothing to center the map. */
    @SuppressLint("MissingPermission")
    fun last(context: Context): Location? {
        if (!Geofences.canWatch(context)) return null
        val lm = context.getSystemService(LocationManager::class.java) ?: return null
        return last(lm, runCatching { lm.getProviders(true) }.getOrDefault(emptyList()))
    }

    @SuppressLint("MissingPermission")
    private fun last(lm: LocationManager, providers: List<String>): Location? =
        runCatching { providers.mapNotNull { lm.getLastKnownLocation(it) } }.getOrDefault(emptyList()).maxByOrNull { it.time }

    @SuppressLint("MissingPermission")
    private suspend fun fresh(context: Context, lm: LocationManager, provider: String): Location? = suspendCancellableCoroutine { cont ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val cancel = CancellationSignal()
            cont.invokeOnCancellation { cancel.cancel() }
            lm.getCurrentLocation(provider, cancel, context.mainExecutor) { if (cont.isActive) cont.resume(it) }
        } else {
            val listener = object : LocationListener {
                override fun onLocationChanged(location: Location) { if (cont.isActive) cont.resume(location) }
                @Deprecated("Deprecated in Java")
                override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) = Unit
                override fun onProviderEnabled(provider: String) = Unit
                override fun onProviderDisabled(provider: String) = Unit
            }
            cont.invokeOnCancellation { lm.removeUpdates(listener) }
            @Suppress("DEPRECATION")
            lm.requestSingleUpdate(provider, listener, Looper.getMainLooper())
        }
    }
}
