package com.digileger.app.data.local

import com.digileger.domain.Approval
import com.digileger.domain.ApprovalActorKind
import com.digileger.domain.ApprovalDecision
import com.digileger.domain.ApprovalRepository
import com.digileger.domain.Assessment
import com.digileger.domain.AssessmentRepository
import com.digileger.domain.EvidenceStatus
import com.digileger.domain.Finding
import com.digileger.domain.LedgerRecord
import com.digileger.domain.Recommendation
import com.digileger.domain.RecommendationRepository
import com.digileger.domain.RecommendationStatus
import com.digileger.domain.RecordId
import com.digileger.domain.RecordState
import com.digileger.domain.WorkspaceId
import java.nio.charset.StandardCharsets
import java.util.Base64

class RoomAssessmentRepository(private val database: LocalDatabase) : AssessmentRepository {
    override fun assessments(workspaceId: WorkspaceId): List<Assessment> =
        database.assessmentDao().assessments(workspaceId.value).map { entity ->
            val incidentId = database.assessmentDao()
                .incidentLink(workspaceId.value, entity.id)
                ?.incidentId
                ?.let(::RecordId)
            Assessment(
                id = RecordId(entity.id),
                workspaceId = WorkspaceId(entity.workspaceId),
                title = entity.title,
                createdAtMillis = entity.createdAtMillis,
                incidentId = incidentId,
            )
        }

    override fun saveAssessment(assessment: Assessment) {
        require(assessment.id.value.isNotBlank()) { "Assessment identifier is required" }
        require(assessment.workspaceId.value.isNotBlank()) { "Assessment workspace is required" }
        require(assessment.title.isNotBlank()) { "Assessment title is required" }
        database.runInTransaction {
            val workspaceId = assessment.workspaceId.value
            val incidentId = assessment.incidentId?.value
            if (incidentId != null) {
                require(database.incidentDao().find(workspaceId, incidentId) != null) {
                    "Assessment incident must belong to this workspace"
                }
                val existingLink = database.assessmentDao().incidentLink(workspaceId, assessment.id.value)
                require(existingLink == null || existingLink.incidentId == incidentId) {
                    "Assessment is already linked to a different incident"
                }
            }

            database.assessmentDao().upsert(
                AssessmentEntity(
                    id = assessment.id.value,
                    workspaceId = workspaceId,
                    title = assessment.title.trim(),
                    createdAtMillis = assessment.createdAtMillis,
                ),
            )
            if (incidentId != null && database.assessmentDao().incidentLink(workspaceId, assessment.id.value) == null) {
                database.assessmentDao().insertIncidentLink(
                    IncidentAssessmentLinkEntity(
                        workspaceId = workspaceId,
                        assessmentId = assessment.id.value,
                        incidentId = incidentId,
                    ),
                )
            }
        }
    }

    override fun findings(workspaceId: WorkspaceId): List<Finding> =
        database.assessmentDao().findings(workspaceId.value).map(AssessmentFindingEntity::toDomain)

    override fun saveFinding(finding: Finding) {
        require(finding.record.workspaceId.value.isNotBlank()) { "Finding workspace is required" }
        require(finding.record.id.value.isNotBlank()) { "Finding identifier is required" }
        require(finding.title.isNotBlank()) { "Finding title is required" }
        database.assessmentDao().upsert(finding.toEntity())
    }
}

