package app.untitlednotes.data

import io.github.untitledapps.kit.whatsnew.*

import io.github.untitledapps.kit.theme.*

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchTest {
    @Test fun `accents are ignored both ways`() {
        assertTrue(matches("Crème brûlée", "creme brulee"))
        assertTrue(matches("Creme", "crème"))
        assertTrue(matches("Façade", "FACADE"))
    }

    @Test fun `ligatures match their letters`() = assertTrue(matches("Œufs", "oeufs"))

    @Test fun `different words still differ`() = assertFalse(matches("Pain", "pâte"))
}
