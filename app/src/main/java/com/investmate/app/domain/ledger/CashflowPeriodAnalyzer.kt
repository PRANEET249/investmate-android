package com.investmate.app.domain.ledger

import com.investmate.app.data.local.entity.TransactionEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

enum class CashflowPeriodMode {
    MONTH,
    YEAR,
    ALL
}

data class PeriodCashflowComparison(
    val periodLabel: String,
    val previousPeriodLabel: String,
    val currentIncome: Double,
    val currentExpense: Double,
    val currentEmi: Double,
    val currentNet: Double,
    val currentCount: Int,
    val previousIncome: Double,
    val previousExpense: Double,
    val previousEmi: Double,
    val previousNet: Double,
    val previousCount: Int,
    val netDeltaAmount: Double,
    val netDeltaPercent: Double?,
    val expenseDeltaAmount: Double,
    val filteredTransactions: List<TransactionEntity>,
    val currentInvested: Double = 0.0,
    val currentGoalSavings: Double = 0.0
)

object CashflowPeriodAnalyzer {

    fun analyze(
        transactions: List<TransactionEntity>,
        mode: CashflowPeriodMode,
        year: Int,
        monthOneBased: Int
    ): PeriodCashflowComparison {
        if (mode == CashflowPeriodMode.ALL) {
            val sum = summarizeBucket(transactions)
            return PeriodCashflowComparison(
                periodLabel = "All Time",
                previousPeriodLabel = "",
                currentIncome = sum.income,
                currentExpense = sum.expense,
                currentEmi = sum.emi,
                currentNet = sum.net,
                currentCount = sum.count,
                previousIncome = 0.0,
                previousExpense = 0.0,
                previousEmi = 0.0,
                previousNet = 0.0,
                previousCount = 0,
                netDeltaAmount = 0.0,
                netDeltaPercent = null,
                expenseDeltaAmount = 0.0,
                filteredTransactions = transactions,
                currentInvested = sum.invested,
                currentGoalSavings = sum.goalSavings
            )
        }

        val safeMonth = monthOneBased.coerceIn(1, 12)
        val prevYear: Int
        val prevMonth: Int
        val currentLabel: String
        val prevLabel: String

        if (mode == CashflowPeriodMode.MONTH) {
            val curCal = Calendar.getInstance().apply {
                clear()
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, safeMonth - 1)
                set(Calendar.DAY_OF_MONTH, 1)
            }
            val fmt = SimpleDateFormat("MMM yyyy", Locale.US)
            currentLabel = fmt.format(curCal.time)

            val prevCal = (curCal.clone() as Calendar).apply { add(Calendar.MONTH, -1) }
            prevYear = prevCal.get(Calendar.YEAR)
            prevMonth = prevCal.get(Calendar.MONTH) + 1
            prevLabel = fmt.format(prevCal.time)
        } else {
            currentLabel = year.toString()
            prevYear = year - 1
            prevMonth = 1
            prevLabel = prevYear.toString()
        }

        val currentItems = ArrayList<TransactionEntity>()
        val previousItems = ArrayList<TransactionEntity>()
        val cal = Calendar.getInstance()

        for (txn in transactions) {
            cal.timeInMillis = txn.timestamp
            val tYear = cal.get(Calendar.YEAR)
            val tMonth = cal.get(Calendar.MONTH) + 1
            if (mode == CashflowPeriodMode.MONTH) {
                if (tYear == year && tMonth == safeMonth) currentItems.add(txn)
                else if (tYear == prevYear && tMonth == prevMonth) previousItems.add(txn)
            } else {
                if (tYear == year) currentItems.add(txn)
                else if (tYear == prevYear) previousItems.add(txn)
            }
        }

        val curSum = summarizeBucket(currentItems)
        val prevSum = summarizeBucket(previousItems)
        val netDelta = curSum.net - prevSum.net
        val netPct = if (abs(prevSum.net) >= 1.0) {
            (netDelta / abs(prevSum.net)) * 100.0
        } else {
            null
        }
        val curOutflow = curSum.expense + curSum.emi
        val prevOutflow = prevSum.expense + prevSum.emi

        return PeriodCashflowComparison(
            periodLabel = currentLabel,
            previousPeriodLabel = prevLabel,
            currentIncome = curSum.income,
            currentExpense = curSum.expense,
            currentEmi = curSum.emi,
            currentNet = curSum.net,
            currentCount = curSum.count,
            previousIncome = prevSum.income,
            previousExpense = prevSum.expense,
            previousEmi = prevSum.emi,
            previousNet = prevSum.net,
            previousCount = prevSum.count,
            netDeltaAmount = netDelta,
            netDeltaPercent = netPct,
            expenseDeltaAmount = curOutflow - prevOutflow,
            filteredTransactions = currentItems,
            currentInvested = curSum.invested,
            currentGoalSavings = curSum.goalSavings
        )
    }

    private data class BucketSummary(
        val income: Double,
        val expense: Double,
        val emi: Double,
        val invested: Double,
        val goalSavings: Double,
        val net: Double,
        val count: Int
    )

    private fun summarizeBucket(items: List<TransactionEntity>): BucketSummary {
        var inc = 0.0
        var exp = 0.0
        var emi = 0.0
        var inv = 0.0
        var goalSav = 0.0
        for (t in items) {
            when (t.type.uppercase(Locale.US)) {
                "INCOME" -> inc += t.amount
                "EXPENSE" -> exp += t.amount
                "EMI_PAYMENT" -> emi += t.amount
                "INVESTMENT" -> inv += t.amount
                "GOAL_SAVINGS" -> goalSav += t.amount
            }
        }
        return BucketSummary(
            income = inc,
            expense = exp,
            emi = emi,
            invested = inv,
            goalSavings = goalSav,
            net = inc - exp - emi,
            count = items.size
        )
    }
}