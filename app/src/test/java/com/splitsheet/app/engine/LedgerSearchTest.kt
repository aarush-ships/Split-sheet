package com.splitsheet.app.engine

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LedgerSearchTest {

    private fun m(q: String, payer: String? = "Riya") =
        LedgerSearch.matches(q, title = "Dinner at Toit", notes = "split with flatmates", categoryLabel = "Dining", payerName = payer)

    @Test fun blankQueryMatchesEverything() {
        assertTrue(m(""))
        assertTrue(m("   "))
    }

    @Test fun matchesEachFieldIgnoringCase() {
        assertTrue(m("toit"))
        assertTrue(m("FLATMATES"))
        assertTrue(m("dining"))
        assertTrue(m("riya"))
    }

    @Test fun trimsQuery() = assertTrue(m("  dinner "))

    @Test fun noMatch() {
        assertFalse(m("rent"))
        assertFalse(m("riya", payer = null))
    }
}
