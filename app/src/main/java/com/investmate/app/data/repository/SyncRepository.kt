package com.investmate.app.data.repository

import com.investmate.app.data.local.dao.SyncDao
import com.investmate.app.data.local.entity.SyncMetadataEntity
import com.investmate.app.data.remote.CloudSyncService
import com.investmate.app.domain.sync.SyncConflictResolver
import com.investmate.app.domain.sync.WorkspaceRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class SyncRepository(
    private val syncDao: SyncDao,
    private val cloudSyncService: CloudSyncService
) {
    fun observeSyncMetadata(workspaceId: String): Flow<SyncMetadataEntity?> =
        syncDao.observeSyncMetadata(workspaceId)

    fun observePendingChangeCount(workspaceId: String): Flow<Int> =
        syncDao.observePendingChangeCount(workspaceId)

    suspend fun synchronizeWorkspace(
        workspaceId: String,
        role: WorkspaceRole = WorkspaceRole.OWNER
    ): SyncMetadataEntity = withContext(Dispatchers.IO) {
        if (!SyncConflictResolver.canWriteFinanceRecords(role)) {
            throw SecurityException("Role $role is not authorized to push changes to workspace $workspaceId")
        }

        val currentMeta = syncDao.getSyncMetadata(workspaceId)
            ?: SyncMetadataEntity(workspaceId = workspaceId)

        val unsyncedGoals = syncDao.getUnsyncedGoals(workspaceId)
        val unsyncedInvestments = syncDao.getUnsyncedInvestments(workspaceId)
        val unsyncedLiabilities = syncDao.getUnsyncedLiabilities(workspaceId)
        val unsyncedTransactions = syncDao.getUnsyncedTransactions(workspaceId)

        val batchSize = unsyncedGoals.size +
            unsyncedInvestments.size +
            unsyncedLiabilities.size +
            unsyncedTransactions.size

        val response = cloudSyncService.pushWorkspaceDelta(
            workspaceId = workspaceId,
            currentServerVersion = currentMeta.serverVersion,
            authToken = "jwt_session_${workspaceId}",
            goalsCount = unsyncedGoals.size,
            investmentsCount = unsyncedInvestments.size,
            liabilitiesCount = unsyncedLiabilities.size,
            transactionsCount = unsyncedTransactions.size
        )

        if (response.success) {
            syncDao.markAllGoalsSynced(workspaceId)
            syncDao.markAllInvestmentsSynced(workspaceId)
            syncDao.markAllLiabilitiesSynced(workspaceId)
            syncDao.markAllTransactionsSynced(workspaceId)
        }

        val updatedMeta = SyncMetadataEntity(
            workspaceId = workspaceId,
            lastSyncTimestamp = response.syncedAt,
            serverVersion = response.newServerVersion,
            lastSyncStatus = response.statusLabel,
            syncedRecordsCount = currentMeta.syncedRecordsCount + batchSize
        )
        syncDao.upsertSyncMetadata(updatedMeta)
        updatedMeta
    }
}
