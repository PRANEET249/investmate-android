package com.investmate.app.data.local.dao

import androidx.room.*
import com.investmate.app.data.local.entity.GoalEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface GoalDao {
    @Query("SELECT * FROM goals WHERE workspaceId = :workspaceId ORDER BY deadlineTimestamp ASC")
    fun getGoalsByWorkspace(workspaceId: String): Flow<List<GoalEntity>>

    @Query("SELECT COUNT(*) FROM goals WHERE workspaceId = :workspaceId")
    suspend fun getGoalCountForWorkspace(workspaceId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateGoal(goal: GoalEntity)

    @Query("UPDATE goals SET currentAmount = currentAmount + :addedAmount, isSynced = 0, lastModified = :timestamp WHERE goalId = :goalId")
    suspend fun addGoalContribution(goalId: String, addedAmount: Double, timestamp: Long = System.currentTimeMillis())

    @Delete
    suspend fun deleteGoal(goal: GoalEntity)
}