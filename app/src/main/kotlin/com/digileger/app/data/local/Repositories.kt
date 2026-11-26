package com.digileger.app.data.local

import com.digileger.domain.ApprovedContinuityRecord
import com.digileger.domain.ContinuityProcedure
import com.digileger.domain.ContinuityRecord
import com.digileger.domain.ContinuityRepository
import com.digileger.domain.ContinuityUpdate
import com.digileger.domain.LedgerCategory
import com.digileger.domain.LedgerEntry
import com.digileger.domain.LedgerRecord
import com.digileger.domain.LedgerRepository
import com.digileger.domain.LedgerWorkflowRepository
import com.digileger.domain.OperationId
import com.digileger.domain.PendingOperation
import com.digileger.domain.ReconciliationDecision
import com.digileger.domain.ReconciliationRepository
import com.digileger.domain.RecordId
import com.digileger.domain.RecordState
import com.digileger.domain.SyncConflict
import com.digileger.domain.SyncState
import com.digileger.domain.SynchronizationRepository
import com.digileger.domain.Verification
import com.digileger.domain.Workspace
import com.digileger.domain.WorkspaceId
import com.digileger.domain.WorkspaceRepository
import java.nio.charset.StandardCharsets
import java.util.Base64
import java.util.UUID

data class StoredLedgerRecord(
    val record: LedgerRecord,
    val kind: String,
    val payload: String,
)

data class StoredContinuityRecord(
    val record: ContinuityRecord,
    val payload: String,
)

data class StoredConflict(
    val conflictId: RecordId,
    val workspaceId: WorkspaceId,
    val recordId: RecordId,
    val localPayload: String,
    val remotePayload: String,
    val occurredAtMillis: Long,
    val resolution: ReconciliationDecision? = null,
    val resolvedBy: RecordId? = null,
    val resolvedAtMillis: Long? = null,
)

class RoomWorkspaceRepository(private val database: LocalDatabase) : WorkspaceRepository {
    override fun save(workspace: Workspace) {
        database.workspaceDao().upsert(
            WorkspaceEntity(
                id = workspace.id.value,
                name = workspace.name,
            ),
        )
    }

    override fun workspaces(): List<Workspace> =
        database.workspaceDao().all().map { Workspace(WorkspaceId(it.id), it.name) }

    override fun find(workspaceId: WorkspaceId): Workspace? =
        database.workspaceDao().find(workspaceId.value)?.let {
            Workspace(WorkspaceId(it.id), it.name)
        }
}

class RoomLedgerRepository(private val database: LocalDatabase) : LedgerRepository, LedgerWorkflowRepository {
    override fun records(workspaceId: WorkspaceId): List<LedgerRecord> =
        database.ledgerRecordDao().records(workspaceId.value).map(LedgerRecordEntity::toDomain)

    override fun entries(workspaceId: WorkspaceId): List<LedgerEntry> =
        database.ledgerRecordDao().storedRecords(workspaceId.value).map { entity ->
            val record = entity.toDomain()
            LedgerEntryPayload.decode(record, entity.kind, entity.payload)
        }

    override fun save(entry: LedgerEntry) {
        require(entry.record.workspaceId.value.isNotBlank()) { "Record workspace must not be blank" }
        val payload = LedgerEntryPayload.encode(entry)
        save(
            record = entry.record,
            kind = entry.category.storageKey,
            payload = payload,
            operation = PendingOperation(
                operationId = OperationId(UUID.randomUUID().toString()),
                workspaceId = entry.record.workspaceId,
                syncState = SyncState.PENDING,
            ),
            operationPayload = payload,
        )
    }

    fun find(workspaceId: WorkspaceId, recordId: RecordId): StoredLedgerRecord? =
        database.ledgerRecordDao().find(workspaceId.value, recordId.value)?.let {
            StoredLedgerRecord(it.toDomain(), it.kind, it.payload)
        }

    fun save(
        record: LedgerRecord,
        kind: String,
        payload: String,
        operation: PendingOperation? = null,
        operationPayload: String = "",
    ) {
        require(operation == null || operation.workspaceId == record.workspaceId) {
            "Record and operation workspace must match"
        }
        operation?.requireEnqueueable()
        database.runInTransaction {
            val isNewOperation = operation?.let {
                database.outboxOperationDao().insertIfNew(it.toEntity(operationPayload)) != -1L
            } ?: true
            if (isNewOperation) {
                database.ledgerRecordDao().upsert(record.toEntity(kind, payload))
            }
        }
    }

