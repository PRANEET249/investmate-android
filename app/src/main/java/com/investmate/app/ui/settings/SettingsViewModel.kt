package com.investmate.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.investmate.app.data.local.entity.UserEntity
import com.investmate.app.data.repository.SettingsRepository
import com.investmate.app.domain.backup.WorkspaceBackupCodec
import com.investmate.app.domain.backup.WorkspaceBackupPayload
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val repository: SettingsRepository
) : ViewModel() {

    private val _user = MutableStateFlow<UserEntity?>(null)
    val user: StateFlow<UserEntity?> = _user.asStateFlow()

    private val _isAdminUnlocked = MutableStateFlow(repository.isDeveloperAdminUnlocked())
    val isAdminUnlocked: StateFlow<Boolean> = _isAdminUnlocked.asStateFlow()

    private val _pendingRestore = MutableStateFlow<WorkspaceBackupPayload?>(null)
    val pendingRestore: StateFlow<WorkspaceBackupPayload?> = _pendingRestore.asStateFlow()

    private val _statusMessage = MutableSharedFlow<String>(extraBufferCapacity = 5)
    val statusMessage: SharedFlow<String> = _statusMessage.asSharedFlow()

    private var userCollectJob: Job? = null

    fun observeUser(userId: String) {
        userCollectJob?.cancel()
        userCollectJob = viewModelScope.launch {
            repository.observeUser(userId).collect { entity ->
                _user.value = entity
            }
        }
    }

    fun updateProfile(userId: String, displayName: String, email: String, activeWorkspaceId: String) {
        viewModelScope.launch {
            repository.saveUserProfile(userId, displayName, email, activeWorkspaceId)
            _statusMessage.emit("Profile updated for ${displayName.trim()}.")
        }
    }

    fun prepareBackupJson(
        workspaceId: String,
        workspaceName: String,
        onReady: (json: String, recordCount: Int) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val (json, count) = repository.buildWorkspaceBackupJson(workspaceId, workspaceName)
                onReady(json, count)
            } catch (e: Exception) {
                _statusMessage.emit("Backup failed: ${e.message}")
            }
        }
    }

    fun stageRestoreFromJson(rawJson: String) {
        viewModelScope.launch {
            val result = WorkspaceBackupCodec.decode(rawJson)
            result.onSuccess { payload ->
                _pendingRestore.value = payload
            }.onFailure { err ->
                _statusMessage.emit(err.message ?: "Could not parse backup file.")
            }
        }
    }

    fun dismissPendingRestore() {
        _pendingRestore.value = null
    }

    fun confirmRestore(workspaceId: String, replaceExisting: Boolean) {
        val payload = _pendingRestore.value ?: return
        viewModelScope.launch {
            try {
                val count = repository.restoreBackupIntoWorkspace(workspaceId, payload, replaceExisting)
                _pendingRestore.value = null
                val mode = if (replaceExisting) "Replaced workspace with" else "Merged"
                _statusMessage.emit("$mode $count records from '${payload.workspaceName}'.")
            } catch (e: Exception) {
                _statusMessage.emit("Restore failed: ${e.message}")
            }
        }
    }

    fun clearCurrentWorkspaceData(workspaceId: String, workspaceName: String) {
        viewModelScope.launch {
            repository.clearWorkspaceDemoData(workspaceId)
            _statusMessage.emit("Cleared all entries in '$workspaceName'. Ready for a fresh start.")
        }
    }

    fun wipeAllLocalData() {
        viewModelScope.launch {
            repository.wipeAllLocalFinancialData()
            _statusMessage.emit("All local financial records permanently erased.")
        }
    }

    fun toggleDeveloperAdminMode() {
        val next = !_isAdminUnlocked.value
        repository.setDeveloperAdminUnlocked(next)
        _isAdminUnlocked.value = next
        viewModelScope.launch {
            _statusMessage.emit(
                if (next) "Developer Admin Tools unlocked (News CMS & Ad Admin visible)."
                else "Developer Admin Tools hidden."
            )
        }
    }

    fun postMessage(msg: String) {
        viewModelScope.launch { _statusMessage.emit(msg) }
    }

    class Factory(private val repository: SettingsRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(SettingsViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return SettingsViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}