package com.investmate.app.domain.calculator

import kotlin.math.pow
import kotlin.math.roundToLong

data class CalculationResult(
    val investedAmount: Double,
    val estimatedReturns: Double,
    val totalValue: Double,
    val monthlyPaymentOrEmi: Double = 0.0,
    val schemeSourceNote: String = ""
)

object CalculatorEngine {

    /**
     * Monthly SIP Future Value:
     * FV = P * [((1 + i)^n - 1) / i] * (1 + i)
     */
    fun calculateSip(
        monthlyInvestment: Double,
        annualRatePercent: Double,
        years: Int
    ): CalculationResult {
        require(monthlyInvestment >= 0 && annualRatePercent >= 0 && years > 0)
        val months = years * 12
        val invested = monthlyInvestment * months
        if (annualRatePercent == 0.0) {
            return CalculationResult(invested, 0.0, invested)
        }
        val monthlyRate = (annualRatePercent / 12.0) / 100.0
        val fv = monthlyInvestment * (((1 + monthlyRate).pow(months) - 1) / monthlyRate) * (1 + monthlyRate)
        val roundedFv = fv.roundToLong().toDouble()
        return CalculationResult(
            investedAmount = invested,
            estimatedReturns = (roundedFv - invested).coerceAtLeast(0.0),
            totalValue = roundedFv
        )
    }

    /**
     * Lumpsum Compound Interest:
     * FV = P * (1 + r)^t
     */
    fun calculateLumpsum(
        principal: Double,
        annualRatePercent: Double,
        years: Int
    ): CalculationResult {
        require(principal >= 0 && annualRatePercent >= 0 && years > 0)
        val r = annualRatePercent / 100.0
        val fv = principal * (1 + r).pow(years)
        val roundedFv = fv.roundToLong().toDouble()
        return CalculationResult(
            investedAmount = principal,
            estimatedReturns = (roundedFv - principal).coerceAtLeast(0.0),
            totalValue = roundedFv
        )
    }

    /**
     * Loan EMI Formula:
     * EMI = [P * r * (1 + r)^n] / [(1 + r)^n - 1]
     */
    fun calculateEmi(
        loanPrincipal: Double,
        annualInterestPercent: Double,
        tenureYears: Int
    ): CalculationResult {
        require(loanPrincipal > 0 && annualInterestPercent >= 0 && tenureYears > 0)
        val months = tenureYears * 12
        if (annualInterestPercent == 0.0) {
            val emi = loanPrincipal / months
            return CalculationResult(loanPrincipal, 0.0, loanPrincipal, emi)
        }
        val r = (annualInterestPercent / 12.0) / 100.0
        val factor = (1 + r).pow(months)
        val emi = (loanPrincipal * r * factor) / (factor - 1)
        val totalPayable = (emi * months).roundToLong().toDouble()
        val totalInterest = (totalPayable - loanPrincipal).coerceAtLeast(0.0)
        return CalculationResult(
            investedAmount = loanPrincipal,
            estimatedReturns = totalInterest,
            totalValue = totalPayable,
            monthlyPaymentOrEmi = emi.roundToLong().toDouble()
        )
    }

    /**
     * Fixed Deposit (Quarterly Compounding - Standard Indian Bank FD convention):
     * A = P * (1 + r/4)^(4*t)
     */
    fun calculateFdQuarterly(
        principal: Double,
        annualRatePercent: Double,
        years: Int
    ): CalculationResult {
        require(principal >= 0 && annualRatePercent >= 0 && years > 0)
        val quarters = years * 4
        val quarterlyRate = (annualRatePercent / 100.0) / 4.0
        val maturity = principal * (1 + quarterlyRate).pow(quarters)
        val roundedMaturity = maturity.roundToLong().toDouble()
        return CalculationResult(
            investedAmount = principal,
            estimatedReturns = (roundedMaturity - principal).coerceAtLeast(0.0),
            totalValue = roundedMaturity,
            schemeSourceNote = "Quarterly compounding per standard Indian banking convention."
        )
    }

    /**
     * Public Provident Fund (PPF - Annual Compounding):
     * Default reference rate: 7.1% p.a. (Ministry of Finance, DEA Small Savings Notification).
     */
    fun calculatePpf(
        yearlyContribution: Double,
        annualRatePercent: Double = 7.1,
        years: Int = 15
    ): CalculationResult {
        require(yearlyContribution >= 0 && annualRatePercent >= 0 && years > 0)
        val r = annualRatePercent / 100.0
        var balance = 0.0
        for (year in 1..years) {
            balance = (balance + yearlyContribution) * (1 + r)
        }
        val invested = yearlyContribution * years
        val roundedMaturity = balance.roundToLong().toDouble()
        return CalculationResult(
            investedAmount = invested,
            estimatedReturns = (roundedMaturity - invested).coerceAtLeast(0.0),
            totalValue = roundedMaturity,
            schemeSourceNote = "Reference: Small Savings Scheme PPF rate (7.1% p.a., Ministry of Finance). Rates are subject to quarterly Govt revision."
        )
    }
}