package com.investmate.app.data.repository

import com.investmate.app.data.local.dao.CrudDao
import com.investmate.app.data.local.entity.GoalEntity
import com.investmate.app.data.local.entity.InvestmentEntity
import com.investmate.app.data.local.entity.LiabilityEntity
import com.investmate.app.data.local.entity.NetWorthSnapshotEntity
import com.investmate.app.data.local.entity.TransactionEntity
import com.investmate.app.data.local.entity.WorkspaceEntity
import com.investmate.app.domain.crud.CrudValidator
import com.investmate.app.domain.crud.EmiPaymentBreakdown
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID

data class EmiPaymentResult(
    val updatedLiability: LiabilityEntity,
    val breakdown: EmiPaymentBreakdown
)

class CrudRepository(
    private val crudDao: CrudDao
) {
    // Workspaces
    suspend fun updateWorkspace(workspace: WorkspaceEntity, newName: String, newType: String): WorkspaceEntity =
        withContext(Dispatchers.IO) {
            val updated = workspace.copy(name = newName.trim(), type = newType)
            crudDao.updateWorkspace(updated)
            updated
        }

    suspend fun deleteWorkspaceCascade(workspace: WorkspaceEntity) = withContext(Dispatchers.IO) {
        crudDao.deleteWorkspaceWithCascade(workspace)
    }

    // Goals
    suspend fun saveGoal(
        existing: GoalEntity?,
        workspaceId: String,
        title: String,
        titleHindi: String,
        category: String,
        targetAmount: Double,
        currentAmount: Double
    ): GoalEntity = withContext(Dispatchers.IO) {
        val entity = if (existing != null) {
            existing.copy(
                title = title.trim(),
                titleHindi = titleHindi.trim(),
                category = category,
                targetAmount = targetAmount,
                currentAmount = currentAmount
            )
        } else {
            val defaultDeadline = System.currentTimeMillis() + (365L * 3L * 86_400_000L)
            GoalEntity(
                "goal_${UUID.randomUUID().toString().take(8)}",
                workspaceId,
                title.trim(),
                titleHindi.trim(),
                category,
                targetAmount,
                currentAmount,
                defaultDeadline
            )
        }
        crudDao.upsertGoal(entity)
        entity
    }

    suspend fun addGoalContribution(goal: GoalEntity, contribution: Double): GoalEntity =
        withContext(Dispatchers.IO) {
            val updated = goal.copy(currentAmount = goal.currentAmount + contribution)
            crudDao.updateGoal(updated)
        if (contribution > 0.0) {
            crudDao.insertTransaction(
                TransactionEntity(
                    transactionId = "txn_goal_${UUID.randomUUID().toString().take(8)}",
                    workspaceId = goal.workspaceId,
                    title = "Goal Savings: ${goal.title}",
                    type = "GOAL_SAVINGS",
                    category = goal.category,
                    amount = contribution,
                    timestamp = System.currentTimeMillis(),
                    linkedEntityId = goal.goalId,
                    isSynced = false
                )
            )
        }
            updated
        }

    suspend fun deleteGoal(goal: GoalEntity) = withContext(Dispatchers.IO) {
        crudDao.deleteGoal(goal)
    }

    suspend fun restoreGoal(goal: GoalEntity) = withContext(Dispatchers.IO) {
        crudDao.upsertGoal(goal)
    }

    // Investments
    suspend fun saveInvestment(
        existing: InvestmentEntity?,
        workspaceId: String,
        name: String,
        category: String,
        investedAmount: Double,
        currentValue: Double,
        interestRate: Double,
        sipDueDay: Int = 0,
        monthlySipAmount: Double = 0.0,
        sipFrequency: String = "MONTHLY",
        sipStartMonth: Int = 1,
        amfiSchemeCode: String = ""
    ): InvestmentEntity = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val safeFreq = when (sipFrequency.uppercase()) {
            "QUARTERLY", "HALF_YEARLY", "ANNUALLY" -> sipFrequency.uppercase()
            else -> "MONTHLY"
        }
        val safeMonth = sipStartMonth.coerceIn(1, 12)
        val safeCode = amfiSchemeCode.trim()
        val entity = if (existing != null) {
            existing.copy(
                name = name.trim(),
                category = category,
                investedAmount = investedAmount,
                currentValue = currentValue,
                interestRate = interestRate,
                sipDueDay = sipDueDay.coerceIn(0, 28),
                monthlySipAmount = monthlySipAmount.coerceAtLeast(0.0),
                sipFrequency = safeFreq,
                sipStartMonth = safeMonth,
                amfiSchemeCode = if (safeCode.isNotEmpty()) safeCode else existing.amfiSchemeCode,
                isSynced = false,
                updatedAt = now
            )
        } else {
            InvestmentEntity(
                investmentId = "inv_${UUID.randomUUID().toString().take(8)}",
                workspaceId = workspaceId,
                name = name.trim(),
                category = category,
                investedAmount = investedAmount,
                currentValue = currentValue,
                interestRate = interestRate,
                isSynced = false,
                updatedAt = now,
                sipDueDay = sipDueDay.coerceIn(0, 28),
                monthlySipAmount = monthlySipAmount.coerceAtLeast(0.0),
                sipFrequency = safeFreq,
                sipStartMonth = safeMonth,
                amfiSchemeCode = safeCode
            )
        }
        crudDao.upsertInvestment(entity)
        val deltaInvested = if (existing == null) investedAmount else (investedAmount - existing.investedAmount)
        if (deltaInvested > 0.0) {
            val labelPrefix = if (existing == null) "Investment" else "SIP / Top-up"
            crudDao.insertTransaction(
                TransactionEntity(
                    transactionId = "txn_inv_${UUID.randomUUID().toString().take(8)}",
                    workspaceId = workspaceId,
                    title = "$labelPrefix: ${entity.name}",
                    type = "INVESTMENT",
                    category = entity.category,
                    amount = deltaInvested,
                    timestamp = now,
                    linkedEntityId = entity.investmentId,
                    isSynced = false
                )
            )
        }
        entity
    }

    suspend fun linkMutualFundScheme(
        investment: InvestmentEntity,
        schemeCode: String
    ): InvestmentEntity = withContext(Dispatchers.IO) {
        val updated = investment.copy(
            amfiSchemeCode = schemeCode.trim(),
            isSynced = false,
            updatedAt = System.currentTimeMillis()
        )
        crudDao.upsertInvestment(updated)
        updated
    }

    suspend fun deleteInvestment(investment: InvestmentEntity) = withContext(Dispatchers.IO) {
        crudDao.deleteInvestment(investment)
    }

    suspend fun restoreInvestment(investment: InvestmentEntity) = withContext(Dispatchers.IO) {
        crudDao.upsertInvestment(investment)
    }

    // Liabilities & Reducing-Balance EMI Payments
    suspend fun saveLiability(
        existing: LiabilityEntity?,
        workspaceId: String,
        name: String,
        category: String,
        totalLoanAmount: Double,
        outstandingAmount: Double,
        monthlyEmi: Double,
        interestRate: Double,
        emiDueDay: Int = 0
    ): LiabilityEntity = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val entity = if (existing != null) {
            existing.copy(
                name = name.trim(),
                category = category,
                totalLoanAmount = totalLoanAmount,
                outstandingAmount = outstandingAmount,
                monthlyEmi = monthlyEmi,
                interestRate = interestRate,
                emiDueDay = emiDueDay.coerceIn(0, 28),
                isSynced = false,
                updatedAt = now
            )
        } else {
            LiabilityEntity(
                liabilityId = "loan_${UUID.randomUUID().toString().take(8)}",
                workspaceId = workspaceId,
                name = name.trim(),
                category = category,
                totalLoanAmount = totalLoanAmount,
                outstandingAmount = outstandingAmount,
                monthlyEmi = monthlyEmi,
                interestRate = interestRate,
                isSynced = false,
                updatedAt = now,
                emiDueDay = emiDueDay.coerceIn(0, 28)
            )
        }
        crudDao.upsertLiability(entity)
        entity
    }

    suspend fun recordEmiPayment(
        liability: LiabilityEntity,
        paymentAmount: Double,
        isPrincipalPrepayment: Boolean = false
    ): EmiPaymentResult = withContext(Dispatchers.IO) {
        val breakdown = CrudValidator.calculateEmiSplit(
            currentOutstanding = liability.outstandingAmount,
            annualInterestRate = liability.interestRate,
            paymentAmount = paymentAmount,
            isPrincipalPrepayment = isPrincipalPrepayment
        )
        val updated = liability.copy(
            outstandingAmount = breakdown.newOutstanding,
            isSynced = false,
            updatedAt = System.currentTimeMillis()
        )
        val txnTitle = if (isPrincipalPrepayment) {
            "Loan Prepayment: ${liability.name} (Principal ₹${String.format(Locale.US, "%,.0f", breakdown.principalPaid)})"
        } else {
            "EMI: ${liability.name} (Principal ₹${String.format(Locale.US, "%,.0f", breakdown.principalPaid)}, Interest ₹${String.format(Locale.US, "%,.0f", breakdown.interestPaid)})"
        }
        val txn = TransactionEntity(
            transactionId = "emi_${UUID.randomUUID().toString().take(8)}",
            workspaceId = liability.workspaceId,
            title = txnTitle,
            type = "EMI_PAYMENT",
            category = liability.category,
            amount = paymentAmount,
            linkedEntityId = liability.liabilityId
        )
        crudDao.recordEmiPayment(updated, txn)
        EmiPaymentResult(updatedLiability = updated, breakdown = breakdown)
    }

    suspend fun deleteLiability(liability: LiabilityEntity) = withContext(Dispatchers.IO) {
        crudDao.deleteLiability(liability)
    }

    suspend fun restoreLiability(liability: LiabilityEntity) = withContext(Dispatchers.IO) {
        crudDao.upsertLiability(liability)
    }

    // Net Worth Snapshots
    suspend fun deleteSnapshot(snapshot: NetWorthSnapshotEntity) = withContext(Dispatchers.IO) {
        crudDao.deleteSnapshot(snapshot)
    }

    suspend fun restoreSnapshot(snapshot: NetWorthSnapshotEntity) = withContext(Dispatchers.IO) {
        crudDao.upsertSnapshot(snapshot)
    }

    suspend fun clearSeededSnapshots(workspaceId: String): Int = withContext(Dispatchers.IO) {
        crudDao.deleteSeededSnapshots(workspaceId)
    }
}