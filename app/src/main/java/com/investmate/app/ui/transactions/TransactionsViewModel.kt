package com.investmate.app.ui.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.investmate.app.data.local.entity.TransactionEntity
import com.investmate.app.data.repository.TransactionRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class LedgerFeedback(
    val message: String,
    val actionLabel: String? = null,
    val onUndo: (() -> Unit)? = null
)

class TransactionsViewModel(
    private val repository: TransactionRepository
) : ViewModel() {

    private val _transactions = MutableStateFlow<List<TransactionEntity>>(emptyList())
    val transactions: StateFlow<List<TransactionEntity>> = _transactions.asStateFlow()

    private val _feedback = MutableSharedFlow<LedgerFeedback>(extraBufferCapacity = 5)
    val feedback: SharedFlow<LedgerFeedback> = _feedback.asSharedFlow()

    private var observeJob: Job? = null

    fun observeWorkspace(workspaceId: String) {
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            repository.observeTransactions(workspaceId).collect { list ->
                _transactions.value = list
            }
        }
    }

    fun saveTransaction(
        existing: TransactionEntity?,
        workspaceId: String,
        title: String,
        type: String,
        category: String,
        amount: Double
    ) {
        viewModelScope.launch {
            val saved = repository.saveTransaction(existing, workspaceId, title, type, category, amount)
            val verb = if (existing == null) "Added" else "Updated"
            _feedback.emit(LedgerFeedback("$verb transaction '${saved.title}'."))
        }
    }

    fun deleteTransaction(transaction: TransactionEntity) {
        viewModelScope.launch {
            repository.deleteTransaction(transaction)
            _feedback.emit(
                LedgerFeedback(
                    message = "Deleted '${transaction.title}'.",
                    actionLabel = "Undo",
                    onUndo = {
                        viewModelScope.launch {
                            repository.restoreTransaction(transaction)
                            _feedback.emit(LedgerFeedback("Restored '${transaction.title}'."))
                        }
                    }
                )
            )
        }
    }

    class Factory(private val repository: TransactionRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(TransactionsViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return TransactionsViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}