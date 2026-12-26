package app.untitlednotes.markdown

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LinksTest {
    private fun targets(text: String) = Links.bareLinks(text).map { it.second }

    @Test fun `bare addresses are found`() {
        assertEquals(listOf("https://example.com/page"), targets("see https://example.com/page"))
        assertEquals(listOf("https://www.example.com"), targets("www.example.com is nice"))
        assertEquals(listOf("http://a.org", "https://b.org/x?y=1"), targets("http://a.org and https://b.org/x?y=1"))
    }

    @Test fun `sentence punctuation stays out`() {
        assertEquals(listOf("https://example.com"), targets("Look at https://example.com."))
        assertEquals(listOf("https://example.com/a"), targets("(https://example.com/a)"))
        assertEquals(listOf("https://example.com"), targets("https://example.com, then"))
        assertEquals(listOf("https://fr.wikipedia.org/wiki/Paris_(France)"), targets("https://fr.wikipedia.org/wiki/Paris_(France) "))
    }

    @Test fun `no address, no link`() {
        assertEquals(emptyList<String>(), targets("example.com without prefix, mail@example.com"))
    }

    @Test fun `link under the cursor`() {
        val text = "Recipe [here](https://cook.org/tart) and www.shop.fr ok"
        assertEquals("https://cook.org/tart", Links.at(text, 9))
        assertEquals("https://www.shop.fr", Links.at(text, text.indexOf("shop")))
        assertEquals("https://www.shop.fr", Links.at(text, text.indexOf(" ok"))) // right after it
        assertNull(Links.at(text, 2))
    }

    @Test fun `short form for the button`() {
        assertEquals("example.com/page", Links.display("https://www.example.com/page/"))
        assertEquals(32, Links.display("https://example.com/" + "a".repeat(60)).length)
    }

    @Test fun `marks around an address are not part of it`() {
        for (m in listOf("**", "~~", "`")) assertEquals("https://example.com", Links.bareLinks("${m}https://example.com$m").single().second)
    }
}
