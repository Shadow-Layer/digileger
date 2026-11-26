package com.digileger.app.feature.assessment

import com.digileger.domain.Approval
import com.digileger.domain.ApprovalActorKind
import com.digileger.domain.ApprovalDecision
import com.digileger.domain.ApprovalRepository
import com.digileger.domain.Assessment
import com.digileger.domain.AssessmentRepository
import com.digileger.domain.EvidenceStatus
import com.digileger.domain.Finding
import com.digileger.domain.LedgerEntry
import com.digileger.domain.LedgerWorkflowRepository
import com.digileger.domain.Recommendation
import com.digileger.domain.RecommendationRepository
import com.digileger.domain.RecommendationStatus
import com.digileger.domain.RecordId
import com.digileger.domain.WorkspaceId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.Executor

class AssessmentViewModelTest {
    private val workspaceId = WorkspaceId("workspace-a")
    private val directExecutor = Executor { command -> command.run() }

    @Test
    fun findingsKeepMissingEvidenceExplicitAndOnlyHumanApprovedRecommendationEntersDocument() {
        val store = MemoryAssessmentStore()
        val ledger = MemoryLedgerRepository()
        val viewModel = AssessmentViewModel(
            assessmentRepository = store,
            recommendationRepository = store,
            approvalRepository = store,
            ledgerRepository = ledger,
            approverAuthorizer = com.digileger.domain.ApproverAuthorizer { _, _ -> true },
            ioExecutor = directExecutor,
            uiExecutor = directExecutor,
            clock = { 123L },
        )

        viewModel.refresh(workspaceId)
        assertTrue(viewModel.createAssessment("Acme readiness"))
        val evidenceId = RecordId("missing-ledger-id")
        assertTrue(
            viewModel.createFinding(
                title = "Recovery ownership is unknown",
                description = "No owner has been confirmed.",
                evidenceIds = listOf(evidenceId),
                unknownData = listOf("Recovery owner has not been identified."),
            ),
        )
        val finding = viewModel.state.value.findings.single()
        assertEquals(EvidenceStatus.MISSING, finding.evidenceStatuses[evidenceId])
        assertEquals(listOf("Recovery owner has not been identified."), finding.unknownData)

        assertTrue(
            viewModel.createRecommendation(
                title = "Assign a recovery owner",
                description = "Name and document a responsible person.",
                findingIds = listOf(finding.record.id),
            ),
        )
        val recommendation = viewModel.state.value.recommendations.single()
        assertEquals(RecommendationStatus.PROPOSED, recommendation.status)
        assertFalse(viewModel.generateDocument().contains(recommendation.title))

        assertTrue(viewModel.reviewRecommendation(recommendation.record.id, ApprovalDecision.APPROVE))
        val document = viewModel.generateDocument()

        assertEquals(RecommendationStatus.APPROVED, viewModel.state.value.recommendations.single().status)
        assertTrue(document.contains(recommendation.title))
        assertTrue(document.contains("missing-ledger-id · MISSING"))
        assertTrue(document.contains("Recovery owner has not been identified."))
        assertEquals(ApprovalActorKind.HUMAN, store.approvals.single().actorKind)
    }
}

private class MemoryAssessmentStore :
    AssessmentRepository,
    RecommendationRepository,
    ApprovalRepository {
    private val savedAssessments = mutableListOf<Assessment>()
    private val savedFindings = mutableListOf<Finding>()
    private val savedRecommendations = mutableListOf<Recommendation>()
    val approvals = mutableListOf<Approval>()

    override fun assessments(workspaceId: WorkspaceId): List<Assessment> =
        savedAssessments.filter { it.workspaceId == workspaceId }

    override fun saveAssessment(assessment: Assessment) {
        savedAssessments.removeAll { it.id == assessment.id && it.workspaceId == assessment.workspaceId }
        savedAssessments += assessment
    }

    override fun findings(workspaceId: WorkspaceId): List<Finding> =
        savedFindings.filter { it.record.workspaceId == workspaceId }

    override fun saveFinding(finding: Finding) {
        savedFindings.removeAll { it.record.id == finding.record.id }
        savedFindings += finding
    }

    override fun recommendations(workspaceId: WorkspaceId): List<Recommendation> =
        savedRecommendations.filter { it.record.workspaceId == workspaceId }

    override fun find(workspaceId: WorkspaceId, recommendationId: RecordId): Recommendation? =
        savedRecommendations.firstOrNull {
            it.record.workspaceId == workspaceId && it.record.id == recommendationId
        }

    override fun save(recommendation: Recommendation) {
        savedRecommendations.removeAll { it.record.id == recommendation.record.id }
        savedRecommendations += recommendation
    }

    override fun approve(workspaceId: WorkspaceId, approval: Approval) {
        super<ApprovalRepository>.approve(workspaceId, approval)
        approvals += approval
    }

    override fun recordDecision(
        workspaceId: WorkspaceId,
        approval: Approval,
        recommendation: Recommendation,
    ) {
        approve(workspaceId, approval)
        save(recommendation)
    }

    override fun approvals(workspaceId: WorkspaceId): List<Approval> =
        approvals.filter { it.workspaceId == workspaceId }
}

private class MemoryLedgerRepository : LedgerWorkflowRepository {
    private val saved = mutableListOf<LedgerEntry>()
    override fun entries(workspaceId: WorkspaceId): List<LedgerEntry> =
        saved.filter { it.record.workspaceId == workspaceId }

    override fun save(entry: LedgerEntry) {
        saved += entry
    }
}
