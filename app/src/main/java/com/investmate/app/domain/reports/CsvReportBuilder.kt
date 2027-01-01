package com.investmate.app.domain.reports

import com.investmate.app.data.local.entity.GoalEntity
import com.investmate.app.data.local.entity.InvestmentEntity
import com.investmate.app.data.local.entity.LiabilityEntity
import com.investmate.app.domain.analytics.PortfolioSummary
import java.util.Locale

object CsvReportBuilder {

    fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")
        return if (needsQuotes) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    fun buildWorkspaceStatementCsv(
        workspaceName: String,
        summary: PortfolioSummary,
        investments: List<InvestmentEntity>,
        liabilities: List<LiabilityEntity>,
        goals: List<GoalEntity>
    ): String {
        val sb = StringBuilder()
        sb.appendLine("InvestMate Financial Statement,${escapeCsv(workspaceName)}")
        sb.appendLine("Metric,Amount (INR)")
        sb.appendLine("Total Assets,${formatNum(summary.totalCurrentAssets)}")
        sb.appendLine("Total Invested,${formatNum(summary.totalInvested)}")
        sb.appendLine("Total Gain/Loss,${formatNum(summary.totalAbsoluteGain)}")
        sb.appendLine("Total Liabilities,${formatNum(summary.totalLiabilities)}")
        sb.appendLine("Net Worth,${formatNum(summary.netWorth)}")
        sb.appendLine("Weighted Return (%),${formatNum(summary.weightedExpectedReturnPercent)}")
        sb.appendLine()

        sb.appendLine("INVESTMENTS & ASSETS")
        sb.appendLine("Name,Category,Invested (INR),Current Value (INR),Rate (% p.a.)")
        investments.forEach { inv ->
            sb.appendLine(
                "${escapeCsv(inv.name)},${escapeCsv(inv.category)},${formatNum(inv.investedAmount)},${formatNum(inv.currentValue)},${formatNum(inv.interestRate)}"
            )
        }
        sb.appendLine()

        sb.appendLine("LIABILITIES & LOANS")
        sb.appendLine("Name,Category,Total Loan (INR),Outstanding (INR),Monthly EMI (INR)")
        liabilities.forEach { loan ->
            sb.appendLine(
                "${escapeCsv(loan.name)},${escapeCsv(loan.category)},${formatNum(loan.totalLoanAmount)},${formatNum(loan.outstandingAmount)},${formatNum(loan.monthlyEmi)}"
            )
        }
        sb.appendLine()

        sb.appendLine("LIFE GOALS")
        sb.appendLine("Goal,Category,Saved (INR),Target (INR),Completion (%)")
        goals.forEach { goal ->
            val pct = if (goal.targetAmount > 0.0) (goal.currentAmount / goal.targetAmount) * 100.0 else 0.0
            sb.appendLine(
                "${escapeCsv(goal.title)},${escapeCsv(goal.category)},${formatNum(goal.currentAmount)},${formatNum(goal.targetAmount)},${formatNum(pct)}"
            )
        }
        return sb.toString()
    }

    private fun formatNum(value: Double): String = String.format(Locale.US, "%.2f", value)
}