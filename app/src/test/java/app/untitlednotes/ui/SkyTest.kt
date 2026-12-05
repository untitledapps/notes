package app.untitlednotes.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The hidden screen's sky: every star of the logo lands, in order, and a tap starts over. */
class SkyTest {
    private fun run(sky: Sky, from: Long, to: Long, landed: MutableList<Int>) {
        var t = from
        while (t <= to) { sky.step(t, 0.016f) { slot, _ -> landed += slot.index }; t += 16 }
    }

    @Test fun `the logo forms completely and in order`() {
        val sky = Sky(560f)
        val landed = mutableListOf<Int>()
        run(sky, 0, 10_000, landed)
        assertEquals(sky.slots.indices.toList(), landed)
        assertTrue(sky.doneAt in 1..10_000)
        assertTrue(sky.slots.all { it.star?.landed == true })
    }

    @Test fun `a tap scatters the stars and they gather again`() {
        val sky = Sky(560f)
        val landed = mutableListOf<Int>()
        run(sky, 0, 10_000, landed)
        sky.tap()
        run(sky, 10_016, 10_400, landed)
        assertEquals(0L, sky.doneAt)
        landed.clear()
        run(sky, 10_416, 20_000, landed)
        assertEquals(sky.slots.size, landed.size)
        assertTrue(sky.doneAt > 10_400)
    }
}
