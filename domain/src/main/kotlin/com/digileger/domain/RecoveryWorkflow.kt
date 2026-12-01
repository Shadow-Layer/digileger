package com.digileger.domain

enum class RecoveryOptionType { RECOVER_EXISTING, ALTERNATIVE_PROVIDER, OPERATIONAL_WORKAROUND }
enum class ProposalApprovalStatus { PROPOSED, APPROVED, REJECTED }

data class RecoveryOption(
    val id: RecordId,
    val workspaceId: WorkspaceId,
    val incidentId: RecordId?,
    val type: RecoveryOptionType,
    val providerName: String?,
    val problemAddressed: String,
    val proposedSolution: String,
    val prerequisites: List<String>,
    val technicalRequirements: List<String>,
    val dependencies: List<String>,
    val implementationComplexity: String,
    val securityConsiderations: List<String>,
    val limitations: List<String>,
    val verificationSteps: List<String>,
    val rollbackConsiderations: List<String>,
    val status: ProposalApprovalStatus,
)

interface RecoveryOptionRepository {
    fun save(option: RecoveryOption)
    fun find(workspaceId: WorkspaceId, optionId: RecordId): RecoveryOption?
    fun options(workspaceId: WorkspaceId): List<RecoveryOption>
}

object RecoveryProposalValidator {
    fun validate(option: RecoveryOption) {
        require(option.workspaceId.value.isNotBlank()) { "Recovery workspace is required" }
        require(option.problemAddressed.isNotBlank()) { "Problem addressed is required" }
        require(option.proposedSolution.isNotBlank()) { "Proposed solution is required" }
        require(option.verificationSteps.isNotEmpty()) { "Verification steps are required" }
        if (option.type == RecoveryOptionType.ALTERNATIVE_PROVIDER) {
            require(!option.providerName.isNullOrBlank()) {
                "Alternative providers require a user-entered provider name"
            }
        }
    }
}

class ApproveRecoveryOptionUseCase(private val repository: RecoveryOptionRepository) {
    fun execute(workspaceId: WorkspaceId, optionId: RecordId): RecoveryOption? {
        val existing = repository.find(workspaceId, optionId) ?: return null
        val approved = existing.copy(status = ProposalApprovalStatus.APPROVED)
        RecoveryProposalValidator.validate(approved)
        repository.save(approved)
        return approved
    }
}
