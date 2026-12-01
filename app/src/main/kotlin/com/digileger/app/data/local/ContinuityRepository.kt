package com.digileger.app.data.local

import com.digileger.domain.*
import java.nio.charset.StandardCharsets
import java.util.Base64

class RoomImpactProposalRepository(private val database: LocalDatabase) : ImpactProposalRepository {
    override fun saveProposal(proposal: ImpactProposal) {
        require(proposal.workspaceId.value.isNotBlank()) { "Impact workspace is required" }
        require(proposal.functionName.isNotBlank()) { "Impact function is required" }
        database.continuityExtensionDao().upsertImpact(
            ImpactProposalEntity(proposal.id.value, proposal.workspaceId.value, proposal.incidentId?.value,
                proposal.functionName, proposal.processName, proposal.relationshipKind,
                proposal.explanation, proposal.verification, proposal.status, proposal.editedName),
        )
    }
    override fun find(workspaceId: WorkspaceId, proposalId: RecordId) =
        database.continuityExtensionDao().findImpact(workspaceId.value, proposalId.value)?.let {
            ImpactProposal(RecordId(it.id), WorkspaceId(it.workspaceId), it.incidentId?.let(::RecordId),
                it.functionName, it.processName, it.relationshipKind, it.explanation,
                it.verification, it.status, it.editedName)
        }
    override fun proposals(workspaceId: WorkspaceId) =
        database.continuityExtensionDao().impacts(workspaceId.value).map {
            ImpactProposal(RecordId(it.id), WorkspaceId(it.workspaceId), it.incidentId?.let(::RecordId),
                it.functionName, it.processName, it.relationshipKind, it.explanation,
                it.verification, it.status, it.editedName)
        }
}

class RoomRecoveryOptionRepository(private val database: LocalDatabase) : RecoveryOptionRepository {
    override fun save(option: RecoveryOption) {
        RecoveryProposalValidator.validate(option)
        database.continuityExtensionDao().upsertRecovery(
            RecoveryOptionEntity(option.id.value, option.workspaceId.value, option.incidentId?.value, option.type,
                option.providerName, option.problemAddressed, option.proposedSolution,
                encodeRecovery(option), option.status),
        )
    }
    override fun find(workspaceId: WorkspaceId, optionId: RecordId) =
        database.continuityExtensionDao().findRecovery(workspaceId.value, optionId.value)?.decode()
    override fun options(workspaceId: WorkspaceId) =
        database.continuityExtensionDao().recoveries(workspaceId.value).map(RecoveryOptionEntity::decode)
}

class RoomContingencyTaskRepository(private val database: LocalDatabase) : ContingencyTaskRepository {
    override fun saveTask(task: ContingencyTask) =
        database.continuityExtensionDao().upsertTask(
            ContingencyTaskEntity(task.id.value, task.workspaceId.value, task.planId.value, task.description,
                task.owner, encodeTask(task), task.status),
        )
    override fun findTask(workspaceId: WorkspaceId, taskId: RecordId) =
        database.continuityExtensionDao().findTask(workspaceId.value, taskId.value)?.decode()
    override fun tasks(workspaceId: WorkspaceId, planId: RecordId?) =
        database.continuityExtensionDao().tasks(workspaceId.value).map(ContingencyTaskEntity::decode)
            .filter { planId == null || it.planId == planId }
    override fun recordApproval(approval: ContingencyTaskApproval) {
        database.continuityExtensionDao().insertTaskApproval(
            ContingencyTaskApprovalEntity(approval.id.value, approval.workspaceId.value, approval.taskId.value,
                approval.actorId.value, approval.decision, approval.createdAtMillis),
        )
    }
}

class RoomServiceRegistryRepository(private val database: LocalDatabase) : ServiceRegistryRepository {
    override fun saveFunction(function: BusinessFunction) =
        database.continuityExtensionDao().upsertFunction(BusinessFunctionEntity(function.id.value, function.workspaceId.value, function.name))
    override fun saveProcess(process: RegisteredProcess) =
        database.continuityExtensionDao().upsertProcess(RegisteredProcessEntity(process.id.value, process.workspaceId.value, process.name))
    override fun saveService(service: RegistryService) =
        database.continuityExtensionDao().upsertService(RegistryServiceEntity(service.id.value, service.workspaceId.value,
            service.name, service.category, service.criticality, service.providerName))
    override fun saveRelationship(relationship: ServiceRelationship) =
        database.continuityExtensionDao().upsertRelationship(ServiceRelationshipEntity(relationship.id.value,
            relationship.workspaceId.value, relationship.sourceId.value, relationship.targetId.value,
            relationship.relationshipKind, relationship.verification))
    override fun functions(workspaceId: WorkspaceId) =
        database.continuityExtensionDao().functions(workspaceId.value).map {
            BusinessFunction(RecordId(it.id), WorkspaceId(it.workspaceId), it.name)
        }
    override fun processes(workspaceId: WorkspaceId) =
        database.continuityExtensionDao().processes(workspaceId.value).map {
            RegisteredProcess(RecordId(it.id), WorkspaceId(it.workspaceId), it.name)
        }
    override fun services(workspaceId: WorkspaceId) =
        database.continuityExtensionDao().services(workspaceId.value).map {
            RegistryService(RecordId(it.id), WorkspaceId(it.workspaceId), it.name,
                it.category, it.criticality, it.providerName)
        }
    override fun relationships(workspaceId: WorkspaceId) =
        database.continuityExtensionDao().relationships(workspaceId.value).map {
            ServiceRelationship(RecordId(it.id), WorkspaceId(it.workspaceId),
                RecordId(it.sourceId), RecordId(it.targetId), it.relationshipKind, it.verification)
        }
}

