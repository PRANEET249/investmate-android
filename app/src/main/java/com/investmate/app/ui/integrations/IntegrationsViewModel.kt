package com.investmate.app.ui.integrations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.investmate.app.data.local.entity.ExternalConsentEntity
import com.investmate.app.data.local.entity.ImportJobEntity
import com.investmate.app.data.repository.IntegrationRepository
import com.investmate.app.domain.integrations.AmfiNavRecord
import com.investmate.app.domain.integrations.StatementImportParser
import com.investmate.app.domain.integrations.StatementParseResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class IntegrationsViewModel(
    private val repository: IntegrationRepository
) : ViewModel() {

    private val _importJobs = MutableStateFlow<List<ImportJobEntity>>(emptyList())
    val importJobs: StateFlow<List<ImportJobEntity>> = _importJobs.asStateFlow()

    private val _consents = MutableStateFlow<List<ExternalConsentEntity>>(emptyList())
    val consents: StateFlow<List<ExternalConsentEntity>> = _consents.asStateFlow()

    private val _previewResult = MutableStateFlow<StatementParseResult?>(null)
    val previewResult: StateFlow<StatementParseResult?> = _previewResult.asStateFlow()

    private val _previewFileName = MutableStateFlow("")
    val previewFileName: StateFlow<String> = _previewFileName.asStateFlow()

    private val _amfiResults = MutableStateFlow<List<AmfiNavRecord>>(emptyList())
    val amfiResults: StateFlow<List<AmfiNavRecord>> = _amfiResults.asStateFlow()

    private val _amfiSourceLabel = MutableStateFlow("")
    val amfiSourceLabel: StateFlow<String> = _amfiSourceLabel.asStateFlow()

    private val _isSearchingAmfi = MutableStateFlow(false)
    val isSearchingAmfi: StateFlow<Boolean> = _isSearchingAmfi.asStateFlow()

    private val _statusMessage = MutableStateFlow("")
    val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

    private var observeJob: Job? = null

    fun loadWorkspace(workspaceId: String) {
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            launch {
                repository.observeImportJobs(workspaceId).collectLatest { _importJobs.value = it }
            }
            launch {
                repository.observeConsents(workspaceId).collectLatest { _consents.value = it }
            }
        }
    }

    fun previewRawStatement(fileName: String, rawText: String) {
        _previewFileName.value = fileName
        val parsed = StatementImportParser.parseStatementText(rawText)
        _previewResult.value = parsed
        _statusMessage.value = "Parsed ${parsed.holdings.size} holdings and ${parsed.transactions.size} transactions from $fileName."
    }

    fun clearPreview() {
        _previewResult.value = null
        _previewFileName.value = ""
    }

    fun commitPreview(workspaceId: String) {
        val current = _previewResult.value ?: return
        val name = _previewFileName.value.ifBlank { "statement.csv" }
        viewModelScope.launch {
            val job = repository.commitParsedStatement(workspaceId, name, current)
            _statusMessage.value = "Imported ${job.importedCount} records (${job.skippedDuplicates} duplicates skipped)."
            clearPreview()
        }
    }

    fun searchAmfi(query: String) {
        viewModelScope.launch {
            _isSearchingAmfi.value = true
            try {
                val outcome = repository.searchAmfiSchemes(query)
                _amfiResults.value = outcome.records
                _amfiSourceLabel.value = outcome.sourceLabel
            } finally {
                _isSearchingAmfi.value = false
            }
        }
    }

    fun addAmfiHolding(workspaceId: String, record: AmfiNavRecord, units: Double, investedAmount: Double) {
        viewModelScope.launch {
            repository.addFundFromAmfi(workspaceId, record, units, investedAmount)
            _statusMessage.value = "Added ${record.schemeName} at NAV ₹${record.nav} (${record.navDate})."
        }
    }

    fun createConsentDraft(workspaceId: String, providerName: String, fiTypes: String) {
        viewModelScope.launch {
            val consent = repository.createAaConsentDraft(workspaceId, providerName, fiTypes)
            _statusMessage.value = "Consent request ${consent.consentId} drafted (ReBIT AA Interoperability v1.1.0)."
        }
    }

    fun revokeConsent(consentId: String) {
        viewModelScope.launch {
            repository.revokeAaConsent(consentId)
            _statusMessage.value = "Consent $consentId revoked immediately."
        }
    }

    class Factory(private val repository: IntegrationRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(IntegrationsViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return IntegrationsViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}