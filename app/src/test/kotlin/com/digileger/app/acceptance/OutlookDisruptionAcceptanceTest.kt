package com.digileger.app.acceptance

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.digileger.app.data.local.LocalDatabase
import com.digileger.app.data.local.RoomContinuityRepository
import com.digileger.app.data.local.RoomLedgerRepository
import com.digileger.app.data.local.RoomSynchronizationRepository
import com.digileger.app.data.local.RoomWorkspaceRepository
import com.digileger.domain.ActivateContinuityUseCase
import com.digileger.domain.ConnectivityState
import com.digileger.domain.ContinuityRecord
import com.digileger.domain.ContinuityUpdate
import com.digileger.domain.Freshness
import com.digileger.domain.LedgerRecord
import com.digileger.domain.OperationId
import com.digileger.domain.PendingOperation
import com.digileger.domain.Provenance
import com.digileger.domain.RecordContinuityUpdateUseCase
import com.digileger.domain.RecordId
import com.digileger.domain.RecordState
import com.digileger.domain.SyncDeliveryResult
import com.digileger.domain.SynchronizeOutboxUseCase
import com.digileger.domain.SynchronizationBackend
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
class OutlookDisruptionAcceptanceTest {
    private val workspaceId = WorkspaceId("fictional-outlook-demo")
    private val recordedAtMillis = 1_764_000_000_000L

    @Test
    fun outlookDisruptionContinuesOfflineAndSynchronizesAfterRestartAndReconnect() {
        val databaseName = "outlook-disruption-acceptance"
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        context.deleteDatabase(databaseName)

        try {
            withDatabase(databaseName) { database ->
                RoomWorkspaceRepository(database).save(
                    Workspace(workspaceId, "Fictional Northstar Design"),
                )
                RoomLedgerRepository(database).save(
                    record("outlook-service"),
                    kind = "service",
                    payload = "Microsoft 365 Outlook",
                )
                RoomContinuityRepository(database).save(
                    ContinuityRecord(record("outlook-procedure"), recordedAtMillis),
                    payload = "Use the approved alternate mailbox for urgent client messages.",
                )
            }

            val offlineActivation = withDatabase(databaseName) { database ->
                ActivateContinuityUseCase(
                    RoomContinuityRepository(database),
                    clock = { recordedAtMillis },
                ).execute(workspaceId, networkAvailable = false)
            }

            assertTrue(offlineActivation.isOffline)
            assertEquals(Freshness.CURRENT, offlineActivation.reserveFreshness)
            assertEquals(
                "Use the approved alternate mailbox for urgent client messages.",
                offlineActivation.procedures.single().instructions,
            )
            assertEquals("Microsoft 365 Outlook", offlineActivation.records.single().payload)

            val update = ContinuityUpdate(
                operationId = OperationId("outlook-incident-update"),
                workspaceId = workspaceId,
                recordId = RecordId("outlook-service"),
                note = "Outlook is unavailable; urgent client messages are using the approved alternate mailbox.",
                recordedAtMillis = recordedAtMillis,
            )
            withDatabase(databaseName) { database ->
                assertTrue(RecordContinuityUpdateUseCase(RoomContinuityRepository(database)).execute(update))
            }

            val deliveries = mutableListOf<Pair<PendingOperation, String>>()
            val backend = SynchronizationBackend { operation, payload ->
                deliveries += operation to payload
                SyncDeliveryResult.Acknowledged
            }
            withDatabase(databaseName) { database ->
                val continuity = RoomContinuityRepository(database)
                val synchronization = RoomSynchronizationRepository(database)

                assertEquals(listOf(update), continuity.pendingUpdates(workspaceId))
                assertEquals(
                    listOf(OperationId("outlook-incident-update")),
                    synchronization.pending(workspaceId).map { it.operationId },
                )

                val report = SynchronizeOutboxUseCase(synchronization, backend, clock = { recordedAtMillis })
                    .execute(
                        workspaceId,
                        ConnectivityState(isConnected = true, isValidated = true),
                    )

                assertEquals(1, report.acknowledgedCount)
                assertEquals(0, report.conflictCount)
                assertFalse(report.deferred)
                assertEquals(1, deliveries.size)
                assertEquals(update.operationId, deliveries.single().first.operationId)
                assertTrue(deliveries.single().second.isNotBlank())
                assertTrue(synchronization.pending(workspaceId).isEmpty())
                assertTrue(continuity.pendingUpdates(workspaceId).isEmpty())
            }
        } finally {
            context.deleteDatabase(databaseName)
        }
    }

    private fun record(id: String) = LedgerRecord(
        id = RecordId(id),
        workspaceId = workspaceId,
        provenance = Provenance.HUMAN,
        verification = Verification.CONFIRMED,
        freshness = Freshness.CURRENT,
        state = RecordState.APPROVED,
    )

    private fun openDatabase(name: String): LocalDatabase =
        Room.databaseBuilder(
            ApplicationProvider.getApplicationContext(),
            LocalDatabase::class.java,
            name,
        )
            .allowMainThreadQueries()
            .build()

    private inline fun <T> withDatabase(name: String, block: (LocalDatabase) -> T): T {
        val database = openDatabase(name)
        return try {
            block(database)
        } finally {
            database.close()
        }
    }
}
