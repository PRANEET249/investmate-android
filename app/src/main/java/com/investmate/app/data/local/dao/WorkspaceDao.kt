package com.investmate.app.data.local.dao

import androidx.room.*
import com.investmate.app.data.local.entity.WorkspaceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkspaceDao {
    @Query("SELECT * FROM workspaces WHERE ownerId = :ownerId ORDER BY createdAt ASC")
    fun getWorkspacesByOwner(ownerId: String): Flow<List<WorkspaceEntity>>

    @Query("SELECT COUNT(*) FROM workspaces WHERE ownerId = :ownerId")
    suspend fun getWorkspaceCount(ownerId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkspace(workspace: WorkspaceEntity)
}