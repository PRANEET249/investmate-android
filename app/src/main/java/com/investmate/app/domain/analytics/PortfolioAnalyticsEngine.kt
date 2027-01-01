package com.investmate.app.domain.analytics

import com.investmate.app.data.local.entity.InvestmentEntity
import com.investmate.app.data.local.entity.LiabilityEntity
import com.investmate.app.data.local.entity.NetWorthSnapshotEntity
import kotlin.math.roundToInt

data class CategoryAllocation(
    val category: String,
    val investedAmount: Double,
    val currentValue: Double,
    val allocationPercent: Double,
    val absoluteGain: Double,
    val gainPercent: Double
)

data class PortfolioSummary(
    val totalInvested: Double,
    val totalCurrentAssets: Double,
    val totalAbsoluteGain: Double,
    val totalGainPercent: Double,
    val totalLiabilities: Double,
    val netWorth: Double,
    val weightedExpectedReturnPercent: Double,
    val debtToAssetRatioPercent: Double,
    val diversificationScore: Int,
    val concentrationWarning: String?
)

data class NetWorthTrend(
    val startNetWorth: Double,
    val endNetWorth: Double,
    val absoluteChange: Double,
    val percentChange: Double,
    val snapshotCount: Int
)

object PortfolioAnalyticsEngine {

    fun computeAllocation(investments: List<InvestmentEntity>): List<CategoryAllocation> {
        if (investments.isEmpty()) return emptyList()
        val totalCurrent = investments.sumOf { it.currentValue }.coerceAtLeast(0.0)
        if (totalCurrent <= 0.0) return emptyList()

        return investments
            .groupBy { it.category }
            .map { (category, items) ->
                val invested = items.sumOf { it.investedAmount }
                val current = items.sumOf { it.currentValue }
                val gain = current - invested
                val gainPct = if (invested > 0.0) (gain / invested) * 100.0 else 0.0
                val allocPct = (current / totalCurrent) * 100.0
                CategoryAllocation(
                    category = category,
                    investedAmount = invested,
                    currentValue = current,
                    allocationPercent = allocPct,
                    absoluteGain = gain,
                    gainPercent = gainPct
                )
            }
            .sortedByDescending { it.currentValue }
    }

    fun computeSummary(
        investments: List<InvestmentEntity>,
        liabilities: List<LiabilityEntity>
    ): PortfolioSummary {
        val totalInvested = investments.sumOf { it.investedAmount }
        val totalAssets = investments.sumOf { it.currentValue }
        val totalLiabilities = liabilities.sumOf { it.outstandingAmount }
        val totalGain = totalAssets - totalInvested
        val gainPct = if (totalInvested > 0.0) (totalGain / totalInvested) * 100.0 else 0.0
        val netWorth = totalAssets - totalLiabilities

        val weightedReturn = if (totalAssets > 0.0) {
            investments.sumOf { it.currentValue * it.interestRate } / totalAssets
        } else {
            0.0
        }

        val debtToAssetRatio = if (totalAssets > 0.0) {
            (totalLiabilities / totalAssets) * 100.0
        } else if (totalLiabilities > 0.0) {
            100.0
        } else {
            0.0
        }

        val allocations = computeAllocation(investments)
        // Herfindahl-Hirschman Index (HHI) based diversification score (0..100)
        val hhi = allocations.sumOf { (it.allocationPercent / 100.0) * (it.allocationPercent / 100.0) }
        val diversificationScore = if (allocations.isEmpty()) {
            0
        } else {
            ((1.0 - hhi) * 100.0 + (allocations.size.coerceAtMost(5) * 4.0))
                .roundToInt()
                .coerceIn(10, 100)
        }

        val topCategory = allocations.firstOrNull()
        val concentrationWarning = if (topCategory != null && topCategory.allocationPercent > 60.0) {
            "High concentration: ${topCategory.category} accounts for ${String.format(java.util.Locale.US, "%.1f", topCategory.allocationPercent)}% of your portfolio."
        } else {
            null
        }

        return PortfolioSummary(
            totalInvested = totalInvested,
            totalCurrentAssets = totalAssets,
            totalAbsoluteGain = totalGain,
            totalGainPercent = gainPct,
            totalLiabilities = totalLiabilities,
            netWorth = netWorth,
            weightedExpectedReturnPercent = weightedReturn,
            debtToAssetRatioPercent = debtToAssetRatio,
            diversificationScore = diversificationScore,
            concentrationWarning = concentrationWarning
        )
    }

    fun computeNetWorthTrend(snapshots: List<NetWorthSnapshotEntity>): NetWorthTrend {
        if (snapshots.isEmpty()) {
            return NetWorthTrend(0.0, 0.0, 0.0, 0.0, 0)
        }
        val sorted = snapshots.sortedBy { it.recordedAtMillis }
        val start = sorted.first().netWorth
        val end = sorted.last().netWorth
        val change = end - start
        val pct = if (start != 0.0) (change / kotlin.math.abs(start)) * 100.0 else 0.0
        return NetWorthTrend(
            startNetWorth = start,
            endNetWorth = end,
            absoluteChange = change,
            percentChange = pct,
            snapshotCount = sorted.size
        )
    }
}