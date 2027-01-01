package com.investmate.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "net_worth_snapshots")
data class NetWorthSnapshotEntity(
    @PrimaryKey val snapshotId: String,
    val workspaceId: String,
    val totalAssets: Double,
    val totalLiabilities: Double,
    val netWorth: Double,
    val periodLabel: String,
    val recordedAtMillis: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false
)