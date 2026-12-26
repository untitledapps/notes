package app.untitlednotes

import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.untitlednotes.data.SharedText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** What reaches the share screen: a Share, with its subject; nothing else. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [37])
class ShareIntentTest {
    @Test fun `a share keeps its subject, anything else is refused`() {
        val share = Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_TEXT, "Milk").putExtra(Intent.EXTRA_SUBJECT, "List")
        assertEquals(SharedText("Milk", "List"), ShareActivity.sharedFrom(share))
        assertNull(ShareActivity.sharedFrom(Intent(Intent.ACTION_VIEW)))
    }
}
