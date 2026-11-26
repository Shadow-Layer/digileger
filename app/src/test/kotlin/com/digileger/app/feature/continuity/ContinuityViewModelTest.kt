package com.digileger.app.feature.continuity

import com.digileger.domain.ApprovedContinuityRecord
import com.digileger.domain.ContinuityProcedure
import com.digileger.domain.ContinuityRecord
import com.digileger.domain.ContinuityRepository
import com.digileger.domain.ContinuityUpdate
import com.digileger.domain.Freshness
import com.digileger.domain.LedgerRecord
import com.digileger.domain.OperationId
import com.digileger.domain.Provenance
import com.digileger.domain.RecordId
import com.digileger.domain.RecordState
import com.digileger.domain.Verification
import com.digileger.domain.WorkspaceId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.Executor

class ContinuityViewModelTest {
    @Test
    fun activationAndLocalObservationUpdateTheWorkspaceScopedState() {
        val workspaceId = WorkspaceId("workspace-a")
        val record = LedgerRecord(
            id = RecordId("mail-service"),
            workspaceId = workspaceId,
            provenance = Provenance.HUMAN,
            verification = Verification.CONFIRMED,
            freshness = Freshness.CURRENT,
            state = RecordState.APPROVED,
        )
        val repository = FakeContinuityRepository(
            records = listOf(ApprovedContinuityRecord(record, "service", "Mail service")),
        )
        val viewModel = ContinuityViewModel(
            repository = repository,
            networkAvailable = { false },
            ioExecutor = Executor { it.run() },
            uiExecutor = Executor { it.run() },
            idGenerator = { OperationId("update-1") },
            clock = { 1_800_000_000_000L },
        )

        assertFalse(viewModel.recordUpdate(record.id, "Unavailable before activation"))

        viewModel.refresh(workspaceId)
        viewModel.activate(workspaceId)
        assertTrue(viewModel.state.value.isActive)
        assertEquals(true, viewModel.state.value.isOffline)
        assertEquals(Freshness.CURRENT, viewModel.state.value.reserveFreshness)
        assertEquals(listOf(record), viewModel.state.value.activation?.records?.map { it.record })

        assertTrue(viewModel.recordUpdate(record.id, "  Mail is handled by the fallback.  "))

        assertEquals(listOf("Mail is handled by the fallback."), viewModel.state.value.pendingUpdates.map { it.note })
        assertEquals(record, viewModel.state.value.activation?.records?.single()?.record)
    }

    private class FakeContinuityRepository(
        private val records: List<ApprovedContinuityRecord>,
    ) : ContinuityRepository {
        private val updates = mutableListOf<ContinuityUpdate>()

        override fun approvedProcedures(workspaceId: WorkspaceId): List<ContinuityProcedure> = emptyList()

        override fun approvedRecords(workspaceId: WorkspaceId): List<ApprovedContinuityRecord> =
            records.filter { it.record.workspaceId == workspaceId }

        override fun saveUpdate(update: ContinuityUpdate): Boolean {
            if (updates.any { it.operationId == update.operationId }) return false
            updates += update
            return true
        }

        override fun pendingUpdates(workspaceId: WorkspaceId): List<ContinuityUpdate> =
            updates.filter { it.workspaceId == workspaceId }
    }
}
