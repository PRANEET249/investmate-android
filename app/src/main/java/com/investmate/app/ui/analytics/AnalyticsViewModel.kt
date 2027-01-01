package com.investmate.app.ui.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.investmate.app.data.local.entity.NetWorthSnapshotEntity
import com.investmate.app.data.repository.AnalyticsRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class AnalyticsViewModel(
    private val analyticsRepository: AnalyticsRepository
) : ViewModel() {

    private val _snapshots = MutableStateFlow<List<NetWorthSnapshotEntity>>(emptyList())
    val snapshots: StateFlow<List<NetWorthSnapshotEntity>> = _snapshots.asStateFlow()

    private val _exportStatus = MutableStateFlow("")
    val exportStatus: StateFlow<String> = _exportStatus.asStateFlow()

    private var observeJob: Job? = null

    fun loadWorkspaceSnapshots(workspaceId: String, currentAssets: Double, currentLiabilities: Double) {
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            analyticsRepository.seedHistoricalSnapshotsIfEmpty(workspaceId, currentAssets, currentLiabilities)
            analyticsRepository.observeSnapshots(workspaceId).collectLatest { list ->
                _snapshots.value = list
            }
        }
    }

    fun captureCurrentSnapshot(workspaceId: String, totalAssets: Double, totalLiabilities: Double) {
        viewModelScope.launch {
            val saved = analyticsRepository.captureSnapshot(workspaceId, totalAssets, totalLiabilities)
            _exportStatus.value = "Captured Net Worth snapshot (${saved.periodLabel})"
        }
    }

    fun setExportStatus(message: String) {
        _exportStatus.value = message
    }

    class Factory(private val analyticsRepository: AnalyticsRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(AnalyticsViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return AnalyticsViewModel(analyticsRepository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}