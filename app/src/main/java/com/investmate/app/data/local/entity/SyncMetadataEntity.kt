package com.investmate.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sync_metadata")
data class SyncMetadataEntity(
    @PrimaryKey val workspaceId: String,
    val lastSyncTimestamp: Long = 0L,
    val serverVersion: Long = 1L,
    val lastSyncStatus: String = "NEVER_SYNCED",
    val syncedRecordsCount: Int = 0
)
