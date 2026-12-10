package app.untitlednotes.system

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdatesTest {
    @Test fun newerVersions() {
        assertTrue(Updates.isNewer("1.2.1", "1.2.0"))
        assertTrue(Updates.isNewer("v1.10.0", "1.9.2"))
        assertTrue(Updates.isNewer("2.0", "1.9.9"))
    }

    @Test fun sameOrOlderOrOdd() {
        assertFalse(Updates.isNewer("1.2.0", "1.2.0"))
        assertFalse(Updates.isNewer("v1.2", "1.2.0"))
        assertFalse(Updates.isNewer("1.1.9", "1.2.0"))
        assertFalse(Updates.isNewer("nightly", "1.2.0"))
        assertFalse(Updates.isNewer("1.3.0", ""))
    }
}
