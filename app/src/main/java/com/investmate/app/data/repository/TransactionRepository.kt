package com.investmate.app.data.repository

import com.investmate.app.data.local.dao.TransactionDao
import com.investmate.app.data.local.entity.TransactionEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.UUID

class TransactionRepository(
    private val transactionDao: TransactionDao
) {
    fun observeTransactions(workspaceId: String): Flow<List<TransactionEntity>> =
        transactionDao.observeTransactions(workspaceId)

    suspend fun saveTransaction(
        existing: TransactionEntity?,
        workspaceId: String,
        title: String,
        type: String,
        category: String,
        amount: Double
    ): TransactionEntity = withContext(Dispatchers.IO) {
        val entity = if (existing != null) {
            existing.copy(
                title = title.trim(),
                type = type.trim().uppercase(),
                category = category.trim(),
                amount = amount,
                isSynced = false
            )
        } else {
            TransactionEntity(
                transactionId = "txn_${UUID.randomUUID().toString().take(8)}",
                workspaceId = workspaceId,
                title = title.trim(),
                type = type.trim().uppercase(),
                category = category.trim(),
                amount = amount,
                timestamp = System.currentTimeMillis(),
                linkedEntityId = "",
                isSynced = false
            )
        }
        transactionDao.upsertTransaction(entity)
        entity
    }

    suspend fun deleteTransaction(transaction: TransactionEntity) = withContext(Dispatchers.IO) {
        transactionDao.deleteTransaction(transaction)
    }

    suspend fun restoreTransaction(transaction: TransactionEntity) = withContext(Dispatchers.IO) {
        transactionDao.upsertTransaction(transaction)
    }
}