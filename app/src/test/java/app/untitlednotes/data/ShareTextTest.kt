package app.untitlednotes.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ShareTextTest {
    private val market = Store(1, "Market", aislesEnabled = true, aisles = listOf(Aisle(10, "Fruit & veg"), Aisle(11, "Dairy")))
    private val items = listOf(
        GroceryItem(1, 1, "Potatoes", "2 kg", aisleId = 10),
        GroceryItem(2, 1, "Eggs", "6", aisleId = 11),
        GroceryItem(3, 1, "Tomatoes", aisleId = 10),
        GroceryItem(4, 1, "Soap"),
        GroceryItem(5, 1, "Bread", checked = true), // in the cart: not to buy
        GroceryItem(6, 2, "Nails"), // another store
    )

    @Test fun `what is left to buy, by aisle`() {
        assertEquals(
            "Market\n\nFruit & veg\n- 2 kg Potatoes\n- Tomatoes\n\nDairy\n- 6 Eggs\n\nOther\n- Soap",
            GroceryShare.text(market, items, "Other"),
        )
        assertEquals("Market\n\n- 2 kg Potatoes\n- 6 Eggs\n- Tomatoes\n- Soap", GroceryShare.text(market.copy(aislesEnabled = false), items, "Other"))
    }

    @Test fun `nothing to buy, nothing to share`() {
        assertNull(GroceryShare.text(market, items.filter { it.checked || it.storeId != 1L }, "Other"))
    }

    @Test fun `a shared list comes back as the same items`() {
        val back = SharedText(GroceryShare.text(market, items, "Other")!!).asGroceries().map { Quantity.parse(it) }
        assertEquals(listOf("Potatoes" to "2 kg", "Tomatoes" to "", "Eggs" to "6", "Soap" to ""), back.map { it.name to it.quantity })
    }

    @Test fun `a shared note keeps its title in the text`() {
        // Messaging apps drop the subject: the title has to be in the text itself.
        assertEquals("Trip\n\n- [ ] Socks", NoteShare.text(Note(1, "Trip", "- [ ] Socks\n")))
        assertEquals("- [ ] Socks", NoteShare.text(Note(1, " ", "- [ ] Socks")))
    }
}