    fun delete(
        workspaceId: WorkspaceId,
        recordId: RecordId,
        operation: PendingOperation? = null,
        operationPayload: String = "",
    ): Boolean {
        require(operation == null || operation.workspaceId == workspaceId) {
            "Record and operation workspace must match"
        }
        operation?.requireEnqueueable()
        var deleted = false
        database.runInTransaction {
            val ledgerDao = database.ledgerRecordDao()
            val exists = ledgerDao.find(workspaceId.value, recordId.value) != null
            val isNewOperation = operation?.let {
                database.outboxOperationDao().insertIfNew(it.toEntity(operationPayload)) != -1L
            } ?: true
            if (isNewOperation && exists) {
                deleted = ledgerDao.delete(workspaceId.value, recordId.value) > 0
            }
        }
        return deleted
    }
}

class RoomContinuityRepository(private val database: LocalDatabase) : ContinuityRepository {
    fun save(
        record: ContinuityRecord,
        payload: String,
        operation: PendingOperation? = null,
        operationPayload: String = "",
    ) {
        require(operation == null || operation.workspaceId == record.record.workspaceId) {
            "Continuity record and operation workspace must match"
        }
        operation?.requireEnqueueable()
        database.runInTransaction {
            val isNewOperation = operation?.let {
                database.outboxOperationDao().insertIfNew(it.toEntity(operationPayload)) != -1L
            } ?: true
            if (isNewOperation) {
                val ledgerDao = database.ledgerRecordDao()
                val existing = ledgerDao.find(record.record.workspaceId.value, record.record.id.value)
                ledgerDao.upsert(
                    record.record.toEntity(
                        kind = existing?.kind ?: "continuity",
                        payload = existing?.payload ?: "",
                    ),
                )
                database.continuityRecordDao().upsert(
                    ContinuityRecordEntity(
                        workspaceId = record.record.workspaceId.value,
                        recordId = record.record.id.value,
                        lastSynchronizedAtMillis = record.lastSynchronizedAtMillis,
                        payload = payload,
                    ),
                )
            }
        }
    }

    fun reserve(workspaceId: WorkspaceId): List<StoredContinuityRecord> =
        database.continuityRecordDao().reserve(workspaceId.value).map { row ->
            StoredContinuityRecord(
                record = ContinuityRecord(
                    record = row.record.toDomain(),
                    lastSynchronizedAtMillis = row.lastSynchronizedAtMillis,
                ),
                payload = row.continuityPayload,
            )
        }

    override fun approvedProcedures(workspaceId: WorkspaceId): List<ContinuityProcedure> =
        reserve(workspaceId).map { stored ->
            ContinuityProcedure(stored.record, stored.payload)
        }

    override fun approvedRecords(workspaceId: WorkspaceId): List<ApprovedContinuityRecord> =
        database.ledgerRecordDao().approvedOperationalRecords(workspaceId.value).map { entity ->
            ApprovedContinuityRecord(
                record = entity.toDomain(),
                kind = entity.kind,
                payload = entity.payload,
            )
        }

    override fun saveUpdate(update: ContinuityUpdate): Boolean {
        require(update.workspaceId.value.isNotBlank()) { "Update workspace is required" }
        require(update.operationId.value.isNotBlank()) { "Operation identifier is required" }
        require(update.recordId.value.isNotBlank()) { "Update record is required" }
        require(update.note.isNotBlank()) { "Update note is required" }
        require(update.recordedAtMillis >= 0L) { "Update time must not be negative" }
        val operation = PendingOperation(update.operationId, update.workspaceId, SyncState.PENDING)
        operation.requireEnqueueable()
        var saved = false
        database.runInTransaction {
            val target = database.ledgerRecordDao().find(update.workspaceId.value, update.recordId.value)
                ?: throw IllegalArgumentException("Update target must be an approved record in this workspace")
            require(target.state == RecordState.APPROVED &&
                target.verification == Verification.CONFIRMED
            ) {
                "Only approved, confirmed records can receive continuity updates"
            }
            saved = database.outboxOperationDao().insertIfNew(
                operation.toEntity(ContinuityUpdatePayload.encode(update.copy(note = update.note.trim()))),
            ) != -1L
        }
        return saved
    }

    override fun pendingUpdates(workspaceId: WorkspaceId): List<ContinuityUpdate> =
        database.outboxOperationDao().pending(workspaceId.value).mapNotNull { operation ->
            ContinuityUpdatePayload.decode(
                operationId = OperationId(operation.operationId),
                workspaceId = WorkspaceId(operation.workspaceId),
                payload = operation.payload,
            )
        }
}

