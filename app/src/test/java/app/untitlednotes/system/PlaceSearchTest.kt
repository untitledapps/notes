package app.untitlednotes.system

import app.untitlednotes.data.PlaceReminder
import app.untitlednotes.data.distanceMeters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaceSearchTest {
    @Test
    fun parsesNamesStreetsAndCoordinates() {
        val json = """
            {"features":[
              {"geometry":{"coordinates":[2.3522,48.8566]},"properties":{"name":"Hôtel de Ville","city":"Paris","country":"France"}},
              {"geometry":{"coordinates":[2.29,48.85]},"properties":{"housenumber":"6","street":"Rue Cler","city":"Paris","country":"France"}},
              {"geometry":{"coordinates":[1.0]},"properties":{"name":"Broken"}},
              {"properties":{"name":"No geometry"}}
            ]}
        """.trimIndent()
        val r = PlaceSearch.parse(json)
        assertEquals(2, r.size)
        assertEquals("Hôtel de Ville", r[0].name)
        assertEquals("Paris, France", r[0].detail)
        assertEquals(48.8566, r[0].lat, 1e-9)
        assertEquals(2.3522, r[0].lon, 1e-9)
        // No name: the street is the name, and isn't repeated below.
        assertEquals("6 Rue Cler", r[1].name)
        assertEquals("Paris, France", r[1].detail)
    }

    @Test
    fun emptyOrOddAnswers() {
        assertTrue(PlaceSearch.parse("{}").isEmpty())
        assertTrue(PlaceSearch.parse("""{"features":[]}""").isEmpty())
    }

    @Test
    fun distances() {
        // Hôtel de Ville to the Eiffel Tower: about 4.2 km.
        val d = distanceMeters(48.8566, 2.3522, 48.8584, 2.2945)
        assertTrue(d in 4_100.0..4_400.0)
        assertEquals(0.0, distanceMeters(48.0, 2.0, 48.0, 2.0), 1e-6)
        assertEquals(200, PlaceReminder("x", 0.0, 0.0).radius)
    }
}
