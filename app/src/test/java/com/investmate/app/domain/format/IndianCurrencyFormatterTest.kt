package com.investmate.app.domain.format

import org.junit.Assert.assertEquals
import org.junit.Test

class IndianCurrencyFormatterTest {

    @Test
    fun `formats lakhs and crores with Indian comma grouping`() {
        assertEquals("₹0", IndianCurrencyFormatter.format(0.0))
        assertEquals("₹500", IndianCurrencyFormatter.format(500.0))
        assertEquals("₹5,000", IndianCurrencyFormatter.format(5000.0))
        assertEquals("₹70,000", IndianCurrencyFormatter.format(70000.0))
        assertEquals("₹1,50,000", IndianCurrencyFormatter.format(150000.0))
        assertEquals("₹20,96,553", IndianCurrencyFormatter.format(2096553.0))
        assertEquals("₹1,50,00,000", IndianCurrencyFormatter.format(15000000.0))
        assertEquals("-₹5,000", IndianCurrencyFormatter.format(-5000.0))
    }

    @Test
    fun `formats signed values and decimals accurately`() {
        assertEquals("+₹1,45,000", IndianCurrencyFormatter.formatSigned(145000.0))
        assertEquals("-₹28,401", IndianCurrencyFormatter.formatSigned(-28401.0))
        assertEquals("₹1,23,456.78", IndianCurrencyFormatter.format(123456.78, decimals = 2))
    }
}