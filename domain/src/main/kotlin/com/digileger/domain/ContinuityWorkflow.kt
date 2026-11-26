package com.digileger.domain

const val DEFAULT_RESERVE_FRESHNESS_WINDOW_MILLIS = 7L * 24 * 60 * 60 * 1_000

data class ContinuityProcedure(
    val record: ContinuityRecord,
    val instructions: String,
)

data class ApprovedContinuityRecord(
    val record: LedgerRecord,
    val kind: String,
    val payload: String,
)

data class ContinuityUpdate(
    val operationId: OperationId,
    val workspaceId: WorkspaceId,
    val recordId: RecordId,
    val note: String,
    val recordedAtMillis: Long,
)

data class ContinuityActivation(
    val workspaceId: WorkspaceId,
    val activatedAtMillis: Long,
    val isOffline: Boolean,
    val reserveFreshness: Freshness,
    val procedures: List<ContinuityProcedure>,
    val records: List<ApprovedContinuityRecord>,
    val pendingUpdates: List<ContinuityUpdate>,
)

interface ContinuityRepository {
    fun approvedProcedures(workspaceId: WorkspaceId): List<ContinuityProcedure>
    fun approvedRecords(workspaceId: WorkspaceId): List<ApprovedContinuityRecord>
    fun saveUpdate(update: ContinuityUpdate): Boolean
    fun pendingUpdates(workspaceId: WorkspaceId): List<ContinuityUpdate>
}

class ActivateContinuityUseCase(
    private val repository: ContinuityRepository,
    private val clock: () -> Long = System::currentTimeMillis,
    private val freshnessWindowMillis: Long = DEFAULT_RESERVE_FRESHNESS_WINDOW_MILLIS,
) {
    init {
        require(freshnessWindowMillis > 0) { "Reserve freshness window must be positive" }
    }

    fun execute(workspaceId: WorkspaceId, networkAvailable: Boolean): ContinuityActivation {
        require(workspaceId.value.isNotBlank()) { "Workspace identifier is required" }
        val now = clock()
        val procedures = repository.approvedProcedures(workspaceId)
        val records = repository.approvedRecords(workspaceId)
        val pendingUpdates = repository.pendingUpdates(workspaceId)
        require(procedures.all { it.record.record.workspaceId == workspaceId }) {
            "Continuity procedures must belong to the requested workspace"
        }
        require(records.all { it.record.workspaceId == workspaceId }) {
            "Continuity records must belong to the requested workspace"
        }
        require(pendingUpdates.all { it.workspaceId == workspaceId }) {
            "Continuity updates must belong to the requested workspace"
        }

        return ContinuityActivation(
            workspaceId = workspaceId,
            activatedAtMillis = now,
            isOffline = !networkAvailable,
            reserveFreshness = reserveFreshness(procedures, records, now),
            procedures = procedures,
            records = records,
            pendingUpdates = pendingUpdates,
        )
    }

    private fun reserveFreshness(
        procedures: List<ContinuityProcedure>,
        records: List<ApprovedContinuityRecord>,
        now: Long,
    ): Freshness {
        val states = procedures.map { procedure ->
            val lastSynchronizedAtMillis = procedure.record.lastSynchronizedAtMillis
            when {
                procedure.record.record.freshness == Freshness.STALE -> Freshness.STALE
                procedure.record.record.freshness == Freshness.UNVERIFIED -> Freshness.UNVERIFIED
                procedure.record.record.freshness == Freshness.UNKNOWN -> Freshness.UNKNOWN
                lastSynchronizedAtMillis == null -> Freshness.UNKNOWN
                lastSynchronizedAtMillis < 0L || lastSynchronizedAtMillis > now -> Freshness.UNKNOWN
                now - lastSynchronizedAtMillis > freshnessWindowMillis -> Freshness.STALE
                else -> Freshness.CURRENT
            }
        } + records.map { it.record.freshness }
        if (states.isEmpty()) return Freshness.UNKNOWN
        return when {
            Freshness.STALE in states -> Freshness.STALE
            Freshness.UNVERIFIED in states -> Freshness.UNVERIFIED
            Freshness.UNKNOWN in states -> Freshness.UNKNOWN
            else -> Freshness.CURRENT
        }
    }
}

class RecordContinuityUpdateUseCase(private val repository: ContinuityRepository) {
    fun execute(update: ContinuityUpdate): Boolean {
        require(update.operationId.value.isNotBlank()) { "Operation identifier is required" }
        require(update.workspaceId.value.isNotBlank()) { "Update workspace is required" }
        require(update.recordId.value.isNotBlank()) { "Update record is required" }
        require(update.note.isNotBlank()) { "Update note is required" }
        require(update.recordedAtMillis >= 0L) { "Update time must not be negative" }
        return repository.saveUpdate(update.copy(note = update.note.trim()))
    }
}
