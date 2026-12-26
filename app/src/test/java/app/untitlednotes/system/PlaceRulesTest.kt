package app.untitlednotes.system

import app.untitlednotes.data.Note
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaceRulesTest {
    @Test
    fun aSyncNeverSwallowsACrossingStillOnItsWay() {
        // Armed outside; the phone already knows it's inside, but the crossing hasn't come yet:
        // the place stays "outside", so the crossing rings when it comes.
        assertEquals(false, insideAfterSync(old = false, same = true, force = false, here = true, leave = false))
        assertEquals(true, insideAfterSync(old = true, same = true, force = false, here = false, leave = true))
        // A new or moved place starts from where the phone is, or what fits its trigger.
        assertEquals(true, insideAfterSync(old = false, same = false, force = false, here = true, leave = false))
        assertEquals(true, insideAfterSync(old = null, same = false, force = false, here = null, leave = true))
        assertEquals(false, insideAfterSync(old = null, same = false, force = false, here = null, leave = false))
        // Set up again from scratch (after a restart or an update): where the phone is now.
        assertEquals(true, insideAfterSync(old = false, same = true, force = true, here = true, leave = false))
    }

    @Test
    fun aLockedNoteKeepsItsFirstLineOutOfTheNotification() {
        assertEquals("", placeNoteTitle(Note(1, "", "PIN 1234", locked = true)))
        assertEquals("Codes", placeNoteTitle(Note(1, "Codes", "PIN 1234", locked = true)))
        assertEquals("PIN 1234", placeNoteTitle(Note(1, "", "\nPIN 1234")))
    }
}
