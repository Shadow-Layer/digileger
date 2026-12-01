package com.digileger.app.feature.continuity

import android.os.Handler
import android.os.Looper
import androidx.lifecycle.ViewModel
import com.digileger.domain.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID
import java.util.concurrent.Executor
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

data class ContinuityProgramUiState(
    val workspaceId: WorkspaceId? = null,
    val services: List<RegistryService> = emptyList(),
    val tasks: List<ContingencyTask> = emptyList(),
    val readiness: List<ContingencyReadiness> = emptyList(),
    val impacts: List<ImpactProposal> = emptyList(),
    val recoveries: List<RecoveryOption> = emptyList(),
    val errorMessage: String? = null,
)

class ContinuityProgramViewModel(
    private val registry: ServiceRegistryRepository,
    private val tasks: ContingencyTaskRepository,
    private val readiness: ReadinessRepository,
    private val impacts: ImpactProposalRepository,
    private val recoveryOptions: RecoveryOptionRepository,
    private val ioExecutor: Executor = Executors.newSingleThreadExecutor { Thread(it, "continuity-program").apply { isDaemon = true } },
    private val uiExecutor: Executor = Executor { Handler(Looper.getMainLooper()).post(it) },
) : ViewModel() {
    private val mutableState = MutableStateFlow(ContinuityProgramUiState())
    val state: StateFlow<ContinuityProgramUiState> = mutableState.asStateFlow()

    fun refresh(workspaceId: WorkspaceId?) {
        mutableState.value = mutableState.value.copy(workspaceId = workspaceId)
        if (workspaceId == null) return
        ioExecutor.execute {
            val next = ContinuityProgramUiState(
                workspaceId = workspaceId,
                services = registry.services(workspaceId),
                tasks = tasks.tasks(workspaceId, null),
                readiness = readiness.readiness(workspaceId, null),
                impacts = impacts.proposals(workspaceId),
                recoveries = recoveryOptions.options(workspaceId),
            )
            uiExecutor.execute { mutableState.value = next }
        }
    }

    fun registerService(name: String, category: String, providerName: String?, criticality: RegistryCriticality): Boolean {
        val workspaceId = mutableState.value.workspaceId ?: return false
        if (name.isBlank()) return showError("Service name is required")
        ioExecutor.execute {
            try {
                registry.saveService(RegistryService(
                    id = RecordId(UUID.randomUUID().toString()), workspaceId = workspaceId,
                    name = name.trim(), category = category.trim().ifBlank { "Other" },
                    criticality = criticality, providerName = providerName?.trim()?.takeIf(String::isNotBlank),
                ))
                refresh(workspaceId)
            } catch (failure: Exception) {
                showErrorOnUi(failure.message ?: "Could not save service")
            }
        }
        return true
    }

    fun createTask(description: String, owner: String?, verification: String): Boolean {
        val workspaceId = mutableState.value.workspaceId ?: return false
        if (description.isBlank()) return showError("Task description is required")
        ioExecutor.execute {
            try {
                tasks.saveTask(ContingencyTask(
                    id = RecordId(UUID.randomUUID().toString()), workspaceId = workspaceId,
                    planId = RecordId("plan-local"), description = description.trim(),
                    owner = owner?.trim()?.takeIf(String::isNotBlank), prerequisites = emptyList(),
                    status = ContingencyTaskStatus.PROPOSED, supportingEvidence = emptyList(),
                    completionNotes = null,
                    verificationRequirements = verification.trim().takeIf(String::isNotBlank)?.let(::listOf).orEmpty(),
                ))
                refresh(workspaceId)
            } catch (failure: Exception) {
                showErrorOnUi(failure.message ?: "Could not save task")
            }
        }
        return true
    }

    fun addReadiness(planId: RecordId, responsiblePerson: String, prerequisites: List<String>): Boolean {
        val workspaceId = mutableState.value.workspaceId ?: return false
        ioExecutor.execute {
            try {
                readiness.save(ContingencyReadiness(
                    id = RecordId(UUID.randomUUID().toString()), workspaceId = workspaceId,
                    planId = planId, status = ReadinessStatus.PREPARING,
                    prerequisites = prerequisites.filter(String::isNotBlank),
                    satisfiedPrerequisites = emptyList(),
                    preparationStatus = ContingencyTaskStatus.PROPOSED,
                    verificationStatus = "PENDING", evidence = emptyList(),
                    verificationDateMillis = null, reviewDueAtMillis = null,
                    responsiblePerson = responsiblePerson.trim().takeIf(String::isNotBlank),
                    outstandingRequirements = prerequisites.filter(String::isNotBlank),
                ))
                refresh(workspaceId)
            } catch (failure: Exception) {
                showErrorOnUi(failure.message ?: "Could not save readiness")
            }
        }
        return true
    }

    fun reviewImpact(proposalId: RecordId, confirmed: Boolean): Boolean {
        val workspaceId = mutableState.value.workspaceId ?: return false
        ioExecutor.execute {
            ReviewImpactProposalUseCase(impacts).execute(
                workspaceId,
                proposalId,
                if (confirmed) ImpactProposalStatus.CONFIRMED else ImpactProposalStatus.REJECTED,
            )
            refresh(workspaceId)
        }
        return true
    }

    fun addAlternative(providerName: String, problem: String, solution: String, verification: String): Boolean {
        val workspaceId = mutableState.value.workspaceId ?: return false
        if (providerName.isBlank() || problem.isBlank() || solution.isBlank() || verification.isBlank()) {
            return showError("Provider, problem, solution and verification are required")
        }
        ioExecutor.execute {
            try {
                recoveryOptions.save(
                    RecoveryOption(
                        id = RecordId(UUID.randomUUID().toString()),
                        workspaceId = workspaceId,
                        incidentId = null,
                        type = RecoveryOptionType.ALTERNATIVE_PROVIDER,
                        providerName = providerName,
                        problemAddressed = problem,
                        proposedSolution = solution,
                        prerequisites = emptyList(),
                        technicalRequirements = emptyList(),
                        dependencies = emptyList(),
                        implementationComplexity = "User assessed",
                        securityConsiderations = emptyList(),
                        limitations = emptyList(),
                        verificationSteps = listOf(verification),
                        rollbackConsiderations = listOf("Retain the existing arrangement until verification succeeds."),
                        status = ProposalApprovalStatus.PROPOSED,
                    ),
                )
                refresh(workspaceId)
            } catch (failure: Exception) {
                showErrorOnUi(failure.message ?: "Could not save alternative")
            }
        }
        return true
    }

    private fun showError(message: String): Boolean {
        mutableState.value = mutableState.value.copy(errorMessage = message)
        return false
    }

    private fun showErrorOnUi(message: String) =
        uiExecutor.execute { mutableState.value = mutableState.value.copy(errorMessage = message) }

    override fun onCleared() {
        (ioExecutor as? ExecutorService)?.shutdown()
        super.onCleared()
    }
}
