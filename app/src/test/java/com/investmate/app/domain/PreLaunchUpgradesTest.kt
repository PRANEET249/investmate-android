package com.investmate.app.domain

import com.investmate.app.data.local.entity.TransactionEntity
import com.investmate.app.domain.calculator.NpsCalculatorEngine
import com.investmate.app.domain.ledger.CashflowPeriodAnalyzer
import com.investmate.app.domain.ledger.CashflowPeriodMode
import com.investmate.app.domain.mf.MutualFundReportAnalyzer
import com.investmate.app.domain.reminders.ReminderScheduleCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class PreLaunchUpgradesTest {

    @Test
    fun `CashflowPeriodAnalyzer compares current month against previous month accurately`() {
        fun ts(y: Int, m: Int, d: Int): Long = Calendar.getInstance().apply {
            clear()
            set(y, m - 1, d, 10, 0, 0)
        }.timeInMillis

        val txns = listOf(
            TransactionEntity("1", "ws", "Salary", "INCOME", "SALARY", 100000.0, ts(2026, 12, 1)),
            TransactionEntity("2", "ws", "Groceries", "EXPENSE", "GROCERIES", 20000.0, ts(2026, 12, 5)),
            TransactionEntity("3", "ws", "Home EMI", "EMI_PAYMENT", "HOME_LOAN", 25000.0, ts(2026, 12, 10)),
            TransactionEntity("4", "ws", "Nov Salary", "INCOME", "SALARY", 90000.0, ts(2026, 11, 1)),
            TransactionEntity("5", "ws", "Nov Rent", "EXPENSE", "BILLS", 40000.0, ts(2026, 11, 5))
        )

        val cmp = CashflowPeriodAnalyzer.analyze(txns, CashflowPeriodMode.MONTH, year = 2026, monthOneBased = 12)
        assertEquals(100000.0, cmp.currentIncome, 0.01)
        assertEquals(20000.0, cmp.currentExpense, 0.01)
        assertEquals(25000.0, cmp.currentEmi, 0.01)
        assertEquals(55000.0, cmp.currentNet, 0.01)
        assertEquals(50000.0, cmp.previousNet, 0.01)
        assertEquals(5000.0, cmp.netDeltaAmount, 0.01)
        assertEquals(10.0, cmp.netDeltaPercent!!, 0.01)
        assertEquals(3, cmp.filteredTransactions.size)
    }

    @Test
    fun `CashflowPeriodAnalyzer compares year against previous year`() {
        fun ts(y: Int, m: Int, d: Int): Long = Calendar.getInstance().apply {
            clear()
            set(y, m - 1, d, 10, 0, 0)
        }.timeInMillis

        val txns = listOf(
            TransactionEntity("1", "ws", "2026 Bonus", "INCOME", "SALARY", 200000.0, ts(2026, 6, 1)),
            TransactionEntity("2", "ws", "2025 Bonus", "INCOME", "SALARY", 100000.0, ts(2025, 6, 1))
        )
        val cmp = CashflowPeriodAnalyzer.analyze(txns, CashflowPeriodMode.YEAR, year = 2026, monthOneBased = 12)
        assertEquals("2026", cmp.periodLabel)
        assertEquals("2025", cmp.previousPeriodLabel)
        assertEquals(100000.0, cmp.netDeltaAmount, 0.01)
        assertEquals(100.0, cmp.netDeltaPercent!!, 0.01)
    }

    @Test
    fun `ReminderScheduleCalculator computes quarterly half-yearly and annual SIP countdowns`() {
        // Today = 16 Dec 2026. Quarterly SIP anchored in Jan (Jan, Apr, Jul, Oct) on Day 10 -> Next is 10 Jan 2027 (25 days)
        val q = ReminderScheduleCalculator.calculateNextDueCountdown(
            todayYear = 2026, todayMonthOneBased = 12, todayDay = 16,
            configuredDueDay = 10, frequency = "QUARTERLY", startMonthOneBased = 1
        )
        assertNotNull(q)
        assertEquals(2027, q!!.nextDueYear)
        assertEquals(1, q.nextDueMonthOneBased)
        assertEquals(25, q.daysRemaining)

        // Zero-day countdown match when today == due day
        val dueToday = ReminderScheduleCalculator.calculateNextDueCountdown(
            todayYear = 2026, todayMonthOneBased = 12, todayDay = 16,
            configuredDueDay = 16, frequency = "ANNUALLY", startMonthOneBased = 12
        )
        assertNotNull(dueToday)
        assertEquals(0, dueToday!!.daysRemaining)
    }

    @Test
    fun `NpsCalculatorEngine computes 60-40 lump sum annuity and monthly pension`() {
        val nps = NpsCalculatorEngine.calculate(
            monthlyContribution = 5000.0,
            currentAge = 30,
            retirementAge = 60,
            expectedReturnPercent = 10.0,
            annuityPercent = 40,
            annuityRatePercent = 6.0
        )
        assertEquals(30, nps.yearsToRetirement)
        assertEquals(1800000.0, nps.totalInvested, 0.01)
        assertTrue(nps.totalCorpus > 11000000.0)
        assertEquals(nps.totalCorpus * 0.60, nps.taxFreeLumpSum, 1.0)
        assertEquals(nps.totalCorpus * 0.40, nps.annuityCorpus, 1.0)
        assertEquals((nps.annuityCorpus * 0.06) / 12.0, nps.estimatedMonthlyPension, 1.0)
    }

    @Test
    fun `MutualFundReportAnalyzer parses MFapi search and historical NAV returns`() {
        val searchJson = """[{"schemeCode":120716,"schemeName":"UTI Nifty 50 Index Fund - Direct Plan - Growth"}]"""
        val results = MutualFundReportAnalyzer.parseSearchResults(searchJson)
        assertEquals(1, results.size)
        assertEquals("120716", results.first().schemeCode)

        val detailJson = """
            {
              "meta": {
                "fund_house": "UTI Mutual Fund",
                "scheme_category": "Index Funds",
                "scheme_code": 120716,
                "scheme_name": "UTI Nifty 50 Index Fund - Direct Plan - Growth"
              },
              "data": [
                {"date": "16-12-2026", "nav": "165.00"},
                {"date": "15-12-2026", "nav": "160.00"},
                {"date": "16-11-2026", "nav": "150.00"},
                {"date": "16-12-2025", "nav": "132.00"}
              ]
            }
        """.trimIndent()
        val report = MutualFundReportAnalyzer.parseSchemeDetailJson(detailJson).getOrThrow()
        assertEquals(165.0, report.latestNav, 0.01)
        assertEquals(10.0, report.returns.oneMonthPct!!, 0.1)
        assertEquals(25.0, report.returns.oneYearPct!!, 0.1)
        assertEquals(165.0, report.high52Week, 0.01)
        assertEquals(132.0, report.low52Week, 0.01)
    }

    @Test
    fun `MutualFundReportAnalyzer projects multi-frequency SIP wealth accurately`() {
        val projected = MutualFundReportAnalyzer.projectHoldingValue(
            currentValue = 100000.0,
            periodicSipAmount = 10000.0,
            sipFrequency = "QUARTERLY",
            annualReturnPct = 12.0,
            years = 3
        )
        assertTrue(projected > 250000.0)
    }
}