package com.investmate.app.domain.backup

data class BackupGoalItem(
    val goalId: String,
    val title: String,
    val titleHindi: String,
    val category: String,
    val targetAmount: Double,
    val currentAmount: Double,
    val deadlineMillis: Long
)

data class BackupInvestmentItem(
    val investmentId: String,
    val name: String,
    val category: String,
    val investedAmount: Double,
    val currentValue: Double,
    val interestRate: Double,
    val updatedAt: Long
)

data class BackupLiabilityItem(
    val liabilityId: String,
    val name: String,
    val category: String,
    val totalLoanAmount: Double,
    val outstandingAmount: Double,
    val monthlyEmi: Double,
    val interestRate: Double,
    val updatedAt: Long
)

data class BackupTransactionItem(
    val transactionId: String,
    val title: String,
    val type: String,
    val category: String,
    val amount: Double,
    val timestamp: Long,
    val linkedEntityId: String
)

data class BackupSnapshotItem(
    val snapshotId: String,
    val totalAssets: Double,
    val totalLiabilities: Double,
    val netWorth: Double,
    val periodLabel: String,
    val recordedAtMillis: Long
)

data class WorkspaceBackupPayload(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val appName: String = "InvestMate",
    val workspaceName: String,
    val exportedAtMillis: Long,
    val goals: List<BackupGoalItem>,
    val investments: List<BackupInvestmentItem>,
    val liabilities: List<BackupLiabilityItem>,
    val transactions: List<BackupTransactionItem>,
    val snapshots: List<BackupSnapshotItem>
) {
    val totalRecords: Int
        get() = goals.size + investments.size + liabilities.size + transactions.size + snapshots.size

    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

object WorkspaceBackupCodec {

    fun encode(payload: WorkspaceBackupPayload): String {
        val sb = StringBuilder()
        sb.append("{\n")
        sb.append("  \"schemaVersion\": ${payload.schemaVersion},\n")
        sb.append("  \"appName\": ${jsonString(payload.appName)},\n")
        sb.append("  \"workspaceName\": ${jsonString(payload.workspaceName)},\n")
        sb.append("  \"exportedAtMillis\": ${payload.exportedAtMillis},\n")

        sb.append("  \"goals\": [\n")
        payload.goals.forEachIndexed { i, g ->
            sb.append("    {")
            sb.append("\"goalId\": ${jsonString(g.goalId)}, ")
            sb.append("\"title\": ${jsonString(g.title)}, ")
            sb.append("\"titleHindi\": ${jsonString(g.titleHindi)}, ")
            sb.append("\"category\": ${jsonString(g.category)}, ")
            sb.append("\"targetAmount\": ${g.targetAmount}, ")
            sb.append("\"currentAmount\": ${g.currentAmount}, ")
            sb.append("\"deadlineMillis\": ${g.deadlineMillis}")
            sb.append(if (i < payload.goals.lastIndex) "},\n" else "}\n")
        }
        sb.append("  ],\n")

        sb.append("  \"investments\": [\n")
        payload.investments.forEachIndexed { i, inv ->
            sb.append("    {")
            sb.append("\"investmentId\": ${jsonString(inv.investmentId)}, ")
            sb.append("\"name\": ${jsonString(inv.name)}, ")
            sb.append("\"category\": ${jsonString(inv.category)}, ")
            sb.append("\"investedAmount\": ${inv.investedAmount}, ")
            sb.append("\"currentValue\": ${inv.currentValue}, ")
            sb.append("\"interestRate\": ${inv.interestRate}, ")
            sb.append("\"updatedAt\": ${inv.updatedAt}")
            sb.append(if (i < payload.investments.lastIndex) "},\n" else "}\n")
        }
        sb.append("  ],\n")

        sb.append("  \"liabilities\": [\n")
        payload.liabilities.forEachIndexed { i, l ->
            sb.append("    {")
            sb.append("\"liabilityId\": ${jsonString(l.liabilityId)}, ")
            sb.append("\"name\": ${jsonString(l.name)}, ")
            sb.append("\"category\": ${jsonString(l.category)}, ")
            sb.append("\"totalLoanAmount\": ${l.totalLoanAmount}, ")
            sb.append("\"outstandingAmount\": ${l.outstandingAmount}, ")
            sb.append("\"monthlyEmi\": ${l.monthlyEmi}, ")
            sb.append("\"interestRate\": ${l.interestRate}, ")
            sb.append("\"updatedAt\": ${l.updatedAt}")
            sb.append(if (i < payload.liabilities.lastIndex) "},\n" else "}\n")
        }
        sb.append("  ],\n")

        sb.append("  \"transactions\": [\n")
        payload.transactions.forEachIndexed { i, t ->
            sb.append("    {")
            sb.append("\"transactionId\": ${jsonString(t.transactionId)}, ")
            sb.append("\"title\": ${jsonString(t.title)}, ")
            sb.append("\"type\": ${jsonString(t.type)}, ")
            sb.append("\"category\": ${jsonString(t.category)}, ")
            sb.append("\"amount\": ${t.amount}, ")
            sb.append("\"timestamp\": ${t.timestamp}, ")
            sb.append("\"linkedEntityId\": ${jsonString(t.linkedEntityId)}")
            sb.append(if (i < payload.transactions.lastIndex) "},\n" else "}\n")
        }
        sb.append("  ],\n")

        sb.append("  \"snapshots\": [\n")
        payload.snapshots.forEachIndexed { i, s ->
            sb.append("    {")
            sb.append("\"snapshotId\": ${jsonString(s.snapshotId)}, ")
            sb.append("\"totalAssets\": ${s.totalAssets}, ")
            sb.append("\"totalLiabilities\": ${s.totalLiabilities}, ")
            sb.append("\"netWorth\": ${s.netWorth}, ")
            sb.append("\"periodLabel\": ${jsonString(s.periodLabel)}, ")
            sb.append("\"recordedAtMillis\": ${s.recordedAtMillis}")
            sb.append(if (i < payload.snapshots.lastIndex) "},\n" else "}\n")
        }
        sb.append("  ]\n")
        sb.append("}")
        return sb.toString()
    }

    fun decode(rawJson: String): Result<WorkspaceBackupPayload> {
        return try {
            val cleaned = rawJson.removePrefix("﻿").trim()
            if (cleaned.isEmpty()) return Result.failure(IllegalArgumentException("Backup file is empty."))
            val root = MiniJsonParser(cleaned).parseObject()
            val version = root.int("schemaVersion")
            if (version != WorkspaceBackupPayload.CURRENT_SCHEMA_VERSION) {
                return Result.failure(IllegalArgumentException("Unsupported backup schemaVersion: $version"))
            }
            val appName = root.str("appName", "InvestMate")
            if (!appName.equals("InvestMate", ignoreCase = true)) {
                return Result.failure(IllegalArgumentException("File is not a valid InvestMate backup."))
            }

            val goals = root.objList("goals").map { g ->
                BackupGoalItem(
                    goalId = g.str("goalId"),
                    title = g.str("title"),
                    titleHindi = g.str("titleHindi"),
                    category = g.str("category", "WEALTH"),
                    targetAmount = g.dbl("targetAmount"),
                    currentAmount = g.dbl("currentAmount"),
                    deadlineMillis = g.lng("deadlineMillis")
                )
            }
            val investments = root.objList("investments").map { inv ->
                BackupInvestmentItem(
                    investmentId = inv.str("investmentId"),
                    name = inv.str("name"),
                    category = inv.str("category", "MUTUAL_FUND"),
                    investedAmount = inv.dbl("investedAmount"),
                    currentValue = inv.dbl("currentValue"),
                    interestRate = inv.dbl("interestRate"),
                    updatedAt = inv.lng("updatedAt")
                )
            }
            val liabilities = root.objList("liabilities").map { l ->
                BackupLiabilityItem(
                    liabilityId = l.str("liabilityId"),
                    name = l.str("name"),
                    category = l.str("category", "HOME_LOAN"),
                    totalLoanAmount = l.dbl("totalLoanAmount"),
                    outstandingAmount = l.dbl("outstandingAmount"),
                    monthlyEmi = l.dbl("monthlyEmi"),
                    interestRate = l.dbl("interestRate"),
                    updatedAt = l.lng("updatedAt")
                )
            }
            val transactions = root.objList("transactions").map { t ->
                BackupTransactionItem(
                    transactionId = t.str("transactionId"),
                    title = t.str("title"),
                    type = t.str("type", "EXPENSE"),
                    category = t.str("category", "GENERAL"),
                    amount = t.dbl("amount"),
                    timestamp = t.lng("timestamp"),
                    linkedEntityId = t.str("linkedEntityId")
                )
            }
            val snapshots = root.objList("snapshots").map { s ->
                BackupSnapshotItem(
                    snapshotId = s.str("snapshotId"),
                    totalAssets = s.dbl("totalAssets"),
                    totalLiabilities = s.dbl("totalLiabilities"),
                    netWorth = s.dbl("netWorth"),
                    periodLabel = s.str("periodLabel"),
                    recordedAtMillis = s.lng("recordedAtMillis")
                )
            }

            Result.success(
                WorkspaceBackupPayload(
                    schemaVersion = version,
                    appName = appName,
                    workspaceName = root.str("workspaceName", "Restored Workspace"),
                    exportedAtMillis = root.lng("exportedAtMillis"),
                    goals = goals,
                    investments = investments,
                    liabilities = liabilities,
                    transactions = transactions,
                    snapshots = snapshots
                )
            )
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("Invalid backup JSON: ${e.message}"))
        }
    }

    private fun jsonString(value: String): String {
        val sb = StringBuilder("\"")
        for (ch in value) {
            when (ch) {
                '\\' -> sb.append("\\\\")
                '"' -> sb.append("\\\"")
                '\b' -> sb.append("\\b")
                '' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> if (ch.code < 0x20) {
                    sb.append(String.format("\\u%04x", ch.code))
                } else {
                    sb.append(ch)
                }
            }
        }
        sb.append('"')
        return sb.toString()
    }

    private fun Map<String, Any?>.str(key: String, default: String = ""): String =
        (this[key] as? String) ?: default

    private fun Map<String, Any?>.dbl(key: String, default: Double = 0.0): Double =
        (this[key] as? Number)?.toDouble() ?: default

    private fun Map<String, Any?>.lng(key: String, default: Long = 0L): Long =
        (this[key] as? Number)?.toLong() ?: default

    private fun Map<String, Any?>.int(key: String, default: Int = 0): Int =
        (this[key] as? Number)?.toInt() ?: default

    @Suppress("UNCHECKED_CAST")
    private fun Map<String, Any?>.objList(key: String): List<Map<String, Any?>> =
        (this[key] as? List<*>)?.mapNotNull { it as? Map<String, Any?> } ?: emptyList()

    private class MiniJsonParser(private val input: String) {
        private var pos = 0

        fun parseObject(): Map<String, Any?> {
            skipWhitespace()
            expect('{')
            val map = LinkedHashMap<String, Any?>()
            skipWhitespace()
            if (peek() == '}') {
                pos++
                return map
            }
            while (true) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                expect(':')
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return map
                    }
                    else -> throw IllegalArgumentException("Expected ',' or '}' at index $pos")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            expect('[')
            val list = ArrayList<Any?>()
            skipWhitespace()
            if (peek() == ']') {
                pos++
                return list
            }
            while (true) {
                list.add(parseValue())
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return list
                    }
                    else -> throw IllegalArgumentException("Expected ',' or ']' at index $pos")
                }
            }
        }

        private fun parseValue(): Any? {
            skipWhitespace()
            return when (val c = peek()) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> { expectLiteral("true"); true }
                'f' -> { expectLiteral("false"); false }
                'n' -> { expectLiteral("null"); null }
                '-', in '0'..'9' -> parseNumber()
                else -> throw IllegalArgumentException("Unexpected char '$c' at index $pos")
            }
        }

        private fun parseString(): String {
            expect('"')
            val sb = StringBuilder()
            while (pos < input.length) {
                val c = input[pos++]
                when (c) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= input.length) throw IllegalArgumentException("Unterminated escape")
                        when (val esc = input[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                val hex = input.substring(pos, pos + 4)
                                sb.append(hex.toInt(16).toChar())
                                pos += 4
                            }
                            else -> sb.append(esc)
                        }
                    }
                    else -> sb.append(c)
                }
            }
            throw IllegalArgumentException("Unterminated string")
        }

        private fun parseNumber(): Number {
            val start = pos
            if (peek() == '-') pos++
            while (pos < input.length && input[pos] in '0'..'9') pos++
            var isFloat = false
            if (pos < input.length && input[pos] == '.') {
                isFloat = true
                pos++
                while (pos < input.length && input[pos] in '0'..'9') pos++
            }
            if (pos < input.length && (input[pos] == 'e' || input[pos] == 'E')) {
                isFloat = true
                pos++
                if (pos < input.length && (input[pos] == '+' || input[pos] == '-')) pos++
                while (pos < input.length && input[pos] in '0'..'9') pos++
            }
            val token = input.substring(start, pos)
            return if (isFloat) token.toDouble() else token.toLong()
        }

        private fun expect(expected: Char) {
            if (pos >= input.length || input[pos] != expected) {
                throw IllegalArgumentException("Expected '$expected' at index $pos")
            }
            pos++
        }

        private fun expectLiteral(lit: String) {
            if (!input.startsWith(lit, pos)) {
                throw IllegalArgumentException("Expected '$lit' at index $pos")
            }
            pos += lit.length
        }

        private fun skipWhitespace() {
            while (pos < input.length && input[pos] <= ' ') pos++
        }

        private fun peek(): Char = if (pos < input.length) input[pos] else ' '
    }
}