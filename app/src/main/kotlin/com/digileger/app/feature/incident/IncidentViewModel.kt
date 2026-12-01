package com.digileger.app.feature.incident

import android.os.Handler
import android.os.Looper
import androidx.lifecycle.ViewModel
import com.digileger.domain.CreateIncidentUseCase
import com.digileger.domain.Incident
import com.digileger.domain.IncidentFollowUpQuestion
import com.digileger.domain.IncidentFollowUpSelector
import com.digileger.domain.IncidentReport
import com.digileger.domain.IncidentRepository
import com.digileger.domain.RecordId
import com.digileger.domain.WorkspaceId
import com.digileger.domain.EmailDependencyImpactUseCase
import com.digileger.domain.ImpactProposalRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID
import java.util.concurrent.Executor
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

data class IncidentUiState(
    val workspaceId: WorkspaceId? = null,
    val isSaving: Boolean = false,
    val savedIncident: Incident? = null,
    val followUpQuestions: List<IncidentFollowUpQuestion> = emptyList(),
    val errorMessage: String? = null,
)

class IncidentViewModel(
    private val repository: IncidentRepository,
    private val impactRepository: ImpactProposalRepository? = null,
    private val ioExecutor: Executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "incident-room").apply { isDaemon = true }
    },
    private val uiExecutor: Executor = Executor { command ->
        Handler(Looper.getMainLooper()).post(command)
    },
    private val idGenerator: () -> RecordId = { RecordId(UUID.randomUUID().toString()) },
    private val clock: () -> Long = System::currentTimeMillis,
) : ViewModel() {
    private val mutableState = MutableStateFlow(IncidentUiState())
    val state: StateFlow<IncidentUiState> = mutableState.asStateFlow()

    fun switchWorkspace(workspaceId: WorkspaceId?) {
        mutableState.value = mutableState.value.copy(
            workspaceId = workspaceId,
            savedIncident = null,
            errorMessage = null,
        )
    }

    fun updateReport(report: IncidentReport) {
        mutableState.value = mutableState.value.copy(
            followUpQuestions = IncidentFollowUpSelector.questions(report),
            errorMessage = null,
        )
    }

    fun save(report: IncidentReport): Boolean {
        val workspaceId = mutableState.value.workspaceId
            ?: return showError("Choose a workspace first")
        if (report.reportedFailure.isBlank()) return showError("Describe the service failure")

        mutableState.value = mutableState.value.copy(
            isSaving = true,
            savedIncident = null,
            errorMessage = null,
        )
        ioExecutor.execute {
            try {
                val incident = CreateIncidentUseCase(
                    repository = repository,
                    idGenerator = idGenerator,
                    clock = clock,
                ).execute(workspaceId, report)
                if (report.serviceCategory == com.digileger.domain.IncidentServiceCategory.EMAIL) {
                    impactRepository?.let { impactRepo ->
                        EmailDependencyImpactUseCase().execute(report).forEach { proposal ->
                            impactRepo.saveProposal(
                                proposal.copy(
                                    id = RecordId("${incident.record.id.value}-${proposal.id.value}"),
                                    workspaceId = workspaceId,
                                    incidentId = incident.record.id,
                                ),
                            )
                        }
                    }
                }
                uiExecutor.execute {
                    mutableState.value = mutableState.value.copy(
                        isSaving = false,
                        savedIncident = incident,
                        followUpQuestions = IncidentFollowUpSelector.questions(incident.report),
                        errorMessage = null,
                    )
                }
            } catch (failure: Exception) {
                val message = failure.message?.takeIf(String::isNotBlank)
                    ?: "Could not save this incident"
                uiExecutor.execute {
                    mutableState.value = mutableState.value.copy(
                        isSaving = false,
                        savedIncident = null,
                        errorMessage = message,
                    )
                }
            }
        }
        return true
    }

    private fun showError(message: String): Boolean {
        mutableState.value = mutableState.value.copy(errorMessage = message, savedIncident = null)
        return false
    }

    override fun onCleared() {
        (ioExecutor as? ExecutorService)?.shutdown()
        super.onCleared()
    }
}
