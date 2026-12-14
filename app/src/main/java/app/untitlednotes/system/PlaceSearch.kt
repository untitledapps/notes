package app.untitlednotes.system

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/**
 * Finding a place by name, and naming a point tapped on the map: Photon, the OpenStreetMap
 * geocoder made for search-as-you-type (photon.komoot.io). Only used while picking a place,
 * with what is typed and, to rank nearby places first, the map's center. Nothing else is sent.
 */
object PlaceSearch {
    private const val BASE = "https://photon.komoot.io"

    data class Result(val name: String, val detail: String, val lat: Double, val lon: Double)

    /** Places matching [query], nearest to ([lat], [lon]) first. Empty when offline or on error. */
    suspend fun search(query: String, lat: Double?, lon: Double?, limit: Int = 6): List<Result> {
        val q = URLEncoder.encode(query.trim(), "UTF-8")
        val near = if (lat != null && lon != null) "&lat=$lat&lon=$lon" else ""
        return get("$BASE/api/?q=$q&limit=$limit&lang=${lang()}$near")
    }

    /** What is at this point: a shop, a street and number… Null when offline or unknown. */
    suspend fun reverse(lat: Double, lon: Double): Result? =
        get("$BASE/reverse?lat=$lat&lon=$lon&limit=1&lang=${lang()}").firstOrNull()

    /** Photon speaks these; other languages get the local names. */
    private fun lang(): String = Locale.getDefault().language.takeIf { it in setOf("en", "fr", "de") } ?: "default"

    private suspend fun get(url: String): List<Result> = withContext(Dispatchers.IO) {
        runCatching {
            val c = URL(url).openConnection() as HttpURLConnection
            try {
                c.connectTimeout = 5_000
                c.readTimeout = 5_000
                c.setRequestProperty("User-Agent", "UntitledNotes (Android)")
                if (c.responseCode != 200) return@runCatching emptyList()
                parse(c.inputStream.bufferedReader().use { it.readText() })
            } finally {
                c.disconnect()
            }
        }.getOrDefault(emptyList())
    }

    /** Photon answers GeoJSON: each feature has a point and OpenStreetMap properties. */
    internal fun parse(json: String): List<Result> {
        val features = JSONObject(json).optJSONArray("features") ?: return emptyList()
        return (0 until features.length()).mapNotNull { i ->
            val f = features.optJSONObject(i) ?: return@mapNotNull null
            val coords = f.optJSONObject("geometry")?.optJSONArray("coordinates") ?: return@mapNotNull null
            val p = f.optJSONObject("properties") ?: JSONObject()
            fun s(k: String) = p.optString(k).takeIf { it.isNotBlank() && it != "null" }
            val street = listOfNotNull(s("housenumber"), s("street")).joinToString(" ").ifBlank { null }
            val name = s("name") ?: street ?: s("city") ?: return@mapNotNull null
            val detail = listOfNotNull(street.takeIf { it != name }, s("city")?.takeIf { it != name }, s("country"))
                .distinct().joinToString(", ")
            Result(name, detail, coords.optDouble(1), coords.optDouble(0))
        }.filter { !it.lat.isNaN() && !it.lon.isNaN() }
    }
}
