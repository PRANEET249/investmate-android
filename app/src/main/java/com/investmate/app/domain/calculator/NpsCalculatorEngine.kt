package com.investmate.app.domain.calculator

import kotlin.math.pow

data class NpsCalculationResult(
    val yearsToRetirement: Int,
    val totalInvested: Double,
    val estimatedReturns: Double,
    val totalCorpus: Double,
    val taxFreeLumpSum: Double,
    val annuityCorpus: Double,
    val estimatedMonthlyPension: Double,
    val lumpSumPercent: Int,
    val annuityPercent: Int
)

object NpsCalculatorEngine {

    /**
     * Standard Indian NPS (National Pension System) calculator:
     * - Monthly compounding until retirement age (default 60)
     * - Minimum 40% annuity reinvestment (up to 60% tax-free lump sum withdrawal)
     */
    fun calculate(
        monthlyContribution: Double,
        currentAge: Int,
        retirementAge: Int = 60,
        expectedReturnPercent: Double = 10.0,
        annuityPercent: Int = 40,
        annuityRatePercent: Double = 6.0
    ): NpsCalculationResult {
        val safeMonthly = monthlyContribution.coerceAtLeast(0.0)
        val safeCurrentAge = currentAge.coerceIn(18, 65)
        val safeRetireAge = retirementAge.coerceIn(safeCurrentAge + 1, 75)
        val years = safeRetireAge - safeCurrentAge
        val months = years * 12

        val safeReturn = expectedReturnPercent.coerceIn(0.0, 25.0)
        val safeAnnuityPct = annuityPercent.coerceIn(40, 100)
        val safeLumpSumPct = 100 - safeAnnuityPct
        val safeAnnuityRate = annuityRatePercent.coerceIn(1.0, 15.0)

        val totalInvested = safeMonthly * months
        val monthlyRate = safeReturn / 12.0 / 100.0
        val totalCorpus = if (monthlyRate == 0.0) {
            totalInvested
        } else {
            safeMonthly * (((1.0 + monthlyRate).pow(months) - 1.0) / monthlyRate) * (1.0 + monthlyRate)
        }

        val estimatedReturns = (totalCorpus - totalInvested).coerceAtLeast(0.0)
        val annuityCorpus = totalCorpus * (safeAnnuityPct / 100.0)
        val lumpSum = totalCorpus - annuityCorpus
        val monthlyPension = (annuityCorpus * (safeAnnuityRate / 100.0)) / 12.0

        return NpsCalculationResult(
            yearsToRetirement = years,
            totalInvested = totalInvested,
            estimatedReturns = estimatedReturns,
            totalCorpus = totalCorpus,
            taxFreeLumpSum = lumpSum,
            annuityCorpus = annuityCorpus,
            estimatedMonthlyPension = monthlyPension,
            lumpSumPercent = safeLumpSumPct,
            annuityPercent = safeAnnuityPct
        )
    }
}