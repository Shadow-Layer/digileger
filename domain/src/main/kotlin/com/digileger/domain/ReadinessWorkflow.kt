package com.digileger.domain

enum class ReadinessStatus {
    UNIDENTIFIED, PROPOSED, PREPARING, APPROVED, READY, STALE,
    BLOCKED, ACTIVATED, UNDER_REVIEW,
}

data class ReadinessEvidence(
    val id: RecordId,
    val description: String,
    val verifiedAtMillis: Long?,
    val expiresAtMillis: Long?,
    val responsiblePerson: String?,
)

data class ContingencyReadiness(
    val id: RecordId,
    val workspaceId: WorkspaceId,
    val planId: RecordId,
    val status: ReadinessStatus,
    val prerequisites: List<String>,
    val satisfiedPrerequisites: List<String>,
    val preparationStatus: ContingencyTaskStatus,
    val verificationStatus: String,
    val evidence: List<ReadinessEvidence>,
    val verificationDateMillis: Long?,
    val reviewDueAtMillis: Long?,
    val responsiblePerson: String?,
    val outstandingRequirements: List<String>,
)

interface ReadinessRepository {
    fun save(readiness: ContingencyReadiness)
    fun find(workspaceId: WorkspaceId, readinessId: RecordId): ContingencyReadiness?
    fun readiness(workspaceId: WorkspaceId, planId: RecordId?): List<ContingencyReadiness>
}

object ReadinessDerivationUseCase {
    fun derive(readiness: ContingencyReadiness, nowMillis: Long): ReadinessStatus {
        if (readiness.status == ReadinessStatus.ACTIVATED ||
            readiness.status == ReadinessStatus.UNDER_REVIEW
        ) return readiness.status
        if (readiness.outstandingRequirements.isNotEmpty()) return ReadinessStatus.BLOCKED
        val unsatisfied = readiness.prerequisites.filterNot {
            it in readiness.satisfiedPrerequisites
        }
        if (unsatisfied.isNotEmpty()) return ReadinessStatus.BLOCKED
        if (readiness.verificationStatus != "VERIFIED") return ReadinessStatus.PREPARING
        val evidenceValid = readiness.evidence.isNotEmpty() &&
            readiness.evidence.all { evidence ->
                evidence.verifiedAtMillis != null &&
                    (evidence.expiresAtMillis == null || evidence.expiresAtMillis >= nowMillis)
            }
        if (!evidenceValid) return ReadinessStatus.STALE
        val reviewDue = readiness.reviewDueAtMillis
        if (reviewDue != null && reviewDue < nowMillis) return ReadinessStatus.STALE
        if (readiness.verificationDateMillis == null) return ReadinessStatus.PREPARING
        return ReadinessStatus.READY
    }
}
