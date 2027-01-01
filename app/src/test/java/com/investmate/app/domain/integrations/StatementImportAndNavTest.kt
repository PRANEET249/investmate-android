package com.investmate.app.domain.integrations

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class StatementImportAndNavTest {

    @Test
    fun `AmfiNavParser parses post-Aug 2026 8-column NAVAll line accurately`() {
        val line = "122639;INF879O01027;-;Parag Parikh Flexi Cap Fund;Direct;Growth;86.4215;27-Nov-2026"
        val parsed = AmfiNavParser.parseLine(line)

        assertNotNull(parsed)
        assertEquals("122639", parsed!!.schemeCode)
        assertEquals("Direct", parsed.plan)
        assertEquals("Growth", parsed.option)
        assertEquals(86.4215, parsed.nav, 0.0001)
        assertEquals("27-Nov-2026", parsed.navDate)
    }

    @Test
    fun `AmfiNavParser remains backward compatible with legacy 6-column NAVAll line`() {
        val legacyLine = "122639;INF879O01027;-;Parag Parikh Flexi Cap Fund - Direct Plan - Growth;78.1200;18-Aug-2026"
        val parsed = AmfiNavParser.parseLine(legacyLine)

        assertNotNull(parsed)
        assertEquals(78.1200, parsed!!.nav, 0.0001)
        assertEquals("18-Aug-2026", parsed.navDate)
    }

    @Test
    fun `AmfiNavParser ignores header and AMC title lines`() {
        assertNull(AmfiNavParser.parseLine("Scheme Code;ISIN Div Payout/ ISIN Growth;ISIN Div Reinvestment;Scheme Name;Plan;Option;Net Asset Value;Date"))
        assertNull(AmfiNavParser.parseLine("Open Ended Schemes(Equity Scheme - Flexi Cap Fund)"))
    }

    @Test
    fun `StatementImportParser parses quoted holdings CSV with rupee symbols and commas`() {
        val csv = """
            Name,Category,Invested (INR),Current Value (INR),Rate (% p.a.)
            "Nifty 50, Direct Growth",Mutual Fund,"1,50,000","1,85,000",13.5%
            Sovereign Gold Bond 2026,Gold,50000,62000,11.0
        """.trimIndent()

        val result = StatementImportParser.parseStatementText(csv)
        assertEquals(2, result.holdings.size)
        assertEquals("Nifty 50, Direct Growth", result.holdings[0].name)
        assertEquals("MUTUAL_FUND", result.holdings[0].category)
        assertEquals(150000.0, result.holdings[0].investedAmount, 0.01)
        assertEquals(185000.0, result.holdings[0].currentValue, 0.01)
        assertEquals("GOLD_SILVER", result.holdings[1].category)
    }

    @Test
    fun `StatementImportParser parses bank statement Debit and Credit columns`() {
        val result = StatementImportParser.parseStatementText(StatementImportParser.SAMPLE_BANK_TXN_CSV)

        assertEquals(3, result.transactions.size)
        assertEquals("INCOME", result.transactions[0].type)
        assertEquals(85000.0, result.transactions[0].amount, 0.01)
        assertEquals("EXPENSE", result.transactions[1].type)
        assertEquals(15000.0, result.transactions[1].amount, 0.01)
    }
}