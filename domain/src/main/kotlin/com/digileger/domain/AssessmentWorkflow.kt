package com.digileger.domain

import java.util.UUID

fun interface ApproverAuthorizer {
    fun isAuthorized(actor: ApprovalActor, workspaceId: WorkspaceId): Boolean
}

class ReviewRecommendationUseCase(
    private val recommendationRepository: RecommendationRepository,
    private val approvalRepository: ApprovalRepository,
    private val approverAuthorizer: ApproverAuthorizer,
    private val idGenerator: () -> RecordId = { RecordId(UUID.randomUUID().toString()) },
    private val clock: () -> Long = System::currentTimeMillis,
) {
    fun execute(
        workspaceId: WorkspaceId,
        recommendationId: RecordId,
        actor: ApprovalActor,
        decision: ApprovalDecision,
    ): Recommendation {
        require(workspaceId.value.isNotBlank()) { "Workspace is required" }
        require(actor.id.value.isNotBlank()) { "Actor is required" }
        require(actor.workspaceId == workspaceId) { "Actor does not belong to this workspace" }
        require(actor.kind == ApprovalActorKind.HUMAN) { "Only a human can review recommendations" }
        require(approverAuthorizer.isAuthorized(actor, workspaceId)) {
            "Actor is not authorized to review recommendations in this workspace"
        }

        val current = recommendationRepository.find(workspaceId, recommendationId)
            ?: throw IllegalArgumentException("Recommendation not found in this workspace")
        require(current.record.workspaceId == workspaceId) {
            "Recommendation does not belong to this workspace"
        }
        require(current.status == RecommendationStatus.PROPOSED ||
            current.status == RecommendationStatus.DEFERRED
        ) { "Only proposed or deferred recommendations can be reviewed" }

        val nextStatus = when (decision) {
            ApprovalDecision.APPROVE -> RecommendationStatus.APPROVED
            ApprovalDecision.REJECT -> RecommendationStatus.REJECTED
            ApprovalDecision.DEFER -> RecommendationStatus.DEFERRED
        }
        val nextRecordState = when (nextStatus) {
            RecommendationStatus.APPROVED -> RecordState.APPROVED
            RecommendationStatus.REJECTED -> RecordState.REJECTED
            RecommendationStatus.PROPOSED, RecommendationStatus.DEFERRED -> RecordState.PENDING_APPROVAL
        }
        val updated = current.copy(
            record = current.record.copy(state = nextRecordState),
            decision = decision,
            status = nextStatus,
        )
        val approval = Approval(
            id = idGenerator().also { require(it.value.isNotBlank()) { "Approval identifier is required" } },
            workspaceId = workspaceId,
            targetId = recommendationId,
            decision = decision,
            actorId = actor.id,
            actorKind = actor.kind,
            createdAtMillis = clock(),
        )
        approvalRepository.recordDecision(workspaceId, approval, updated)
        return updated
    }
}

object ImplementationDocumentGenerator {
    fun generate(
        title: String,
        recommendations: List<Recommendation>,
        findings: List<Finding>,
        approvals: List<Approval>,
    ): String = buildString {
        appendLine(title.trim().ifBlank { "Implementation plan" })
        appendLine()

        val approved = recommendations
            .filter {
                it.status == RecommendationStatus.APPROVED &&
                    it.decision == ApprovalDecision.APPROVE &&
                    it.record.state == RecordState.APPROVED &&
                    approvals.any { approval ->
                        approval.workspaceId == it.record.workspaceId &&
                            approval.targetId == it.record.id &&
                            approval.decision == it.decision &&
                            approval.actorKind == ApprovalActorKind.HUMAN
                    }
            }
            .sortedBy { it.record.id.value }
        if (approved.isEmpty()) {
            appendLine("No approved recommendations are available.")
            return@buildString
        }

        appendLine("Approved recommendations")
        val approvedFindingIds = approved.flatMapTo(mutableSetOf()) { it.findingIds }
        val linkedFindings = findings
            .filter { it.record.id in approvedFindingIds }
            .sortedBy { it.record.id.value }
            .associateBy { it.record.id }

        approved.forEachIndexed { index, recommendation ->
            appendLine()
            appendLine("${index + 1}. ${recommendation.title.ifBlank { recommendation.record.id.value }}")
            if (recommendation.description.isNotBlank()) appendLine(recommendation.description)
            if (recommendation.findingIds.isNotEmpty()) {
                appendLine("Finding references: ${recommendation.findingIds.sortedBy(RecordId::value).joinToString { it.value }}")
            }

            recommendation.findingIds.mapNotNull(linkedFindings::get).forEach { finding ->
                appendLine("Finding: ${finding.title.ifBlank { finding.record.id.value }} · ${finding.severity.name}")
                if (finding.description.isNotBlank()) appendLine(finding.description)
                if (finding.linkedLedgerRecordIds.isNotEmpty()) {
                    appendLine(
                        "Ledger references: " +
                            finding.linkedLedgerRecordIds.sortedBy(RecordId::value).joinToString { it.value },
                    )
                }
                if (finding.evidenceIds.isNotEmpty()) {
                    appendLine("Evidence references:")
                    finding.evidenceIds.sortedBy(RecordId::value).forEach { evidenceId ->
                        val status = finding.evidenceStatuses[evidenceId] ?: EvidenceStatus.UNKNOWN
                        appendLine("- ${evidenceId.value} · $status")
                    }
                }
                if (finding.unknownData.isNotEmpty()) {
                    appendLine("Unknown or unverified information:")
                    finding.unknownData.forEach { appendLine("- $it") }
                }
            }
        }
    }.trimEnd()
}
