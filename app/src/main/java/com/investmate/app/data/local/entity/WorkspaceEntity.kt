package com.investmate.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "workspaces")
data class WorkspaceEntity(
    @PrimaryKey val workspaceId: String,
    val ownerId: String,
    val name: String,
    val type: String = "PERSONAL",
    val createdAt: Long = System.currentTimeMillis()
)
