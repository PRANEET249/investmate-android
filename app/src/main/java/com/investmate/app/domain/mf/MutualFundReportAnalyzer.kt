package com.investmate.app.domain.mf

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.pow

data class MfSchemeSearchItem(
    val schemeCode: String,
    val schemeName: String
)

data class MfNavPoint(
    val dateLabel: String,
    val timestampMillis: Long,
    val nav: Double
)

data class MfTrailingReturns(
    val oneMonthPct: Double?,
    val threeMonthPct: Double?,
    val sixMonthPct: Double?,
    val oneYearPct: Double?,
    val threeYearCagr: Double?,
    val fiveYearCagr: Double?
)

data class MfProgressiveReport(
    val schemeCode: String,
    val schemeName: String,
    val fundHouse: String,
    val schemeCategory: String,
    val latestNav: Double,
    val latestDateLabel: String,
    val dayChangePct: Double?,
    val high52Week: Double,
    val low52Week: Double,
    val returns: MfTrailingReturns,
    val chronologicalHistory: List<MfNavPoint>,
    val fromOfflineCache: Boolean = false
)

object MutualFundReportAnalyzer {

    private val searchObjRegex = Regex(
        """\{\s*"schemeCode"\s*:\s*(\d+)\s*,\s*"schemeName"\s*:\s*"((?:\\.|[^"\\])*)"\s*\}"""
    )
    private val navEntryRegex = Regex(
        """"date"\s*:\s*"(\d{2}-\d{2}-\d{4})"\s*,\s*"nav"\s*:\s*"([0-9]+(?:\.[0-9]+)?)""""
    )

    fun parseSearchResults(rawJson: String, limit: Int = 15): List<MfSchemeSearchItem> {
        if (rawJson.isBlank()) return emptyList()
        return searchObjRegex.findAll(rawJson)
            .take(limit)
            .map { m ->
                MfSchemeSearchItem(
                    schemeCode = m.groupValues[1],
                    schemeName = m.groupValues[2].replace("\\\"", "\"").replace("\\/", "/")
                )
            }
            .toList()
    }