class RoomRecommendationRepository(
    private val database: LocalDatabase,
) : RecommendationRepository, ApprovalRepository {
    override fun recommendations(workspaceId: WorkspaceId): List<Recommendation> =
        database.recommendationDao().recommendations(workspaceId.value).map(RecommendationEntity::toDomain)

    override fun find(workspaceId: WorkspaceId, recommendationId: RecordId): Recommendation? =
        database.recommendationDao().find(workspaceId.value, recommendationId.value)
            ?.toDomain()

    override fun save(recommendation: Recommendation) {
        require(recommendation.record.workspaceId.value.isNotBlank()) { "Recommendation workspace is required" }
        require(recommendation.record.id.value.isNotBlank()) { "Recommendation identifier is required" }
        require(recommendation.title.isNotBlank()) { "Recommendation title is required" }
        require(
            recommendation.status == RecommendationStatus.PROPOSED &&
                recommendation.decision == null &&
                recommendation.record.state == RecordState.PENDING_APPROVAL,
        ) { "Only proposed recommendations can be created" }
        val assessmentId = recommendation.assessmentId?.value
        database.runInTransaction {
            recommendation.findingIds.forEach { findingId ->
                val finding = database.assessmentDao().findFinding(
                    recommendation.record.workspaceId.value,
                    findingId.value,
                ) ?: throw IllegalArgumentException("Recommendation findings must belong to this workspace")
                if (assessmentId != null) {
                    require(finding.assessmentId == assessmentId) {
                        "Recommendation findings must belong to this assessment"
                    }
                }
            }
            val inserted = database.recommendationDao().insertIfNew(recommendation.toEntity())
            check(inserted != -1L) { "Recommendation already exists; use the review workflow to change it" }
        }
    }

    override fun approve(workspaceId: WorkspaceId, approval: Approval) {
        super<ApprovalRepository>.approve(workspaceId, approval)
        require(approval.actorKind == ApprovalActorKind.HUMAN) { "Only a human can approve recommendations" }
    }

    override fun recordDecision(
        workspaceId: WorkspaceId,
        approval: Approval,
        recommendation: Recommendation,
    ) {
        approve(workspaceId, approval)
        require(recommendation.record.workspaceId == workspaceId) {
            "Recommendation workspace does not match approval workspace"
        }
        require(approval.targetId == recommendation.record.id) {
            "Approval target does not match recommendation"
        }
        require(approval.decision == recommendation.decision) {
            "Approval decision does not match recommendation decision"
        }
        val nextStatus = statusFor(approval.decision)
        val nextState = stateFor(nextStatus)
        require(recommendation.status == nextStatus && recommendation.record.state == nextState) {
            "Recommendation status does not match its approval decision"
        }

        database.runInTransaction {
            val current = database.recommendationDao().find(workspaceId.value, approval.targetId.value)
                ?: throw IllegalArgumentException("Recommendation not found in this workspace")
            require(
                current.status == RecommendationStatus.PROPOSED ||
                    current.status == RecommendationStatus.DEFERRED,
            ) { "Only proposed or deferred recommendations can be reviewed" }

            val updated = database.recommendationDao().updateDecision(
                workspaceId = workspaceId.value,
                id = approval.targetId.value,
                decision = approval.decision,
                status = nextStatus,
                recordState = nextState,
            )
            check(updated == 1) { "Recommendation changed before approval was recorded" }
            val inserted = database.recommendationDao().insertApprovalIfNew(approval.toEntity())
            check(inserted != -1L) { "Approval identifier already exists" }
        }
    }

    override fun approvals(workspaceId: WorkspaceId): List<Approval> =
        database.recommendationDao().approvals(workspaceId.value).map(ApprovalEntity::toDomain)
}

private object AssessmentPayload {
    private const val VERSION = "digileger-assessment-v1"

    fun encodeIds(values: List<RecordId>): String = encode(values.map(RecordId::value))

    fun decodeIds(payload: String): List<RecordId> = decode(payload).map(::RecordId)

    fun encodeStrings(values: List<String>): String = encode(values)

    fun decodeStrings(payload: String): List<String> = decode(payload)

    fun encodeEvidenceStatuses(values: Map<RecordId, EvidenceStatus>): String = buildString {
        appendLine(VERSION)
        values.entries.sortedBy { it.key.value }.forEach { (id, status) ->
            appendLine("${encodeValue(id.value)}:${status.name}")
        }
    }

    fun decodeEvidenceStatuses(payload: String): Map<RecordId, EvidenceStatus> =
        payload.lineSequence()
            .drop(1)
            .filter(String::isNotBlank)
            .mapNotNull { line ->
                val separator = line.indexOf(':')
                if (separator <= 0) return@mapNotNull null
                val id = decodeValue(line.substring(0, separator))
                val status = runCatching { EvidenceStatus.valueOf(line.substring(separator + 1)) }.getOrNull()
                    ?: return@mapNotNull null
                RecordId(id) to status
            }
            .toMap()

