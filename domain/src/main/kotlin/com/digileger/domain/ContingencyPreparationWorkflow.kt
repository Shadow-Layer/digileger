package com.digileger.domain

enum class PreparationPlanStatus { PROPOSED, AWAITING_APPROVAL, APPROVED, REJECTED }

data class ContingencyPreparationPlan(
    val id: RecordId,
    val workspaceId: WorkspaceId,
    val serviceId: RecordId,
    val failureScenario: String,
    val operationalConsequences: List<String>,
    val recoveryOptions: List<RecoveryOption>,
    val prerequisites: List<String>,
    val preparationTaskIds: List<RecordId>,
    val verificationCriteria: List<String>,
    val priorityScore: Int,
    val status: PreparationPlanStatus,
)

interface ContingencyPreparationRepository {
    fun save(plan: ContingencyPreparationPlan)
    fun find(workspaceId: WorkspaceId, planId: RecordId): ContingencyPreparationPlan?
    fun plans(workspaceId: WorkspaceId, serviceId: RecordId?): List<ContingencyPreparationPlan>
}

object ContingencyPreparationUseCase {
    fun prioritize(
        criticality: RegistryCriticality,
        operationalImpact: Int,
        recoveryRequirements: Int,
        alternativesAvailable: Int,
        preparationComplexity: Int,
    ): Int {
        val criticalityScore = when (criticality) {
            RegistryCriticality.CRITICAL -> 50
            RegistryCriticality.HIGH -> 40
            RegistryCriticality.MEDIUM -> 25
            RegistryCriticality.LOW -> 10
            RegistryCriticality.UNKNOWN -> 5
        }
        require(operationalImpact in 0..20)
        require(recoveryRequirements in 0..20)
        require(alternativesAvailable in 0..20)
        require(preparationComplexity in 0..20)
        return (criticalityScore + operationalImpact + recoveryRequirements +
            alternativesAvailable - preparationComplexity).coerceIn(0, 100)
    }

    fun validateProposal(plan: ContingencyPreparationPlan) {
        require(plan.failureScenario.isNotBlank()) { "Failure scenario is required" }
        require(plan.operationalConsequences.isNotEmpty()) { "Operational consequences are required" }
        require(plan.verificationCriteria.isNotEmpty()) { "Verification criteria are required" }
        require(plan.priorityScore in 0..100) { "Priority score must be from 0 to 100" }
    }
}
