package com.digileger.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContinuityExtensionWorkflowTest {
    @Test
    fun recoveryValidatorRejectsMissingVerificationAndUnnamedProvider() {
        val invalid = RecoveryOption(
            id = RecordId("r1"), workspaceId = WorkspaceId("w1"), incidentId = null,
            type = RecoveryOptionType.ALTERNATIVE_PROVIDER, providerName = null,
            problemAddressed = "Email unavailable", proposedSolution = "Use alternate",
            prerequisites = emptyList(), technicalRequirements = emptyList(), dependencies = emptyList(),
            implementationComplexity = "Medium", securityConsiderations = emptyList(),
            limitations = emptyList(), verificationSteps = emptyList(),
            rollbackConsiderations = emptyList(), status = ProposalApprovalStatus.PROPOSED,
        )
        assertTrue(runCatching { RecoveryProposalValidator.validate(invalid) }.isFailure)
    }

    @Test
    fun verifiedTaskRequiresEvidence() {
        val repository = InMemoryTaskRepository()
        val task = contingencyTask(ContingencyTaskStatus.AWAITING_VERIFICATION)
        repository.saveTask(task)
        val useCase = ContingencyTaskUseCase(repository)
        assertTrue(runCatching {
            useCase.transition(task.workspaceId, task.id, ContingencyTaskStatus.VERIFIED)
        }.isFailure)
        assertEquals(
            ContingencyTaskStatus.VERIFIED,
            useCase.transition(
                task.workspaceId,
                task.id,
                ContingencyTaskStatus.VERIFIED,
                evidence = listOf("Test result"),
            )?.status,
        )
    }

    @Test
    fun incidentReuseCreatesWorkspaceScopedRegistryService() {
        val repository = InMemoryRegistryRepository()
        val incident = Incident(
            record = LedgerRecord(
                id = RecordId("i1"), workspaceId = WorkspaceId("w1"),
                provenance = Provenance.USER, verification = Verification.UNVERIFIED,
                freshness = Freshness.UNKNOWN, state = RecordState.ACTIVE,
            ),
            report = IncidentReport(
                serviceCategory = IncidentServiceCategory.EMAIL,
                providerName = "Example Mail",
                reportedFailure = "Unavailable",
            ),
            causeAssessment = IncidentCauseAssessment(IncidentCause.UNKNOWN, "Unknown"),
            createdAtMillis = 1L, updatedAtMillis = 1L, reportedByActorId = RecordId("local-device-user"),
        )
        val service = RegisterIncidentInRegistryUseCase(repository)
            .registerIncidentService(WorkspaceId("w1"), incident, RegistryCriticality.CRITICAL)
        assertEquals("Example Mail", service.providerName)
        assertEquals(RegistryCriticality.CRITICAL, service.criticality)
    }

    @Test
    fun preparationAndReadinessDoNotClaimReadyForInstructionsOrTasksAlone() {
        val readiness = ContingencyReadiness(
            id = RecordId("r1"), workspaceId = WorkspaceId("w1"), planId = RecordId("p1"),
            status = ReadinessStatus.APPROVED, prerequisites = listOf("Account exists"),
            satisfiedPrerequisites = emptyList(), preparationStatus = ContingencyTaskStatus.VERIFIED,
            verificationStatus = "VERIFIED", evidence = emptyList(),
            verificationDateMillis = 100L, reviewDueAtMillis = 200L,
            responsiblePerson = "Owner", outstandingRequirements = emptyList(),
        )
        assertNotEquals(ReadinessStatus.READY, ReadinessDerivationUseCase.derive(readiness, 150L))
        assertEquals(ReadinessStatus.BLOCKED, ReadinessDerivationUseCase.derive(
            readiness.copy(satisfiedPrerequisites = emptyList()),
            150L,
        ))
        val ready = ReadinessDerivationUseCase.derive(
            readiness.copy(
                satisfiedPrerequisites = listOf("Account exists"),
                evidence = listOf(
                    ReadinessEvidence(
                        id = RecordId("e1"), description = "Test passed",
                        verifiedAtMillis = 100L, expiresAtMillis = 300L,
                        responsiblePerson = "Owner",
                    ),
                ),
            ),
            150L,
        )
        assertEquals(ReadinessStatus.READY, ready)
    }

    private fun contingencyTask(status: ContingencyTaskStatus) = ContingencyTask(
        id = RecordId("task1"), workspaceId = WorkspaceId("w1"), planId = RecordId("plan1"),
        description = "Prepare alternate mail", owner = "Owner",
        prerequisites = emptyList(), status = status, supportingEvidence = emptyList(),
        completionNotes = null, verificationRequirements = listOf("Send test mail"),
    )

    private class InMemoryTaskRepository : ContingencyTaskRepository {
        private val tasks = mutableMapOf<Pair<String, String>, ContingencyTask>()
        private val approvals = mutableListOf<ContingencyTaskApproval>()
        override fun saveTask(task: ContingencyTask) {
            tasks[task.workspaceId.value to task.id.value] = task
        }
        override fun findTask(workspaceId: WorkspaceId, taskId: RecordId) =
            tasks[workspaceId.value to taskId.value]
        override fun tasks(workspaceId: WorkspaceId, planId: RecordId?) =
            tasks.filterKeys { it.first == workspaceId.value }.values.filter {
                planId == null || it.planId == planId
            }
        override fun recordApproval(approval: ContingencyTaskApproval) {
            approvals += approval
        }
    }

    private class InMemoryRegistryRepository : ServiceRegistryRepository {
        private val services = mutableListOf<RegistryService>()
        override fun saveFunction(function: BusinessFunction) = Unit
        override fun saveProcess(process: RegisteredProcess) = Unit
        override fun saveService(service: RegistryService) { services += service }
        override fun saveRelationship(relationship: ServiceRelationship) = Unit
        override fun functions(workspaceId: WorkspaceId) = emptyList<BusinessFunction>()
        override fun processes(workspaceId: WorkspaceId) = emptyList<RegisteredProcess>()
        override fun services(workspaceId: WorkspaceId) = services.filter { it.workspaceId == workspaceId }
        override fun relationships(workspaceId: WorkspaceId) = emptyList<ServiceRelationship>()
    }
}
