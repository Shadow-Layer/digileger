package com.digileger.app.feature.incident

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.digileger.domain.IncidentRepository
import com.digileger.domain.ImpactProposalRepository

class IncidentViewModelFactory(
    private val repository: IncidentRepository,
    private val impactRepository: ImpactProposalRepository?,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        IncidentViewModel(repository, impactRepository) as T
}
