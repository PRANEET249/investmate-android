package com.investmate.app.data.local.dao

import androidx.room.*
import com.investmate.app.data.local.entity.InvestmentEntity
import com.investmate.app.data.local.entity.LiabilityEntity
import com.investmate.app.data.local.entity.TransactionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FinanceDao {
    @Query("SELECT * FROM investments WHERE workspaceId = :workspaceId ORDER BY currentValue DESC")
    fun getInvestmentsByWorkspace(workspaceId: String): Flow<List<InvestmentEntity>>

    @Query("SELECT COUNT(*) FROM investments WHERE workspaceId = :workspaceId")
    suspend fun getInvestmentCount(workspaceId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateInvestment(investment: InvestmentEntity)

    @Delete
    suspend fun deleteInvestment(investment: InvestmentEntity)

    @Query("SELECT * FROM liabilities WHERE workspaceId = :workspaceId ORDER BY outstandingAmount DESC")
    fun getLiabilitiesByWorkspace(workspaceId: String): Flow<List<LiabilityEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateLiability(liability: LiabilityEntity)

    @Delete
    suspend fun deleteLiability(liability: LiabilityEntity)

    @Query("SELECT * FROM transactions WHERE workspaceId = :workspaceId ORDER BY timestamp DESC")
    fun getTransactionsByWorkspace(workspaceId: String): Flow<List<TransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity)
}
