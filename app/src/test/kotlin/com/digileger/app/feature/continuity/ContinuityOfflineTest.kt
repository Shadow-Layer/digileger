package com.digileger.app.feature.continuity

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.digileger.app.data.local.LocalDatabase
import com.digileger.app.data.local.RoomContinuityRepository
import com.digileger.app.data.local.RoomLedgerRepository
import com.digileger.app.data.local.RoomSynchronizationRepository
import com.digileger.app.data.local.RoomWorkspaceRepository
import com.digileger.domain.ActivateContinuityUseCase
import com.digileger.domain.ContinuityUpdate
import com.digileger.domain.ContinuityRecord
import com.digileger.domain.Freshness
import com.digileger.domain.LedgerRecord
import com.digileger.domain.OperationId
import com.digileger.domain.PendingOperation
import com.digileger.domain.Provenance
import com.digileger.domain.RecordId
import com.digileger.domain.RecordContinuityUpdateUseCase
import com.digileger.domain.RecordState
import com.digileger.domain.SyncState
import com.digileger.domain.Verification
import com.digileger.domain.Workspace
import com.digileger.domain.WorkspaceId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ContinuityOfflineTest {
    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun airplaneModeKeepsApprovedProcedureAndLedgerRecordsRetrievable() {
        val databaseName = "continuity-offline.db"
        context.deleteDatabase(databaseName)
        val workspaceId = WorkspaceId("workspace-a")
        val procedure = record("approved-procedure", workspaceId, RecordState.APPROVED)
        val draft = record("procedure-draft", workspaceId, RecordState.PENDING_APPROVAL)
        val service = record("approved-service", workspaceId, RecordState.APPROVED)
        val unapprovedService = record("unapproved-service", workspaceId, RecordState.PENDING_APPROVAL)

        withDatabase(databaseName) { database ->
            RoomWorkspaceRepository(database).save(Workspace(workspaceId, "Acme"))
            RoomContinuityRepository(database).apply {
                save(
                    ContinuityRecord(procedure, lastSynchronizedAtMillis = 1_700_000_000_000L),
                    payload = "Restart the approved mail relay.",
                )
                save(
                    ContinuityRecord(draft, lastSynchronizedAtMillis = 1_700_000_000_000L),
                    payload = "Unreviewed recovery draft.",
                )
            }
            RoomLedgerRepository(database).save(service, kind = "service", payload = "Mail service")
            RoomLedgerRepository(database).save(
                unapprovedService,
                kind = "service",
                payload = "Unapproved mail service",
            )
        }

        withDatabase(databaseName) { reopened ->
            val activation = ActivateContinuityUseCase(
                RoomContinuityRepository(reopened),
                clock = { 1_700_000_060_000L },
            ).execute(workspaceId, networkAvailable = false)
            assertTrue(activation.isOffline)
            assertEquals(Freshness.CURRENT, activation.reserveFreshness)
            assertEquals(listOf("approved-procedure"), activation.procedures.map { it.record.record.id.value })
            assertEquals("Restart the approved mail relay.", activation.procedures.single().instructions)
            assertEquals(listOf(service), activation.records.map { it.record })
            assertEquals("Mail service", activation.records.single().payload)
        }
        context.deleteDatabase(databaseName)
    }

    @Test
    fun eligibleOfflineUpdateAndOutboxSurviveDatabaseRestart() {
        val databaseName = "continuity-update-restart.db"
        context.deleteDatabase(databaseName)
        val workspaceId = WorkspaceId("workspace-a")
        val service = record("approved-service", workspaceId, RecordState.APPROVED)
        val update = ContinuityUpdate(
            operationId = OperationId("update-1"),
            workspaceId = workspaceId,
            recordId = service.id,
            note = "  Orders are being handled by the backup mailbox.  ",
            recordedAtMillis = 1_700_000_060_000L,
        )

        withDatabase(databaseName) { database ->
            RoomWorkspaceRepository(database).save(Workspace(workspaceId, "Acme"))
            RoomLedgerRepository(database).save(service, kind = "service", payload = "Mail service")
            val updates = RecordContinuityUpdateUseCase(RoomContinuityRepository(database))
            assertTrue(updates.execute(update))
            assertFalse(updates.execute(update.copy(note = "A duplicate must not replace the first observation.")))
        }

        withDatabase(databaseName) { reopened ->
            assertEquals(
                listOf(update.copy(note = "Orders are being handled by the backup mailbox.")),
                RoomContinuityRepository(reopened).pendingUpdates(workspaceId),
            )
            assertEquals(
                listOf(
                    PendingOperation(
                        operationId = update.operationId,
                        workspaceId = workspaceId,
                        syncState = SyncState.PENDING,
                    ),
                ),
                RoomSynchronizationRepository(reopened).pending(workspaceId),
            )
            assertEquals(service, RoomLedgerRepository(reopened).find(workspaceId, service.id)?.record)
        }
        context.deleteDatabase(databaseName)
    }

    @Test
    fun continuityUpdateCannotModifyAnUnapprovedRecord() {
        val databaseName = "continuity-update-eligibility.db"
        context.deleteDatabase(databaseName)
        val workspaceId = WorkspaceId("workspace-a")
        val draft = record("draft-service", workspaceId, RecordState.PENDING_APPROVAL)
        val update = ContinuityUpdate(
            operationId = OperationId("update-draft"),
            workspaceId = workspaceId,
            recordId = draft.id,
            note = "This must not be queued.",
            recordedAtMillis = 1_700_000_060_000L,
        )

        withDatabase(databaseName) { database ->
            RoomWorkspaceRepository(database).save(Workspace(workspaceId, "Acme"))
            RoomLedgerRepository(database).save(draft, kind = "service", payload = "Draft service")
            assertRejected {
                RecordContinuityUpdateUseCase(RoomContinuityRepository(database)).execute(update)
            }
            assertEquals(emptyList<PendingOperation>(), RoomSynchronizationRepository(database).pending(workspaceId))
        }
        context.deleteDatabase(databaseName)
    }

    private fun withDatabase(name: String, block: (LocalDatabase) -> Unit) {
        val database = Room.databaseBuilder(context, LocalDatabase::class.java, name)
            .allowMainThreadQueries()
            .build()
        try {
            block(database)
        } finally {
            database.close()
        }
    }

    private fun record(id: String, workspaceId: WorkspaceId, state: RecordState) = LedgerRecord(
        id = RecordId(id),
        workspaceId = workspaceId,
        provenance = Provenance.HUMAN,
        verification = Verification.CONFIRMED,
        freshness = Freshness.CURRENT,
        state = state,
    )

    private fun assertRejected(block: () -> Unit) {
        try {
            block()
            throw AssertionError("Updates to unapproved records must be rejected")
        } catch (_: IllegalArgumentException) {
            Unit
        }
    }
}