class RoomSynchronizationRepository(private val database: LocalDatabase) : SynchronizationRepository {
    override fun pending(workspaceId: WorkspaceId): List<PendingOperation> =
        database.outboxOperationDao().pending(workspaceId.value).map {
            PendingOperation(
                operationId = OperationId(it.operationId),
                workspaceId = WorkspaceId(it.workspaceId),
                syncState = it.syncState,
            )
        }

    override fun acknowledge(workspaceId: WorkspaceId, operationId: OperationId) {
        database.outboxOperationDao().acknowledge(workspaceId.value, operationId.value)
    }

    fun enqueue(operation: PendingOperation, payload: String): Boolean {
        operation.requireEnqueueable()
        return database.outboxOperationDao().insertIfNew(operation.toEntity(payload)) != -1L
    }

    override fun operationPayload(operationId: OperationId): String? =
        database.outboxOperationDao().payload(operationId.value)

    override fun preserveConflict(
        workspaceId: WorkspaceId,
        operationId: OperationId,
        conflict: SyncConflict,
    ): Boolean {
        require(conflict.workspaceId == workspaceId) { "Conflict workspace does not match operation workspace" }
        require(conflict.conflictId.value.isNotBlank()) { "Conflict identifier is required" }
        require(conflict.recordId.value.isNotBlank()) { "Conflicting record identifier is required" }
        require(conflict.occurredAtMillis >= 0L) { "Conflict time must not be negative" }

        var preserved = false
        database.runInTransaction {
            val outbox = database.outboxOperationDao().find(workspaceId.value, operationId.value)
                ?: return@runInTransaction
            if (outbox.syncState != SyncState.PENDING) return@runInTransaction

            val entity = conflict.toEntity()
            val inserted = database.conflictDao().insertIfNew(entity)
            if (inserted == -1L) {
                val existing = database.conflictDao().find(workspaceId.value, conflict.conflictId.value)
                check(existing?.toSyncConflict() == conflict) {
                    "Conflict identifier already stores different evidence"
                }
            }
            check(database.outboxOperationDao().markConflicted(workspaceId.value, operationId.value) == 1) {
                "Outbox operation changed before its conflict was recorded"
            }
            preserved = true
        }
        return preserved
    }
}

class RoomConflictRepository(private val database: LocalDatabase) {
    fun save(conflict: StoredConflict): Boolean =
        database.conflictDao().insertIfNew(
            ConflictEntity(
                conflictId = conflict.conflictId.value,
                workspaceId = conflict.workspaceId.value,
                recordId = conflict.recordId.value,
                localPayload = conflict.localPayload,
                remotePayload = conflict.remotePayload,
                occurredAtMillis = conflict.occurredAtMillis,
            ),
        ) != -1L

    fun conflicts(workspaceId: WorkspaceId): List<StoredConflict> =
        database.conflictDao().conflicts(workspaceId.value).map(ConflictEntity::toDomain)

    fun find(workspaceId: WorkspaceId, conflictId: RecordId): StoredConflict? =
        database.conflictDao().find(workspaceId.value, conflictId.value)?.toDomain()
}

class RoomReconciliationRepository(private val database: LocalDatabase) : ReconciliationRepository {
    override fun conflicts(workspaceId: WorkspaceId): List<SyncConflict> =
        database.conflictDao().conflicts(workspaceId.value).map(ConflictEntity::toSyncConflict)

    override fun findConflict(workspaceId: WorkspaceId, conflictId: RecordId): SyncConflict? =
        database.conflictDao().find(workspaceId.value, conflictId.value)?.toSyncConflict()

