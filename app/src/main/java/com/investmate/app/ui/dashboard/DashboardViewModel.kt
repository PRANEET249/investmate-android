package com.investmate.app.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.investmate.app.data.local.entity.GoalEntity
import com.investmate.app.data.local.entity.InvestmentEntity
import com.investmate.app.data.local.entity.LiabilityEntity
import com.investmate.app.data.local.entity.SyncMetadataEntity
import com.investmate.app.data.local.entity.TransactionEntity
import com.investmate.app.data.local.entity.WorkspaceEntity
import com.investmate.app.data.repository.FinanceRepository
import com.investmate.app.data.repository.SyncRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class DashboardViewModel(
    private val financeRepository: FinanceRepository,
    private val syncRepository: SyncRepository? = null
) : ViewModel() {

    private val _workspaces = MutableStateFlow<List<WorkspaceEntity>>(emptyList())
    val workspaces: StateFlow<List<WorkspaceEntity>> = _workspaces.asStateFlow()

    private val _activeWorkspace = MutableStateFlow<WorkspaceEntity?>(null)
    val activeWorkspace: StateFlow<WorkspaceEntity?> = _activeWorkspace.asStateFlow()

    private val _goals = MutableStateFlow<List<GoalEntity>>(emptyList())
    val goals: StateFlow<List<GoalEntity>> = _goals.asStateFlow()

    private val _investments = MutableStateFlow<List<InvestmentEntity>>(emptyList())
    val investments: StateFlow<List<InvestmentEntity>> = _investments.asStateFlow()

    private val _liabilities = MutableStateFlow<List<LiabilityEntity>>(emptyList())
    val liabilities: StateFlow<List<LiabilityEntity>> = _liabilities.asStateFlow()

    private val _transactions = MutableStateFlow<List<TransactionEntity>>(emptyList())
    val transactions: StateFlow<List<TransactionEntity>> = _transactions.asStateFlow()

    private val _syncMetadata = MutableStateFlow<SyncMetadataEntity?>(null)
    val syncMetadata: StateFlow<SyncMetadataEntity?> = _syncMetadata.asStateFlow()

    private val _pendingSyncCount = MutableStateFlow(0)
    val pendingSyncCount: StateFlow<Int> = _pendingSyncCount.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _isHindi = MutableStateFlow(false)
    val isHindi: StateFlow<Boolean> = _isHindi.asStateFlow()

    private var workspaceDataJob: Job? = null

    fun initialize(ownerId: String, initialWorkspaceId: String) {
        viewModelScope.launch {
            financeRepository.seedDefaultDataIfEmpty(initialWorkspaceId)
            observeWorkspaceData(initialWorkspaceId)

            financeRepository.getWorkspaces(ownerId).collectLatest { list ->
                _workspaces.value = list
                if (_activeWorkspace.value == null) {
                    _activeWorkspace.value = list.find { it.workspaceId == initialWorkspaceId } ?: list.firstOrNull()
                }
            }
        }
    }

    private fun observeWorkspaceData(workspaceId: String) {
        workspaceDataJob?.cancel()
        workspaceDataJob = viewModelScope.launch {
            launch {
                financeRepository.getGoals(workspaceId).collectLatest { _goals.value = it }
            }
            launch {
                financeRepository.getInvestments(workspaceId).collectLatest { _investments.value = it }
            }
            launch {
                financeRepository.getLiabilities(workspaceId).collectLatest { _liabilities.value = it }
            }
            launch {
                financeRepository.getTransactions(workspaceId).collectLatest { _transactions.value = it }
            }
            syncRepository?.let { repo ->
                launch {
                    repo.observeSyncMetadata(workspaceId).collectLatest { _syncMetadata.value = it }
                }
                launch {
                    repo.observePendingChangeCount(workspaceId).collectLatest { _pendingSyncCount.value = it }
                }
            }
        }
    }

    fun triggerCloudSync() {
        val wsId = _activeWorkspace.value?.workspaceId ?: "ws_personal_rohan_123"
        val repo = syncRepository ?: return
        viewModelScope.launch {
            _isSyncing.value = true
            try {
                repo.synchronizeWorkspace(wsId)
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun selectWorkspace(ownerId: String, workspace: WorkspaceEntity) {
        viewModelScope.launch {
            _activeWorkspace.value = workspace
            financeRepository.switchWorkspace(ownerId, workspace.workspaceId)
            observeWorkspaceData(workspace.workspaceId)
        }
    }

    fun createNewWorkspace(ownerId: String, name: String, type: String) {
        viewModelScope.launch {
            val created = financeRepository.createWorkspace(ownerId, name, type)
            _activeWorkspace.value = created
            observeWorkspaceData(created.workspaceId)
        }
    }

    fun toggleLanguage() {
        _isHindi.value = !_isHindi.value
    }

    fun addGoal(title: String, titleHindi: String, category: String, target: Double, current: Double, years: Int) {
        val wsId = _activeWorkspace.value?.workspaceId ?: "ws_personal_rohan_123"
        viewModelScope.launch {
            financeRepository.addGoal(wsId, title, titleHindi, category, target, current, years)
        }
    }

    fun contributeToGoal(goal: GoalEntity, amount: Double) {
        val wsId = _activeWorkspace.value?.workspaceId ?: goal.workspaceId
        viewModelScope.launch {
            financeRepository.contributeToGoal(wsId, goal, amount)
        }
    }

    fun deleteGoal(goal: GoalEntity) {
        viewModelScope.launch {
            financeRepository.deleteGoal(goal)
        }
    }

    fun addInvestment(name: String, category: String, invested: Double, current: Double, rate: Double) {
        val wsId = _activeWorkspace.value?.workspaceId ?: "ws_personal_rohan_123"
        viewModelScope.launch {
            financeRepository.addInvestment(wsId, name, category, invested, current, rate)
        }
    }

    fun deleteInvestment(investment: InvestmentEntity) {
        viewModelScope.launch {
            financeRepository.deleteInvestment(investment)
        }
    }

    fun addLiability(name: String, category: String, total: Double, outstanding: Double, emi: Double, rate: Double) {
        val wsId = _activeWorkspace.value?.workspaceId ?: "ws_personal_rohan_123"
        viewModelScope.launch {
            financeRepository.addLiability(wsId, name, category, total, outstanding, emi, rate)
        }
    }

    fun deleteLiability(liability: LiabilityEntity) {
        viewModelScope.launch {
            financeRepository.deleteLiability(liability)
        }
    }

    fun addManualTransaction(title: String, type: String, category: String, amount: Double) {
        val wsId = _activeWorkspace.value?.workspaceId ?: "ws_personal_rohan_123"
        viewModelScope.launch {
            financeRepository.addManualTransaction(wsId, title, type, category, amount)
        }
    }

    class Factory(
        private val financeRepository: FinanceRepository,
        private val syncRepository: SyncRepository? = null
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(DashboardViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return DashboardViewModel(financeRepository, syncRepository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
