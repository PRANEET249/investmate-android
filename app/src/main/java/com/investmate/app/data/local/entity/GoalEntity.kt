package com.investmate.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey val goalId: String,
    val workspaceId: String,
    val title: String,
    val titleHindi: String,
    val category: String,
    val targetAmount: Double,
    val currentAmount: Double,
    val deadlineTimestamp: Long,
    val currency: String = "INR",
    val isSynced: Boolean = false,
    val lastModified: Long = System.currentTimeMillis()
)
