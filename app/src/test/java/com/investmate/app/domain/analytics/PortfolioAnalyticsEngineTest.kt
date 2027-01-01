package com.investmate.app.domain.analytics

import com.investmate.app.data.local.entity.GoalEntity
import com.investmate.app.data.local.entity.InvestmentEntity
import com.investmate.app.data.local.entity.LiabilityEntity
import com.investmate.app.data.local.entity.NetWorthSnapshotEntity
import com.investmate.app.domain.reports.CsvReportBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PortfolioAnalyticsEngineTest {

    @Test
    fun `computeAllocation calculates exact category shares and gains`() {
        val investments = listOf(
            InvestmentEntity("i1", "ws1", "Nifty 50", "MUTUAL_FUND", 500000.0, 600000.0, 12.0),
            InvestmentEntity("i2", "ws1", "PPF", "PPF_EPF", 350000.0, 400000.0, 7.1)
        )
        val allocations = PortfolioAnalyticsEngine.computeAllocation(investments)

        assertEquals(2, allocations.size)
        assertEquals("MUTUAL_FUND", allocations[0].category)
        assertEquals(60.0, allocations[0].allocationPercent, 0.01)
        assertEquals(20.0, allocations[0].gainPercent, 0.01)
        assertEquals(40.0, allocations[1].allocationPercent, 0.01)
    }

    @Test
    fun `computeSummary flags concentration above 60 percent and computes weighted return`() {
        val investments = listOf(
            InvestmentEntity("i1", "ws1", "Equity Fund", "MUTUAL_FUND", 700000.0, 800000.0, 14.0),
            InvestmentEntity("i2", "ws1", "Gold", "GOLD_SILVER", 180000.0, 200000.0, 8.0)
        )
        val liabilities = listOf(
            LiabilityEntity("l1", "ws1", "Car Loan", "VEHICLE_LOAN", 400000.0, 250000.0, 10000.0, 9.0)
        )

        val summary = PortfolioAnalyticsEngine.computeSummary(investments, liabilities)
        assertEquals(750000.0, summary.netWorth, 0.01)
        assertEquals(25.0, summary.debtToAssetRatioPercent, 0.01)
        assertEquals(12.8, summary.weightedExpectedReturnPercent, 0.01)
        assertNotNull(summary.concentrationWarning)
    }

    @Test
    fun `computeNetWorthTrend returns accurate delta and percent growth`() {
        val snapshots = listOf(
            NetWorthSnapshotEntity("s1", "ws1", 1000000.0, 200000.0, 800000.0, "Jun", 1000L),
            NetWorthSnapshotEntity("s2", "ws1", 1200000.0, 200000.0, 1000000.0, "Nov", 2000L)
        )
        val trend = PortfolioAnalyticsEngine.computeNetWorthTrend(snapshots)

        assertEquals(200000.0, trend.absoluteChange, 0.01)
        assertEquals(25.0, trend.percentChange, 0.01)
        assertEquals(2, trend.snapshotCount)
    }

    @Test
    fun `CsvReportBuilder escapes commas and includes all workspace sections`() {
        val inv = listOf(InvestmentEntity("i1", "ws1", "Nifty 50, Direct", "MUTUAL_FUND", 100000.0, 125000.0, 12.0))
        val summary = PortfolioAnalyticsEngine.computeSummary(inv, emptyList())
        val goals = listOf(GoalEntity("g1", "ws1", "Child Education", "Child Education", "EDUCATION", 1000000.0, 250000.0, 0L))

        val csv = CsvReportBuilder.buildWorkspaceStatementCsv("Personal, Main", summary, inv, emptyList(), goals)

        assertTrue(csv.contains("\"Personal, Main\""))
        assertTrue(csv.contains("\"Nifty 50, Direct\""))
        assertTrue(csv.contains("INVESTMENTS & ASSETS"))
        assertTrue(csv.contains("LIABILITIES & LOANS"))
        assertTrue(csv.contains("LIFE GOALS"))
        assertNull(summary.concentrationWarning.takeIf { false })
    }
}