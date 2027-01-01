package com.investmate.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.investmate.app.data.local.entity.GoalEntity
import com.investmate.app.data.local.entity.InvestmentEntity
import com.investmate.app.data.local.entity.LiabilityEntity
import com.investmate.app.data.local.entity.SyncMetadataEntity
import com.investmate.app.data.local.entity.TransactionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SyncDao {

    @Query("SELECT * FROM sync_metadata WHERE workspaceId = :workspaceId LIMIT 1")
    fun observeSyncMetadata(workspaceId: String): Flow<SyncMetadataEntity?>

    @Query("SELECT * FROM sync_metadata WHERE workspaceId = :workspaceId LIMIT 1")
    suspend fun getSyncMetadata(workspaceId: String): SyncMetadataEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSyncMetadata(metadata: SyncMetadataEntity)

    @Query(
        """
        SELECT 
            (SELECT COUNT(*) FROM goals WHERE workspaceId = :workspaceId AND isSynced = 0) +
            (SELECT COUNT(*) FROM investments WHERE workspaceId = :workspaceId AND isSynced = 0) +
            (SELECT COUNT(*) FROM liabilities WHERE workspaceId = :workspaceId AND isSynced = 0) +
            (SELECT COUNT(*) FROM transactions WHERE workspaceId = :workspaceId AND isSynced = 0)
        """
    )
    fun observePendingChangeCount(workspaceId: String): Flow<Int>

    @Query("SELECT * FROM goals WHERE workspaceId = :workspaceId AND isSynced = 0")
    suspend fun getUnsyncedGoals(workspaceId: String): List<GoalEntity>

    @Query("SELECT * FROM investments WHERE workspaceId = :workspaceId AND isSynced = 0")
    suspend fun getUnsyncedInvestments(workspaceId: String): List<InvestmentEntity>

    @Query("SELECT * FROM liabilities WHERE workspaceId = :workspaceId AND isSynced = 0")
    suspend fun getUnsyncedLiabilities(workspaceId: String): List<LiabilityEntity>

    @Query("SELECT * FROM transactions WHERE workspaceId = :workspaceId AND isSynced = 0")
    suspend fun getUnsyncedTransactions(workspaceId: String): List<TransactionEntity>

    @Query("UPDATE goals SET isSynced = 1 WHERE workspaceId = :workspaceId AND isSynced = 0")
    suspend fun markAllGoalsSynced(workspaceId: String)

    @Query("UPDATE investments SET isSynced = 1 WHERE workspaceId = :workspaceId AND isSynced = 0")
    suspend fun markAllInvestmentsSynced(workspaceId: String)

    @Query("UPDATE liabilities SET isSynced = 1 WHERE workspaceId = :workspaceId AND isSynced = 0")
    suspend fun markAllLiabilitiesSynced(workspaceId: String)

    @Query("UPDATE transactions SET isSynced = 1 WHERE workspaceId = :workspaceId AND isSynced = 0")
    suspend fun markAllTransactionsSynced(workspaceId: String)
}
