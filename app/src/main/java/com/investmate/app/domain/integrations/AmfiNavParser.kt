package com.investmate.app.domain.integrations

data class AmfiNavRecord(
    val schemeCode: String,
    val isinGrowth: String,
    val schemeName: String,
    val plan: String,
    val option: String,
    val nav: Double,
    val navDate: String
)

object AmfiNavParser {

    /**
     * Parses semicolon-separated lines from AMFI India's official NAVAll.txt feed.
     * Supports BOTH:
     * - Current (post-Aug 2026) 8-column format:
     *   Scheme Code;ISIN Div Payout/ISIN Growth;ISIN Div Reinvestment;Scheme Name;Plan;Option;Net Asset Value;Date
     * - Legacy 6-column format:
     *   Scheme Code;ISIN Div Payout/ISIN Growth;ISIN Div Reinvestment;Scheme Name;Net Asset Value;Date
     */
    fun parseLine(line: String): AmfiNavRecord? {
        val trimmed = line.trim()
        if (trimmed.isEmpty() || !trimmed.contains(";")) return null
        val parts = trimmed.split(";")
        if (parts.size < 6) return null

        val schemeCode = parts[0].trim()
        if (schemeCode.isEmpty() || !schemeCode.all { it.isDigit() }) return null

        return if (parts.size >= 8) {
            val navVal = parts[6].trim().toDoubleOrNull() ?: return null
            AmfiNavRecord(
                schemeCode = schemeCode,
                isinGrowth = parts[1].trim(),
                schemeName = parts[3].trim(),
                plan = parts[4].trim(),
                option = parts[5].trim(),
                nav = navVal,
                navDate = parts[7].trim()
            )
        } else {
            val navVal = parts[4].trim().toDoubleOrNull() ?: return null
            AmfiNavRecord(
                schemeCode = schemeCode,
                isinGrowth = parts[1].trim(),
                schemeName = parts[3].trim(),
                plan = "",
                option = "",
                nav = navVal,
                navDate = parts[5].trim()
            )
        }
    }

    fun searchInFeed(rawFeed: String, query: String, limit: Int = 25): List<AmfiNavRecord> {
        val needle = query.trim().lowercase()
        val results = mutableListOf<AmfiNavRecord>()
        rawFeed.lineSequence().forEach { line ->
            val rec = parseLine(line) ?: return@forEach
            val matches = needle.isEmpty() ||
                rec.schemeName.lowercase().contains(needle) ||
                rec.schemeCode == needle ||
                rec.isinGrowth.lowercase().contains(needle)
            if (matches) {
                results.add(rec)
                if (results.size >= limit) return results
            }
        }
        return results
    }
}