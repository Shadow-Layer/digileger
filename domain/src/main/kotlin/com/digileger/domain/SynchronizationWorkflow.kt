package com.digileger.domain

import java.util.Locale

data class ConnectivityState(
    val isConnected: Boolean,
    val isValidated: Boolean,
) {
    val canSynchronize: Boolean
        get() = isConnected && isValidated
}

data class SyncConflict(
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

enum class ReconciliationDecision {
    KEEP_LOCAL,
    ACCEPT_REMOTE,
}

sealed interface SyncDeliveryResult {
    data object Acknowledged : SyncDeliveryResult
    data class Conflict(val recordId: RecordId, val remotePayload: String) : SyncDeliveryResult
}

fun interface SynchronizationBackend {
    fun deliver(operation: PendingOperation, payload: String): SyncDeliveryResult
}

data class SynchronizationReport(
    val acknowledgedCount: Int = 0,
    val conflictCount: Int = 0,
    val failedOperationId: OperationId? = null,
    val deferred: Boolean = false,
    val retryable: Boolean = false,
)

interface ReconciliationRepository {
    fun conflicts(workspaceId: WorkspaceId): List<SyncConflict>
    fun findConflict(workspaceId: WorkspaceId, conflictId: RecordId): SyncConflict?
    fun recordResolution(
        workspaceId: WorkspaceId,
        conflictId: RecordId,
        decision: ReconciliationDecision,
        actorId: RecordId,
        resolvedAtMillis: Long,
        resolutionOperation: PendingOperation,
        operationPayload: String,
    ): Boolean
}

class SynchronizeOutboxUseCase(
    private val repository: SynchronizationRepository,
    private val backend: SynchronizationBackend,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    fun execute(workspaceId: WorkspaceId, connectivity: ConnectivityState): SynchronizationReport {
        require(workspaceId.value.isNotBlank()) { "Workspace is required" }
        if (!connectivity.canSynchronize) return SynchronizationReport(deferred = true)

        var acknowledgedCount = 0
        var conflictCount = 0
        for (operation in repository.pending(workspaceId)) {
            if (operation.workspaceId != workspaceId || operation.syncState != SyncState.PENDING) {
                continue
            }
            val payload = repository.operationPayload(operation.operationId)
                ?: return retry(operation.operationId, acknowledgedCount, conflictCount)
            try {
                when (val delivery = backend.deliver(operation, payload)) {
                    SyncDeliveryResult.Acknowledged -> {
                        repository.acknowledge(workspaceId, operation.operationId)
                        acknowledgedCount++
                    }
                    is SyncDeliveryResult.Conflict -> {
                        val conflict = SyncConflict(
                            conflictId = RecordId("sync-conflict-${operation.operationId.value}"),
                            workspaceId = workspaceId,
                            recordId = delivery.recordId,
                            localPayload = payload,
                            remotePayload = delivery.remotePayload,
                            occurredAtMillis = clock(),
                        )
                        if (!repository.preserveConflict(workspaceId, operation.operationId, conflict)) {
                            return retry(operation.operationId, acknowledgedCount, conflictCount)
                        }
                        conflictCount++
                    }
                }
            } catch (_: Exception) {
                return retry(operation.operationId, acknowledgedCount, conflictCount)
            }
        }
        return SynchronizationReport(
            acknowledgedCount = acknowledgedCount,
            conflictCount = conflictCount,
        )
    }

    private fun retry(
        operationId: OperationId,
        acknowledgedCount: Int,
        conflictCount: Int,
    ) = SynchronizationReport(
        acknowledgedCount = acknowledgedCount,
        conflictCount = conflictCount,
        failedOperationId = operationId,
        retryable = true,
    )
}

class ReconcileConflictUseCase(
    private val repository: ReconciliationRepository,
    private val authorizer: ApproverAuthorizer,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    fun execute(
        workspaceId: WorkspaceId,
        conflictId: RecordId,
        actor: ApprovalActor,
        decision: ReconciliationDecision,
    ): SyncConflict {
        require(workspaceId.value.isNotBlank()) { "Workspace is required" }
        require(actor.id.value.isNotBlank()) { "Actor is required" }
        require(actor.workspaceId == workspaceId) { "Actor does not belong to this workspace" }
        require(actor.kind == ApprovalActorKind.HUMAN) { "Only a human can reconcile conflicts" }
        require(authorizer.isAuthorized(actor, workspaceId)) {
            "Actor is not authorized to reconcile conflicts in this workspace"
        }

        val conflict = repository.findConflict(workspaceId, conflictId)
            ?: throw IllegalArgumentException("Conflict not found in this workspace")
        require(conflict.workspaceId == workspaceId) { "Conflict does not belong to this workspace" }
        require(conflict.resolution == null) { "Conflict has already been reconciled" }

        val resolvedAtMillis = clock()
        require(resolvedAtMillis >= 0L) { "Reconciliation time must not be negative" }
        val resolutionOperation = PendingOperation(
            operationId = OperationId(
                "reconcile-${conflictId.value}-${decision.name.lowercase(Locale.ROOT)}",
            ),
            workspaceId = workspaceId,
            syncState = SyncState.PENDING,
        )
        val operationPayload = encodeResolution(conflict, decision, actor.id, resolvedAtMillis)
        check(
            repository.recordResolution(
                workspaceId = workspaceId,
                conflictId = conflictId,
                decision = decision,
                actorId = actor.id,
                resolvedAtMillis = resolvedAtMillis,
                resolutionOperation = resolutionOperation,
                operationPayload = operationPayload,
            ),
        ) { "Conflict changed before reconciliation was recorded" }

        return conflict.copy(
            resolution = decision,
            resolvedBy = actor.id,
            resolvedAtMillis = resolvedAtMillis,
        )
    }

    private fun encodeResolution(
        conflict: SyncConflict,
        decision: ReconciliationDecision,
        actorId: RecordId,
        resolvedAtMillis: Long,
    ): String = listOf(
        "digileger-reconciliation-v2",
        encodeValue(conflict.recordId.value),
        encodeValue(conflict.conflictId.value),
        decision.name,
        encodeValue(actorId.value),
        resolvedAtMillis.toString(),
        encodeValue(
            if (decision == ReconciliationDecision.KEEP_LOCAL) {
                conflict.localPayload
            } else {
                conflict.remotePayload
            },
        ),
    ).joinToString("\n")

    private fun encodeValue(value: String): String =
        java.util.Base64.getUrlEncoder().withoutPadding()
            .encodeToString(value.toByteArray(Charsets.UTF_8))
}