    fun parseSchemeDetailJson(rawJson: String, fromOfflineCache: Boolean = false): Result<MfProgressiveReport> {
        return try {
            if (rawJson.isBlank()) return Result.failure(IllegalArgumentException("Empty MF response."))

            val schemeCode = extractJsonField(rawJson, "scheme_code")
            val schemeName = extractJsonField(rawJson, "scheme_name")
            val fundHouse = extractJsonField(rawJson, "fund_house").ifBlank { "AMFI Registered Fund" }
            val schemeCategory = extractJsonField(rawJson, "scheme_category").ifBlank { "Mutual Fund" }

            val dateFmt = SimpleDateFormat("dd-MM-yyyy", Locale.US).apply { isLenient = false }
            val parsedDesc = ArrayList<MfNavPoint>()

            for (m in navEntryRegex.findAll(rawJson)) {
                val dateStr = m.groupValues[1]
                val nav = m.groupValues[2].toDoubleOrNull() ?: continue
                if (nav <= 0.0) continue
                val ts = try { dateFmt.parse(dateStr)?.time } catch (_: Exception) { null } ?: continue
                parsedDesc.add(MfNavPoint(dateLabel = dateStr, timestampMillis = ts, nav = nav))
            }

            if (parsedDesc.isEmpty()) {
                return Result.failure(IllegalArgumentException("No NAV history available for this scheme."))
            }

            val chrono = parsedDesc.sortedBy { it.timestampMillis }
            val latest = chrono.last()
            val prev = if (chrono.size >= 2) chrono[chrono.size - 2] else null
            val dayChangePct = if (prev != null && prev.nav > 0.0) {
                ((latest.nav - prev.nav) / prev.nav) * 100.0
            } else null

            val oneYearCutoff = subtractDays(latest.timestampMillis, 365)
            val last52w = chrono.filter { it.timestampMillis >= oneYearCutoff }.ifEmpty { listOf(latest) }
            val high52 = last52w.maxOf { it.nav }
            val low52 = last52w.minOf { it.nav }

            val returns = MfTrailingReturns(
                oneMonthPct = computeAbsoluteReturn(chrono, latest, 30),
                threeMonthPct = computeAbsoluteReturn(chrono, latest, 90),
                sixMonthPct = computeAbsoluteReturn(chrono, latest, 182),
                oneYearPct = computeAbsoluteReturn(chrono, latest, 365),
                threeYearCagr = computeCagr(chrono, latest, 3),
                fiveYearCagr = computeCagr(chrono, latest, 5)
            )

            Result.success(
                MfProgressiveReport(
                    schemeCode = schemeCode.ifBlank { "UNKNOWN" },
                    schemeName = schemeName.ifBlank { "Mutual Fund Scheme" },
                    fundHouse = fundHouse,
                    schemeCategory = schemeCategory,
                    latestNav = latest.nav,
                    latestDateLabel = latest.dateLabel,
                    dayChangePct = dayChangePct,
                    high52Week = high52,
                    low52Week = low52,
                    returns = returns,
                    chronologicalHistory = chrono,
                    fromOfflineCache = fromOfflineCache
                )
            )
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("Failed to parse MF NAV report: ${e.message}"))
        }
    }

    fun sliceChartPoints(history: List<MfNavPoint>, months: Int, maxPoints: Int = 60): List<MfNavPoint> {
        if (history.isEmpty()) return emptyList()
        val latestTs = history.last().timestampMillis
        val cutoff = subtractDays(latestTs, months * 30)
        val window = history.filter { it.timestampMillis >= cutoff }.ifEmpty { history }
        if (window.size <= maxPoints) return window

        val sampled = ArrayList<MfNavPoint>(maxPoints)
        val step = (window.size - 1).toDouble() / (maxPoints - 1).toDouble()
        for (i in 0 until maxPoints) {
            val idx = (i * step).toInt().coerceIn(0, window.lastIndex)
            sampled.add(window[idx])
        }
        return sampled
    }

    fun projectHoldingValue(
        currentValue: Double,
        periodicSipAmount: Double,
        sipFrequency: String,
        annualReturnPct: Double,
        years: Int
    ): Double {
        val safeRate = annualReturnPct.coerceIn(0.0, 35.0) / 100.0
        val lumpGrowth = currentValue.coerceAtLeast(0.0) * (1.0 + safeRate).pow(years)
        if (periodicSipAmount <= 0.0) return lumpGrowth

        val periodsPerYear = when (sipFrequency.uppercase(Locale.US)) {
            "QUARTERLY" -> 4
            "HALF_YEARLY" -> 2
            "ANNUALLY" -> 1
            else -> 12
        }
        val totalPeriods = years * periodsPerYear
        val periodRate = safeRate / periodsPerYear
        val sipGrowth = if (periodRate == 0.0) {
            periodicSipAmount * totalPeriods
        } else {
            periodicSipAmount * (((1.0 + periodRate).pow(totalPeriods) - 1.0) / periodRate) * (1.0 + periodRate)
        }
        return lumpGrowth + sipGrowth
    }

    private fun extractJsonField(json: String, field: String): String {
        val strMatch = Regex(""""$field"\s*:\s*"((?:\\.|[^"\\])*)"""").find(json)
        if (strMatch != null) return strMatch.groupValues[1].replace("\\\"", "\"").replace("\\/", "/")
        val numMatch = Regex(""""$field"\s*:\s*(\d+)""").find(json)
        return numMatch?.groupValues?.getOrNull(1).orEmpty()
    }

    private fun subtractDays(tsMillis: Long, days: Int): Long {
        return Calendar.getInstance().apply {
            timeInMillis = tsMillis
            add(Calendar.DAY_OF_YEAR, -days)
        }.timeInMillis
    }

    private fun findNearestPointOnOrBefore(chrono: List<MfNavPoint>, targetTs: Long, toleranceDays: Int = 20): MfNavPoint? {
        val earliestTs = chrono.first().timestampMillis
        if (earliestTs > targetTs + toleranceDays * 86_400_000L) return null
        var best: MfNavPoint? = null
        for (p in chrono) {
            if (p.timestampMillis <= targetTs) best = p else break
        }
        return best ?: chrono.firstOrNull { it.timestampMillis <= targetTs + toleranceDays * 86_400_000L }
    }

    private fun computeAbsoluteReturn(chrono: List<MfNavPoint>, latest: MfNavPoint, daysAgo: Int): Double? {
        val target = subtractDays(latest.timestampMillis, daysAgo)
        val past = findNearestPointOnOrBefore(chrono, target) ?: return null
        if (past.nav <= 0.0) return null
        return ((latest.nav - past.nav) / past.nav) * 100.0
    }

    private fun computeCagr(chrono: List<MfNavPoint>, latest: MfNavPoint, years: Int): Double? {
        val target = subtractDays(latest.timestampMillis, years * 365)
        val past = findNearestPointOnOrBefore(chrono, target) ?: return null
        if (past.nav <= 0.0) return null
        return ((latest.nav / past.nav).pow(1.0 / years.toDouble()) - 1.0) * 100.0
    }
}