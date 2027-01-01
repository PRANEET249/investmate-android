package com.investmate.app.domain.crud

import kotlin.math.round

data class EmiPaymentBreakdown(
    val paymentAmount: Double,
    val monthlyInterestDue: Double,
    val interestPaid: Double,
    val principalPaid: Double,
    val newOutstanding: Double,
    val isInterestShortfall: Boolean
)

object CrudValidator {

    private fun roundPaise(value: Double): Double = round(value * 100.0) / 100.0

    fun validateWorkspaceName(name: String): String? {
        val trimmed = name.trim()
        return when {
            trimmed.isEmpty() -> "Workspace name cannot be empty."
            trimmed.length < 2 -> "Workspace name must be at least 2 characters."
            trimmed.length > 40 -> "Workspace name cannot exceed 40 characters."
            else -> null
        }
    }

    fun canDeleteWorkspace(totalWorkspaceCount: Int): Boolean {
        return totalWorkspaceCount > 1
    }

    fun validateGoal(title: String, targetAmount: Double?, currentAmount: Double?): String? {
        return when {
            title.trim().isEmpty() -> "Goal title is required."
            targetAmount == null || targetAmount <= 0.0 -> "Target amount must be greater than 0."
            currentAmount == null || currentAmount < 0.0 -> "Saved amount cannot be negative."
            else -> null
        }
    }

    fun validateInvestment(
        name: String,
        investedAmount: Double?,
        currentValue: Double?,
        interestRate: Double?
    ): String? {
        return when {
            name.trim().isEmpty() -> "Investment name is required."
            investedAmount == null || investedAmount < 0.0 -> "Invested amount cannot be negative."
            currentValue == null || currentValue < 0.0 -> "Current value cannot be negative."
            interestRate == null || interestRate < 0.0 || interestRate > 100.0 -> "Expected return must be between 0% and 100%."
            else -> null
        }
    }

    fun validateLiability(
        name: String,
        totalLoanAmount: Double?,
        outstandingAmount: Double?,
        monthlyEmi: Double?,
        interestRate: Double?
    ): String? {
        return when {
            name.trim().isEmpty() -> "Loan name is required."
            totalLoanAmount == null || totalLoanAmount <= 0.0 -> "Total loan amount must be greater than 0."
            outstandingAmount == null || outstandingAmount < 0.0 -> "Outstanding balance cannot be negative."
            monthlyEmi == null || monthlyEmi < 0.0 -> "Monthly EMI cannot be negative."
            interestRate == null || interestRate < 0.0 || interestRate > 60.0 -> "Interest rate must be between 0% and 60%."
            else -> null
        }
    }

    fun calculateEmiSplit(
        currentOutstanding: Double,
        annualInterestRate: Double,
        paymentAmount: Double,
        isPrincipalPrepayment: Boolean = false
    ): EmiPaymentBreakdown {
        val safeOutstanding = currentOutstanding.coerceAtLeast(0.0)
        val monthlyInterestDue = if (isPrincipalPrepayment || annualInterestRate <= 0.0 || safeOutstanding <= 0.0) {
            0.0
        } else {
            roundPaise((safeOutstanding * annualInterestRate) / 1200.0)
        }

        if (paymentAmount <= 0.0) {
            return EmiPaymentBreakdown(
                paymentAmount = 0.0,
                monthlyInterestDue = monthlyInterestDue,
                interestPaid = 0.0,
                principalPaid = 0.0,
                newOutstanding = roundPaise(safeOutstanding),
                isInterestShortfall = !isPrincipalPrepayment && monthlyInterestDue > 0.0
            )
        }

        val interestPaid = roundPaise(minOf(paymentAmount, monthlyInterestDue))
        val remainingForPrincipal = roundPaise((paymentAmount - interestPaid).coerceAtLeast(0.0))
        val principalPaid = roundPaise(minOf(safeOutstanding, remainingForPrincipal))
        val newOutstanding = roundPaise((safeOutstanding - principalPaid).coerceAtLeast(0.0))
        val isShortfall = !isPrincipalPrepayment && paymentAmount < monthlyInterestDue

        return EmiPaymentBreakdown(
            paymentAmount = roundPaise(paymentAmount),
            monthlyInterestDue = monthlyInterestDue,
            interestPaid = interestPaid,
            principalPaid = principalPaid,
            newOutstanding = newOutstanding,
            isInterestShortfall = isShortfall
        )
    }

    fun calculatePostEmiOutstanding(
        currentOutstanding: Double,
        paymentAmount: Double,
        annualInterestRate: Double = 0.0
    ): Double {
        return calculateEmiSplit(
            currentOutstanding = currentOutstanding,
            annualInterestRate = annualInterestRate,
            paymentAmount = paymentAmount,
            isPrincipalPrepayment = false
        ).newOutstanding
    }
}