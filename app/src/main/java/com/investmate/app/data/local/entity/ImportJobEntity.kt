package com.investmate.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "import_jobs")
data class ImportJobEntity(
    @PrimaryKey val jobId: String,
    val workspaceId: String,
    val sourceType: String,
    val fileName: String,
    val importedCount: Int,
    val skippedDuplicates: Int,
    val status: String,
    val importedAtMillis: Long = System.currentTimeMillis()
)