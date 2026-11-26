package com.digileger.app.feature.continuity

import android.os.Handler
import android.os.Looper
import androidx.lifecycle.ViewModel
import com.digileger.domain.ActivateContinuityUseCase
import com.digileger.domain.ContinuityActivation
import com.digileger.domain.ContinuityRepository
import com.digileger.domain.ContinuityUpdate
import com.digileger.domain.Freshness
import com.digileger.domain.OperationId
import com.digileger.domain.RecordContinuityUpdateUseCase
import com.digileger.domain.RecordId
import com.digileger.domain.WorkspaceId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID
import java.util.concurrent.Executor
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

data class ContinuityUiState(
    val workspaceId: WorkspaceId? = null,
    val activation: ContinuityActivation? = null,
    val pendingUpdates: List<ContinuityUpdate> = emptyList(),
    val loading: Boolean = false,
    val errorMessage: String? = null,
) {
    val isActive: Boolean get() = activation != null
    val isOffline: Boolean? get() = activation?.isOffline
    val reserveFreshness: Freshness? get() = activation?.reserveFreshness
}

class ContinuityViewModel(
    private val repository: ContinuityRepository,
    private val networkAvailable: () -> Boolean,
    private val ioExecutor: Executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "continuity-room").apply { isDaemon = true }
    },
    private val uiExecutor: Executor = Executor { command ->
        Handler(Looper.getMainLooper()).post(command)
    },
    private val idGenerator: () -> OperationId = { OperationId(UUID.randomUUID().toString()) },
    private val clock: () -> Long = System::currentTimeMillis,
) : ViewModel() {
    private val mutableState = MutableStateFlow(ContinuityUiState())
    val state: StateFlow<ContinuityUiState> = mutableState.asStateFlow()
    private val activateContinuity = ActivateContinuityUseCase(repository, clock)
    private val recordUpdate = RecordContinuityUpdateUseCase(repository)

    fun refresh(workspaceId: WorkspaceId?) {
        mutableState.value = mutableState.value.copy(
            workspaceId = workspaceId,
            activation = null,
            pendingUpdates = emptyList(),
            loading = true,
            errorMessage = null,
        )
        if (workspaceId == null) {
            mutableState.value = ContinuityUiState()
            return
        }
        submit { repository.pendingUpdates(workspaceId) to null }
    }

    fun activate(workspaceId: WorkspaceId?) {
        if (workspaceId == null) {
            showError("Choose a workspace first")
            return
        }
        mutableState.value = mutableState.value.copy(
            workspaceId = workspaceId,
            activation = null,
            pendingUpdates = emptyList(),
            loading = true,
            errorMessage = null,
        )
        submit {
            val activation = activateContinuity.execute(workspaceId, networkAvailable())
            activation.pendingUpdates to activation
        }
    }

    fun recordUpdate(recordId: RecordId, note: String): Boolean {
        val activation = mutableState.value.activation
            ?: return showError("Activate continuity mode before recording an update")
        if (activation.records.none { it.record.id == recordId }) {
            return showError("Choose an approved record from this workspace")
        }
        if (note.isBlank()) return showError("Update note is required")
        val update = ContinuityUpdate(
            operationId = idGenerator(),
            workspaceId = activation.workspaceId,
            recordId = recordId,
            note = note,
            recordedAtMillis = clock(),
        )
        mutableState.value = mutableState.value.copy(loading = true, errorMessage = null)
        submit {
            check(recordUpdate.execute(update)) { "This update has already been recorded" }
            val currentActivation = activateContinuity.execute(
                activation.workspaceId,
                networkAvailable(),
            )
            currentActivation.pendingUpdates to currentActivation
        }
        return true
    }

    private fun submit(operation: () -> Pair<List<ContinuityUpdate>, ContinuityActivation?>) {
        ioExecutor.execute {
            try {
                val (pendingUpdates, activation) = operation()
                uiExecutor.execute {
                    mutableState.value = mutableState.value.copy(
                        activation = activation,
                        pendingUpdates = pendingUpdates,
                        loading = false,
                        errorMessage = null,
                    )
                }
            } catch (failure: Exception) {
                val message = failure.message?.takeIf(String::isNotBlank) ?: "Could not load continuity data"
                uiExecutor.execute {
                    mutableState.value = mutableState.value.copy(
                        loading = false,
                        errorMessage = message,
                    )
                }
            }
        }
    }

    private fun showError(message: String): Boolean {
        mutableState.value = mutableState.value.copy(errorMessage = message)
        return false
    }

    override fun onCleared() {
        (ioExecutor as? ExecutorService)?.shutdown()
        super.onCleared()
    }
}
