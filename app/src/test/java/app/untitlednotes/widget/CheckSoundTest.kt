package app.untitlednotes.widget

import io.github.untitledapps.kit.sound.KitSound
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CheckSoundTest {
    @Test fun theLastItemOfAStoreFillsTheCartFromTheWidgetToo() {
        assertEquals(KitSound.Checkout, checkSound(leftBefore = 1, leftAfter = 0))
        assertEquals(KitSound.ItemCheck, checkSound(leftBefore = 3, leftAfter = 2))
        // Already checked elsewhere, or gone: nothing checked now, no sound.
        assertNull(checkSound(leftBefore = 0, leftAfter = 0))
        assertNull(checkSound(leftBefore = 2, leftAfter = 2))
    }
}
