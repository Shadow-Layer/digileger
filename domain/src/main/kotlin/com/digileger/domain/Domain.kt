package com.digileger.domain

@JvmInline value class RecordId(val value: String)
@JvmInline value class WorkspaceId(val value: String)
@JvmInline value class OperationId(val value: String)

enum class Provenance { HUMAN, USER, AI, IMPORTED, SYSTEM }
enum class Verification { CONFIRMED, PROPOSED, UNKNOWN, UNVERIFIED, STALE }
enum class Freshness { CURRENT, STALE, UNKNOWN, UNVERIFIED }
enum class RecordState { ACTIVE, SUPERSEDED, DELETED, PENDING_APPROVAL, APPROVED, REJECTED }
enum class ApprovalDecision { APPROVE, REJECT, DEFER }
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
data class Finding(val record: LedgerRecord, val evidenceIds: List<RecordId>)
data class Recommendation(val record: LedgerRecord, val findingIds: List<RecordId>, val decision: ApprovalDecision?)
data class PreparednessPlan(val record: LedgerRecord, val title: String, val objective: String)
data class ContinuityRecord(val record: LedgerRecord, val lastSynchronizedAtMillis: Long?)
data class Approval(val id: RecordId, val workspaceId: WorkspaceId, val targetId: RecordId, val decision: ApprovalDecision, val actorId: RecordId)
data class PendingOperation(val operationId: OperationId, val workspaceId: WorkspaceId, val syncState: SyncState)
data class InferenceResult(val source: InferenceSource, val structuredPayload: String)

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
interface AssessmentRepository { fun findings(workspaceId: WorkspaceId): List<Finding> }
interface ApprovalRepository {
    fun approve(workspaceId: WorkspaceId, approval: Approval) {
        require(approval.workspaceId == workspaceId) { "Approval workspace does not match requested workspace" }
    }
}
interface SynchronizationRepository {
    fun pending(workspaceId: WorkspaceId): List<PendingOperation>
    fun acknowledge(workspaceId: WorkspaceId, operationId: OperationId)
}
