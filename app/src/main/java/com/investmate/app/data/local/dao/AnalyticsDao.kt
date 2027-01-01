package com.investmate.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.investmate.app.data.local.entity.NetWorthSnapshotEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AnalyticsDao {
    @Query("SELECT * FROM net_worth_snapshots WHERE workspaceId = :workspaceId ORDER BY recordedAtMillis ASC")
    fun observeSnapshots(workspaceId: String): Flow<List<NetWorthSnapshotEntity>>

    @Query("SELECT COUNT(*) FROM net_worth_snapshots WHERE workspaceId = :workspaceId")
    suspend fun getSnapshotCount(workspaceId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSnapshot(snapshot: NetWorthSnapshotEntity)

    @Delete
    suspend fun deleteSnapshot(snapshot: NetWorthSnapshotEntity)
}