package com.investmate.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.investmate.app.data.local.entity.GoalEntity
import com.investmate.app.data.local.entity.InvestmentEntity
import com.investmate.app.data.local.entity.LiabilityEntity
import com.investmate.app.data.local.entity.NetWorthSnapshotEntity
import com.investmate.app.data.local.entity.TransactionEntity
import com.investmate.app.data.local.entity.WorkspaceEntity

@Dao
interface CrudDao {
    // Workspaces
    @Update
    suspend fun updateWorkspace(workspace: WorkspaceEntity)

    @Delete
    suspend fun deleteWorkspace(workspace: WorkspaceEntity)

    @Query("DELETE FROM goals WHERE workspaceId = :workspaceId")
    suspend fun deleteGoalsByWorkspace(workspaceId: String)

    @Query("DELETE FROM investments WHERE workspaceId = :workspaceId")
    suspend fun deleteInvestmentsByWorkspace(workspaceId: String)

    @Query("DELETE FROM liabilities WHERE workspaceId = :workspaceId")
    suspend fun deleteLiabilitiesByWorkspace(workspaceId: String)

    @Query("DELETE FROM transactions WHERE workspaceId = :workspaceId")
    suspend fun deleteTransactionsByWorkspace(workspaceId: String)

    @Query("DELETE FROM net_worth_snapshots WHERE workspaceId = :workspaceId")
    suspend fun deleteSnapshotsByWorkspace(workspaceId: String)

    @Query("DELETE FROM import_jobs WHERE workspaceId = :workspaceId")
    suspend fun deleteImportJobsByWorkspace(workspaceId: String)

    @Query("DELETE FROM external_consents WHERE workspaceId = :workspaceId")
    suspend fun deleteConsentsByWorkspace(workspaceId: String)

    @Query("DELETE FROM sync_metadata WHERE workspaceId = :workspaceId")
    suspend fun deleteSyncMetadataByWorkspace(workspaceId: String)

    @Transaction
    suspend fun deleteWorkspaceWithCascade(workspace: WorkspaceEntity) {
        val wsId = workspace.workspaceId
        deleteGoalsByWorkspace(wsId)
        deleteInvestmentsByWorkspace(wsId)
        deleteLiabilitiesByWorkspace(wsId)
        deleteTransactionsByWorkspace(wsId)
        deleteSnapshotsByWorkspace(wsId)
        deleteImportJobsByWorkspace(wsId)
        deleteConsentsByWorkspace(wsId)
        deleteSyncMetadataByWorkspace(wsId)
        deleteWorkspace(workspace)
    }

    // Goals
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGoal(goal: GoalEntity)

    @Update
    suspend fun updateGoal(goal: GoalEntity)

    @Delete
    suspend fun deleteGoal(goal: GoalEntity)

    // Investments
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInvestment(investment: InvestmentEntity)

    @Update
    suspend fun updateInvestment(investment: InvestmentEntity)

    @Delete
    suspend fun deleteInvestment(investment: InvestmentEntity)

    // Liabilities & EMI Transactions
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLiability(liability: LiabilityEntity)

    @Update
    suspend fun updateLiability(liability: LiabilityEntity)

    @Delete
    suspend fun deleteLiability(liability: LiabilityEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity)

    @Transaction
    suspend fun recordEmiPayment(updatedLiability: LiabilityEntity, emiTransaction: TransactionEntity) {
        updateLiability(updatedLiability)
        insertTransaction(emiTransaction)
    }

    // Net Worth Snapshots
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSnapshot(snapshot: NetWorthSnapshotEntity)

    @Delete
    suspend fun deleteSnapshot(snapshot: NetWorthSnapshotEntity)

    @Query("DELETE FROM net_worth_snapshots WHERE workspaceId = :workspaceId AND snapshotId LIKE 'snap_seed_%'")
    suspend fun deleteSeededSnapshots(workspaceId: String): Int
}