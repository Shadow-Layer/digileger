package com.digileger.app.feature.continuity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.digileger.domain.*

class ContinuityProgramViewModelFactory(
    private val registry: ServiceRegistryRepository,
    private val tasks: ContingencyTaskRepository,
    private val readiness: ReadinessRepository,
    private val impacts: ImpactProposalRepository,
    private val recoveryOptions: RecoveryOptionRepository,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        ContinuityProgramViewModel(registry, tasks, readiness, impacts, recoveryOptions) as T
}
