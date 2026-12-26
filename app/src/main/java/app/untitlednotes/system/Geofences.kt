package app.untitlednotes.system

import app.untitlednotes.integration.DataProvider
import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.edit
import app.untitlednotes.app
import app.untitlednotes.data.PlaceReminder
import app.untitlednotes.data.PlaceTrigger
import app.untitlednotes.data.WATCH_NOTE
import app.untitlednotes.data.WATCH_STORE
import app.untitlednotes.data.WATCH_TASK
import app.untitlednotes.data.WatchedPlace
import app.untitlednotes.data.distanceMeters
import kotlinx.coroutines.launch

/**
 * Location reminders, watched by Android itself (LocationManager proximity alerts): no Google
 * services, and nothing of the app keeps running. The system wakes [PlaceReceiver] when the
 * phone enters or leaves a circle. Alerts are lost on reboot and app update: [sync] sets them
 * again (BootReceiver), and also follows every change of the tasks, notes and stores.
 *
 * Android tells "entering" or "leaving", also right after an alert is set (where the phone is
 * then). So each place remembers whether the phone is inside, and only a real change rings:
 * setting "when I arrive" while already there doesn't ring at once, nor does a reboot at home.
 *
 * In the background Android checks those alerts only every half hour. So the app also listens,
 * passively, to every position another app or the system gets anyway (maps, weather, Google
 * services): free for the battery, and the reminder rings as soon as one of them falls inside.
 */
object Geofences {
    private const val PREFS = "places"
    private const val SET = "set"

    fun canWatch(context: Context): Boolean =
        granted(context, Manifest.permission.ACCESS_FINE_LOCATION) || granted(context, Manifest.permission.ACCESS_COARSE_LOCATION)

    /** Before Android 10 the location permission covers the background too. */
    fun canWatchInBackground(context: Context): Boolean =
        canWatch(context) && (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || granted(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION))

    private fun granted(context: Context, permission: String) =
        context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission") // checked by canWatch
    @Synchronized
    fun sync(context: Context, watched: List<WatchedPlace>, force: Boolean = false) {
        val lm = context.getSystemService(LocationManager::class.java) ?: return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val before = prefs.getStringSet(SET, emptySet()).orEmpty().mapNotNull(Entry::parse).associateBy { it.key }
        val wanted = if (canWatch(context)) watched.associateBy { it.key } else emptyMap()
        val here by lazy { lastLocation(lm) }
        val after = HashMap<String, Entry>()
        for ((key, old) in before) {
            val w = wanted[key]
            if (w == null || old.shape != shape(w.place) || force) runCatching { lm.removeProximityAlert(intent(context, key)) }
        }
        for ((key, w) in wanted) {
            val old = before[key]
            val same = old != null && old.shape == shape(w.place)
            // Where the phone is now, if known; else what fits the trigger best: "when I leave"
            // is set where one is, "when I arrive" somewhere else.
            val inside = insideAfterSync(
                old = old?.inside, same = same, force = force,
                here = here?.let { distanceMeters(it.latitude, it.longitude, w.place.lat, w.place.lon) <= w.place.radius },
                leave = w.place.trigger == PlaceTrigger.Leave,
            )
            if (!same || force) {
                try {
                    lm.addProximityAlert(w.place.lat, w.place.lon, w.place.radius.toFloat(), -1, intent(context, key))
                } catch (_: SecurityException) { continue } catch (_: IllegalArgumentException) { continue }
            }
            after[key] = Entry(key, shape(w.place), inside)
        }
        prefs.edit { putStringSet(SET, after.values.map(Entry::encode).toSet()) }
        try {
            if (after.isEmpty()) lm.removeUpdates(passiveIntent(context))
            else lm.requestLocationUpdates(LocationManager.PASSIVE_PROVIDER, 30_000L, 0f, passiveIntent(context))
        } catch (_: SecurityException) { } catch (_: IllegalArgumentException) { }
    }

