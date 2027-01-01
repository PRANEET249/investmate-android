package com.investmate.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "liabilities")
data class LiabilityEntity(
    @PrimaryKey val liabilityId: String,
    val workspaceId: String,
    val name: String,
    val category: String,
    val totalLoanAmount: Double,
    val outstandingAmount: Double,
    val monthlyEmi: Double,
    val interestRate: Double,
    val isSynced: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "0")
    val emiDueDay: Int = 0
)