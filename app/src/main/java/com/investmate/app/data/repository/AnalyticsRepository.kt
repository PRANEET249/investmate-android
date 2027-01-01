package com.investmate.app.data.repository

import com.investmate.app.data.local.dao.AnalyticsDao
import com.investmate.app.data.local.entity.NetWorthSnapshotEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class AnalyticsRepository(
    private val analyticsDao: AnalyticsDao
) {
    fun observeSnapshots(workspaceId: String): Flow<List<NetWorthSnapshotEntity>> =
        analyticsDao.observeSnapshots(workspaceId)

    suspend fun captureSnapshot(
        workspaceId: String,
        totalAssets: Double,
        totalLiabilities: Double
    ): NetWorthSnapshotEntity = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val label = SimpleDateFormat("dd MMM", Locale.US).format(Date(now))
        val snapshot = NetWorthSnapshotEntity(
            snapshotId = "snap_${UUID.randomUUID().toString().take(8)}",
            workspaceId = workspaceId,
            totalAssets = totalAssets,
            totalLiabilities = totalLiabilities,
            netWorth = totalAssets - totalLiabilities,
            periodLabel = label,
            recordedAtMillis = now
        )
        analyticsDao.insertSnapshot(snapshot)
        snapshot
    }

    suspend fun seedHistoricalSnapshotsIfEmpty(
        workspaceId: String,
        currentAssets: Double,
        currentLiabilities: Double
    ) = withContext(Dispatchers.IO) {
        if (analyticsDao.getSnapshotCount(workspaceId) > 0) return@withContext
        val baseAssets = if (currentAssets > 0.0) currentAssets else 1245000.0
        val now = System.currentTimeMillis()
        val dayMs = 86_400_000L
        val labels = listOf("Jun", "Jul", "Aug", "Sep", "Oct", "Nov")
        val multipliers = listOf(0.82, 0.85, 0.89, 0.92, 0.96, 1.00)

        labels.forEachIndexed { idx, label ->
            val assets = baseAssets * multipliers[idx]
            val net = assets - currentLiabilities
            analyticsDao.insertSnapshot(
                NetWorthSnapshotEntity(
                    snapshotId = "snap_seed_${workspaceId}_$idx",
                    workspaceId = workspaceId,
                    totalAssets = assets,
                    totalLiabilities = currentLiabilities,
                    netWorth = net,
                    periodLabel = label,
                    recordedAtMillis = now - ((5 - idx) * 30L * dayMs)
                )
            )
        }
    }
}