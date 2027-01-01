package com.investmate.app.domain.ledger

import com.investmate.app.data.local.entity.TransactionEntity

enum class LedgerFilter(val labelEn: String, val labelHi: String) {
    ALL("All", "सभी"),
    INCOME("Income", "आय"),
    EXPENSE("Expense", "खर्च"),
    EMI_PAYMENT("Loans / EMI", "ऋण / EMI"),
    INVESTMENT("Investments", "निवेश"),
    GOAL_SAVINGS("Goals", "लक्ष्य")
}

data class LedgerSummary(
    val totalIncome: Double,
    val totalExpense: Double,
    val totalEmiPaid: Double,
    val totalInvested: Double,
    val netCashflow: Double,
    val count: Int,
    val totalGoalSavings: Double = 0.0
)

object TransactionLedgerAnalyzer {

    val validTypes = listOf("INCOME", "EXPENSE", "EMI_PAYMENT", "INVESTMENT", "GOAL_SAVINGS")

    fun sectionDisplayName(type: String, isHindi: Boolean = false): String {
        return when (type.uppercase()) {
            "INCOME" -> if (isHindi) "आय" else "INCOME"
            "EXPENSE" -> if (isHindi) "खर्च" else "EXPENSE"
            "EMI_PAYMENT" -> if (isHindi) "ऋण EMI" else "LOAN EMI"
            "INVESTMENT" -> if (isHindi) "निवेश" else "INVESTMENT"
            "GOAL_SAVINGS" -> if (isHindi) "लक्ष्य बचत" else "GOAL SAVINGS"
            else -> type.uppercase()
        }
    }

    fun validateTransaction(
        title: String,
        amount: Double?,
        type: String,
        category: String
    ): String? {
        return when {
            title.trim().isEmpty() -> "Transaction title is required."
            title.trim().length > 100 -> "Title cannot exceed 100 characters."
            amount == null || amount <= 0.0 -> "Amount must be greater than 0."
            type.trim().uppercase() !in validTypes -> "Select a valid transaction type."
            category.trim().isEmpty() -> "Category is required."
            else -> null
        }
    }

    fun filterTransactions(
        items: List<TransactionEntity>,
        filter: LedgerFilter,
        query: String
    ): List<TransactionEntity> {
        val q = query.trim()
        return items.filter { item ->
            val matchesType = when (filter) {
                LedgerFilter.ALL -> true
                LedgerFilter.INCOME -> item.type.equals("INCOME", ignoreCase = true)
                LedgerFilter.EXPENSE -> item.type.equals("EXPENSE", ignoreCase = true)
                LedgerFilter.EMI_PAYMENT -> item.type.equals("EMI_PAYMENT", ignoreCase = true)
                LedgerFilter.INVESTMENT -> item.type.equals("INVESTMENT", ignoreCase = true)
                LedgerFilter.GOAL_SAVINGS -> item.type.equals("GOAL_SAVINGS", ignoreCase = true)
            }
            val matchesQuery = q.isEmpty() ||
                item.title.contains(q, ignoreCase = true) ||
                item.category.contains(q, ignoreCase = true) ||
                item.type.contains(q, ignoreCase = true)
            matchesType && matchesQuery
        }
    }

    fun summarize(items: List<TransactionEntity>): LedgerSummary {
        var income = 0.0
        var expense = 0.0
        var emi = 0.0
        var invested = 0.0
        var goalSavings = 0.0

        for (item in items) {
            when (item.type.uppercase()) {
                "INCOME" -> income += item.amount
                "EXPENSE" -> expense += item.amount
                "EMI_PAYMENT" -> emi += item.amount
                "INVESTMENT" -> invested += item.amount
                "GOAL_SAVINGS" -> goalSavings += item.amount
            }
        }
        val net = income - expense - emi
        return LedgerSummary(
            totalIncome = income,
            totalExpense = expense,
            totalEmiPaid = emi,
            totalInvested = invested,
            netCashflow = net,
            count = items.size,
            totalGoalSavings = goalSavings
        )
    }

    fun extractEmiSplitNote(title: String): String? {
        val start = title.indexOf('(')
        val end = title.lastIndexOf(')')
        if (start >= 0 && end > start) {
            val inside = title.substring(start + 1, end).trim()
            if (inside.contains("Principal", ignoreCase = true)) {
                return inside
            }
        }
        return null
    }
}