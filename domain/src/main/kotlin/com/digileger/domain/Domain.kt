package com.digileger.domain

@JvmInline value class RecordId(val value: String)
@JvmInline value class WorkspaceId(val value: String)
@JvmInline value class OperationId(val value: String)

enum class Provenance { HUMAN, USER, AI, IMPORTED, SYSTEM }
enum class Verification { CONFIRMED, PROPOSED, UNKNOWN, UNVERIFIED, STALE }
enum class Freshness { CURRENT, STALE, UNKNOWN, UNVERIFIED }
enum class RecordState { ACTIVE, SUPERSEDED, DELETED, PENDING_APPROVAL, APPROVED, REJECTED }
enum class ApprovalDecision { APPROVE, REJECT, DEFER }
enum class RecommendationStatus { PROPOSED, APPROVED, REJECTED, DEFERRED }
enum class ApprovalActorKind { HUMAN, AI, SYSTEM }
enum class FindingSeverity { LOW, MEDIUM, HIGH, CRITICAL, UNKNOWN }
enum class EvidenceStatus { CONFIRMED, UNVERIFIED, STALE, UNKNOWN, MISSING }
enum class SyncState { LOCAL_ONLY, PENDING, ACKNOWLEDGED, CONFLICT, FAILED }
enum class InferenceSource { ON_DEVICE, CLOUD, UNAVAILABLE }
enum class LedgerCategory(
    val storageKey: String,
    val label: String,
    val discoveryPrompt: String,
    val guided: Boolean = true,
) {
    SERVICE("service", "Service", "Which digital service supports this work?"),
    PROVIDER("provider", "Provider", "Who provides or supports this service?"),
    ASSET("asset", "Asset", "Which device, system, or information asset matters?"),
    PROCESS("process", "Process", "Which business process depends on digital services?"),
    DEPENDENCY("dependency", "Dependency", "What does this service or process depend on?"),
    READINESS("readiness", "Readiness", "What continuity or preparedness detail is known?"),
    OTHER("other", "Other", "Review this ledger record.", guided = false),
    ;

    companion object {
        fun fromStorageKey(value: String): LedgerCategory? =
            entries.firstOrNull { it.storageKey == value }
                ?: if (value == "continuity") READINESS else null
    }
}

data class LedgerRecord(val id: RecordId, val workspaceId: WorkspaceId, val provenance: Provenance, val verification: Verification, val freshness: Freshness, val state: RecordState)
data class Workspace(val id: WorkspaceId, val name: String)
data class LedgerEntry(
    val record: LedgerRecord,
    val category: LedgerCategory,
    val name: String,
    val notes: String = "",
    val relatedRecordIds: Set<RecordId> = emptySet(),
)
data class Service(val record: LedgerRecord, val name: String, val providerId: RecordId?)
data class Provider(val record: LedgerRecord, val name: String)
data class Asset(val record: LedgerRecord, val name: String)
data class BusinessProcess(val record: LedgerRecord, val name: String)
data class Dependency(val record: LedgerRecord, val sourceId: RecordId, val targetId: RecordId)
data class Responsibility(val record: LedgerRecord, val ownerId: RecordId?, val description: String)
data class Evidence(val id: RecordId, val workspaceId: WorkspaceId, val description: String, val provenance: Provenance)
data class Assessment(
    val id: RecordId,
    val workspaceId: WorkspaceId,
    val title: String,
    val createdAtMillis: Long,
    val incidentId: RecordId? = null,
)
data class Finding(
    val record: LedgerRecord,
    val evidenceIds: List<RecordId>,
    val title: String = "",
    val description: String = "",
    val severity: FindingSeverity = FindingSeverity.MEDIUM,
    val unknownData: List<String> = emptyList(),
    val linkedLedgerRecordIds: List<RecordId> = emptyList(),
    val evidenceStatuses: Map<RecordId, EvidenceStatus> = emptyMap(),
    val assessmentId: RecordId? = null,
)
data class Recommendation(
    val record: LedgerRecord,
    val findingIds: List<RecordId>,
    val decision: ApprovalDecision?,
    val title: String = "",
    val description: String = "",
    val status: RecommendationStatus = RecommendationStatus.PROPOSED,
    val assessmentId: RecordId? = null,
)
data class PreparednessPlan(val record: LedgerRecord, val title: String, val objective: String)
data class ContinuityRecord(val record: LedgerRecord, val lastSynchronizedAtMillis: Long?)
data class Approval(
    val id: RecordId,
    val workspaceId: WorkspaceId,
    val targetId: RecordId,
    val decision: ApprovalDecision,
    val actorId: RecordId,
    val actorKind: ApprovalActorKind = ApprovalActorKind.HUMAN,
    val createdAtMillis: Long = 0L,
)
data class ApprovalActor(val id: RecordId, val workspaceId: WorkspaceId, val kind: ApprovalActorKind)
data class PendingOperation(val operationId: OperationId, val workspaceId: WorkspaceId, val syncState: SyncState)
data class InferenceResult(
    val source: InferenceSource,
    val structuredPayload: String,
    val structuredResponse: StructuredAssessmentResponse? = null,
)

interface LedgerRepository { fun records(workspaceId: WorkspaceId): List<LedgerRecord> }
interface WorkspaceRepository {
    fun workspaces(): List<Workspace>
    fun find(workspaceId: WorkspaceId): Workspace?
    fun save(workspace: Workspace)
}
interface LedgerWorkflowRepository {
    fun entries(workspaceId: WorkspaceId): List<LedgerEntry>
    fun save(entry: LedgerEntry)
}
interface AssessmentRepository {
    fun assessments(workspaceId: WorkspaceId): List<Assessment>
    fun saveAssessment(assessment: Assessment)
    fun findings(workspaceId: WorkspaceId): List<Finding>
    fun saveFinding(finding: Finding)
}
interface RecommendationRepository {
    fun recommendations(workspaceId: WorkspaceId): List<Recommendation>
    fun find(workspaceId: WorkspaceId, recommendationId: RecordId): Recommendation?
    fun save(recommendation: Recommendation)
}
interface ApprovalRepository {
    fun approve(workspaceId: WorkspaceId, approval: Approval) {
        require(approval.workspaceId == workspaceId) { "Approval workspace does not match requested workspace" }
        require(approval.actorKind == ApprovalActorKind.HUMAN) { "Only a human can approve recommendations" }
    }

    fun recordDecision(workspaceId: WorkspaceId, approval: Approval, recommendation: Recommendation) {
        require(recommendation.record.workspaceId == workspaceId) {
            "Recommendation workspace does not match requested workspace"
        }
        require(approval.targetId == recommendation.record.id) {
            "Approval target does not match recommendation"
        }
        approve(workspaceId, approval)
        throw UnsupportedOperationException("Approval repository must persist decisions atomically")
    }

    fun approvals(workspaceId: WorkspaceId): List<Approval> = emptyList()
}
interface SynchronizationRepository {
    fun pending(workspaceId: WorkspaceId): List<PendingOperation>
    fun operationPayload(operationId: OperationId): String?
    fun acknowledge(workspaceId: WorkspaceId, operationId: OperationId)
    fun preserveConflict(workspaceId: WorkspaceId, operationId: OperationId, conflict: SyncConflict): Boolean
}
