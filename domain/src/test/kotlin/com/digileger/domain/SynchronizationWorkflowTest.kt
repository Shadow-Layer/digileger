package com.digileger.domain

import java.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SynchronizationWorkflowTest {
    private val workspaceId = WorkspaceId("workspace-a")

    @Test
    fun pendingOperationWaitsOfflineAndSynchronizesAfterReconnect() {
        val operation = pendingOperation("operation-1")
        val repository = InMemorySynchronizationRepository(operation, "local update")
        val backend = RecordingSynchronizationBackend { _, _ -> SyncDeliveryResult.Acknowledged }
        val useCase = SynchronizeOutboxUseCase(repository, backend, clock = { 123L })

        val offline = useCase.execute(workspaceId, ConnectivityState(isConnected = false, isValidated = false))

        assertTrue(offline.deferred)
        assertEquals(0, backend.deliveries.size)
        assertEquals(listOf(operation), repository.pending(workspaceId))

        val reconnected = useCase.execute(workspaceId, ConnectivityState(isConnected = true, isValidated = true))

        assertFalse(reconnected.deferred)
        assertEquals(1, reconnected.acknowledgedCount)
        assertEquals(listOf(operation.operationId), repository.acknowledged)
        assertTrue(repository.pending(workspaceId).isEmpty())
    }

    @Test
    fun backendFailureLeavesOperationPendingForRetry() {
        val operation = pendingOperation("operation-2")
        val repository = InMemorySynchronizationRepository(operation, "local update")
        val backend = RecordingSynchronizationBackend { _, _ -> error("backend unavailable") }
        val useCase = SynchronizeOutboxUseCase(repository, backend, clock = { 123L })

        val result = useCase.execute(workspaceId, online)

        assertTrue(result.retryable)
        assertEquals(operation.operationId, result.failedOperationId)
        assertTrue(repository.acknowledged.isEmpty())
        assertEquals(listOf(operation), repository.pending(workspaceId))
    }

    @Test
    fun retryAfterLostAcknowledgementDoesNotApplyOperationTwice() {
        val operation = pendingOperation("operation-3")
        val repository = InMemorySynchronizationRepository(operation, "local update")
        val appliedOperationIds = mutableSetOf<OperationId>()
        var applicationCount = 0
        var firstResponse = true
        val backend = RecordingSynchronizationBackend { submitted, _ ->
            if (appliedOperationIds.add(submitted.operationId)) applicationCount++
            if (firstResponse) {
                firstResponse = false
                error("acknowledgement was lost")
            }
            SyncDeliveryResult.Acknowledged
        }
        val useCase = SynchronizeOutboxUseCase(repository, backend, clock = { 123L })

        val firstAttempt = useCase.execute(workspaceId, online)
        val retry = useCase.execute(workspaceId, online)

        assertTrue(firstAttempt.retryable)
        assertEquals(2, backend.deliveries.size)
        assertEquals(setOf(operation.operationId), appliedOperationIds)
        assertEquals(1, applicationCount)
        assertEquals(1, retry.acknowledgedCount)
        assertTrue(repository.pending(workspaceId).isEmpty())
    }

    @Test
    fun conflictPreservesBothPayloadsAndWaitsForHumanReconciliation() {
        val operation = pendingOperation("operation-4")
        val repository = InMemorySynchronizationRepository(operation, "local value")
        val backend = RecordingSynchronizationBackend { _, _ ->
            SyncDeliveryResult.Conflict(RecordId("record-1"), "remote value")
        }
        val useCase = SynchronizeOutboxUseCase(repository, backend, clock = { 123L })

        val result = useCase.execute(workspaceId, online)

        val conflict = repository.conflicts(workspaceId).single()
        assertEquals(1, result.conflictCount)
        assertEquals(RecordId("record-1"), conflict.recordId)
        assertEquals("local value", conflict.localPayload)
        assertEquals("remote value", conflict.remotePayload)
        assertEquals(null, conflict.resolution)
        assertEquals(SyncState.CONFLICT, repository.states[operation.operationId])
        assertTrue(repository.pending(workspaceId).isEmpty())
    }

    @Test
    fun reconciliationRequiresHumanApprovalAndRetainsConflictEvidence() {
        val conflict = SyncConflict(
            conflictId = RecordId("conflict-1"),
            workspaceId = workspaceId,
            recordId = RecordId("record-1"),
            localPayload = "local value",
            remotePayload = "remote value",
            occurredAtMillis = 123L,
        )
        val repository = InMemorySynchronizationRepository(conflict = conflict)
        val useCase = ReconcileConflictUseCase(
            repository = repository,
            authorizer = ApproverAuthorizer { actor, workspace -> actor.kind == ApprovalActorKind.HUMAN && actor.workspaceId == workspace },
            clock = { 456L },
        )

        val result = useCase.execute(
            workspaceId,
            conflict.conflictId,
            ApprovalActor(RecordId("human-1"), workspaceId, ApprovalActorKind.HUMAN),
            ReconciliationDecision.ACCEPT_REMOTE,
        )

        assertEquals(ReconciliationDecision.ACCEPT_REMOTE, result.resolution)
        assertEquals("local value", result.localPayload)
        assertEquals("remote value", result.remotePayload)
        assertEquals(RecordId("human-1"), result.resolvedBy)
        assertEquals(456L, result.resolvedAtMillis)
        val resolutionOperation = repository.pending(workspaceId).single()
        assertEquals(OperationId("reconcile-conflict-1-accept_remote"), resolutionOperation.operationId)
        assertEquals(
            listOf(
                "digileger-reconciliation-v2",
                encode("record-1"),
                encode("conflict-1"),
                "ACCEPT_REMOTE",
                encode("human-1"),
                "456",
                encode("remote value"),
            ),
            repository.operationPayload(resolutionOperation.operationId)?.lines(),
        )
    }

    private val online = ConnectivityState(isConnected = true, isValidated = true)

    private fun pendingOperation(id: String) = PendingOperation(
        operationId = OperationId(id),
        workspaceId = workspaceId,
        syncState = SyncState.PENDING,
    )

    private fun encode(value: String): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(value.toByteArray(Charsets.UTF_8))

    private class RecordingSynchronizationBackend(
        private val response: (PendingOperation, String) -> SyncDeliveryResult,
    ) : SynchronizationBackend {
        val deliveries = mutableListOf<Pair<PendingOperation, String>>()

        override fun deliver(operation: PendingOperation, payload: String): SyncDeliveryResult {
            deliveries += operation to payload
            return response(operation, payload)
        }
    }

    private class InMemorySynchronizationRepository(
        operation: PendingOperation? = null,
        operationPayload: String = "",
        conflict: SyncConflict? = null,
    ) : SynchronizationRepository, ReconciliationRepository {
        private val operations = mutableMapOf<OperationId, PendingOperation>()
        private val payloads = mutableMapOf<OperationId, String>()
        private val storedConflicts = mutableMapOf<RecordId, SyncConflict>()
        val acknowledged = mutableListOf<OperationId>()
        val states = mutableMapOf<OperationId, SyncState>()

        init {
            operation?.let {
                operations[it.operationId] = it
                payloads[it.operationId] = operationPayload
                states[it.operationId] = it.syncState
            }
            conflict?.let { storedConflicts[it.conflictId] = it }
        }

        override fun pending(workspaceId: WorkspaceId): List<PendingOperation> =
            operations.values.filter { it.workspaceId == workspaceId && it.syncState == SyncState.PENDING }

        override fun operationPayload(operationId: OperationId): String? = payloads[operationId]

        override fun acknowledge(workspaceId: WorkspaceId, operationId: OperationId) {
            operations.remove(operationId)
            acknowledged += operationId
            states[operationId] = SyncState.ACKNOWLEDGED
        }

        override fun preserveConflict(
            workspaceId: WorkspaceId,
            operationId: OperationId,
            conflict: SyncConflict,
        ): Boolean {
            storedConflicts.putIfAbsent(conflict.conflictId, conflict)
            operations.remove(operationId)
            states[operationId] = SyncState.CONFLICT
            return true
        }

        override fun conflicts(workspaceId: WorkspaceId): List<SyncConflict> =
            storedConflicts.values.filter { it.workspaceId == workspaceId }

        override fun findConflict(workspaceId: WorkspaceId, conflictId: RecordId): SyncConflict? =
            storedConflicts[conflictId]?.takeIf { it.workspaceId == workspaceId }

        override fun recordResolution(
            workspaceId: WorkspaceId,
            conflictId: RecordId,
            decision: ReconciliationDecision,
            actorId: RecordId,
            resolvedAtMillis: Long,
            resolutionOperation: PendingOperation,
            operationPayload: String,
        ): Boolean {
            val conflict = findConflict(workspaceId, conflictId) ?: return false
            if (conflict.resolution != null) return false
            storedConflicts[conflictId] = conflict.copy(
                resolution = decision,
                resolvedBy = actorId,
                resolvedAtMillis = resolvedAtMillis,
            )
            operations[resolutionOperation.operationId] = resolutionOperation
            payloads[resolutionOperation.operationId] = operationPayload
            states[resolutionOperation.operationId] = resolutionOperation.syncState
            return true
        }
    }
}
