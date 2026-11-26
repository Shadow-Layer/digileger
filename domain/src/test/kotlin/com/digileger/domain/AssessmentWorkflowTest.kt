package com.digileger.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AssessmentWorkflowTest {
    private val workspaceId = WorkspaceId("workspace-a")

    @Test
    fun humanCanApproveRejectOrDeferAProposedRecommendation() {
        listOf(
            ApprovalDecision.APPROVE to RecommendationStatus.APPROVED,
            ApprovalDecision.REJECT to RecommendationStatus.REJECTED,
            ApprovalDecision.DEFER to RecommendationStatus.DEFERRED,
        ).forEachIndexed { index, (decision, expectedStatus) ->
            val recommendation = recommendation("recommendation-$index")
            val repository = InMemoryAssessmentRepository(recommendation)
            val approvalRepository = InMemoryApprovalRepository(repository)
            val useCase = reviewUseCase(repository, approvalRepository)

            val reviewed = useCase.execute(
                workspaceId = workspaceId,
                recommendationId = recommendation.record.id,
                actor = humanApprover(),
                decision = decision,
            )

            assertEquals(expectedStatus, reviewed.status)
            assertEquals(decision, reviewed.decision)
            assertEquals(1, approvalRepository.approvals.size)
            assertEquals(RecordId("human-1"), approvalRepository.approvals.single().actorId)
        }
    }

    @Test
    fun deferredRecommendationMayLaterBeApprovedButTerminalDecisionCannotChange() {
        val recommendation = recommendation("recommendation-1", RecommendationStatus.DEFERRED)
        val repository = InMemoryAssessmentRepository(recommendation)
        val useCase = reviewUseCase(repository, InMemoryApprovalRepository(repository))

        assertEquals(
            RecommendationStatus.APPROVED,
            useCase.execute(
                workspaceId,
                recommendation.record.id,
                humanApprover(),
                ApprovalDecision.APPROVE,
            ).status,
        )

        val approved = repository.find(workspaceId, recommendation.record.id)!!
        assertRejected {
            useCase.execute(
                workspaceId,
                approved.record.id,
                humanApprover(),
                ApprovalDecision.REJECT,
            )
        }
    }

    @Test
    fun reviewRejectsRecommendationOutsideRequestedWorkspace() {
        val recommendation = recommendation("recommendation-1", workspaceId = WorkspaceId("workspace-b"))
        val repository = InMemoryAssessmentRepository(recommendation)

        assertRejected {
            reviewUseCase(repository, InMemoryApprovalRepository(repository)).execute(
                workspaceId,
                recommendation.record.id,
                humanApprover(),
                ApprovalDecision.APPROVE,
            )
        }
    }

    @Test
    fun reviewRejectsActorFromAnotherWorkspace() {
        val recommendation = recommendation("recommendation-1")
        val repository = InMemoryAssessmentRepository(recommendation)

        assertRejected {
            reviewUseCase(
                repository,
                InMemoryApprovalRepository(repository),
            ).execute(
                workspaceId,
                recommendation.record.id,
                humanApprover(workspaceId = WorkspaceId("workspace-b")),
                ApprovalDecision.APPROVE,
            )
        }
    }

    @Test
    fun reviewRejectsActorWithoutWorkspaceApprovalAuthority() {
        val recommendation = recommendation("recommendation-1")
        val repository = InMemoryAssessmentRepository(recommendation)
        val useCase = ReviewRecommendationUseCase(
            recommendationRepository = repository,
            approvalRepository = InMemoryApprovalRepository(repository),
            approverAuthorizer = ApproverAuthorizer { _, _ -> false },
        )

        assertRejected {
            useCase.execute(
                workspaceId,
                recommendation.record.id,
                humanApprover(),
                ApprovalDecision.APPROVE,
            )
        }
    }

    @Test
    fun aiActorCannotApproveEvenWhenAuthorizerAllowsTheActor() {
        val recommendation = recommendation("recommendation-1")
        val repository = InMemoryAssessmentRepository(recommendation)
        val useCase = ReviewRecommendationUseCase(
            recommendationRepository = repository,
            approvalRepository = InMemoryApprovalRepository(repository),
            approverAuthorizer = ApproverAuthorizer { _, _ -> true },
        )

        assertRejected {
            useCase.execute(
                workspaceId,
                recommendation.record.id,
                ApprovalActor(
                    id = RecordId("ai-1"),
                    workspaceId = workspaceId,
                    kind = ApprovalActorKind.AI,
                ),
                ApprovalDecision.APPROVE,
            )
        }
    }

    @Test
    fun approvalRepositoryMustPersistBothDecisionAndRecommendation() {
        val recommendation = recommendation("recommendation-1", RecommendationStatus.APPROVED)
        val approval = Approval(
            id = RecordId("approval-1"),
            workspaceId = workspaceId,
            targetId = recommendation.record.id,
            decision = ApprovalDecision.APPROVE,
            actorId = RecordId("human-1"),
        )

        try {
            object : ApprovalRepository {}.recordDecision(workspaceId, approval, recommendation)
            throw AssertionError("A repository without atomic decision persistence must not report success")
        } catch (_: UnsupportedOperationException) {
            Unit
        }
    }

    @Test
    fun generatedDocumentContainsApprovedRecommendationsOnly() {
        val approved = recommendation("approved", RecommendationStatus.APPROVED)
        val proposed = recommendation("proposed", RecommendationStatus.PROPOSED)
        val deferred = recommendation("deferred", RecommendationStatus.DEFERRED)
        val rejected = recommendation("rejected", RecommendationStatus.REJECTED)
        val approval = Approval(
            id = RecordId("approval-approved"),
            workspaceId = workspaceId,
            targetId = approved.record.id,
            decision = ApprovalDecision.APPROVE,
            actorId = RecordId("human-1"),
        )

        val document = ImplementationDocumentGenerator.generate(
            title = "Acme implementation plan",
            recommendations = listOf(approved, proposed, deferred, rejected),
            findings = emptyList(),
            approvals = listOf(approval),
        )

        assertTrue(document.contains("approved"))
        assertFalse(document.contains("proposed"))
        assertFalse(document.contains("deferred"))
        assertFalse(document.contains("rejected"))
    }

    @Test
    fun generatedDocumentRequiresMatchingHumanApprovalHistory() {
        val unaudited = recommendation("unaudited", RecommendationStatus.APPROVED)
        val audited = recommendation("audited", RecommendationStatus.APPROVED)
        val approval = Approval(
            id = RecordId("approval-audited"),
            workspaceId = workspaceId,
            targetId = audited.record.id,
            decision = ApprovalDecision.APPROVE,
            actorId = RecordId("human-1"),
            actorKind = ApprovalActorKind.HUMAN,
        )

        val document = ImplementationDocumentGenerator.generate(
            title = "Acme implementation plan",
            recommendations = listOf(unaudited, audited),
            findings = emptyList(),
            approvals = listOf(approval),
        )

        assertFalse(document.contains("unaudited"))
        assertTrue(document.contains("audited"))
    }

    @Test
    fun missingEvidenceAndUnknownInformationRemainExplicitInGeneratedDocument() {
        val missingEvidenceId = RecordId("ledger-evidence-not-found")
        val finding = Finding(
            record = findingRecord("finding-1"),
            evidenceIds = listOf(missingEvidenceId),
            title = "Recovery ownership is unknown",
            description = "No owner was confirmed.",
            severity = FindingSeverity.UNKNOWN,
            unknownData = listOf("Recovery owner has not been identified."),
            linkedLedgerRecordIds = listOf(RecordId("ledger-service-1")),
            evidenceStatuses = mapOf(missingEvidenceId to EvidenceStatus.MISSING),
        )
        val approved = recommendation(
            id = "recommendation-1",
            status = RecommendationStatus.APPROVED,
            findingIds = listOf(finding.record.id),
        )

        val document = ImplementationDocumentGenerator.generate(
            title = "Acme plan",
            recommendations = listOf(approved),
            findings = listOf(finding),
            approvals = listOf(
                Approval(
                    id = RecordId("approval-1"),
                    workspaceId = workspaceId,
                    targetId = approved.record.id,
                    decision = ApprovalDecision.APPROVE,
                    actorId = RecordId("human-1"),
                ),
            ),
        )

        assertTrue(document.contains("ledger-evidence-not-found"))
        assertTrue(document.contains("MISSING"))
        assertTrue(document.contains("Recovery owner has not been identified."))
        assertTrue(document.contains("ledger-service-1"))
        assertTrue(document.contains("UNKNOWN"))
    }

    private fun reviewUseCase(
        repository: InMemoryAssessmentRepository,
        approvals: InMemoryApprovalRepository,
    ) = ReviewRecommendationUseCase(
        recommendationRepository = repository,
        approvalRepository = approvals,
        approverAuthorizer = ApproverAuthorizer { _, _ -> true },
        idGenerator = { RecordId("approval-1") },
        clock = { 123L },
    )

    private fun recommendation(
        id: String,
        status: RecommendationStatus = RecommendationStatus.PROPOSED,
        workspaceId: WorkspaceId = this.workspaceId,
        findingIds: List<RecordId> = emptyList(),
    ) = Recommendation(
        record = LedgerRecord(
            id = RecordId(id),
            workspaceId = workspaceId,
            provenance = Provenance.AI,
            verification = Verification.PROPOSED,
            freshness = Freshness.CURRENT,
            state = when (status) {
                RecommendationStatus.PROPOSED, RecommendationStatus.DEFERRED -> RecordState.PENDING_APPROVAL
                RecommendationStatus.APPROVED -> RecordState.APPROVED
                RecommendationStatus.REJECTED -> RecordState.REJECTED
            },
        ),
        findingIds = findingIds,
        decision = when (status) {
            RecommendationStatus.PROPOSED -> null
            RecommendationStatus.APPROVED -> ApprovalDecision.APPROVE
            RecommendationStatus.REJECTED -> ApprovalDecision.REJECT
            RecommendationStatus.DEFERRED -> ApprovalDecision.DEFER
        },
        title = "Recommendation $id",
        description = "Improve recovery readiness",
        status = status,
    )

    private fun findingRecord(id: String) = LedgerRecord(
        id = RecordId(id),
        workspaceId = workspaceId,
        provenance = Provenance.HUMAN,
        verification = Verification.PROPOSED,
        freshness = Freshness.UNKNOWN,
        state = RecordState.PENDING_APPROVAL,
    )

    private fun humanApprover(workspaceId: WorkspaceId = this.workspaceId) = ApprovalActor(
        id = RecordId("human-1"),
        workspaceId = workspaceId,
        kind = ApprovalActorKind.HUMAN,
    )

    private fun assertRejected(block: () -> Unit) {
        try {
            block()
            throw AssertionError("Invalid recommendation review should be rejected")
        } catch (_: IllegalArgumentException) {
            Unit
        }
    }
}

private class InMemoryAssessmentRepository(
    recommendation: Recommendation,
) : RecommendationRepository {
    private val recommendations = mutableMapOf(recommendation.record.id to recommendation)

    override fun recommendations(workspaceId: WorkspaceId): List<Recommendation> =
        recommendations.values.filter { it.record.workspaceId == workspaceId }

    override fun find(workspaceId: WorkspaceId, recommendationId: RecordId): Recommendation? =
        recommendations[recommendationId]?.takeIf { it.record.workspaceId == workspaceId }

    override fun save(recommendation: Recommendation) {
        recommendations[recommendation.record.id] = recommendation
    }
}

private class InMemoryApprovalRepository(
    private val recommendationRepository: RecommendationRepository,
) : ApprovalRepository {
    val approvals = mutableListOf<Approval>()

    override fun approve(workspaceId: WorkspaceId, approval: Approval) {
        super.approve(workspaceId, approval)
        approvals += approval
    }

    override fun recordDecision(
        workspaceId: WorkspaceId,
        approval: Approval,
        recommendation: Recommendation,
    ) {
        approve(workspaceId, approval)
        recommendationRepository.save(recommendation)
    }
}
