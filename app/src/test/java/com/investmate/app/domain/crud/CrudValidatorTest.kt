package com.investmate.app.domain.crud

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CrudValidatorTest {

    @Test
    fun `canDeleteWorkspace prevents removing the last workspace`() {
        assertFalse(CrudValidator.canDeleteWorkspace(1))
        assertTrue(CrudValidator.canDeleteWorkspace(2))
    }

    @Test
    fun `validateGoal rejects empty title and non-positive target`() {
        assertNotNull(CrudValidator.validateGoal("", 100000.0, 0.0))
        assertNotNull(CrudValidator.validateGoal("Retirement", 0.0, 0.0))
        assertNotNull(CrudValidator.validateGoal("Retirement", 100000.0, -500.0))
        assertNull(CrudValidator.validateGoal("Retirement", 5000000.0, 250000.0))
    }

    @Test
    fun `validateInvestment rejects negative values and out-of-range rates`() {
        assertNotNull(CrudValidator.validateInvestment("", 10000.0, 12000.0, 12.0))
        assertNotNull(CrudValidator.validateInvestment("Nifty 50", -100.0, 12000.0, 12.0))
        assertNotNull(CrudValidator.validateInvestment("Nifty 50", 10000.0, 12000.0, 150.0))
        assertNull(CrudValidator.validateInvestment("Nifty 50", 10000.0, 12500.0, 12.5))
    }

    @Test
    fun `calculatePostEmiOutstanding floors balance at zero`() {
        assertEquals(90000.0, CrudValidator.calculatePostEmiOutstanding(100000.0, 10000.0), 0.01)
        assertEquals(0.0, CrudValidator.calculatePostEmiOutstanding(5000.0, 12000.0), 0.01)
    }

    @Test
    fun `calculateEmiSplit deducts only principal portion and leaves interest out of balance`() {
        val split = CrudValidator.calculateEmiSplit(
            currentOutstanding = 1000000.0,
            annualInterestRate = 8.5,
            paymentAmount = 10000.0
        )
        assertEquals(7083.33, split.interestPaid, 0.01)
        assertEquals(2916.67, split.principalPaid, 0.01)
        assertEquals(997083.33, split.newOutstanding, 0.01)
        assertFalse(split.isInterestShortfall)
    }

    @Test
    fun `calculateEmiSplit deducts zero principal when payment is below monthly interest`() {
        val split = CrudValidator.calculateEmiSplit(
            currentOutstanding = 100000.0,
            annualInterestRate = 12.0,
            paymentAmount = 800.0
        )
        assertEquals(1000.0, split.monthlyInterestDue, 0.01)
        assertEquals(800.0, split.interestPaid, 0.01)
        assertEquals(0.0, split.principalPaid, 0.01)
        assertEquals(100000.0, split.newOutstanding, 0.01)
        assertTrue(split.isInterestShortfall)
    }

    @Test
    fun `calculateEmiSplit supports final closure and principal-only prepayment`() {
        val finalPayoff = CrudValidator.calculateEmiSplit(
            currentOutstanding = 5000.0,
            annualInterestRate = 12.0,
            paymentAmount = 5050.0
        )
        assertEquals(50.0, finalPayoff.interestPaid, 0.01)
        assertEquals(5000.0, finalPayoff.principalPaid, 0.01)
        assertEquals(0.0, finalPayoff.newOutstanding, 0.01)

        val prepayment = CrudValidator.calculateEmiSplit(
            currentOutstanding = 100000.0,
            annualInterestRate = 12.0,
            paymentAmount = 20000.0,
            isPrincipalPrepayment = true
        )
        assertEquals(0.0, prepayment.interestPaid, 0.01)
        assertEquals(20000.0, prepayment.principalPaid, 0.01)
        assertEquals(80000.0, prepayment.newOutstanding, 0.01)
    }
}