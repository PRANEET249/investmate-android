package com.investmate.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.investmate.app.data.local.entity.GoalEntity
import com.investmate.app.data.local.entity.InvestmentEntity
import com.investmate.app.data.local.entity.LiabilityEntity
import com.investmate.app.data.local.entity.NetWorthSnapshotEntity
import com.investmate.app.data.local.entity.TransactionEntity
import com.investmate.app.data.local.entity.UserEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SettingsDao {
    // User Profile
    @Query("SELECT * FROM users WHERE userId = :userId LIMIT 1")
    fun observeUser(userId: String): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE userId = :userId LIMIT 1")
    suspend fun getUserOnce(userId: String): UserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUser(user: UserEntity)

    @Query("UPDATE users SET displayName = :displayName, email = :email WHERE userId = :userId")
    suspend fun updateUserProfile(userId: String, displayName: String, email: String)

    // Snapshot Reads for JSON Export
    @Query("SELECT * FROM goals WHERE workspaceId = :workspaceId")
    suspend fun getGoalsOnce(workspaceId: String): List<GoalEntity>

    @Query("SELECT * FROM investments WHERE workspaceId = :workspaceId")
    suspend fun getInvestmentsOnce(workspaceId: String): List<InvestmentEntity>

    @Query("SELECT * FROM liabilities WHERE workspaceId = :workspaceId")
    suspend fun getLiabilitiesOnce(workspaceId: String): List<LiabilityEntity>

    @Query("SELECT * FROM transactions WHERE workspaceId = :workspaceId")
    suspend fun getTransactionsOnce(workspaceId: String): List<TransactionEntity>

    @Query("SELECT * FROM net_worth_snapshots WHERE workspaceId = :workspaceId ORDER BY recordedAtMillis ASC")
    suspend fun getSnapshotsOnce(workspaceId: String): List<NetWorthSnapshotEntity>

    // Batch Upserts for JSON Restore
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGoals(items: List<GoalEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInvestments(items: List<InvestmentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLiabilities(items: List<LiabilityEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransactions(items: List<TransactionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSnapshots(items: List<NetWorthSnapshotEntity>)

    // Clear Single Workspace (Clear Demo / Start Fresh)
    @Query("DELETE FROM goals WHERE workspaceId = :workspaceId")
    suspend fun clearWorkspaceGoals(workspaceId: String)

    @Query("DELETE FROM investments WHERE workspaceId = :workspaceId")
    suspend fun clearWorkspaceInvestments(workspaceId: String)

    @Query("DELETE FROM liabilities WHERE workspaceId = :workspaceId")
    suspend fun clearWorkspaceLiabilities(workspaceId: String)

    @Query("DELETE FROM transactions WHERE workspaceId = :workspaceId")
    suspend fun clearWorkspaceTransactions(workspaceId: String)

    @Query("DELETE FROM net_worth_snapshots WHERE workspaceId = :workspaceId")
    suspend fun clearWorkspaceSnapshots(workspaceId: String)

    @Query("DELETE FROM import_jobs WHERE workspaceId = :workspaceId")
    suspend fun clearWorkspaceImportJobs(workspaceId: String)

    @Query("DELETE FROM external_consents WHERE workspaceId = :workspaceId")
    suspend fun clearWorkspaceConsents(workspaceId: String)

    @Transaction
    suspend fun clearWorkspaceFinancialData(workspaceId: String) {
        clearWorkspaceGoals(workspaceId)
        clearWorkspaceInvestments(workspaceId)
        clearWorkspaceLiabilities(workspaceId)
        clearWorkspaceTransactions(workspaceId)
        clearWorkspaceSnapshots(workspaceId)
        clearWorkspaceImportJobs(workspaceId)
        clearWorkspaceConsents(workspaceId)
    }

    @Transaction
    suspend fun restoreWorkspaceBackup(
        workspaceId: String,
        replaceExisting: Boolean,
        goals: List<GoalEntity>,
        investments: List<InvestmentEntity>,
        liabilities: List<LiabilityEntity>,
        transactions: List<TransactionEntity>,
        snapshots: List<NetWorthSnapshotEntity>
    ) {
        if (replaceExisting) {
            clearWorkspaceFinancialData(workspaceId)
        }
        if (goals.isNotEmpty()) upsertGoals(goals)
        if (investments.isNotEmpty()) upsertInvestments(investments)
        if (liabilities.isNotEmpty()) upsertLiabilities(liabilities)
        if (transactions.isNotEmpty()) upsertTransactions(transactions)
        if (snapshots.isNotEmpty()) upsertSnapshots(snapshots)
    }

    // Wipe All Local Financial Data Across All Workspaces (Play Store Data Safety)
    @Query("DELETE FROM goals")
    suspend fun deleteAllGoals()

    @Query("DELETE FROM investments")
    suspend fun deleteAllInvestments()

    @Query("DELETE FROM liabilities")
    suspend fun deleteAllLiabilities()

    @Query("DELETE FROM transactions")
    suspend fun deleteAllTransactions()

    @Query("DELETE FROM net_worth_snapshots")
    suspend fun deleteAllSnapshots()

    @Query("DELETE FROM import_jobs")
    suspend fun deleteAllImportJobs()

    @Query("DELETE FROM external_consents")
    suspend fun deleteAllConsents()

    @Query("DELETE FROM sync_metadata")
    suspend fun deleteAllSyncMetadata()

    @Transaction
    suspend fun wipeAllFinancialData() {
        deleteAllGoals()
        deleteAllInvestments()
        deleteAllLiabilities()
        deleteAllTransactions()
        deleteAllSnapshots()
        deleteAllImportJobs()
        deleteAllConsents()
        deleteAllSyncMetadata()
    }
}