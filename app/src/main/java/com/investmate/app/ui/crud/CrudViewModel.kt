package com.investmate.app.ui.crud

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.investmate.app.data.local.entity.GoalEntity
import com.investmate.app.data.local.entity.InvestmentEntity
import com.investmate.app.data.local.entity.LiabilityEntity
import com.investmate.app.data.local.entity.NetWorthSnapshotEntity
import com.investmate.app.data.local.entity.WorkspaceEntity
import com.investmate.app.data.repository.CrudRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import java.util.Locale

data class CrudFeedback(
    val message: String,
    val actionLabel: String? = null,
    val onUndo: (() -> Unit)? = null
)

class CrudViewModel(
    private val repository: CrudRepository
) : ViewModel() {

    private val _feedback = MutableSharedFlow<CrudFeedback>(extraBufferCapacity = 5)
    val feedback: SharedFlow<CrudFeedback> = _feedback.asSharedFlow()

    fun updateWorkspace(
        workspace: WorkspaceEntity,
        newName: String,
        newType: String,
        onUpdated: (WorkspaceEntity) -> Unit
    ) {
        viewModelScope.launch {
            val updated = repository.updateWorkspace(workspace, newName, newType)
            onUpdated(updated)
            _feedback.emit(CrudFeedback("Workspace updated to '${updated.name}'."))
        }
    }

    fun deleteWorkspaceCascade(workspace: WorkspaceEntity) {
        viewModelScope.launch {
            repository.deleteWorkspaceCascade(workspace)
            _feedback.emit(CrudFeedback("Deleted workspace '${workspace.name}' and its records."))
        }
    }

    fun saveGoal(
        existing: GoalEntity?,
        workspaceId: String,
        title: String,
        titleHindi: String,
        category: String,
        targetAmount: Double,
        currentAmount: Double
    ) {
        viewModelScope.launch {
            val saved = repository.saveGoal(
                existing = existing,
                workspaceId = workspaceId,
                title = title,
                titleHindi = titleHindi,
                category = category,
                targetAmount = targetAmount,
                currentAmount = currentAmount
            )
            val action = if (existing == null) "Added" else "Updated"
            _feedback.emit(CrudFeedback("$action goal '${saved.title}'."))
        }
    }

    fun topUpGoal(goal: GoalEntity, amount: Double) {
        viewModelScope.launch {
            repository.addGoalContribution(goal, amount)
            _feedback.emit(CrudFeedback("Added ₹${String.format(Locale.US, "%,.0f", amount)} to '${goal.title}'."))
        }
    }

    fun deleteGoal(goal: GoalEntity) {
        viewModelScope.launch {
            repository.deleteGoal(goal)
            _feedback.emit(
                CrudFeedback(
                    message = "Deleted goal '${goal.title}'.",
                    actionLabel = "Undo",
                    onUndo = {
                        viewModelScope.launch {
                            repository.restoreGoal(goal)
                            _feedback.emit(CrudFeedback("Restored '${goal.title}'."))
                        }
                    }
                )
            )
        }
    }

    fun saveInvestment(
        existing: InvestmentEntity?,
        workspaceId: String,
        name: String,
        category: String,
        investedAmount: Double,
        currentValue: Double,
        interestRate: Double,
        sipDueDay: Int = 0,
        monthlySipAmount: Double = 0.0,
        sipFrequency: String = "MONTHLY",
        sipStartMonth: Int = 1,
        amfiSchemeCode: String = ""
    ) {
        viewModelScope.launch {
            val saved = repository.saveInvestment(
                existing = existing,
                workspaceId = workspaceId,
                name = name,
                category = category,
                investedAmount = investedAmount,
                currentValue = currentValue,
                interestRate = interestRate,
                sipDueDay = sipDueDay,
                monthlySipAmount = monthlySipAmount,
                sipFrequency = sipFrequency,
                sipStartMonth = sipStartMonth,
                amfiSchemeCode = amfiSchemeCode
            )
            val action = if (existing == null) "Added" else "Updated"
            val sipTag = if (saved.sipDueDay in 1..28) " (${saved.sipFrequency.lowercase().replace('_', ' ')} SIP Day ${saved.sipDueDay})" else ""
            _feedback.emit(CrudFeedback("$action holding '${saved.name}'$sipTag."))
        }
    }

    fun linkMutualFundScheme(investment: InvestmentEntity, schemeCode: String) {
        viewModelScope.launch {
            repository.linkMutualFundScheme(investment, schemeCode)
            _feedback.emit(CrudFeedback("Linked AMFI scheme #$schemeCode to '${investment.name}'."))
        }
    }

    fun deleteInvestment(investment: InvestmentEntity) {
        viewModelScope.launch {
            repository.deleteInvestment(investment)
            _feedback.emit(
                CrudFeedback(
                    message = "Removed '${investment.name}'.",
                    actionLabel = "Undo",
                    onUndo = {
                        viewModelScope.launch {
                            repository.restoreInvestment(investment)
                            _feedback.emit(CrudFeedback("Restored '${investment.name}'."))
                        }
                    }
                )
            )
        }
    }

    fun saveLiability(
        existing: LiabilityEntity?,
        workspaceId: String,
        name: String,
        category: String,
        totalLoanAmount: Double,
        outstandingAmount: Double,
        monthlyEmi: Double,
        interestRate: Double,
        emiDueDay: Int = 0
    ) {
        viewModelScope.launch {
            val saved = repository.saveLiability(
                existing = existing,
                workspaceId = workspaceId,
                name = name,
                category = category,
                totalLoanAmount = totalLoanAmount,
                outstandingAmount = outstandingAmount,
                monthlyEmi = monthlyEmi,
                interestRate = interestRate,
                emiDueDay = emiDueDay
            )
            val action = if (existing == null) "Added" else "Updated"
            val dueTag = if (saved.emiDueDay in 1..28) " (EMI Day ${saved.emiDueDay})" else ""
            _feedback.emit(CrudFeedback("$action loan '${saved.name}'$dueTag."))
        }
    }

    fun recordEmiPayment(
        liability: LiabilityEntity,
        paymentAmount: Double,
        isPrincipalPrepayment: Boolean = false
    ) {
        viewModelScope.launch {
            val result = repository.recordEmiPayment(liability, paymentAmount, isPrincipalPrepayment)
            val split = result.breakdown
            val message = if (isPrincipalPrepayment) {
                "Prepaid ₹${String.format(Locale.US, "%,.0f", split.principalPaid)} principal. Balance: ₹${String.format(Locale.US, "%,.0f", split.newOutstanding)}."
            } else {
                "Principal -₹${String.format(Locale.US, "%,.0f", split.principalPaid)} • Interest ₹${String.format(Locale.US, "%,.0f", split.interestPaid)} • Left: ₹${String.format(Locale.US, "%,.0f", split.newOutstanding)}"
            }
            _feedback.emit(CrudFeedback(message))
        }
    }

    fun deleteLiability(liability: LiabilityEntity) {
        viewModelScope.launch {
            repository.deleteLiability(liability)
            _feedback.emit(
                CrudFeedback(
                    message = "Removed loan '${liability.name}'.",
                    actionLabel = "Undo",
                    onUndo = {
                        viewModelScope.launch {
                            repository.restoreLiability(liability)
                            _feedback.emit(CrudFeedback("Restored loan '${liability.name}'."))
                        }
                    }
                )
            )
        }
    }

    fun deleteSnapshot(snapshot: NetWorthSnapshotEntity) {
        viewModelScope.launch {
            repository.deleteSnapshot(snapshot)
            _feedback.emit(
                CrudFeedback(
                    message = "Deleted snapshot (${snapshot.periodLabel}).",
                    actionLabel = "Undo",
                    onUndo = {
                        viewModelScope.launch {
                            repository.restoreSnapshot(snapshot)
                            _feedback.emit(CrudFeedback("Restored snapshot (${snapshot.periodLabel})."))
                        }
                    }
                )
            )
        }
    }

    fun clearSeededSnapshots(workspaceId: String) {
        viewModelScope.launch {
            val count = repository.clearSeededSnapshots(workspaceId)
            val msg = if (count > 0) "Cleared $count sample history snapshots." else "No sample snapshots to clear."
            _feedback.emit(CrudFeedback(msg))
        }
    }

    class Factory(private val repository: CrudRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(CrudViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return CrudViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}