    override fun recordResolution(
        workspaceId: WorkspaceId,
        conflictId: RecordId,
        decision: ReconciliationDecision,
        actorId: RecordId,
        resolvedAtMillis: Long,
        resolutionOperation: PendingOperation,
        operationPayload: String,
    ): Boolean {
        require(resolutionOperation.workspaceId == workspaceId) {
            "Reconciliation operation workspace does not match conflict workspace"
        }
        resolutionOperation.requireEnqueueable()
        require(actorId.value.isNotBlank()) { "Reconciliation actor is required" }
        require(resolvedAtMillis >= 0L) { "Reconciliation time must not be negative" }
        var recorded = false
        database.runInTransaction {
            val storedConflict = database.conflictDao().find(workspaceId.value, conflictId.value)
                ?: return@runInTransaction
            val remoteEntry = if (decision == ReconciliationDecision.ACCEPT_REMOTE) {
                LedgerEntryPayload.decodeSnapshot(workspaceId, storedConflict.remotePayload)
                    ?.also { entry ->
                        require(entry.record.id.value == storedConflict.recordId) {
                            "Remote ledger entry does not match the conflict record"
                        }
                    }
            } else {
                null
            }
            val updated = database.conflictDao().resolve(
                workspaceId = workspaceId.value,
                conflictId = conflictId.value,
                resolution = decision,
                actorId = actorId.value,
                resolvedAtMillis = resolvedAtMillis,
            )
            if (updated != 1) return@runInTransaction
            remoteEntry?.let { entry ->
                database.ledgerRecordDao().upsert(
                    entry.record.toEntity(
                        kind = entry.category.storageKey,
                        payload = storedConflict.remotePayload,
                    ),
                )
            }
            check(
                database.outboxOperationDao().insertIfNew(
                    resolutionOperation.toEntity(operationPayload),
                ) != -1L,
            ) { "Reconciliation operation identifier already exists" }
            recorded = true
        }
        return recorded
    }
}

private fun LedgerRecord.toEntity(kind: String, payload: String) = LedgerRecordEntity(
    id = id.value,
    workspaceId = workspaceId.value,
    provenance = provenance,
    verification = verification,
    freshness = freshness,
    state = state,
    kind = kind,
    payload = payload,
)

private fun LedgerRecordEntity.toDomain() = LedgerRecord(
    id = RecordId(id),
    workspaceId = WorkspaceId(workspaceId),
    provenance = provenance,
    verification = verification,
    freshness = freshness,
    state = state,
)

private fun PendingOperation.requireEnqueueable() {
    require(operationId.value.isNotBlank()) { "Operation identifier must not be blank" }
    require(syncState == SyncState.PENDING) { "Only pending operations can be enqueued" }
}

private fun PendingOperation.toEntity(payload: String) = OutboxOperationEntity(
    operationId = operationId.value,
    workspaceId = workspaceId.value,
    syncState = syncState,
    payload = payload,
)

private fun ConflictEntity.toDomain() = StoredConflict(
    conflictId = RecordId(conflictId),
    workspaceId = WorkspaceId(workspaceId),
    recordId = RecordId(recordId),
    localPayload = localPayload,
    remotePayload = remotePayload,
    occurredAtMillis = occurredAtMillis,
    resolution = resolution,
    resolvedBy = resolvedBy?.let(::RecordId),
    resolvedAtMillis = resolvedAtMillis,
)

private fun SyncConflict.toEntity() = ConflictEntity(
    conflictId = conflictId.value,
    workspaceId = workspaceId.value,
    recordId = recordId.value,
    localPayload = localPayload,
    remotePayload = remotePayload,
    occurredAtMillis = occurredAtMillis,
    resolution = resolution,
    resolvedBy = resolvedBy?.value,
    resolvedAtMillis = resolvedAtMillis,
)

private fun ConflictEntity.toSyncConflict() = SyncConflict(
    conflictId = RecordId(conflictId),
    workspaceId = WorkspaceId(workspaceId),
    recordId = RecordId(recordId),
    localPayload = localPayload,
    remotePayload = remotePayload,
    occurredAtMillis = occurredAtMillis,
    resolution = resolution,
    resolvedBy = resolvedBy?.let(::RecordId),
    resolvedAtMillis = resolvedAtMillis,
)

private object ContinuityUpdatePayload {
    private const val VERSION = "digileger-continuity-update-v1"

    fun encode(update: ContinuityUpdate): String = buildString {
        appendLine(VERSION)
        appendLine(encodeValue(update.recordId.value))
        appendLine(update.recordedAtMillis)
        append(encodeValue(update.note))
    }

    fun decode(operationId: OperationId, workspaceId: WorkspaceId, payload: String): ContinuityUpdate? {
        val lines = payload.lines()
        if (lines.size < 4 || lines.firstOrNull() != VERSION) return null
        val recordedAtMillis = lines[2].toLongOrNull()?.takeIf { it >= 0L } ?: return null
        val recordId = runCatching { decodeValue(lines[1]) }.getOrNull()?.takeIf(String::isNotBlank)
            ?: return null
        val note = runCatching { decodeValue(lines.drop(3).joinToString("\n")) }.getOrNull()
            ?.takeIf(String::isNotBlank)
            ?: return null
        return ContinuityUpdate(operationId, workspaceId, RecordId(recordId), note, recordedAtMillis)
    }

    private fun encodeValue(value: String): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(value.toByteArray(StandardCharsets.UTF_8))

    private fun decodeValue(value: String): String =
        String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8)
}
