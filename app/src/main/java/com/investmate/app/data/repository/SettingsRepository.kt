package com.investmate.app.data.repository

import android.content.SharedPreferences
import com.investmate.app.data.local.dao.SettingsDao
import com.investmate.app.data.local.entity.GoalEntity
import com.investmate.app.data.local.entity.InvestmentEntity
import com.investmate.app.data.local.entity.LiabilityEntity
import com.investmate.app.data.local.entity.NetWorthSnapshotEntity
import com.investmate.app.data.local.entity.TransactionEntity
import com.investmate.app.data.local.entity.UserEntity
import com.investmate.app.domain.backup.BackupGoalItem
import com.investmate.app.domain.backup.BackupInvestmentItem
import com.investmate.app.domain.backup.BackupLiabilityItem
import com.investmate.app.domain.backup.BackupSnapshotItem
import com.investmate.app.domain.backup.BackupTransactionItem
import com.investmate.app.domain.backup.WorkspaceBackupCodec
import com.investmate.app.domain.backup.WorkspaceBackupPayload
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class SettingsRepository(
    private val settingsDao: SettingsDao,
    private val prefs: SharedPreferences
) {
    companion object {
        private const val KEY_ADMIN_UNLOCKED = "dev_admin_unlocked"
    }

    fun observeUser(userId: String): Flow<UserEntity?> = settingsDao.observeUser(userId)

    fun isDeveloperAdminUnlocked(): Boolean = prefs.getBoolean(KEY_ADMIN_UNLOCKED, false)

    fun setDeveloperAdminUnlocked(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ADMIN_UNLOCKED, enabled).apply()
    }

    suspend fun saveUserProfile(
        userId: String,
        displayName: String,
        email: String,
        activeWorkspaceId: String
    ) = withContext(Dispatchers.IO) {
        val existing = settingsDao.getUserOnce(userId)
        if (existing != null) {
            settingsDao.updateUserProfile(userId, displayName.trim(), email.trim())
        } else {
            settingsDao.upsertUser(
                UserEntity(
                    userId = userId,
                    email = email.trim(),
                    displayName = displayName.trim(),
                    activeWorkspaceId = activeWorkspaceId
                )
            )
        }
    }

    suspend fun buildWorkspaceBackupJson(workspaceId: String, workspaceName: String): Pair<String, Int> =
        withContext(Dispatchers.IO) {
            val goals = settingsDao.getGoalsOnce(workspaceId).map { g ->
                BackupGoalItem(
                    goalId = g.goalId,
                    title = g.title,
                    titleHindi = g.titleHindi,
                    category = g.category,
                    targetAmount = g.targetAmount,
                    currentAmount = g.currentAmount,
                    deadlineMillis = g.deadlineTimestamp
                )
            }
            val investments = settingsDao.getInvestmentsOnce(workspaceId).map { inv ->
                BackupInvestmentItem(
                    investmentId = inv.investmentId,
                    name = inv.name,
                    category = inv.category,
                    investedAmount = inv.investedAmount,
                    currentValue = inv.currentValue,
                    interestRate = inv.interestRate,
                    updatedAt = inv.updatedAt
                )
            }
            val liabilities = settingsDao.getLiabilitiesOnce(workspaceId).map { l ->
                BackupLiabilityItem(
                    liabilityId = l.liabilityId,
                    name = l.name,
                    category = l.category,
                    totalLoanAmount = l.totalLoanAmount,
                    outstandingAmount = l.outstandingAmount,
                    monthlyEmi = l.monthlyEmi,
                    interestRate = l.interestRate,
                    updatedAt = l.updatedAt
                )
            }
            val transactions = settingsDao.getTransactionsOnce(workspaceId).map { t ->
                BackupTransactionItem(
                    transactionId = t.transactionId,
                    title = t.title,
                    type = t.type,
                    category = t.category,
                    amount = t.amount,
                    timestamp = t.timestamp,
                    linkedEntityId = t.linkedEntityId
                )
            }
            val snapshots = settingsDao.getSnapshotsOnce(workspaceId).map { s ->
                BackupSnapshotItem(
                    snapshotId = s.snapshotId,
                    totalAssets = s.totalAssets,
                    totalLiabilities = s.totalLiabilities,
                    netWorth = s.netWorth,
                    periodLabel = s.periodLabel,
                    recordedAtMillis = s.recordedAtMillis
                )
            }

            val payload = WorkspaceBackupPayload(
                workspaceName = workspaceName,
                exportedAtMillis = System.currentTimeMillis(),
                goals = goals,
                investments = investments,
                liabilities = liabilities,
                transactions = transactions,
                snapshots = snapshots
            )
            Pair(WorkspaceBackupCodec.encode(payload), payload.totalRecords)
        }

    suspend fun restoreBackupIntoWorkspace(
        workspaceId: String,
        payload: WorkspaceBackupPayload,
        replaceExisting: Boolean
    ): Int = withContext(Dispatchers.IO) {
        val goals = payload.goals.map { g ->
            GoalEntity(
                g.goalId,
                workspaceId,
                g.title,
                g.titleHindi,
                g.category,
                g.targetAmount,
                g.currentAmount,
                g.deadlineMillis
            )
        }
        val investments = payload.investments.map { inv ->
            InvestmentEntity(
                investmentId = inv.investmentId,
                workspaceId = workspaceId,
                name = inv.name,
                category = inv.category,
                investedAmount = inv.investedAmount,
                currentValue = inv.currentValue,
                interestRate = inv.interestRate,
                isSynced = false,
                updatedAt = inv.updatedAt
            )
        }
        val liabilities = payload.liabilities.map { l ->
            LiabilityEntity(
                liabilityId = l.liabilityId,
                workspaceId = workspaceId,
                name = l.name,
                category = l.category,
                totalLoanAmount = l.totalLoanAmount,
                outstandingAmount = l.outstandingAmount,
                monthlyEmi = l.monthlyEmi,
                interestRate = l.interestRate,
                isSynced = false,
                updatedAt = l.updatedAt
            )
        }
        val transactions = payload.transactions.map { t ->
            TransactionEntity(
                transactionId = t.transactionId,
                workspaceId = workspaceId,
                title = t.title,
                type = t.type,
                category = t.category,
                amount = t.amount,
                timestamp = t.timestamp,
                linkedEntityId = t.linkedEntityId,
                isSynced = false
            )
        }
        val snapshots = payload.snapshots.map { s ->
            NetWorthSnapshotEntity(
                snapshotId = s.snapshotId,
                workspaceId = workspaceId,
                totalAssets = s.totalAssets,
                totalLiabilities = s.totalLiabilities,
                netWorth = s.netWorth,
                periodLabel = s.periodLabel,
                recordedAtMillis = s.recordedAtMillis,
                isSynced = false
            )
        }
        settingsDao.restoreWorkspaceBackup(
            workspaceId = workspaceId,
            replaceExisting = replaceExisting,
            goals = goals,
            investments = investments,
            liabilities = liabilities,
            transactions = transactions,
            snapshots = snapshots
        )
        payload.totalRecords
    }

    suspend fun clearWorkspaceDemoData(workspaceId: String) = withContext(Dispatchers.IO) {
        settingsDao.clearWorkspaceFinancialData(workspaceId)
    }

    suspend fun wipeAllLocalFinancialData() = withContext(Dispatchers.IO) {
        settingsDao.wipeAllFinancialData()
    }
}