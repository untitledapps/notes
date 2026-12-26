package app.untitlednotes.data

import io.github.untitledapps.kit.settings.*

import io.github.untitledapps.kit.theme.*

import io.github.untitledapps.kit.components.*

import kotlinx.serialization.Serializable
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Ring when arriving at the place, or when leaving it. */
@Serializable
enum class PlaceTrigger { Arrive, Leave }

/**
 * A reminder tied to a place instead of a time: on a task, a note or a store. It keeps its own
 * copy of the point, so it still works if the saved place it came from is deleted.
 */
@Serializable
data class PlaceReminder(
    val name: String,
    val lat: Double,
    val lon: Double,
    /** Meters around the point, [MIN_RADIUS]…[MAX_RADIUS]. */
    val radius: Int = DEFAULT_RADIUS,
    val trigger: PlaceTrigger = PlaceTrigger.Arrive,
    /** Rings at every visit; otherwise once, then the reminder goes away. */
    val everyVisit: Boolean = false,
    /** The saved place it was picked from: renaming or moving that place follows here. */
    val placeId: Long? = null,
) {
    companion object {
        const val MIN_RADIUS = 100
        const val MAX_RADIUS = 1000
        const val DEFAULT_RADIUS = 200
    }
}

/** A place kept for later: Home, Work, the gym… Picked again in one tap. */
@Serializable
data class SavedPlace(
    val id: Long,
    val name: String,
    val lat: Double,
    val lon: Double,
    val radius: Int = PlaceReminder.DEFAULT_RADIUS,
    /** Home and Work get their own icon. */
    val kind: PlaceKind = PlaceKind.Other,
)

@Serializable
enum class PlaceKind { Home, Work, Other }

fun SavedPlace.reminder(trigger: PlaceTrigger = PlaceTrigger.Arrive, everyVisit: Boolean = false) =
    PlaceReminder(name, lat, lon, radius, trigger, everyVisit, id)

/** The reminder following its saved place, after the place was renamed, moved or resized. */
fun PlaceReminder.following(place: SavedPlace): PlaceReminder =
    copy(name = place.name, lat = place.lat, lon = place.lon, radius = place.radius)

/** Meters between two points (haversine): enough for a radius of a few hundred meters. */
fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6_371_000.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2) * sin(dLat / 2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2) * sin(dLon / 2)
    return 2 * r * atan2(sqrt(a), sqrt(1 - a))
}

/** A place a reminder watches: what it belongs to, and where. */
data class WatchedPlace(val kind: String, val id: Long, val place: PlaceReminder) {
    /** "task:42": the key of its geofence. */
    val key: String get() = "$kind:$id"
}

/** Every place to watch: tasks still to do, notes, stores (with the modules that are on). */
fun watchedPlaces(settings: AppSettings, notes: List<Note>, tasks: List<TaskItem>, stores: List<Store>): List<WatchedPlace> = buildList {
    if (settings.tasksOn) tasks.forEach { t -> if (!t.done) t.place?.let { add(WatchedPlace(WATCH_TASK, t.id, it)) } }
    if (settings.notesOn) notes.forEach { n -> n.place?.let { add(WatchedPlace(WATCH_NOTE, n.id, it)) } }
    if (settings.groceriesOn) stores.forEach { s -> s.place?.let { add(WatchedPlace(WATCH_STORE, s.id, it)) } }
}

const val WATCH_TASK = "task"
const val WATCH_NOTE = "note"
const val WATCH_STORE = "store"
