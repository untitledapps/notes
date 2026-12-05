package app.untitlednotes.ui.groceries

import org.junit.Assert.assertEquals
import org.junit.Test

/** The − / + stepper of a grocery item works on free-form quantities. */
class QuantityTest {
    @Test fun `plus on empty starts at one`() = assertEquals("1", bump("", 1))
    @Test fun `plus counts up`() = assertEquals("2", bump("1", 1))
    @Test fun `minus from one clears the quantity`() = assertEquals("", bump("1", -1))
    @Test fun `old counts lose their times sign`() = assertEquals("7", bump("×6", 1))
    @Test fun `plus keeps the unit`() = assertEquals("501 g", bump("500 g", 1))
    @Test fun `a unit never goes below one`() = assertEquals("1 L", bump("1 L", -1))
    @Test fun `only the first number changes`() = assertEquals("7 × 1 L", bump("6 × 1 L", 1))
    @Test fun `text without number gets a count`() = assertEquals("1 packs", bump("packs", 1))
    @Test fun `a number too long is left alone`() = assertEquals("99999999999", bump("99999999999", 1))
    @Test fun `a number too long with a unit is left alone`() = assertEquals("99999999999 g", bump("99999999999 g", 1))
}