class RoomContingencyPreparationRepository(private val database: LocalDatabase) : ContingencyPreparationRepository {
    override fun save(plan: ContingencyPreparationPlan) {
        ContingencyPreparationUseCase.validateProposal(plan)
        database.continuityExtensionDao().upsertPlan(
            ContingencyPlanEntity(plan.id.value, plan.workspaceId.value, plan.serviceId.value,
                plan.failureScenario, encodePlan(plan), plan.priorityScore, plan.status),
        )
    }
    override fun find(workspaceId: WorkspaceId, planId: RecordId) =
        database.continuityExtensionDao().findPlan(workspaceId.value, planId.value)?.decode()
    override fun plans(workspaceId: WorkspaceId, serviceId: RecordId?) =
        database.continuityExtensionDao().plans(workspaceId.value).map(ContingencyPlanEntity::decode)
            .filter { serviceId == null || it.serviceId == serviceId }
}

class RoomReadinessRepository(private val database: LocalDatabase) : ReadinessRepository {
    override fun save(readiness: ContingencyReadiness) =
        database.continuityExtensionDao().upsertReadiness(
            ContingencyReadinessEntity(readiness.id.value, readiness.workspaceId.value, readiness.planId.value,
                readiness.status, readiness.preparationStatus, readiness.verificationStatus,
                readiness.verificationDateMillis, readiness.reviewDueAtMillis,
                readiness.responsiblePerson, encodeReadiness(readiness)),
        )
    override fun find(workspaceId: WorkspaceId, readinessId: RecordId) =
        database.continuityExtensionDao().findReadiness(workspaceId.value, readinessId.value)?.decode()
    override fun readiness(workspaceId: WorkspaceId, planId: RecordId?) =
        database.continuityExtensionDao().readiness(workspaceId.value).map(ContingencyReadinessEntity::decode)
            .filter { planId == null || it.planId == planId }
}

private fun encodeList(values: List<String>): String =
    encodeText(values.joinToString("|"))
private fun encodeText(value: String?): String =
    Base64.getUrlEncoder().withoutPadding().encodeToString((value ?: "").toByteArray(StandardCharsets.UTF_8))
private fun decodeList(value: String): List<String> =
    decodeText(value).takeIf(String::isNotBlank)?.split("|")?.filter(String::isNotEmpty).orEmpty()
private fun decodeText(value: String): String =
    String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8)

private fun encodeRecovery(option: RecoveryOption) =
    listOf(encodeList(option.prerequisites), encodeList(option.technicalRequirements),
        encodeList(option.dependencies), encodeList(option.securityConsiderations),
        encodeList(option.limitations), encodeList(option.verificationSteps),
        encodeList(option.rollbackConsiderations), encodeText(option.implementationComplexity)).joinToString("\n")

private fun RecoveryOptionEntity.decode(): RecoveryOption {
    val fields = payload.lines()
    return RecoveryOption(RecordId(id), WorkspaceId(workspaceId), incidentId?.let(::RecordId),
        type, providerName, problemAddressed, proposedSolution,
        decodeList(fields.getOrElse(0) { "" }), decodeList(fields.getOrElse(1) { "" }),
        decodeList(fields.getOrElse(2) { "" }), decodeText(fields.getOrElse(7) { encodeText("") }),
        decodeList(fields.getOrElse(3) { "" }), decodeList(fields.getOrElse(4) { "" }),
        decodeList(fields.getOrElse(5) { "" }), decodeList(fields.getOrElse(6) { "" }), status)
}

private fun encodeTask(task: ContingencyTask) =
    listOf(encodeList(task.prerequisites), encodeList(task.supportingEvidence),
        encodeText(task.completionNotes), encodeList(task.verificationRequirements)).joinToString("\n")

private fun ContingencyTaskEntity.decode(): ContingencyTask {
    val fields = payload.lines()
    return ContingencyTask(RecordId(id), WorkspaceId(workspaceId), RecordId(planId), description, owner,
        decodeList(fields.getOrElse(0) { "" }), status,
        decodeList(fields.getOrElse(1) { "" }),
        decodeText(fields.getOrElse(2) { "" }).takeIf(String::isNotBlank),
        decodeList(fields.getOrElse(3) { "" }))
}

private fun encodePlan(plan: ContingencyPreparationPlan) =
    listOf(encodeList(plan.operationalConsequences), encodeList(plan.prerequisites),
        encodeList(plan.preparationTaskIds.map(RecordId::value)),
        encodeList(plan.verificationCriteria)).joinToString("\n")

private fun ContingencyPlanEntity.decode(): ContingencyPreparationPlan {
    val fields = payload.lines()
    return ContingencyPreparationPlan(RecordId(id), WorkspaceId(workspaceId), RecordId(serviceId),
        failureScenario, decodeList(fields.getOrElse(0) { "" }), emptyList(),
        decodeList(fields.getOrElse(1) { "" }),
        decodeList(fields.getOrElse(2) { "" }).map(::RecordId),
        decodeList(fields.getOrElse(3) { "" }), priorityScore, status)
}

private fun encodeReadiness(readiness: ContingencyReadiness) =
    listOf(encodeList(readiness.prerequisites), encodeList(readiness.satisfiedPrerequisites),
        encodeList(readiness.outstandingRequirements)).joinToString("\n")

private fun ContingencyReadinessEntity.decode(): ContingencyReadiness {
    val fields = payload.lines()
    return ContingencyReadiness(RecordId(id), WorkspaceId(workspaceId), RecordId(planId), status,
        decodeList(fields.getOrElse(0) { "" }), decodeList(fields.getOrElse(1) { "" }),
        preparationStatus, verificationStatus, emptyList(),
        verificationDateMillis, reviewDueAtMillis, responsiblePerson,
        decodeList(fields.getOrElse(2) { "" }))
}