    /**
     * A position heard passively: the places it went in or out of, each as (key, entering).
     * A fix too blurred to tell is skipped, and leaving needs a clear step out of the circle.
     */
    @Synchronized
    fun crossedAt(context: Context, location: Location): List<Pair<String, Boolean>> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val all = prefs.getStringSet(SET, emptySet()).orEmpty().mapNotNull(Entry::parse)
        val changes = ArrayList<Pair<String, Boolean>>()
        val updated = all.map { e ->
            val (lat, lon, radius) = e.circle() ?: return@map e
            if (location.hasAccuracy() && location.accuracy > maxOf(radius, 150.0)) return@map e
            val d = distanceMeters(location.latitude, location.longitude, lat, lon)
            val now = when {
                d <= radius -> true
                d > radius + minOf(location.accuracy.toDouble(), 100.0) + 20 -> false
                else -> e.inside
            }
            if (now != e.inside) { changes += e.key to now; e.copy(inside = now) } else e
        }
        if (changes.isNotEmpty()) prefs.edit { putStringSet(SET, updated.map(Entry::encode).toSet()) }
        return changes
    }

    /** The keys ("task:42") of the places the phone is in, as last seen. */
    fun insideKeys(context: Context): Set<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getStringSet(SET, emptySet()).orEmpty()
            .mapNotNull(Entry::parse).filter { it.inside }.map { it.key }.toSet()

    /** The phone went in or out of [key]'s circle: true when that is a change. */
    @Synchronized
    fun crossed(context: Context, key: String, inside: Boolean): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val all = prefs.getStringSet(SET, emptySet()).orEmpty().mapNotNull(Entry::parse)
        val e = all.firstOrNull { it.key == key } ?: return false
        if (e.inside == inside) return false
        prefs.edit { putStringSet(SET, all.map { if (it.key == key) it.copy(inside = inside).encode() else it.encode() }.toSet()) }
        return true
    }

    /** A recent enough position (the system's or another app's last fix), or null. */
    @SuppressLint("MissingPermission")
    private fun lastLocation(lm: LocationManager): Location? = runCatching {
        lm.getProviders(true).mapNotNull { lm.getLastKnownLocation(it) }
            .filter { System.currentTimeMillis() - it.time < 10 * 60_000 }
            .minByOrNull { it.accuracy }
    }.getOrNull()

    private fun shape(p: PlaceReminder) = "%.6f,%.6f,%d".format(java.util.Locale.ROOT, p.lat, p.lon, p.radius)

    private fun intent(context: Context, key: String): PendingIntent = PendingIntent.getBroadcast(
        context, key.hashCode(),
        Intent(context, PlaceReceiver::class.java).setAction(ACTION).putExtra(EXTRA_KEY, key),
        // Mutable: the system adds whether the phone is entering or leaving.
        (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0) or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun passiveIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context, 0x504C,
        Intent(context, PlaceReceiver::class.java).setAction(ACTION_HEARD),
        (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0) or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private data class Entry(val key: String, val shape: String, val inside: Boolean) {
        fun encode() = "$key|$shape|${if (inside) 1 else 0}"

        /** Latitude, longitude, radius. */
        fun circle(): Triple<Double, Double, Double>? {
            val p = shape.split(',').mapNotNull { it.toDoubleOrNull() }.takeIf { it.size == 3 } ?: return null
            return Triple(p[0], p[1], p[2])
        }

        companion object {
            fun parse(s: String): Entry? {
                val p = s.split('|').takeIf { it.size == 3 } ?: return null
                return Entry(p[0], p[1], p[2] == "1")
            }
        }
    }

    const val ACTION = "app.untitlednotes.PLACE"
    const val ACTION_HEARD = "app.untitlednotes.PLACE_HEARD"
    const val EXTRA_KEY = "key"
}

/** Woken by the system when the phone enters or leaves a watched place. */
class PlaceReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val crossings = when (intent.action) {
            Geofences.ACTION -> {
                val key = intent.getStringExtra(Geofences.EXTRA_KEY) ?: return
                if (!intent.hasExtra(LocationManager.KEY_PROXIMITY_ENTERING)) return
                val entering = intent.getBooleanExtra(LocationManager.KEY_PROXIMITY_ENTERING, false)
                if (!Geofences.crossed(context, key, entering)) return
                listOf(key to entering)
            }
            Geofences.ACTION_HEARD -> {
                @Suppress("DEPRECATION")
                val at = intent.getParcelableExtra<Location>(LocationManager.KEY_LOCATION_CHANGED) ?: return
                Geofences.crossedAt(context, at).ifEmpty { return }
            }
            else -> return
        }
        // Other Untitled apps showing where you are hear about it now, ringing or not.
        DataProvider.notifyChanged(context, "place")
        val app = context.app
        val pending = goAsync()
        app.store.scope.launch {
            try {
                for ((key, entering) in crossings) ring(context, key, entering)
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun ring(context: Context, key: String, entering: Boolean) {
        val kind = key.substringBefore(':')
        val id = key.substringAfter(':').toLongOrNull() ?: return
        val app = context.app
        val store = app.store
        val place = when (kind) {
            WATCH_TASK -> store.tasks.firstOrNull { it.id == id && !it.done }?.place
            WATCH_NOTE -> store.note(id)?.place
            WATCH_STORE -> store.store(id)?.place
            else -> null
        } ?: return
        if (entering != (place.trigger == PlaceTrigger.Arrive)) return
        // Notifications off: nothing would show, so a one-time reminder stays for next time.
        if (!Reliability.notificationsAllowed(context)) return
        val shown = when (kind) {
            WATCH_TASK -> store.tasks.firstOrNull { it.id == id }?.let { Notifications.showPlaceTask(context, it, place) } != null
            WATCH_NOTE -> store.note(id)?.let { Notifications.showPlaceNote(context, it, place) } != null
            // A store with nothing left to buy stays quiet.
            else -> store.store(id)?.let { st ->
                val left = store.groceriesOf(id).filter { !it.checked }
                if (left.isEmpty()) null else Notifications.showPlaceStore(context, st, left.map { it.name }, place)
            } != null
        }
        // Once: the reminder has done its job.
        if (shown && !place.everyVisit) {
            when (kind) {
                WATCH_TASK -> store.updateTask(id) { it.copy(place = null) }
                WATCH_NOTE -> store.setNotePlace(id, null)
                WATCH_STORE -> store.updateStore(id) { it.copy(place = null) }
            }
            app.commit()
        }
    }
}

/**
 * Whether a watched place counts as "inside" after a sync. [here]: where the phone is now, if
 * known (null otherwise); [leave]: a "when I leave" reminder.
 */
internal fun insideAfterSync(old: Boolean?, same: Boolean, force: Boolean, here: Boolean?, leave: Boolean): Boolean =
    // An unchanged place keeps what the crossings said: a position heard just before its
    // crossing arrives would swallow it (the reminder would never ring).
    if (same && !force && old != null) old else here ?: leave
