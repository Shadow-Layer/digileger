package com.digileger.domain

enum class ImpactProposalStatus { PROPOSED, CONFIRMED, REJECTED, EDITED }

enum class ImpactRelationshipKind { DEPENDS_ON, SUPPORTS, UNKNOWN }

data class ImpactProposal(
    val id: RecordId,
    val workspaceId: WorkspaceId,
    val incidentId: RecordId?,
    val functionName: String,
    val processName: String?,
    val relationshipKind: ImpactRelationshipKind,
    val explanation: String,
    val verification: Verification,
    val status: ImpactProposalStatus,
    val editedName: String?,
)

interface ImpactProposalRepository {
    fun saveProposal(proposal: ImpactProposal)
    fun find(workspaceId: WorkspaceId, proposalId: RecordId): ImpactProposal?
    fun proposals(workspaceId: WorkspaceId): List<ImpactProposal>
}

class EmailDependencyImpactUseCase {
    fun execute(report: IncidentReport): List<ImpactProposal> {
        require(report.serviceCategory == IncidentServiceCategory.EMAIL) {
            "Email dependency proposals require an email incident"
        }
        val activityDescriptions = mapOf(
            "Customer communication" to "Outbound and inbound customer email may be unavailable.",
            "Sales" to "Email may be used to contact leads and maintain customer relationships.",
            "Quotations and order confirmations" to "Quotation and order confirmation delivery may depend on email.",
            "Procurement" to "Purchase requests or approvals may be sent by email.",
            "Supplier coordination" to "Supplier notifications and confirmations may use email.",
            "Internal communication" to "Staff may rely on email for internal coordination.",
            "Meetings and scheduling" to "Invitations and calendar updates may be delivered by email.",
            "Document delivery" to "Reports and documents may be distributed as email attachments or links.",
        )
        return activityDescriptions.map { (name, explanation) ->
            ImpactProposal(
                id = RecordId("impact-${name.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')}"),
                workspaceId = WorkspaceId(""),
                incidentId = null,
                functionName = name,
                processName = null,
                relationshipKind = ImpactRelationshipKind.DEPENDS_ON,
                explanation = explanation,
                verification = Verification.PROPOSED,
                status = ImpactProposalStatus.PROPOSED,
                editedName = null,
            )
        }
    }
}

class ReviewImpactProposalUseCase(private val repository: ImpactProposalRepository) {
    fun execute(
        workspaceId: WorkspaceId,
        proposalId: RecordId,
        status: ImpactProposalStatus,
        editedName: String? = null,
    ): ImpactProposal? {
        val existing = repository.find(workspaceId, proposalId) ?: return null
        require(status != ImpactProposalStatus.PROPOSED) { "A reviewed proposal must leave proposed status" }
        val updated = existing.copy(
            status = when {
                status == ImpactProposalStatus.REJECTED -> ImpactProposalStatus.REJECTED
                editedName != null -> ImpactProposalStatus.EDITED
                else -> status
            },
            editedName = editedName?.trim()?.takeIf(String::isNotBlank),
            verification = if (status == ImpactProposalStatus.CONFIRMED) {
                Verification.CONFIRMED
            } else if (status == ImpactProposalStatus.REJECTED) {
                Verification.UNKNOWN
            } else {
                existing.verification
            },
        )
        repository.saveProposal(updated)
        return updated
    }
}
