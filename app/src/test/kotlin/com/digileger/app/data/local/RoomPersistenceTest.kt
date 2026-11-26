package com.digileger.app.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.digileger.domain.ContinuityRecord
import com.digileger.domain.ApprovalActor
import com.digileger.domain.ApprovalActorKind
import com.digileger.domain.Freshness
import com.digileger.domain.LedgerCategory
import com.digileger.domain.LedgerEntry
import com.digileger.domain.LedgerRecord
import com.digileger.domain.LedgerWorkflowRepository
import com.digileger.domain.OperationId
import com.digileger.domain.PendingOperation
import com.digileger.domain.Provenance
import com.digileger.domain.ReconcileConflictUseCase
import com.digileger.domain.ReconciliationDecision
import com.digileger.domain.RecordId
import com.digileger.domain.RecordState
import com.digileger.domain.SyncState
import com.digileger.domain.SyncConflict
import com.digileger.domain.Verification
import com.digileger.domain.Workspace
import com.digileger.domain.WorkspaceId
import com.digileger.domain.ApproverAuthorizer
import com.digileger.app.data.sync.operationRecordIdFromPayload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RoomPersistenceTest {
    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun localRecordsContinuityAndPendingOutboxSurviveDatabaseRestart() {
        val databaseName = "restart-recovery.db"
        context.deleteDatabase(databaseName)
        val workspaceId = WorkspaceId("workspace-a")
        val record = ledgerRecord("service-1", workspaceId).copy(state = RecordState.APPROVED)
        val operation = pendingOperation("operation-1", workspaceId)

        withDatabase(databaseName) { database ->
            RoomWorkspaceRepository(database).save(Workspace(workspaceId, "Acme"))
            RoomLedgerRepository(database).save(
                record = record,
                kind = "service",
                payload = """{"name":"Mail"}""",
                operation = operation,
                operationPayload = """{"action":"create-service"}""",
            )
            RoomContinuityRepository(database).save(
                ContinuityRecord(record, lastSynchronizedAtMillis = 1_700_000_000_000L),
                payload = "approved recovery procedure",
            )
        }

        withDatabase(databaseName) { reopened ->
            assertEquals(
                record,
                RoomLedgerRepository(reopened).find(workspaceId, record.id)?.record,
            )
            assertEquals(
                """{"name":"Mail"}""",
                RoomLedgerRepository(reopened).find(workspaceId, record.id)?.payload,
            )
            assertEquals(listOf(operation), RoomSynchronizationRepository(reopened).pending(workspaceId))
            val reserve = RoomContinuityRepository(reopened).reserve(workspaceId).single()
            assertEquals(record, reserve.record.record)
            assertEquals(1_700_000_000_000L, reserve.record.lastSynchronizedAtMillis)
            assertEquals("approved recovery procedure", reserve.payload)
        }
        context.deleteDatabase(databaseName)
    }

    @Test
    fun acknowledgementClearsPendingOperationAndPreventsRequeue() {
        val databaseName = "acknowledgement.db"
        context.deleteDatabase(databaseName)
        val workspaceId = WorkspaceId("workspace-a")
        val operation = pendingOperation("operation-2", workspaceId)

        withDatabase(databaseName) { database ->
            RoomWorkspaceRepository(database).save(Workspace(workspaceId, "Acme"))
            val repository = RoomSynchronizationRepository(database)
            assertTrue(repository.enqueue(operation, "first delivery"))
            assertEquals(listOf(operation), repository.pending(workspaceId))

            repository.acknowledge(workspaceId, operation.operationId)

            assertTrue(repository.pending(workspaceId).isEmpty())
            assertFalse(repository.enqueue(operation, "duplicate after acknowledgement"))
            assertTrue(repository.pending(workspaceId).isEmpty())
        }
        context.deleteDatabase(databaseName)
    }

    @Test
    fun duplicateStableOperationIdKeepsOriginalPayloadAndSinglePendingEntry() {
        val databaseName = "duplicate-operation.db"
        context.deleteDatabase(databaseName)
        val workspaceId = WorkspaceId("workspace-a")
        val operation = pendingOperation("stable-operation-id", workspaceId)
        val record = ledgerRecord("service-1", workspaceId)

        withDatabase(databaseName) { database ->
            RoomWorkspaceRepository(database).save(Workspace(workspaceId, "Acme"))
            val ledgerRepository = RoomLedgerRepository(database)
            ledgerRepository.save(
                record,
                kind = "service",
                payload = "original record",
                operation = operation,
                operationPayload = "original payload",
            )

            ledgerRepository.save(
                record.copy(verification = Verification.PROPOSED),
                kind = "service",
                payload = "changed duplicate record",
                operation = operation,
                operationPayload = "changed duplicate payload",
            )

            val synchronizationRepository = RoomSynchronizationRepository(database)
            assertFalse(synchronizationRepository.enqueue(operation, "changed duplicate payload"))
            assertEquals(record, ledgerRepository.find(workspaceId, record.id)?.record)
            assertEquals("original record", ledgerRepository.find(workspaceId, record.id)?.payload)
            assertEquals(listOf(operation), synchronizationRepository.pending(workspaceId))
            assertEquals("original payload", synchronizationRepository.operationPayload(operation.operationId))
        }
        context.deleteDatabase(databaseName)
    }

    @Test
    fun conflictsArePreservedAndScopedToTheirWorkspace() {
        val databaseName = "conflicts.db"
        context.deleteDatabase(databaseName)
        val workspaceA = WorkspaceId("workspace-a")
        val workspaceB = WorkspaceId("workspace-b")
        val conflict = StoredConflict(
            conflictId = RecordId("conflict-1"),
            workspaceId = workspaceA,
            recordId = RecordId("service-1"),
            localPayload = "local value",
            remotePayload = "remote value",
            occurredAtMillis = 1_700_000_000_000L,
        )

        withDatabase(databaseName) { database ->
            RoomWorkspaceRepository(database).save(Workspace(workspaceA, "Acme"))
            RoomWorkspaceRepository(database).save(Workspace(workspaceB, "Contoso"))
            val repository = RoomConflictRepository(database)
            repository.save(conflict)

            assertEquals(listOf(conflict), repository.conflicts(workspaceA))
            assertTrue(repository.conflicts(workspaceB).isEmpty())
            assertNotNull(repository.find(workspaceA, conflict.conflictId))
            assertNull(repository.find(workspaceB, conflict.conflictId))
        }
        context.deleteDatabase(databaseName)
    }

    @Test
    fun ledgerReadsAndDeletesRemainWorkspaceScoped() {
        val databaseName = "workspace-ownership.db"
        context.deleteDatabase(databaseName)
        val workspaceA = WorkspaceId("workspace-a")
        val workspaceB = WorkspaceId("workspace-b")
        val recordA = ledgerRecord("service-a", workspaceA)
        val recordB = ledgerRecord("service-b", workspaceB)

        withDatabase(databaseName) { database ->
            RoomWorkspaceRepository(database).save(Workspace(workspaceA, "Acme"))
            RoomWorkspaceRepository(database).save(Workspace(workspaceB, "Contoso"))
            val repository = RoomLedgerRepository(database)
            repository.save(recordA, kind = "service", payload = "A")
            repository.save(recordB, kind = "service", payload = "B")

            assertEquals(listOf(recordA), repository.records(workspaceA))
            assertEquals(listOf(recordB), repository.records(workspaceB))
            assertFalse(repository.delete(workspaceA, recordB.id))
            assertNotNull(repository.find(workspaceB, recordB.id))
            assertTrue(repository.delete(workspaceA, recordA.id))
            assertNull(repository.find(workspaceA, recordA.id))
        }
        context.deleteDatabase(databaseName)
    }

    @Test
    fun deletingRecordAndQueueingItsOperationSurviveAsOneLocalChange() {
        val databaseName = "transactional-delete.db"
        context.deleteDatabase(databaseName)
        val workspaceId = WorkspaceId("workspace-a")
        val record = ledgerRecord("service-delete", workspaceId)
        val operation = pendingOperation("delete-operation", workspaceId)

        withDatabase(databaseName) { database ->
            RoomWorkspaceRepository(database).save(Workspace(workspaceId, "Acme"))
            RoomLedgerRepository(database).save(record, kind = "service", payload = "service")
            assertTrue(
                RoomLedgerRepository(database).delete(
                    workspaceId = workspaceId,
                    recordId = record.id,
                    operation = operation,
                    operationPayload = "delete service",
                ),
            )
        }

        withDatabase(databaseName) { reopened ->
            assertNull(RoomLedgerRepository(reopened).find(workspaceId, record.id))
            assertEquals(listOf(operation), RoomSynchronizationRepository(reopened).pending(workspaceId))
        }
        context.deleteDatabase(databaseName)
    }

    @Test
    fun deletingMissingRecordStillQueuesTheOperation() {
        val databaseName = "delete-missing-record.db"
        context.deleteDatabase(databaseName)
        val workspaceId = WorkspaceId("workspace-a")
        val operation = pendingOperation("delete-missing-operation", workspaceId)

        withDatabase(databaseName) { database ->
            RoomWorkspaceRepository(database).save(Workspace(workspaceId, "Acme"))
            val repository = RoomLedgerRepository(database)

            assertFalse(
                repository.delete(
                    workspaceId = workspaceId,
                    recordId = RecordId("already-deleted"),
                    operation = operation,
                    operationPayload = "delete missing record",
                ),
            )
        }

        withDatabase(databaseName) { reopened ->
            assertEquals(
                listOf(operation),
                RoomSynchronizationRepository(reopened).pending(workspaceId),
            )
        }
        context.deleteDatabase(databaseName)
    }

    @Test
    fun updatingWorkspaceAndLedgerPreservesRelatedContinuityAndOutboxRows() {
        val databaseName = "upsert-preserves-relations.db"
        context.deleteDatabase(databaseName)
        val workspaceId = WorkspaceId("workspace-a")
        val record = ledgerRecord("service-1", workspaceId).copy(state = RecordState.APPROVED)
        val operation = pendingOperation("operation-1", workspaceId)

        withDatabase(databaseName) { database ->
            val workspaceRepository = RoomWorkspaceRepository(database)
            workspaceRepository.save(Workspace(workspaceId, "Acme"))
            RoomLedgerRepository(database).save(record, kind = "service", payload = "service")
            RoomContinuityRepository(database).save(
                ContinuityRecord(record, lastSynchronizedAtMillis = 123L),
                payload = "procedure",
            )
            RoomSynchronizationRepository(database).enqueue(operation, "pending")

            workspaceRepository.save(Workspace(workspaceId, "Acme Ltd"))
            val updatedRecord = record.copy(freshness = Freshness.STALE)
            RoomLedgerRepository(database).save(updatedRecord, kind = "service", payload = "updated")

            assertEquals(Workspace(workspaceId, "Acme Ltd"), workspaceRepository.find(workspaceId))
            assertEquals(updatedRecord, RoomLedgerRepository(database).find(workspaceId, record.id)?.record)
            assertEquals(1, RoomContinuityRepository(database).reserve(workspaceId).size)
            assertEquals(listOf(operation), RoomSynchronizationRepository(database).pending(workspaceId))
        }
        context.deleteDatabase(databaseName)
    }

    private fun withDatabase(name: String, block: (LocalDatabase) -> Unit) {
        val database = database(name)
        try {
            block(database)
        } finally {
            database.close()
        }
    }

    @Test
    fun persistedReconciliationKeepsBothPayloadsAndRequiresARecordedHumanChoice() {
        val databaseName = "reconciliation-evidence.db"
        context.deleteDatabase(databaseName)
        val workspaceId = WorkspaceId("workspace-a")
        val operation = pendingOperation("conflicting-operation", workspaceId)
        val conflict = SyncConflict(
            conflictId = RecordId("sync-conflict-${operation.operationId.value}"),
            workspaceId = workspaceId,
            recordId = RecordId("service-1"),
            localPayload = "local value",
            remotePayload = "remote value",
            occurredAtMillis = 123L,
        )

        withDatabase(databaseName) { database ->
            RoomWorkspaceRepository(database).save(Workspace(workspaceId, "Acme"))
            val synchronizationRepository = RoomSynchronizationRepository(database)
            assertTrue(synchronizationRepository.enqueue(operation, conflict.localPayload))
            assertTrue(
                synchronizationRepository.preserveConflict(
                    workspaceId,
                    operation.operationId,
                    conflict,
                ),
            )
            assertTrue(synchronizationRepository.pending(workspaceId).isEmpty())
        }

        withDatabase(databaseName) { reopened ->
            val conflicts = RoomConflictRepository(reopened)
            val authorizer = ApproverAuthorizer { actor, workspace ->
                actor.kind == ApprovalActorKind.HUMAN && actor.workspaceId == workspace
            }
            val result = ReconcileConflictUseCase(
                RoomReconciliationRepository(reopened),
                authorizer,
                clock = { 456L },
            ).execute(
                workspaceId = workspaceId,
                conflictId = conflict.conflictId,
                actor = ApprovalActor(RecordId("human-1"), workspaceId, ApprovalActorKind.HUMAN),
                decision = ReconciliationDecision.ACCEPT_REMOTE,
            )

            val stored = conflicts.find(workspaceId, conflict.conflictId)!!
            assertEquals(ReconciliationDecision.ACCEPT_REMOTE, result.resolution)
            assertEquals("local value", stored.localPayload)
            assertEquals("remote value", stored.remotePayload)
            assertEquals(ReconciliationDecision.ACCEPT_REMOTE, stored.resolution)
            assertEquals(RecordId("human-1"), stored.resolvedBy)
            assertEquals(456L, stored.resolvedAtMillis)
            val synchronizationRepository = RoomSynchronizationRepository(reopened)
            val resolutionOperation = synchronizationRepository.pending(workspaceId).single()
            assertEquals(
                OperationId("reconcile-${conflict.conflictId.value}-accept_remote"),
                resolutionOperation.operationId,
            )
            assertTrue(
                synchronizationRepository.operationPayload(resolutionOperation.operationId)
                    .orEmpty()
                    .contains("ACCEPT_REMOTE"),
            )
        }
        context.deleteDatabase(databaseName)
    }

    @Test
    fun guidedLedgerEntriesRoundTripDetailsAndRelationshipsThroughRoom() {
        val databaseName = "guided-ledger-entries.db"
        context.deleteDatabase(databaseName)
        val workspaceId = WorkspaceId("workspace-a")
        val targetId = RecordId("service-1")
        val dependency = LedgerEntry(
            record = ledgerRecord("dependency-1", workspaceId),
            category = LedgerCategory.DEPENDENCY,
            name = "Orders depend on mail | host",
            notes = "Keep this line\nand its punctuation: % # &",
            relatedRecordIds = setOf(targetId),
        )

        withDatabase(databaseName) { database ->
            RoomWorkspaceRepository(database).save(Workspace(workspaceId, "Acme"))
            val repository: LedgerWorkflowRepository = RoomLedgerRepository(database)
            repository.save(dependency)

            assertEquals(listOf(dependency), repository.entries(workspaceId))
            assertTrue(RoomWorkspaceRepository(database).workspaces().contains(Workspace(workspaceId, "Acme")))
        }
        context.deleteDatabase(databaseName)
    }

    @Test
    fun savingWorkflowLedgerEntryAtomicallyQueuesPayloadWithItsRecordId() {
        val databaseName = "ledger-save-outbox.db"
        context.deleteDatabase(databaseName)
        val workspaceId = WorkspaceId("workspace-a")
        val entry = LedgerEntry(
            record = ledgerRecord("service-outbox", workspaceId),
            category = LedgerCategory.SERVICE,
            name = "Mail",
            notes = "Customer communications",
        )

        withDatabase(databaseName) { database ->
            RoomWorkspaceRepository(database).save(Workspace(workspaceId, "Acme"))
            val ledgerRepository = RoomLedgerRepository(database)
            ledgerRepository.save(entry)

            val outbox = RoomSynchronizationRepository(database)
            val operation = outbox.pending(workspaceId).single()
            val payload = outbox.operationPayload(operation.operationId)!!

            assertEquals(RecordId("service-outbox"), operationRecordIdFromPayload(payload))
            assertEquals(listOf(entry), ledgerRepository.entries(workspaceId))
        }
        context.deleteDatabase(databaseName)
    }

    @Test
    fun acceptingRemoteLedgerConflictAppliesRemoteEntryAtomically() {
        val databaseName = "accept-remote-ledger.db"
        context.deleteDatabase(databaseName)
        val workspaceId = WorkspaceId("workspace-a")
        val localEntry = LedgerEntry(
            ledgerRecord("service-conflict", workspaceId),
            LedgerCategory.SERVICE,
            "Local mail",
            "Local recovery notes",
        )
        val remoteEntry = localEntry.copy(
            name = "Remote mail",
            notes = "Remote recovery procedure",
        )
        val conflict = SyncConflict(
            conflictId = RecordId("conflict-ledger-entry"),
            workspaceId = workspaceId,
            recordId = localEntry.record.id,
            localPayload = LedgerEntryPayload.encode(localEntry),
            remotePayload = LedgerEntryPayload.encode(remoteEntry),
            occurredAtMillis = 123L,
        )

        withDatabase(databaseName) { database ->
            RoomWorkspaceRepository(database).save(Workspace(workspaceId, "Acme"))
            val ledgerRepository = RoomLedgerRepository(database)
            ledgerRepository.save(
                localEntry.record,
                kind = localEntry.category.storageKey,
                payload = LedgerEntryPayload.encode(localEntry),
            )
            val synchronizationRepository = RoomSynchronizationRepository(database)
            val conflictedOperation = pendingOperation("conflicting-ledger-operation", workspaceId)
            assertTrue(synchronizationRepository.enqueue(conflictedOperation, conflict.localPayload))
            assertTrue(
                synchronizationRepository.preserveConflict(
                    workspaceId,
                    conflictedOperation.operationId,
                    conflict,
                ),
            )
            val authorizer = ApproverAuthorizer { actor, workspace ->
                actor.kind == ApprovalActorKind.HUMAN && actor.workspaceId == workspace
            }

            ReconcileConflictUseCase(
                RoomReconciliationRepository(database),
                authorizer,
                clock = { 456L },
            ).execute(
                workspaceId,
                conflict.conflictId,
                ApprovalActor(RecordId("human-1"), workspaceId, ApprovalActorKind.HUMAN),
                ReconciliationDecision.ACCEPT_REMOTE,
            )

            assertEquals(listOf(remoteEntry), ledgerRepository.entries(workspaceId))
            assertEquals(
                ReconciliationDecision.ACCEPT_REMOTE,
                RoomConflictRepository(database).find(workspaceId, conflict.conflictId)?.resolution,
            )
        }
        context.deleteDatabase(databaseName)
    }

    @Test
    fun keepingLocalLedgerConflictDoesNotApplyRemoteEntry() {
        val databaseName = "keep-local-ledger.db"
        context.deleteDatabase(databaseName)
        val workspaceId = WorkspaceId("workspace-a")
        val localEntry = LedgerEntry(
            ledgerRecord("service-keep-local", workspaceId),
            LedgerCategory.SERVICE,
            "Local mail",
            "Local recovery notes",
        )
        val remoteEntry = localEntry.copy(name = "Remote mail")
        val conflict = SyncConflict(
            conflictId = RecordId("conflict-keep-local"),
            workspaceId = workspaceId,
            recordId = localEntry.record.id,
            localPayload = LedgerEntryPayload.encode(localEntry),
            remotePayload = LedgerEntryPayload.encode(remoteEntry),
            occurredAtMillis = 123L,
        )

        withDatabase(databaseName) { database ->
            RoomWorkspaceRepository(database).save(Workspace(workspaceId, "Acme"))
            val ledgerRepository = RoomLedgerRepository(database)
            ledgerRepository.save(
                localEntry.record,
                kind = localEntry.category.storageKey,
                payload = LedgerEntryPayload.encode(localEntry),
            )
            val synchronizationRepository = RoomSynchronizationRepository(database)
            val conflictedOperation = pendingOperation("conflicting-keep-operation", workspaceId)
            assertTrue(synchronizationRepository.enqueue(conflictedOperation, conflict.localPayload))
            assertTrue(
                synchronizationRepository.preserveConflict(
                    workspaceId,
                    conflictedOperation.operationId,
                    conflict,
                ),
            )
            val authorizer = ApproverAuthorizer { actor, workspace ->
                actor.kind == ApprovalActorKind.HUMAN && actor.workspaceId == workspace
            }

            ReconcileConflictUseCase(
                RoomReconciliationRepository(database),
                authorizer,
            ).execute(
                workspaceId,
                conflict.conflictId,
                ApprovalActor(RecordId("human-1"), workspaceId, ApprovalActorKind.HUMAN),
                ReconciliationDecision.KEEP_LOCAL,
            )

            assertEquals(listOf(localEntry), ledgerRepository.entries(workspaceId))
        }
        context.deleteDatabase(databaseName)
    }

    private fun database(name: String): LocalDatabase =
        Room.databaseBuilder(context, LocalDatabase::class.java, name)
            .allowMainThreadQueries()
            .build()

    private fun ledgerRecord(id: String, workspaceId: WorkspaceId) = LedgerRecord(
        id = RecordId(id),
        workspaceId = workspaceId,
        provenance = Provenance.HUMAN,
        verification = Verification.CONFIRMED,
        freshness = Freshness.CURRENT,
        state = RecordState.ACTIVE,
    )

    private fun pendingOperation(id: String, workspaceId: WorkspaceId) = PendingOperation(
        operationId = OperationId(id),
        workspaceId = workspaceId,
        syncState = SyncState.PENDING,
    )
}
