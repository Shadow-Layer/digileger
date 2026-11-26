package com.digileger.app.feature.continuity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.digileger.domain.ContinuityRepository

class ContinuityViewModelFactory(
    private val repository: ContinuityRepository,
    private val networkAvailable: () -> Boolean,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(ContinuityViewModel::class.java)) {
            "Unsupported ViewModel: ${modelClass.name}"
        }
        return ContinuityViewModel(
            repository = repository,
            networkAvailable = networkAvailable,
        ) as T
    }
}
