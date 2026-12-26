package app.untitlednotes.data

import io.github.untitledapps.kit.whatsnew.*

import io.github.untitledapps.kit.theme.*

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QuantityTest {
    private fun check(input: String, name: String, quantity: String) =
        assertEquals(input, Quantity.Parsed(name, quantity), Quantity.parse(input))

    @Test fun `quantity before the name`() {
        check("2 kg pommes", "Pommes", "2 kg")
        check("500g de farine", "Farine", "500 g")
        check("3 lait", "Lait", "3")
        check("3x lait", "Lait", "3")
        check("2 L of milk", "Milk", "2 L")
        check("1,5 kg d'oranges", "Oranges", "1,5 kg")
        check("2 laitues", "Laitues", "2")
    }

    @Test fun `quantity after the name`() {
        check("Lait x3", "Lait", "3")
        check("Lait x 3", "Lait", "3")
        check("Lait 3x", "Lait", "3")
        check("Farine 500 g", "Farine", "500 g")
        check("Eau 6L", "Eau", "6 L")
    }

    @Test fun `no quantity, nothing changes`() {
        check("Pain", "Pain", "")
        check("7up", "7up", "")
        check("Coca 33", "Coca 33", "")
        check("Pizza 4 fromages", "Pizza 4 fromages", "")
        check("12", "12", "")
    }

    @Test fun `the same item twice adds up`() {
        assertEquals("2", Quantity.merge("", ""))
        assertEquals("5", Quantity.merge("3", "2"))
        assertEquals("4", Quantity.merge("3", ""))
        assertEquals("750 g", Quantity.merge("500 g", "250 g"))
        assertEquals("2,5 kg", Quantity.merge("1,5 kg", "1 kg"))
        assertNull(Quantity.merge("1 kg", "2"))
        assertNull(Quantity.merge("un peu", ""))
    }

    @Test fun `a bare count reads as times`() {
        assertEquals("×3", Quantity.label("3"))
        assertEquals("500 g", Quantity.label("500 g"))
    }
}
