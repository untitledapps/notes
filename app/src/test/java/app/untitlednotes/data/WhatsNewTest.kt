package app.untitlednotes.data

import io.github.untitledapps.kit.whatsnew.*

import io.github.untitledapps.kit.theme.*

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WhatsNewTest {
    private val ready = AppSettings(onboarded = true)

    @Test fun `default shows once per new version`() {
        assertTrue(WhatsNew.shouldShow(ready.copy(lastSeenVersion = "1.0.0"), "1.1.0"))
        assertFalse(WhatsNew.shouldShow(ready.copy(lastSeenVersion = "1.1.0"), "1.1.0"))
    }

    @Test fun `an old every-launch setting falls back to after updates`() {
        val s = AppJson.decodeFromString(AppSettings.serializer(), "{\"whatsNew\":\"EveryLaunch\"}")
        assertTrue(s.whatsNew == WhatsNewMode.AfterUpdate)
    }
    @Test fun `after updates shows only for a new version`() {
        val s = ready.copy(whatsNew = WhatsNewMode.AfterUpdate, lastSeenVersion = "1.0.0")
        assertFalse(WhatsNew.shouldShow(s, "1.0.0"))
        assertTrue(WhatsNew.shouldShow(s, "1.1.0"))
    }
    @Test fun `never means never`() = assertFalse(WhatsNew.shouldShow(ready.copy(whatsNew = WhatsNewMode.Never), "2.0.0"))
    @Test fun `not during onboarding`() = assertFalse(WhatsNew.shouldShow(AppSettings(onboarded = false), "1.0.0"))
}
