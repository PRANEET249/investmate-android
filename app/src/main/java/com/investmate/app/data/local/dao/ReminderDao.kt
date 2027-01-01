package com.investmate.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import com.investmate.app.data.local.entity.GoalEntity
import com.investmate.app.data.local.entity.InvestmentEntity
import com.investmate.app.data.local.entity.LiabilityEntity

@Dao
interface ReminderDao {
    @Query("SELECT * FROM liabilities WHERE outstandingAmount > 0 AND monthlyEmi > 0")
    suspend fun getActiveLoans(): List<LiabilityEntity>

    @Query("SELECT * FROM investments")
    suspend fun getAllInvestments(): List<InvestmentEntity>

    @Query("SELECT * FROM goals WHERE currentAmount < targetAmount")
    suspend fun getActiveGoals(): List<GoalEntity>
}