    private fun encode(values: List<String>): String = buildString {
        appendLine(VERSION)
        values.forEach { appendLine(encodeValue(it)) }
    }

    private fun decode(payload: String): List<String> {
        val lines = payload.lines()
        if (lines.firstOrNull() != VERSION) return emptyList()
        return lines.drop(1).filter(String::isNotEmpty).map(::decodeValue)
    }

    private fun encodeValue(value: String): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(value.toByteArray(StandardCharsets.UTF_8))

    private fun decodeValue(value: String): String =
        String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8)
}

private fun Finding.toEntity() = AssessmentFindingEntity(
    id = record.id.value,
    workspaceId = record.workspaceId.value,
    assessmentId = assessmentId?.value,
    provenance = record.provenance,
    verification = record.verification,
    freshness = record.freshness,
    state = record.state,
    title = title.trim(),
    description = description,
    severity = severity,
    evidenceIds = AssessmentPayload.encodeIds(evidenceIds),
    evidenceStatuses = AssessmentPayload.encodeEvidenceStatuses(evidenceStatuses),
    unknownData = AssessmentPayload.encodeStrings(unknownData),
    linkedLedgerRecordIds = AssessmentPayload.encodeIds(linkedLedgerRecordIds),
)

private fun AssessmentFindingEntity.toDomain() = Finding(
    record = LedgerRecord(
        id = RecordId(id),
        workspaceId = WorkspaceId(workspaceId),
        provenance = provenance,
        verification = verification,
        freshness = freshness,
        state = state,
    ),
    evidenceIds = AssessmentPayload.decodeIds(evidenceIds),
    title = title,
    description = description,
    severity = severity,
    unknownData = AssessmentPayload.decodeStrings(unknownData),
    linkedLedgerRecordIds = AssessmentPayload.decodeIds(linkedLedgerRecordIds),
    evidenceStatuses = AssessmentPayload.decodeEvidenceStatuses(evidenceStatuses),
    assessmentId = assessmentId?.let(::RecordId),
)

private fun Recommendation.toEntity() = RecommendationEntity(
    id = record.id.value,
    workspaceId = record.workspaceId.value,
    assessmentId = assessmentId?.value,
    provenance = record.provenance,
    verification = record.verification,
    freshness = record.freshness,
    recordState = record.state,
    title = title.trim(),
    description = description,
    findingIds = AssessmentPayload.encodeIds(findingIds),
    decision = decision,
    status = status,
)

private fun RecommendationEntity.toDomain() = Recommendation(
    record = LedgerRecord(
        id = RecordId(id),
        workspaceId = WorkspaceId(workspaceId),
        provenance = provenance,
        verification = verification,
        freshness = freshness,
        state = recordState,
    ),
    findingIds = AssessmentPayload.decodeIds(findingIds),
    decision = decision,
    title = title,
    description = description,
    status = status,
    assessmentId = assessmentId?.let(::RecordId),
)

private fun Approval.toEntity() = ApprovalEntity(
    id = id.value,
    workspaceId = workspaceId.value,
    targetId = targetId.value,
    decision = decision,
    actorId = actorId.value,
    actorKind = actorKind,
    createdAtMillis = createdAtMillis,
)

private fun ApprovalEntity.toDomain() = Approval(
    id = RecordId(id),
    workspaceId = WorkspaceId(workspaceId),
    targetId = RecordId(targetId),
    decision = decision,
    actorId = RecordId(actorId),
    actorKind = actorKind,
    createdAtMillis = createdAtMillis,
)

private fun statusFor(decision: ApprovalDecision) = when (decision) {
    ApprovalDecision.APPROVE -> RecommendationStatus.APPROVED
    ApprovalDecision.REJECT -> RecommendationStatus.REJECTED
    ApprovalDecision.DEFER -> RecommendationStatus.DEFERRED
}

private fun stateFor(status: RecommendationStatus) = when (status) {
    RecommendationStatus.APPROVED -> RecordState.APPROVED
    RecommendationStatus.REJECTED -> RecordState.REJECTED
    RecommendationStatus.PROPOSED, RecommendationStatus.DEFERRED -> RecordState.PENDING_APPROVAL
}
