package com.investmate.app.domain.integrations

data class ParsedHoldingRow(
    val name: String,
    val category: String,
    val investedAmount: Double,
    val currentValue: Double,
    val interestRate: Double
)

data class ParsedTransactionRow(
    val title: String,
    val type: String,
    val category: String,
    val amount: Double
)

data class StatementParseResult(
    val holdings: List<ParsedHoldingRow>,
    val transactions: List<ParsedTransactionRow>,
    val rejectedRows: Int
)

object StatementImportParser {

    fun splitCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                    current.append('"')
                    i++
                }
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> {
                    result.add(current.toString().trim())
                    current.clear()
                }
                else -> current.append(ch)
            }
            i++
        }
        result.add(current.toString().trim())
        return result
    }

    private fun parseAmount(raw: String?): Double? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw
            .replace("₹", "")
            .replace("Rs.", "", ignoreCase = true)
            .replace("INR", "", ignoreCase = true)
            .replace(",", "")
            .replace("%", "")
            .trim()
        return cleaned.toDoubleOrNull()
    }

    private fun normalizeCategory(raw: String?): String {
        val text = raw?.trim()?.uppercase() ?: return "MUTUAL_FUND"
        return when {
            text.contains("MUTUAL") || text.contains("MF") || text.contains("SIP") -> "MUTUAL_FUND"
            text.contains("STOCK") || text.contains("EQUITY") || text.contains("ETF") -> "STOCK_ETF"
            text.contains("PPF") || text.contains("EPF") || text.contains("PF") -> "PPF_EPF"
            text.contains("FD") || text.contains("RD") || text.contains("DEPOSIT") -> "FD_RD"
            text.contains("GOLD") || text.contains("SILVER") || text.contains("SGB") -> "GOLD_SILVER"
            text.contains("POST") || text.contains("NSC") || text.contains("SSY") -> "POST_OFFICE"
            text.contains("REAL") || text.contains("PROP") -> "REAL_ESTATE"
            text.contains("BANK") || text.contains("SAVING") -> "BANK_SAVINGS"
            else -> text.replace(" ", "_").ifBlank { "MUTUAL_FUND" }
        }
    }

    /**
     * Auto-detects Holdings CSV (Zerodha/Groww/CAMS/InvestMate export) vs Bank/Expense Transactions CSV.
     */
    fun parseStatementText(rawText: String): StatementParseResult {
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return StatementParseResult(emptyList(), emptyList(), 0)

        val holdings = mutableListOf<ParsedHoldingRow>()
        val transactions = mutableListOf<ParsedTransactionRow>()
        var rejected = 0

        var mode = "AUTO" // AUTO, HOLDINGS, TRANSACTIONS
        var headerCols: List<String> = emptyList()

        for (line in lines) {
            val cols = splitCsvLine(line)
            val lowerLine = line.lowercase()

            // Section markers (e.g., from InvestMate's own Phase 6 CSV export)
            if (lowerLine.startsWith("investments & assets")) {
                mode = "HOLDINGS"
                headerCols = emptyList()
                continue
            }
            if (lowerLine.startsWith("liabilities & loans") || lowerLine.startsWith("life goals")) {
                mode = "SKIP"
                continue
            }
            if (mode == "SKIP") continue

            // Detect header row
            val isHoldingsHeader = (lowerLine.contains("instrument") || lowerLine.contains("scheme") || lowerLine.contains("symbol") || lowerLine.contains("name")) &&
                (lowerLine.contains("invested") || lowerLine.contains("buy") || lowerLine.contains("current") || lowerLine.contains("cur. val"))
            val isTxnHeader = (lowerLine.contains("narration") || lowerLine.contains("description") || lowerLine.contains("title") || lowerLine.contains("particulars")) &&
                (lowerLine.contains("amount") || lowerLine.contains("debit") || lowerLine.contains("credit"))

            if (isHoldingsHeader) {
                mode = "HOLDINGS"
                headerCols = cols.map { it.lowercase() }
                continue
            }
            if (isTxnHeader) {
                mode = "TRANSACTIONS"
                headerCols = cols.map { it.lowercase() }
                continue
            }

            if (mode == "HOLDINGS") {
                val nameIdx = headerCols.indexOfFirst { it.contains("name") || it.contains("instrument") || it.contains("scheme") || it.contains("symbol") }.takeIf { it >= 0 } ?: 0
                val catIdx = headerCols.indexOfFirst { it.contains("category") || it.contains("type") }.takeIf { it >= 0 } ?: 1
                val invIdx = headerCols.indexOfFirst { it.contains("invested") || it.contains("buy") || it.contains("cost") }.takeIf { it >= 0 } ?: 2
                val curIdx = headerCols.indexOfFirst { it.contains("current") || it.contains("cur. val") || it.contains("market") || it.contains("value") }.takeIf { it >= 0 } ?: 3
                val rateIdx = headerCols.indexOfFirst { it.contains("rate") || it.contains("return") || it.contains("cagr") }

                val name = cols.getOrNull(nameIdx)?.trim().orEmpty()
                val invested = parseAmount(cols.getOrNull(invIdx))
                val current = parseAmount(cols.getOrNull(curIdx)) ?: invested
                val rate = if (rateIdx >= 0) parseAmount(cols.getOrNull(rateIdx)) ?: 10.0 else 10.0

                if (name.isNotBlank() && invested != null && invested > 0.0 && current != null) {
                    holdings.add(
                        ParsedHoldingRow(
                            name = name,
                            category = normalizeCategory(cols.getOrNull(catIdx)),
                            investedAmount = invested,
                            currentValue = current,
                            interestRate = rate
                        )
                    )
                } else {
                    rejected++
                }
            } else if (mode == "TRANSACTIONS") {
                val titleIdx = headerCols.indexOfFirst { it.contains("title") || it.contains("description") || it.contains("narration") || it.contains("particulars") }.takeIf { it >= 0 } ?: 0
                val typeIdx = headerCols.indexOfFirst { it.contains("type") }
                val catIdx = headerCols.indexOfFirst { it.contains("category") }
                val amountIdx = headerCols.indexOfFirst { it.contains("amount") }
                val debitIdx = headerCols.indexOfFirst { it.contains("debit") || it.contains("withdrawal") }
                val creditIdx = headerCols.indexOfFirst { it.contains("credit") || it.contains("deposit") }

                val title = cols.getOrNull(titleIdx)?.trim().orEmpty()
                val debitAmt = if (debitIdx >= 0) parseAmount(cols.getOrNull(debitIdx)) else null
                val creditAmt = if (creditIdx >= 0) parseAmount(cols.getOrNull(creditIdx)) else null
                val directAmt = if (amountIdx >= 0) parseAmount(cols.getOrNull(amountIdx)) else null

                val (resolvedType, resolvedAmount) = when {
                    creditAmt != null && creditAmt > 0.0 -> "INCOME" to creditAmt
                    debitAmt != null && debitAmt > 0.0 -> "EXPENSE" to debitAmt
                    directAmt != null && directAmt > 0.0 -> {
                        val rawType = if (typeIdx >= 0) cols.getOrNull(typeIdx)?.uppercase().orEmpty() else "EXPENSE"
                        val normalizedType = if (rawType in setOf("INCOME", "EXPENSE", "INVESTMENT", "EMI_PAYMENT")) rawType else "EXPENSE"
                        normalizedType to directAmt
                    }
                    else -> "" to 0.0
                }

                if (title.isNotBlank() && resolvedAmount > 0.0) {
                    transactions.add(
                        ParsedTransactionRow(
                            title = title,
                            type = resolvedType,
                            category = if (catIdx >= 0) cols.getOrNull(catIdx).orEmpty().ifBlank { "IMPORTED" } else "IMPORTED",
                            amount = resolvedAmount
                        )
                    )
                } else {
                    rejected++
                }
            }
        }

        return StatementParseResult(holdings, transactions, rejected)
    }

    const val SAMPLE_HOLDINGS_CSV = """Name,Category,Invested (INR),Current Value (INR),Rate (% p.a.)
Parag Parikh Flexi Cap Direct Growth,MUTUAL_FUND,150000,192500,16.4
HDFC Mid-Cap Opportunities Direct,MUTUAL_FUND,100000,124000,15.2
SBI 5-Year Tax Saver FD,FD_RD,200000,218500,6.8"""

    const val SAMPLE_BANK_TXN_CSV = """Date,Narration,Category,Debit,Credit
2026-11-01,Monthly Salary Credit,SALARY,0,85000
2026-11-05,SIP Auto-Debit Nifty 50,INVESTMENT,15000,0
2026-11-10,Electricity & Broadband Bill,UTILITIES,3250,0"""
}