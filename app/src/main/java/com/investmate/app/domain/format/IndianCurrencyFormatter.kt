package com.investmate.app.domain.format

import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object IndianCurrencyFormatter {

    fun format(amount: Double, decimals: Int = 0): String {
        val negative = amount < -0.0001
        val formattedAbs = formatUnsigned(abs(amount), decimals)
        return if (negative) "-₹$formattedAbs" else "₹$formattedAbs"
    }

    fun formatSigned(amount: Double, decimals: Int = 0): String {
        val formattedAbs = formatUnsigned(abs(amount), decimals)
        return when {
            amount < -0.0001 -> "-₹$formattedAbs"
            amount > 0.0001 -> "+₹$formattedAbs"
            else -> "₹$formattedAbs"
        }
    }

    private fun formatUnsigned(absAmount: Double, decimals: Int): String {
        val safeDecimals = decimals.coerceIn(0, 2)
        if (safeDecimals == 0) {
            return groupIndianInteger(absAmount.roundToLong())
        }
        val raw = String.format(Locale.US, "%.${safeDecimals}f", absAmount)
        val dotIdx = raw.indexOf('.')
        val intPart = raw.substring(0, dotIdx).toLongOrNull() ?: 0L
        val decPart = raw.substring(dotIdx)
        return groupIndianInteger(intPart) + decPart
    }

    private fun groupIndianInteger(value: Long): String {
        val digits = value.toString()
        if (digits.length <= 3) return digits
        val lastThree = digits.takeLast(3)
        val remaining = digits.dropLast(3)
        val groupedRemaining = remaining.reversed().chunked(2).joinToString(",").reversed()
        return "$groupedRemaining,$lastThree"
    }
}