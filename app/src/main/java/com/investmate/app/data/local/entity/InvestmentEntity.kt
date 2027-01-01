package com.investmate.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "investments")
data class InvestmentEntity(
    @PrimaryKey val investmentId: String,
    val workspaceId: String,
    val name: String,
    val category: String,
    val investedAmount: Double,
    val currentValue: Double,
    val interestRate: Double = 0.0,
    val isSynced: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "0")
    val sipDueDay: Int = 0,
    @ColumnInfo(defaultValue = "0.0")
    val monthlySipAmount: Double = 0.0,
    @ColumnInfo(defaultValue = "MONTHLY")
    val sipFrequency: String = "MONTHLY",
    @ColumnInfo(defaultValue = "1")
    val sipStartMonth: Int = 1,
    @ColumnInfo(defaultValue = "")
    val amfiSchemeCode: String = ""
)