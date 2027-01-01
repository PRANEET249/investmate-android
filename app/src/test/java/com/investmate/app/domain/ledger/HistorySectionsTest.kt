package com.investmate.app.domain.ledger

import com.investmate.app.data.local.entity.TransactionEntity
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class HistorySectionsTest {

    @Test
    fun `separates Goal Savings and Investments cleanly from Expense and Income`() {
        val ts = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 20, 10, 0, 0) }.timeInMillis
        val txns = listOf(
            TransactionEntity("1", "ws", "Salary", "INCOME", "SALARY", 80000.0, ts),
            TransactionEntity("2", "ws", "Groceries", "EXPENSE", "GROCERIES", 10000.0, ts),
            TransactionEntity("3", "ws", "Home EMI", "EMI_PAYMENT", "HOME_LOAN", 20000.0, ts),
            TransactionEntity("4", "ws", "Investment: Nifty 50", "INVESTMENT", "MUTUAL_FUND", 15000.0, ts),
            TransactionEntity("5", "ws", "Goal Savings: Education", "GOAL_SAVINGS", "EDUCATION", 5000.0, ts)
        )

        val summary = TransactionLedgerAnalyzer.summarize(txns)
        assertEquals(80000.0, summary.totalIncome, 0.01)
        assertEquals(10000.0, summary.totalExpense, 0.01)
        assertEquals(20000.0, summary.totalEmiPaid, 0.01)
        assertEquals(15000.0, summary.totalInvested, 0.01)
        assertEquals(5000.0, summary.totalGoalSavings, 0.01)
        assertEquals(50000.0, summary.netCashflow, 0.01)

        val goalItems = TransactionLedgerAnalyzer.filterTransactions(txns, LedgerFilter.GOAL_SAVINGS, "")
        assertEquals(1, goalItems.size)
        assertEquals("Goal Savings: Education", goalItems.first().title)

        val period = CashflowPeriodAnalyzer.analyze(txns, CashflowPeriodMode.MONTH, 2026, 12)
        assertEquals(10000.0, period.currentExpense, 0.01)
        assertEquals(15000.0, period.currentInvested, 0.01)
        assertEquals(5000.0, period.currentGoalSavings, 0.01)
        assertEquals(50000.0, period.currentNet, 0.01)
    }

    @Test
    fun `validates GOAL_SAVINGS type and returns readable section badges`() {
        assertEquals(null, TransactionLedgerAnalyzer.validateTransaction("Goal Top-up", 2500.0, "GOAL_SAVINGS", "EDUCATION"))
        assertEquals("GOAL SAVINGS", TransactionLedgerAnalyzer.sectionDisplayName("GOAL_SAVINGS", isHindi = false))
        assertEquals("LOAN EMI", TransactionLedgerAnalyzer.sectionDisplayName("EMI_PAYMENT", isHindi = false))
    }
}