package com.digileger.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DependencyImpactWorkflowTest {
    @Test
    fun emailOutageProducesEightInferredImpactsWithExplanations() {
        val proposals = EmailDependencyImpactUseCase().execute(
            IncidentReport(
                serviceCategory = IncidentServiceCategory.EMAIL,
                reportedFailure = "Email unavailable",
            ),
        )
        assertEquals(8, proposals.size)
        assertTrue(proposals.all { it.status == ImpactProposalStatus.PROPOSED })
        assertTrue(proposals.all { it.verification == Verification.PROPOSED })
        assertTrue(proposals.all { it.explanation.isNotBlank() })
        assertEquals(
            setOf(
                "Customer communication",
                "Sales",
                "Quotations and order confirmations",
                "Procurement",
                "Supplier coordination",
                "Internal communication",
                "Meetings and scheduling",
                "Document delivery",
            ),
            proposals.map { it.functionName }.toSet(),
        )
    }

    @Test
    fun relationshipReviewCannotConfirmCrossWorkspaceProposal() {
        val repository = InMemoryImpactRepository()
        val proposal = impactProposal("workspace-a", "impact-1")
        assertTrue(repository.save(proposal))
        val useCase = ReviewImpactProposalUseCase(repository)
        val rejected = useCase.execute(
            WorkspaceId("workspace-b"),
            proposal.id,
            ImpactProposalStatus.REJECTED,
        )
        assertTrue(rejected == null)
        assertEquals(ImpactProposalStatus.PROPOSED, repository.find(WorkspaceId("workspace-a"), proposal.id)?.status)
    }

    @Test
    fun relationshipReviewSupportsConfirmRejectAndEdit() {
        val repository = InMemoryImpactRepository()
        val useCase = ReviewImpactProposalUseCase(repository)
        val proposal = impactProposal("workspace-a", "impact-1")
        repository.save(proposal)

        assertEquals(
            ImpactProposalStatus.CONFIRMED,
            useCase.execute(
                WorkspaceId("workspace-a"),
                proposal.id,
                ImpactProposalStatus.CONFIRMED,
                null,
            )?.status,
        )
        val editable = impactProposal("workspace-a", "impact-2")
        repository.save(editable)
        assertEquals(
            ImpactProposalStatus.EDITED,
            useCase.execute(
                WorkspaceId("workspace-a"),
                editable.id,
                ImpactProposalStatus.CONFIRMED,
                "Corrected function",
            )?.status,
        )
        val rejectable = impactProposal("workspace-a", "impact-3")
        repository.save(rejectable)
        assertEquals(
            ImpactProposalStatus.REJECTED,
            useCase.execute(
                WorkspaceId("workspace-a"),
                rejectable.id,
                ImpactProposalStatus.REJECTED,
                "Not applicable",
            )?.status,
        )
    }

    private fun impactProposal(workspace: String, id: String) = ImpactProposal(
        id = RecordId(id),
        workspaceId = WorkspaceId(workspace),
        incidentId = RecordId("incident-1"),
        functionName = "Sales",
        processName = "Customer follow-up",
        relationshipKind = ImpactRelationshipKind.DEPENDS_ON,
        explanation = "Email is commonly used for sales follow-up.",
        verification = Verification.PROPOSED,
        status = ImpactProposalStatus.PROPOSED,
        editedName = null,
    )

    private class InMemoryImpactRepository : ImpactProposalRepository {
        private val rows = mutableMapOf<Pair<String, String>, ImpactProposal>()

        fun save(proposal: ImpactProposal): Boolean {
            rows[proposal.workspaceId.value to proposal.id.value] = proposal
            return true
        }

        override fun saveProposal(proposal: ImpactProposal) {
            save(proposal)
        }
        override fun find(workspaceId: WorkspaceId, proposalId: RecordId): ImpactProposal? =
            rows[workspaceId.value to proposalId.value]
        override fun proposals(workspaceId: WorkspaceId): List<ImpactProposal> =
            rows.filterKeys { it.first == workspaceId.value }.values.toList()
    }
}
