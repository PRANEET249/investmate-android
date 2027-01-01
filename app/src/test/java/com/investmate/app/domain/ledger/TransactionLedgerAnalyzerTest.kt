package com.investmate.app.domain.ledger

import com.investmate.app.data.local.entity.TransactionEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class TransactionLedgerAnalyzerTest {

    private val sample = listOf(
        TransactionEntity("t1", "ws1", "Monthly Salary", "INCOME", "SALARY", 85000.0, 100L, "", false),
        TransactionEntity("t2", "ws1", "Groceries", "EXPENSE", "GROCERIES", 12000.0, 200L, "", false),
        TransactionEntity("t3", "ws1", "EMI: Home Loan (Principal ₹10,304, Interest ₹20,896)", "EMI_PAYMENT", "HOME_LOAN", 31200.0, 300L, "l1", false),
        TransactionEntity("t4", "ws1", "Nifty 50 SIP", "INVESTMENT", "MUTUAL_FUND", 15000.0, 400L, "i1", false)
    )

    @Test
    fun `summarize calculates income, expense, emi, investment and net cashflow`() {
        val summary = TransactionLedgerAnalyzer.summarize(sample)
        assertEquals(85000.0, summary.totalIncome, 0.01)
        assertEquals(12000.0, summary.totalExpense, 0.01)
        assertEquals(31200.0, summary.totalEmiPaid, 0.01)
        assertEquals(15000.0, summary.totalInvested, 0.01)
        assertEquals(41800.0, summary.netCashflow, 0.01)
        assertEquals(4, summary.count)
    }

    @Test
    fun `filterTransactions filters by type and case-insensitive search`() {
        val emis = TransactionLedgerAnalyzer.filterTransactions(sample, LedgerFilter.EMI_PAYMENT, "")
        assertEquals(1, emis.size)
        assertEquals("t3", emis.first().transactionId)

        val searched = TransactionLedgerAnalyzer.filterTransactions(sample, LedgerFilter.ALL, "nifty")
        assertEquals(1, searched.size)
        assertEquals("t4", searched.first().transactionId)
    }

    @Test
    fun `validateTransaction rejects empty fields and non-positive amounts`() {
        assertNotNull(TransactionLedgerAnalyzer.validateTransaction("", 500.0, "EXPENSE", "FOOD"))
        assertNotNull(TransactionLedgerAnalyzer.validateTransaction("Lunch", 0.0, "EXPENSE", "FOOD"))
        assertNotNull(TransactionLedgerAnalyzer.validateTransaction("Lunch", 500.0, "UNKNOWN", "FOOD"))
        assertNull(TransactionLedgerAnalyzer.validateTransaction("Lunch", 250.0, "EXPENSE", "FOOD"))
    }

    @Test
    fun `extractEmiSplitNote parses principal and interest metadata from EMI titles`() {
        val note = TransactionLedgerAnalyzer.extractEmiSplitNote(sample[2].title)
        assertEquals("Principal ₹10,304, Interest ₹20,896", note)
        assertNull(TransactionLedgerAnalyzer.extractEmiSplitNote("Groceries"))
    }
}