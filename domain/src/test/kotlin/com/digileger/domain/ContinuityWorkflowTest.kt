package com.digileger.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContinuityWorkflowTest {
    @Test
    fun activationRetrievesApprovedContentAndReportsOfflineAndReserveFreshness() {
        val workspaceId = WorkspaceId("workspace-a")
        val now = 1_800_000_000_000L
        val procedure = ContinuityProcedure(
            record = ContinuityRecord(record("procedure", workspaceId), now - 60_000L),
            instructions = "Use the approved mail relay.",
        )
        val serviceRecord = ApprovedContinuityRecord(
            record = record("mail-service", workspaceId),
            kind = "service",
            payload = """{"name":"Mail"}""",
        )
        val useCase = ActivateContinuityUseCase(
            repository = FakeContinuityRepository(listOf(procedure), listOf(serviceRecord)),
            clock = { now },
        )

        val activation = useCase.execute(workspaceId, networkAvailable = false)

        assertTrue(activation.isOffline)
        assertEquals(now, activation.activatedAtMillis)
        assertEquals(Freshness.CURRENT, activation.reserveFreshness)
        assertEquals(listOf(procedure), activation.procedures)
        assertEquals(listOf(serviceRecord), activation.records)
    }

    @Test
    fun activationMarksReserveStaleWhenItsLastSyncExceedsFreshnessWindow() {
        val workspaceId = WorkspaceId("workspace-a")
        val now = 1_800_000_000_000L
        val procedure = ContinuityProcedure(
            record = ContinuityRecord(
                record("procedure", workspaceId),
                now - 8L * 24 * 60 * 60 * 1_000,
            ),
            instructions = "Use the approved mail relay.",
        )

        val activation = ActivateContinuityUseCase(
            repository = FakeContinuityRepository(listOf(procedure), emptyList()),
            clock = { now },
        ).execute(workspaceId, networkAvailable = true)

        assertFalse(activation.isOffline)
        assertEquals(Freshness.STALE, activation.reserveFreshness)
    }

    @Test
    fun activationReportsUnknownFreshnessWhenNoSyncTimeIsAvailable() {
        val workspaceId = WorkspaceId("workspace-a")
        val procedure = ContinuityProcedure(
            record = ContinuityRecord(record("procedure", workspaceId), lastSynchronizedAtMillis = null),
            instructions = "Use the approved mail relay.",
        )

        val activation = ActivateContinuityUseCase(
            repository = FakeContinuityRepository(listOf(procedure), emptyList()),
            clock = { 1_800_000_000_000L },
        ).execute(workspaceId, networkAvailable = false)

        assertEquals(Freshness.UNKNOWN, activation.reserveFreshness)
    }

    private fun record(id: String, workspaceId: WorkspaceId) = LedgerRecord(
        id = RecordId(id),
        workspaceId = workspaceId,
        provenance = Provenance.HUMAN,
        verification = Verification.CONFIRMED,
        freshness = Freshness.CURRENT,
        state = RecordState.APPROVED,
    )

    private class FakeContinuityRepository(
        private val procedures: List<ContinuityProcedure>,
        private val records: List<ApprovedContinuityRecord>,
    ) : ContinuityRepository {
        override fun approvedProcedures(workspaceId: WorkspaceId) = procedures
        override fun approvedRecords(workspaceId: WorkspaceId) = records
        override fun saveUpdate(update: ContinuityUpdate) = true
        override fun pendingUpdates(workspaceId: WorkspaceId) = emptyList<ContinuityUpdate>()
    }
}
