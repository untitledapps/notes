package app.untitlednotes.markdown

import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Lines are broken by Android's own text engine here, as in a note card. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [37])
class CheckboxWrapTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a checkbox stays on the line of its first word`() {
        // A narrow card used to wrap right after the box: the box alone on its line, the word cut below it.
        val rendered = Markdown.render("- [ ] Parmesan", MarkdownColors(Color.Black, Color.Blue, Color.Gray, Color.LightGray), Markdown.CardHeadings)
        var layout: TextLayoutResult? = null
        compose.setContent {
            Text(rendered.text, fontSize = 18.sp, onTextLayout = { layout = it }, modifier = Modifier.width(100.dp))
        }
        compose.waitForIdle()
        val l = layout!!
        // The word does wrap at this width: else the test would pass whatever the box does.
        assertTrue(l.lineCount > 1)
        val box = rendered.boxes.single().at
        assertEquals(l.getLineForOffset(box), l.getLineForOffset(rendered.text.text.indexOf('P')))
    }
}
