package com.digileger.app.feature.ledger

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.digileger.domain.LedgerWorkflowRepository
import com.digileger.domain.WorkspaceRepository

class LedgerViewModelFactory(
    private val workspaceRepository: WorkspaceRepository,
    private val ledgerRepository: LedgerWorkflowRepository,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(LedgerViewModel::class.java)) {
            "Unsupported ViewModel: ${modelClass.name}"
        }
        return LedgerViewModel(workspaceRepository, ledgerRepository) as T
    }
}
