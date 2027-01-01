package com.investmate.app.domain.calculator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorEngineTest {

    @Test
    fun `SIP calculation returns accurate invested and maturity amount`() {
        // ₹10,000/month at 12% p.a. for 10 years -> Invested ₹12,00,000
        val result = CalculatorEngine.calculateSip(10000.0, 12.0, 10)
        assertEquals(1200000.0, result.investedAmount, 0.01)
        assertTrue(result.totalValue > 2300000.0 && result.totalValue < 2350000.0)
    }

    @Test
    fun `EMI calculation returns accurate monthly installment and total interest`() {
        // ₹10,00,000 loan at 9% p.a. for 10 years -> EMI approx ₹12,668
        val result = CalculatorEngine.calculateEmi(1000000.0, 9.0, 10)
        assertEquals(12668.0, result.monthlyPaymentOrEmi, 5.0)
        assertTrue(result.estimatedReturns > 519000.0)
    }

    @Test
    fun `PPF 15 year calculation matches annual compounding formula`() {
        // ₹1,50,000/year at 7.1% for 15 years -> Invested ₹22,50,000, Maturity ~ ₹40,68,209
        val result = CalculatorEngine.calculatePpf(150000.0, 7.1, 15)
        assertEquals(2250000.0, result.investedAmount, 0.01)
        assertEquals(4068209.0, result.totalValue, 50.0)
    }
}