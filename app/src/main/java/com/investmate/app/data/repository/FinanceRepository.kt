package com.investmate.app.data.repository
import android.content.SharedPreferences

import com.investmate.app.data.local.dao.FinanceDao
import com.investmate.app.data.local.dao.GoalDao
import com.investmate.app.data.local.dao.UserDao
import com.investmate.app.data.local.dao.WorkspaceDao
import com.investmate.app.data.local.entity.GoalEntity
import com.investmate.app.data.local.entity.InvestmentEntity
import com.investmate.app.data.local.entity.LiabilityEntity
import com.investmate.app.data.local.entity.TransactionEntity
import com.investmate.app.data.local.entity.WorkspaceEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.UUID

class FinanceRepository(
    private val userDao: UserDao,
    private val workspaceDao: WorkspaceDao,
    private val goalDao: GoalDao,
    private val financeDao: FinanceDao,
    private val prefs: SharedPreferences? = null
) {
    fun getWorkspaces(ownerId: String): Flow<List<WorkspaceEntity>> =
        workspaceDao.getWorkspacesByOwner(ownerId)

    fun getGoals(workspaceId: String): Flow<List<GoalEntity>> =
        goalDao.getGoalsByWorkspace(workspaceId)

    fun getInvestments(workspaceId: String): Flow<List<InvestmentEntity>> =
        financeDao.getInvestmentsByWorkspace(workspaceId)

    fun getLiabilities(workspaceId: String): Flow<List<LiabilityEntity>> =
        financeDao.getLiabilitiesByWorkspace(workspaceId)

    fun getTransactions(workspaceId: String): Flow<List<TransactionEntity>> =
        financeDao.getTransactionsByWorkspace(workspaceId)

    suspend fun switchWorkspace(userId: String, workspaceId: String) = withContext(Dispatchers.IO) {
        userDao.updateActiveWorkspace(userId, workspaceId)
        seedDefaultDataIfEmpty(workspaceId)
    }

    suspend fun createWorkspace(ownerId: String, name: String, type: String): WorkspaceEntity =
        withContext(Dispatchers.IO) {
            val ws = WorkspaceEntity(
                workspaceId = "ws_${UUID.randomUUID().toString().take(8)}",
                ownerId = ownerId,
                name = name,
                type = type
            )
            workspaceDao.insertWorkspace(ws)
            userDao.updateActiveWorkspace(ownerId, ws.workspaceId)
            ws
        }

    suspend fun addGoal(
        workspaceId: String,
        title: String,
        titleHindi: String,
        category: String,
        targetAmount: Double,
        currentAmount: Double,
        yearsToTarget: Int
    ) = withContext(Dispatchers.IO) {
        val deadline = System.currentTimeMillis() + (yearsToTarget.toLong() * 365L * 24L * 60L * 60L * 1000L)
        val goal = GoalEntity(
            goalId = "goal_${UUID.randomUUID().toString().take(8)}",
            workspaceId = workspaceId,
            title = title,
            titleHindi = titleHindi.ifBlank { title },
            category = category,
            targetAmount = targetAmount,
            currentAmount = currentAmount,
            deadlineTimestamp = deadline
        )
        goalDao.insertOrUpdateGoal(goal)
    }

    suspend fun contributeToGoal(workspaceId: String, goal: GoalEntity, amount: Double) =
        withContext(Dispatchers.IO) {
            goalDao.addGoalContribution(goal.goalId, amount)
            financeDao.insertTransaction(
                TransactionEntity(
                    transactionId = "txn_${UUID.randomUUID().toString().take(8)}",
                    workspaceId = workspaceId,
                    title = "Contribution: ${goal.title}",
                    type = "GOAL_CONTRIBUTION",
                    category = goal.category,
                    amount = amount,
                    linkedEntityId = goal.goalId
                )
            )
        }

    suspend fun deleteGoal(goal: GoalEntity) = withContext(Dispatchers.IO) {
        goalDao.deleteGoal(goal)
    }

    suspend fun addInvestment(
        workspaceId: String,
        name: String,
        category: String,
        investedAmount: Double,
        currentValue: Double,
        interestRate: Double
    ) = withContext(Dispatchers.IO) {
        val invId = "inv_${UUID.randomUUID().toString().take(8)}"
        financeDao.insertOrUpdateInvestment(
            InvestmentEntity(
                investmentId = invId,
                workspaceId = workspaceId,
                name = name,
                category = category,
                investedAmount = investedAmount,
                currentValue = currentValue,
                interestRate = interestRate
            )
        )
        financeDao.insertTransaction(
            TransactionEntity(
                transactionId = "txn_${UUID.randomUUID().toString().take(8)}",
                workspaceId = workspaceId,
                title = "Added Asset: $name",
                type = "INVESTMENT",
                category = category,
                amount = investedAmount,
                linkedEntityId = invId
            )
        )
    }

    suspend fun deleteInvestment(investment: InvestmentEntity) = withContext(Dispatchers.IO) {
        financeDao.deleteInvestment(investment)
    }

    suspend fun addLiability(
        workspaceId: String,
        name: String,
        category: String,
        totalLoanAmount: Double,
        outstandingAmount: Double,
        monthlyEmi: Double,
        interestRate: Double
    ) = withContext(Dispatchers.IO) {
        financeDao.insertOrUpdateLiability(
            LiabilityEntity(
                liabilityId = "liab_${UUID.randomUUID().toString().take(8)}",
                workspaceId = workspaceId,
                name = name,
                category = category,
                totalLoanAmount = totalLoanAmount,
                outstandingAmount = outstandingAmount,
                monthlyEmi = monthlyEmi,
                interestRate = interestRate
            )
        )
    }

    suspend fun deleteLiability(liability: LiabilityEntity) = withContext(Dispatchers.IO) {
        financeDao.deleteLiability(liability)
    }

    suspend fun addManualTransaction(
        workspaceId: String,
        title: String,
        type: String,
        category: String,
        amount: Double
    ) = withContext(Dispatchers.IO) {
        financeDao.insertTransaction(
            TransactionEntity(
                transactionId = "txn_${UUID.randomUUID().toString().take(8)}",
                workspaceId = workspaceId,
                title = title,
                type = type,
                category = category,
                amount = amount
            )
        )
    }

    suspend fun seedDefaultDataIfEmpty(workspaceId: String) = withContext(Dispatchers.IO) {
        if (prefs != null && !prefs.getBoolean(AuthRepository.KEY_ALLOW_SAMPLE_SEED, false)) {
            return@withContext
        }
        prefs?.edit()?.putBoolean(AuthRepository.KEY_ALLOW_SAMPLE_SEED, false)?.apply()
        if (goalDao.getGoalCountForWorkspace(workspaceId) == 0 && workspaceId.contains("personal")) {
            goalDao.insertOrUpdateGoal(
                GoalEntity(
                    goalId = "g_edu_1",
                    workspaceId = workspaceId,
                    title = "Children's Education",
                    titleHindi = "बच्चों की शिक्षा",
                    category = "EDUCATION",
                    targetAmount = 1500000.0,
                    currentAmount = 675000.0,
                    deadlineTimestamp = System.currentTimeMillis() + 315360000000L
                )
            )
            goalDao.insertOrUpdateGoal(
                GoalEntity(
                    goalId = "g_ret_1",
                    workspaceId = workspaceId,
                    title = "Retirement Corpus",
                    titleHindi = "सेवानिवृत्ति कोष",
                    category = "RETIREMENT",
                    targetAmount = 15000000.0,
                    currentAmount = 1500000.0,
                    deadlineTimestamp = System.currentTimeMillis() + 630720000000L
                )
            )
        }

        if (financeDao.getInvestmentCount(workspaceId) == 0 && workspaceId.contains("personal")) {
            financeDao.insertOrUpdateInvestment(
                InvestmentEntity(
                    investmentId = "inv_mf_1",
                    workspaceId = workspaceId,
                    name = "Nifty 50 Index Direct Growth",
                    category = "MUTUAL_FUND",
                    investedAmount = 480000.0,
                    currentValue = 625000.0,
                    interestRate = 13.5
                )
            )
            financeDao.insertOrUpdateInvestment(
                InvestmentEntity(
                    investmentId = "inv_ppf_1",
                    workspaceId = workspaceId,
                    name = "Public Provident Fund (PPF)",
                    category = "PPF_EPF",
                    investedAmount = 380000.0,
                    currentValue = 460000.0,
                    interestRate = 7.1
                )
            )
            financeDao.insertOrUpdateInvestment(
                InvestmentEntity(
                    investmentId = "inv_gold_1",
                    workspaceId = workspaceId,
                    name = "Sovereign Gold Bond / 24K Gold",
                    category = "GOLD_SILVER",
                    investedAmount = 120000.0,
                    currentValue = 160000.0,
                    interestRate = 11.0
                )
            )
        }
    }
}